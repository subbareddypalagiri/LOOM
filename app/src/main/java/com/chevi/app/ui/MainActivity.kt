package com.chevi.app.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.chevi.app.audio.AudioDiagnostics
import com.chevi.app.audio.AudioRouter
import com.chevi.app.brain.GeminiLiveClient
import com.chevi.app.brain.GeminiLlmClient
import com.chevi.app.brain.OpenAiCompatibleClient
import com.chevi.app.data.CheviSettings
import com.chevi.app.data.DailyUsage
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.LlmProvider
import com.chevi.app.data.LoomBackupManager
import com.chevi.app.data.LocalWorkspaceStore
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.phone.NotificationCache
import com.chevi.app.security.SecurityGuard
import com.chevi.app.service.BudsService
import com.chevi.app.service.ServiceUiState
import com.chevi.app.service.VoicePhase
import com.chevi.app.speech.CheviLanguage
import com.chevi.app.speech.SpeechOutput
import com.chevi.app.speech.TtsVoiceOption
import com.chevi.app.trigger.TriggerDiagnostics
import com.chevi.app.trigger.TriggerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)
    private var pendingShortcut by mutableStateOf<String?>(null)
    private var pendingSharedText by mutableStateOf<String?>(null)
    private var pendingSharedImageUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val autoRequestMic = intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) ?: false
        extractIncomingIntent(intent)

        setContent {
            val tick = resumeTick
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = LoomPalette.Gold,
                    secondary = LoomPalette.Aqua,
                    background = LoomPalette.AbyssalBg,
                    surface = LoomPalette.CardMatte,
                    surfaceVariant = LoomPalette.CardElevated,
                    onBackground = LoomPalette.TextPrimary,
                    onSurface = LoomPalette.TextPrimary,
                    onSurfaceVariant = LoomPalette.TextSecondary,
                ),
                typography = LoomTypography,
            ) {
                LoomMainScreen(
                    autoRequestMic = autoRequestMic,
                    resumeTick = tick,
                    pendingShortcut = pendingShortcut,
                    pendingSharedText = pendingSharedText,
                    pendingSharedImageUri = pendingSharedImageUri,
                    onConsumeIncoming = {
                        pendingShortcut = null
                        pendingSharedText = null
                        pendingSharedImageUri = null
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingIntent(intent)
    }

    private fun extractIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        val shortcut = incoming.getStringExtra(EXTRA_SHORTCUT_ACTION)?.takeIf { it.isNotBlank() }
        if (shortcut != null) {
            pendingShortcut = shortcut
            return
        }
        if (incoming.action == Intent.ACTION_SEND) {
            val type = incoming.type.orEmpty()
            if (type.startsWith("image/")) {
                val uri = IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
                if (uri != null) pendingSharedImageUri = uri
            } else if (type.startsWith("text/")) {
                val txt = incoming.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                if (txt.isNotBlank()) pendingSharedText = txt
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        TriggerManager.refreshAssistantStatus(this)
    }

    companion object {
        const val EXTRA_REQUEST_MIC = "request_mic"
        const val EXTRA_SHORTCUT_ACTION = "shortcut_action"
    }
}

@Composable
private fun LoomMainScreen(
    autoRequestMic: Boolean,
    resumeTick: Int,
    pendingShortcut: String? = null,
    pendingSharedText: String? = null,
    pendingSharedImageUri: Uri? = null,
    onConsumeIncoming: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val notifEnabledNow = remember(resumeTick) { NotificationCache.isListenerEnabled(ctx) }
    val screenEnabledNow = remember(resumeTick) { LoomAccessibilityService.isEnabled(ctx) }
    val overlayEnabledNow = remember(resumeTick) { Settings.canDrawOverlays(ctx) }
    val settingsStore = remember { SettingsStore.get(ctx) }
    val usageTracker = remember { UsageTracker.get(ctx) }
    val audioRouter = remember { AudioRouter(ctx) }

    val serviceState by BudsService.uiState.collectAsState()
    val settings by settingsStore.settings.collectAsState()
    val usage by usageTracker.usage.collectAsState()
    val triggerDiag by TriggerManager.diagnostics.collectAsState()
    val hasMicPerm = remember(resumeTick) { hasPermission(ctx, Manifest.permission.RECORD_AUDIO) }
    val hasCameraPerm = remember(resumeTick) { hasPermission(ctx, Manifest.permission.CAMERA) }
    val hasCallPerms = remember(resumeTick) {
        hasPermission(ctx, Manifest.permission.CALL_PHONE) &&
            hasPermission(ctx, Manifest.permission.READ_CONTACTS) &&
            hasPermission(ctx, Manifest.permission.READ_PHONE_STATE) &&
            hasPermission(ctx, Manifest.permission.ANSWER_PHONE_CALLS)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var audioDiag by remember { mutableStateOf(audioRouter.getDiagnostics()) }
    var pendingActionAfterMic by remember { mutableStateOf<(() -> Unit)?>(null) }
    var userStoppedService by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!serviceState.running &&
            !userStoppedService &&
            hasPermission(ctx, Manifest.permission.RECORD_AUDIO) &&
            settings.debugApiKey.isNotBlank()
        ) {
            BudsService.startService(ctx)
        }
    }

    DisposableEffect(audioRouter) {
        audioRouter.refreshBluetoothProfileName {
            audioDiag = audioRouter.getDiagnostics()
        }
        val cb = audioRouter.registerDeviceCallback {
            audioRouter.refreshBluetoothProfileName {
                audioDiag = audioRouter.getDiagnostics()
            }
            audioDiag = audioRouter.getDiagnostics()
        }
        onDispose { audioRouter.unregisterDeviceCallback(cb) }
    }

    val corePermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true || hasPermission(ctx, Manifest.permission.RECORD_AUDIO)
        audioDiag = audioRouter.getDiagnostics()
        if (micGranted) {
            pendingActionAfterMic?.invoke()
        } else {
            Toast.makeText(ctx, "Microphone permission is required for Loom to listen.", Toast.LENGTH_LONG).show()
        }
        pendingActionAfterMic = null
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.all { it }
        Toast.makeText(
            ctx,
            if (granted) "Calling & Contacts enabled!" else "Calling permissions denied. Enable anytime.",
            Toast.LENGTH_SHORT,
        ).show()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        Toast.makeText(
            ctx,
            if (granted) "Camera Vision enabled! Loom can see scenes for you." else "Camera permission denied.",
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun runWithVoicePermissions(action: () -> Unit) {
        val needed = buildList {
            if (!hasPermission(ctx, Manifest.permission.RECORD_AUDIO)) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !hasPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT)
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
        if (needed.isEmpty()) {
            action()
        } else {
            pendingActionAfterMic = action
            corePermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    var isLearnFullscreen by remember { mutableStateOf(false) }
    var isInterviewFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(autoRequestMic) {
        if (autoRequestMic) {
            runWithVoicePermissions { BudsService.startTalk(ctx, "assist_retry") }
        }
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab != 1 && isLearnFullscreen) {
            isLearnFullscreen = false
        }
        if (selectedTab != 5 && isInterviewFullscreen) {
            isInterviewFullscreen = false
        }
    }

    LoomAuroraBackdrop(
        isActive = serviceState.liveCallActive || serviceState.micActive,
        voicePhase = serviceState.phase,
        isMuted = serviceState.liveCallMuted,
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            (fadeIn(tween(190)) + scaleIn(initialScale = 0.985f, animationSpec = tween(190))) togetherWith
                                fadeOut(tween(120))
                        },
                        label = "main_tab_swap",
                    ) { tab ->
                        when (tab) {
                            0 -> HomeTab(
                                state = serviceState,
                                settings = settings,
                                audioDiag = audioDiag,
                                hasAllRecommendedPerms = hasMicPerm && hasCameraPerm && hasCallPerms && notifEnabledNow && screenEnabledNow && overlayEnabledNow,
                                onStartBudsMode = {
                                    userStoppedService = false
                                    runWithVoicePermissions { BudsService.startService(ctx) }
                                },
                                onStopService = {
                                    userStoppedService = true
                                    BudsService.stop(ctx)
                                },
                                onTalkNow = { runWithVoicePermissions { BudsService.startTalk(ctx, "app_button") } },
                                onStartLiveCall = { runWithVoicePermissions { BudsService.startLiveCallMode(ctx) } },
                                onToggleMute = { BudsService.toggleLiveMute(ctx) },
                                onQuickPrompt = { prompt -> runWithVoicePermissions { BudsService.sendTextPrompt(ctx, prompt) } },
                                onClearChat = { BudsService.clearChat(ctx) },
                                onSelectVoicePreset = { preset -> settingsStore.update { it.withVoiceModePreset(preset) } },
                                onToggleFastMode = { enabled -> settingsStore.update { it.copy(fastMode = enabled) } },
                                onToggleBtMic = { enabled -> settingsStore.update { it.copy(preferBluetoothMic = enabled) } },
                                onToggleAutoSleep = { enabled ->
                                    settingsStore.update { it.copy(autoSleepWithoutBuds = enabled) }
                                    BudsService.refreshSuperpowers(ctx)
                                },
                                onReadInEarbuds = { text ->
                                    runWithVoicePermissions {
                                        BudsService.startService(ctx)
                                        BudsService.announceInEarbuds(ctx, text)
                                    }
                                },
                                onSaveOnboarding = { name, lang, apiKey ->
                                    val cleanKey = apiKey.replace(Regex("\\s+"), "")
                                    settingsStore.update { cur ->
                                        cur.copy(
                                            userName = name.trim().ifBlank { cur.userName },
                                            preferredSpeechLang = lang,
                                            provider = if (cleanKey.isNotBlank()) LlmProvider.GEMINI_DIRECT else cur.provider,
                                            modelName = if (cleanKey.isNotBlank() && !cur.modelName.startsWith("gemini")) "gemini-2.5-flash" else cur.modelName,
                                            debugApiKey = if (cleanKey.isNotBlank()) cleanKey else cur.debugApiKey,
                                        )
                                    }
                                    if (cleanKey.isNotBlank()) {
                                        Toast.makeText(ctx, "Loom is ready! Tap the orb to talk.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                pendingShortcut = pendingShortcut,
                                pendingSharedText = pendingSharedText,
                                pendingSharedImageUri = pendingSharedImageUri,
                                onConsumeIncoming = onConsumeIncoming,
                                onOpenSettings = { selectedTab = 2 },
                            )

                            1 -> LearnBoardTab(
                                onRunPrompt = { prompt -> runWithVoicePermissions { BudsService.sendTextPrompt(ctx, prompt) } },
                                onStartLiveCall = { runWithVoicePermissions { BudsService.startLiveCallMode(ctx) } },
                                liveCallActive = serviceState.liveCallActive,
                                onOpenInterviewStudio = { subjectTitle ->
                                    com.chevi.app.interview.InterviewStore.get(ctx).prepareSubjectInterview(subjectTitle)
                                    selectedTab = 5
                                },
                                onFullscreenChange = { isLearnFullscreen = it },
                            )

                            2 -> SettingsTab(
                                settings = settings,
                                audioRouter = audioRouter,
                                hasMicPerm = hasMicPerm,
                                hasCameraPerm = hasCameraPerm,
                                hasCallPerms = hasCallPerms,
                                notifEnabled = notifEnabledNow,
                                screenEnabled = screenEnabledNow,
                                overlayEnabled = overlayEnabledNow,
                                resumeTick = resumeTick,
                                onRequestCoreVoicePerms = { runWithVoicePermissions {} },
                                onRequestCameraPerm = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                onRequestCallPerms = {
                                    callPermissionsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.CALL_PHONE,
                                            Manifest.permission.READ_PHONE_STATE,
                                            Manifest.permission.ANSWER_PHONE_CALLS,
                                        ),
                                    )
                                },
                                onTryFeaturePrompt = { prompt ->
                                    selectedTab = 0
                                    runWithVoicePermissions { BudsService.sendTextPrompt(ctx, prompt) }
                                },
                                onUpdate = { transform -> settingsStore.update(transform) },
                            )

                            3 -> DiagnosticsTab(
                                audioDiag = audioDiag,
                                triggerDiag = triggerDiag,
                                onRefresh = {
                                    audioDiag = audioRouter.getDiagnostics()
                                    TriggerManager.refreshAssistantStatus(ctx)
                                },
                                onToggleTapTest = { enabled -> TriggerManager.setTapTestMode(enabled) },
                                onOpenAssistantSettings = { TriggerManager.openDefaultAssistantSettings(ctx) },
                            )

                            4 -> ProfileTab(
                                settings = settings,
                                usage = usage,
                                onUpdate = { transform -> settingsStore.update(transform) },
                            )

                            5 -> InterviewTab(
                                liveCallActive = serviceState.liveCallActive,
                                onStartLiveCall = { runWithVoicePermissions { BudsService.startLiveCallMode(ctx) } },
                                onSendLiveInstruction = { instruction -> BudsService.sendLiveInstruction(ctx, instruction) },
                                onSpeakQuestion = { q -> runWithVoicePermissions { BudsService.sendTextPrompt(ctx, "Read this interview question clearly in a calm interviewer tone without answering it: $q") } },
                                onJumpToLearnTopic = { hit ->
                                    val learnStore = com.chevi.app.learn.LearnStore.get(ctx)
                                    learnStore.loadMasterSyllabusForSubject(hit.courseTitle, learnStore.state.value.preferredLanguage)
                                    learnStore.openDeepLearnChapter(hit.chapterNumber, autoStartFirst = true, initialSubIndex = hit.subIndex)
                                    selectedTab = 1
                                },
                                onFullscreenChange = { isInterviewFullscreen = it },
                            )
                        }
                    }
                }

                // Signature Floating Obsidian Glass Dock hovering above scrolling content
                AnimatedVisibility(
                    visible = !(selectedTab == 1 && isLearnFullscreen) && !(selectedTab == 5 && isInterviewFullscreen),
                    enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(150)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    LoomFloatingDock(
                        selectedTab = selectedTab,
                        liveCallActive = serviceState.liveCallActive,
                        onSelectTab = { nextTab ->
                            if (nextTab == 3) {
                                audioDiag = audioRouter.getDiagnostics()
                                TriggerManager.refreshAssistantStatus(ctx)
                            }
                            selectedTab = nextTab
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTab(
    state: ServiceUiState,
    settings: CheviSettings,
    audioDiag: AudioDiagnostics,
    hasAllRecommendedPerms: Boolean,
    onStartBudsMode: () -> Unit,
    onStopService: () -> Unit,
    onTalkNow: () -> Unit,
    onStartLiveCall: () -> Unit,
    onToggleMute: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onSelectVoicePreset: (com.chevi.app.data.VoiceModePreset) -> Unit,
    onToggleFastMode: (Boolean) -> Unit,
    onToggleBtMic: (Boolean) -> Unit,
    onToggleAutoSleep: (Boolean) -> Unit,
    onReadInEarbuds: (String) -> Unit,
    onSaveOnboarding: (name: String, language: String, apiKey: String) -> Unit,
    pendingShortcut: String?,
    pendingSharedText: String?,
    pendingSharedImageUri: Uri?,
    onConsumeIncoming: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val memDb = remember { FriendMemoryDb.get(ctx) }
    val activeProfile = memDb.getContextProfile().replaceFirstChar { it.uppercase() }
    var showCatchUpSheet by remember { mutableStateOf(false) }
    var showSpeakingSheet by remember { mutableStateOf(false) }
    var showSnapSheet by remember { mutableStateOf(false) }
    var showMemorySheet by remember { mutableStateOf(false) }
    var sharedTextForSheet by remember { mutableStateOf<String?>(null) }
    var sharedImageForSheet by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(pendingShortcut, pendingSharedText, pendingSharedImageUri) {
        if (pendingShortcut != null) {
            when (pendingShortcut) {
                "live_call" -> onStartLiveCall()
                "catch_up" -> showCatchUpSheet = true
                "snap_read" -> {
                    sharedTextForSheet = null
                    sharedImageForSheet = null
                    showSnapSheet = true
                }
                "speak_coach" -> showSpeakingSheet = true
            }
            onConsumeIncoming()
        } else if (pendingSharedImageUri != null || !pendingSharedText.isNullOrBlank()) {
            sharedTextForSheet = pendingSharedText
            sharedImageForSheet = pendingSharedImageUri
            showSnapSheet = true
            onConsumeIncoming()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Compact Editorial Header (single balanced row)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LoomSectionKicker(text = "LOOM · $activeProfile")
                Text(
                    text = if (settings.userName.isNotBlank()) "Hey ${settings.userName}" else "Loom",
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        brush = LoomBrushes.StudioTitle,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            LoomPillBadge(
                text = if (audioDiag.earbudsConnected) {
                    audioDiag.connectedBudsName ?: "Earbuds"
                } else {
                    "Phone Audio"
                },
                dotColor = if (audioDiag.earbudsConnected) LoomPalette.Aqua else LoomPalette.GoldMuted,
            )
        }

        // 2. Hero Acoustic Stage (2-tier action layout, zero 360dp cramping)
        LoomGlassCard(
            elevated = true,
            accentBorder = state.liveCallActive || state.micActive,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LoomOrb(
                    phase = state.phase,
                    micRmsDb = state.micRmsDb,
                    liveCallActive = state.liveCallActive,
                    liveCallMuted = state.liveCallMuted,
                    onClick = onTalkNow,
                )

                Text(
                    text = when {
                        state.liveCallMuted -> "Microphone Muted"
                        state.liveCallActive -> "Loom Live Call"
                        state.micActive -> "Listening in Earbuds..."
                        state.phase == VoicePhase.THINKING -> "Thinking..."
                        state.phase == VoicePhase.SPEAKING -> "Speaking..."
                        state.running -> "Earbuds Ready"
                        else -> "Tap orb to talk"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.25).sp,
                    color = if (state.liveCallActive) LoomPalette.Aqua else LoomPalette.TextPrimary,
                )

                Text(
                    text = state.partialUserText.ifBlank {
                        if (state.liveCallActive) "Speak naturally anytime · tap orb to end" else "Ask anything hands-free in Telugu or English"
                    },
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = LoomPalette.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.animateContentSize(),
                )

                if ((!settings.useDebugDirectApi && settings.proxyUrl.contains("api.chevi.app")) ||
                    (settings.useDebugDirectApi && settings.debugApiKey.isBlank())
                ) {
                    var onbName by remember(settings.userName) { mutableStateOf(settings.userName) }
                    var onbLang by remember(settings.preferredSpeechLang) { mutableStateOf(settings.preferredSpeechLang.ifBlank { "auto" }) }
                    var onbKey by remember { mutableStateOf("") }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LoomPalette.CardMatte,
                        border = BorderStroke(1.dp, LoomPalette.Gold.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "QUICK SETUP · 3 STEPS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = LoomPalette.GoldBright,
                                )
                                Text(
                                    "Full Settings",
                                    fontSize = 11.sp,
                                    color = LoomPalette.TextSecondary,
                                    modifier = Modifier.clickable(onClick = onOpenSettings),
                                )
                            }
                            OutlinedTextField(
                                value = onbName,
                                onValueChange = { onbName = it },
                                placeholder = { Text("1. Your name (e.g. Subbu)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LoomPalette.GoldBright,
                                    unfocusedBorderColor = LoomPalette.Hairline,
                                    focusedTextColor = LoomPalette.TextPrimary,
                                    unfocusedTextColor = LoomPalette.TextPrimary,
                                ),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("auto" to "Auto", "te-IN" to "తెలుగు", "hi-IN" to "हिन्दी", "en-IN" to "English").forEach { (code, label) ->
                                    val selected = onbLang == code
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) LoomPalette.Gold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
                                        border = BorderStroke(1.dp, if (selected) LoomPalette.GoldBright else LoomPalette.Hairline),
                                        modifier = Modifier.weight(1f).clickable { onbLang = code },
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = onbKey,
                                onValueChange = { onbKey = it },
                                placeholder = { Text("3. Paste Gemini API key (AIza...)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LoomPalette.Aqua,
                                    unfocusedBorderColor = LoomPalette.Hairline,
                                    focusedTextColor = LoomPalette.TextPrimary,
                                    unfocusedTextColor = LoomPalette.TextPrimary,
                                ),
                            )
                            Button(
                                onClick = { onSaveOnboarding(onbName, onbLang, onbKey) },
                                enabled = onbKey.trim().length >= 12 || onbName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Save & Unlock HD Voice", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }

                // Primary Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    LoomPrimaryPillButton(
                        onClick = onTalkNow,
                        gradientColors = if (state.liveCallActive) {
                            listOf(LoomPalette.Coral, Color(0xFFE11D48))
                        } else {
                            listOf(Color(0xFFF9E2AA), LoomPalette.Gold, LoomPalette.Aqua)
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) {
                        Icon(
                            imageVector = if (state.liveCallActive) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (state.liveCallActive) Color.White else LoomPalette.AbyssalBg,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = when {
                                state.liveCallActive -> "End Call"
                                state.micActive -> "Stop Mic"
                                state.phase == VoicePhase.SPEAKING -> "Interrupt"
                                else -> "Quick Ask"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.liveCallActive) Color.White else LoomPalette.AbyssalBg,
                        )
                    }

                    if (!state.liveCallActive && settings.provider == LlmProvider.GEMINI_DIRECT && settings.useRealtimeCallMode) {
                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.Aqua.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                            modifier = Modifier.height(50.dp).loomPressable(onClick = onStartLiveCall),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                                Text("Live", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                            }
                        }
                    }

                    if (state.liveCallActive) {
                        Surface(
                            shape = CircleShape,
                            color = if (state.liveCallMuted) LoomPalette.Coral.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (state.liveCallMuted) LoomPalette.Coral else Color.White.copy(alpha = 0.18f),
                            ),
                            modifier = Modifier.size(50.dp).loomPressable(onClick = onToggleMute),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.liveCallMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = "Mute",
                                    tint = if (state.liveCallMuted) LoomPalette.Coral else LoomPalette.TextPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Secondary subtle background service pill
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.height(36.dp).loomPressable(
                        onClick = { if (state.running) onStopService() else onStartBudsMode() },
                    ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Icon(
                            imageVector = if (state.running) Icons.Rounded.PowerSettingsNew else Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = if (state.running) LoomPalette.Emerald else LoomPalette.TextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.running) "Background Active · Stop" else "Start Earbuds Mode",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.running) LoomPalette.TextPrimary else LoomPalette.TextSecondary,
                        )
                    }
                }
            }
        }

        // 3. Everyday Toolkit — 2x2 Bento Grid with squircle icon wells (zero clipping!)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LoomSectionKicker(text = "EVERYDAY TOOLKIT")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EverydayBentoTile(
                    title = "Catch-Up",
                    subtitle = "Unread & reply",
                    icon = Icons.Rounded.MarkChatUnread,
                    accent = LoomPalette.Aqua,
                    modifier = Modifier.weight(1f),
                    onClick = { showCatchUpSheet = true },
                )
                EverydayBentoTile(
                    title = "Speak Coach",
                    subtitle = "3-min fluency",
                    icon = Icons.Rounded.RecordVoiceOver,
                    accent = LoomPalette.Emerald,
                    modifier = Modifier.weight(1f),
                    onClick = { showSpeakingSheet = true },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EverydayBentoTile(
                    title = "Snap & Read",
                    subtitle = "Plain summary",
                    icon = Icons.Rounded.DocumentScanner,
                    accent = LoomPalette.GoldBright,
                    modifier = Modifier.weight(1f),
                    onClick = { showSnapSheet = true },
                )
                EverydayBentoTile(
                    title = "Memory Vault",
                    subtitle = "Notes & log",
                    icon = Icons.Rounded.Bookmark,
                    accent = LoomPalette.Iris,
                    modifier = Modifier.weight(1f),
                    onClick = { showMemorySheet = true },
                )
            }
        }

        // 4. Edge-to-Edge Quick Studio Prompts with tinted icons
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                listOf(
                    Triple("Look through camera", Icons.Rounded.Visibility, LoomPalette.GoldBright),
                    Triple("Babel Fish Hindi", Icons.Rounded.Translate, LoomPalette.Aqua),
                    Triple("Morning briefing", Icons.Rounded.WbSunny, LoomPalette.GoldBright),
                    Triple("Ride mode", Icons.Rounded.TwoWheeler, LoomPalette.Emerald),
                    Triple("Play Kesariya", Icons.Rounded.MusicNote, LoomPalette.Iris),
                    Triple("Break doomscroll", Icons.Rounded.SelfImprovement, LoomPalette.Emerald),
                    Triple("Last call summary", Icons.Rounded.Call, LoomPalette.Aqua),
                    Triple("Trigger fake call", Icons.Rounded.RingVolume, LoomPalette.Coral),
                ),
            ) { (chipPrompt, icon, tint) ->
                Surface(
                    shape = CircleShape,
                    color = LoomPalette.CardGlassHigh,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.height(38.dp).loomPressable(onClick = { onQuickPrompt(chipPrompt) }),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 13.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                        Text(
                            text = chipPrompt,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = LoomPalette.TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 5. Cohesive Voice Mode & Quick Controls Card
        LoomGlassCard(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            LoomSectionKicker(text = "VOICE MODE")
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                    .padding(4.dp),
            ) {
                val activePreset = settings.voiceModePreset
                com.chevi.app.data.VoiceModePreset.entries.forEach { preset ->
                    val sel = preset == activePreset
                    val bg by animateColorAsState(
                        if (sel) LoomPalette.GoldBright else Color.Transparent,
                        tween(180),
                        label = "preset_bg_${preset.name}",
                    )
                    val fg by animateColorAsState(
                        if (sel) LoomPalette.AbyssalBg else LoomPalette.TextPrimary,
                        tween(180),
                        label = "preset_fg_${preset.name}",
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        modifier = Modifier.weight(1f).loomPressable(onClick = { onSelectVoicePreset(preset) }),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            Text(preset.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
                            Text(
                                text = preset.subtitle,
                                fontSize = 9.5.sp,
                                color = if (sel) LoomPalette.AbyssalBg.copy(alpha = 0.78f) else LoomPalette.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Auto-Sleep",
                subtitle = "Pause sensors when earbuds disconnect",
                checked = settings.autoSleepWithoutBuds,
                onCheckedChange = onToggleAutoSleep,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Fast Mode",
                subtitle = "Skip confirmations for calls & SOS",
                checked = settings.fastMode,
                onCheckedChange = onToggleFastMode,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Earbud Mic",
                subtitle = "Off uses phone mic for richer audio",
                checked = settings.preferBluetoothMic,
                onCheckedChange = onToggleBtMic,
            )
        }

        // 6. Permissions Banner (full-card clickable with leading shield & chevron)
        if (!hasAllRecommendedPerms) {
            LoomGlassCard(
                accentBorder = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.padding(horizontal = 18.dp).loomPressable(onClick = onOpenSettings),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(LoomPalette.Gold.copy(alpha = 0.14f))
                            .border(1.dp, LoomPalette.Gold.copy(alpha = 0.28f), RoundedCornerShape(11.dp)),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Finish Permissions", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = LoomPalette.GoldBright)
                        Text("Enable optional access in Settings", fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(20.dp))
                }
            }
        }

        // 7. Modern Conversation Thread (prefix-free asymmetric bubbles)
        if (state.chatHistory.isNotEmpty() || state.lastError.isNotBlank()) {
            LoomGlassCard(modifier = Modifier.padding(horizontal = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Conversation", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = LoomPalette.TextPrimary)
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.06f)) {
                            Text(
                                text = state.activeLanguage.displayName,
                                fontSize = 10.sp,
                                color = LoomPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .loomPressable(onClick = onClearChat)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = LoomPalette.TextSecondary, modifier = Modifier.size(15.dp))
                        Text("Clear", fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                    }
                }
                state.chatHistory.takeLast(8).forEach { turn ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            color = if (turn.isUser) Color(0xFF1A2232) else Color(0xFF0F2126),
                            shape = if (turn.isUser) {
                                RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                            } else {
                                RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (turn.isUser) Color.White.copy(alpha = 0.08f) else LoomPalette.Aqua.copy(alpha = 0.24f),
                            ),
                            modifier = Modifier.widthIn(max = 282.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (!turn.isUser) {
                                    Text("LOOM", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp, color = LoomPalette.Aqua)
                                }
                                Text(
                                    text = turn.text,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomPalette.TextPrimary,
                                )
                            }
                        }
                    }
                }
                if (state.lastError.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LoomPalette.Coral.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = LoomPalette.Coral, modifier = Modifier.size(16.dp))
                            Text(state.lastError, fontSize = 12.sp, color = LoomPalette.Coral, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showCatchUpSheet) {
        CatchUpSheet(
            onDismiss = { showCatchUpSheet = false },
            onReadInEarbuds = { text ->
                showCatchUpSheet = false
                onReadInEarbuds(text)
            },
        )
    }
    if (showSpeakingSheet) {
        SpeakingCoachSheet(
            preferredLanguage = settings.preferredSpeechLang,
            onDismiss = { showSpeakingSheet = false },
            onReadAloud = { text -> onReadInEarbuds(text) },
        )
    }
    if (showSnapSheet) {
        SnapExplainSheet(
            preferredLanguage = settings.preferredSpeechLang,
            initialSharedText = sharedTextForSheet,
            initialSharedImageUri = sharedImageForSheet,
            onDismiss = {
                showSnapSheet = false
                sharedTextForSheet = null
                sharedImageForSheet = null
            },
            onReadInEarbuds = { text -> onReadInEarbuds(text) },
        )
    }
    if (showMemorySheet) {
        MemoryVaultSheet(
            recentActions = state.recentActions,
            onDismiss = { showMemorySheet = false },
        )
    }
}

@Composable
private fun EverydayBentoTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LoomPalette.CardGlass,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))),
        ),
        modifier = modifier.loomPressable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 13.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(12.dp)),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoomPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = LoomPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LoomToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp, color = LoomPalette.TextPrimary)
            Text(subtitle, fontSize = 12.sp, lineHeight = 17.sp, color = LoomPalette.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LoomPalette.AbyssalBg,
                checkedTrackColor = LoomPalette.GoldBright,
                uncheckedThumbColor = LoomPalette.TextSecondary,
                uncheckedTrackColor = LoomPalette.CardElevated,
                uncheckedBorderColor = LoomPalette.Hairline,
            ),
        )
    }
}

@Composable
private fun loomChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LoomPalette.Gold.copy(alpha = 0.18f),
    selectedLabelColor = LoomPalette.GoldBright,
    containerColor = Color.White.copy(alpha = 0.04f),
    labelColor = LoomPalette.TextSecondary,
)

@Composable
private fun SettingsTab(
    settings: CheviSettings,
    audioRouter: AudioRouter,
    hasMicPerm: Boolean,
    hasCameraPerm: Boolean,
    hasCallPerms: Boolean,
    notifEnabled: Boolean,
    screenEnabled: Boolean,
    overlayEnabled: Boolean,
    resumeTick: Int,
    onRequestCoreVoicePerms: () -> Unit,
    onRequestCameraPerm: () -> Unit,
    onRequestCallPerms: () -> Unit,
    onTryFeaturePrompt: (String) -> Unit,
    onUpdate: ((CheviSettings) -> CheviSettings) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewSpeech = remember { SpeechOutput(ctx, audioRouter) }
    var voices by remember { mutableStateOf<List<TtsVoiceOption>>(emptyList()) }
    val ttsReady by previewSpeech.isReady.collectAsState()

    LaunchedEffect(ttsReady) {
        if (ttsReady) {
            voices = previewSpeech.availableVoices()
        }
    }
    DisposableEffect(Unit) {
        onDispose { previewSpeech.shutdown() }
    }

    var checkingModels by remember { mutableStateOf(false) }
    var connectionStatus by remember { mutableStateOf<String?>(null) }
    var connectionOk by remember { mutableStateOf(false) }
    var availableModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var availableLiveModels by remember { mutableStateOf<List<String>>(emptyList()) }

    fun runProviderCheck(provider: LlmProvider, key: String) {
        scope.launch {
            checkingModels = true
            connectionStatus = "Checking key & fetching models..."
            val res = when (provider) {
                LlmProvider.GEMINI_DIRECT -> GeminiLlmClient.fetchAvailableModels(key)
                LlmProvider.GROQ_DIRECT -> OpenAiCompatibleClient.fetchGroqModels(key)
                else -> GeminiLlmClient.ModelCheckResult.Failed("Switch to Gemini or Groq to fetch models")
            }
            when (res) {
                is GeminiLlmClient.ModelCheckResult.Connected -> {
                    availableModels = res.models
                    availableLiveModels = res.liveModels
                    connectionOk = true
                    val liveCountText = if (res.liveModels.isNotEmpty()) " (${res.liveModels.size} Live Call)" else ""
                    connectionStatus = "Connected! ${res.models.size} models$liveCountText"
                    onUpdate { s ->
                        val nextChat = if (s.modelName in res.models || res.models.isEmpty()) s.modelName else res.models.first()
                        val nextLive = if (s.liveModelName in res.liveModels || res.liveModels.isEmpty()) {
                            s.liveModelName
                        } else {
                            res.liveModels.first()
                        }
                        s.copy(modelName = nextChat, liveModelName = nextLive)
                    }
                }
                is GeminiLlmClient.ModelCheckResult.Failed -> {
                    availableModels = emptyList()
                    availableLiveModels = emptyList()
                    connectionOk = false
                    connectionStatus = "Not connected: ${res.reason}"
                }
            }
            checkingModels = false
        }
    }

    LaunchedEffect(settings.provider, settings.debugApiKey) {
        val k = settings.debugApiKey.trim()
        val looksReady = (settings.provider == LlmProvider.GEMINI_DIRECT && k.startsWith("AIza") && k.length >= 30) ||
            (settings.provider == LlmProvider.GROQ_DIRECT && k.startsWith("gsk_") && k.length >= 30)
        if (looksReady) {
            delay(500L)
            runProviderCheck(settings.provider, k)
        } else if (k.isBlank()) {
            connectionStatus = null
            availableModels = emptyList()
        }
    }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Gold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedLabelColor = LoomPalette.Gold,
        unfocusedLabelColor = LoomPalette.TextSecondary,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LoomStudioHeader(eyebrow = "LOOM PREFERENCES", title = "Settings")

        val dndGranted = remember(resumeTick, screenEnabled, notifEnabled) {
            ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        }
        val batteryUnrestricted = remember(resumeTick, screenEnabled, notifEnabled, overlayEnabled) {
            runCatching { ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName) }
                .getOrDefault(false)
        }

        // 1. Permissions Center
        LoomGlassCard(accentBorder = true) {
            Text("1. Permissions", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = LoomPalette.GoldBright)
            Text(
                "Grant these once so Loom works seamlessly across all apps, calls, camera & earbuds.",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Voice, Bluetooth & Notifications",
                subtitle = "Core mic listening and earbud routing",
                granted = hasMicPerm,
                onEnable = onRequestCoreVoicePerms,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Live Camera Vision Eye",
                subtitle = "Analyze scenes, menus, outfits, and screen errors",
                granted = hasCameraPerm,
                onEnable = onRequestCameraPerm,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Screen Control (Accessibility)",
                subtitle = "Scroll reels, tap in-app tabs, read screen & shutter",
                granted = screenEnabled,
                onEnable = { LoomAccessibilityService.openSettings(ctx) },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Display Over Apps (Floating HUD)",
                subtitle = "Show floating Obsidian & Gold HUD + switch apps",
                granted = overlayEnabled,
                onEnable = {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.fromParts("package", ctx.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Notification Access",
                subtitle = "Read/reply WhatsApp & SMS, detect active VoIP calls",
                granted = notifEnabled,
                onEnable = { NotificationCache.openListenerSettings(ctx) },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Calling & Contacts",
                subtitle = "Hands-free dialing, caller announcement & answer/end",
                granted = hasCallPerms,
                onEnable = onRequestCallPerms,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Do Not Disturb Control",
                subtitle = "Needed for Focus & Sleep quiet routines",
                granted = dndGranted,
                onEnable = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomPermissionRow(
                title = "Background Survival (Unrestricted Battery)",
                subtitle = "Prevents Vivo/iQOO from sleeping Loom in your pocket",
                granted = batteryUnrestricted,
                onEnable = {
                    runCatching {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.fromParts("package", ctx.packageName, null),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        ctx.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            )
            if (!screenEnabled || !notifEnabled) {
                OutlinedButton(
                    onClick = {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.fromParts("package", ctx.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                ) {
                    Text("App Info -> Allow Restricted Settings", fontSize = 11.sp)
                }
            }
        }

        // 2. Features We Provide Catalog
        LoomGlassCard {
            Text("2. Features We Provide", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = LoomPalette.GoldBright)
            Text(
                "Everything Loom can do hands-free (tap any Try pill to run it right now):",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            val catalog = listOf(
                Triple("Live Camera Vision", "Show objects, menus, notes & get live answers", "Look through camera"),
                Triple("Cross-App Auto-Pilot", "Multi-step inside-app search, scroll, tap & cart flow", "Open Instagram reels"),
                Triple("Floating AI HUD Pill", "Draggable overlay bar above every app (Talk / See / Read / Notes)", "Show floating hud"),
                Triple("Meeting & Speaker Key-Points Scribe", "Listen to speaker calls/lectures -> extract key points & tasks", "Start meeting scribe"),
                Triple("Quick 1-Shot + Live Call", "Fast 1-shot commands by default; silent during calls", "Morning briefing"),
                Triple("Smart Modes", "1-word Ride (Maps+Music), Focus, Gym & Sleep modes", "Ride mode"),
                Triple("Babel Fish Translator", "Live 2-way earbud interpreter & phone speaker voice-out", "Babel Fish Hindi"),
                Triple("Doomscroll & Price Coach", "Track Reels streak, exit distraction & check Amazon prices", "Break doomscroll"),
                Triple("People, Safety & Wallet", "Walk-With-Me, Fake Rescue Call, Expense & Habit streaks", "Trigger fake call"),
                Triple("Security Shield", "Blocks banking/UPI/2FA screens & redacts OTPs/keys in logs", "Check security status"),
            )
            catalog.forEachIndexed { idx, (name, desc, samplePrompt) ->
                if (idx > 0) HorizontalDivider(color = LoomPalette.Hairline)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = LoomPalette.TextPrimary)
                        Text(desc, fontSize = 11.sp, color = LoomPalette.TextSecondary)
                    }
                    FilterChip(
                        selected = false,
                        onClick = { onTryFeaturePrompt(samplePrompt) },
                        label = { Text("Try", fontSize = 11.sp, color = LoomPalette.GoldBright) },
                        colors = loomChipColors(),
                    )
                }
            }
        }

        LoomGlassCard(accentBorder = connectionOk) {
            Text("AI Engine Connection", fontWeight = FontWeight.SemiBold)
            Text(
                "Gemini Live gives real human-like audio; Groq, Claude, or Backend Proxy are also supported.",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            val providers = listOf(
                LlmProvider.GEMINI_DIRECT to "Gemini Key",
                LlmProvider.GROQ_DIRECT to "Groq Key",
                LlmProvider.PROXY to "Proxy",
                LlmProvider.ANTHROPIC_DIRECT to "Claude Key",
            )
            providers.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (prov, label) ->
                        FilterChip(
                            selected = settings.provider == prov,
                            onClick = {
                                availableModels = emptyList()
                                connectionStatus = null
                                onUpdate { s ->
                                    val nextModel = when (prov) {
                                        LlmProvider.GEMINI_DIRECT ->
                                            if (s.modelName.startsWith("gemini")) s.modelName else "gemini-3.8-flash"
                                        LlmProvider.GROQ_DIRECT ->
                                            if (s.modelName.contains("llama")) s.modelName else "llama-3.3-70b-versatile"
                                        LlmProvider.ANTHROPIC_DIRECT, LlmProvider.PROXY ->
                                            if (s.modelName.startsWith("claude")) s.modelName else com.chevi.app.BuildConfig.DEFAULT_MODEL
                                    }
                                    s.copy(provider = prov, modelName = nextModel)
                                }
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = loomChipColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (settings.provider == LlmProvider.PROXY) {
                OutlinedTextField(
                    value = settings.proxyUrl,
                    onValueChange = { url -> onUpdate { it.copy(proxyUrl = url) } },
                    label = { Text("Backend Proxy Endpoint") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = settings.debugApiKey,
                    onValueChange = { key ->
                        val sanitized = key.replace(Regex("\\s+"), "")
                        onUpdate { it.copy(debugApiKey = sanitized) }
                    },
                    label = {
                        Text(
                            when (settings.provider) {
                                LlmProvider.GEMINI_DIRECT -> "Gemini API Key (AIza..., stored locally)"
                                LlmProvider.GROQ_DIRECT -> "Groq API Key (gsk_..., stored locally)"
                                else -> "Anthropic API Key (stored locally)"
                            },
                        )
                    },
                    trailingIcon = {
                        if (settings.debugApiKey.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onUpdate { it.copy(debugApiKey = "") }
                                    connectionStatus = null
                                    availableModels = emptyList()
                                },
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear key")
                            }
                        }
                    },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = settings.modelName,
                onValueChange = { m -> onUpdate { it.copy(modelName = m) } },
                label = { Text("Model ID") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth(),
            )
            if (settings.provider == LlmProvider.GEMINI_DIRECT || settings.provider == LlmProvider.GROQ_DIRECT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { runProviderCheck(settings.provider, settings.debugApiKey) },
                        enabled = !checkingModels,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoomPalette.Gold,
                            contentColor = LoomPalette.AbyssalBg,
                        ),
                    ) {
                        Text(if (checkingModels) "Checking..." else "Test & Fetch Models", fontWeight = FontWeight.SemiBold)
                    }
                    if (connectionStatus != null) {
                        Text(
                            text = if (connectionOk) "● Connected" else "● Error",
                            color = if (connectionOk) LoomPalette.Emerald else LoomPalette.Coral,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
                if (connectionStatus != null) {
                    Text(
                        text = connectionStatus.orEmpty(),
                        color = if (connectionOk) LoomPalette.Emerald else LoomPalette.Coral,
                        fontSize = 12.sp,
                    )
                }
                val displayModels = if (availableModels.isNotEmpty()) {
                    availableModels.take(6)
                } else if (settings.provider == LlmProvider.GROQ_DIRECT) {
                    listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant")
                } else {
                    listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
                }
                displayModels.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { m ->
                            FilterChip(
                                selected = settings.modelName == m,
                                onClick = { onUpdate { it.copy(modelName = m) } },
                                label = { Text(m, fontSize = 11.sp, maxLines = 1) },
                                colors = loomChipColors(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (settings.provider == LlmProvider.GEMINI_DIRECT) {
                    HorizontalDivider(color = LoomPalette.Hairline)
                    LoomToggleRow(
                        title = "Gemini Live Call Mode (WebSocket)",
                        subtitle = "Natural 24kHz neural voice with instant interruption.",
                        checked = settings.useRealtimeCallMode,
                        onCheckedChange = { checked -> onUpdate { it.copy(useRealtimeCallMode = checked) } },
                    )
                    if (availableLiveModels.isNotEmpty()) {
                        Text("Live Voice Models:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        availableLiveModels.take(4).chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { lm ->
                                    FilterChip(
                                        selected = settings.liveModelName == lm,
                                        onClick = {
                                            onUpdate { it.copy(liveModelName = lm) }
                                            BudsService.reconnectLiveForNewVoice(ctx)
                                        },
                                        label = { Text(lm, fontSize = 10.sp, maxLines = 1) },
                                        colors = loomChipColors(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Live Neural Voice:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        OutlinedButton(onClick = { BudsService.previewNeuralVoice(ctx) }) {
                            Text("Test Live Voice", fontSize = 11.sp)
                        }
                    }
                    GeminiLiveClient.NEURAL_VOICES.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (voiceId, voiceLabel) ->
                                FilterChip(
                                    selected = settings.liveVoiceName == voiceId,
                                    onClick = {
                                        onUpdate { it.copy(liveVoiceName = voiceId) }
                                        BudsService.reconnectLiveForNewVoice(ctx)
                                    },
                                    label = { Text(voiceLabel, fontSize = 11.sp, maxLines = 1) },
                                    colors = loomChipColors(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        LoomGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Fallback TTS Voice & Speed", fontWeight = FontWeight.SemiBold)
                OutlinedButton(
                    onClick = {
                        if (settings.provider == LlmProvider.GEMINI_DIRECT && settings.debugApiKey.isNotBlank()) {
                            BudsService.previewNeuralVoice(ctx)
                        } else {
                            previewSpeech.previewVoice(
                                "Hey buddy! Loom is ready in your earbuds.",
                                CheviLanguage.ENGLISH,
                            )
                        }
                    },
                ) { Text("Test Voice") }
            }
            Text(
                "Speed: ${"%.2f".format(settings.ttsSpeechRate)}x",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            Slider(
                value = settings.ttsSpeechRate,
                onValueChange = { r -> onUpdate { it.copy(ttsSpeechRate = r) } },
                valueRange = 0.80f..1.35f,
                colors = SliderDefaults.colors(
                    thumbColor = LoomPalette.GoldBright,
                    activeTrackColor = LoomPalette.Gold,
                ),
            )
            FilterChip(
                selected = settings.ttsVoiceName.isBlank(),
                onClick = { onUpdate { it.copy(ttsVoiceName = "") } },
                label = { Text("Auto HD Voice (by language)", fontSize = 12.sp) },
                colors = loomChipColors(),
            )
            voices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { v ->
                        FilterChip(
                            selected = settings.ttsVoiceName == v.name,
                            onClick = { onUpdate { it.copy(ttsVoiceName = v.name) } },
                            label = { Text(v.label, fontSize = 11.sp, maxLines = 1) },
                            colors = loomChipColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        LoomGlassCard {
            Text("Default Music Player", fontWeight = FontWeight.SemiBold)
            Text(
                "Auto adapts cleanly to free & installed players (no paywall prompts).",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            val musicApps = listOf(
                "auto" to "Auto (Smart)",
                "youtube_music" to "YouTube Music",
                "spotify" to "Spotify",
                "jiosaavn" to "JioSaavn",
            )
            musicApps.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (id, label) ->
                        FilterChip(
                            selected = settings.preferredMusicApp == id,
                            onClick = { onUpdate { it.copy(preferredMusicApp = id) } },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = loomChipColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        LoomGlassCard(accentBorder = settings.privacyShieldEnabled) {
            Text("Security & Hands-Free Mode", fontWeight = FontWeight.SemiBold)
            Text(
                "Banking/UPI/2FA Screen Block • Secret & OTP Log Redaction • Zero-Disk Camera • Keystore Encrypted Keys",
                fontSize = 11.sp,
                color = LoomPalette.Emerald,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Quick 1-Shot Default (No Always-Live)",
                subtitle = "Earbuds, Shake, Wake Word & HUD run fast 1-shot commands instead of staying in Live Call. Tap 'Live' anytime for full call.",
                checked = settings.quickOneShotDefault,
                onCheckedChange = { checked -> onUpdate { it.copy(quickOneShotDefault = checked) } },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Strict Action Confirmation Guard",
                subtitle = "Always require verbal Yes before SOS, calls, or WhatsApp/SMS even when Fast Mode is ON.",
                checked = settings.strictActionGuard,
                onCheckedChange = { checked -> onUpdate { it.copy(strictActionGuard = checked) } },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Privacy Shield (Master Sensor Lock)",
                subtitle = "Pause wake mic, shake trigger, camera vision, and screen reading instantly.",
                checked = settings.privacyShieldEnabled,
                onCheckedChange = { checked ->
                    onUpdate { it.copy(privacyShieldEnabled = checked) }
                    BudsService.refreshSuperpowers(ctx)
                },
            )
        }

        LoomGlassCard {
            Text("Superpowers & Hands-Free Triggers", fontWeight = FontWeight.SemiBold)
            LoomToggleRow(
                title = "Floating AI HUD Pill",
                subtitle = "Obsidian & Gold mini overlay above other apps for 1-tap Talk, Camera Eye & Screen Read.",
                checked = settings.floatingHudEnabled,
                onCheckedChange = { checked ->
                    onUpdate { it.copy(floatingHudEnabled = checked) }
                    BudsService.refreshSuperpowers(ctx)
                },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Pocket Double-Shake Trigger",
                subtitle = "Shake phone twice cleanly to start/stop Live Voice without touching buttons.",
                checked = settings.shakeToTalkEnabled,
                onCheckedChange = { checked ->
                    onUpdate { it.copy(shakeToTalkEnabled = checked) }
                    BudsService.refreshSuperpowers(ctx)
                },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "\"Hey Loom\" Standby Mic (Optional)",
                subtitle = "Keep OFF to prevent Bluetooth 'cling' A2DP chirps; Double-Shake, Floating HUD & Earbud tap stay silent.",
                checked = settings.wakePhraseEnabled,
                onCheckedChange = { checked ->
                    onUpdate { it.copy(wakePhraseEnabled = checked) }
                    BudsService.refreshSuperpowers(ctx)
                },
            )
        }

        LoomGlassCard {
            LoomToggleRow(
                title = "Direct Mic Capture (VAD)",
                subtitle = "Bypasses buggy phone SpeechRecognizer for Gemini & Groq.",
                checked = settings.useDirectMicVad,
                onCheckedChange = { checked -> onUpdate { it.copy(useDirectMicVad = checked) } },
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            Text("Preferred Speech Language", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val langs = listOf(
                "auto" to "Auto (detect)",
                "te-IN" to "Telugu (te-IN)",
                "hi-IN" to "Hindi (hi-IN)",
                "en-IN" to "English India",
            )
            langs.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (code, label) ->
                        FilterChip(
                            selected = settings.preferredSpeechLang == code,
                            onClick = { onUpdate { it.copy(preferredSpeechLang = code) } },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = loomChipColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsTab(
    audioDiag: AudioDiagnostics,
    triggerDiag: TriggerDiagnostics,
    onRefresh: () -> Unit,
    onToggleTapTest: (Boolean) -> Unit,
    onOpenAssistantSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val workspace = remember { LocalWorkspaceStore.get(ctx) }
    val routinesCount = workspace.getRoutines().size
    val notesCount = workspace.getNotes().size
    val remindersCount = workspace.getReminders().size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LoomStudioHeader(
            eyebrow = "EARBUDS & ROUTING",
            title = "Audio",
            trailing = {
                OutlinedButton(onClick = onRefresh) { Text("Refresh", fontSize = 12.sp) }
            },
        )

        LoomGlassCard(accentBorder = audioDiag.earbudsConnected) {
            Text("Earbuds & Routing", fontWeight = FontWeight.SemiBold)
            Text("Earbuds connected: ${if (audioDiag.earbudsConnected) "YES (${audioDiag.connectedBudsName ?: "BT"})" else "NO"}")
            Text("Bluetooth SCO/BLE mic ready: ${if (audioDiag.bluetoothScoAvailable) "YES" else "NO"}")
            Text("Mic route: ${audioDiag.activeMicRoute}", fontSize = 13.sp)
            Text("Output route: ${audioDiag.activeOutputRoute}", fontSize = 13.sp)
            Text("Outputs: ${audioDiag.outputDevices.joinToString()}", fontSize = 12.sp, color = LoomPalette.TextSecondary)
        }

        LoomGlassCard {
            Text("Earbud Trigger Diagnostics", fontWeight = FontWeight.SemiBold)
            Text("MediaSession active: ${if (triggerDiag.mediaSessionActive) "YES" else "NO (start Loom first)"}")
            Text("Last earbud key: ${triggerDiag.lastKeyName} (${triggerDiag.lastKeyCode ?: "-"}) @ ${triggerDiag.lastKeyTime}")
            Text("Last trigger source: ${triggerDiag.lastTriggerSource}", fontSize = 13.sp)
            HorizontalDivider(color = LoomPalette.Hairline)
            LoomToggleRow(
                title = "Earbud Tap Test Mode",
                subtitle = "Inspect earbud button key events without calling AI.",
                checked = triggerDiag.tapTestMode,
                onCheckedChange = onToggleTapTest,
            )
        }

        LoomGlassCard {
            Text("Digital Assistant Trigger", fontWeight = FontWeight.SemiBold)
            Text(
                "Default Assistant: ${if (triggerDiag.isDefaultAssistant) "Loom (Active)" else "Not set"}",
                fontSize = 13.sp,
            )
            Text(
                "Set Loom as Default Assistant to launch from earbud long-press or power hold.",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            OutlinedButton(onClick = onOpenAssistantSettings) {
                Text("Open Digital Assistant Settings")
            }
        }

        LoomGlassCard {
            Text("Offline Workspace Snapshot", fontWeight = FontWeight.SemiBold)
            Text(
                "Saved locally: $routinesCount routines • $remindersCount reminders • $notesCount quick notes",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            Text(
                "Manage all phone permissions cleanly in Settings -> 1. Permissions.",
                fontSize = 11.sp,
                color = LoomPalette.TextSecondary,
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            Text("Share Redacted Debug Log", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                "API keys, OTPs, PINs, card numbers, and IDs are automatically stripped before sharing.",
                fontSize = 11.sp,
                color = LoomPalette.TextSecondary,
            )
            OutlinedButton(onClick = { CheviLogger.shareRedactedLog(ctx) }) {
                Text("Share Debug Log (.txt)", fontSize = 12.sp, color = LoomPalette.Aqua)
            }
        }
    }
}

@Composable
private fun LoomPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = LoomPalette.TextPrimary)
            Text(subtitle, fontSize = 11.sp, color = LoomPalette.TextSecondary)
        }
        if (granted) {
            Surface(
                shape = CircleShape,
                color = LoomPalette.Emerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.45f)),
            ) {
                Text(
                    "Active",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoomPalette.Emerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        } else {
            OutlinedButton(onClick = onEnable, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                Text("Allow", fontSize = 11.sp, color = LoomPalette.GoldBright)
            }
        }
    }
}

@Composable
private fun ProfileTab(
    settings: CheviSettings,
    usage: DailyUsage,
    onUpdate: ((CheviSettings) -> CheviSettings) -> Unit,
) {
    val ctx = LocalContext.current
    val memDb = remember { FriendMemoryDb.get(ctx) }
    var activeProfile by remember { mutableStateOf(memDb.getContextProfile()) }
    var factCount by remember { mutableIntStateOf(memDb.countFacts()) }
    val cardCount = remember { memDb.countStudyCards() }
    val openTasks = remember { memDb.listTasks(includeCompleted = false, limit = 5) }
    val peopleNotes = remember { memDb.listPeopleNotes(limit = 5) }
    val streaks = remember { memDb.listHabitStreaks(limit = 5) }
    var sosName by remember { mutableStateOf(memDb.getSosContact()?.first ?: "") }
    var sosPhone by remember { mutableStateOf(memDb.getSosContact()?.second ?: "") }
    var homePlace by remember { mutableStateOf(memDb.getState(FriendMemoryDb.STATE_HOME_PLACE, "")) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Gold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedLabelColor = LoomPalette.Gold,
        unfocusedLabelColor = LoomPalette.TextSecondary,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LoomStudioHeader(eyebrow = "PERSONALIZATION", title = "Profile")

        LoomGlassCard(elevated = true) {
            Text("Personal Identity", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = settings.userName,
                onValueChange = { name -> onUpdate { it.copy(userName = name) } },
                label = { Text("Your name (e.g. Subbu)") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = homePlace,
                onValueChange = { place ->
                    homePlace = place
                    memDb.setState(FriendMemoryDb.STATE_HOME_PLACE, place.trim())
                },
                label = { Text("Home / Hostel location (for Ride Mode Maps)") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider(color = LoomPalette.Hairline)
            Text("Active Context Mode", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            val profiles = listOf(
                "normal" to "Normal",
                "commute" to "Commute",
                "gym" to "Gym",
                "study" to "Study",
                "sleep" to "Sleep",
            )
            profiles.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (id, label) ->
                        FilterChip(
                            selected = activeProfile == id,
                            onClick = {
                                activeProfile = id
                                memDb.setContextProfile(id)
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = loomChipColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        LoomGlassCard(accentBorder = settings.privacyShieldEnabled) {
            Text("Security & Call Privacy", fontWeight = FontWeight.SemiBold)
            Text(
                SecurityGuard.securitySummary(ctx),
                fontSize = 12.sp,
                color = if (settings.privacyShieldEnabled) LoomPalette.GoldBright else LoomPalette.Emerald,
            )
            Text(
                "Call Quiet Guard: Automatic ON (pauses wake mic, shake & speech during WhatsApp and normal phone calls)",
                fontSize = 11.sp,
                color = LoomPalette.TextSecondary,
            )
        }

        LoomGlassCard {
            Text("Memory, Tasks & Habits", fontWeight = FontWeight.SemiBold)
            Text(
                "$factCount remembered facts • $cardCount study cards • ${openTasks.size} pending tasks • ${streaks.size} streaks",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            if (peopleNotes.isNotEmpty()) {
                HorizontalDivider(color = LoomPalette.Hairline)
                Text("People Whisper Notes:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LoomPalette.GoldBright)
                peopleNotes.forEach { p ->
                    Text("• ${p.name} (${p.relation}): ${p.lastTopic}", fontSize = 12.sp, color = LoomPalette.TextPrimary)
                }
            }
            if (streaks.isNotEmpty()) {
                HorizontalDivider(color = LoomPalette.Hairline)
                Text("Habit Streaks:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LoomPalette.Aqua)
                streaks.forEach { h ->
                    Text("• ${h.name}: ${h.streakCount} day(s)", fontSize = 12.sp, color = LoomPalette.TextPrimary)
                }
            }
            OutlinedButton(
                onClick = {
                    memDb.clearAllMemories()
                    factCount = memDb.countFacts()
                    Toast.makeText(ctx, "Cleared remembered friend facts", Toast.LENGTH_SHORT).show()
                },
            ) {
                Text("Clear Long-Term Memories")
            }
        }

        LoomGlassCard {
            Text("Walk-With-Me & SOS Emergency Contact", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = sosName,
                    onValueChange = {
                        sosName = it
                        memDb.setSosContact(sosName, sosPhone)
                    },
                    label = { Text("SOS Name") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sosPhone,
                    onValueChange = {
                        sosPhone = it
                        memDb.setSosContact(sosName, sosPhone)
                    },
                    label = { Text("SOS Phone") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        LoomGlassCard {
            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) {
                    val res = LoomBackupManager.exportToUri(ctx, uri)
                    Toast.makeText(ctx, res.message, Toast.LENGTH_LONG).show()
                }
            }
            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    val res = LoomBackupManager.importFromUri(ctx, uri)
                    factCount = memDb.countFacts()
                    Toast.makeText(ctx, res.message, Toast.LENGTH_LONG).show()
                }
            }
            Text("Backup & Restore (Local JSON)", fontWeight = FontWeight.SemiBold)
            Text(
                "Export or restore memories, tasks, notes, reminders, Learn progress & Interview history. API keys are never included.",
                fontSize = 12.sp,
                color = LoomPalette.TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("loom-backup.json") },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Export JSON", fontSize = 12.sp, color = LoomPalette.GoldBright)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Import JSON", fontSize = 12.sp, color = LoomPalette.Aqua)
                }
            }
            HorizontalDivider(color = LoomPalette.Hairline)
            Text("Privacy & Data Notice", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
            Text(
                "All personal memories, logs, and encrypted API keys stay on this device (Android allowBackup=false). Audio and images are sent directly to your configured AI provider only when you invoke them. Banking, UPI, and password manager screens are automatically blocked.",
                fontSize = 11.sp,
                color = LoomPalette.TextSecondary,
                lineHeight = 16.sp,
            )
        }

        LoomGlassCard {
            Text("Today's Usage", fontWeight = FontWeight.SemiBold)
            Text(
                "Voice used today: ${usage.voiceSeconds}s / ${settings.dailyVoiceLimitMinutes * 60}s • Requests: ${usage.requests}",
                fontSize = 13.sp,
            )
            Text(
                "Device Session ID: ${usage.clientId.take(12)}...",
                fontSize = 11.sp,
                color = LoomPalette.TextSecondary,
            )
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun okLabel(ok: Boolean): String = if (ok) "GRANTED" else "MISSING"
