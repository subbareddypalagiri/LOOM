package com.chevi.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chevi.app.learn.AudioLectureState
import com.chevi.app.learn.ChapterCheatSheet
import com.chevi.app.learn.LearnBoardState
import com.chevi.app.learn.LearnCoachEngine
import com.chevi.app.learn.LearnPdfExporter
import com.chevi.app.learn.LearnPhotoToCourse
import com.chevi.app.learn.LearnRevisionStore
import com.chevi.app.learn.RevisionCard
import com.chevi.app.learn.SearchHit
import com.chevi.app.learn.SpacedRepetitionMath
import kotlinx.coroutines.launch

/**
 * Compact horizontal Power Toolkit strip placed on the Syllabus screen so students
 * reach all 8 superpowers in 1 tap (Zero clutter!).
 */
@Composable
fun LearnPowerToolkitStrip(
    dueRevisionCount: Int,
    streakDays: Int,
    onOpenRevision: () -> Unit,
    onOpenCheatSheet: () -> Unit,
    onOpenPracticeLab: () -> Unit,
    onOpenMockInterview: () -> Unit,
    onOpenStudyPlan: () -> Unit,
    onOpenPhotoToCourse: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        PowerToolChip(
            icon = Icons.Rounded.Replay,
            label = if (dueRevisionCount > 0) "Revise ($dueRevisionCount)" else "Revision",
            accent = if (dueRevisionCount > 0) LoomPalette.Coral else LoomPalette.GoldBright,
            onClick = onOpenRevision,
        )
        PowerToolChip(
            icon = Icons.Rounded.BugReport,
            label = "Practice Lab",
            accent = LoomPalette.Emerald,
            onClick = onOpenPracticeLab,
        )
        PowerToolChip(
            icon = Icons.Rounded.RecordVoiceOver,
            label = "Mock Interview",
            accent = LoomPalette.Aqua,
            onClick = onOpenMockInterview,
        )
        PowerToolChip(
            icon = Icons.Rounded.AutoAwesome,
            label = "Cheat Sheet",
            accent = LoomPalette.GoldBright,
            onClick = onOpenCheatSheet,
        )
        PowerToolChip(
            icon = Icons.Rounded.CalendarMonth,
            label = if (streakDays > 0) "Plan · ${streakDays}d 🔥" else "Study Plan",
            accent = LoomPalette.Emerald,
            onClick = onOpenStudyPlan,
        )
        PowerToolChip(
            icon = Icons.Rounded.CameraAlt,
            label = "Photo → Course",
            accent = LoomPalette.Aqua,
            onClick = onOpenPhotoToCourse,
        )
        PowerToolChip(
            icon = Icons.Rounded.PictureAsPdf,
            label = "Export PDF",
            accent = LoomPalette.Coral,
            onClick = onExportPdf,
        )
    }
}

@Composable
private fun PowerToolChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier
            .pressScale()
            .clickable { onClick() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = LoomPalette.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Floating Hands-Free Earbuds Audio Lecture Player Bar.
 */
@Composable
fun AudioLectureMiniBar(
    audioState: AudioLectureState,
    onTogglePause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onAskDoubt: () -> Unit,
    onStop: () -> Unit,
    onRetryNeural: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = audioState.isPlaying, modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xF50B1D19),
            border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.5f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val accent = if (audioState.isNeural) LoomPalette.Emerald else LoomPalette.GoldBright
                if (audioState.totalChunks > 0) {
                    LinearProgressIndicator(
                        progress = { (audioState.chunkIndex.toFloat() / audioState.totalChunks.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(CircleShape),
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = audioState.statusText.ifBlank { "Audio Lecture" },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        Text(
                            text = audioState.subModuleTitle.ifBlank { audioState.chapterTitle },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoomPalette.ChalkText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (audioState.totalChunks > 1) {
                        Text(
                            text = "${audioState.chunkIndex}/${audioState.totalChunks}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoomPalette.TextSecondary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.clickable { onCycleSpeed() },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = LoomPalette.GoldBright, modifier = Modifier.size(12.dp))
                            Text("${audioState.speed}x", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                        }
                    }
                    IconButton(onClick = onStop, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Stop audio", tint = LoomPalette.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev sub-chapter", tint = LoomPalette.ChalkText, modifier = Modifier.size(20.dp))
                        }
                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.Emerald,
                            modifier = Modifier.size(34.dp).clickable { onTogglePause() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (audioState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (audioState.isPaused) "Resume" else "Pause",
                                    tint = LoomPalette.AbyssalBg,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next sub-chapter", tint = LoomPalette.ChalkText, modifier = Modifier.size(20.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!audioState.isNeural && audioState.statusText.startsWith("Offline TTS", ignoreCase = true) && onRetryNeural != null) {
                            Surface(
                                shape = CircleShape,
                                color = LoomPalette.Gold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable { onRetryNeural() },
                            ) {
                                Text("Retry HD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = LoomPalette.Aqua.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { onAskDoubt() },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(13.dp))
                                Text("Ask Doubt", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Instant full-text Search bar + results dropdown across all 19 subjects & ~1,500 sub-chapters.
 */
@Composable
fun LearnInstantSearchCard(
    query: String,
    hits: List<SearchHit>,
    onQueryChange: (String) -> Unit,
    onSelectHit: (SearchHit) -> Unit,
) {
    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LoomPalette.Aqua,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedTextColor = LoomPalette.TextPrimary,
        unfocusedTextColor = LoomPalette.TextPrimary,
        focusedPlaceholderColor = LoomPalette.TextSecondary,
        unfocusedPlaceholderColor = LoomPalette.TextSecondary,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search 1,500+ sub-chapters (e.g. HashMap, K-Map, RAG)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(19.dp)) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = LoomPalette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.trim().length >= 2) {
            if (hits.isEmpty()) {
                Text("No exact sub-chapter matches '$query'. Try another keyword.", fontSize = 11.5.sp, color = LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 8.dp))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0A1417))
                        .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                ) {
                    Text(
                        text = "INSTANT RESULTS (${hits.size})",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.06.em,
                        color = LoomPalette.Aqua,
                    )
                    hits.take(8).forEach { hit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .clickable { onSelectHit(hit) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoomPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${hit.courseTitle} · ${hit.snippet}",
                                    fontSize = 10.sp,
                                    color = LoomPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (hit.estimatedMinutes > 0) {
                                Text("${hit.estimatedMinutes}m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionDeckSheet(
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { LearnRevisionStore.get(ctx) }
    val revState by store.state.collectAsState()
    val due = remember(revState.cards) { revState.dueCards() }
    var showAnswer by remember(due.firstOrNull()?.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("SPACED REPETITION", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Coral)
                    Text("${due.size} due today · ${revState.cards.size} total cards", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkText)
                }
                if (revState.studyPlan.streakDays > 0) {
                    LoomPillBadge("${revState.studyPlan.streakDays}d Streak", LoomPalette.Emerald)
                }
            }

            val card: RevisionCard? = due.firstOrNull()
            if (card == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(34.dp))
                    Text("All caught up! Zero weak cards due today.", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.ChalkText)
                    Text("Any wrong quiz answer is automatically added here for 1d -> 3d -> 7d -> 14d revision.", fontSize = 12.sp, color = LoomPalette.ChalkTextMuted)
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E1D19))
                        .border(1.dp, LoomPalette.GoldBright.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Text("${card.courseTitle} · Ch ${card.chapterNumber} · ${card.intervalDays}d cycle", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                    Text(card.prompt, fontSize = 14.5.sp, lineHeight = 21.sp, color = LoomPalette.ChalkText)
                    if (showAnswer) {
                        HorizontalDivider(color = LoomPalette.ChalkDivider)
                        Text(card.answer, fontSize = 13.5.sp, lineHeight = 20.sp, color = LoomPalette.Emerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    store.reviewCard(card.id, rememberedWell = false)
                                    showAnswer = false
                                },
                                border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f),
                            ) { Text("Again (1d)", color = LoomPalette.Coral, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = {
                                    store.reviewCard(card.id, rememberedWell = true)
                                    showAnswer = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Emerald, contentColor = LoomPalette.AbyssalBg),
                                modifier = Modifier.weight(1f),
                            ) { Text("Got It ✓", fontWeight = FontWeight.Bold) }
                        }
                    } else {
                        Button(
                            onClick = { showAnswer = true },
                            colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Show Answer", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheatSheetModal(
    state: LearnBoardState,
    onDismiss: () -> Unit,
    onExportPdf: (ChapterCheatSheet?) -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { LearnRevisionStore.get(ctx) }
    val revState by store.state.collectAsState()
    val sheet = revState.activeCheatSheet

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ONE-PAGE EXAM CHEAT SHEET", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.GoldBright)
                    Text(
                        text = sheet?.let { "Ch ${it.chapterNumber}: ${it.chapterTitle}" } ?: state.courseTitle.ifBlank { "Pick a Chapter" },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.ChalkText,
                    )
                }
                if (sheet != null) {
                    OutlinedButton(
                        onClick = { onExportPdf(sheet) },
                        border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = LoomPalette.Coral, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", fontSize = 11.sp, color = LoomPalette.Coral, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (revState.isGeneratingCheatSheet) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = LoomPalette.GoldBright)
                    Text("Building crisp 1-page revision cheat sheet...", fontSize = 13.sp, color = LoomPalette.ChalkText)
                }
            } else if (sheet != null) {
                Text(sheet.oneLineSummary, fontSize = 13.5.sp, lineHeight = 20.sp, color = LoomPalette.Aqua)
                if (sheet.coreRules.isNotEmpty()) {
                    Text("CORE RULES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                    sheet.coreRules.forEachIndexed { i, r -> Text("${i + 1}. $r", fontSize = 13.sp, color = LoomPalette.ChalkText) }
                }
                if (sheet.formulasOrSyntax.isNotEmpty()) {
                    Text("KEY SYNTAX / FORMULAS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkMintAccent)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(LoomPalette.ChalkCodeBg).padding(10.dp),
                    ) {
                        sheet.formulasOrSyntax.forEach { Text("• $it", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD1FAE5)) }
                    }
                }
                if (sheet.traps.isNotEmpty()) {
                    Text("COMMON TRAPS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Coral)
                    sheet.traps.forEach { Text("• $it", fontSize = 12.5.sp, color = LoomPalette.ChalkText) }
                }
                if (sheet.rapidQa.isNotEmpty()) {
                    Text("RAPID Q&A", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                    sheet.rapidQa.forEach { (q, a) ->
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.04f)).padding(9.dp)) {
                            Text("Q: $q", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                            Text("A: $a", fontSize = 12.sp, color = LoomPalette.ChalkText)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyPlanSheet(
    state: LearnBoardState,
    onDismiss: () -> Unit,
    onOpenSubChapter: (Int, Int) -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { LearnRevisionStore.get(ctx) }
    val revState by store.state.collectAsState()
    val plan = revState.studyPlan
    var days by remember { mutableIntStateOf(plan.targetDays) }
    var dailyMins by remember { mutableIntStateOf(plan.dailyMinutes) }

    val roadmap = remember(state.courseTitle, state.chapters, state.completedDeepSubKeys, dailyMins) {
        SpacedRepetitionMath.buildDailyPlan(
            courseTitle = state.courseTitle.ifBlank { "Java Programming" },
            chapters = state.chapters,
            completedKeys = state.completedDeepSubKeys,
            dailyMinutes = dailyMins,
            maxItems = 10,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("DAILY STUDY PLAN & COUNTDOWN", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Emerald)
                    Text(state.courseTitle.ifBlank { "Pick a Course First" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkText)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(18.dp))
                    Text("${plan.streakDays}d", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LoomPalette.GoldBright)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.05f), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Exam In", fontSize = 10.sp, color = LoomPalette.TextSecondary)
                        Text("${plan.daysRemaining} Days", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.05f), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Done Today", fontSize = 10.sp, color = LoomPalette.TextSecondary)
                        Text("${plan.completedTodayMinutes}/${plan.dailyMinutes}m", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                    }
                }
            }

            Text("DAILY TARGET", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 45, 60, 90).forEach { m ->
                    val sel = dailyMins == m
                    Surface(
                        shape = CircleShape,
                        color = if (sel) LoomPalette.Emerald.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) LoomPalette.Emerald else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.clickable {
                            dailyMins = m
                            store.configureStudyPlan(state.courseTitle, days, m)
                        },
                    ) { Text("${m}m/day", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) LoomPalette.Emerald else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                }
            }

            Text("DEADLINE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 15, 30, 60).forEach { d ->
                    val sel = days == d
                    Surface(
                        shape = CircleShape,
                        color = if (sel) LoomPalette.Aqua.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) LoomPalette.Aqua else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.clickable {
                            days = d
                            store.configureStudyPlan(state.courseTitle, d, dailyMins)
                        },
                    ) { Text("$d days", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) LoomPalette.Aqua else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                }
            }

            if (roadmap.isNotEmpty()) {
                Text("UPCOMING SUB-CHAPTER SCHEDULE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                roadmap.forEach { slot ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .clickable { onOpenSubChapter(slot.chapterNumber, slot.subIndex) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(slot.dayLabel, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (slot.dayLabel == "Today") LoomPalette.Emerald else LoomPalette.Aqua, modifier = Modifier.width(62.dp))
                        Text(slot.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.ChalkText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${slot.minutes}m", fontSize = 10.sp, color = LoomPalette.GoldBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeLabSheet(
    courseTitle: String,
    topicTitle: String,
    language: String,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val coach = remember { LearnCoachEngine.get(ctx) }
    val st by coach.state.collectAsState()
    var answerDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DRY-RUN / FIX THE BUG LAB", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Emerald)
                    Text(st.activeChallenge?.title ?: topicTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkText)
                }
                OutlinedButton(
                    onClick = { coach.generateChallenge(courseTitle, topicTitle, language); answerDraft = "" },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) { Text("New Lab", fontSize = 11.sp, color = LoomPalette.Aqua) }
            }

            if (st.isGeneratingChallenge) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = LoomPalette.Emerald)
                    Text("Generating hands-on challenge...", fontSize = 13.sp, color = LoomPalette.ChalkText)
                }
            } else {
                val ch = st.activeChallenge
                if (ch != null) {
                    Text(ch.prompt, fontSize = 14.sp, lineHeight = 20.sp, color = LoomPalette.ChalkText)
                    if (ch.starterCode.isNotBlank()) {
                        Text(
                            text = ch.starterCode,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFD1FAE5),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LoomPalette.ChalkCodeBg)
                                .border(1.dp, LoomPalette.Emerald.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(11.dp),
                        )
                    }
                    ch.hints.take(st.revealedHints).forEachIndexed { idx, h ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(LoomPalette.Gold.copy(alpha = 0.1f)).padding(9.dp)) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(15.dp))
                            Text("Hint ${idx + 1}: $h", fontSize = 12.5.sp, color = LoomPalette.GoldBright)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (st.revealedHints < ch.hints.size) {
                            OutlinedButton(onClick = { coach.revealNextHint() }) {
                                Text("Hint ${st.revealedHints + 1}", fontSize = 11.5.sp, color = LoomPalette.GoldBright)
                            }
                        }
                        OutlinedButton(onClick = { coach.toggleSolution() }) {
                            Text(if (st.showSolution) "Hide Solution" else "Reveal Solution", fontSize = 11.5.sp, color = LoomPalette.Aqua)
                        }
                    }
                    if (st.showSolution) {
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(LoomPalette.Emerald.copy(alpha = 0.1f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("SOLUTION: ${ch.expectedOutputOrFix}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            if (ch.solutionExplanation.isNotBlank()) Text(ch.solutionExplanation, fontSize = 12.sp, color = LoomPalette.ChalkText)
                        }
                    }
                    OutlinedTextField(
                        value = answerDraft,
                        onValueChange = { answerDraft = it },
                        placeholder = { Text("Type predicted output or bug fix...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LoomPalette.Emerald,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedTextColor = LoomPalette.ChalkText,
                            unfocusedTextColor = LoomPalette.ChalkText,
                        ),
                    )
                    Button(
                        onClick = { coach.gradeChallengeAnswer(answerDraft, language) },
                        enabled = answerDraft.isNotBlank() && !st.isGradingChallenge,
                        colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Emerald, contentColor = LoomPalette.AbyssalBg),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (st.isGradingChallenge) "Checking..." else "Check My Answer", fontWeight = FontWeight.Bold) }

                    if (st.challengeError.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LoomPalette.Coral.copy(alpha = 0.12f))
                                .border(1.dp, LoomPalette.Coral.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Text(st.challengeError, fontSize = 12.sp, color = LoomPalette.Coral, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { coach.gradeChallengeAnswer(answerDraft, language) },
                                border = BorderStroke(1.dp, LoomPalette.Coral),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) { Text("Retry", fontSize = 11.sp, color = LoomPalette.Coral, fontWeight = FontWeight.Bold) }
                        }
                    }

                    st.challengeEval?.let { ev ->
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background((if (ev.passed) LoomPalette.Emerald else LoomPalette.Coral).copy(alpha = 0.12f)).padding(11.dp),
                        ) {
                            Text("Score: ${ev.scoreOutOf10}/10 ${if (ev.passed) "✓ PASSED" else "· REVIEW"}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (ev.passed) LoomPalette.Emerald else LoomPalette.Coral)
                            Text(ev.feedback, fontSize = 12.5.sp, color = LoomPalette.ChalkText)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MockInterviewSheet(
    defaultTopic: String,
    language: String,
    onDismiss: () -> Unit,
    onVoiceInterview: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val coach = remember { LearnCoachEngine.get(ctx) }
    val st by coach.state.collectAsState()
    var role by remember { mutableStateOf(if (defaultTopic.isNotBlank()) "$defaultTopic Engineer" else "Java Backend & Core CS") }
    var answerDraft by remember { mutableStateOf("") }

    val scored = st.interviewTurns.mapNotNull { it.scoreOutOf10 }
    val avgScore = if (scored.isNotEmpty()) scored.average() else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI MOCK INTERVIEW (5 ROUNDS)", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Aqua)
                    Text(st.interviewRole, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkText)
                }
                if (scored.isNotEmpty()) {
                    LoomPillBadge("Avg ${"%.1f".format(avgScore)}/10", LoomPalette.Emerald)
                }
            }

            if (st.interviewTurns.isEmpty() && !st.isInterviewThinking) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Java Backend", "DSA + Core CS", "AI / ML Engineer", "Cloud / DevOps", "SQL & DBMS").forEach { preset ->
                        Surface(
                            shape = CircleShape,
                            color = if (role == preset) LoomPalette.Aqua.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (role == preset) LoomPalette.Aqua else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { role = preset },
                        ) { Text(preset, fontSize = 11.sp, color = LoomPalette.ChalkText, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { coach.startMockInterview(role, defaultTopic.ifBlank { role }, language) },
                        colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) { Text("Start Typed Interview", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onVoiceInterview("Start a live voice Mock Interview for '$role' in $language. Ask 1 sharp question at a time, wait for my answer, score it /10, explain missing points, then move to the next round.")
                        },
                        border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("On Buds", color = LoomPalette.Emerald, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                st.interviewTurns.forEachIndexed { idx, turn ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.04f)).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp)).padding(11.dp),
                    ) {
                        Text("ROUND ${idx + 1} · ${turn.topicTag}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                        Text(turn.question, fontSize = 13.5.sp, lineHeight = 19.sp, color = LoomPalette.ChalkText)
                        if (turn.userAnswer.isNotBlank()) {
                            Text("You: ${turn.userAnswer}", fontSize = 12.sp, color = LoomPalette.Aqua)
                        }
                        if (turn.scoreOutOf10 != null) {
                            Text("Score: ${turn.scoreOutOf10}/10 · Nailed: ${turn.nailed}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            if (turn.missing.isNotBlank()) Text("Missing: ${turn.missing}", fontSize = 11.5.sp, color = LoomPalette.Coral)
                            if (turn.idealAnswer.isNotBlank()) Text("Ideal: ${turn.idealAnswer}", fontSize = 11.5.sp, color = LoomPalette.ChalkTextMuted)
                        }
                    }
                }
                if (st.isInterviewThinking) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                        Text("Interviewer evaluating...", fontSize = 12.sp, color = LoomPalette.Aqua)
                    }
                } else {
                    val lastUnanswered = st.interviewTurns.lastOrNull()?.scoreOutOf10 == null
                    if (lastUnanswered) {
                        OutlinedTextField(
                            value = answerDraft,
                            onValueChange = { answerDraft = it },
                            placeholder = { Text("Type your interview answer...") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoomPalette.Aqua,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                focusedTextColor = LoomPalette.ChalkText,
                                unfocusedTextColor = LoomPalette.ChalkText,
                            ),
                        )
                        Button(
                            onClick = {
                                coach.submitInterviewAnswer(answerDraft, language)
                                answerDraft = ""
                            },
                            enabled = answerDraft.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Submit Answer", fontWeight = FontWeight.Bold) }
                    } else {
                        Button(
                            onClick = { coach.endInterview() },
                            colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Finish Interview (${"%.1f".format(avgScore)}/10)", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoToCourseSheet(
    preferredLanguage: String,
    onDismiss: () -> Unit,
    onCourseCreated: (subject: String, chaptersRaw: String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var hint by remember { mutableStateOf("") }
    var pastedText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            loading = true
            scope.launch {
                val (res, err) = LearnPhotoToCourse.extractFromBitmapWithReason(ctx, bmp, hint)
                loading = false
                if (res != null) {
                    onCourseCreated(res.subjectTitle, res.chaptersRaw)
                    Toast.makeText(ctx, "Built ${res.chapterCount}-chapter course: ${res.subjectTitle}", Toast.LENGTH_SHORT).show()
                    onDismiss()
                } else {
                    Toast.makeText(ctx, err ?: "Could not read syllabus photo.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            loading = true
            scope.launch {
                val bmp = runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
                val pair = bmp?.let { LearnPhotoToCourse.extractFromBitmapWithReason(ctx, it, hint) }
                    ?: (null to "Couldn't decode that image file.")
                loading = false
                if (pair.first != null) {
                    val res = pair.first!!
                    onCourseCreated(res.subjectTitle, res.chaptersRaw)
                    Toast.makeText(ctx, "Built ${res.chapterCount}-chapter course: ${res.subjectTitle}", Toast.LENGTH_SHORT).show()
                    onDismiss()
                } else {
                    Toast.makeText(ctx, pair.second ?: "Could not extract chapters from that image.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1412),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("SYLLABUS PHOTO / NOTES → COURSE", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Aqua)
            Text("Snap your college syllabus, textbook index, or whiteboard — Loom turns it into a full Chapter 1..N course in $preferredLanguage.", fontSize = 13.sp, color = LoomPalette.ChalkTextMuted)

            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                placeholder = { Text("Subject name hint (e.g. Signals & Systems)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.Aqua,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = LoomPalette.ChalkText,
                    unfocusedTextColor = LoomPalette.ChalkText,
                ),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Photo", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    enabled = !loading,
                    border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", color = LoomPalette.GoldBright, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = LoomPalette.ChalkDivider)
            OutlinedTextField(
                value = pastedText,
                onValueChange = { pastedText = it },
                placeholder = { Text("Or paste syllabus / unit list text here...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.GoldBright,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = LoomPalette.ChalkText,
                    unfocusedTextColor = LoomPalette.ChalkText,
                ),
            )
            Button(
                onClick = {
                    loading = true
                    scope.launch {
                        val res = LearnPhotoToCourse.extractFromText(ctx, pastedText, hint)
                        loading = false
                        if (res != null) {
                            onCourseCreated(res.subjectTitle, res.chaptersRaw)
                            Toast.makeText(ctx, "Built ${res.chapterCount}-chapter course!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } else {
                            Toast.makeText(ctx, "Paste a few syllabus lines first.", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = pastedText.isNotBlank() && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (loading) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = LoomPalette.AbyssalBg)
                else Text("Build Course from Text", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
