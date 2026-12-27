package com.chevi.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.chevi.app.BuildConfig
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LlmProvider {
    PROXY,
    GEMINI_DIRECT,
    GROQ_DIRECT,
    ANTHROPIC_DIRECT,
}

enum class VoiceModePreset(val label: String, val subtitle: String) {
    QUICK("Quick", "1 answer"),
    CHAT("Chat", "Follow-ups"),
    LIVE_CALL("Live Call", "Non-stop"),
}

data class CheviSettings(
    val userName: String = "",
    val provider: LlmProvider = LlmProvider.PROXY,
    val proxyUrl: String = BuildConfig.DEFAULT_PROXY_URL,
    val debugApiKey: String = "",
    val modelName: String = BuildConfig.DEFAULT_MODEL,
    val liveModelName: String = "",
    val liveVoiceName: String = "Puck",
    val useRealtimeCallMode: Boolean = true,
    val preferredSpeechLang: String = "auto",
    val ttsVoiceName: String = "",
    val ttsSpeechRate: Float = 1.03f,
    val preferBluetoothMic: Boolean = true,
    val useDirectMicVad: Boolean = true,
    val liveConversationMode: Boolean = true,
    val fastMode: Boolean = false,
    val preferredMusicApp: String = "auto",
    val dailyVoiceLimitMinutes: Int = 15,
    val shakeToTalkEnabled: Boolean = true,
    val floatingHudEnabled: Boolean = true,
    val wakePhraseEnabled: Boolean = false,
    val quickOneShotDefault: Boolean = true,
    val strictActionGuard: Boolean = true,
    val privacyShieldEnabled: Boolean = false,
    val autoSleepWithoutBuds: Boolean = true,
    val earconEnabled: Boolean = true,
) {
    val useDebugDirectApi: Boolean
        get() = provider != LlmProvider.PROXY

    val voiceModePreset: VoiceModePreset
        get() = when {
            quickOneShotDefault -> VoiceModePreset.QUICK
            useRealtimeCallMode && provider == LlmProvider.GEMINI_DIRECT -> VoiceModePreset.LIVE_CALL
            else -> VoiceModePreset.CHAT
        }

    fun withVoiceModePreset(preset: VoiceModePreset): CheviSettings = when (preset) {
        VoiceModePreset.QUICK -> copy(
            quickOneShotDefault = true,
            liveConversationMode = false,
            useRealtimeCallMode = false,
        )
        VoiceModePreset.CHAT -> copy(
            quickOneShotDefault = false,
            liveConversationMode = true,
            useRealtimeCallMode = false,
        )
        VoiceModePreset.LIVE_CALL -> copy(
            quickOneShotDefault = false,
            liveConversationMode = true,
            useRealtimeCallMode = true,
        )
    }
}

/**
 * Persistent app configuration. Debug API keys are stored in EncryptedSharedPreferences
 * when supported by Keystore, and never shipped in the APK.
 */
class SettingsStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("chevi_settings", Context.MODE_PRIVATE)
    private val securePrefs: SharedPreferences = createSecurePrefs(appContext)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<CheviSettings> = _settings.asStateFlow()

    init {
        migrateLegacyPrefs()
    }

    fun current(): CheviSettings = _settings.value

    fun update(transform: (CheviSettings) -> CheviSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString(KEY_USER_NAME, next.userName.trim())
            .putString(KEY_PROVIDER, next.provider.name)
            .putString(KEY_PROXY_URL, next.proxyUrl.trim())
            .putString(KEY_MODEL, next.modelName.trim().ifBlank { defaultModelFor(next.provider) })
            .putString(KEY_LIVE_MODEL, next.liveModelName.trim())
            .putString(KEY_LIVE_VOICE, next.liveVoiceName.ifBlank { "Puck" })
            .putBoolean(KEY_REALTIME_CALL, next.useRealtimeCallMode)
            .putString(KEY_SPEECH_LANG, next.preferredSpeechLang)
            .putString(KEY_TTS_VOICE, next.ttsVoiceName)
            .putFloat(KEY_TTS_RATE, next.ttsSpeechRate)
            .putBoolean(KEY_PREFER_BT_MIC, next.preferBluetoothMic)
            .putBoolean(KEY_DIRECT_MIC_VAD, next.useDirectMicVad)
            .putBoolean(KEY_LIVE_CONVO, next.liveConversationMode)
            .putBoolean(KEY_FAST_MODE, next.fastMode)
            .putString(KEY_PREFERRED_MUSIC_APP, next.preferredMusicApp.ifBlank { "auto" })
            .putInt(KEY_DAILY_LIMIT_MIN, next.dailyVoiceLimitMinutes)
            .putBoolean(KEY_SHAKE_TO_TALK, next.shakeToTalkEnabled)
            .putBoolean(KEY_FLOATING_HUD, next.floatingHudEnabled)
            .putBoolean(KEY_WAKE_PHRASE, next.wakePhraseEnabled)
            .putBoolean(KEY_QUICK_ONESHOT, next.quickOneShotDefault)
            .putBoolean(KEY_STRICT_GUARD, next.strictActionGuard)
            .putBoolean(KEY_PRIVACY_SHIELD, next.privacyShieldEnabled)
            .putBoolean(KEY_AUTO_SLEEP_NO_BUDS, next.autoSleepWithoutBuds)
            .putBoolean(KEY_EARCON_ENABLED, next.earconEnabled)
            .apply()
        securePrefs.edit().putString(KEY_DEBUG_API_KEY, next.debugApiKey.replace(Regex("\\s+"), "")).apply()
        _settings.value = next
    }

    private fun load(): CheviSettings {
        val storedProvider = prefs.getString(KEY_PROVIDER, null)
        val provider = if (storedProvider != null) {
            runCatching { LlmProvider.valueOf(storedProvider) }.getOrDefault(LlmProvider.PROXY)
        } else if (prefs.getBoolean(KEY_USE_DEBUG, false)) {
            LlmProvider.ANTHROPIC_DIRECT
        } else {
            LlmProvider.PROXY
        }
        val storedWake = if (!prefs.getBoolean(KEY_WAKE_SILENT_DEFAULT_V3, false)) {
            prefs.edit()
                .putBoolean(KEY_WAKE_PHRASE, false)
                .putBoolean(KEY_WAKE_SILENT_DEFAULT_V3, true)
                .apply()
            false
        } else {
            prefs.getBoolean(KEY_WAKE_PHRASE, false)
        }
        return CheviSettings(
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            provider = provider,
            proxyUrl = prefs.getString(KEY_PROXY_URL, BuildConfig.DEFAULT_PROXY_URL) ?: BuildConfig.DEFAULT_PROXY_URL,
            debugApiKey = securePrefs.getString(KEY_DEBUG_API_KEY, "") ?: "",
            modelName = prefs.getString(KEY_MODEL, defaultModelFor(provider)) ?: defaultModelFor(provider),
            liveModelName = prefs.getString(KEY_LIVE_MODEL, "") ?: "",
            liveVoiceName = prefs.getString(KEY_LIVE_VOICE, "Puck") ?: "Puck",
            useRealtimeCallMode = prefs.getBoolean(KEY_REALTIME_CALL, true),
            preferredSpeechLang = prefs.getString(KEY_SPEECH_LANG, "auto") ?: "auto",
            ttsVoiceName = prefs.getString(KEY_TTS_VOICE, "") ?: "",
            ttsSpeechRate = prefs.getFloat(KEY_TTS_RATE, 1.03f),
            preferBluetoothMic = prefs.getBoolean(KEY_PREFER_BT_MIC, true),
            useDirectMicVad = prefs.getBoolean(KEY_DIRECT_MIC_VAD, true),
            liveConversationMode = prefs.getBoolean(KEY_LIVE_CONVO, true),
            fastMode = prefs.getBoolean(KEY_FAST_MODE, false),
            preferredMusicApp = prefs.getString(KEY_PREFERRED_MUSIC_APP, "auto") ?: "auto",
            dailyVoiceLimitMinutes = prefs.getInt(KEY_DAILY_LIMIT_MIN, 15),
            shakeToTalkEnabled = prefs.getBoolean(KEY_SHAKE_TO_TALK, true),
            floatingHudEnabled = prefs.getBoolean(KEY_FLOATING_HUD, true),
            wakePhraseEnabled = storedWake,
            quickOneShotDefault = prefs.getBoolean(KEY_QUICK_ONESHOT, true),
            strictActionGuard = prefs.getBoolean(KEY_STRICT_GUARD, true),
            privacyShieldEnabled = prefs.getBoolean(KEY_PRIVACY_SHIELD, false),
            autoSleepWithoutBuds = prefs.getBoolean(KEY_AUTO_SLEEP_NO_BUDS, true),
            earconEnabled = prefs.getBoolean(KEY_EARCON_ENABLED, true),
        )
    }

    private fun migrateLegacyPrefs() {
        val legacy = appContext.getSharedPreferences("chevi", Context.MODE_PRIVATE)
        val oldKey = legacy.getString("key", "")?.trim().orEmpty()
        val oldLang = legacy.getString("lang", "")?.trim().orEmpty()
        if (oldKey.isNotEmpty() || oldLang.isNotEmpty()) {
            update { s ->
                val detectedProvider = when {
                    oldKey.startsWith("AIza") -> LlmProvider.GEMINI_DIRECT
                    oldKey.isNotEmpty() -> LlmProvider.ANTHROPIC_DIRECT
                    else -> s.provider
                }
                s.copy(
                    provider = detectedProvider,
                    debugApiKey = if (s.debugApiKey.isBlank() && oldKey.isNotEmpty()) oldKey else s.debugApiKey,
                    modelName = if (detectedProvider == LlmProvider.GEMINI_DIRECT) "gemini-2.5-flash" else s.modelName,
                    preferredSpeechLang = if (oldLang.isNotEmpty()) oldLang else s.preferredSpeechLang,
                )
            }
            legacy.edit().clear().apply()
        }
    }

    private fun defaultModelFor(provider: LlmProvider): String = when (provider) {
        LlmProvider.GEMINI_DIRECT -> "gemini-3.8-flash"
        LlmProvider.GROQ_DIRECT -> "llama-3.3-70b-versatile"
        LlmProvider.PROXY, LlmProvider.ANTHROPIC_DIRECT -> BuildConfig.DEFAULT_MODEL
    }

    private fun createSecurePrefs(ctx: Context): SharedPreferences = try {
        val masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "chevi_secure",
            masterKey,
            ctx,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (e: Exception) {
        CheviLogger.w("SettingsStore", "EncryptedSharedPreferences unavailable, falling back", e)
        ctx.getSharedPreferences("chevi_secure_fallback", Context.MODE_PRIVATE)
    }

    companion object {
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_PROVIDER = "llm_provider"
        private const val KEY_PROXY_URL = "proxy_url"
        private const val KEY_USE_DEBUG = "use_debug_direct"
        private const val KEY_DEBUG_API_KEY = "debug_api_key"
        private const val KEY_MODEL = "model_name"
        private const val KEY_LIVE_MODEL = "live_model_name"
        private const val KEY_LIVE_VOICE = "live_voice_name"
        private const val KEY_REALTIME_CALL = "realtime_call_mode"
        private const val KEY_SPEECH_LANG = "speech_lang"
        private const val KEY_TTS_VOICE = "tts_voice"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_PREFER_BT_MIC = "prefer_bt_mic"
        private const val KEY_DIRECT_MIC_VAD = "direct_mic_vad"
        private const val KEY_LIVE_CONVO = "live_convo"
        private const val KEY_FAST_MODE = "fast_mode"
        private const val KEY_PREFERRED_MUSIC_APP = "preferred_music_app"
        private const val KEY_DAILY_LIMIT_MIN = "daily_limit_min"
        private const val KEY_SHAKE_TO_TALK = "shake_to_talk"
        private const val KEY_FLOATING_HUD = "floating_hud"
        private const val KEY_WAKE_PHRASE = "wake_phrase"
        private const val KEY_WAKE_SILENT_DEFAULT_V3 = "wake_phrase_silent_v3"
        private const val KEY_QUICK_ONESHOT = "quick_oneshot_default"
        private const val KEY_STRICT_GUARD = "strict_action_guard"
        private const val KEY_PRIVACY_SHIELD = "privacy_shield"
        private const val KEY_AUTO_SLEEP_NO_BUDS = "auto_sleep_no_buds"
        private const val KEY_EARCON_ENABLED = "earcon_enabled"

        @Volatile
        private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore =
            instance ?: synchronized(this) {
                instance ?: SettingsStore(context).also { instance = it }
            }
    }
}
