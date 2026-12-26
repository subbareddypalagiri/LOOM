package com.chevi.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.learn.LearnBoardState
import com.chevi.app.learn.LearnStore
import com.chevi.app.service.BudsService
import java.io.File

@Composable
fun LearnBoardTab(
    onRunPrompt: (String) -> Unit,
    onStartLiveCall: () -> Unit,
    liveCallActive: Boolean,
) {
    val ctx = LocalContext.current
    val learnStore = remember { LearnStore.get(ctx) }
    val state by learnStore.state.collectAsState()

    var subjectInput by remember { mutableStateOf(state.courseTitle.ifBlank { "" }) }
    var noteDraft by remember { mutableStateOf("") }
    var zoomDiagram by remember { mutableStateOf(false) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Gold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedLabelColor = LoomPalette.Gold,
        unfocusedLabelColor = LoomPalette.TextSecondary,
    )

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = LoomPalette.Gold.copy(alpha = 0.18f),
        selectedLabelColor = LoomPalette.GoldBright,
        containerColor = Color.White.copy(alpha = 0.04f),
        labelColor = LoomPalette.TextSecondary,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Learn Anything", fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                Text(
                    "Buds classroom • Full syllabus + Live Teacher Board",
                    fontSize = 12.sp,
                    color = LoomPalette.TextSecondary,
                )
            }
            if (state.courseTitle.isNotBlank()) {
                val done = state.chapters.count { it.completed }
                LoomPillBadge(
                    text = "Ch ${state.currentChapterNumber}/${state.chapters.size} ($done done)",
                    dotColor = LoomPalette.Emerald,
                )
            }
        }

        // 1. Course Starter & Preferred Language Card
        LoomGlassCard(elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pick Subject & Language", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedButton(
                    onClick = onStartLiveCall,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (liveCallActive) "Live Buds On" else "Start Live Buds",
                        fontSize = 11.sp,
                        color = if (liveCallActive) LoomPalette.Emerald else LoomPalette.GoldBright,
                    )
                }
            }

            OutlinedTextField(
                value = subjectInput,
                onValueChange = { subjectInput = it },
                label = { Text("What do you want to master? (e.g. Java, DSA, Python)") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth(),
            )

            val presets = listOf("Java", "Python", "DSA", "SQL", "System Design")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    FilterChip(
                        selected = subjectInput.equals(preset, ignoreCase = true),
                        onClick = { subjectInput = preset },
                        label = { Text(preset, fontSize = 11.sp) },
                        colors = chipColors,
                    )
                }
            }

            Text("Teaching Language:", fontSize = 12.sp, color = LoomPalette.TextSecondary)
            val langs = listOf("Telugu", "Tenglish", "Hindi", "English")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                langs.forEach { lang ->
                    FilterChip(
                        selected = state.preferredLanguage.equals(lang, ignoreCase = true),
                        onClick = { learnStore.setPreferredLanguage(lang) },
                        label = { Text(lang, fontSize = 11.sp, maxLines = 1) },
                        colors = chipColors,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Button(
                onClick = {
                    val topic = subjectInput.trim().ifBlank { "Java" }
                    subjectInput = topic
                    onRunPrompt(
                        "Start a complete Learn Anything course on '$topic' in '${state.preferredLanguage}' from Chapter 1 to the end with zero skipped chapters. Call learn_start_course with the full ordered syllabus and immediately teach Chapter 1 on the Teacher Notepad using teach_on_board with a live example and diagram.",
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LoomPalette.Gold,
                    contentColor = LoomPalette.AbyssalBg,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start Full Course (Ch 1 → End)", fontWeight = FontWeight.SemiBold)
            }
        }

        // 2. Chapter Roadmap Strip (1 -> N, no skipping)
        if (state.chapters.isNotEmpty()) {
            val doneCount = state.chapters.count { it.completed }
            val progress = if (state.chapters.isNotEmpty()) doneCount.toFloat() / state.chapters.size else 0f
            LoomGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${state.courseTitle} Roadmap (${state.preferredLanguage})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = LoomPalette.GoldBright,
                    )
                    Text(
                        "$doneCount/${state.chapters.size} Done",
                        fontSize = 12.sp,
                        color = LoomPalette.Emerald,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = LoomPalette.Gold,
                    trackColor = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.chapters) { ch ->
                        val active = ch.number == state.currentChapterNumber
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                active -> LoomPalette.Gold.copy(alpha = 0.16f)
                                ch.completed -> LoomPalette.Emerald.copy(alpha = 0.10f)
                                else -> Color.White.copy(alpha = 0.04f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    active -> LoomPalette.GoldBright
                                    ch.completed -> LoomPalette.Emerald.copy(alpha = 0.4f)
                                    else -> LoomPalette.Hairline
                                },
                            ),
                            modifier = Modifier
                                .widthIn(min = 135.dp, max = 205.dp)
                                .clickable {
                                    learnStore.selectChapter(ch.number)
                                    onRunPrompt(
                                        "Teach Chapter ${ch.number}: ${ch.title} of ${state.courseTitle} in ${state.preferredLanguage} with a live example and visual diagram on the Teacher Notepad.",
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (ch.completed) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = LoomPalette.Emerald,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        "Ch ${ch.number}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) LoomPalette.GoldBright else LoomPalette.TextSecondary,
                                    )
                                    Text(
                                        ch.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = LoomPalette.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. In-Built Teacher Blackboard / Notepad
        TeacherChalkboardCard(
            state = state,
            onExplainAgain = {
                onRunPrompt(
                    "Explain the current Teacher Board topic '${state.lessonTitle}' in ${state.preferredLanguage} very clearly using a simple real-life analogy and live example.",
                )
            },
            onMoreExample = {
                onRunPrompt(
                    "Give another super clear live coding or real-world example for '${state.lessonTitle}' in ${state.preferredLanguage} and update it on the Teacher Notepad using teach_on_board.",
                )
            },
            onQuizMe = {
                onRunPrompt(
                    "Ask me 1 quick practical question on '${state.lessonTitle}' in ${state.preferredLanguage} to test if I understood.",
                )
            },
            onNextChapter = {
                onRunPrompt(
                    "Mark Chapter ${state.currentChapterNumber} complete with learn_progress(action='complete_chapter') and immediately teach the next chapter in ${state.preferredLanguage} on the Teacher Notepad using teach_on_board.",
                )
            },
            onRefreshDiagram = {
                val query = state.diagramTitle.ifBlank { state.lessonTitle }.ifBlank { state.courseTitle }
                if (query.isNotBlank()) learnStore.fetchDiagramAsync(query)
            },
            onPinToNotes = {
                learnStore.pinCurrentBoardToNotes()
            },
            onZoomDiagram = { zoomDiagram = true },
        )

        // 4. Built-in Student Personal Notepad
        LoomGlassCard {
            Text("My Study Notepad", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Jot key point / doubt / syntax...") },
                    colors = tfColors,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (learnStore.addStudentNote(noteDraft) != null) {
                            noteDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LoomPalette.Aqua,
                        contentColor = LoomPalette.AbyssalBg,
                    ),
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
            if (state.studentNotes.isEmpty()) {
                Text(
                    "Tap the bookmark icon on the Teacher Board or type here to save crisp revision notes.",
                    fontSize = 12.sp,
                    color = LoomPalette.TextSecondary,
                )
            } else {
                state.studentNotes.forEach { n ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, LoomPalette.Hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Ch ${n.chapterNumber} • ${n.chapterTitle}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoomPalette.GoldBright,
                                )
                                Text(n.text, fontSize = 12.sp, color = LoomPalette.TextPrimary)
                            }
                            IconButton(onClick = { learnStore.deleteStudentNote(n.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = LoomPalette.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (zoomDiagram && state.diagramImagePath.isNotBlank()) {
        val bmp = remember(state.diagramImagePath) {
            runCatching { BitmapFactory.decodeFile(state.diagramImagePath)?.asImageBitmap() }.getOrNull()
        }
        if (bmp != null) {
            Dialog(onDismissRequest = { zoomDiagram = false }) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0E131D),
                    border = BorderStroke(1.dp, LoomPalette.Gold.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            state.diagramCaption.ifBlank { state.diagramTitle.ifBlank { "Concept Diagram" } },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = LoomPalette.GoldBright,
                        )
                        Image(
                            bitmap = bmp,
                            contentDescription = state.diagramCaption,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 420.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White),
                        )
                        OutlinedButton(onClick = { zoomDiagram = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherChalkboardCard(
    state: LearnBoardState,
    onExplainAgain: () -> Unit,
    onMoreExample: () -> Unit,
    onQuizMe: () -> Unit,
    onNextChapter: () -> Unit,
    onRefreshDiagram: () -> Unit,
    onPinToNotes: () -> Unit,
    onZoomDiagram: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF091118),
        border = BorderStroke(
            1.2.dp,
            Brush.verticalGradient(listOf(LoomPalette.Gold.copy(alpha = 0.5f), LoomPalette.Aqua.copy(alpha = 0.25f))),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TEACHER BOARD", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = LoomPalette.Gold)
                    Text(
                        state.lessonTitle.ifBlank { "Say 'Teach me Java in Telugu' on your buds!" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.TextPrimary,
                    )
                }
                Row {
                    IconButton(onClick = onRefreshDiagram) {
                        Icon(Icons.Default.ImageSearch, contentDescription = "Fetch Diagram", tint = LoomPalette.Aqua)
                    }
                    IconButton(onClick = onPinToNotes) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Pin to Notepad", tint = LoomPalette.GoldBright)
                    }
                }
            }

            if (state.boardPoints.isEmpty() && state.liveExampleCode.isBlank() && state.diagramFlow.isBlank()) {
                Text(
                    "Wear your earbuds and say any topic (e.g. \"Loom, teach me Java completely from start to end in Telugu with examples\"). Loom builds your syllabus, explains in your language, draws visual diagrams, and writes live examples right on this board.",
                    fontSize = 13.sp,
                    color = LoomPalette.TextSecondary,
                )
            } else {
                // Built-in Visual Box-Arrow Flow Diagram
                val flows = remember(state.diagramFlow) { LearnAnythingParser.parseDiagramFlows(state.diagramFlow) }
                if (flows.isNotEmpty()) {
                    Text(
                        state.diagramTitle.ifBlank { "Visual Concept Flow" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomPalette.Aqua,
                    )
                    TeacherDiagramFlowsView(flows = flows)
                }

                // Fetched Internet Diagram Image (Wikimedia Commons / Wikipedia)
                if (state.isFetchingDiagram) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                        Text("Fetching crystal-clear diagram from internet...", fontSize = 11.sp, color = LoomPalette.Aqua)
                    }
                }
                val cachedBmp = remember(state.diagramImagePath) {
                    val p = state.diagramImagePath
                    if (p.isNotBlank() && File(p).exists()) {
                        runCatching { BitmapFactory.decodeFile(p)?.asImageBitmap() }.getOrNull()
                    } else {
                        null
                    }
                }
                if (cachedBmp != null) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, LoomPalette.Hairline, RoundedCornerShape(14.dp))
                            .clickable { onZoomDiagram() }
                            .padding(10.dp),
                    ) {
                        Image(
                            bitmap = cachedBmp,
                            contentDescription = state.diagramCaption,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 220.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                state.diagramCaption.ifBlank { "Reference Diagram" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = LoomPalette.GoldBright,
                                modifier = Modifier.weight(1f),
                            )
                            Text("Tap to zoom", fontSize = 10.sp, color = LoomPalette.Aqua)
                        }
                        if (state.internetSummary.isNotBlank()) {
                            Text(state.internetSummary, fontSize = 11.sp, color = LoomPalette.TextSecondary)
                        }
                    }
                } else if (state.internetSummary.isNotBlank()) {
                    Text(state.internetSummary, fontSize = 12.sp, color = LoomPalette.TextSecondary)
                }

                // Chalkboard Key Bullet Points
                if (state.boardPoints.isNotEmpty()) {
                    HorizontalDivider(color = LoomPalette.Hairline)
                    Text("Key Notes on Board", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.GoldBright)
                    state.boardPoints.forEachIndexed { idx, pt ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${idx + 1}.", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Gold)
                            Text(pt, fontSize = 13.sp, color = LoomPalette.TextPrimary)
                        }
                    }
                }

                // Live Code / Practical Example Box
                if (state.liveExampleCode.isNotBlank()) {
                    HorizontalDivider(color = LoomPalette.Hairline)
                    Text("Live Example", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.Emerald)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF04070B),
                        border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            state.liveExampleCode,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFD1FAE5),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        )
                    }
                }

                if (state.exampleWalkthrough.isNotBlank()) {
                    Text(state.exampleWalkthrough, fontSize = 12.5.sp, color = LoomPalette.TextSecondary)
                }

                HorizontalDivider(color = LoomPalette.Hairline)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onExplainAgain, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Explain", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onMoreExample, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                        Text("Example", fontSize = 11.sp, color = LoomPalette.Aqua)
                    }
                    OutlinedButton(onClick = onQuizMe, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                        Text("Quiz", fontSize = 11.sp, color = LoomPalette.GoldBright)
                    }
                }
                if (state.chapters.isNotEmpty()) {
                    Button(
                        onClick = onNextChapter,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoomPalette.Emerald,
                            contentColor = LoomPalette.AbyssalBg,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Got It! Next Chapter →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherDiagramFlowsView(flows: List<List<String>>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF050B11))
            .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(10.dp),
    ) {
        flows.forEach { chain ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                chain.forEachIndexed { idx, nodeLabel ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (idx == 0) LoomPalette.Gold.copy(alpha = 0.16f) else LoomPalette.Aqua.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (idx == 0) LoomPalette.GoldBright.copy(alpha = 0.7f) else LoomPalette.Aqua.copy(alpha = 0.55f),
                        ),
                    ) {
                        Text(
                            nodeLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = LoomPalette.TextPrimary,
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
