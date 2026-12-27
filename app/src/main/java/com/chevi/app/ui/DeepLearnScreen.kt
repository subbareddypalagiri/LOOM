package com.chevi.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chevi.app.learn.AudioLectureState
import com.chevi.app.learn.DeepLearnChapterState
import com.chevi.app.learn.DeepLearnDetail
import com.chevi.app.learn.DeepLearnSubModule
import com.chevi.app.learn.LearnBoardState

/**
 * Full-screen Chapter Masterclass ("Deep Learn") screen.
 * Breaks every single chapter into a real 45–65 minute sequence of ordered sub-lessons
 * with complete rules, worked examples + traces, 2D Chalk Sketches, common traps,
 * interview Q&As, offline caching, and voice teaching per sub-lesson.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepLearnMasterclassScreen(
    state: LearnBoardState,
    deepLearn: DeepLearnChapterState,
    onBackToSyllabus: () -> Unit,
    onOpenBlackboard: () -> Unit,
    onSelectSubModule: (Int) -> Unit,
    onRegenerateSubModule: (Int) -> Unit,
    onMarkDoneAndNext: (Int) -> Unit,
    onTeachSubOnBuds: (DeepLearnSubModule) -> Unit,
    onNextChapterDeepLearn: () -> Unit,
    onOpenQuiz: () -> Unit,
    onPlayAudioLecture: (Int) -> Unit = {},
    onToggleAudioPause: () -> Unit = {},
    audioState: AudioLectureState = AudioLectureState(),
    onExportPdf: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val subs = deepLearn.subModules
    val doneCount = remember(subs) { subs.count { it.completed } }
    val progressFrac by animateFloatAsState(
        targetValue = if (subs.isNotEmpty()) doneCount.toFloat() / subs.size else 0f,
        animationSpec = tween(420),
        label = "dl_progress",
    )
    val activeIdx = deepLearn.activeSubModuleIndex.coerceIn(0, (subs.size - 1).coerceAtLeast(0))
    val activeSub = subs.getOrNull(activeIdx)
    val activeDetail = activeSub?.let { deepLearn.detailsByIndex[it.index] }
    val isLoadingActive = activeSub != null && deepLearn.loadingSubModuleIndex == activeSub.index
    val hasNextChapter = state.chapters.any { it.number > deepLearn.chapterNumber }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LoomPalette.ChalkBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .background(LoomPalette.ChalkBgEdge)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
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
                        contentDescription = "Back",
                        tint = LoomPalette.ChalkText,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("Syllabus", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.ChalkText)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(15.dp))
                    Text(
                        text = "DEEP LEARN · CH ${deepLearn.chapterNumber}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.06.em,
                        color = LoomPalette.GoldBright,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val activeCourse = state.courseTitle.ifBlank { deepLearn.chapterTitle }
                    val isThisChapterPlaying = audioState.isPlaying &&
                        audioState.courseTitle.equals(activeCourse, ignoreCase = true) &&
                        audioState.chapterNumber == deepLearn.chapterNumber &&
                        !audioState.isPaused
                    val isThisChapterPaused = audioState.isPlaying &&
                        audioState.courseTitle.equals(activeCourse, ignoreCase = true) &&
                        audioState.chapterNumber == deepLearn.chapterNumber &&
                        audioState.isPaused
                    val listenAccent = if (isThisChapterPlaying) LoomPalette.GoldBright else LoomPalette.Emerald
                    Surface(
                        shape = CircleShape,
                        color = listenAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, listenAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .pressScale()
                            .clickable {
                                if (isThisChapterPlaying || isThisChapterPaused) {
                                    onToggleAudioPause()
                                } else {
                                    onPlayAudioLecture(activeIdx)
                                }
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                if (isThisChapterPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isThisChapterPlaying) "Pause Audio Lecture" else "Play Audio Lecture",
                                tint = listenAccent,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = when {
                                    isThisChapterPlaying -> "Pause"
                                    isThisChapterPaused -> "Resume"
                                    else -> "Listen"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = listenAccent,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .pressScale()
                            .clickable { onExportPdf() },
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = "Export PDF",
                            tint = LoomPalette.Coral,
                            modifier = Modifier.padding(6.dp).size(14.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .pressScale()
                            .clickable { onOpenBlackboard() },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(13.dp))
                            Text("Board", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.Aqua)
                        }
                    }
                }
            }
            HorizontalDivider(color = LoomPalette.ChalkDivider)

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Masterclass Card showing FULL duration & progress
                item(key = "dl_hero") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0D201B), Color(0xFF091512)),
                                ),
                            )
                            .border(1.dp, LoomPalette.GoldBright.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.courseTitle.ifBlank { "MASTERCLASS" }.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.08.em,
                                color = LoomPalette.Aqua,
                            )
                            Surface(
                                shape = CircleShape,
                                color = LoomPalette.Gold.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, LoomPalette.GoldBright.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "~${deepLearn.totalMinutes} min · ${subs.size} Lessons",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomPalette.GoldBright,
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Chapter ${deepLearn.chapterNumber}: ${deepLearn.chapterTitle}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 26.sp,
                            color = LoomPalette.ChalkText,
                        )

                        Text(
                            text = "Full depth, zero skipping — every concept, memory rule, example, mistake & interview question covered one lesson at a time in ${state.preferredLanguage}.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = LoomPalette.ChalkTextMuted,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Mastery Progress",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoomPalette.TextSecondary,
                            )
                            Text(
                                text = "$doneCount / ${subs.size} lessons done",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.Emerald,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFrac },
                            color = LoomPalette.Emerald,
                            trackColor = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                    }
                }

                // Horizontal ordered sub-lesson selector strip (1..N)
                item(key = "dl_sub_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ALL SUB-LESSONS IN THIS CHAPTER (${subs.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.07.em,
                            color = LoomPalette.GoldMuted,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            subs.forEach { sub ->
                                val isSel = sub.index == activeIdx
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSel -> LoomPalette.Gold.copy(alpha = 0.22f)
                                        sub.completed -> LoomPalette.Emerald.copy(alpha = 0.14f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSel -> LoomPalette.GoldBright
                                            sub.completed -> LoomPalette.Emerald.copy(alpha = 0.5f)
                                            else -> Color.White.copy(alpha = 0.12f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .pressScale()
                                        .clickable { onSelectSubModule(sub.index) },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    ) {
                                        if (sub.completed) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Done", tint = LoomPalette.Emerald, modifier = Modifier.size(13.dp))
                                        }
                                        Column {
                                            Text(
                                                text = "${deepLearn.chapterNumber}.${sub.index + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                color = if (isSel) LoomPalette.GoldBright else if (sub.completed) LoomPalette.Emerald else LoomPalette.ChalkText,
                                            )
                                            Text(
                                                text = "${sub.estimatedMinutes} min",
                                                fontSize = 9.5.sp,
                                                color = LoomPalette.ChalkTextMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Sub-Lesson Complete Masterclass Content
                if (activeSub != null) {
                    item(key = "dl_active_${deepLearn.chapterNumber}_${activeSub.index}") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Active Lesson Title + Voice + Regenerate buttons
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0A1A16))
                                    .border(1.dp, LoomPalette.Aqua.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "LESSON ${activeSub.index + 1} OF ${subs.size} · ~${activeSub.estimatedMinutes} MIN",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.06.em,
                                        color = LoomPalette.Aqua,
                                    )
                                    if (activeDetail != null) {
                                        Text(
                                            text = if (activeDetail.source == "ai") "Saved Offline ✓" else "Blueprint",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (activeDetail.source == "ai") LoomPalette.Emerald else LoomPalette.GoldMuted,
                                        )
                                    }
                                }
                                Text(
                                    text = activeSub.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 24.sp,
                                    color = LoomPalette.ChalkText,
                                )
                                Text(
                                    text = "Covers: ${activeSub.focusAreas}",
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = LoomPalette.ChalkTextMuted,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LoomPalette.Emerald.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .pressScale()
                                            .clickable { onTeachSubOnBuds(activeSub) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        ) {
                                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(14.dp))
                                            Text("Teach on Buds", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = LoomPalette.Gold.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .pressScale()
                                            .clickable(enabled = !isLoadingActive) { onRegenerateSubModule(activeSub.index) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = if (isLoadingActive) "Generating..." else if (activeDetail?.source == "ai") "Regenerate AI" else "Load Full AI Lesson",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LoomPalette.GoldBright,
                                            )
                                        }
                                    }
                                }
                            }

                            if (deepLearn.error.isNotBlank()) {
                                Text(
                                    text = deepLearn.error,
                                    fontSize = 11.5.sp,
                                    color = LoomPalette.GoldBright,
                                )
                            }

                            if (isLoadingActive) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.03f))
                                        .padding(vertical = 28.dp, horizontal = 16.dp),
                                ) {
                                    CircularProgressIndicator(color = LoomPalette.Aqua)
                                    Text(
                                        text = "Writing complete ${activeSub.estimatedMinutes}-min lesson in ${state.preferredLanguage}...",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LoomPalette.ChalkText,
                                    )
                                    Text(
                                        text = "Including every rule, worked code trace, visual sketch, common traps & interview Q&As.",
                                        fontSize = 11.5.sp,
                                        color = LoomPalette.ChalkTextMuted,
                                    )
                                }
                            } else if (activeDetail != null) {
                                AnimatedContent(
                                    targetState = activeDetail,
                                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(150)) },
                                    label = "dl_detail_anim",
                                ) { d ->
                                    DeepLearnDetailBody(
                                        detail = d,
                                        onCopyCode = { code ->
                                            clipboard.setText(AnnotatedString(code))
                                            Toast.makeText(ctx, "Code copied", Toast.LENGTH_SHORT).show()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Complete Chapter Lesson Roadmap List below so student sees EVERYTHING at a glance
                item(key = "dl_roadmap_header") {
                    HorizontalDivider(color = LoomPalette.ChalkDivider)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "CHAPTER ${deepLearn.chapterNumber} COMPLETE CURRICULUM (~${deepLearn.totalMinutes} MIN)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.07.em,
                        color = LoomPalette.GoldBright,
                    )
                }

                itemsIndexed(subs, key = { _, sub -> "dl_row_${deepLearn.chapterNumber}_${sub.index}" }) { _, sub ->
                    val isSel = sub.index == activeIdx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) LoomPalette.CardElevated else Color(0xFF0A1613),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isSel -> LoomPalette.Aqua.copy(alpha = 0.7f)
                                sub.completed -> LoomPalette.Emerald.copy(alpha = 0.35f)
                                else -> Color.White.copy(alpha = 0.08f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale()
                            .clickable { onSelectSubModule(sub.index) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            sub.completed -> LoomPalette.Emerald
                                            isSel -> LoomPalette.Aqua.copy(alpha = 0.25f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        },
                                    ),
                            ) {
                                if (sub.completed) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = LoomPalette.AbyssalBg, modifier = Modifier.size(14.dp))
                                } else {
                                    Text(
                                        text = "${sub.index + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) LoomPalette.Aqua else LoomPalette.ChalkText,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sub.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                    color = LoomPalette.ChalkText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sub.focusAreas,
                                    fontSize = 10.5.sp,
                                    color = LoomPalette.ChalkTextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${sub.estimatedMinutes}m",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.GoldMuted,
                            )
                        }
                    }
                }
            }
        }

        // Fixed Bottom Progress Bar (Mark Done -> Next Sub-Lesson -> Quiz / Next Chapter)
        if (activeSub != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xF5050B09)),
            ) {
                HorizontalDivider(color = LoomPalette.ChalkDivider)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenQuiz,
                        border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text("Quiz", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                    }

                    val isLastSub = activeSub.index >= subs.lastIndex
                    Button(
                        onClick = {
                            if (isLastSub) {
                                onMarkDoneAndNext(activeSub.index)
                                if (hasNextChapter) onNextChapterDeepLearn() else onOpenQuiz()
                            } else {
                                onMarkDoneAndNext(activeSub.index)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoomPalette.Emerald,
                            contentColor = LoomPalette.AbyssalBg,
                        ),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp),
                    ) {
                        Text(
                            text = when {
                                !isLastSub -> "Done · Lesson ${activeSub.index + 2}/${subs.size} →"
                                hasNextChapter -> "Finish Ch ${deepLearn.chapterNumber} · Deep Learn Ch ${deepLearn.chapterNumber + 1} →"
                                else -> "Complete Chapter · Take Quiz →"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeepLearnDetailBody(
    detail: DeepLearnDetail,
    onCopyCode: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        // 1. Why it matters
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LoomPalette.Gold.copy(alpha = 0.09f))
                .border(1.dp, LoomPalette.GoldBright.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Text(
                text = "WHY THIS MATTERS",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.07.em,
                color = LoomPalette.GoldBright,
            )
            Text(
                text = detail.whyItMatters,
                fontSize = 14.sp,
                lineHeight = 20.5.sp,
                color = LoomPalette.ChalkText,
            )
        }

        // 2. Visual Chalk Sketch
        if (detail.sketch.isNotEmpty) {
            ChalkSketchBoard(sketch = detail.sketch)
        }

        // 3. Full Expert Explanation
        if (detail.fullExplanation.isNotBlank()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(13.dp),
            ) {
                Text(
                    text = "COMPLETE EXPLANATION",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.Aqua,
                )
                Text(
                    text = detail.fullExplanation,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = LoomPalette.ChalkText,
                )
            }
        }

        // 4. Every Rule, Keyword & Nuance (Zero missing details!)
        if (detail.rules.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "EVERY DETAIL & RULE (${detail.rules.size})",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.GoldBright,
                )
                detail.rules.forEachIndexed { idx, r ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1714))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .padding(11.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoomPalette.AbyssalBg,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(LoomPalette.Aqua)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = r.term,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomPalette.GoldBright,
                            )
                            Text(
                                text = r.detail,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = LoomPalette.ChalkText,
                            )
                        }
                    }
                }
            }
        }

        // 5. Worked Code Examples + Exact Output + Line-by-Line Trace
        if (detail.examples.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "WORKED EXAMPLES & LINE-BY-LINE TRACE (${detail.examples.size})",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.ChalkMintAccent,
                )
                detail.examples.forEach { ex ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LoomPalette.ChalkCodeBg)
                            .border(1.dp, LoomPalette.ChalkMintAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(ex.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkMintAccent, modifier = Modifier.weight(1f))
                            if (ex.code.isNotBlank()) {
                                IconButton(onClick = { onCopyCode(ex.code) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = LoomPalette.ChalkMintAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        if (ex.code.isNotBlank()) {
                            Text(
                                text = ex.code,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            )
                        }
                        if (ex.output.isNotBlank()) {
                            Text(
                                text = "OUTPUT: ${ex.output}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = LoomPalette.GoldBright,
                            )
                        }
                        if (ex.trace.isNotBlank()) {
                            Text(
                                text = "Trace: ${ex.trace}",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = LoomPalette.ChalkTextMuted,
                            )
                        }
                    }
                }
            }
        }

        // 6. Common Mistakes / Traps
        if (detail.commonMistakes.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LoomPalette.Coral.copy(alpha = 0.08f))
                    .border(1.dp, LoomPalette.Coral.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = "COMMON MISTAKES & TRAPS",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.Coral,
                )
                detail.commonMistakes.forEach { trap ->
                    Text(
                        text = "• $trap",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = LoomPalette.ChalkText,
                    )
                }
            }
        }

        // 7. Exam & Interview Q&A
        if (detail.interviewQa.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "EXAM & INTERVIEW Q&A (${detail.interviewQa.size})",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.Emerald,
                )
                detail.interviewQa.forEach { (q, a) ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0B1C16))
                            .border(1.dp, LoomPalette.Emerald.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(11.dp),
                    ) {
                        Text("Q: $q", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                        Text("A: $a", fontSize = 13.sp, lineHeight = 19.sp, color = LoomPalette.ChalkText)
                    }
                }
            }
        }
    }
}
