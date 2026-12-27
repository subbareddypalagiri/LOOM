package com.chevi.app.audio

import android.media.AudioManager
import android.media.ToneGenerator
import com.chevi.app.diagnostics.CheviLogger

/**
 * Lightweight, zero-asset subtle earcons so earbuds users get instant eyes-free
 * audio confirmation when Loom starts listening, connects Live Call, finishes, or errs.
 */
object LoomEarcon {
    enum class Cue {
        LISTEN_START,
        LIVE_CONNECT,
        DONE,
        MUTED,
        ERROR,
    }

    @Volatile
    private var toneGen: ToneGenerator? = null

    fun play(cue: Cue, enabled: Boolean = true) {
        if (!enabled) return
        runCatching {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_MUSIC, 28).also { toneGen = it }
            when (cue) {
                Cue.LISTEN_START -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                Cue.LIVE_CONNECT -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 110)
                Cue.DONE -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 90)
                Cue.MUTED -> tg.startTone(ToneGenerator.TONE_SUP_PIP, 60)
                Cue.ERROR -> tg.startTone(ToneGenerator.TONE_PROP_NACK, 140)
            }
        }.onFailure {
            CheviLogger.w("LoomEarcon", "Earcon cue $cue skipped: ${it.message}")
        }
    }
}
