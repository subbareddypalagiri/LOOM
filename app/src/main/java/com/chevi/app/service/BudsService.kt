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
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioFocusRequest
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
import com.chevi.app.audio.LoomEarcon
import com.chevi.app.brain.AgentBrain
import com.chevi.app.brain.BrainTurnOutcome
import com.chevi.app.brain.GeminiLiveClient
import com.chevi.app.brain.GeminiLlmClient
import com.chevi.app.brain.LiveServerEvent
import com.chevi.app.brain.MeetingNotesHelper
import com.chevi.app.brain.OpenAiCompatibleClient
import com.chevi.app.brain.PendingConfirmation
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.CheviSettings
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
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors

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
    val recentActions: List<String> = emptyList(),
)

/**
 * Foreground voice-session service orchestrating earbud triggers, Bluetooth audio
 * routing, single-turn SpeechRecognizer, streaming LLM brain, and sentence-level TTS.
 * Never holds wake locks when idle and releases SpeechRecognizer after every turn.
 */
class BudsService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val playbackDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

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
    private var pendingReconnectJob: Job? = null

    @Volatile
    private var liveSessionGeneration: Long = 0L

    @Volatile
    private var neuralSpeechGeneration: Long = 0L
    private val liveToolMutex = Mutex()
    private var pendingConfirmation: PendingConfirmation? = null
    private var audioDeviceCb: AudioDeviceCallback? = null
    private var liveFocusRequest: AudioFocusRequest? = null
    private var audioModeListener: Any? = null
    private var wasBudsConnected = false
    private var greetedThisConnection = false
    private var lastBudsDisconnectedAtMs = 0L
    private var lastGreetedAtMs = 0L

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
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
        TriggerManager.lectureControls = object : TriggerManager.LectureMediaControls {
            override fun isActive(): Boolean =
                com.chevi.app.learn.LearnAudioPlayer.get(this@BudsService).state.value.isPlaying

            override fun onTogglePlayPause() {
                val player = com.chevi.app.learn.LearnAudioPlayer.get(this@BudsService)
                player.togglePauseResume()
                val s = player.state.value
                triggerManager.updatePlaybackState(s.isPlaying && !s.isPaused)
            }

            override fun onNext() {
                com.chevi.app.learn.LearnAudioPlayer.get(this@BudsService).skipNextSub()
            }

            override fun onPrevious() {
                com.chevi.app.learn.LearnAudioPlayer.get(this@BudsService).skipPrevSub()
            }
        }
        audioRouter.refreshBluetoothProfileName()
        serviceScope.launch(Dispatchers.IO) {
            AppAndDeviceTools.warmLauncherCache(this@BudsService)
        }
        wasBudsConnected = audioRouter.isEarbudsConnected()
        audioDeviceCb = audioRouter.registerDeviceCallback {
            val nowConnected = audioRouter.isEarbudsConnected()
            val nowMs = System.currentTimeMillis()
            if (nowConnected && !wasBudsConnected) {
                wasBudsConnected = true
                // Only treat as a fresh earbuds connect if disconnected continuously for >= 6s.
                if (lastBudsDisconnectedAtMs > 0L && (nowMs - lastBudsDisconnectedAtMs) >= 6000L) {
                    greetedThisConnection = false
                }
                applySuperpowerSettings()
                audioRouter.refreshBluetoothProfileName {
                    greetUserOnBudsConnect()
                }
            } else if (!nowConnected && wasBudsConnected) {
                wasBudsConnected = false
                lastBudsDisconnectedAtMs = nowMs
                // Earbuds disconnect safety: immediately pause audio lecture & end Live Call so private replies don't blast on speaker.
                runCatching { com.chevi.app.learn.LearnAudioPlayer.get(this@BudsService).stop("Paused — earbuds disconnected") }
                if (_uiState.value.liveCallActive) {
                    recordAction("Auto-paused Live Call (earbuds disconnected)")
                    stopLiveCall(error = "Paused — earbuds disconnected")
                }
                applySuperpowerSettings()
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
        val nowMs = System.currentTimeMillis()
        if (greetedThisConnection || (lastGreetedAtMs > 0L && nowMs - lastGreetedAtMs < 60_000L)) return
        if (!audioRouter.isEarbudsConnected()) return
        if (_uiState.value.phase != VoicePhase.IDLE) return
        if (isBusyWithExternalCall()) return
        greetedThisConnection = true
        lastGreetedAtMs = nowMs
        val s = settingsStore.current()
        val diag = audioRouter.getDiagnostics()
        val budsLabel = diag.connectedBudsName ?: "Earbuds"
        val greeting = if (s.userName.isNotBlank()) {
            "Hey ${s.userName}, $budsLabel connected."
        } else {
            "$budsLabel connected."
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
                LoomEarcon.play(LoomEarcon.Cue.MUTED, settingsStore.current().earconEnabled)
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
                scheduleLiveVoiceReconnect()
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
                    speakNeuralOrFallback(phrase, lang)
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
        pendingReconnectJob?.cancel()
        cancelActiveTurn()
        unregisterAudioModeObserver()
        audioDeviceCb?.let { audioRouter.unregisterDeviceCallback(it) }
        audioDeviceCb = null
        audioRouter.endVoiceInputAndRestoreMedia()
        TriggerManager.lectureControls = null
        if (::triggerManager.isInitialized) triggerManager.release()
        if (::floatingHud.isInitialized) floatingHud.hide()
        if (::wakeAndShake.isInitialized) wakeAndShake.release()
        if (::speechInput.isInitialized) speechInput.destroy()
        if (::speechOutput.isInitialized) speechOutput.shutdown()
        serviceScope.cancel()
        playbackDispatcher.close()
        if (activeInstance === this) activeInstance = null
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
        if (currentPhase == VoicePhase.SPEAKING || currentPhase == VoicePhase.THINKING || speechOutput.isSpeaking.value || neuralSpeechJob?.isActive == true) {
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

    private suspend fun resolveLiveModel(settings: CheviSettings): Result<String> {
        val saved = settings.liveModelName.trim()
        if (saved.isNotBlank()) return Result.success(saved)
        return when (val check = GeminiLlmClient.fetchAvailableModels(settings.debugApiKey)) {
            is GeminiLlmClient.ModelCheckResult.Connected -> {
                val picked = check.liveModels.firstOrNull().orEmpty()
                if (picked.isNotBlank()) {
                    settingsStore.update { it.copy(liveModelName = picked) }
                    Result.success(picked)
                } else {
                    Result.failure(IllegalStateException("No Gemini Live audio model available for this API key"))
                }
            }
            is GeminiLlmClient.ModelCheckResult.Failed -> Result.failure(IllegalStateException(check.reason))
        }
    }

    private fun scheduleLiveVoiceReconnect() {
        if (!_uiState.value.liveCallActive) return
        pendingReconnectJob?.cancel()
        pendingReconnectJob = serviceScope.launch {
            delay(240L)
            if (_uiState.value.liveCallActive) {
                val voice = settingsStore.current().liveVoiceName
                startLiveCall(
                    initialPrompt = "You just switched to the $voice voice. Say a super short 1-sentence cheerful hi confirming your new voice.",
                )
            }
        }
    }

    private fun startLiveCall(initialPrompt: String? = null) {
        pendingReconnectJob?.cancel()
        pendingReconnectJob = null
        stopNeuralSpeech()
        if (::wakeAndShake.isInitialized) wakeAndShake.setWakePhrasePaused(true)
        activeTurnJob?.cancel()
        val myGen = ++liveSessionGeneration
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

            val liveModelRes = resolveLiveModel(settings)
            if (!isGenerationCurrent(myGen, liveSessionGeneration)) return@launch
            val liveModel = liveModelRes.getOrElse { err ->
                stopLiveCall(error = err.message ?: "Live model unavailable")
                return@launch
            }

            val alreadyHoldingBt = audioRouter.isHoldingCommAudio()
            val btRouted = audioRouter.beginVoiceInput(settings.preferBluetoothMic)
            if (btRouted && !alreadyHoldingBt) {
                delay(450L)
                if (!isGenerationCurrent(myGen, liveSessionGeneration)) return@launch
            }
            liveAudioEngine.setMuted(false)
            requestLiveCallAudioFocus()
            liveAudioEngine.startPlayback(useVoiceCommAttributes = btRouted)

            val callStartedMs = System.currentTimeMillis()
            var loggedFirstAudio = false
            var isLessonStreamActive = false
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
                serviceScope.launch(block = liveEv@{
                    if (!isGenerationCurrent(myGen, liveSessionGeneration)) return@liveEv
                    when (ev) {
                        is LiveServerEvent.SetupComplete -> {
                            CheviLogger.i("BudsService", "Gemini Live call connected ($liveModel, voice=${settings.liveVoiceName})")
                            LoomEarcon.play(LoomEarcon.Cue.LIVE_CONNECT, settings.earconEnabled)
                            recordAction("Started Live Call (${settings.liveVoiceName})")
                            updateState { it.copy(partialUserText = "Live Call Active — Speak anytime") }
                            refreshNotification()
                            val greetPrompt = if (!initialPrompt.isNullOrBlank()) {
                                initialPrompt
                            } else if (settings.userName.isNotBlank()) {
                                "Say only 'Hey ${settings.userName}, ready.' and wait silently for their command — no questions."
                            } else {
                                "Say only 'Ready.' and wait silently for the user's command — no questions."
                            }
                            geminiLiveClient.sendClientText(greetPrompt)
                            liveAudioEngine.startCapture(
                                scope = serviceScope,
                                useVoiceCommSource = btRouted,
                                usingHeadsetHint = btRouted || audioRouter.isEarbudsConnected(),
                                onPcmChunk16k = { pcm ->
                                    if (isGenerationCurrent(myGen, liveSessionGeneration)) {
                                        geminiLiveClient.sendPcm16k(pcm)
                                    }
                                },
                                onRms = { rms ->
                                    if (isGenerationCurrent(myGen, liveSessionGeneration)) {
                                        updateState { it.copy(micRmsDb = rms) }
                                    }
                                },
                                onError = { err ->
                                    if (isGenerationCurrent(myGen, liveSessionGeneration)) {
                                        stopLiveCall(error = err)
                                    }
                                },
                            )
                        }

                        is LiveServerEvent.AudioOut24k -> {
                            if (!loggedFirstAudio) {
                                loggedFirstAudio = true
                                CheviLogger.i("BudsService", "Receiving 24kHz Gemini Live audio (${ev.pcmBytes.size} bytes)")
                            }
                            withContext(playbackDispatcher) {
                                if (isGenerationCurrent(myGen, liveSessionGeneration)) {
                                    liveAudioEngine.writePlaybackPcm(ev.pcmBytes)
                                }
                            }
                        }

                        is LiveServerEvent.Interrupted -> {
                            liveAudioEngine.flushPlayback()
                            if (liveOutputTranscript.isNotEmpty()) {
                                appendChat(isUser = false, text = liveOutputTranscript.toString())
                                liveOutputTranscript.clear()
                            }
                            if (isLessonStreamActive) {
                                com.chevi.app.learn.LearnStore.get(this@BudsService).finalizeLiveTranscript(interrupted = true)
                                isLessonStreamActive = false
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
                            val learnStore = com.chevi.app.learn.LearnStore.get(this@BudsService)
                            if (isLessonStreamActive || learnStore.isLessonTurnActive()) {
                                learnStore.appendLiveTranscript(ev.text, replaceAll = false)
                            }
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
                            if (isLessonStreamActive || com.chevi.app.learn.LearnStore.get(this@BudsService).isLessonTurnActive()) {
                                com.chevi.app.learn.LearnStore.get(this@BudsService).finalizeLiveTranscript(interrupted = false)
                                isLessonStreamActive = false
                            }
                        }

                        is LiveServerEvent.ToolCall -> {
                            liveToolMutex.withLock {
                                if (!isGenerationCurrent(myGen, liveSessionGeneration)) return@withLock
                                if (ev.name == "teach_on_board") {
                                    if (liveOutputTranscript.isNotEmpty()) {
                                        appendChat(isUser = false, text = liveOutputTranscript.toString().trim())
                                        liveOutputTranscript.clear()
                                    }
                                    isLessonStreamActive = true
                                } else if (ev.name == "learn_start_course") {
                                    isLessonStreamActive = false
                                }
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
                                            recordAction("Tool: ${ev.name.replace('_', ' ')}")
                                            lastLiveToolKey = callKey
                                            lastLiveToolAtMs = System.currentTimeMillis()
                                            lastLiveToolResult = res
                                        }
                                    }
                                    if (isGenerationCurrent(myGen, liveSessionGeneration)) {
                                        geminiLiveClient.sendToolResponse(ev.id, ev.name, result)
                                    }
                                }
                            }
                        }

                        is LiveServerEvent.ToolCallCancellation -> {
                            CheviLogger.w("BudsService", "Live tool call cancelled by server: ${ev.ids.joinToString()}")
                            activeTurnJob?.cancel()
                            activeTurnJob = null
                        }

                        is LiveServerEvent.GoAway -> {
                            CheviLogger.w("BudsService", "Gemini Live GoAway received (${ev.timeLeft}); session will close soon")
                            updateState { it.copy(partialUserText = "Session expiring soon — tap Live to resume") }
                        }

                        is LiveServerEvent.SessionResumptionUpdate -> {
                            if (ev.resumable && ev.handle.isNotBlank()) {
                                CheviLogger.i("BudsService", "Live session resumption handle refreshed")
                            }
                        }

                        is LiveServerEvent.ClosedOrError -> {
                            isLessonStreamActive = false
                            com.chevi.app.learn.LearnStore.get(this@BudsService).finalizeLiveTranscript(interrupted = true)
                            val elapsed = (System.currentTimeMillis() - callStartedMs).coerceAtLeast(1000L)
                            usageTracker.recordTurn(elapsed)
                            stopLiveCall(error = if (ev.isError) ev.reason else null)
                        }
                    }
                })
            }
        }
    }

    private fun stopLiveCall(error: String? = null) {
        pendingReconnectJob?.cancel()
        pendingReconnectJob = null
        activeTurnJob?.cancel()
        activeTurnJob = null
        liveSessionGeneration++
        com.chevi.app.learn.LearnStore.get(this).finalizeLiveTranscript(interrupted = true)
        geminiLiveClient.close()
        liveAudioEngine.stopAll()
        abandonLiveCallAudioFocus()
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

    private fun requestLiveCallAudioFocus() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                liveFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_VOICE_CALL, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
    }

    private fun abandonLiveCallAudioFocus() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                liveFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                liveFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun recordAction(summary: String) {
        val clean = summary.trim()
        if (clean.isEmpty()) return
        val time = java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date())
        updateState { s -> s.copy(recentActions = (listOf("$time · $clean") + s.recentActions).take(15)) }
    }

    private fun applySuperpowerSettings() {
        val s = settingsStore.current()
        val callBusy = isBusyWithExternalCall()
        val shielded = s.privacyShieldEnabled
        val sleepForBattery = s.autoSleepWithoutBuds && ::audioRouter.isInitialized && !audioRouter.isEarbudsConnected()
        if (::floatingHud.isInitialized) {
            if (!shielded && s.floatingHudEnabled) floatingHud.show() else floatingHud.hide()
        }
        if (::wakeAndShake.isInitialized) {
            wakeAndShake.setShakeEnabled(!shielded && !callBusy && !sleepForBattery && s.shakeToTalkEnabled)
            val busy = callBusy || sleepForBattery || _uiState.value.phase != VoicePhase.IDLE
            wakeAndShake.setWakePhraseEnabled(!shielded && !sleepForBattery && s.wakePhraseEnabled, currentlyBusy = busy)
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
            LoomEarcon.play(LoomEarcon.Cue.LISTEN_START, settings.earconEnabled)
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
                    val approved = isAffirmative(userText) && !isNegative(userText)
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
                        val learnStore = com.chevi.app.learn.LearnStore.get(this)
                        if (outcome.fullReply.isNotBlank()) {
                            appendChat(isUser = false, text = outcome.fullReply)
                            if (learnStore.isLessonTurnActive()) {
                                learnStore.appendLiveTranscript(outcome.fullReply, replaceAll = true)
                            }
                        }
                        learnStore.finalizeLiveTranscript(interrupted = false)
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
        val learnStore = com.chevi.app.learn.LearnStore.get(this)
        if (learnStore.isLessonTurnActive()) {
            learnStore.appendLiveTranscript(
                if (isFirstInTurn) sentence else " $sentence",
                replaceAll = isFirstInTurn,
            )
        }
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
        neuralSpeechGeneration++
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
        if (_uiState.value.liveCallActive) {
            geminiLiveClient.sendClientText(
                "Speak this clearly, warmly, and naturally at an easy teacher pace without skipping anything: $cleaned",
            )
            onDone?.invoke()
            return
        }
        if (s.provider != LlmProvider.GEMINI_DIRECT || s.debugApiKey.isBlank()) {
            speechOutput.speakImmediate(cleaned, fallbackLang, onDone)
            return
        }

        stopNeuralSpeech()
        val speechGen = ++neuralSpeechGeneration
        var gotAudio = false
        var lastAudioAtMs = System.currentTimeMillis()
        var finished = false

        fun completeOnce(fallbackToTts: Boolean) {
            if (finished || !isGenerationCurrent(speechGen, neuralSpeechGeneration)) return
            finished = true
            neuralSpeechJob?.cancel()
            neuralSpeechJob = null
            neuralSpeechClient.close()
            if (fallbackToTts) {
                liveAudioEngine.stopPlayback()
                speechOutput.speakImmediate(cleaned, fallbackLang, onDone)
            } else {
                serviceScope.launch {
                    // Wait for all queued 24kHz chunks to finish writing on playbackDispatcher before closing AudioTrack.
                    withContext(playbackDispatcher) { }
                    delay(420L)
                    if (isGenerationCurrent(speechGen, neuralSpeechGeneration) && !_uiState.value.liveCallActive) {
                        liveAudioEngine.stopPlayback()
                    }
                    onDone?.invoke()
                }
            }
        }

        neuralSpeechJob = serviceScope.launch {
            val liveModelRes = resolveLiveModel(s)
            if (!isGenerationCurrent(speechGen, neuralSpeechGeneration)) return@launch
            val liveModel = liveModelRes.getOrElse {
                completeOnce(fallbackToTts = true)
                return@launch
            }

            liveAudioEngine.startPlayback(useVoiceCommAttributes = false)
            neuralSpeechClient.connect(
                apiKey = s.debugApiKey,
                model = liveModel,
                voiceName = s.liveVoiceName,
                systemPrompt = "You are Loom's warm, crystal-clear human-sounding voice teacher and narrator. Speak ONLY the provided message naturally, clearly, and warmly in its exact language (keeping technical/code terms in crisp English), without extra greetings, filler, or skipping content.",
                tools = org.json.JSONArray(),
            ) { ev ->
                serviceScope.launch(block = neuralEv@{
                    if (!isGenerationCurrent(speechGen, neuralSpeechGeneration)) return@neuralEv
                    when (ev) {
                        is LiveServerEvent.SetupComplete -> {
                            neuralSpeechClient.sendClientText("Speak this clearly, warmly, and naturally at an easy teacher pace without skipping anything: $cleaned")
                        }
                        is LiveServerEvent.AudioOut24k -> {
                            gotAudio = true
                            lastAudioAtMs = System.currentTimeMillis()
                            val pcm = ev.pcmBytes
                            withContext(playbackDispatcher) {
                                if (isGenerationCurrent(speechGen, neuralSpeechGeneration)) {
                                    liveAudioEngine.writePlaybackPcm(pcm)
                                }
                            }
                        }
                        is LiveServerEvent.TurnComplete -> {
                            completeOnce(fallbackToTts = !gotAudio)
                        }
                        is LiveServerEvent.ClosedOrError -> {
                            if (!finished) completeOnce(fallbackToTts = !gotAudio)
                        }
                        else -> {}
                    }
                })
            }

            // Rolling inactivity guard (10s to start audio, 7.5s inter-chunk silence, 120s max) so long classes never cut off mid-sentence.
            val startedMs = System.currentTimeMillis()
            while (!finished && isGenerationCurrent(speechGen, neuralSpeechGeneration)) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                val idleMs = now - lastAudioAtMs
                val totalMs = now - startedMs
                if ((!gotAudio && idleMs >= 10_000L) || (gotAudio && idleMs >= 7_500L) || totalMs >= 120_000L) {
                    CheviLogger.w("BudsService", "Neural one-shot voice timed out (gotAudio=$gotAudio, total=${totalMs}ms)")
                    completeOnce(fallbackToTts = !gotAudio)
                    break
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
        pendingReconnectJob?.cancel()
        pendingReconnectJob = null
        liveSessionGeneration++
        com.chevi.app.learn.LearnStore.get(this).finalizeLiveTranscript(interrupted = true)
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
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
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

    private fun isAffirmative(text: String): Boolean = Companion.isAffirmativeConfirmation(text)

    private fun isNegative(text: String): Boolean = Companion.isNegativeConfirmation(text)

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

        @Volatile
        private var activeInstance: BudsService? = null

        private val _uiState = MutableStateFlow(ServiceUiState())
        val uiState: StateFlow<ServiceUiState> = _uiState.asStateFlow()

        fun isGenerationCurrent(expectedGen: Long, currentGen: Long): Boolean = expectedGen == currentGen

        private fun updateState(transform: (ServiceUiState) -> ServiceUiState) {
            _uiState.value = transform(_uiState.value)
        }

        private fun dispatchInProcessOrService(context: Context, action: String, directBlock: (BudsService) -> Unit) {
            val running = activeInstance
            if (running != null) {
                running.serviceScope.launch { directBlock(running) }
            } else {
                startInternal(context, action, null)
            }
        }

        fun startService(context: Context) {
            startInternal(context, null, null)
        }

        fun startTalk(context: Context, source: String) {
            startInternal(context, ACTION_TALK, source)
        }

        fun toggleLiveMute(context: Context) {
            val running = activeInstance
            if (running != null) {
                running.serviceScope.launch {
                    val nextMuted = !_uiState.value.liveCallMuted
                    running.liveAudioEngine.setMuted(nextMuted)
                    updateState { it.copy(liveCallMuted = nextMuted) }
                    running.refreshNotification()
                }
            } else {
                runCatching { context.startService(Intent(context, BudsService::class.java).setAction(ACTION_TOGGLE_MUTE)) }
            }
        }

        fun endLiveCall(context: Context) {
            dispatchInProcessOrService(context, ACTION_END_CALL) { it.stopLiveCall() }
        }

        fun startLiveCallMode(context: Context) {
            startInternal(context, ACTION_START_LIVE_CALL, "live_call_btn")
        }

        fun isAffirmativeConfirmation(text: String): Boolean {
            val normalized = text.lowercase(Locale.ROOT).replace("'", "")
            val tokens = normalized.split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
            return tokens.any {
                it in setOf("yes", "yeah", "yep", "ok", "okay", "sure", "call", "go", "avunu", "cheyyi", "haan", "ha", "karo", "theek")
            }
        }

        fun isNegativeConfirmation(text: String): Boolean {
            val normalized = text.lowercase(Locale.ROOT).replace("'", "")
            val tokens = normalized.split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
            return tokens.any {
                it in setOf("no", "nope", "not", "never", "cancel", "stop", "dont", "vaddu", "ledu", "nahi", "mat", "ruk")
            }
        }

        fun shouldApproveConfirmation(text: String): Boolean =
            isAffirmativeConfirmation(text) && !isNegativeConfirmation(text)

        fun sendTextPrompt(context: Context, text: String) {
            val intent = Intent(context, BudsService::class.java)
                .setAction(ACTION_TEXT_PROMPT)
                .putExtra(EXTRA_TEXT, text)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                CheviLogger.w("BudsService", "sendTextPrompt failed to launch service", e)
            }
        }

        fun clearChat(context: Context) {
            val running = activeInstance
            if (running != null) {
                running.serviceScope.launch {
                    running.memoryStore.clear()
                    updateState { it.copy(chatHistory = emptyList(), lastUserText = "", lastAssistantText = "", lastError = "") }
                }
            } else {
                runCatching { context.startService(Intent(context, BudsService::class.java).setAction(ACTION_CLEAR_CHAT)) }
            }
        }

        fun announceInEarbuds(context: Context, text: String) {
            if (!_uiState.value.running) return
            val clean = text.trim()
            if (clean.isEmpty()) return
            dispatchInProcessOrService(context, ACTION_ANNOUNCE) { svc ->
                if (_uiState.value.liveCallActive) {
                    svc.geminiLiveClient.sendClientText("Announce this briefly to the user right now: $clean")
                } else if (_uiState.value.phase == VoicePhase.IDLE && !CallCoPilotManager.isExternalCallActive(svc, loomHoldsCommAudio = false)) {
                    svc.speakNeuralOrFallback(clean, CheviLanguage.ENGLISH)
                }
            }
        }

        fun previewNeuralVoice(context: Context) {
            startInternal(context, ACTION_PREVIEW_VOICE, null)
        }

        fun reconnectLiveForNewVoice(context: Context) {
            if (_uiState.value.liveCallActive) {
                dispatchInProcessOrService(context, ACTION_RECONNECT_LIVE) { svc ->
                    svc.scheduleLiveVoiceReconnect()
                }
            }
        }

        fun refreshSuperpowers(context: Context) {
            if (_uiState.value.running) {
                dispatchInProcessOrService(context, ACTION_REFRESH_FEATURES) { svc ->
                    svc.applySuperpowerSettings()
                }
            }
        }

        fun sendLiveInstruction(context: Context, instruction: String) {
            if (_uiState.value.liveCallActive) {
                val msg = instruction.trim()
                if (msg.isEmpty()) return
                val running = activeInstance
                if (running != null) {
                    running.serviceScope.launch {
                        if (_uiState.value.liveCallActive) running.geminiLiveClient.sendClientText(msg)
                    }
                } else {
                    runCatching {
                        context.startService(
                            Intent(context, BudsService::class.java)
                                .setAction(ACTION_SEND_LIVE_INSTRUCTION)
                                .putExtra(EXTRA_TEXT, msg),
                        )
                    }
                }
            }
        }

        fun speakTranslatedAloud(context: Context, phrase: String, targetLang: String) {
            val clean = phrase.trim()
            if (clean.isEmpty()) return
            val running = activeInstance
            if (running != null) {
                running.serviceScope.launch {
                    val lc = targetLang.lowercase()
                    val lang = when {
                        "te" in lc -> CheviLanguage.TELUGU
                        "hi" in lc -> CheviLanguage.HINDI
                        else -> CheviLanguage.ENGLISH
                    }
                    running.speakNeuralOrFallback(clean, lang)
                }
            } else {
                runCatching {
                    context.startService(
                        Intent(context, BudsService::class.java)
                            .setAction(ACTION_SPEAK_TRANSLATION)
                            .putExtra(EXTRA_TEXT, clean)
                            .putExtra(EXTRA_SOURCE, targetLang),
                    )
                }
            }
        }

        fun notifyExternalCallChanged(context: Context) {
            if (_uiState.value.running) {
                dispatchInProcessOrService(context, ACTION_EXTERNAL_CALL_CHANGED) { svc ->
                    svc.handleExternalCallStateSync()
                }
            }
        }

        fun toggleMeetingScribe(context: Context) {
            startInternal(context, ACTION_TOGGLE_MEETING_SCRIBE, "hud_notes")
        }

        fun stop(context: Context) {
            val running = activeInstance
            if (running != null) {
                running.serviceScope.launch {
                    running.cancelActiveTurn()
                    running.stopSelf()
                }
            } else {
                runCatching { context.startService(Intent(context, BudsService::class.java).setAction(ACTION_STOP)) }
            }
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
