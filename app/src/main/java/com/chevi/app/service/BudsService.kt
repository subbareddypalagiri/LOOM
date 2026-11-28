package com.chevi.app.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioDeviceCallback
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.chevi.app.R
import com.chevi.app.audio.AudioRouter
import com.chevi.app.audio.LiveAudioEngine
import com.chevi.app.brain.AgentBrain
import com.chevi.app.brain.BrainTurnOutcome
import com.chevi.app.brain.GeminiLiveClient
import com.chevi.app.brain.GeminiLlmClient
import com.chevi.app.brain.LiveServerEvent
import com.chevi.app.brain.MeetingNotesHelper
import com.chevi.app.brain.OpenAiCompatibleClient
import com.chevi.app.brain.PendingConfirmation
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.LlmProvider
import com.chevi.app.data.MemoryStore
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.CallCoPilotManager
import com.chevi.app.security.SecurityGuard
import com.chevi.app.speech.CheviLanguage
import com.chevi.app.speech.DirectAudioResult
import com.chevi.app.speech.FailureReason
import com.chevi.app.speech.LanguageDetector
import com.chevi.app.speech.SentenceChunker
import com.chevi.app.speech.SpeechInput
import com.chevi.app.speech.SpeechInputResult
import com.chevi.app.speech.SpeechOutput
import com.chevi.app.speech.WavAudioRecorder
import com.chevi.app.tools.AppAndDeviceTools
import com.chevi.app.tools.ToolRegistry
import com.chevi.app.trigger.TriggerManager
import com.chevi.app.trigger.WakeAndShakeEngine
import com.chevi.app.ui.FloatingHudController
import com.chevi.app.ui.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class VoicePhase {
    STOPPED,
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    CONFIRMING,
    LIVE_CALL,
}

data class ChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
)

data class ServiceUiState(
    val running: Boolean = false,
    val phase: VoicePhase = VoicePhase.STOPPED,
    val micActive: Boolean = false,
    val liveCallActive: Boolean = false,
    val liveCallMuted: Boolean = false,
    val micRmsDb: Float = 0f,
    val lastUserText: String = "",
    val partialUserText: String = "",
    val lastAssistantText: String = "",
    val chatHistory: List<ChatTurn> = emptyList(),
    val activeLanguage: CheviLanguage = CheviLanguage.ENGLISH,
    val lastError: String = "",
    val pendingQuestion: String? = null,
)

/**
 * Foreground voice-session service orchestrating earbud triggers, Bluetooth audio
 * routing, single-turn SpeechRecognizer, streaming LLM brain, and sentence-level TTS.
 * Never holds wake locks when idle and releases SpeechRecognizer after every turn.
 */
class BudsService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var settingsStore: SettingsStore
    private lateinit var usageTracker: UsageTracker
    private lateinit var memoryStore: MemoryStore
    private lateinit var toolRegistry: ToolRegistry
    private lateinit var audioRouter: AudioRouter
    private val liveAudioEngine = LiveAudioEngine()
    private val geminiLiveClient = GeminiLiveClient()
    private val neuralSpeechClient = GeminiLiveClient()
    private lateinit var speechInput: SpeechInput
    private val wavRecorder = WavAudioRecorder()
    private lateinit var speechOutput: SpeechOutput
    private lateinit var triggerManager: TriggerManager
    private lateinit var agentBrain: AgentBrain
    private lateinit var floatingHud: FloatingHudController
    private lateinit var wakeAndShake: WakeAndShakeEngine

    private var foregroundStarted = false
    private var activeTurnJob: Job? = null
    private var neuralSpeechJob: Job? = null
    private var pendingConfirmation: PendingConfirmation? = null
    private var audioDeviceCb: AudioDeviceCallback? = null
    private var audioModeListener: Any? = null
    private var wasBudsConnected = false
    private var greetedThisConnection = false

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore.get(this)
        usageTracker = UsageTracker.get(this)
        memoryStore = MemoryStore(maxMessages = 20)
        toolRegistry = ToolRegistry()
        audioRouter = AudioRouter(this)
        speechInput = SpeechInput(this)
        speechOutput = SpeechOutput(this, audioRouter)
        agentBrain = AgentBrain(
            context = this,
            llmClient = RoutingLlmClient(),
            memoryStore = memoryStore,
            toolRegistry = toolRegistry,
            usageTracker = usageTracker,
        )
        triggerManager = TriggerManager(this) { source ->
            onTalkTriggered(source)
        }
        floatingHud = FloatingHudController(this)
        wakeAndShake = WakeAndShakeEngine(this) { src, trailingCmd ->
            serviceScope.launch {
                val settings = settingsStore.current()
                if (!trailingCmd.isNullOrBlank()) {
                    appendChat(isUser = true, text = trailingCmd)
                    updateState { it.copy(lastUserText = trailingCmd, lastError = "") }
                    if (_uiState.value.liveCallActive) {
                        geminiLiveClient.sendClientText(trailingCmd)
                    } else if (!settings.quickOneShotDefault && settings.provider == LlmProvider.GEMINI_DIRECT && settings.useRealtimeCallMode) {
                        startLiveCall(initialPrompt = trailingCmd)
                    } else {
                        val lang = LanguageDetector.detectUserLanguage(trailingCmd, settings.preferredSpeechLang)
                        updateState { it.copy(phase = VoicePhase.THINKING, activeLanguage = lang) }
                        refreshNotification()
                        runBrainTurn(trailingCmd, lang)
                    }
                } else {
                    onTalkTriggered(src)
                }
            }
        }

        ensureNotificationChannel()
        if (!ensureForegroundStarted()) {
            CheviLogger.e("BudsService", "Stopping: RECORD_AUDIO permission missing for microphone FGS")
            stopSelf()
            return
        }

        triggerManager.startMediaSession()
        audioRouter.refreshBluetoothProfileName()
        serviceScope.launch(Dispatchers.IO) {
            AppAndDeviceTools.warmLauncherCache(this@BudsService)
        }
        wasBudsConnected = audioRouter.isEarbudsConnected()
        audioDeviceCb = audioRouter.registerDeviceCallback {
            val nowConnected = audioRouter.isEarbudsConnected()
            if (nowConnected && !wasBudsConnected) {
                wasBudsConnected = true
                greetedThisConnection = false
                audioRouter.refreshBluetoothProfileName {
                    greetUserOnBudsConnect()
                }
            } else if (!nowConnected) {
                wasBudsConnected = false
                greetedThisConnection = false
            }
        }
        registerAudioModeObserver()
        updateState {
            it.copy(
                running = true,
                phase = VoicePhase.IDLE,
                micActive = false,
                lastError = "",
            )
        }
        applySuperpowerSettings()
        CheviLogger.i("BudsService", "BudsService started cleanly")
    }

    private fun greetUserOnBudsConnect() {
        if (greetedThisConnection || !audioRouter.isEarbudsConnected()) return
        if (_uiState.value.phase != VoicePhase.IDLE) return
        if (isBusyWithExternalCall()) return
        greetedThisConnection = true
        val s = settingsStore.current()
        val diag = audioRouter.getDiagnostics()
        val budsLabel = diag.connectedBudsName ?: "Your earbuds"
        val greeting = if (s.userName.isNotBlank()) {
            "Welcome ${s.userName}! $budsLabel connected. Tap anytime to talk."
        } else {
            "Welcome! $budsLabel connected. Tap anytime to talk."
        }
        CheviLogger.i("BudsService", "Speaking welcome greeting: $greeting")
        updateState { it.copy(lastAssistantText = greeting) }
        speakNeuralOrFallback(greeting, CheviLanguage.ENGLISH)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!ensureForegroundStarted()) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                CheviLogger.i("BudsService", "Stop requested")
                cancelActiveTurn()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TALK -> {
                val src = intent.getStringExtra(EXTRA_SOURCE) ?: "button"
                TriggerManager.recordTrigger(src)
                onTalkTriggered(src)
            }
            ACTION_TOGGLE_MUTE -> {
                val nextMuted = !_uiState.value.liveCallMuted
                liveAudioEngine.setMuted(nextMuted)
                updateState { it.copy(liveCallMuted = nextMuted) }
                refreshNotification()
            }
            ACTION_END_CALL -> {
                stopLiveCall()
            }
            ACTION_START_LIVE_CALL -> {
                if (_uiState.value.liveCallActive) {
                    stopLiveCall()
                } else {
                    startLiveCall()
                }
            }
            ACTION_TEXT_PROMPT -> {
                val promptText = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
                if (promptText.isNotBlank()) {
                    val settings = settingsStore.current()
                    if (_uiState.value.liveCallActive) {
                        appendChat(isUser = true, text = promptText)
                        updateState { it.copy(lastUserText = promptText, lastError = "") }
                        geminiLiveClient.sendClientText(promptText)
                    } else if (!settings.quickOneShotDefault &&
                        settings.provider == LlmProvider.GEMINI_DIRECT &&
                        settings.useRealtimeCallMode &&
                        settings.debugApiKey.isNotBlank()
                    ) {
                        appendChat(isUser = true, text = promptText)
                        updateState { it.copy(lastUserText = promptText, lastError = "") }
                        startLiveCall(initialPrompt = promptText)
                    } else {
                        cancelActiveTurn()
                        val lang = LanguageDetector.detectUserLanguage(promptText, settings.preferredSpeechLang)
                        appendChat(isUser = true, text = promptText)
                        updateState {
                            it.copy(
                                phase = VoicePhase.THINKING,
                                lastUserText = promptText,
                                lastError = "",
                                activeLanguage = lang,
                            )
                        }
                        refreshNotification()
                        runBrainTurn(promptText, lang)
                    }
                }
            }
            ACTION_CLEAR_CHAT -> {
                memoryStore.clear()
                updateState { it.copy(chatHistory = emptyList(), lastUserText = "", lastAssistantText = "", lastError = "") }
            }
            ACTION_ANNOUNCE -> {
                val msg = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
                if (msg.isNotBlank()) {
                    if (_uiState.value.liveCallActive) {
                        geminiLiveClient.sendClientText("Announce this briefly to the user right now: $msg")
                    } else if (_uiState.value.phase == VoicePhase.IDLE && !CallCoPilotManager.isExternalCallActive(this, loomHoldsCommAudio = false)) {
                        speakNeuralOrFallback(msg, CheviLanguage.ENGLISH)
                    }
                }
            }
            ACTION_EXTERNAL_CALL_CHANGED -> {
                handleExternalCallStateSync()
            }
            ACTION_TOGGLE_MEETING_SCRIBE -> {
                if (MeetingNotesHelper.isRecording()) {
                    updateState { it.copy(partialUserText = "Summarizing meeting notes...") }
                    refreshNotification()
                    serviceScope.launch {
                        val summary = withContext(Dispatchers.IO) {
                            MeetingNotesHelper.stopAndSummarize(this@BudsService)
                        }
                        appendChat(isUser = false, text = summary)
                        updateState { it.copy(partialUserText = "", lastAssistantText = summary) }
                        refreshNotification()
                        speakNeuralOrFallback(summary, settingsStore.current().preferredSpeechLang.let { LanguageDetector.fromSetting(it) })
                    }
                } else {
                    if (::wakeAndShake.isInitialized) wakeAndShake.setWakePhrasePaused(true)
                    val msg = MeetingNotesHelper.startRecording(this)
                    updateState {
                        it.copy(
                            partialUserText = if (MeetingNotesHelper.isRecording()) "Recording meeting key points..." else "",
                            lastAssistantText = msg,
                        )
                    }
                    refreshNotification()
                    android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_PREVIEW_VOICE -> {
                val sample = "Hey buddy! This is my natural voice inside your earbuds."
                if (_uiState.value.liveCallActive) {
                    geminiLiveClient.sendClientText("Say warmly: $sample")
                } else {
                    speakNeuralOrFallback(sample, CheviLanguage.ENGLISH)
                }
            }
            ACTION_RECONNECT_LIVE -> {
                if (_uiState.value.liveCallActive) {
                    startLiveCall(initialPrompt = "You just switched to your new voice. Say a super short 1-sentence cheerful hi to confirm how you sound now.")
                }
            }
            ACTION_REFRESH_FEATURES -> {
                applySuperpowerSettings()
            }
            ACTION_SEND_LIVE_INSTRUCTION -> {
                val msg = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
                if (msg.isNotBlank() && _uiState.value.liveCallActive) {
                    geminiLiveClient.sendClientText(msg)
                }
            }
            ACTION_SPEAK_TRANSLATION -> {
                val phrase = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
                val targetLang = intent.getStringExtra(EXTRA_SOURCE).orEmpty().lowercase()
                if (phrase.isNotBlank()) {
                    val lang = when {
                        "te" in targetLang -> CheviLanguage.TELUGU
                        "hi" in targetLang -> CheviLanguage.HINDI
                        else -> CheviLanguage.ENGLISH
                    }
                    speechOutput.speakImmediate(phrase, lang) {}
                }
            }
            Intent.ACTION_MEDIA_BUTTON -> {
                triggerManager.handleMediaButtonIntent(intent)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        cancelActiveTurn()
        unregisterAudioModeObserver()
        audioDeviceCb?.let { audioRouter.unregisterDeviceCallback(it) }
        audioDeviceCb = null
        audioRouter.endVoiceInputAndRestoreMedia()
        if (::triggerManager.isInitialized) triggerManager.release()
        if (::floatingHud.isInitialized) floatingHud.hide()
        if (::wakeAndShake.isInitialized) wakeAndShake.release()
        if (::speechInput.isInitialized) speechInput.destroy()
        if (::speechOutput.isInitialized) speechOutput.shutdown()
        serviceScope.cancel()
        updateState {
            it.copy(
                running = false,
                phase = VoicePhase.STOPPED,
                micActive = false,
                pendingQuestion = null,
            )
        }
        CheviLogger.i("BudsService", "BudsService destroyed")
        super.onDestroy()
    }

    private fun onTalkTriggered(source: String) {
        if (isBusyWithExternalCall()) {
            CheviLogger.i("BudsService", "Ignoring trigger ($source) while user is on a phone/WhatsApp call")
            return
        }
        val currentPhase = _uiState.value.phase
        CheviLogger.i("BudsService", "Talk triggered from $source (phase=$currentPhase)")

        if (currentPhase == VoicePhase.LIVE_CALL) {
            stopLiveCall()
            return
        }

        // Tap while listening -> cancel cleanly and return to idle.
        if (currentPhase == VoicePhase.LISTENING) {
            wavRecorder.cancel()
            speechInput.cancel()
            audioRouter.endVoiceInputAndRestoreMedia()
            updateState { it.copy(phase = VoicePhase.IDLE, micActive = false, partialUserText = "") }
            refreshNotification()
            return
        }

        // Tap while Chevi is speaking or thinking -> interrupt immediately and listen again.
        if (currentPhase == VoicePhase.SPEAKING || currentPhase == VoicePhase.THINKING || speechOutput.isSpeaking.value) {
            CheviLogger.i("BudsService", "Interrupting current response to listen again")
            cancelActiveTurn()
        }

        val settings = settingsStore.current()
        if (usageTracker.isFreeQuotaReached(settings.dailyVoiceLimitMinutes) && !settings.useDebugDirectApi) {
            val msg = "You've reached today's free voice limit. Adjust limit or switch plan in settings."
            speakError(msg, CheviLanguage.ENGLISH)
            return
        }

        if (!settings.quickOneShotDefault && settings.provider == LlmProvider.GEMINI_DIRECT && settings.useRealtimeCallMode) {
            startLiveCall()
            return
        }

        startListeningTurn(settings.preferredSpeechLang, settings.preferBluetoothMic, isFollowUp = false)
    }

    private fun startLiveCall(initialPrompt: String? = null) {
        stopNeuralSpeech()
        if (::wakeAndShake.isInitialized) wakeAndShake.setWakePhrasePaused(true)
        activeTurnJob?.cancel()
        val settings = settingsStore.current()
        if (settings.debugApiKey.replace(Regex("\\s+"), "").isBlank()) {
            speakError("Please enter your Gemini API key in Settings first.", CheviLanguage.ENGLISH)
            return
        }

        activeTurnJob = serviceScope.launch {
            val liveInputTranscript = StringBuilder()
            val liveOutputTranscript = StringBuilder()
            speechOutput.stop()
            liveAudioEngine.stopAll()

            updateState {
                it.copy(
                    phase = VoicePhase.LIVE_CALL,
                    liveCallActive = true,
                    liveCallMuted = false,
                    micActive = true,
                    partialUserText = "Connecting live call...",
                    lastError = "",
                )
            }
            refreshNotification()

            var liveModel = settings.liveModelName.trim()
            if (liveModel.isBlank()) {
                when (val check = GeminiLlmClient.fetchAvailableModels(settings.debugApiKey)) {
                    is GeminiLlmClient.ModelCheckResult.Connected -> {
                        liveModel = check.liveModels.firstOrNull() ?: ""
                        if (liveModel.isNotBlank()) {
                            settingsStore.update { it.copy(liveModelName = liveModel) }
                        }
                    }
                    is GeminiLlmClient.ModelCheckResult.Failed -> {
                        stopLiveCall(error = check.reason)
                        return@launch
                    }
                }
            }
            if (liveModel.isBlank()) {
                liveModel = "gemini-3.8-live"
                CheviLogger.w("BudsService", "No bidiGenerateContent model listed; trying default $liveModel")
            }

            val btRouted = audioRouter.beginVoiceInput(settings.preferBluetoothMic)
            if (btRouted) delay(450L)
            liveAudioEngine.setMuted(false)
            liveAudioEngine.startPlayback(useVoiceCommAttributes = btRouted)

            val callStartedMs = System.currentTimeMillis()
            var loggedFirstAudio = false
            var pendingLiveConfirmKey: String? = null
            var lastLiveToolKey: String? = null
            var lastLiveToolAtMs = 0L
            var lastLiveToolResult = ""
            geminiLiveClient.connect(
                apiKey = settings.debugApiKey,
                model = liveModel,
                voiceName = settings.liveVoiceName,
                systemPrompt = agentBrain.buildLiveSystemPrompt(settings),
                tools = toolRegistry.toAnthropicToolsJson(),
            ) { ev ->
                serviceScope.launch {
                    when (ev) {
                        is LiveServerEvent.SetupComplete -> {
                            CheviLogger.i("BudsService", "Gemini Live call connected ($liveModel)")
                            updateState { it.copy(partialUserText = "Live Call Active — Speak anytime") }
                            refreshNotification()
                            val greetPrompt = if (!initialPrompt.isNullOrBlank()) {
                                "The user just asked: \"$initialPrompt\". Use any needed tool right away and answer warmly."
                            } else if (settings.userName.isNotBlank()) {
                                "Say a super short 1-sentence lively greeting to ${settings.userName} and ask how they're doing."
                            } else {
                                "Say a super short 1-sentence lively greeting and ask what's up."
                            }
                            geminiLiveClient.sendClientText(greetPrompt)
                            liveAudioEngine.startCapture(
                                scope = serviceScope,
                                useVoiceCommSource = btRouted,
                                onPcmChunk16k = { pcm -> geminiLiveClient.sendPcm16k(pcm) },
                                onRms = { rms -> updateState { it.copy(micRmsDb = rms) } },
                                onError = { err -> stopLiveCall(error = err) },
                            )
                        }

                        is LiveServerEvent.AudioOut24k -> {
                            if (!loggedFirstAudio) {
                                loggedFirstAudio = true
                                CheviLogger.i("BudsService", "Receiving 24kHz Gemini Live audio (${ev.pcmBytes.size} bytes)")
                            }
                            liveAudioEngine.writePlaybackPcm(ev.pcmBytes)
                        }

                        is LiveServerEvent.Interrupted -> {
                            liveAudioEngine.flushPlayback()
                            if (liveOutputTranscript.isNotEmpty()) {
                                appendChat(isUser = false, text = liveOutputTranscript.toString())
                                liveOutputTranscript.clear()
                            }
                        }

                        is LiveServerEvent.InputTranscript -> {
                            liveInputTranscript.append(ev.text)
                            updateState { it.copy(partialUserText = liveInputTranscript.toString().trim()) }
                        }

                        is LiveServerEvent.OutputTranscript -> {
                            if (liveInputTranscript.isNotEmpty()) {
                                val u = liveInputTranscript.toString().trim()
                                appendChat(isUser = true, text = u)
                                updateState { it.copy(lastUserText = u) }
                                liveInputTranscript.clear()
                            }
                            liveOutputTranscript.append(ev.text)
                            val a = liveOutputTranscript.toString().trim()
                            updateState { it.copy(lastAssistantText = a, partialUserText = "Live Call Active") }
                        }

                        is LiveServerEvent.TurnComplete -> {
                            if (liveInputTranscript.isNotEmpty()) {
                                appendChat(isUser = true, text = liveInputTranscript.toString().trim())
                                liveInputTranscript.clear()
                            }
                            if (liveOutputTranscript.isNotEmpty()) {
                                val a = liveOutputTranscript.toString().trim()
                                appendChat(isUser = false, text = a)
                                updateState { it.copy(lastAssistantText = a) }
                                liveOutputTranscript.clear()
                            }
                        }

                        is LiveServerEvent.ToolCall -> {
                            val def = toolRegistry.get(ev.name)
                            val callKey = "${ev.name}:${ev.args}"
                            val nowMs = System.currentTimeMillis()
                            if (callKey == lastLiveToolKey && nowMs - lastLiveToolAtMs < 2200L) {
                                geminiLiveClient.sendToolResponse(ev.id, ev.name, lastLiveToolResult)
                            } else {
                                val s = settingsStore.current()
                                val forceStrict = SecurityGuard.shouldRequireStrictConfirmation(ev.name, s.strictActionGuard)
                                val needsConfirm = def != null && def.shouldConfirm(ev.args) && (!s.fastMode || forceStrict)
                                val result = if (needsConfirm && pendingLiveConfirmKey != callKey) {
                                    pendingLiveConfirmKey = callKey
                                    val prompt = def?.confirmationPrompt?.invoke(ev.args)
                                        ?: "Confirm with the user before running ${ev.name}."
                                    "CONFIRMATION_REQUIRED: Ask the user verbally '$prompt'. If they say yes, call ${ev.name} again with the exact same arguments."
                                } else {
                                    pendingLiveConfirmKey = null
                                    withContext(Dispatchers.IO) {
                                        toolRegistry.execute(this@BudsService, ev.name, ev.args)
                                    }.also { res ->
                                        lastLiveToolKey = callKey
                                        lastLiveToolAtMs = System.currentTimeMillis()
                                        lastLiveToolResult = res
                                    }
                                }
                                geminiLiveClient.sendToolResponse(ev.id, ev.name, result)
                            }
                        }

                        is LiveServerEvent.ClosedOrError -> {
                            val elapsed = (System.currentTimeMillis() - callStartedMs).coerceAtLeast(1000L)
                            usageTracker.recordTurn(elapsed)
                            stopLiveCall(error = if (ev.isError) ev.reason else null)
                        }
                    }
                }
            }
        }
    }

    private fun stopLiveCall(error: String? = null) {
        geminiLiveClient.close()
        liveAudioEngine.stopAll()
        audioRouter.endVoiceInputAndRestoreMedia()
        updateState {
            it.copy(
                phase = VoicePhase.IDLE,
                liveCallActive = false,
                liveCallMuted = false,
                micActive = false,
                micRmsDb = 0f,
                partialUserText = "",
                lastError = error ?: it.lastError,
            )
        }
        refreshNotification()
        if (::wakeAndShake.isInitialized) {
            wakeAndShake.setWakePhrasePaused(false)
        }
        if (!error.isNullOrBlank()) {
            CheviLogger.e("BudsService", "Live call ended with error: $error")
        } else {
            CheviLogger.i("BudsService", "Live call ended cleanly")
        }
    }

    private fun isBusyWithExternalCall(): Boolean =
        CallCoPilotManager.isExternalCallActive(this, audioRouter.isHoldingCommAudio())

    private fun handleExternalCallStateSync() {
        if (isBusyWithExternalCall()) {
            CheviLogger.i("BudsService", "Phone/WhatsApp call active — pausing Loom wake mic, shake & speech")
            if (_uiState.value.phase != VoicePhase.IDLE) {
                cancelActiveTurn()
                updateState { it.copy(phase = VoicePhase.IDLE) }
            }
            applySuperpowerSettings()
            refreshNotification()
        } else {
            serviceScope.launch {
                kotlinx.coroutines.delay(900L)
                if (!isBusyWithExternalCall()) {
                    CheviLogger.i("BudsService", "Call ended — restoring Loom standby triggers")
                    applySuperpowerSettings()
                    refreshNotification()
                }
            }
        }
    }

    private fun registerAudioModeObserver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val am = getSystemService(AudioManager::class.java) ?: return
                val listener = AudioManager.OnModeChangedListener {
                    serviceScope.launch { handleExternalCallStateSync() }
                }
                am.addOnModeChangedListener(mainExecutor, listener)
                audioModeListener = listener
            }
        }
    }

    private fun unregisterAudioModeObserver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val l = audioModeListener as? AudioManager.OnModeChangedListener ?: return
            runCatching { getSystemService(AudioManager::class.java)?.removeOnModeChangedListener(l) }
            audioModeListener = null
        }
    }

    private fun applySuperpowerSettings() {
        val s = settingsStore.current()
        val callBusy = isBusyWithExternalCall()
        val shielded = s.privacyShieldEnabled
        if (::floatingHud.isInitialized) {
            if (!shielded && s.floatingHudEnabled) floatingHud.show() else floatingHud.hide()
        }
        if (::wakeAndShake.isInitialized) {
            wakeAndShake.setShakeEnabled(!shielded && !callBusy && s.shakeToTalkEnabled)
            val busy = callBusy || _uiState.value.phase != VoicePhase.IDLE
            wakeAndShake.setWakePhraseEnabled(!shielded && s.wakePhraseEnabled, currentlyBusy = busy)
        }
    }

    private fun startListeningTurn(
        preferredLangSetting: String,
        preferBtMic: Boolean,
        isFollowUp: Boolean = false,
    ) {
        if (::wakeAndShake.isInitialized) wakeAndShake.setWakePhrasePaused(true)
        activeTurnJob?.cancel()
        activeTurnJob = serviceScope.launch {
            updateState {
                it.copy(
                    phase = VoicePhase.LISTENING,
                    micActive = true,
                    partialUserText = "",
                    lastError = "",
                )
            }
            refreshNotification()

            val settings = settingsStore.current()
            val canUseDirectVad = settings.useDirectMicVad &&
                (settings.provider == LlmProvider.GEMINI_DIRECT || settings.provider == LlmProvider.GROQ_DIRECT)

            val btRouted = audioRouter.beginVoiceInput(preferBtMic)
            if (btRouted) {
                // Give Bluetooth HFP/SCO enough time to open so the first words aren't clipped.
                delay(550L)
            }

            if (canUseDirectVad) {
                val recResult = wavRecorder.recordTurn(
                    useVoiceCommSource = btRouted,
                    onReady = {
                        updateState { it.copy(partialUserText = "Speak after beep...") }
                    },
                    onRms = { rms ->
                        updateState { it.copy(micRmsDb = rms) }
                    },
                )
                audioRouter.endVoiceInputAndRestoreMedia()
                if (btRouted) delay(320L)
                handleDirectAudioResult(recResult, preferredLangSetting, isFollowUp, btRouted)
                return@launch
            }

            val langTag = LanguageDetector.resolveSpeechRecognizerTag(preferredLangSetting)
            speechInput.startListening(
                languageTag = langTag,
                onPartial = { partial ->
                    updateState { it.copy(partialUserText = partial) }
                },
                onRms = { rms ->
                    updateState { it.copy(micRmsDb = rms) }
                },
                onComplete = { result ->
                    // Release Bluetooth call/SCO mode immediately so TTS plays via crisp A2DP media.
                    audioRouter.endVoiceInputAndRestoreMedia()
                    serviceScope.launch {
                        if (btRouted) delay(320L) // Allow earbuds to switch from HFP back to A2DP before TTS.
                        handleRecognitionResult(result, preferredLangSetting, isFollowUp, btRouted)
                    }
                },
            )
        }
    }

    private suspend fun handleDirectAudioResult(
        result: DirectAudioResult,
        preferredLangSetting: String,
        isFollowUp: Boolean,
        wasBtRouted: Boolean,
    ) {
        updateState { it.copy(micActive = false, micRmsDb = 0f, partialUserText = "") }
        when (result) {
            is DirectAudioResult.Cancelled -> {
                updateState { it.copy(phase = VoicePhase.IDLE) }
                refreshNotification()
            }
            is DirectAudioResult.SilenceTimeout -> {
                if (isFollowUp) {
                    CheviLogger.i("BudsService", "Live conversation timed out quietly on silence")
                    updateState { it.copy(phase = VoicePhase.IDLE) }
                    refreshNotification()
                } else {
                    val lang = LanguageDetector.fromSetting(preferredLangSetting)
                    speakError(localizedDidNotCatch(lang), lang)
                }
            }
            is DirectAudioResult.Error -> {
                if (wasBtRouted) {
                    CheviLogger.w("BudsService", "Direct BT audio failed (${result.reason}); retrying on phone mic")
                    startListeningTurn(preferredLangSetting, preferBtMic = false, isFollowUp = isFollowUp)
                } else {
                    speakError("Couldn't record audio (${result.reason}).", LanguageDetector.fromSetting(preferredLangSetting))
                }
            }
            is DirectAudioResult.Recorded -> {
                usageTracker.recordTurn(result.durationMs)
                val settings = settingsStore.current()
                val lang = LanguageDetector.fromSetting(preferredLangSetting)
                updateState {
                    it.copy(
                        phase = VoicePhase.THINKING,
                        activeLanguage = lang,
                    )
                }
                refreshNotification()

                if (settings.provider == LlmProvider.GROQ_DIRECT) {
                    val tr = OpenAiCompatibleClient.transcribeWav(
                        wavBytes = result.wavBytes,
                        apiKey = settings.debugApiKey,
                        languageHint = preferredLangSetting,
                    )
                    tr.onFailure { err ->
                        speakError("Speech transcription failed.", lang, err.message)
                    }.onSuccess { text ->
                        if (text.isBlank()) {
                            if (isFollowUp) {
                                updateState { it.copy(phase = VoicePhase.IDLE) }
                                refreshNotification()
                            } else {
                                speakError(localizedDidNotCatch(lang), lang)
                            }
                        } else {
                            val detected = LanguageDetector.detectUserLanguage(text, preferredLangSetting)
                            if (isLiveStopPhrase(text) && pendingConfirmation == null) {
                                finishLiveConversation(text, detected)
                            } else {
                                appendChat(isUser = true, text = text)
                                updateState { it.copy(lastUserText = text, activeLanguage = detected) }
                                runBrainTurn(text, detected)
                            }
                        }
                    }
                } else {
                    val b64 = Base64.encodeToString(result.wavBytes, Base64.NO_WRAP)
                    appendChat(isUser = true, text = "[Voice message]")
                    updateState { it.copy(lastUserText = "[Voice message]") }
                    runBrainAudioTurn(b64, lang)
                }
            }
        }
    }

    private fun finishLiveConversation(userText: String, detectedLang: CheviLanguage) {
        val bye = when (detectedLang) {
            CheviLanguage.TELUGU -> "సరే బడ్డీ, మళ్ళీ పిలువు."
            CheviLanguage.HINDI -> "ठीक है, जब चाहो तब टैप करो।"
            CheviLanguage.ENGLISH -> "Okay, tap anytime!"
        }
        appendChat(isUser = true, text = userText)
        appendChat(isUser = false, text = bye)
        updateState {
            it.copy(
                phase = VoicePhase.SPEAKING,
                micActive = false,
                lastUserText = userText,
                lastAssistantText = bye,
            )
        }
        refreshNotification()
        speechOutput.speakImmediate(bye, detectedLang) {
            updateState { it.copy(phase = VoicePhase.IDLE) }
            refreshNotification()
        }
    }

    private fun runBrainAudioTurn(wavBase64: String, detectedLang: CheviLanguage) {
        activeTurnJob = serviceScope.launch {
            try {
                val settings = settingsStore.current()
                val outcome = agentBrain.handleUserAudio(
                    wavBase64 = wavBase64,
                    detectedLang = detectedLang,
                    settings = settings,
                    onSpeakSentence = ::handleStreamedSentence,
                    onSlowToolFiller = ::handleSlowFiller,
                )
                handleBrainOutcome(outcome)
            } catch (_: CancellationException) {
                CheviLogger.i("BudsService", "Active audio turn cancelled by user")
            } catch (e: Exception) {
                CheviLogger.e("BudsService", "Unexpected error in audio turn", e)
                speakError("Sorry, something went wrong.", detectedLang, e.message)
            }
        }
    }

    private fun handleRecognitionResult(
        result: SpeechInputResult,
        preferredLangSetting: String,
        isFollowUp: Boolean,
        wasBtRouted: Boolean,
    ) {
        when (result) {
            is SpeechInputResult.Failure -> {
                updateState { it.copy(micActive = false, partialUserText = "") }
                if (wasBtRouted && (result.reason == FailureReason.AUDIO_ERROR || result.reason == FailureReason.NETWORK_ERROR || (!isFollowUp && result.reason == FailureReason.NO_SPEECH))) {
                    CheviLogger.w("BudsService", "BT SCO mic failed (${result.reason}); retrying once on phone mic")
                    startListeningTurn(preferredLangSetting, preferBtMic = false, isFollowUp = isFollowUp)
                    return
                }
                if (isFollowUp && result.reason == FailureReason.NO_SPEECH) {
                    // End live conversation quietly on silence after a reply.
                    CheviLogger.i("BudsService", "Live conversation timed out quietly on silence")
                    updateState { it.copy(phase = VoicePhase.IDLE) }
                    refreshNotification()
                    return
                }
                when (result.reason) {
                    FailureReason.CANCELLED -> {
                        updateState { it.copy(phase = VoicePhase.IDLE) }
                        refreshNotification()
                    }
                    FailureReason.NO_SPEECH -> {
                        val lang = LanguageDetector.fromSetting(preferredLangSetting)
                        speakError(localizedDidNotCatch(lang), lang)
                    }
                    FailureReason.NETWORK_ERROR -> {
                        val lang = LanguageDetector.fromSetting(preferredLangSetting)
                        speakError("No internet for speech recognition.", lang)
                    }
                    FailureReason.UNAVAILABLE -> {
                        speakError("Speech recognition is not available on this phone.", CheviLanguage.ENGLISH)
                    }
                    FailureReason.PERMISSION_MISSING -> {
                        speakError("Microphone permission is needed.", CheviLanguage.ENGLISH)
                    }
                    FailureReason.AUDIO_ERROR, FailureReason.OTHER -> {
                        val lang = LanguageDetector.fromSetting(preferredLangSetting)
                        speakError("Couldn't access the microphone. Try again.", lang)
                    }
                }
            }

            is SpeechInputResult.Success -> {
                usageTracker.recordTurn(result.durationMs)
                val detectedLang = LanguageDetector.detectUserLanguage(result.text, preferredLangSetting)
                if (isLiveStopPhrase(result.text) && pendingConfirmation == null) {
                    val bye = when (detectedLang) {
                        CheviLanguage.TELUGU -> "సరే బడ్డీ, మళ్ళీ పిలువు."
                        CheviLanguage.HINDI -> "ठीक है, जब चाहो तब टैप करो।"
                        CheviLanguage.ENGLISH -> "Okay, tap anytime!"
                    }
                    updateState {
                        it.copy(
                            phase = VoicePhase.SPEAKING,
                            micActive = false,
                            lastUserText = result.text,
                            lastAssistantText = bye,
                        )
                    }
                    refreshNotification()
                    speechOutput.speakImmediate(bye, detectedLang) {
                        updateState { it.copy(phase = VoicePhase.IDLE) }
                        refreshNotification()
                    }
                    return
                }
                appendChat(isUser = true, text = result.text)
                updateState {
                    it.copy(
                        phase = VoicePhase.THINKING,
                        micActive = false,
                        micRmsDb = 0f,
                        partialUserText = "",
                        lastUserText = result.text,
                        activeLanguage = detectedLang,
                    )
                }
                refreshNotification()
                runBrainTurn(result.text, detectedLang)
            }
        }
    }

    private fun runBrainTurn(userText: String, detectedLang: CheviLanguage) {
        activeTurnJob = serviceScope.launch {
            try {
                val settings = settingsStore.current()
                val pending = pendingConfirmation
                val outcome = if (pending != null) {
                    pendingConfirmation = null
                    val approved = isAffirmative(userText)
                    val denied = isNegative(userText)
                    if (!approved && !denied) {
                        // User pivoted to a brand new request instead of answering yes/no.
                        agentBrain.handleUserUtterance(
                            userText = userText,
                            detectedLang = detectedLang,
                            settings = settings,
                            onSpeakSentence = ::handleStreamedSentence,
                            onSlowToolFiller = ::handleSlowFiller,
                        )
                    } else {
                        agentBrain.resolveConfirmation(
                            pending = pending,
                            approved = approved,
                            settings = settings,
                            onSpeakSentence = ::handleStreamedSentence,
                            onSlowToolFiller = ::handleSlowFiller,
                        )
                    }
                } else {
                    agentBrain.handleUserUtterance(
                        userText = userText,
                        detectedLang = detectedLang,
                        settings = settings,
                        onSpeakSentence = ::handleStreamedSentence,
                        onSlowToolFiller = ::handleSlowFiller,
                    )
                }

                handleBrainOutcome(outcome)
            } catch (_: CancellationException) {
                CheviLogger.i("BudsService", "Active brain turn cancelled by user")
            } catch (e: Exception) {
                CheviLogger.e("BudsService", "Unexpected error in brain turn", e)
                speakError("Sorry, something went wrong.", detectedLang)
            }
        }
    }

    private fun handleBrainOutcome(outcome: BrainTurnOutcome) {
        when (outcome) {
                    is BrainTurnOutcome.Completed -> {
                        if (outcome.fullReply.isNotBlank()) {
                            appendChat(isUser = false, text = outcome.fullReply)
                        }
                        updateState {
                            it.copy(
                                lastAssistantText = outcome.fullReply,
                                activeLanguage = outcome.replyLanguage,
                                pendingQuestion = null,
                            )
                        }
                        val onSpeechFinished: () -> Unit = {
                            val currentSettings = settingsStore.current()
                            val stillInTurn = _uiState.value.phase == VoicePhase.SPEAKING ||
                                _uiState.value.phase == VoicePhase.THINKING
                            if (stillInTurn && !currentSettings.quickOneShotDefault && currentSettings.liveConversationMode) {
                                serviceScope.launch {
                                    delay(300L)
                                    val phaseNow = _uiState.value.phase
                                    if (phaseNow == VoicePhase.SPEAKING || phaseNow == VoicePhase.THINKING) {
                                        startListeningTurn(
                                            currentSettings.preferredSpeechLang,
                                            currentSettings.preferBluetoothMic,
                                            isFollowUp = true,
                                        )
                                    }
                                }
                            } else if (stillInTurn) {
                                updateState { it.copy(phase = VoicePhase.IDLE) }
                                refreshNotification()
                            }
                        }
                        if (shouldUseNeuralSpeech() && outcome.fullReply.isNotBlank()) {
                            speakNeuralOrFallback(outcome.fullReply, outcome.replyLanguage, onSpeechFinished)
                        } else {
                            speechOutput.setOnAllDone(onSpeechFinished)
                        }
                    }

                    is BrainTurnOutcome.NeedsConfirmation -> {
                        pendingConfirmation = outcome.pending
                        updateState {
                            it.copy(
                                phase = VoicePhase.CONFIRMING,
                                lastAssistantText = outcome.pending.spokenQuestion,
                                pendingQuestion = outcome.pending.spokenQuestion,
                            )
                        }
                        refreshNotification()
                        speakNeuralOrFallback(outcome.pending.spokenQuestion, outcome.pending.language) {
                            // Auto-listen for yes/no right after asking confirmation!
                            if (_uiState.value.phase == VoicePhase.CONFIRMING) {
                                val s = settingsStore.current()
                                startListeningTurn(s.preferredSpeechLang, s.preferBluetoothMic)
                            }
                        }
                    }

                    is BrainTurnOutcome.Failed -> {
                        if (outcome.spokenError.isNotBlank()) {
                            speakError(outcome.spokenError, outcome.language, outcome.debugDetail)
                        } else {
                            updateState { it.copy(phase = VoicePhase.IDLE) }
                            refreshNotification()
                        }
                    }
                }
    }

    private fun handleStreamedSentence(sentence: String, lang: CheviLanguage, isFirstInTurn: Boolean) {
        updateState {
            it.copy(
                phase = VoicePhase.SPEAKING,
                activeLanguage = lang,
                lastAssistantText = if (isFirstInTurn) sentence else "${it.lastAssistantText} $sentence".trim(),
            )
        }
        refreshNotification()
        if (!shouldUseNeuralSpeech()) {
            speechOutput.enqueueSentence(sentence, lang, isFirstInTurn)
        }
    }

    private fun handleSlowFiller(filler: String, lang: CheviLanguage) {
        updateState { it.copy(phase = VoicePhase.SPEAKING) }
        refreshNotification()
        if (!shouldUseNeuralSpeech()) {
            speechOutput.speakImmediate(filler, lang)
        }
    }

    private fun shouldUseNeuralSpeech(): Boolean {
        val s = settingsStore.current()
        return s.provider == LlmProvider.GEMINI_DIRECT && s.debugApiKey.isNotBlank()
    }

    private fun stopNeuralSpeech() {
        neuralSpeechJob?.cancel()
        neuralSpeechJob = null
        neuralSpeechClient.close()
        if (!_uiState.value.liveCallActive) {
            liveAudioEngine.stopPlayback()
        }
    }

    /**
     * Speaks a short text using the exact same Gemini Live neural voices (Puck/Aoede/Kore/...)
     * even when a continuous Live Call isn't open, falling back to Android HD TTS only if offline/unavailable.
     */
    private fun speakNeuralOrFallback(
        text: String,
        fallbackLang: CheviLanguage,
        onDone: (() -> Unit)? = null,
    ) {
        val cleaned = SentenceChunker.cleanForSpeech(text)
        if (cleaned.isBlank()) {
            onDone?.invoke()
            return
        }
        val s = settingsStore.current()
        if (s.provider != LlmProvider.GEMINI_DIRECT || s.debugApiKey.isBlank() || _uiState.value.liveCallActive) {
            speechOutput.speakImmediate(cleaned, fallbackLang, onDone)
            return
        }

        stopNeuralSpeech()
        val liveModel = s.liveModelName.trim().ifBlank { "gemini-3.8-live" }
        var gotAudio = false
        var finished = false

        fun completeOnce(fallbackToTts: Boolean) {
            if (finished) return
            finished = true
            neuralSpeechJob?.cancel()
            neuralSpeechJob = null
            neuralSpeechClient.close()
            if (fallbackToTts) {
                liveAudioEngine.stopPlayback()
                speechOutput.speakImmediate(cleaned, fallbackLang, onDone)
            } else {
                serviceScope.launch {
                    delay(450L)
                    if (!_uiState.value.liveCallActive) liveAudioEngine.stopPlayback()
                    onDone?.invoke()
                }
            }
        }

        liveAudioEngine.startPlayback(useVoiceCommAttributes = false)
        neuralSpeechJob = serviceScope.launch {
            delay(12_000L)
            if (!finished) {
                CheviLogger.w("BudsService", "Neural one-shot voice timed out")
                completeOnce(fallbackToTts = !gotAudio)
            }
        }

        neuralSpeechClient.connect(
            apiKey = s.debugApiKey,
            model = liveModel,
            voiceName = s.liveVoiceName,
            systemPrompt = "You are Loom's voice narrator. Speak ONLY the exact message the user provides, naturally and warmly, without adding extra greetings or commentary.",
            tools = org.json.JSONArray(),
        ) { ev ->
            serviceScope.launch {
                when (ev) {
                    is LiveServerEvent.SetupComplete -> {
                        neuralSpeechClient.sendClientText("Speak this naturally in one short take: $cleaned")
                    }
                    is LiveServerEvent.AudioOut24k -> {
                        gotAudio = true
                        liveAudioEngine.writePlaybackPcm(ev.pcmBytes)
                    }
                    is LiveServerEvent.TurnComplete -> {
                        completeOnce(fallbackToTts = !gotAudio)
                    }
                    is LiveServerEvent.ClosedOrError -> {
                        if (!finished) completeOnce(fallbackToTts = !gotAudio)
                    }
                    else -> {}
                }
            }
        }
    }

    private fun speakError(message: String, lang: CheviLanguage, detail: String? = null) {
        updateState {
            it.copy(
                phase = VoicePhase.SPEAKING,
                micActive = false,
                lastError = if (!detail.isNullOrBlank()) "$message ($detail)" else message,
                lastAssistantText = message,
                pendingQuestion = null,
            )
        }
        refreshNotification()
        speechOutput.speakImmediate(message, lang) {
            updateState { it.copy(phase = VoicePhase.IDLE) }
            refreshNotification()
        }
    }

    private fun cancelActiveTurn() {
        stopNeuralSpeech()
        if (::wakeAndShake.isInitialized) wakeAndShake.setWakePhrasePaused(true)
        activeTurnJob?.cancel()
        activeTurnJob = null
        geminiLiveClient.close()
        liveAudioEngine.stopAll()
        wavRecorder.cancel()
        speechInput.cancel()
        speechOutput.stop()
        audioRouter.endVoiceInputAndRestoreMedia()
        updateState { it.copy(micActive = false, liveCallActive = false, liveCallMuted = false, partialUserText = "") }
    }

    private fun ensureForegroundStarted(): Boolean {
        if (foregroundStarted) return true
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasMic) return false
        return try {
            val notif = buildNotification(_uiState.value)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
                )
            } else {
                startForeground(NOTIF_ID, notif)
            }
            foregroundStarted = true
            true
        } catch (e: Exception) {
            CheviLogger.e("BudsService", "Failed to start microphone foreground service", e)
            false
        }
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Loom Earbuds Service", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Keeps earbud triggers and voice actions responsive"
            },
        )
    }

    private fun refreshNotification() {
        if (::wakeAndShake.isInitialized) {
            val s = settingsStore.current()
            val shouldPause = s.privacyShieldEnabled ||
                MeetingNotesHelper.isRecording() ||
                isBusyWithExternalCall() ||
                _uiState.value.phase != VoicePhase.IDLE
            wakeAndShake.setWakePhrasePaused(shouldPause)
        }
        if (!foregroundStarted) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(_uiState.value))
    }

    private fun buildNotification(state: ServiceUiState): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val talkPi = PendingIntent.getService(
            this,
            2,
            Intent(this, BudsService::class.java).setAction(ACTION_TALK).putExtra(EXTRA_SOURCE, "notification"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this,
            3,
            Intent(this, BudsService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = when {
            state.liveCallActive -> "Loom • Live Voice Call Active"
            state.micActive -> "Loom • Mic Active (Listening)"
            state.phase == VoicePhase.THINKING -> "Loom • Thinking..."
            state.phase == VoicePhase.SPEAKING -> "Loom • Speaking (tap buds to interrupt)"
            state.phase == VoicePhase.CONFIRMING -> "Loom • Waiting for confirmation"
            else -> "Loom • Ready for your earbuds"
        }
        val sub = when {
            state.partialUserText.isNotBlank() -> state.partialUserText
            state.micActive -> "Speak now..."
            else -> "Tap earbuds, notification Talk, or widget"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chevi_mic)
            .setContentTitle(title)
            .setContentText(sub)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(R.drawable.ic_chevi_mic, if (state.micActive) "Cancel" else "Talk", talkPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
            .build()
    }

    private fun localizedDidNotCatch(lang: CheviLanguage): String = when (lang) {
        CheviLanguage.TELUGU -> "నాకు సరిగ్గా వినిపించలేదు. మళ్ళీ చెప్పండి."
        CheviLanguage.HINDI -> "मुझे ठीक से सुनाई नहीं दिया। फिर से बोलिए।"
        CheviLanguage.ENGLISH -> "I didn't catch that. Try again."
    }

    private fun isAffirmative(text: String): Boolean {
        val tokens = text.lowercase(Locale.ROOT).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
        return tokens.any {
            it in setOf("yes", "yeah", "yep", "ok", "okay", "sure", "call", "go", "avunu", "cheyyi", "haan", "ha", "karo", "theek")
        }
    }

    private fun isNegative(text: String): Boolean {
        val tokens = text.lowercase(Locale.ROOT).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
        return tokens.any {
            it in setOf("no", "nope", "cancel", "stop", "dont", "don't", "vaddu", "ledu", "nahi", "mat", "ruk")
        }
    }

    private fun isLiveStopPhrase(text: String): Boolean {
        val norm = text.lowercase(Locale.ROOT).trim()
        return norm in setOf("bye", "goodbye", "stop", "chalu", "bas", "stop listening", "okay bye", "ok bye")
    }

    private fun appendChat(isUser: Boolean, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        updateState { s ->
            val updated = (s.chatHistory + ChatTurn(System.nanoTime(), isUser, clean)).takeLast(12)
            s.copy(chatHistory = updated)
        }
    }

    companion object {
        private const val CHANNEL_ID = "chevi_service"
        private const val NOTIF_ID = 1001
        const val ACTION_TALK = "com.chevi.app.ACTION_TALK"
        const val ACTION_STOP = "com.chevi.app.ACTION_STOP"
        const val ACTION_TOGGLE_MUTE = "com.chevi.app.ACTION_TOGGLE_MUTE"
        const val ACTION_END_CALL = "com.chevi.app.ACTION_END_CALL"
        const val ACTION_START_LIVE_CALL = "com.chevi.app.ACTION_START_LIVE_CALL"
        const val ACTION_TEXT_PROMPT = "com.chevi.app.ACTION_TEXT_PROMPT"
        const val ACTION_CLEAR_CHAT = "com.chevi.app.ACTION_CLEAR_CHAT"
        const val ACTION_ANNOUNCE = "com.chevi.app.ACTION_ANNOUNCE"
        const val ACTION_PREVIEW_VOICE = "com.chevi.app.ACTION_PREVIEW_VOICE"
        const val ACTION_RECONNECT_LIVE = "com.chevi.app.ACTION_RECONNECT_LIVE"
        const val ACTION_REFRESH_FEATURES = "com.chevi.app.ACTION_REFRESH_FEATURES"
        const val ACTION_SEND_LIVE_INSTRUCTION = "com.chevi.app.ACTION_SEND_LIVE_INSTRUCTION"
        const val ACTION_SPEAK_TRANSLATION = "com.chevi.app.ACTION_SPEAK_TRANSLATION"
        const val ACTION_EXTERNAL_CALL_CHANGED = "com.chevi.app.ACTION_EXTERNAL_CALL_CHANGED"
        const val ACTION_TOGGLE_MEETING_SCRIBE = "com.chevi.app.ACTION_TOGGLE_MEETING_SCRIBE"
        const val EXTRA_SOURCE = "trigger_source"
        const val EXTRA_TEXT = "prompt_text"

        private val _uiState = MutableStateFlow(ServiceUiState())
        val uiState: StateFlow<ServiceUiState> = _uiState.asStateFlow()

        private fun updateState(transform: (ServiceUiState) -> ServiceUiState) {
            _uiState.value = transform(_uiState.value)
        }

        fun startService(context: Context) {
            startInternal(context, null, null)
        }

        fun startTalk(context: Context, source: String) {
            startInternal(context, ACTION_TALK, source)
        }

        fun toggleLiveMute(context: Context) {
            val intent = Intent(context, BudsService::class.java).setAction(ACTION_TOGGLE_MUTE)
            runCatching { context.startService(intent) }
        }

        fun endLiveCall(context: Context) {
            val intent = Intent(context, BudsService::class.java).setAction(ACTION_END_CALL)
            runCatching { context.startService(intent) }
        }

        fun startLiveCallMode(context: Context) {
            startInternal(context, ACTION_START_LIVE_CALL, "live_call_btn")
        }

        fun sendTextPrompt(context: Context, text: String) {
            val intent = Intent(context, BudsService::class.java)
                .setAction(ACTION_TEXT_PROMPT)
                .putExtra(EXTRA_TEXT, text)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
            }
        }

        fun clearChat(context: Context) {
            val intent = Intent(context, BudsService::class.java).setAction(ACTION_CLEAR_CHAT)
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun announceInEarbuds(context: Context, text: String) {
            if (!_uiState.value.running) return
            val intent = Intent(context, BudsService::class.java)
                .setAction(ACTION_ANNOUNCE)
                .putExtra(EXTRA_TEXT, text)
            runCatching { context.startService(intent) }
        }

        fun previewNeuralVoice(context: Context) {
            startInternal(context, ACTION_PREVIEW_VOICE, null)
        }

        fun reconnectLiveForNewVoice(context: Context) {
            if (_uiState.value.liveCallActive) {
                runCatching {
                    context.startService(Intent(context, BudsService::class.java).setAction(ACTION_RECONNECT_LIVE))
                }
            }
        }

        fun refreshSuperpowers(context: Context) {
            if (_uiState.value.running) {
                runCatching {
                    context.startService(Intent(context, BudsService::class.java).setAction(ACTION_REFRESH_FEATURES))
                }
            }
        }

        fun sendLiveInstruction(context: Context, instruction: String) {
            if (_uiState.value.liveCallActive) {
                runCatching {
                    context.startService(
                        Intent(context, BudsService::class.java)
                            .setAction(ACTION_SEND_LIVE_INSTRUCTION)
                            .putExtra(EXTRA_TEXT, instruction),
                    )
                }
            }
        }

        fun speakTranslatedAloud(context: Context, phrase: String, targetLang: String) {
            runCatching {
                context.startService(
                    Intent(context, BudsService::class.java)
                        .setAction(ACTION_SPEAK_TRANSLATION)
                        .putExtra(EXTRA_TEXT, phrase)
                        .putExtra(EXTRA_SOURCE, targetLang),
                )
            }
        }

        fun notifyExternalCallChanged(context: Context) {
            if (_uiState.value.running) {
                runCatching {
                    context.startService(
                        Intent(context, BudsService::class.java).setAction(ACTION_EXTERNAL_CALL_CHANGED),
                    )
                }
            }
        }

        fun toggleMeetingScribe(context: Context) {
            startInternal(context, ACTION_TOGGLE_MEETING_SCRIBE, "hud_notes")
        }

        fun stop(context: Context) {
            val intent = Intent(context, BudsService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }

        private fun startInternal(context: Context, action: String?, source: String?) {
            val intent = Intent(context, BudsService::class.java).apply {
                if (action != null) this.action = action
                if (source != null) putExtra(EXTRA_SOURCE, source)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    CheviLogger.e("BudsService", "Android 14 FGS start blocked from background", e)
                } else {
                    CheviLogger.e("BudsService", "Failed to start BudsService", e)
                }
            }
        }
    }
}
