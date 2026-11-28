package com.chevi.app.speech

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.chevi.app.diagnostics.CheviLogger

sealed interface SpeechInputResult {
    data class Success(val text: String, val durationMs: Long) : SpeechInputResult
    data class Failure(val reason: FailureReason, val code: Int) : SpeechInputResult
}

enum class FailureReason {
    UNAVAILABLE,
    PERMISSION_MISSING,
    NO_SPEECH,
    NETWORK_ERROR,
    AUDIO_ERROR,
    CANCELLED,
    OTHER,
}

/**
 * Single-turn SpeechRecognizer wrapper.
 * Always operates on the main thread and releases the recognizer immediately
 * after each turn to avoid battery drain or stuck audio sessions.
 */
class SpeechInput(context: Context) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var activeCallback: ((SpeechInputResult) -> Unit)? = null
    private var startedAtMs: Long = 0L

    fun startListening(
        languageTag: String,
        onPartial: (String) -> Unit = {},
        onRms: (Float) -> Unit = {},
        onComplete: (SpeechInputResult) -> Unit,
    ) {
        main.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                CheviLogger.e("SpeechInput", "Speech recognition service unavailable on this device")
                onComplete(SpeechInputResult.Failure(FailureReason.UNAVAILABLE, -1))
                return@post
            }

            releaseInternal()
            activeCallback = onComplete
            startedAtMs = System.currentTimeMillis()

            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    CheviLogger.i("SpeechInput", "Ready for speech ($languageTag)")
                    playReadyBeep()
                }

                override fun onBeginningOfSpeech() {
                    CheviLogger.i("SpeechInput", "Speech started")
                }

                override fun onRmsChanged(rmsdB: Float) {
                    onRms(rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    CheviLogger.i("SpeechInput", "Speech ended")
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!partial.isNullOrBlank()) onPartial(partial)
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(500L)
                    val cb = activeCallback
                    releaseInternal()
                    if (text.isBlank()) {
                        cb?.invoke(SpeechInputResult.Failure(FailureReason.NO_SPEECH, SpeechRecognizer.ERROR_NO_MATCH))
                    } else {
                        CheviLogger.i("SpeechInput", "Recognized (${elapsed}ms): \"$text\"")
                        cb?.invoke(SpeechInputResult.Success(text, elapsed))
                    }
                }

                override fun onError(error: Int) {
                    val cb = activeCallback
                    releaseInternal()
                    val reason = mapError(error)
                    CheviLogger.w("SpeechInput", "Recognition error=$error ($reason)")
                    cb?.invoke(SpeechInputResult.Failure(reason, error))
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1700L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2500L)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            try {
                sr.startListening(intent)
            } catch (e: Exception) {
                CheviLogger.e("SpeechInput", "Failed to start listening", e)
                val cb = activeCallback
                releaseInternal()
                cb?.invoke(SpeechInputResult.Failure(FailureReason.OTHER, -2))
            }
        }
    }

    fun cancel() {
        main.post {
            val cb = activeCallback
            releaseInternal()
            cb?.invoke(SpeechInputResult.Failure(FailureReason.CANCELLED, -3))
        }
    }

    fun destroy() {
        main.post { releaseInternal() }
    }

    private fun playReadyBeep() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 42)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 85)
            main.postDelayed({ runCatching { tg.release() } }, 160L)
        } catch (_: Exception) {
        }
    }

    private fun releaseInternal() {
        activeCallback = null
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (e: Exception) {
            CheviLogger.w("SpeechInput", "Ignored error while releasing SpeechRecognizer", e)
        } finally {
            recognizer = null
        }
    }

    private fun mapError(error: Int): FailureReason = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> FailureReason.NO_SPEECH
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> FailureReason.NETWORK_ERROR
        SpeechRecognizer.ERROR_AUDIO -> FailureReason.AUDIO_ERROR
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> FailureReason.PERMISSION_MISSING
        else -> FailureReason.OTHER
    }
}
