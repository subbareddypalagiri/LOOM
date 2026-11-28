package com.chevi.app.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Full-duplex low-latency PCM audio engine for Gemini Live:
 * - Captures 16kHz mono PCM16 frames (~40ms) with optional AcousticEchoCanceler
 * - Plays 24kHz mono PCM16 audio streamed back from Gemini with instant flush on barge-in
 */
class LiveAudioEngine {
    private var audioTrack: AudioTrack? = null
    private var captureJob: Job? = null
    private val trackLock = Any()

    @Volatile
    private var muted = false

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun startPlayback(useVoiceCommAttributes: Boolean) {
        synchronized(trackLock) {
            stopPlaybackInternal()
            val sampleRate = 24_000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4800)

            val attrs = AudioAttributes.Builder()
                .setUsage(
                    if (useVoiceCommAttributes) {
                        AudioAttributes.USAGE_VOICE_COMMUNICATION
                    } else {
                        AudioAttributes.USAGE_MEDIA
                    },
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().apply {
                    play()
                }
            CheviLogger.i("LiveAudio", "24kHz AudioTrack started (voiceComm=$useVoiceCommAttributes)")
        }
    }

    fun writePlaybackPcm(pcm24k: ByteArray) {
        if (pcm24k.isEmpty()) return
        synchronized(trackLock) {
            val track = audioTrack ?: return
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                runCatching { track.play() }
            }
            track.write(pcm24k, 0, pcm24k.size)
        }
    }

    /**
     * Immediately drops buffered AI voice audio when the user barges in.
     */
    fun flushPlayback() {
        synchronized(trackLock) {
            val track = audioTrack ?: return
            runCatching {
                track.pause()
                track.flush()
                track.play()
            }
        }
    }

    fun stopPlayback() {
        synchronized(trackLock) {
            stopPlaybackInternal()
        }
    }

    @SuppressLint("MissingPermission")
    fun startCapture(
        scope: CoroutineScope,
        useVoiceCommSource: Boolean,
        onPcmChunk16k: (ByteArray) -> Unit,
        onRms: (Float) -> Unit,
        onError: (String) -> Unit,
    ) {
        captureJob?.cancel()
        captureJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(3200)

            val preferredSource = if (useVoiceCommSource) {
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.MIC
            }

            var recorder = createRecorder(preferredSource, sampleRate, minBuf * 2)
            if (recorder == null) {
                recorder = createRecorder(MediaRecorder.AudioSource.MIC, sampleRate, minBuf * 2)
            }
            if (recorder == null) {
                onError("Could not open microphone for live call")
                return@launch
            }

            var aec: AcousticEchoCanceler? = null
            if (useVoiceCommSource && AcousticEchoCanceler.isAvailable()) {
                aec = runCatching {
                    AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                }.getOrNull()
            }

            // 100ms frames = 1600 samples = 3200 bytes at 16kHz PCM16 (optimal for Gemini Live VAD)
            val chunkBytes = ByteArray(3200)
            var frameCount = 0
            try {
                recorder.startRecording()
                CheviLogger.i("LiveAudio", "16kHz AudioRecord started (source=$preferredSource, aec=${aec != null})")
                while (isActive) {
                    currentCoroutineContext().ensureActive()
                    val read = recorder.read(chunkBytes, 0, shortBufSizeOrBytes(chunkBytes.size))
                    if (read < 0) {
                        onError("Microphone read failed ($read)")
                        break
                    }
                    if (read == 0) continue

                    if (muted) {
                        onRms(-2f)
                        continue
                    }

                    val rms = computeRmsFromLeBytes(chunkBytes, read)
                    val rmsDb = (20.0 * log10(max(1.0, rms) / 300.0)).toFloat().coerceIn(-2f, 12f)
                    onRms(rmsDb)
                    frameCount++
                    if (frameCount % 500 == 0) {
                        CheviLogger.i("LiveAudio", "Mic streaming chunk #$frameCount rms=${rms.toInt()}")
                    }

                    val slice = if (read == chunkBytes.size) chunkBytes.copyOf() else chunkBytes.copyOf(read)
                    onPcmChunk16k(slice)
                }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                CheviLogger.e("LiveAudio", "Live capture error", e)
                onError(e.message ?: "Live capture failed")
            } finally {
                runCatching { aec?.release() }
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
                CheviLogger.i("LiveAudio", "16kHz AudioRecord stopped")
            }
        }
    }

    fun stopAll() {
        captureJob?.cancel()
        captureJob = null
        synchronized(trackLock) {
            stopPlaybackInternal()
        }
    }

    private fun stopPlaybackInternal() {
        audioTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
        audioTrack = null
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
    } catch (_: Exception) {
        null
    }

    private fun shortBufSizeOrBytes(n: Int): Int = n

    private fun computeRmsFromLeBytes(bytes: ByteArray, len: Int): Double {
        var sumSq = 0.0
        var samples = 0
        var i = 0
        while (i + 1 < len) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toDouble()
            sumSq += sample * sample
            samples++
            i += 2
        }
        return if (samples == 0) 0.0 else sqrt(sumSq / samples)
    }
}
