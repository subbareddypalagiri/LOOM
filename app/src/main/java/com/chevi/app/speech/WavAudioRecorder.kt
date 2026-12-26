package com.chevi.app.speech

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

sealed interface DirectAudioResult {
    data class Recorded(val wavBytes: ByteArray, val durationMs: Long) : DirectAudioResult
    data object SilenceTimeout : DirectAudioResult
    data object Cancelled : DirectAudioResult
    data class Error(val reason: String) : DirectAudioResult
}

/**
 * Direct AudioRecord + adaptive Voice Activity Detection (VAD) recorder.
 * Bypasses Android's OEM/Google SpeechRecognizer service so voice capture works
 * reliably across phones and Bluetooth earbuds without false ERROR_NETWORK failures.
 */
class WavAudioRecorder {
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var cancelled = false

    @Volatile
    private var finishEarly = false

    fun cancel() {
        cancelled = true
    }

    fun finishNow() {
        finishEarly = true
    }

    @SuppressLint("MissingPermission")
    suspend fun recordTurn(
        useVoiceCommSource: Boolean,
        onReady: () -> Unit,
        onRms: (Float) -> Unit,
    ): DirectAudioResult = withContext(Dispatchers.IO) {
        cancelled = false
        finishEarly = false

        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(3200)
        val readChunkSamples = 800 // 50ms chunks at 16kHz

        val source = if (useVoiceCommSource) {
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
        } else {
            MediaRecorder.AudioSource.MIC
        }

        var recorder = createRecorder(source, sampleRate, minBuf * 2)
        if (recorder == null && source != MediaRecorder.AudioSource.MIC) {
            CheviLogger.w("WavRecorder", "VOICE_COMMUNICATION source failed; falling back to MIC")
            recorder = createRecorder(MediaRecorder.AudioSource.MIC, sampleRate, minBuf * 2)
        }
        if (recorder == null) {
            return@withContext DirectAudioResult.Error("AudioRecord initialization failed")
        }

        val pcmOut = ByteArrayOutputStream(sampleRate * 2 * 6)
        val shortBuf = ShortArray(readChunkSamples)
        val startedAt = System.currentTimeMillis()

        try {
            recorder.startRecording()
            main.post {
                onReady()
                playReadyBeep()
            }
            CheviLogger.i("WavRecorder", "Recording started (source=$source)")

            var noiseFloor = 180.0
            var calibFrames = 0
            var speechStarted = false
            var speechFrames = 0
            var lastSpeechAt = startedAt

            while (true) {
                currentCoroutineContext().ensureActive()
                if (cancelled) return@withContext DirectAudioResult.Cancelled

                val read = recorder.read(shortBuf, 0, shortBuf.size)
                if (read < 0) {
                    return@withContext DirectAudioResult.Error("AudioRecord read error=$read")
                }
                if (read == 0) continue

                val rms = computeRms(shortBuf, read)
                val rmsDb = (20.0 * log10(max(1.0, rms) / 300.0)).toFloat().coerceIn(-2f, 12f)
                onRms(rmsDb)

                // Write little-endian PCM16 bytes.
                val byteBuf = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until read) byteBuf.putShort(shortBuf[i])
                pcmOut.write(byteBuf.array())

                val now = System.currentTimeMillis()
                val elapsed = now - startedAt

                if (calibFrames < 5) {
                    // First ~250ms calibrates ambient noise floor.
                    noiseFloor = ((noiseFloor * calibFrames) + rms) / (calibFrames + 1)
                    calibFrames++
                    continue
                }

                val threshold = max(480.0, noiseFloor * 2.75)
                if (rms > threshold) {
                    speechFrames++
                    if (speechFrames >= 3) {
                        speechStarted = true
                        lastSpeechAt = now
                    }
                } else {
                    speechFrames = 0
                }

                if (finishEarly && speechStarted) break
                if (speechStarted && (now - lastSpeechAt >= 1150L)) {
                    CheviLogger.i("WavRecorder", "VAD end-of-speech after ${elapsed}ms")
                    break
                }
                if (!speechStarted && elapsed >= 5500L) {
                    CheviLogger.i("WavRecorder", "No speech detected in 5.5s")
                    return@withContext DirectAudioResult.SilenceTimeout
                }
                if (elapsed >= 12_000L) {
                    CheviLogger.i("WavRecorder", "Max turn length 12s reached")
                    break
                }
            }

            val pcm = pcmOut.toByteArray()
            val durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(500L)
            if (!speechStarted || pcm.size < 3200) {
                return@withContext DirectAudioResult.SilenceTimeout
            }
            val wav = encodeWav(pcm, sampleRate, 1, 16)
            CheviLogger.i("WavRecorder", "Captured WAV (${wav.size} bytes, ${durationMs}ms)")
            DirectAudioResult.Recorded(wav, durationMs)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            CheviLogger.e("WavRecorder", "Recording error", e)
            DirectAudioResult.Error(e.message ?: "Recording failed")
        } finally {
            runCatching {
                recorder.stop()
                recorder.release()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(source: Int, sampleRate: Int, bufferBytes: Int): AudioRecord? = try {
        val r = AudioRecord(
            source,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferBytes,
        )
        if (r.state == AudioRecord.STATE_INITIALIZED) r else {
            r.release()
            null
        }
    } catch (e: Exception) {
        CheviLogger.w("WavRecorder", "AudioRecord create failed for source=$source", e)
        null
    }

    private fun computeRms(samples: ShortArray, count: Int): Double {
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        return sqrt(sumSq / count.coerceAtLeast(1))
    }

    private fun playReadyBeep() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 42)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 85)
            main.postDelayed({ runCatching { tg.release() } }, 160L)
        } catch (_: Exception) {
        }
    }

    companion object {
        fun encodeWav(pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = channels * bitsPerSample / 8
            val totalDataLen = pcmData.size + 36
            val out = ByteBuffer.allocate(44 + pcmData.size).order(ByteOrder.LITTLE_ENDIAN)
            out.put("RIFF".toByteArray(Charsets.US_ASCII))
            out.putInt(totalDataLen)
            out.put("WAVE".toByteArray(Charsets.US_ASCII))
            out.put("fmt ".toByteArray(Charsets.US_ASCII))
            out.putInt(16) // PCM chunk size
            out.putShort(1.toShort()) // PCM format
            out.putShort(channels.toShort())
            out.putInt(sampleRate)
            out.putInt(byteRate)
            out.putShort(blockAlign.toShort())
            out.putShort(bitsPerSample.toShort())
            out.put("data".toByteArray(Charsets.US_ASCII))
            out.putInt(pcmData.size)
            out.put(pcmData)
            return out.array()
        }
    }
}
