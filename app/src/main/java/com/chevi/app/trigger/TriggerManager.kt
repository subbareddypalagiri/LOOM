package com.chevi.app.trigger

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.provider.Settings
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.core.content.IntentCompat
import androidx.media.session.MediaButtonReceiver
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TriggerDiagnostics(
    val mediaSessionActive: Boolean = false,
    val tapTestMode: Boolean = false,
    val lastKeyCode: Int? = null,
    val lastKeyName: String = "None yet",
    val lastKeyTime: String = "-",
    val lastTriggerSource: String = "-",
    val isDefaultAssistant: Boolean = false,
)

/**
 * Manages earbud media button events via MediaSessionCompat and exposes trigger
 * diagnostics (including a live "Tap Test" mode for testing earbud gestures).
 */
class TriggerManager(
    context: Context,
    private val onTalkTrigger: (source: String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var session: MediaSessionCompat? = null

    fun startMediaSession() {
        if (session != null) {
            session?.isActive = true
            updateDiagnostics { it.copy(mediaSessionActive = true, isDefaultAssistant = checkIsDefaultAssistant(appContext)) }
            return
        }

        val mbrComponent = ComponentName(appContext, MediaButtonReceiver::class.java)
        val mbrIntent = Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(mbrComponent)
        val mbrPending = PendingIntent.getBroadcast(
            appContext,
            101,
            mbrIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        session = MediaSessionCompat(appContext, "CheviSession", mbrComponent, mbrPending).apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onMediaButtonEvent(mediaButtonEvent: Intent): Boolean {
                    val event = IntentCompat.getParcelableExtra(
                        mediaButtonEvent,
                        Intent.EXTRA_KEY_EVENT,
                        KeyEvent::class.java,
                    )
                    if (event != null && event.action == KeyEvent.ACTION_DOWN) {
                        val keyName = KeyEvent.keyCodeToString(event.keyCode)
                        val now = timeFmt.format(Date())
                        CheviLogger.i("TriggerManager", "Media key event: $keyName (${event.keyCode})")
                        updateDiagnostics {
                            it.copy(
                                lastKeyCode = event.keyCode,
                                lastKeyName = keyName,
                                lastKeyTime = now,
                            )
                        }
                        if (diagnostics.value.tapTestMode) {
                            // In diagnostics Tap Test mode, capture keycode without starting voice loop.
                            return true
                        }
                        val lecture = lectureControls
                        if (lecture != null && lecture.isActive()) {
                            when (event.keyCode) {
                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                                KeyEvent.KEYCODE_MEDIA_PLAY,
                                KeyEvent.KEYCODE_MEDIA_PAUSE,
                                KeyEvent.KEYCODE_HEADSETHOOK,
                                -> {
                                    recordTrigger("lecture:$keyName")
                                    lecture.onTogglePlayPause()
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                    recordTrigger("lecture:NEXT")
                                    lecture.onNext()
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                    recordTrigger("lecture:PREV")
                                    lecture.onPrevious()
                                    return true
                                }
                            }
                        }
                        if (event.keyCode in SUPPORTED_EARBUD_KEYS) {
                            recordTrigger("earbud:$keyName")
                            onTalkTrigger("earbud:$keyName")
                            return true
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonEvent)
                }

                override fun onPlay() {
                    val lecture = lectureControls
                    if (lecture != null && lecture.isActive()) {
                        recordTrigger("lecture:onPlay")
                        lecture.onTogglePlayPause()
                    } else {
                        handleTransportAction("earbud:onPlay")
                    }
                }

                override fun onPause() {
                    val lecture = lectureControls
                    if (lecture != null && lecture.isActive()) {
                        recordTrigger("lecture:onPause")
                        lecture.onTogglePlayPause()
                    } else {
                        handleTransportAction("earbud:onPause")
                    }
                }

                override fun onSkipToNext() {
                    val lecture = lectureControls
                    if (lecture != null && lecture.isActive()) {
                        recordTrigger("lecture:onNext")
                        lecture.onNext()
                    }
                }

                override fun onSkipToPrevious() {
                    val lecture = lectureControls
                    if (lecture != null && lecture.isActive()) {
                        recordTrigger("lecture:onPrev")
                        lecture.onPrevious()
                    }
                }
            })

            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                            PlaybackStateCompat.ACTION_PLAY or
                            PlaybackStateCompat.ACTION_PAUSE or
                            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackStateCompat.ACTION_STOP,
                    )
                    .setState(PlaybackStateCompat.STATE_PAUSED, 0L, 1f)
                    .build(),
            )
            isActive = true
        }
        claimMediaButtonPriority()
        updateDiagnostics {
            it.copy(
                mediaSessionActive = true,
                isDefaultAssistant = checkIsDefaultAssistant(appContext),
            )
        }
        CheviLogger.i("TriggerManager", "MediaSessionCompat active")
    }

    /**
     * Android 11+ routes Bluetooth earbud media taps to the most recent session that
     * held audio focus / played media. A 50ms silent AudioTrack pulse registers Chevi.
     */
    private fun claimMediaButtonPriority() {
        try {
            val am = appContext.getSystemService(AudioManager::class.java)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            am.requestAudioFocus(req)

            val samples = ShortArray(800) // 50ms of silence at 16kHz
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(16_000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread {
                try {
                    Thread.sleep(80)
                    track.stop()
                    track.release()
                    am.abandonAudioFocusRequest(req)
                } catch (_: Exception) {
                }
            }.start()
        } catch (e: Exception) {
            CheviLogger.w("TriggerManager", "Silent media priority pulse skipped", e)
        }
    }

    fun handleMediaButtonIntent(intent: Intent?): Boolean {
        val sess = session ?: return false
        return MediaButtonReceiver.handleIntent(sess, intent) != null
    }

    fun release() {
        session?.isActive = false
        session?.release()
        session = null
        updateDiagnostics { it.copy(mediaSessionActive = false) }
        CheviLogger.i("TriggerManager", "MediaSessionCompat released")
    }

    private fun handleTransportAction(source: String) {
        val now = timeFmt.format(Date())
        updateDiagnostics { it.copy(lastKeyName = source, lastKeyTime = now) }
        if (!diagnostics.value.tapTestMode) {
            recordTrigger(source)
            onTalkTrigger(source)
        }
    }

    interface LectureMediaControls {
        fun isActive(): Boolean
        fun onTogglePlayPause()
        fun onNext()
        fun onPrevious()
    }

    fun updatePlaybackState(isPlaying: Boolean) {
        val state = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        session?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_STOP,
                )
                .setState(state, 0L, 1f)
                .build(),
        )
    }

    companion object {
        @Volatile
        var lectureControls: LectureMediaControls? = null

        private val SUPPORTED_EARBUD_KEYS = setOf(
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_VOICE_ASSIST,
        )

        /**
         * Pure-Kotlin routing rule: when a lecture is actively playing/paused, earbud
         * media taps control lecture playback instead of launching a new voice turn.
         */
        fun shouldRouteKeyToLecture(lectureActive: Boolean, keyCode: Int): Boolean {
            if (!lectureActive) return false
            return keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
                keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }

        private val _diagnostics = MutableStateFlow(TriggerDiagnostics())
        val diagnostics: StateFlow<TriggerDiagnostics> = _diagnostics.asStateFlow()

        fun setTapTestMode(enabled: Boolean) {
            updateDiagnostics { it.copy(tapTestMode = enabled) }
        }

        fun recordTrigger(source: String) {
            updateDiagnostics { it.copy(lastTriggerSource = "$source @ ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}") }
        }

        fun refreshAssistantStatus(context: Context) {
            updateDiagnostics { it.copy(isDefaultAssistant = checkIsDefaultAssistant(context)) }
        }

        fun checkIsDefaultAssistant(context: Context): Boolean {
            val current = Settings.Secure.getString(context.contentResolver, "assistant").orEmpty()
            return current.contains(context.packageName)
        }

        fun openDefaultAssistantSettings(context: Context) {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }

        private fun updateDiagnostics(transform: (TriggerDiagnostics) -> TriggerDiagnostics) {
            _diagnostics.value = transform(_diagnostics.value)
        }
    }
}
