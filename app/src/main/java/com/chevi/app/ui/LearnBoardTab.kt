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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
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
import com.chevi.app.learn.DiagramFetcher
import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.learn.LearnBoardState
import com.chevi.app.learn.LearnChapter
import com.chevi.app.learn.LearnScreen
import com.chevi.app.learn.LearnStore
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
    onFullscreenChange: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val learnStore = remember { LearnStore.get(ctx) }
    val state by learnStore.state.collectAsState()

    var showNotepadSheet by remember { mutableStateOf(false) }
    var zoomDiagram by remember { mutableStateOf(false) }

    val activeScreen = state.activeScreen
    LaunchedEffect(activeScreen) {
        onFullscreenChange(activeScreen == LearnScreen.BLACKBOARD)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChange(false) }
    }
    BackHandler(enabled = activeScreen == LearnScreen.BLACKBOARD) {
        learnStore.setActiveScreen(LearnScreen.SYLLABUS)
    }

    AnimatedContent(
        targetState = activeScreen,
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
                    onOpenBlackboard = { learnStore.setActiveScreen(LearnScreen.BLACKBOARD) },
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
                            "Explain the current Blackboard chapter '${state.lessonTitle.ifBlank { state.courseTitle }}' in ${state.preferredLanguage} crystal clearly using a real-life analogy and live example.",
                        )
                    },
                    onMoreExample = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Give another crystal-clear live coding or real-world example for '${state.lessonTitle.ifBlank { state.courseTitle }}' in ${state.preferredLanguage} and update the Blackboard with teach_on_board.",
                        )
                    },
                    onQuizMe = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Ask me 1 quick practical question on '${state.lessonTitle.ifBlank { state.courseTitle }}' in ${state.preferredLanguage} to check my understanding.",
                        )
                    },
                    onNextChapter = {
                        learnStore.markLessonTurnActive()
                        onRunPrompt(
                            "Mark Chapter ${state.currentChapterNumber} complete with learn_progress(action='complete_chapter') and immediately teach the next chapter in ${state.preferredLanguage} on the Blackboard using teach_on_board.",
                        )
                    },
                    onQuickStartDefault = {
                        val topic = state.courseTitle.ifBlank { "Java" }
                        learnStore.loadMasterSyllabusForSubject(topic, state.preferredLanguage)
                        learnStore.markLessonTurnActive()
                        learnStore.setActiveScreen(LearnScreen.BLACKBOARD)
                        onRunPrompt(
                            "Start a complete Learn Anything course on '$topic' in '${state.preferredLanguage}' from Chapter 1 to the end with zero skipped chapters and immediately teach Chapter 1 on the Blackboard using teach_on_board.",
                        )
                    },
                    onZoomDiagram = { zoomDiagram = true },
                )
            }
        }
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
    onOpenBlackboard: () -> Unit,
    onRunPromptAndOpenBoard: (String) -> Unit,
) {
    var subjectInput by remember(state.courseTitle) { mutableStateOf(state.courseTitle) }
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

    val presetSpecs = remember {
        listOf(
            SubjectPresetUi("Java", "OOP · JVM · Collections", Icons.Rounded.Code, LoomPalette.Aqua),
            SubjectPresetUi("Python", "Core · Data · Async", Icons.Rounded.Terminal, LoomPalette.Emerald),
            SubjectPresetUi("DSA", "Arrays · Graphs · DP", Icons.Rounded.AccountTree, LoomPalette.GoldBright),
            SubjectPresetUi("SQL", "Joins · Indexes · ACID", Icons.Rounded.Storage, LoomPalette.Aqua),
            SubjectPresetUi("Web / React", "HTML · JS · Hooks", Icons.Rounded.Language, LoomPalette.Gold),
            SubjectPresetUi("System Design", "Scale · Cache · Kafka", Icons.Rounded.Architecture, LoomPalette.Coral),
        )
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

        // 3. Curated Subjects Grid (2-column pairs, zero nested LazyGrid)
        item(key = "preset_label") {
            Text(
                text = "PICK A SUBJECT (COMPLETE SYLLABUS)",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.06.em,
                color = LoomPalette.TextSecondary,
            )
        }
        items(presetSpecs.chunked(2), key = { row -> row.joinToString { it.title } }) { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEach { item ->
                    val selected = state.courseTitle.contains(item.title, ignoreCase = true) ||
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
                            .height(92.dp)
                            .pressScale()
                            .clickable {
                                subjectInput = item.title
                                learnStore.loadMasterSyllabusForSubject(item.title, state.preferredLanguage)
                            },
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(13.dp),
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
                                    modifier = Modifier.size(19.dp),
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
                            Column {
                                Text(
                                    text = item.title,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoomPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle,
                                    fontSize = 10.5.sp,
                                    color = LoomPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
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
                            "Start a complete Learn Anything course on '$topic' in '${loaded.preferredLanguage}' from Chapter 1 to ${loaded.chapters.size} with zero skipped topics. Teach Chapter 1 (${firstCh?.title ?: "Basics"}) immediately on the Blackboard using teach_on_board with live example and diagram.",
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
                        text = "Tap any chapter to open board",
                        fontSize = 11.sp,
                        color = LoomPalette.TextSecondary,
                    )
                }
            }

            items(state.chapters, key = { it.number }) { ch ->
                ChapterRoadmapRow(
                    chapter = ch,
                    isCurrent = ch.number == state.currentChapterNumber,
                    isLast = ch.number == state.chapters.last().number,
                    onClick = {
                        learnStore.selectChapter(ch.number, openBlackboard = true)
                        onRunPromptAndOpenBoard(
                            "Teach Chapter ${ch.number}: ${ch.title} (covering: ${ch.keyTopics.ifBlank { ch.title }}) of ${state.courseTitle} in ${state.preferredLanguage} on the Blackboard using teach_on_board with live example and visual diagram.",
                        )
                    },
                )
            }
        }
    }
}

private data class SubjectPresetUi(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterRoadmapRow(
    chapter: LearnChapter,
    isCurrent: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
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
    onNextChapter: () -> Unit,
    onQuickStartDefault: () -> Unit,
    onZoomDiagram: () -> Unit,
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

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
            .background(LoomPalette.ChalkBgEdge),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = LoomPalette.ChalkBg,
            shadowElevation = 18.dp,
            border = BorderStroke(
                1.2.dp,
                Brush.verticalGradient(
                    listOf(LoomPalette.ChalkRimGold, LoomPalette.ChalkRimSage, Color(0x0DFFFFFF)),
                ),
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Z1: Ambient chalkboard edge glow + subtle procedural chalk dust
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LoomPalette.Gold.copy(alpha = if (liveCallActive) glowAlpha else 0.045f),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.5f, h * 0.08f),
                            radius = w * 0.78f,
                        ),
                        center = Offset(w * 0.5f, h * 0.08f),
                        radius = w * 0.78f,
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, LoomPalette.ChalkBgEdge.copy(alpha = 0.45f)),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = maxOf(w, h) * 0.75f,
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

                // Z2: Top Bar + Scrollable Blackboard Writing Surface
                Column(modifier = Modifier.fillMaxSize()) {
                    // Minimal 56dp top chrome
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.ChalkTray.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .pressScale()
                                .clickable { onBackToSyllabus() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Syllabus",
                                    tint = LoomPalette.ChalkText,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Syllabus",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = LoomPalette.ChalkText,
                                    maxLines = 1,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, LoomPalette.ChalkDivider),
                        ) {
                            Text(
                                text = if (state.chapters.isNotEmpty()) {
                                    "Ch ${state.currentChapterNumber}/${state.chapters.size} · ${state.preferredLanguage}"
                                } else {
                                    state.preferredLanguage
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoomPalette.GoldBright,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onStartLiveCall, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Rounded.Headphones,
                                    contentDescription = "Toggle Live Buds",
                                    tint = if (liveCallActive) LoomPalette.Emerald else LoomPalette.ChalkTextMuted,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(onClick = onRefreshDiagram, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Rounded.ImageSearch,
                                    contentDescription = "Fetch Reference Diagram",
                                    tint = LoomPalette.Aqua,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .graphicsLayer {
                                            if (state.isFetchingDiagram) rotationZ = spinAngle
                                        },
                                )
                            }
                            IconButton(onClick = onPinToNotes, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Save board to Notes",
                                    tint = LoomPalette.GoldBright,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = LoomPalette.ChalkDivider, thickness = 1.dp)

                    // Open Blackboard Writing Canvas (tap anywhere while printing to finish instantly)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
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
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 104.dp),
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
                                    text = state.courseTitle.ifBlank { "TEACHER BOARD" }.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.08.em,
                                    color = LoomPalette.ChalkGoldAccent,
                                )
                                if (!typingFinished) {
                                    Text(
                                        text = "Writing... tap to finish",
                                        fontSize = 10.sp,
                                        color = LoomPalette.ChalkTextMuted,
                                    )
                                }
                            }

                            LiveChalkTypeText(
                                text = resolvedTitle,
                                revealImmediate = skipAnimation || activeStage > 0,
                                msPerGrapheme = 14L,
                                showCursorWhileTyping = !typingFinished && activeStage == 0,
                                style = TextStyle(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.03).em,
                                    lineHeight = 28.sp,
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
                                    strokeWidth = 1.6.dp.toPx(),
                                )
                            }
                        }

                        // Live Earbuds Speech Chalk Ribbon (streams live as AI explains in earbuds!)
                        AnimatedVisibility(visible = state.isTeachingLive || state.liveBoardTranscript.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LoomPalette.ChalkTray,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.isTeachingLive) LoomPalette.Aqua.copy(alpha = 0.45f) else LoomPalette.ChalkDivider,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = if (state.isTeachingLive) LoomPalette.Aqua else LoomPalette.GoldMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (state.isTeachingLive) "LIVE VOICE EXPLANATION" else "SPOKEN RECAP",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.06.em,
                                            color = if (state.isTeachingLive) LoomPalette.Aqua else LoomPalette.GoldMuted,
                                        )
                                    }
                                    Text(
                                        text = state.liveBoardTranscript.ifBlank { "Teacher is speaking in your earbuds and writing on the board..." },
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = LoomPalette.ChalkText,
                                    )
                                }
                            }
                        }

                        // Empty blackboard state
                        if (state.boardPoints.isEmpty() && state.liveExampleCode.isBlank() && state.diagramFlow.isBlank() && !state.isFetchingDiagram && cachedBmp == null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = LoomPalette.ChalkGoldAccent,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = if (activeChapter != null) {
                                        "Ready to teach Chapter ${activeChapter.number}: ${activeChapter.title}"
                                    } else {
                                        "Wear your buds and ask Loom to teach any subject"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoomPalette.ChalkText,
                                )
                                Text(
                                    text = "Loom will write chalk notes line-by-line, show live examples, and pull clear diagrams onto this board.",
                                    fontSize = 12.5.sp,
                                    color = LoomPalette.ChalkTextMuted,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LoomPalette.AbyssalBg,
                                        )
                                    }
                                }
                            }
                        } else {
                            // 1. Visual Flow Diagram Canvas
                            if (flows.isNotEmpty() && (skipAnimation || activeStage >= 1)) {
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(
                                        text = state.diagramTitle.ifBlank { "CONCEPT FLOW DIAGRAM" }.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.06.em,
                                        color = LoomPalette.Aqua,
                                    )
                                    ChalkDiagramFlowCanvas(
                                        flows = flows,
                                        visibleNodeLimit = if (skipAnimation) 500 else visibleDiagramNodes,
                                    )
                                }
                            }

                            // 2. Internet Reference Diagram Card
                            if (state.isFetchingDiagram || cachedBmp != null || state.internetSummary.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                                                text = "Fetching diagram from Wikimedia / Wikipedia...",
                                                fontSize = 11.5.sp,
                                                color = LoomPalette.Aqua,
                                            )
                                        }
                                    }
                                    val readyBmp = cachedBmp
                                    if (readyBmp != null) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = LoomPalette.ChalkTray,
                                            border = BorderStroke(1.dp, LoomPalette.ChalkDivider),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pressScale()
                                                .clickable { onZoomDiagram() },
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color(0xFFEDF2F0))
                                                        .padding(6.dp),
                                                ) {
                                                    Image(
                                                        bitmap = readyBmp.asImageBitmap(),
                                                        contentDescription = state.diagramCaption,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 120.dp, max = 210.dp),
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
                                                if (state.internetSummary.isNotBlank()) {
                                                    Text(
                                                        text = state.internetSummary,
                                                        fontSize = 12.sp,
                                                        lineHeight = 18.sp,
                                                        color = LoomPalette.ChalkTextMuted,
                                                    )
                                                }
                                            }
                                        }
                                    } else if (state.internetSummary.isNotBlank()) {
                                        Text(
                                            text = state.internetSummary,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = LoomPalette.ChalkTextMuted,
                                        )
                                    }
                                }
                            }

                            // 3. Sequentially Printed Chalk Notes
                            if (state.boardPoints.isNotEmpty() && (skipAnimation || activeStage >= 2)) {
                                HorizontalDivider(color = LoomPalette.ChalkDivider)
                                Text(
                                    text = "CHALK NOTES",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.06.em,
                                    color = LoomPalette.ChalkGoldAccent,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    state.boardPoints.forEachIndexed { idx, pt ->
                                        val myStage = 2 + idx
                                        if (skipAnimation || activeStage >= myStage) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Text(
                                                    text = "${idx + 1}.",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoomPalette.ChalkGoldAccent,
                                                )
                                                LiveChalkTypeText(
                                                    text = pt,
                                                    revealImmediate = skipAnimation || activeStage > myStage,
                                                    msPerGrapheme = 11L,
                                                    showCursorWhileTyping = !typingFinished && activeStage == myStage,
                                                    style = TextStyle(
                                                        fontSize = 14.sp,
                                                        lineHeight = 21.sp,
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

                            // 4. Live Code / Worked Example Chalk Well
                            val codeStage = 2 + totalBullets
                            if (hasCode && (skipAnimation || activeStage >= codeStage)) {
                                HorizontalDivider(color = LoomPalette.ChalkDivider)
                                LiveCodeChalkBlock(
                                    code = state.liveExampleCode,
                                    walkthrough = state.exampleWalkthrough,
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
                                    text = "WALKTHROUGH",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.06.em,
                                    color = LoomPalette.ChalkMintAccent,
                                )
                                Text(
                                    text = state.exampleWalkthrough,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = LoomPalette.ChalkTextMuted,
                                )
                            }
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
                        .padding(end = 18.dp, bottom = 84.dp),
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

                // Z3: Floating Obsidian Classroom Action Dock
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xF20B0F17),
                    shadowElevation = 14.dp,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))),
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        DockIconAction(Icons.Rounded.Replay, "Explain", LoomPalette.ChalkText, onClick = onExplainAgain)
                        DockIconAction(Icons.Rounded.Code, "Example", LoomPalette.Aqua, onClick = onMoreExample)
                        DockIconAction(Icons.Rounded.Quiz, "Quiz", LoomPalette.GoldBright, onClick = onQuizMe)
                        DockIconAction(
                            icon = Icons.Rounded.EditNote,
                            label = if (state.studentNotes.isNotEmpty()) "Notes(${state.studentNotes.size})" else "Notes",
                            tint = LoomPalette.ChalkTextMuted,
                            onClick = onOpenNotes,
                        )
                        if (state.chapters.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(42.dp)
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
    walkthrough: String,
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
                text = "LIVE EXAMPLE",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.06.em,
                color = LoomPalette.ChalkMintAccent,
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.06f),
                modifier = Modifier
                    .pressScale()
                    .clickable { onCopy() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", tint = LoomPalette.ChalkMintAccent, modifier = Modifier.size(12.dp))
                    Text("Copy", fontSize = 10.5.sp, color = LoomPalette.ChalkMintAccent)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = LoomPalette.ChalkCodeBg,
            border = BorderStroke(1.dp, LoomPalette.ChalkMintAccent.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val displayedCode = lines.take(visibleLines).joinToString("\n")
            val cursor = if (visibleLines < lines.size) "\n▍" else ""
            Text(
                text = displayedCode + cursor,
                fontSize = 12.sp,
                lineHeight = 18.5.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFD1FAE5),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(13.dp),
            )
        }

        if (walkthrough.isNotBlank() && visibleLines >= lines.size) {
            Text(
                text = walkthrough,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = LoomPalette.ChalkTextMuted,
            )
        }
    }
}

@Composable
private fun ChalkDiagramFlowCanvas(
    flows: List<List<String>>,
    visibleNodeLimit: Int,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LoomPalette.ChalkCodeBg)
            .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.26f), RoundedCornerShape(14.dp)),
    ) {
        val hScroll = rememberScrollState()
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
                .padding(12.dp),
        ) {
            var runningIdx = 0
            flows.forEach { chain ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    chain.forEachIndexed { idx, nodeLabel ->
                        val globalPos = runningIdx++
                        AnimatedVisibility(
                            visible = globalPos < visibleNodeLimit,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (idx == 0) LoomPalette.Gold.copy(alpha = 0.16f) else LoomPalette.Aqua.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (idx == 0) LoomPalette.GoldBright.copy(alpha = 0.72f) else LoomPalette.Aqua.copy(alpha = 0.55f),
                                    ),
                                ) {
                                    Text(
                                        text = nodeLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = LoomPalette.ChalkText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                                if (idx < chain.lastIndex) {
                                    Canvas(modifier = Modifier.size(width = 26.dp, height = 16.dp)) {
                                        val cy = size.height / 2f
                                        val endX = size.width - 3.dp.toPx()
                                        drawLine(
                                            color = Color(0xFFE9C77B),
                                            start = Offset(2.dp.toPx(), cy),
                                            end = Offset(endX, cy),
                                            strokeWidth = 2.dp.toPx(),
                                        )
                                        val head = Path().apply {
                                            moveTo(endX, cy)
                                            lineTo(endX - 6.dp.toPx(), cy - 4.dp.toPx())
                                            lineTo(endX - 6.dp.toPx(), cy + 4.dp.toPx())
                                            close()
                                        }
                                        drawPath(path = head, color = Color(0xFFE9C77B), style = Fill)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Subtle right-edge scroll fade cue
        if (hScroll.maxValue > 0 && hScroll.value < hScroll.maxValue) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, LoomPalette.ChalkCodeBg))),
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
