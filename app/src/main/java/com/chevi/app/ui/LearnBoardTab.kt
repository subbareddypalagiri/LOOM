package com.chevi.app.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chevi.app.learn.ChalkSketchSpec
import com.chevi.app.learn.DeepLearnSubModule
import com.chevi.app.learn.DeepStep
import com.chevi.app.learn.DiagramFetcher
import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.learn.LearnAudioPlayer
import com.chevi.app.learn.LearnBoardState
import com.chevi.app.learn.LearnChapter
import com.chevi.app.learn.LearnCoachEngine
import com.chevi.app.learn.LearnPdfExporter
import com.chevi.app.learn.LearnQuizQuestion
import com.chevi.app.learn.LearnRevisionStore
import com.chevi.app.learn.LearnScreen
import com.chevi.app.learn.LearnSearchIndex
import com.chevi.app.learn.LearnStore
import com.chevi.app.learn.MasterDeepLearnCatalog
import com.chevi.app.learn.MasterSyllabusCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.BreakIterator
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnBoardTab(
    onRunPrompt: (String) -> Unit,
    onStartLiveCall: () -> Unit,
    liveCallActive: Boolean,
    onOpenInterviewStudio: ((String) -> Unit)? = null,
    onFullscreenChange: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val learnStore = remember { LearnStore.get(ctx) }
    val revisionStore = remember { LearnRevisionStore.get(ctx) }
    val audioPlayer = remember { LearnAudioPlayer.get(ctx) }
    val coachEngine = remember { LearnCoachEngine.get(ctx) }
    val state by learnStore.state.collectAsState()
    val revState by revisionStore.state.collectAsState()
    val audioState by audioPlayer.state.collectAsState()

    var showNotepadSheet by remember { mutableStateOf(false) }
    var showRevisionSheet by remember { mutableStateOf(false) }
    var showCheatSheet by remember { mutableStateOf(false) }
    var showPracticeLab by remember { mutableStateOf(false) }
    var showMockInterview by remember { mutableStateOf(false) }
    var showStudyPlan by remember { mutableStateOf(false) }
    var showPhotoToCourse by remember { mutableStateOf(false) }
    var zoomDiagram by remember { mutableStateOf(false) }

    val activeChTitle = state.chapters.firstOrNull { it.number == state.currentChapterNumber }?.title
        ?: state.lessonTitle.ifBlank { state.courseTitle.ifBlank { "Core Programming" } }
    val activeChTopics = state.chapters.firstOrNull { it.number == state.currentChapterNumber }?.keyTopics.orEmpty()

    val exportPdfNow: (com.chevi.app.learn.ChapterCheatSheet?) -> Unit = { cs ->
        val txt = LearnPdfExporter.buildPlainExportText(state, cs)
        val title = cs?.let { "${it.courseTitle} — Ch ${it.chapterNumber} Cheat Sheet" }
            ?: "${state.courseTitle.ifBlank { "Loom Study" }} Notes"
        LearnPdfExporter.exportAndSharePdf(ctx, title, txt).onFailure {
            Toast.makeText(ctx, "PDF export failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val activeScreen = state.activeScreen
    LaunchedEffect(activeScreen) {
        onFullscreenChange(activeScreen == LearnScreen.BLACKBOARD || activeScreen == LearnScreen.DEEP_LEARN)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChange(false) }
    }
    BackHandler(enabled = activeScreen == LearnScreen.BLACKBOARD || activeScreen == LearnScreen.DEEP_LEARN) {
        learnStore.setActiveScreen(LearnScreen.SYLLABUS)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AudioLectureMiniBar(
            audioState = audioState,
            onTogglePause = { audioPlayer.togglePauseResume() },
            onPrev = { audioPlayer.skipPrevSub() },
            onNext = { audioPlayer.skipNextSub() },
            onCycleSpeed = { audioPlayer.cycleSpeed() },
            onAskDoubt = {
                if (audioState.isPlaying && !audioState.isPaused) audioPlayer.togglePauseResume()
                learnStore.markLessonTurnActive()
                onRunPrompt("I paused the audio lecture at '${audioState.subModuleTitle}' in '${audioState.courseTitle}'. Explain this concept simply and wait for my doubt in ${state.preferredLanguage}.")
            },
            onRetryNeural = {
                audioPlayer.startChapterLecture(
                    courseTitle = state.courseTitle.ifBlank { audioState.courseTitle },
                    chapterNumber = audioState.chapterNumber,
                    chapterTitle = audioState.chapterTitle,
                    subModules = state.deepLearn.subModules,
                    startSubIndex = audioState.subModuleIndex,
                    language = state.preferredLanguage,
                    detailProvider = { idx -> learnStore.state.value.deepLearn.detailsByIndex[idx] },
                    onSubChanged = { idx -> learnStore.selectDeepLearnSubModule(idx) },
                )
            },
            onStop = { audioPlayer.stop() },
        )

        AnimatedContent(
            targetState = activeScreen,
            modifier = Modifier.weight(1f),
        transitionSpec = {
            if (targetState == LearnScreen.BLACKBOARD) {
                (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { (it * 0.22f).toInt() } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(260)) { -(it * 0.14f).toInt() } + fadeOut(tween(170)))
            } else {
                (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { -(it * 0.14f).toInt() } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(260)) { (it * 0.22f).toInt() } + fadeOut(tween(170)))
            }.using(SizeTransform(clip = false))
        },
        label = "learn_screen_route",
    ) { screen ->
        when (screen) {
            LearnScreen.SYLLABUS -> {
                SubjectsSyllabusScreen(
                    state = state,
                    learnStore = learnStore,
                    liveCallActive = liveCallActive,
                    onStartLiveCall = onStartLiveCall,
                    onOpenNotes = { showNotepadSheet = true },
                    dueRevisionCount = revState.dueCards().size,
                    streakDays = revState.studyPlan.streakDays,
                    onOpenRevision = { showRevisionSheet = true },
                    onOpenCheatSheet = {
                        showCheatSheet = true
                        revisionStore.generateCheatSheetAsync(
                            courseTitle = state.courseTitle.ifBlank { "Java Programming" },
                            chapterNumber = state.currentChapterNumber,
                            chapterTitle = activeChTitle,
                            keyTopics = activeChTopics,
                            language = state.preferredLanguage,
                        )
                    },
                    onOpenPracticeLab = {
                        showPracticeLab = true
                        coachEngine.generateChallenge(state.courseTitle.ifBlank { "Java" }, activeChTitle, state.preferredLanguage)
                    },
                    onOpenMockInterview = {
                        if (onOpenInterviewStudio != null) {
                            onOpenInterviewStudio(state.courseTitle.ifBlank { "Java Programming" })
                        } else {
                            showMockInterview = true
                        }
                    },
                    onOpenStudyPlan = { showStudyPlan = true },
                    onOpenPhotoToCourse = { showPhotoToCourse = true },
                    onExportPdf = { exportPdfNow(revState.activeCheatSheet) },
                    onSelectSearchHit = { hit ->
                        learnStore.loadMasterSyllabusForSubject(hit.courseTitle, state.preferredLanguage)
                        learnStore.openDeepLearnChapter(hit.chapterNumber, autoStartFirst = true, initialSubIndex = hit.subIndex)
                    },
                    onOpenBlackboard = { learnStore.setActiveScreen(LearnScreen.BLACKBOARD) },
                    onOpenDeepLearnChapter = { chNum, subIdx ->
                        learnStore.openDeepLearnChapter(chNum, autoStartFirst = true, initialSubIndex = subIdx)
                    },
                    onRunPromptAndOpenBoard = { prompt ->
                        learnStore.markLessonTurnActive()
                        learnStore.setActiveScreen(LearnScreen.BLACKBOARD)
                        onRunPrompt(prompt)
                    },
                )
            }

            LearnScreen.BLACKBOARD -> {
                ClassroomBlackboardScreen(
                    state = state,
                    liveCallActive = liveCallActive,
                    onBackToSyllabus = { learnStore.setActiveScreen(LearnScreen.SYLLABUS) },
                    onStartLiveCall = onStartLiveCall,
                    onRefreshDiagram = {
                        val chTitle = state.chapters.firstOrNull { it.number == state.currentChapterNumber }?.title.orEmpty()
                        val query = state.diagramTitle.ifBlank { chTitle }.ifBlank { state.lessonTitle }.ifBlank { state.courseTitle }
                        val scopedQuery = if (state.courseTitle.isNotBlank() && !query.contains(state.courseTitle, ignoreCase = true)) {
                            "${state.courseTitle} $query"
                        } else {
                            query
                        }
                        if (scopedQuery.isNotBlank()) {
                            learnStore.fetchDiagramAsync(scopedQuery, state.currentChapterNumber)
                        }
                    },
                    onPinToNotes = {
                        val saved = learnStore.pinCurrentBoardToNotes()
                        val msg = if (saved != null) "Saved Ch ${saved.chapterNumber} board to Notepad" else "Nothing on board to save yet"
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                    },
                    onOpenNotes = { showNotepadSheet = true },
                    onExplainAgain = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Explain '${state.lessonTitle.ifBlank { state.courseTitle }}' deeply like an expert teacher in ${state.preferredLanguage}. Don't rush through brief bullet points — teach WHY it works, step-by-step internals, and update teach_on_board with detailed deep_steps sketches and quiz_json.",
                        )
                    },
                    onMoreExample = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Give another crystal-clear live coding or real-world example with step-by-step trace for '${state.lessonTitle.ifBlank { state.courseTitle }}' in ${state.preferredLanguage} and update the Blackboard with teach_on_board.",
                        )
                    },
                    onQuizMe = {
                        learnStore.openQuizPanel()
                    },
                    onOpenDeepLearn = {
                        learnStore.openDeepLearnChapter(state.currentChapterNumber)
                    },
                    onSelectDeepStep = { idx -> learnStore.setActiveDeepStep(idx) },
                    onGenerateDeepSteps = { learnStore.generateDeepExplanationAsync() },
                    onAskDeepStepVoice = { step ->
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Explain Deep Step ${step.stepNumber} ('${step.title}') of '${state.lessonTitle.ifBlank { state.courseTitle }}' in ${state.preferredLanguage} thoroughly like a patient expert mentor, walking through the sketch and code trace.",
                        )
                    },
                    onNextChapter = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Mark Chapter ${state.currentChapterNumber} complete with learn_progress(action='complete_chapter') and immediately teach the next chapter in ${state.preferredLanguage} deeply on the Blackboard using teach_on_board with deep_steps and quiz_json.",
                        )
                    },
                    onQuickStartDefault = {
                        val topic = state.courseTitle.ifBlank { "Java" }
                        learnStore.loadMasterSyllabusForSubject(topic, state.preferredLanguage)
                        learnStore.markLessonTurnActive()
                        learnStore.setActiveScreen(LearnScreen.BLACKBOARD)
                        onRunPrompt(
                            "Start a complete Learn Anything course on '$topic' in '${state.preferredLanguage}' from Chapter 1 to the end with zero skipped chapters and immediately teach Chapter 1 in expert depth on the Blackboard using teach_on_board (including deep_steps sketches and quiz_json).",
                        )
                    },
                    onZoomDiagram = { zoomDiagram = true },
                )
            }

            LearnScreen.DEEP_LEARN -> {
                DeepLearnMasterclassScreen(
                    state = state,
                    deepLearn = state.deepLearn,
                    onBackToSyllabus = { learnStore.setActiveScreen(LearnScreen.SYLLABUS) },
                    onOpenBlackboard = { learnStore.setActiveScreen(LearnScreen.BLACKBOARD) },
                    onSelectSubModule = { idx -> learnStore.selectDeepLearnSubModule(idx) },
                    onRegenerateSubModule = { idx ->
                        learnStore.generateDeepLearnDetailAsync(state.deepLearn.chapterNumber, idx, forceRefresh = true)
                    },
                    onMarkDoneAndNext = { idx -> learnStore.markDeepLearnSubComplete(idx, advanceNext = true) },
                    onTeachSubOnBuds = { sub ->
                        if (audioState.isPlaying) audioPlayer.stop()
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "DEEP LEARN VOICE LECTURE (${state.preferredLanguage}): Teach Sub-lesson ${sub.index + 1}/${state.deepLearn.subModules.size} '${sub.title}' (approx ${sub.estimatedMinutes} min depth) of Chapter ${state.deepLearn.chapterNumber} ('${state.deepLearn.chapterTitle}') in ${state.courseTitle}. Focus areas: ${sub.focusAreas}. Explain EVERY detail patiently like a great professor — do NOT skip or rush through brief summaries!",
                        )
                    },
                    onNextChapterDeepLearn = {
                        val nextNum = state.chapters
                            .firstOrNull { it.number > state.deepLearn.chapterNumber }?.number
                        if (nextNum != null) {
                            learnStore.openDeepLearnChapter(nextNum)
                        }
                    },
                    onOpenQuiz = { learnStore.openQuizPanel() },
                    onPlayAudioLecture = { startIdx ->
                        if (liveCallActive) {
                            Toast.makeText(ctx, "End your Live Call first so two voices don't overlap.", Toast.LENGTH_SHORT).show()
                        } else {
                            audioPlayer.startChapterLecture(
                                courseTitle = state.courseTitle.ifBlank { state.deepLearn.chapterTitle },
                                chapterNumber = state.deepLearn.chapterNumber,
                                chapterTitle = state.deepLearn.chapterTitle,
                                subModules = state.deepLearn.subModules,
                                startSubIndex = startIdx,
                                language = state.preferredLanguage,
                                detailProvider = { idx -> learnStore.state.value.deepLearn.detailsByIndex[idx] },
                                onSubChanged = { idx -> learnStore.selectDeepLearnSubModule(idx) },
                            )
                        }
                    },
                    onToggleAudioPause = { audioPlayer.togglePauseResume() },
                    audioState = audioState,
                    onExportPdf = { exportPdfNow(revState.activeCheatSheet) },
                )
            }
        }
    }
    }

    if (showRevisionSheet) {
        RevisionDeckSheet(onDismiss = { showRevisionSheet = false })
    }
    if (showCheatSheet) {
        CheatSheetModal(
            state = state,
            onDismiss = { showCheatSheet = false },
            onExportPdf = { exportPdfNow(it) },
        )
    }
    if (showStudyPlan) {
        StudyPlanSheet(
            state = state,
            onDismiss = { showStudyPlan = false },
            onOpenSubChapter = { chNum, subIdx ->
                showStudyPlan = false
                learnStore.openDeepLearnChapter(chNum, autoStartFirst = true, initialSubIndex = subIdx)
            },
        )
    }
    if (showPracticeLab) {
        PracticeLabSheet(
            courseTitle = state.courseTitle.ifBlank { "Java Programming" },
            topicTitle = activeChTitle,
            language = state.preferredLanguage,
            onDismiss = { showPracticeLab = false },
        )
    }
    if (showMockInterview) {
        MockInterviewSheet(
            defaultTopic = state.courseTitle.ifBlank { activeChTitle },
            language = state.preferredLanguage,
            onDismiss = { showMockInterview = false },
            onVoiceInterview = { prompt ->
                if (audioState.isPlaying) audioPlayer.stop()
                learnStore.markLessonTurnActive()
                onRunPrompt(prompt)
            },
        )
    }
    if (showPhotoToCourse) {
        PhotoToCourseSheet(
            preferredLanguage = state.preferredLanguage,
            onDismiss = { showPhotoToCourse = false },
            onCourseCreated = { subject, chaptersRaw ->
                learnStore.startCourse(subject, state.preferredLanguage, chaptersRaw, freshStart = true)
            },
        )
    }

    if (state.isQuizOpen) {
        ChalkboardQuizSheet(
            state = state,
            onDismiss = { learnStore.closeQuizPanel() },
            onSelectOption = { qIdx, optIdx -> learnStore.selectQuizOption(qIdx, optIdx) },
            onNextQuestion = { learnStore.nextQuizQuestion() },
            onRetry = { learnStore.retryQuiz() },
            onGenerateFresh = { learnStore.generateQuizAsync(forceRefresh = true) },
            onAskVoiceExplanation = { question ->
                if (audioState.isPlaying) audioPlayer.stop()
                learnStore.closeQuizPanel()
                learnStore.markLessonTurnActive()
                onRunPrompt(
                    "Explain this quiz question from '${state.lessonTitle.ifBlank { state.courseTitle }}' cleanly in ${state.preferredLanguage}: ${question.question}",
                )
            },
            onNextChapter = {
                if (audioState.isPlaying) audioPlayer.stop()
                learnStore.closeQuizPanel()
                learnStore.markLessonTurnActive()
                onRunPrompt(
                    "Mark Chapter ${state.currentChapterNumber} complete with learn_progress(action='complete_chapter') and immediately teach the next chapter in ${state.preferredLanguage} deeply on the Blackboard using teach_on_board.",
                )
            },
        )
    }

    if (showNotepadSheet) {
        StudentNotepadSheet(
            state = state,
            onDismiss = { showNotepadSheet = false },
            onAddNote = { text -> learnStore.addStudentNote(text) != null },
            onPinBoard = {
                val saved = learnStore.pinCurrentBoardToNotes()
                Toast.makeText(
                    ctx,
                    if (saved != null) "Pinned board to Notes" else "Open a lesson first to pin notes",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDeleteNote = { id -> learnStore.deleteStudentNote(id) },
        )
    }

    if (zoomDiagram && state.diagramImagePath.isNotBlank()) {
        val zoomBmp by produceState<Bitmap?>(initialValue = null, key1 = state.diagramImagePath) {
            value = withContext(Dispatchers.IO) {
                DiagramFetcher.decodeSampledBitmap(state.diagramImagePath, reqWidth = 1400, reqHeight = 1400)
            }
        }
        zoomBmp?.let { bmp ->
            DiagramZoomDialog(
                bitmap = bmp,
                caption = state.diagramCaption.ifBlank { state.diagramTitle.ifBlank { "Reference Diagram" } },
                onDismiss = { zoomDiagram = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectsSyllabusScreen(
    state: LearnBoardState,
    learnStore: LearnStore,
    liveCallActive: Boolean,
    onStartLiveCall: () -> Unit,
    onOpenNotes: () -> Unit,
    dueRevisionCount: Int,
    streakDays: Int,
    onOpenRevision: () -> Unit,
    onOpenCheatSheet: () -> Unit,
    onOpenPracticeLab: () -> Unit,
    onOpenMockInterview: () -> Unit,
    onOpenStudyPlan: () -> Unit,
    onOpenPhotoToCourse: () -> Unit,
    onExportPdf: () -> Unit,
    onSelectSearchHit: (com.chevi.app.learn.SearchHit) -> Unit,
    onOpenBlackboard: () -> Unit,
    onOpenDeepLearnChapter: (chapterNum: Int, subIndex: Int?) -> Unit,
    onRunPromptAndOpenBoard: (String) -> Unit,
) {
    var subjectInput by remember(state.courseTitle) { mutableStateOf(state.courseTitle) }
    var searchQuery by remember { mutableStateOf("") }
    val searchHits = remember(searchQuery) { LearnSearchIndex.search(searchQuery, maxResults = 16) }
    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Gold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedTextColor = LoomPalette.TextPrimary,
        unfocusedTextColor = LoomPalette.TextPrimary,
        focusedPlaceholderColor = LoomPalette.TextSecondary,
        unfocusedPlaceholderColor = LoomPalette.TextSecondary,
    )
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = LoomPalette.Gold.copy(alpha = 0.18f),
        selectedLabelColor = LoomPalette.GoldBright,
        selectedLeadingIconColor = LoomPalette.GoldBright,
        containerColor = Color.White.copy(alpha = 0.04f),
        labelColor = LoomPalette.TextSecondary,
    )

    val doneCount = remember(state.chapters) { state.chapters.count { it.completed } }
    val rawProgress = if (state.chapters.isNotEmpty()) doneCount.toFloat() / state.chapters.size else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "syllabus_progress",
    )

    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val categories = remember { listOf("All", "Core CS", "Languages", "AI & Data", "Cloud & Sec", "ECE") }

    val presetSpecs = remember {
        listOf(
            // Languages
            SubjectPresetUi("Java", "java", "OOP · JVM · Threads", "Languages", 15, Icons.Rounded.Code, LoomPalette.Aqua),
            SubjectPresetUi("Python", "python", "Core · Data · Async", "Languages", 14, Icons.Rounded.Terminal, LoomPalette.Emerald),
            SubjectPresetUi("C & C++", "c++", "Pointers · STL · RAII", "Languages", 14, Icons.Rounded.Code, LoomPalette.GoldBright),
            SubjectPresetUi("Kotlin & Android", "kotlin", "Coroutines · Compose", "Languages", 12, Icons.Rounded.Terminal, LoomPalette.Emerald),
            SubjectPresetUi("Web / React", "web / react", "HTML · JS · Hooks", "Languages", 14, Icons.Rounded.Language, LoomPalette.Gold),
            // Core CS (B.Tech)
            SubjectPresetUi("DSA", "dsa", "Arrays · Graphs · DP", "Core CS", 15, Icons.Rounded.AccountTree, LoomPalette.GoldBright),
            SubjectPresetUi("Operating Systems", "operating systems", "Scheduling · Paging", "Core CS", 14, Icons.Rounded.Memory, LoomPalette.Coral),
            SubjectPresetUi("Computer Networks", "computer networks", "TCP/IP · Routing · TLS", "Core CS", 14, Icons.Rounded.Hub, LoomPalette.Aqua),
            SubjectPresetUi("SQL & DBMS", "sql", "Joins · Indexes · ACID", "Core CS", 12, Icons.Rounded.Storage, LoomPalette.Aqua),
            SubjectPresetUi("COA", "coa", "Pipeline · Cache · RISC", "Core CS", 12, Icons.Rounded.Memory, LoomPalette.Gold),
            SubjectPresetUi("Discrete Math & TOC", "discrete math", "DFA · CFG · Turing · NP", "Core CS", 13, Icons.Rounded.AccountTree, LoomPalette.GoldBright),
            SubjectPresetUi("Compiler Design", "compiler design", "Lexer · LR · SSA · LLVM", "Core CS", 12, Icons.Rounded.Terminal, LoomPalette.Emerald),
            SubjectPresetUi("Software Eng & LLD", "software engineering", "SOLID · Patterns · UML", "Core CS", 12, Icons.Rounded.Architecture, LoomPalette.Gold),
            SubjectPresetUi("System Design", "system design", "Scale · Cache · Kafka", "Core CS", 12, Icons.Rounded.Architecture, LoomPalette.Coral),
            // AI & Data
            SubjectPresetUi("AI & ML", "machine learning", "Trees · SVM · Gradient", "AI & Data", 14, Icons.Rounded.Psychology, LoomPalette.Emerald),
            SubjectPresetUi("Deep Learning & LLMs", "deep learning", "CNNs · Transformers · RAG", "AI & Data", 14, Icons.Rounded.AutoAwesome, LoomPalette.GoldBright),
            // Cloud & Security
            SubjectPresetUi("Cloud & Kubernetes", "kubernetes", "Docker · K8s · CI/CD", "Cloud & Sec", 13, Icons.Rounded.Cloud, LoomPalette.Aqua),
            SubjectPresetUi("Cybersecurity", "cybersecurity", "Crypto · OWASP · PKI", "Cloud & Sec", 13, Icons.Rounded.Security, LoomPalette.Coral),
            // ECE / Hardware
            SubjectPresetUi("Digital & Embedded", "digital electronics", "K-Maps · ARM · RTOS", "ECE", 12, Icons.Rounded.Memory, LoomPalette.Gold),
        )
    }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == "All") presetSpecs
        else presetSpecs.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Editorial Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LOOM CLASSROOM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        color = LoomPalette.GoldMuted,
                    )
                    Text(
                        text = "Learn Anything",
                        style = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.04).em,
                            lineHeight = 34.sp,
                            brush = Brush.linearGradient(
                                colors = listOf(LoomPalette.TextPrimary, LoomPalette.GoldBright),
                            ),
                        ),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (liveCallActive) LoomPalette.Emerald.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            1.dp,
                            if (liveCallActive) LoomPalette.Emerald.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                        ),
                        modifier = Modifier
                            .pressScale()
                            .clickable { onStartLiveCall() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (liveCallActive) LoomPalette.Emerald else LoomPalette.GoldMuted),
                            )
                            Text(
                                text = if (liveCallActive) "Live Buds" else "Buds",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (liveCallActive) LoomPalette.Emerald else LoomPalette.TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .pressScale()
                            .clickable { onOpenNotes() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.EditNote,
                                contentDescription = "Open study notes",
                                tint = LoomPalette.GoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            if (state.studentNotes.isNotEmpty()) {
                                Text(
                                    text = "${state.studentNotes.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoomPalette.GoldBright,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1b. Instant Search across all 19 subjects & ~1,500 sub-chapters + Power Toolkit
        item(key = "instant_search_and_tools") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LearnInstantSearchCard(
                    query = searchQuery,
                    hits = searchHits,
                    onQueryChange = { searchQuery = it },
                    onSelectHit = { hit ->
                        searchQuery = ""
                        onSelectSearchHit(hit)
                    },
                )
                LearnPowerToolkitStrip(
                    dueRevisionCount = dueRevisionCount,
                    streakDays = streakDays,
                    onOpenRevision = onOpenRevision,
                    onOpenCheatSheet = onOpenCheatSheet,
                    onOpenPracticeLab = onOpenPracticeLab,
                    onOpenMockInterview = onOpenMockInterview,
                    onOpenStudyPlan = onOpenStudyPlan,
                    onOpenPhotoToCourse = onOpenPhotoToCourse,
                    onExportPdf = onExportPdf,
                )
            }
        }

        // 2. Active Course Resume Card
        if (state.courseTitle.isNotBlank() && state.chapters.isNotEmpty()) {
            item(key = "resume_hero") {
                val activeCh = state.chapters.firstOrNull { it.number == state.currentChapterNumber } ?: state.chapters.first()
                LoomGlassCard(elevated = true, accentBorder = true, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ACTIVE COURSE · ${state.preferredLanguage.uppercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.06.em,
                            color = LoomPalette.Gold,
                            modifier = Modifier.weight(1f),
                        )
                        LoomPillBadge(
                            text = "$doneCount/${state.chapters.size} Done",
                            dotColor = LoomPalette.Emerald,
                        )
                    }
                    Text(
                        text = state.courseTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em,
                        color = LoomPalette.TextPrimary,
                    )
                    Text(
                        text = "Current: Ch ${activeCh.number} · ${activeCh.title}",
                        fontSize = 12.5.sp,
                        color = LoomPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = LoomPalette.GoldBright,
                        trackColor = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LoomPrimaryPillButton(
                            onClick = {
                                if (state.boardPoints.isNotEmpty() || state.liveExampleCode.isNotBlank()) {
                                    onOpenBlackboard()
                                } else {
                                    onRunPromptAndOpenBoard(
                                        "Teach Chapter ${activeCh.number}: ${activeCh.title} (${activeCh.keyTopics}) of ${state.courseTitle} in ${state.preferredLanguage} using teach_on_board with a live example and visual diagram.",
                                    )
                                }
                            },
                            gradientColors = listOf(LoomPalette.Gold, LoomPalette.GoldBright),
                            modifier = Modifier.weight(1f).pressScale(),
                        ) {
                            Text(
                                text = "Open Blackboard · Ch ${activeCh.number}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.AbyssalBg,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = LoomPalette.AbyssalBg,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = { learnStore.clearCourse() },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("Reset", fontSize = 12.sp, color = LoomPalette.TextSecondary)
                        }
                    }
                }
            }
        }

        // 3. Curated B.Tech & Advanced Subjects Grid with Category Filters
        item(key = "preset_label") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "B.TECH & ADVANCED SUBJECTS (${filteredPresets.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.06.em,
                        color = LoomPalette.GoldMuted,
                    )
                    Text(
                        text = "Tap any → Deep Syllabus",
                        fontSize = 10.sp,
                        color = LoomPalette.TextSecondary,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    categories.forEach { cat ->
                        val picked = selectedCategory == cat
                        Surface(
                            shape = CircleShape,
                            color = if (picked) LoomPalette.Gold.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(
                                1.dp,
                                if (picked) LoomPalette.GoldBright.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f),
                            ),
                            modifier = Modifier
                                .pressScale()
                                .clickable { selectedCategory = cat },
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                color = if (picked) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
        items(filteredPresets.chunked(2), key = { row -> "grid_${selectedCategory}_" + row.joinToString { it.title } }) { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEach { item ->
                    val matchedTpl = remember(item.lookupKey) { MasterSyllabusCatalog.findTemplate(item.lookupKey) }
                    val selected = (matchedTpl != null && state.courseTitle.equals(matchedTpl.displayTitle, ignoreCase = true)) ||
                        subjectInput.equals(item.lookupKey, ignoreCase = true) ||
                        subjectInput.equals(item.title, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) LoomPalette.CardElevated else LoomPalette.CardMatte,
                        border = BorderStroke(
                            1.dp,
                            if (selected) LoomPalette.GoldBright.copy(alpha = 0.65f) else LoomPalette.Hairline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp)
                            .pressScale()
                            .clickable {
                                subjectInput = item.title
                                learnStore.loadMasterSyllabusForSubject(item.lookupKey, state.preferredLanguage)
                            },
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = "${item.chapterCount} Ch",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(LoomPalette.GoldBright),
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = item.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoomPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle,
                                    fontSize = 10.sp,
                                    color = LoomPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // 4. Custom Subject & Language Card (FlowRow -> zero clipping)
        item(key = "course_builder") {
            LoomGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "CUSTOM SUBJECT & LANGUAGE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.06.em,
                    color = LoomPalette.GoldMuted,
                )
                OutlinedTextField(
                    value = subjectInput,
                    onValueChange = { subjectInput = it },
                    placeholder = { Text("Enter any topic (e.g. Docker, Thermodynamics)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = tfColors,
                    trailingIcon = {
                        if (subjectInput.isNotBlank()) {
                            IconButton(onClick = { subjectInput = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear subject", tint = LoomPalette.TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf("Telugu", "Tenglish", "Hindi", "English").forEach { lang ->
                        val picked = state.preferredLanguage.equals(lang, ignoreCase = true)
                        FilterChip(
                            selected = picked,
                            onClick = { learnStore.setPreferredLanguage(lang) },
                            shape = CircleShape,
                            leadingIcon = if (picked) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null,
                            label = { Text(lang, fontSize = 12.sp, maxLines = 1) },
                            colors = chipColors,
                        )
                    }
                }
                LoomPrimaryPillButton(
                    onClick = {
                        val topic = subjectInput.trim().ifBlank { "Java" }
                        subjectInput = topic
                        val loaded = learnStore.loadMasterSyllabusForSubject(topic, state.preferredLanguage)
                        val firstCh = loaded.chapters.firstOrNull()
                        onRunPromptAndOpenBoard(
                            "Start a Learn Anything course on '$topic' in '${loaded.preferredLanguage}' from Chapter 1 to ${loaded.chapters.size}. Call teach_on_board for Chapter 1 (${firstCh?.title ?: "Basics"}) like an expert teacher who values deep clarity (do NOT rush!). Include clean board_points, analogy, live_example + expected_output + walkthrough, diagram_flow, sketch_json, deep_steps (4 step-by-step interactive chalk sketch explanations), and quiz_json (3-4 MCQs).",
                        )
                    },
                    gradientColors = listOf(LoomPalette.Aqua, Color(0xFF2DD4BF)),
                    modifier = Modifier.fillMaxWidth().pressScale(),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = LoomPalette.AbyssalBg,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Start Full Course · Ch 1 → End",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.AbyssalBg,
                        maxLines = 1,
                    )
                }
            }
        }

        // 5. Full Ordered Vertical Syllabus Timeline (No chapter ever skipped!)
        if (state.chapters.isNotEmpty()) {
            item(key = "syllabus_heading") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FULL SYLLABUS (${state.chapters.size} CHAPTERS)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.06.em,
                        color = LoomPalette.GoldBright,
                    )
                    Text(
                        text = "Expand any chapter for sub-chapters",
                        fontSize = 11.sp,
                        color = LoomPalette.TextSecondary,
                    )
                }
            }

            items(state.chapters, key = { it.number }) { ch ->
                val deepPreview = remember(state.courseTitle, ch, state.completedDeepSubKeys) {
                    MasterDeepLearnCatalog.buildSubModules(state.courseTitle.ifBlank { "Core Subject" }, ch, state.completedDeepSubKeys)
                }
                val deepMins = remember(deepPreview) { deepPreview.sumOf { it.estimatedMinutes } }
                val deepDone = remember(deepPreview) { deepPreview.count { it.completed } }
                ChapterRoadmapRow(
                    chapter = ch,
                    subModules = deepPreview,
                    isCurrent = ch.number == state.currentChapterNumber,
                    isLast = ch.number == state.chapters.last().number,
                    deepTotalMinutes = deepMins,
                    deepLessonCount = deepPreview.size,
                    deepDoneCount = deepDone,
                    onClick = {
                        learnStore.selectChapter(ch.number, openBlackboard = true)
                        onRunPromptAndOpenBoard(
                            "Teach Chapter ${ch.number}: ${ch.title} (${ch.keyTopics.ifBlank { ch.title }}) of ${state.courseTitle} in ${state.preferredLanguage} using teach_on_board like an expert mentor who explains with true depth and visual sketches (do NOT rush through superficial bullet points!). Provide clear board_points, analogy, live_example + expected_output + walkthrough, diagram_flow, sketch_json, deep_steps (4 step-by-step interactive sketch phases), and quiz_json (3-4 concept/trace MCQs).",
                        )
                    },
                    onDeepLearnClick = {
                        onOpenDeepLearnChapter(ch.number, null)
                    },
                    onSubChapterClick = { subIdx ->
                        onOpenDeepLearnChapter(ch.number, subIdx)
                    },
                )
            }
        }
    }
}

private data class SubjectPresetUi(
    val title: String,
    val lookupKey: String,
    val subtitle: String,
    val category: String,
    val chapterCount: Int,
    val icon: ImageVector,
    val accent: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterRoadmapRow(
    chapter: LearnChapter,
    subModules: List<DeepLearnSubModule>,
    isCurrent: Boolean,
    isLast: Boolean,
    deepTotalMinutes: Int,
    deepLessonCount: Int,
    deepDoneCount: Int,
    onClick: () -> Unit,
    onDeepLearnClick: () -> Unit,
    onSubChapterClick: (Int) -> Unit,
) {
    var expanded by rememberSaveable(chapter.number, isCurrent) { mutableStateOf(isCurrent) }
    val inf = rememberInfiniteTransition(label = "ch_pulse")
    val pulseAlpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot_alpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable { onClick() },
        verticalAlignment = Alignment.Top,
    ) {
        // Left timeline rail
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .width(34.dp)
                .heightIn(min = 78.dp),
        ) {
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .width(2.dp)
                        .height(58.dp)
                        .background(
                            if (chapter.completed) LoomPalette.Emerald.copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.10f),
                        ),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            chapter.completed -> LoomPalette.Emerald
                            isCurrent -> LoomPalette.Gold.copy(alpha = 0.22f * pulseAlpha + 0.1f)
                            else -> LoomPalette.CardElevated
                        },
                    )
                    .border(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = when {
                            chapter.completed -> LoomPalette.Emerald
                            isCurrent -> LoomPalette.GoldBright
                            else -> Color.White.copy(alpha = 0.16f)
                        },
                        shape = CircleShape,
                    ),
            ) {
                if (chapter.completed) {
                    Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = LoomPalette.AbyssalBg, modifier = Modifier.size(14.dp))
                } else {
                    Text(
                        text = "${chapter.number}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Chapter content surface
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isCurrent) LoomPalette.CardElevated else LoomPalette.CardMatte,
            border = BorderStroke(
                1.dp,
                when {
                    isCurrent -> LoomPalette.GoldBright.copy(alpha = 0.55f)
                    chapter.completed -> LoomPalette.Emerald.copy(alpha = 0.28f)
                    else -> LoomPalette.Hairline
                },
            ),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 2.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CHAPTER ${chapter.number}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.05.em,
                            color = if (isCurrent) LoomPalette.Gold else LoomPalette.TextSecondary,
                        )
                        if (isCurrent) {
                            Text(
                                text = "NOW",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoomPalette.AbyssalBg,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(LoomPalette.GoldBright)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        } else if (chapter.completed) {
                            Text(
                                text = "DONE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.Emerald,
                            )
                        }
                    }
                    Text(
                        text = chapter.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomPalette.TextPrimary,
                    )
                    if (chapter.keyTopics.isNotBlank()) {
                        val tags = remember(chapter.keyTopics) {
                            chapter.keyTopics.split(Regex("[,·/]")).map { it.trim() }.filter { it.isNotBlank() }.take(5)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tags.forEach { tag ->
                                Text(
                                    text = tag,
                                    fontSize = 10.5.sp,
                                    color = LoomPalette.TextSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    // Duration + Deep Learn Masterclass + Expandable Sub-Chapters Tree CTA
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.Aqua.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .pressScale()
                                .clickable { onDeepLearnClick() },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.School,
                                    contentDescription = "Deep Learn Chapter ${chapter.number}",
                                    tint = LoomPalette.Aqua,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Deep Learn",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoomPalette.Aqua,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (expanded) LoomPalette.Gold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                1.dp,
                                if (expanded) LoomPalette.GoldBright.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                            ),
                            modifier = Modifier
                                .pressScale()
                                .clickable { expanded = !expanded },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (deepDoneCount > 0) {
                                        "Sub-Chapters $deepDoneCount/$deepLessonCount"
                                    } else {
                                        "$deepLessonCount Sub-Chapters"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (expanded) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                )
                                Icon(
                                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "Collapse sub-chapters" else "Expand sub-chapters",
                                    tint = if (expanded) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = LoomPalette.GoldMuted,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "~${deepTotalMinutes}m",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoomPalette.GoldMuted,
                            )
                        }
                    }

                    // Inline Expandable End-to-End Sub-Chapter Tree (e.g., 1.1, 1.2, 1.3 ... 1.6)
                    AnimatedVisibility(visible = expanded && subModules.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF071110))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                        ) {
                            subModules.forEachIndexed { idx, sub ->
                                val cleanTitle = sub.title
                                    .replace(Regex("^\\d+(?:\\.\\d+)?\\.?\\s*"), "")
                                    .trim()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (sub.completed) LoomPalette.Emerald.copy(alpha = 0.10f)
                                            else Color.White.copy(alpha = 0.03f),
                                        )
                                        .clickable { onSubChapterClick(sub.index) }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = "${chapter.number}.${idx + 1}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (sub.completed) LoomPalette.Emerald else LoomPalette.Aqua,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                (if (sub.completed) LoomPalette.Emerald else LoomPalette.Aqua).copy(alpha = 0.14f),
                                            )
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cleanTitle,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LoomPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = sub.focusAreas,
                                            fontSize = 9.5.sp,
                                            color = LoomPalette.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (sub.completed) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Done",
                                            tint = LoomPalette.Emerald,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "${sub.estimatedMinutes}m",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LoomPalette.GoldMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Chapter ${chapter.number}",
                    tint = if (isCurrent) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ClassroomBlackboardScreen(
    state: LearnBoardState,
    liveCallActive: Boolean,
    onBackToSyllabus: () -> Unit,
    onStartLiveCall: () -> Unit,
    onRefreshDiagram: () -> Unit,
    onPinToNotes: () -> Unit,
    onOpenNotes: () -> Unit,
    onExplainAgain: () -> Unit,
    onMoreExample: () -> Unit,
    onQuizMe: () -> Unit,
    onOpenDeepLearn: () -> Unit,
    onSelectDeepStep: (Int) -> Unit,
    onGenerateDeepSteps: () -> Unit,
    onAskDeepStepVoice: (DeepStep) -> Unit,
    onNextChapter: () -> Unit,
    onQuickStartDefault: () -> Unit,
    onZoomDiagram: () -> Unit,
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var zenMode by rememberSaveable { mutableStateOf(false) }
    var textScaleStep by rememberSaveable { mutableIntStateOf(1) } // 0=14sp, 1=16sp, 2=18sp
    val bodySizeSp = when (textScaleStep) {
        0 -> 14f
        2 -> 18f
        else -> 16f
    }

    val boardAnimKey = "${state.boardRevision}|${state.currentChapterNumber}|${state.lessonTitle}"
    var lastAnimatedKey by rememberSaveable { mutableStateOf("") }
    var skipAnimation by remember(boardAnimKey) { mutableStateOf(lastAnimatedKey == boardAnimKey) }
    var typingFinished by remember(boardAnimKey) { mutableStateOf(lastAnimatedKey == boardAnimKey) }

    // Sequenced stage for chalk reveal:
    // 0 = Title, 1 = Diagram nodes, 2.. = Bullet points, code = after points, walkthrough = last
    val totalBullets = state.boardPoints.size
    val hasDiagram = state.diagramFlow.isNotBlank()
    val hasCode = state.liveExampleCode.isNotBlank()
    var activeStage by remember(boardAnimKey) {
        mutableIntStateOf(if (skipAnimation) 1000 else 0)
    }
    var visibleDiagramNodes by remember(boardAnimKey) {
        mutableIntStateOf(if (skipAnimation) 200 else 0)
    }

    val flows = remember(state.diagramFlow) { LearnAnythingParser.parseDiagramFlows(state.diagramFlow) }
    val totalDiagramNodes = remember(flows) { flows.sumOf { it.size } }

    LaunchedEffect(boardAnimKey, skipAnimation) {
        if (skipAnimation) {
            activeStage = 1000
            visibleDiagramNodes = 200
            typingFinished = true
            lastAnimatedKey = boardAnimKey
            return@LaunchedEffect
        }
        // Let title write first; stages advance sequentially via callbacks below
        delay(220L)
        if (activeStage == 0) activeStage = 1
    }

    LaunchedEffect(activeStage, hasDiagram, totalDiagramNodes, totalBullets, hasCode) {
        if (skipAnimation) return@LaunchedEffect
        if (activeStage == 1) {
            if (hasDiagram && totalDiagramNodes > 0) {
                for (i in 1..totalDiagramNodes) {
                    if (skipAnimation) break
                    visibleDiagramNodes = i
                    delay(105L)
                }
            }
            activeStage = 2
        } else if (activeStage >= 2 + totalBullets && !hasCode) {
            activeStage = 1000
            typingFinished = true
            lastAnimatedKey = boardAnimKey
        }
    }

    // Auto-scroll smoothly while board prints unless learner scrolled upward to read earlier lines
    val nearBottom by remember {
        derivedStateOf {
            scrollState.maxValue - scrollState.value <= 260
        }
    }
    LaunchedEffect(activeStage, visibleDiagramNodes, state.liveBoardTranscript) {
        if (!typingFinished && nearBottom && scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val dustPoints = remember {
        val rng = Random(42)
        List(140) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 1.4f + 0.6f) }
    }

    val inf = rememberInfiniteTransition(label = "chalk_glow")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ambient_glow",
    )
    val spinAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "diagram_spin",
    )

    val cachedBmp by produceState<Bitmap?>(initialValue = null, key1 = state.diagramImagePath) {
        value = if (state.diagramImagePath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                DiagramFetcher.decodeSampledBitmap(state.diagramImagePath, reqWidth = 900, reqHeight = 560)
            }
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LoomPalette.ChalkBg),
    ) {
        // Z1: Full wall-to-wall matte chalkboard ambient light + procedural chalk dust (NO small slide card frame)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LoomPalette.Gold.copy(alpha = if (liveCallActive) glowAlpha else 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.06f),
                    radius = w * 0.9f,
                ),
                center = Offset(w * 0.5f, h * 0.06f),
                radius = w * 0.9f,
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, LoomPalette.ChalkBgEdge.copy(alpha = 0.35f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.85f,
                ),
            )
            dustPoints.forEach { (nx, ny, r) ->
                drawCircle(
                    color = LoomPalette.ChalkDustGrain,
                    radius = r,
                    center = Offset(nx * w, ny * h),
                )
            }
        }

        // Z2: Fullscreen Edge-to-Edge Blackboard Content
        Column(modifier = Modifier.fillMaxSize()) {
            if (!zenMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(Color(0xBB060D0A))
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onBackToSyllabus() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Syllabus",
                            tint = LoomPalette.ChalkText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Syllabus",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoomPalette.ChalkText,
                            maxLines = 1,
                        )
                    }

                    Text(
                        text = if (state.chapters.isNotEmpty()) {
                            "Ch ${state.currentChapterNumber}/${state.chapters.size} · ${state.preferredLanguage}"
                        } else {
                            state.preferredLanguage
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomPalette.GoldBright,
                        maxLines = 1,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { textScaleStep = (textScaleStep + 1) % 3 },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Rounded.FormatSize,
                                contentDescription = "Resize board text",
                                tint = LoomPalette.ChalkText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoreExample, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.Code,
                                contentDescription = "More live example",
                                tint = LoomPalette.Aqua,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onStartLiveCall, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.Headphones,
                                contentDescription = "Toggle Live Buds",
                                tint = if (liveCallActive) LoomPalette.Emerald else LoomPalette.ChalkTextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onRefreshDiagram, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.ImageSearch,
                                contentDescription = "Fetch Reference Diagram",
                                tint = LoomPalette.Aqua,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer {
                                        if (state.isFetchingDiagram) rotationZ = spinAngle
                                    },
                            )
                        }
                        IconButton(onClick = onPinToNotes, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save board to Notes",
                                tint = LoomPalette.GoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { zenMode = true }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "Expand full board",
                                tint = LoomPalette.ChalkTextMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = LoomPalette.ChalkDivider, thickness = 1.dp)
            }

            // Open Wall-to-Wall Blackboard Writing Canvas (tap anywhere while printing to finish instantly)
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ) {
                        if (!typingFinished) {
                            skipAnimation = true
                            activeStage = 1000
                            visibleDiagramNodes = 200
                            typingFinished = true
                            lastAnimatedKey = boardAnimKey
                        }
                    }
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = if (zenMode) 22.dp else 14.dp,
                        bottom = if (zenMode) 36.dp else 72.dp,
                    ),
            ) {
                val activeChapter = state.chapters.firstOrNull { it.number == state.currentChapterNumber }
                val resolvedTitle = state.lessonTitle.ifBlank {
                    activeChapter?.let { "Chapter ${it.number}: ${it.title}" }
                        ?: state.courseTitle.ifBlank { "Classroom Blackboard" }
                }

                // Lesson Heading + Animated Chalk Underline
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.courseTitle.ifBlank { "CLASSROOM BLACKBOARD" }.uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.08.em,
                            color = LoomPalette.ChalkGoldAccent,
                        )
                        if (!typingFinished) {
                            Text(
                                text = "Printing on board... tap to finish",
                                fontSize = 10.5.sp,
                                color = LoomPalette.ChalkMintAccent,
                            )
                        }
                    }

                    LiveChalkTypeText(
                        text = resolvedTitle,
                        revealImmediate = skipAnimation || activeStage > 0,
                        msPerGrapheme = 12L,
                        showCursorWhileTyping = !typingFinished && activeStage == 0,
                        style = TextStyle(
                            fontSize = (bodySizeSp + 7f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.03).em,
                            lineHeight = (bodySizeSp + 13f).sp,
                            color = LoomPalette.ChalkText,
                        ),
                        onCompleted = {
                            if (activeStage == 0) activeStage = 1
                        },
                    )

                    val underlineFrac by animateFloatAsState(
                        targetValue = if (state.boardPoints.isNotEmpty() || state.liveExampleCode.isNotBlank() || activeStage >= 1) 1f else 0.35f,
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        label = "chalk_underline",
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                    ) {
                        val lineW = size.width * underlineFrac
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(LoomPalette.ChalkGoldAccent, LoomPalette.Aqua.copy(alpha = 0.45f), Color.Transparent),
                            ),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(lineW, size.height / 2f),
                            strokeWidth = 1.8.dp.toPx(),
                        )
                    }
                }

                // Empty blackboard state
                if (state.boardPoints.isEmpty() && state.liveExampleCode.isBlank() && state.diagramFlow.isBlank() && !state.isFetchingDiagram && cachedBmp == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = LoomPalette.ChalkGoldAccent,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = if (activeChapter != null) {
                                "Ready to teach Chapter ${activeChapter.number}: ${activeChapter.title}"
                            } else {
                                "Wear your buds and ask Loom to teach any subject"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoomPalette.ChalkText,
                        )
                        Text(
                            text = "Loom will write complete notes, analogy, live code example, walkthrough & diagrams directly on this board.",
                            fontSize = 13.sp,
                            color = LoomPalette.ChalkTextMuted,
                        )
                        LoomPrimaryPillButton(
                            onClick = {
                                if (activeChapter != null) onExplainAgain() else onQuickStartDefault()
                            },
                            gradientColors = listOf(LoomPalette.Gold, LoomPalette.GoldBright),
                            modifier = Modifier.pressScale(),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = LoomPalette.AbyssalBg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (activeChapter != null) "Teach Ch ${activeChapter.number} Now" else "Start Java Course",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.AbyssalBg,
                            )
                        }
                    }
                } else {
                    // 1. Real Chalkboard Visual Sketch (Memory / Decision / Cells / VS / Node / Layers)
                    val resolvedSketch = remember(state.mainSketch, state.diagramFlow, state.diagramTitle, state.lessonTitle) {
                        if (state.mainSketch.isNotEmpty) {
                            state.mainSketch
                        } else if (state.diagramFlow.isNotBlank()) {
                            LearnAnythingParser.buildSmartSketchForTopic(
                                "${state.courseTitle} ${state.lessonTitle}",
                                state.diagramFlow,
                                state.diagramTitle,
                            )
                        } else {
                            ChalkSketchSpec()
                        }
                    }
                    if (resolvedSketch.isNotEmpty && (skipAnimation || activeStage >= 1)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChalkSketchBoard(
                                sketch = resolvedSketch,
                                highlightStepHint = if (!skipAnimation && visibleDiagramNodes in 1..resolvedSketch.boxes.size) {
                                    visibleDiagramNodes - 1
                                } else {
                                    -1
                                },
                            )
                        }
                    }

                    // 2. Internet Reference Diagram
                    if (state.isFetchingDiagram || cachedBmp != null || state.internetSummary.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.isFetchingDiagram) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = LoomPalette.Aqua,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "Fetching diagram from internet...",
                                        fontSize = 12.sp,
                                        color = LoomPalette.Aqua,
                                    )
                                }
                            }
                            val readyBmp = cachedBmp
                            if (readyBmp != null) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onZoomDiagram() },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFEDF2F0))
                                            .padding(6.dp),
                                    ) {
                                        Image(
                                            bitmap = readyBmp.asImageBitmap(),
                                            contentDescription = state.diagramCaption,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 130.dp, max = 230.dp),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xCC060A0E),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = LoomPalette.TextPrimary, modifier = Modifier.size(13.dp))
                                                Text("Zoom", fontSize = 10.sp, color = LoomPalette.TextPrimary)
                                            }
                                        }
                                    }
                                    Text(
                                        text = state.diagramCaption.ifBlank { "Reference Diagram" },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LoomPalette.GoldBright,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Simple Analogy (1 clean line)
                    if (state.analogy.isNotBlank() && (skipAnimation || activeStage >= 2)) {
                        HorizontalDivider(color = LoomPalette.ChalkDivider)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .heightIn(min = 22.dp)
                                    .background(LoomPalette.GoldBright, CircleShape),
                            )
                            Text(
                                text = "Simple Idea: ${state.analogy}",
                                fontSize = bodySizeSp.sp,
                                lineHeight = (bodySizeSp + 7f).sp,
                                color = LoomPalette.ChalkGoldAccent,
                            )
                        }
                    }

                    // 4. Sequentially Printed Clean Chalk Notes
                    if (state.boardPoints.isNotEmpty() && (skipAnimation || activeStage >= 2)) {
                        HorizontalDivider(color = LoomPalette.ChalkDivider)
                        Text(
                            text = "NOTES",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.06.em,
                            color = LoomPalette.ChalkGoldAccent,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            state.boardPoints.forEachIndexed { idx, pt ->
                                val myStage = 2 + idx
                                if (skipAnimation || activeStage >= myStage) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            fontSize = bodySizeSp.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LoomPalette.ChalkGoldAccent,
                                        )
                                        LiveChalkTypeText(
                                            text = pt,
                                            revealImmediate = skipAnimation || activeStage > myStage,
                                            msPerGrapheme = 10L,
                                            showCursorWhileTyping = !typingFinished && activeStage == myStage,
                                            style = TextStyle(
                                                fontSize = bodySizeSp.sp,
                                                lineHeight = (bodySizeSp + 7.5f).sp,
                                                color = LoomPalette.ChalkText,
                                            ),
                                            modifier = Modifier.weight(1f),
                                            onCompleted = {
                                                if (activeStage == myStage) {
                                                    activeStage = myStage + 1
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Simple Live Code Example + Output
                    val codeStage = 2 + totalBullets
                    if (hasCode && (skipAnimation || activeStage >= codeStage)) {
                        HorizontalDivider(color = LoomPalette.ChalkDivider)
                        LiveCodeChalkBlock(
                            code = state.liveExampleCode,
                            expectedOutput = state.expectedOutput,
                            walkthrough = state.exampleWalkthrough,
                            fontSizeSp = bodySizeSp - 2f,
                            revealImmediate = skipAnimation || activeStage > codeStage,
                            onCopy = {
                                clipboard.setText(AnnotatedString(state.liveExampleCode))
                                Toast.makeText(ctx, "Copied live example", Toast.LENGTH_SHORT).show()
                            },
                            onCompleted = {
                                activeStage = 1000
                                typingFinished = true
                                lastAnimatedKey = boardAnimKey
                            },
                        )
                    } else if (!hasCode && state.exampleWalkthrough.isNotBlank() && (skipAnimation || activeStage >= codeStage)) {
                        HorizontalDivider(color = LoomPalette.ChalkDivider)
                        Text(
                            text = state.exampleWalkthrough,
                            fontSize = bodySizeSp.sp,
                            lineHeight = (bodySizeSp + 7f).sp,
                            color = LoomPalette.ChalkTextMuted,
                        )
                    }

                    // 6. DEEP EXPLANATION — Click-through Master Sketches & Expert Breakdown (Zero rushed summaries!)
                    HorizontalDivider(color = LoomPalette.ChalkDivider)
                    DeepExplanationSection(
                        steps = state.deepSteps,
                        activeIndex = state.activeDeepStepIndex,
                        isGenerating = state.isGeneratingDeep,
                        bodySizeSp = bodySizeSp,
                        onSelectStep = onSelectDeepStep,
                        onGenerateAiDeep = onGenerateDeepSteps,
                        onAskStepVoice = onAskDeepStepVoice,
                    )
                }
            }
        }

        // Jump-to-Live floating pill when user scrolled up mid-printing
        AnimatedVisibility(
            visible = !typingFinished && !nearBottom,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 68.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = LoomPalette.GoldBright,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .pressScale()
                    .clickable {
                        scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                    },
            ) {
                Text(
                    text = "Jump to Live ↓",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomPalette.AbyssalBg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // Exit Zen Full-Board pill when zenMode is on
        if (zenMode) {
            Surface(
                shape = CircleShape,
                color = Color(0xCC060D0A),
                border = BorderStroke(1.dp, LoomPalette.ChalkDivider),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .pressScale()
                    .clickable { zenMode = false },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.CloseFullscreen, contentDescription = "Show controls", tint = LoomPalette.ChalkText, modifier = Modifier.size(15.dp))
                    Text("Controls", fontSize = 11.sp, color = LoomPalette.ChalkText)
                }
            }
        }

        // Z3: Slim Full-Width Docked Bottom Action Bar (leaves ~90% vertical board unobstructed!)
        if (!zenMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xF5060C09)),
            ) {
                HorizontalDivider(color = LoomPalette.ChalkDivider, thickness = 1.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    DockIconAction(Icons.Rounded.Replay, "Explain", LoomPalette.ChalkText, onClick = onExplainAgain)
                    DockIconAction(Icons.Rounded.School, "Deep Learn", LoomPalette.Aqua, onClick = onOpenDeepLearn)
                    DockIconAction(Icons.Rounded.Quiz, "Quiz", LoomPalette.GoldBright, onClick = onQuizMe)
                    DockIconAction(
                        icon = Icons.Rounded.EditNote,
                        label = if (state.studentNotes.isNotEmpty()) "Notes(${state.studentNotes.size})" else "Notes",
                        tint = LoomPalette.ChalkTextMuted,
                        onClick = onOpenNotes,
                    )
                    if (state.chapters.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(38.dp)
                                .pressScale()
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(LoomPalette.Emerald, Color(0xFF22C55E))))
                                .clickable { onNextChapter() }
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = "Next →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.AbyssalBg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockIconAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Telugu/Unicode-safe grapheme-by-grapheme chalkboard typing animation using BreakIterator
 * so combined Indian vowel marks never split mid-glyph.
 */
@Composable
private fun LiveChalkTypeText(
    text: String,
    revealImmediate: Boolean,
    msPerGrapheme: Long,
    showCursorWhileTyping: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    onCompleted: () -> Unit = {},
) {
    val boundaries = remember(text) { graphemeEndIndices(text) }
    var visibleCount by remember(text, revealImmediate) {
        mutableIntStateOf(if (revealImmediate) boundaries.size else 0)
    }

    LaunchedEffect(text, revealImmediate) {
        if (revealImmediate) {
            visibleCount = boundaries.size
            onCompleted()
            return@LaunchedEffect
        }
        visibleCount = 0
        val count = boundaries.size
        if (count == 0) {
            onCompleted()
            return@LaunchedEffect
        }
        // Cap per-block reveal duration <= 1250ms while feeling crisp and organic
        val stepSize = if (count > 85) 2 else 1
        val adjustedDelay = if (count > 80) 8L else msPerGrapheme
        var i = 0
        while (i < count) {
            i = (i + stepSize).coerceAtMost(count)
            visibleCount = i
            delay(adjustedDelay)
        }
        onCompleted()
    }

    val inf = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by inf.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse),
        label = "blink",
    )

    val shown = if (visibleCount >= boundaries.size) {
        text
    } else if (visibleCount <= 0) {
        ""
    } else {
        text.substring(0, boundaries[visibleCount - 1])
    }

    val cursorSuffix = if (showCursorWhileTyping && visibleCount < boundaries.size && cursorAlpha > 0.45f) " ▍" else ""
    Text(
        text = shown + cursorSuffix,
        style = style,
        modifier = modifier,
    )
}

private fun graphemeEndIndices(text: String): IntArray {
    if (text.isEmpty()) return IntArray(0)
    val iter = BreakIterator.getCharacterInstance()
    iter.setText(text)
    val ends = ArrayList<Int>(text.length)
    var pos = iter.next()
    while (pos != BreakIterator.DONE) {
        ends.add(pos)
        pos = iter.next()
    }
    return ends.toIntArray()
}

@Composable
private fun LiveCodeChalkBlock(
    code: String,
    expectedOutput: String,
    walkthrough: String,
    fontSizeSp: Float,
    revealImmediate: Boolean,
    onCopy: () -> Unit,
    onCompleted: () -> Unit,
) {
    val lines = remember(code) { code.lines() }
    var visibleLines by remember(code, revealImmediate) {
        mutableIntStateOf(if (revealImmediate) lines.size else 0)
    }

    LaunchedEffect(code, revealImmediate) {
        if (revealImmediate) {
            visibleLines = lines.size
            onCompleted()
            return@LaunchedEffect
        }
        visibleLines = 0
        for (i in 1..lines.size) {
            visibleLines = i
            delay(if (lines.size > 14) 55L else 85L)
        }
        onCompleted()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LIVE CODE EXAMPLE",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.06.em,
                color = LoomPalette.ChalkMintAccent,
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable { onCopy() }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", tint = LoomPalette.ChalkMintAccent, modifier = Modifier.size(12.dp))
                Text("Copy", fontSize = 10.5.sp, color = LoomPalette.ChalkMintAccent)
            }
        }

        // Open chalkboard code region with left emerald chalk bar (no bulky boxed borders)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LoomPalette.ChalkCodeBg.copy(alpha = 0.72f), RoundedCornerShape(8.dp)),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .heightIn(min = 36.dp)
                    .background(LoomPalette.ChalkMintAccent),
            )
            val displayedCode = lines.take(visibleLines).joinToString("\n")
            val cursor = if (visibleLines < lines.size) "\n▍" else ""
            Text(
                text = displayedCode + cursor,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 6f).sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFD1FAE5),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        if (expectedOutput.isNotBlank() && visibleLines >= lines.size) {
            Text(
                text = "OUTPUT: $expectedOutput",
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 5f).sp,
                fontFamily = FontFamily.Monospace,
                color = LoomPalette.ChalkGoldAccent,
            )
        }

        if (walkthrough.isNotBlank() && visibleLines >= lines.size) {
            Text(
                text = "Walkthrough: $walkthrough",
                fontSize = (fontSizeSp + 1.5f).sp,
                lineHeight = (fontSizeSp + 7.5f).sp,
                color = LoomPalette.ChalkTextMuted,
            )
        }
    }
}

@Composable
private fun DiagramZoomDialog(
    bitmap: Bitmap,
    caption: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xEA05080D),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = caption,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomPalette.GoldBright,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close diagram", tint = LoomPalette.TextPrimary)
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEDF2F0))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                panOffset = if (nextScale <= 1.02f) Offset.Zero else panOffset + pan
                            }
                        },
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pinch or drag to zoom", fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                    OutlinedButton(onClick = { scale = 1f; panOffset = Offset.Zero }) {
                        Text("Reset Zoom", fontSize = 12.sp, color = LoomPalette.GoldBright)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentNotepadSheet(
    state: LearnBoardState,
    onDismiss: () -> Unit,
    onAddNote: (String) -> Boolean,
    onPinBoard: () -> Unit,
    onDeleteNote: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteDraft by remember { mutableStateOf("") }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Gold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedTextColor = LoomPalette.TextPrimary,
        unfocusedTextColor = LoomPalette.TextPrimary,
        focusedPlaceholderColor = LoomPalette.TextSecondary,
        unfocusedPlaceholderColor = LoomPalette.TextSecondary,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LoomPalette.CardMatte,
        scrimColor = Color(0xAA04060A),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.22f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "MY STUDY NOTEPAD",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.06.em,
                        color = LoomPalette.Gold,
                    )
                    Text(
                        text = "${state.studentNotes.size} saved notes",
                        fontSize = 13.sp,
                        color = LoomPalette.TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onPinBoard,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pin Board", fontSize = 11.5.sp, color = LoomPalette.GoldBright)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Jot key point, formula, or doubt...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = tfColors,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = LoomPalette.Aqua,
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale()
                        .clickable {
                            if (onAddNote(noteDraft)) noteDraft = ""
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Save note", tint = LoomPalette.AbyssalBg)
                    }
                }
            }

            if (state.studentNotes.isEmpty()) {
                Text(
                    text = "No notes saved yet. Tap Pin Board during any chapter or write a quick note above.",
                    fontSize = 12.5.sp,
                    color = LoomPalette.TextSecondary,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                ) {
                    items(state.studentNotes, key = { it.id }) { note ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, LoomPalette.Hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Ch ${note.chapterNumber} · ${note.chapterTitle}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LoomPalette.GoldBright,
                                    )
                                    Text(
                                        text = note.text,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        color = LoomPalette.TextPrimary,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = LoomPalette.TextSecondary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeepExplanationSection(
    steps: List<DeepStep>,
    activeIndex: Int,
    isGenerating: Boolean,
    bodySizeSp: Float,
    onSelectStep: (Int) -> Unit,
    onGenerateAiDeep: () -> Unit,
    onAskStepVoice: (DeepStep) -> Unit,
) {
    val safeIndex = activeIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val activeStep = steps.getOrNull(safeIndex)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF071410))
            .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        // Section Header + AI Deep Sketch Trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DEEP EXPLANATION · VISUAL SKETCHES",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.Aqua,
                )
                Text(
                    text = if (steps.isNotEmpty()) {
                        "Click step by step — expert clarity at your pace"
                    } else {
                        "Tap below to draw step-by-step concept sketches"
                    },
                    fontSize = 11.5.sp,
                    color = LoomPalette.ChalkTextMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = LoomPalette.Gold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pressScale()
                    .clickable(enabled = !isGenerating) { onGenerateAiDeep() },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.GoldBright, modifier = Modifier.size(13.dp))
                        Text("Drawing...", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (steps.isEmpty()) "Draw Sketches" else "Deeper AI",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomPalette.GoldBright,
                        )
                    }
                }
            }
        }

        if (steps.isNotEmpty() && activeStep != null) {
            // Clickable Step Pills Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                steps.forEachIndexed { idx, step ->
                    val isSelected = idx == safeIndex
                    val isDone = idx < safeIndex
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isSelected -> LoomPalette.Aqua.copy(alpha = 0.22f)
                            isDone -> LoomPalette.Emerald.copy(alpha = 0.12f)
                            else -> Color.White.copy(alpha = 0.05f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isSelected -> LoomPalette.Aqua
                                isDone -> LoomPalette.Emerald.copy(alpha = 0.45f)
                                else -> Color.White.copy(alpha = 0.14f)
                            },
                        ),
                        modifier = Modifier
                            .pressScale()
                            .clickable { onSelectStep(idx) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "Step ${step.stepNumber}",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = when {
                                    isSelected -> LoomPalette.Aqua
                                    isDone -> LoomPalette.Emerald
                                    else -> LoomPalette.ChalkTextMuted
                                },
                            )
                            if (isDone) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeStep,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f)) togetherWith fadeOut(tween(140))
                },
                label = "deep_step_anim",
            ) { step ->
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    // Step Title + Mental Model
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = step.title,
                            fontSize = (bodySizeSp + 1.5f).sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomPalette.ChalkText,
                        )
                        if (step.headline.isNotBlank() && !step.headline.equals(step.title, ignoreCase = true)) {
                            Text(
                                text = step.headline,
                                fontSize = (bodySizeSp - 1.5f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoomPalette.GoldBright,
                            )
                        }
                    }

                    // Step-Specific Visual Chalkboard Sketch
                    if (step.sketch.isNotEmpty) {
                        ChalkSketchBoard(sketch = step.sketch)
                    }

                    // Expert Intuition (Clean, deep, readable — NO messy wall)
                    if (step.intuition.isNotBlank()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(11.dp),
                        ) {
                            Text(
                                text = "HOW IT ACTUALLY WORKS",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.06.em,
                                color = LoomPalette.GoldBright,
                            )
                            Text(
                                text = step.intuition,
                                fontSize = (bodySizeSp - 0.5f).sp,
                                lineHeight = (bodySizeSp + 6.5f).sp,
                                color = LoomPalette.ChalkText,
                            )
                        }
                    }

                    // Internal Under-the-Hood Mechanics
                    if (step.underTheHood.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LoomPalette.Aqua.copy(alpha = 0.08f))
                                .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .heightIn(min = 34.dp)
                                    .background(LoomPalette.Aqua, CircleShape),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UNDER THE HOOD",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.06.em,
                                    color = LoomPalette.Aqua,
                                )
                                Text(
                                    text = step.underTheHood,
                                    fontSize = (bodySizeSp - 1f).sp,
                                    lineHeight = (bodySizeSp + 5.5f).sp,
                                    color = LoomPalette.ChalkText.copy(alpha = 0.94f),
                                )
                            }
                        }
                    }

                    // Code Trace for this exact step
                    if (step.codeTrace.isNotBlank()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LoomPalette.ChalkCodeBg)
                                .border(1.dp, LoomPalette.ChalkMintAccent.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "STEP CODE TRACE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.06.em,
                                color = LoomPalette.ChalkMintAccent,
                            )
                            Text(
                                text = step.codeTrace,
                                fontSize = (bodySizeSp - 2.5f).sp,
                                lineHeight = (bodySizeSp + 3.5f).sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            )
                        }
                    }

                    // Watch Out / Common Trap Callout
                    if (step.watchOut.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LoomPalette.Coral.copy(alpha = 0.10f))
                                .border(1.dp, LoomPalette.Coral.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "WATCH OUT:",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoomPalette.Coral,
                            )
                            Text(
                                text = step.watchOut,
                                fontSize = (bodySizeSp - 1.5f).sp,
                                lineHeight = (bodySizeSp + 4.5f).sp,
                                color = LoomPalette.ChalkText,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Interactive Step Navigation Footer (User clicks through step by step!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { onSelectStep(safeIndex - 1) },
                            enabled = safeIndex > 0,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = if (safeIndex > 0) 0.22f else 0.08f)),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomPalette.ChalkText)
                            Spacer(Modifier.width(4.dp))
                            Text("Prev", fontSize = 11.5.sp, color = LoomPalette.ChalkText)
                        }

                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.Emerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .pressScale()
                                .clickable { onAskStepVoice(step) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(14.dp))
                                Text("Explain Voice", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            }
                        }

                        if (safeIndex < steps.lastIndex) {
                            Button(
                                onClick = { onSelectStep(safeIndex + 1) },
                                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "Step ${safeIndex + 2}/${steps.size} →",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = LoomPalette.GoldBright,
                                modifier = Modifier
                                    .pressScale()
                                    .clickable { onSelectStep(0) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = LoomPalette.AbyssalBg, modifier = Modifier.size(13.dp))
                                    Text("Replay", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.AbyssalBg)
                                }
                            }
                        }
                    }
                }
            }
        } else if (isGenerating) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                CircularProgressIndicator(strokeWidth = 2.2.dp, color = LoomPalette.Aqua, modifier = Modifier.size(18.dp))
                Text(
                    text = "Drawing expert step-by-step sketches for you...",
                    fontSize = 13.sp,
                    color = LoomPalette.Aqua,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChalkboardQuizSheet(
    state: LearnBoardState,
    onDismiss: () -> Unit,
    onSelectOption: (questionIdx: Int, optionIdx: Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRetry: () -> Unit,
    onGenerateFresh: () -> Unit,
    onAskVoiceExplanation: (LearnQuizQuestion) -> Unit,
    onNextChapter: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val questions = state.quizQuestions
    val total = questions.size
    val qIdx = state.quizCurrentIndex
    val isFinished = total > 0 && qIdx >= total
    val score = remember(questions, state.quizSelectedAnswers) {
        questions.indices.count { i -> state.quizSelectedAnswers[i] == questions[i].correctIndex }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1411),
        scrimColor = Color(0xBB04060A),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BLACKBOARD QUIZ LAB",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.07.em,
                        color = LoomPalette.GoldBright,
                    )
                    Text(
                        text = state.lessonTitle.ifBlank { state.courseTitle.ifBlank { "Concept Check" } },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.ChalkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (total > 0) {
                    LoomPillBadge(
                        text = if (isFinished) "Score $score/$total" else "Q ${qIdx + 1}/$total",
                        dotColor = LoomPalette.Emerald,
                    )
                }
            }

            if (state.isGeneratingQuiz) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                ) {
                    CircularProgressIndicator(color = LoomPalette.GoldBright)
                    Text(
                        text = "Preparing concept & code-trace questions...",
                        fontSize = 13.5.sp,
                        color = LoomPalette.ChalkText,
                    )
                }
            } else if (questions.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                ) {
                    Text("No quiz questions ready yet.", color = LoomPalette.ChalkText)
                    Button(onClick = onGenerateFresh) {
                        Text("Generate Quiz")
                    }
                }
            } else if (isFinished) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, LoomPalette.GoldBright.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(18.dp),
                ) {
                    Text(
                        text = when {
                            score == total -> "Mastered! $score / $total Correct"
                            score * 2 >= total -> "Solid Progress! $score / $total Correct"
                            else -> "Keep Practicing! $score / $total Correct"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (score * 2 >= total) LoomPalette.Emerald else LoomPalette.GoldBright,
                    )
                    Text(
                        text = "Want to sharpen this concept more or move forward to the next chapter?",
                        fontSize = 13.sp,
                        color = LoomPalette.ChalkTextMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        ) {
                            Text("Retry", color = LoomPalette.ChalkText)
                        }
                        OutlinedButton(
                            onClick = onGenerateFresh,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                        ) {
                            Text("New Quiz ✨", color = LoomPalette.Aqua)
                        }
                    }
                    if (state.chapters.isNotEmpty()) {
                        Button(
                            onClick = onNextChapter,
                            colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Emerald, contentColor = LoomPalette.AbyssalBg),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Complete & Next Chapter →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val activeQ = questions[qIdx]
                val picked = state.quizSelectedAnswers[qIdx]
                val isAnswered = picked != null

                LinearProgressIndicator(
                    progress = { (qIdx + 1).toFloat() / total },
                    color = LoomPalette.GoldBright,
                    trackColor = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                )

                Text(
                    text = activeQ.question,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 23.sp,
                    color = LoomPalette.ChalkText,
                )

                if (activeQ.codeSnippet.isNotBlank()) {
                    Text(
                        text = activeQ.codeSnippet,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFD1FAE5),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LoomPalette.ChalkCodeBg)
                            .border(1.dp, LoomPalette.ChalkMintAccent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val letters = listOf("A", "B", "C", "D")
                    activeQ.options.forEachIndexed { optIdx, optText ->
                        val isPicked = picked == optIdx
                        val isCorrect = optIdx == activeQ.correctIndex
                        val borderClr = when {
                            !isAnswered -> Color.White.copy(alpha = 0.14f)
                            isCorrect -> LoomPalette.Emerald
                            isPicked -> LoomPalette.Coral
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                        val bgClr = when {
                            !isAnswered -> Color.White.copy(alpha = 0.04f)
                            isCorrect -> LoomPalette.Emerald.copy(alpha = 0.15f)
                            isPicked -> LoomPalette.Coral.copy(alpha = 0.15f)
                            else -> Color.White.copy(alpha = 0.02f)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgClr,
                            border = BorderStroke(if (isAnswered && (isCorrect || isPicked)) 1.5.dp else 1.dp, borderClr),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale()
                                .clickable(enabled = !isAnswered) { onSelectOption(qIdx, optIdx) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = borderClr.copy(alpha = if (isAnswered && (isCorrect || isPicked)) 0.9f else 0.18f),
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letters.getOrElse(optIdx) { "${optIdx + 1}" },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAnswered && (isCorrect || isPicked)) LoomPalette.AbyssalBg else LoomPalette.ChalkText,
                                        )
                                    }
                                }
                                Text(
                                    text = optText,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomPalette.ChalkText,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isAnswered && isCorrect) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Correct", tint = LoomPalette.Emerald, modifier = Modifier.size(18.dp))
                                } else if (isAnswered && isPicked) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Wrong", tint = LoomPalette.Coral, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (isAnswered) {
                    val userCorrect = picked == activeQ.correctIndex
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background((if (userCorrect) LoomPalette.Emerald else LoomPalette.Gold).copy(alpha = 0.10f))
                            .border(1.dp, (if (userCorrect) LoomPalette.Emerald else LoomPalette.Gold).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = if (userCorrect) "SPOT ON! EXPERT REASON" else "NOT QUITE — EXPERT REASON",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.06.em,
                            color = if (userCorrect) LoomPalette.Emerald else LoomPalette.GoldBright,
                        )
                        Text(
                            text = activeQ.explanation,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = LoomPalette.ChalkText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onAskVoiceExplanation(activeQ) },
                                border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Explain on Buds", fontSize = 11.5.sp, color = LoomPalette.Aqua)
                            }
                            Button(
                                onClick = onNextQuestion,
                                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = if (qIdx == total - 1) "See Result →" else "Next Question →",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(
                            onClick = onGenerateFresh,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, tint = LoomPalette.TextSecondary, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Set", fontSize = 11.sp, color = LoomPalette.TextSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
