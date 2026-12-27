package com.chevi.app.trigger

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.chevi.app.diagnostics.CheviLogger
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure state machine for double-shake detection with burst suppression and cooldown.
 */
class ShakeStateMachine(
    private val thresholdNetAccel: Float = 20.0f,
    private val minGapBetweenPeaksMs: Long = 160L,
    private val windowMs: Long = 950L,
    private val cooldownMs: Long = 4000L,
) {
    private var firstPeakAtMs = 0L
    private var lastPeakAtMs = 0L
    private var lastTriggerAtMs = 0L

    fun onAccelerometerSample(x: Float, y: Float, z: Float, nowMs: Long): Boolean {
        val mag = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val net = abs(mag - SensorManager.GRAVITY_EARTH)
        if (net < thresholdNetAccel) return false
        if (lastTriggerAtMs > 0L && nowMs - lastTriggerAtMs < cooldownMs) return false
        if (lastPeakAtMs > 0L && nowMs - lastPeakAtMs < minGapBetweenPeaksMs) return false

        lastPeakAtMs = nowMs
        if (firstPeakAtMs == 0L || nowMs - firstPeakAtMs > windowMs) {
            firstPeakAtMs = nowMs
            return false
        }
        // Second crisp shake inside window!
        firstPeakAtMs = 0L
        lastTriggerAtMs = nowMs
        return true
    }
}

/**
 * Provides pocket double-shake trigger and standby "Hey Loom" phrase detection while BudsService runs.
 */
class WakeAndShakeEngine(
    private val context: Context,
    private val onWakeTriggered: (source: String, trailingCommand: String?) -> Unit,
) : SensorEventListener {

    private val appCtx = context.applicationContext
    private val sensorManager = appCtx.getSystemService(SensorManager::class.java)
    private val shakeMachine = ShakeStateMachine()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var shakeRegistered = false
    @Volatile
    private var wakeWordWanted = false
    private var wakeRecognizer: SpeechRecognizer? = null
    private var wakeActive = false
    private var triggeredThisSession = false
    private var useExplicitLocale = true
    private var consecutiveErrors = 0
    private val restartRunnable = Runnable {
        if (wakeWordWanted && !wakeActive) {
            startWakeRecognizerLoop()
        }
    }

    fun setShakeEnabled(enabled: Boolean) {
        if (enabled && !shakeRegistered) {
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
            shakeRegistered = true
            CheviLogger.i("WakeShake", "Pocket double-shake trigger armed")
        } else if (!enabled && shakeRegistered) {
            sensorManager?.unregisterListener(this)
            shakeRegistered = false
        }
    }

    fun setWakePhrasePaused(paused: Boolean) {
        mainHandler.post {
            if (paused) {
                stopWakeRecognizer()
            } else if (wakeWordWanted && !wakeActive) {
                startWakeRecognizerLoop()
            }
        }
    }

    fun setWakePhraseEnabled(enabled: Boolean, currentlyBusy: Boolean) {
        wakeWordWanted = enabled
        mainHandler.post {
            if (enabled && !currentlyBusy) {
                startWakeRecognizerLoop()
            } else if (!enabled) {
                stopWakeRecognizer()
            }
        }
    }

    fun release() {
        setShakeEnabled(false)
        wakeWordWanted = false
        mainHandler.post { stopWakeRecognizer() }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        if (ev.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        if (shakeMachine.onAccelerometerSample(ev.values[0], ev.values[1], ev.values[2], System.currentTimeMillis())) {
            vibratePulse()
            CheviLogger.i("WakeShake", "Pocket double-shake detected!")
            onWakeTriggered("double_shake", null)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startWakeRecognizerLoop() {
        if (!wakeWordWanted || wakeActive) return
        if (!SpeechRecognizer.isRecognitionAvailable(appCtx)) return
        try {
            stopWakeRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(appCtx)
            wakeRecognizer = sr
            wakeActive = true
            triggeredThisSession = false
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    val hits = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    checkCandidates(hits, finalResult = false)
                }

                override fun onResults(results: Bundle?) {
                    consecutiveErrors = 0
                    val hits = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val matched = checkCandidates(hits, finalResult = true)
                    wakeActive = false
                    if (!matched && wakeWordWanted) {
                        scheduleWakeRestart(400L)
                    }
                }

                override fun onError(error: Int) {
                    wakeActive = false
                    if (!wakeWordWanted) return
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            consecutiveErrors = 0
                            scheduleWakeRestart(450L)
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            wakeWordWanted = false
                            CheviLogger.w("WakeShake", "Disabling wake listener due to missing RECORD_AUDIO permission")
                        }
                        13 /* ERROR_LANGUAGE_UNAVAILABLE / SODA pack missing */ -> {
                            useExplicitLocale = false
                            consecutiveErrors++
                            CheviLogger.w("WakeShake", "Locale error 13; switching to system default SpeechRecognizer")
                            scheduleWakeRestart(1200L)
                        }
                        else -> {
                            consecutiveErrors++
                            val backoffMs = (1200L * consecutiveErrors.coerceAtMost(6))
                            CheviLogger.w("WakeShake", "Wake listener error=$error, retrying in ${backoffMs}ms")
                            scheduleWakeRestart(backoffMs)
                        }
                    }
                }
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                if (useExplicitLocale) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                }
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            }
            sr.startListening(intent)
            CheviLogger.i("WakeShake", "Hey Loom voice wake armed (online/hybrid)")
        } catch (e: Exception) {
            wakeActive = false
            CheviLogger.w("WakeShake", "Wake listener error", e)
        }
    }

    private fun checkCandidates(hits: List<String>, finalResult: Boolean): Boolean {
        if (triggeredThisSession) return true
        for (line in hits) {
            val match = parseWakePhraseCommand(line)
            if (match != null) {
                triggeredThisSession = true
                vibratePulse()
                mainHandler.post { stopWakeRecognizer() }
                val cmd = if (!finalResult && match.second.isNullOrBlank()) null else match.second
                CheviLogger.i("WakeShake", "Wake phrase triggered (cmd=${cmd != null})")
                onWakeTriggered("wake_phrase", cmd)
                return true
            }
        }
        return false
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun stopWakeRecognizer() {
        mainHandler.removeCallbacks(restartRunnable)
        wakeActive = false
        runCatching { wakeRecognizer?.cancel() }
        runCatching { wakeRecognizer?.destroy() }
        wakeRecognizer = null
    }

    @Suppress("DEPRECATION")
    private fun vibratePulse() {
        runCatching {
            val vib = appCtx.getSystemService(Vibrator::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(70L)
            }
        }
    }

    companion object {
        private val WAKE_PREFIXES = listOf(
            "hey loom", "ok loom", "okay loom", "hi loom", "hello loom",
            "hay loom", "hey chevi", "ok chevi",
            "హే లూమ్", "ఓకే లూమ్", "హలో లూమ్",
        )

        fun parseWakePhraseCommand(transcript: String): Pair<String, String?>? {
            val low = transcript.trim().lowercase()
                .replace(Regex("[,!.?]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            for (prefix in WAKE_PREFIXES) {
                val idx = low.indexOf(prefix)
                if (idx >= 0) {
                    val trailing = low.substring(idx + prefix.length).trim().takeIf { it.length >= 3 }
                    return prefix to trailing
                }
            }
            return null
        }
    }
}
