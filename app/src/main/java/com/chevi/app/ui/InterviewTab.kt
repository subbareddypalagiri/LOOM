package com.chevi.app.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chevi.app.interview.CompanyBlueprint
import com.chevi.app.interview.CompanyRubricsCatalog
import com.chevi.app.interview.CompanyTier
import com.chevi.app.interview.InterviewDifficulty
import com.chevi.app.interview.InterviewKind
import com.chevi.app.interview.InterviewMode
import com.chevi.app.interview.InterviewParsers
import com.chevi.app.interview.InterviewRecord
import com.chevi.app.interview.InterviewScreen
import com.chevi.app.interview.InterviewStore
import com.chevi.app.interview.InterviewUiState
import com.chevi.app.learn.LearnPdfExporter
import com.chevi.app.learn.MasterSyllabusCatalog
import com.chevi.app.learn.SearchHit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterviewTab(
    liveCallActive: Boolean,
    onStartLiveCall: () -> Unit,
    onSendLiveInstruction: (String) -> Unit = {},
    onSpeakQuestion: (String) -> Unit,
    onJumpToLearnTopic: (SearchHit) -> Unit,
    onFullscreenChange: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val store = remember { InterviewStore.get(ctx) }
    val state by store.state.collectAsState()
    var showPasteCvSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.screen) {
        onFullscreenChange(state.screen == InterviewScreen.ROOM)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChange(false) }
    }
    BackHandler(enabled = state.screen != InterviewScreen.HUB) {
        when (state.screen) {
            InterviewScreen.ROOM -> store.setScreen(InterviewScreen.SETUP)
            else -> store.setScreen(InterviewScreen.HUB)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            store.parseAndSaveCvFromPdf(uri)
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            store.parseAndSaveCvFromBitmap(bmp)
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null) store.parseAndSaveCvFromBitmap(bmp)
            else Toast.makeText(ctx, "Couldn't read that image", Toast.LENGTH_SHORT).show()
        }
    }

    AnimatedContent(
        targetState = state.screen,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
        label = "interview_screen",
    ) { screen ->
        when (screen) {
            InterviewScreen.HUB -> InterviewHubScreen(
                state = state,
                liveCallActive = liveCallActive,
                onStartLiveCall = onStartLiveCall,
                onSelectKind = { store.setKind(it) },
                onSelectCompany = { id ->
                    store.selectCompany(id)
                    store.setKind(InterviewKind.COMPANY_CV)
                    store.setScreen(InterviewScreen.SETUP)
                },
                onToggleSubject = { store.toggleSubject(it) },
                onSelectMode = { store.setMode(it) },
                onSelectDifficulty = { store.setDifficulty(it) },
                onSelectRounds = { store.setTotalRounds(it) },
                onSelectLanguage = { store.setPreferredLanguage(it) },
                onViewHistory = { store.viewHistoryRecord(it) },
                onDeleteHistory = { store.deleteHistoryRecord(it) },
                onClearHistory = { store.clearHistory() },
                onStartSubjectInterview = {
                    if (state.selectedSubjects.isEmpty()) {
                        Toast.makeText(ctx, "Pick at least 1 subject first", Toast.LENGTH_SHORT).show()
                    } else {
                        store.setKind(InterviewKind.SUBJECT_DEEP)
                        store.startInterview()
                    }
                },
            )

            InterviewScreen.SETUP -> CompanySetupScreen(
                state = state,
                onBack = { store.setScreen(InterviewScreen.HUB) },
                onUploadPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
                onScanCamera = { cameraLauncher.launch(null) },
                onPickGallery = { galleryLauncher.launch("image/*") },
                onPasteCv = { showPasteCvSheet = true },
                onClearCv = { store.clearCv() },
                onSelectMode = { store.setMode(it) },
                onSelectDifficulty = { store.setDifficulty(it) },
                onSelectRounds = { store.setTotalRounds(it) },
                onSelectLanguage = { store.setPreferredLanguage(it) },
                onStartInterview = { store.startInterview() },
                onJumpTopic = { query ->
                    val hit = com.chevi.app.learn.LearnSearchIndex.search(query, maxResults = 1).firstOrNull()
                    if (hit != null) onJumpToLearnTopic(hit)
                },
            )

            InterviewScreen.ROOM -> InterviewRoomScreen(
                state = state,
                liveCallActive = liveCallActive,
                onBack = { store.setScreen(InterviewScreen.SETUP) },
                onStartLiveCallWithContext = {
                    val contextPrompt = store.buildLiveCallContextPrompt()
                    if (liveCallActive) {
                        onSendLiveInstruction(contextPrompt)
                        Toast.makeText(ctx, "Synced current question & rubric to Live Call!", Toast.LENGTH_SHORT).show()
                    } else {
                        onStartLiveCall()
                        Toast.makeText(ctx, "Live Call starting — tap Buds icon once connected to sync question!", Toast.LENGTH_SHORT).show()
                    }
                },
                onSpeak = onSpeakQuestion,
                onRevealHint = { store.revealHint() },
                onSubmitAnswer = { ans, code -> store.submitAnswer(ans, code) },
                onRetryGrading = { store.retryLastAnswerGrading() },
                onFinish = { store.finishAndBuildScorecard() },
            )

            InterviewScreen.REPORT -> InterviewReportScreen(
                state = state,
                onJumpToLearn = onJumpToLearnTopic,
                onExportPdf = {
                    val card = state.scorecard ?: return@InterviewReportScreen
                    val title = if (state.kind == InterviewKind.COMPANY_CV) {
                        CompanyRubricsCatalog.byId(state.selectedCompanyId)?.name ?: "Company Mock"
                    } else {
                        state.selectedSubjects.take(2).joinToString(" & ").ifBlank { "Subject Deep Dive" }
                    }
                    val txt = InterviewParsers.buildScorecardExportText(
                        title = title,
                        modeLabel = state.mode.label,
                        difficultyLabel = state.difficulty.label,
                        card = card,
                        exchanges = state.exchanges,
                    )
                    LearnPdfExporter.exportAndSharePdf(ctx, "$title Interview Scorecard", txt).onFailure {
                        Toast.makeText(ctx, "PDF export failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                },
                onRetry = { store.startInterview() },
                onBackHub = {
                    store.resetSession()
                    store.setScreen(InterviewScreen.HUB)
                },
            )
        }
    }

    state.viewingHistoryRecord?.let { rec ->
        HistoryRecordDetailSheet(
            record = rec,
            onDismiss = { store.viewHistoryRecord(null) },
            onDelete = { store.deleteHistoryRecord(rec.id) },
            onExportPdf = {
                val card = com.chevi.app.interview.InterviewScorecard(
                    verdict = rec.verdict,
                    overallScore = rec.overallScore,
                    techDepth = rec.techDepth,
                    problemSolving = rec.problemSolving,
                    cvDefense = rec.cvDefense,
                    communication = rec.communication,
                    companyFit = rec.companyFit,
                    summaryFeedback = rec.summaryFeedback,
                    weakTopics = rec.weakTopics.map { com.chevi.app.interview.WeakTopicInsight(it, "", null) },
                    cvImprovements = rec.cvImprovements,
                    nextSteps = rec.nextSteps,
                )
                val txt = InterviewParsers.buildScorecardExportText(
                    title = rec.title,
                    modeLabel = rec.mode.label,
                    difficultyLabel = rec.difficulty.label,
                    card = card,
                    exchanges = rec.exchanges,
                )
                LearnPdfExporter.exportAndSharePdf(ctx, "${rec.title} Scorecard", txt).onFailure {
                    Toast.makeText(ctx, "PDF export failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    if (showPasteCvSheet) {
        PasteCvSheet(
            initialText = state.cvProfile.rawText,
            onDismiss = { showPasteCvSheet = false },
            onSave = { txt ->
                store.parseAndSaveCvFromText(txt)
                showPasteCvSheet = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterviewHubScreen(
    state: InterviewUiState,
    liveCallActive: Boolean,
    onStartLiveCall: () -> Unit,
    onSelectKind: (InterviewKind) -> Unit,
    onSelectCompany: (String) -> Unit,
    onToggleSubject: (String) -> Unit,
    onSelectMode: (InterviewMode) -> Unit,
    onSelectDifficulty: (InterviewDifficulty) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onViewHistory: (InterviewRecord) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onStartSubjectInterview: () -> Unit,
) {
    var selectedTier by remember { mutableStateOf<CompanyTier?>(null) }
    val companies = remember(selectedTier) { CompanyRubricsCatalog.byTier(selectedTier) }
    val allSubjects = remember { MasterSyllabusCatalog.allTemplates() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "iv_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LOOM INTERVIEW STUDIO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        color = LoomPalette.GoldMuted,
                    )
                    Text(
                        text = "Mock Interviews",
                        style = TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.04).em,
                            brush = Brush.linearGradient(listOf(LoomPalette.TextPrimary, LoomPalette.Aqua)),
                        ),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (liveCallActive) LoomPalette.Emerald.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (liveCallActive) LoomPalette.Emerald else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.pressScale().clickable { onStartLiveCall() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = if (liveCallActive) LoomPalette.Emerald else LoomPalette.GoldBright, modifier = Modifier.size(14.dp))
                        Text(if (liveCallActive) "Live" else "Buds", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                    }
                }
            }
        }

        // Mode Switcher: Company + CV vs Subject Deep Dive
        item(key = "iv_kind_switch") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(4.dp),
            ) {
                listOf(
                    InterviewKind.COMPANY_CV to "Company + CV",
                    InterviewKind.SUBJECT_DEEP to "Subject Grill",
                ).forEach { (kind, label) ->
                    val sel = state.kind == kind
                    Surface(
                        shape = CircleShape,
                        color = if (sel) LoomPalette.GoldBright else Color.Transparent,
                        modifier = Modifier.weight(1f).clickable { onSelectKind(kind) },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) LoomPalette.AbyssalBg else LoomPalette.TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // CV Ready Status Banner
        if (state.cvProfile.isPresent) {
            item(key = "iv_cv_banner") {
                LoomGlassCard(accentBorder = true, contentPadding = PaddingValues(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CV LOADED · ${state.cvProfile.candidateName.ifBlank { "Candidate" }}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            Text(
                                text = "${state.cvProfile.skills.size} skills · ${state.cvProfile.projects.size} projects ready for cross-questioning",
                                fontSize = 12.sp,
                                color = LoomPalette.TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        if (state.kind == InterviewKind.COMPANY_CV) {
            item(key = "iv_tier_chips") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    TierChip("All (${CompanyRubricsCatalog.allCompanies.size})", selectedTier == null) { selectedTier = null }
                    CompanyTier.entries.forEach { tier ->
                        TierChip(tier.label, selectedTier == tier) { selectedTier = tier }
                    }
                }
            }

            items(companies.chunked(2), key = { row -> row.joinToString { it.id } }) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { company ->
                        CompanyCard(company = company, modifier = Modifier.weight(1f)) {
                            onSelectCompany(company.id)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            item(key = "iv_subject_picker") {
                LoomGlassCard(elevated = true, contentPadding = PaddingValues(15.dp)) {
                    Text("PICK 1 OR MORE B.TECH SUBJECTS (${state.selectedSubjects.size} SELECTED)", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Aqua)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        allSubjects.forEach { tpl ->
                            val picked = tpl.displayTitle in state.selectedSubjects
                            Surface(
                                shape = CircleShape,
                                color = if (picked) LoomPalette.Aqua.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, if (picked) LoomPalette.Aqua else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.clickable { onToggleSubject(tpl.displayTitle) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (picked) Icon(Icons.Rounded.Check, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(13.dp))
                                    Text(tpl.displayTitle, fontSize = 11.sp, fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium, color = if (picked) LoomPalette.Aqua else LoomPalette.TextSecondary)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = LoomPalette.Hairline)
                    ModeAndDifficultySelector(
                        mode = state.mode,
                        difficulty = state.difficulty,
                        totalRounds = state.totalRounds,
                        preferredLanguage = state.preferredLanguage,
                        onSelectMode = onSelectMode,
                        onSelectDifficulty = onSelectDifficulty,
                        onSelectRounds = onSelectRounds,
                        onSelectLanguage = onSelectLanguage,
                    )
                    Button(
                        onClick = onStartSubjectInterview,
                        colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Text("Start Deep Subject Interview →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.history.isNotEmpty()) {
            item(key = "iv_hist_head") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("RECENT INTERVIEW HISTORY (${state.history.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldBright)
                    Text(
                        text = "Clear all",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomPalette.Coral,
                        modifier = Modifier.clickable { onClearHistory() }.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
            items(state.history.take(12), key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LoomPalette.CardMatte,
                    border = BorderStroke(1.dp, LoomPalette.Hairline),
                    modifier = Modifier.fillMaxWidth().pressScale().clickable { onViewHistory(rec) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${rec.mode.label} · ${rec.difficulty.label} · ${rec.verdict} · Tap for report", fontSize = 10.5.sp, color = LoomPalette.TextSecondary)
                        }
                        Text(
                            text = "${"%.1f".format(rec.overallScore)}/10",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (rec.overallScore >= 7.0) LoomPalette.Emerald else if (rec.overallScore >= 5.0) LoomPalette.GoldBright else LoomPalette.Coral,
                        )
                        IconButton(onClick = { onDeleteHistory(rec.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete history item", tint = LoomPalette.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) LoomPalette.Gold.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(1.dp, if (selected) LoomPalette.GoldBright else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.pressScale().clickable { onClick() },
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) LoomPalette.GoldBright else LoomPalette.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun CompanyCard(company: CompanyBlueprint, modifier: Modifier, onClick: () -> Unit) {
    val accent = Color(company.accentHex.toInt())
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LoomPalette.CardGlass,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.42f), Color.White.copy(alpha = 0.06f))),
        ),
        shadowElevation = 6.dp,
        modifier = modifier.heightIn(min = 106.dp).loomPressable(onClick = onClick),
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.18f)) {
                    Text(company.shortBadge, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = accent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Text("${company.rounds.size} rds", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.TextSecondary)
            }
            Column {
                Text(company.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(company.difficultyLabel, fontSize = 10.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeAndDifficultySelector(
    mode: InterviewMode,
    difficulty: InterviewDifficulty,
    totalRounds: Int,
    preferredLanguage: String,
    onSelectMode: (InterviewMode) -> Unit,
    onSelectDifficulty: (InterviewDifficulty) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("INTERVIEW MODE", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InterviewMode.entries.forEach { m ->
                val sel = mode == m
                Surface(
                    shape = CircleShape,
                    color = if (sel) LoomPalette.Gold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (sel) LoomPalette.GoldBright else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { onSelectMode(m) },
                ) {
                    Text(m.label, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) LoomPalette.GoldBright else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                }
            }
        }
        Text(mode.subtitle, fontSize = 11.sp, color = LoomPalette.TextSecondary)

        Text("DIFFICULTY BAR", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InterviewDifficulty.entries.forEach { d ->
                val sel = difficulty == d
                Surface(
                    shape = CircleShape,
                    color = if (sel) LoomPalette.Coral.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (sel) LoomPalette.Coral else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { onSelectDifficulty(d) },
                ) {
                    Text(d.label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) LoomPalette.Coral else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ROUNDS", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(3, 4, 5, 6, 8, 10).forEach { r ->
                        val sel = totalRounds == r
                        Surface(
                            shape = CircleShape,
                            color = if (sel) LoomPalette.Emerald.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (sel) LoomPalette.Emerald else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { onSelectRounds(r) },
                        ) {
                            Text("$r", fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) LoomPalette.Emerald else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        Text("INTERVIEW LANGUAGE", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("English", "Telugu", "Hindi").forEach { lang ->
                val sel = preferredLanguage.equals(lang, ignoreCase = true)
                Surface(
                    shape = CircleShape,
                    color = if (sel) LoomPalette.Aqua.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (sel) LoomPalette.Aqua else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { onSelectLanguage(lang) },
                ) {
                    Text(lang, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) LoomPalette.Aqua else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun CompanySetupScreen(
    state: InterviewUiState,
    onBack: () -> Unit,
    onUploadPdf: () -> Unit,
    onScanCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPasteCv: () -> Unit,
    onClearCv: () -> Unit,
    onSelectMode: (InterviewMode) -> Unit,
    onSelectDifficulty: (InterviewDifficulty) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onStartInterview: () -> Unit,
    onJumpTopic: (String) -> Unit,
) {
    val company = remember(state.selectedCompanyId) {
        CompanyRubricsCatalog.byId(state.selectedCompanyId) ?: CompanyRubricsCatalog.allCompanies.first()
    }
    val accent = Color(company.accentHex.toInt())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        item(key = "cs_top") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoomPalette.TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(company.tier.label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = accent)
                    Text(company.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                }
                LoomPillBadge(company.difficultyLabel, accent)
            }
        }

        // Hiring Bar & Culture
        item(key = "cs_bar") {
            LoomGlassCard(elevated = true, accentBorder = true, contentPadding = PaddingValues(15.dp)) {
                Text("HIRING BAR & CULTURE RUBRIC", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldBright)
                Text(company.hiringBar, fontSize = 13.5.sp, lineHeight = 19.sp, color = LoomPalette.TextPrimary)
                Text("Culture Lens: ${company.cultureFramework}", fontSize = 12.sp, color = LoomPalette.Aqua)
            }
        }

        // Weighted Focus Topics (tappable to study!)
        item(key = "cs_weights") {
            LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                Text("FOCUS TOPIC WEIGHTS (TAP TO STUDY)", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Aqua)
                company.topicWeights.forEach { tw ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onJumpTopic(tw.learnQuery) },
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tw.topic, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = LoomPalette.TextPrimary)
                            Text("${tw.weightPercent}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accent)
                        }
                        LinearProgressIndicator(
                            progress = { tw.weightPercent / 100f },
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                    }
                }
            }
        }

        // 3-Way CV Upload & Gap Analysis
        item(key = "cs_cv") {
            LoomGlassCard(elevated = true, contentPadding = PaddingValues(15.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("YOUR CV / RESUME (PERSONALIZES GRILL)", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Emerald)
                    if (state.cvProfile.isPresent) {
                        Text("Clear", fontSize = 11.sp, color = LoomPalette.Coral, modifier = Modifier.clickable { onClearCv() })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onUploadPdf, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomPalette.Aqua)
                        Spacer(Modifier.width(3.dp))
                        Text("PDF", fontSize = 11.sp, color = LoomPalette.Aqua, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onScanCamera, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomPalette.GoldBright)
                        Spacer(Modifier.width(3.dp))
                        Text("Photo", fontSize = 11.sp, color = LoomPalette.GoldBright, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onPickGallery, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomPalette.Emerald)
                        Spacer(Modifier.width(3.dp))
                        Text("Gallery", fontSize = 11.sp, color = LoomPalette.Emerald, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onPasteCv, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomPalette.TextPrimary)
                        Spacer(Modifier.width(3.dp))
                        Text("Paste", fontSize = 11.sp, color = LoomPalette.TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                if (state.isParsingCv) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                        Text("Extracting skills, projects & weak gaps...", fontSize = 12.sp, color = LoomPalette.Aqua)
                    }
                }
                if (state.cvError.isNotBlank()) {
                    Text(state.cvError, fontSize = 11.5.sp, color = LoomPalette.Coral)
                }

                if (state.cvProfile.isPresent) {
                    HorizontalDivider(color = LoomPalette.Hairline)
                    Text(
                        text = "${state.cvProfile.candidateName.ifBlank { "Candidate" }} · ${state.cvProfile.skills.take(8).joinToString(", ")}",
                        fontSize = 12.sp,
                        color = LoomPalette.TextPrimary,
                    )
                    state.cvGapReport?.let { gap ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LoomPillBadge("Readiness ${gap.readinessPercent}%", if (gap.readinessPercent >= 70) LoomPalette.Emerald else LoomPalette.GoldBright)
                        }
                        if (gap.missingGaps.isNotEmpty()) {
                            Text("Gaps to expect grilling on:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Coral)
                            gap.missingGaps.take(3).forEach { Text("• $it", fontSize = 11.5.sp, color = LoomPalette.TextSecondary) }
                        }
                        if (gap.expectedGrillAreas.isNotEmpty()) {
                            Text("Likely CV cross-questions:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                            gap.expectedGrillAreas.take(3).forEach { Text("• $it", fontSize = 11.5.sp, color = LoomPalette.TextPrimary) }
                        }
                    }
                }
            }
        }

        // Rounds Blueprint
        item(key = "cs_rounds") {
            LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                Text("ROUND-BY-ROUND BLUEPRINT (${company.rounds.size} ROUNDS)", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.GoldBright)
                company.rounds.forEach { rd ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                        ) { Text("${rd.number}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent) }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rd.name} · ${rd.durationMinutes}m", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                            Text(rd.description, fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                        }
                    }
                }
            }
        }

        // Red Flags & Sample Tough Questions
        item(key = "cs_flags") {
            LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                Text("RED FLAGS & TOUGH SAMPLE BAR", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Coral)
                company.redFlags.forEach { Text("⚠ $it", fontSize = 12.sp, color = LoomPalette.TextPrimary) }
                HorizontalDivider(color = LoomPalette.Hairline)
                company.sampleToughQuestions.take(2).forEach { Text("“$it”", fontSize = 12.sp, color = LoomPalette.Aqua) }
            }
        }

        // Mode + Difficulty + Launch Button
        item(key = "cs_launch") {
            LoomGlassCard(elevated = true, accentBorder = true, contentPadding = PaddingValues(16.dp)) {
                ModeAndDifficultySelector(
                    mode = state.mode,
                    difficulty = state.difficulty,
                    totalRounds = state.totalRounds,
                    preferredLanguage = state.preferredLanguage,
                    onSelectMode = onSelectMode,
                    onSelectDifficulty = onSelectDifficulty,
                    onSelectRounds = onSelectRounds,
                    onSelectLanguage = onSelectLanguage,
                )
                Button(
                    onClick = onStartInterview,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Icon(Icons.Rounded.BusinessCenter, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Start ${company.name} ${state.mode.label} →", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun InterviewRoomScreen(
    state: InterviewUiState,
    liveCallActive: Boolean,
    onBack: () -> Unit,
    onStartLiveCallWithContext: () -> Unit,
    onSpeak: (String) -> Unit,
    onRevealHint: () -> Unit,
    onSubmitAnswer: (String, String) -> Unit,
    onRetryGrading: () -> Unit,
    onFinish: () -> Unit,
) {
    val ctx = LocalContext.current
    var answerDraft by remember { mutableStateOf("") }
    var codeDraft by remember { mutableStateOf("") }
    var showCodeBox by remember { mutableStateOf(false) }

    val primaryCount = InterviewParsers.countPrimaryRounds(state.exchanges)
    val onFollowUp = state.exchanges.lastOrNull()?.isFollowUp == true
    val activeCompany = remember(state.selectedCompanyId) { CompanyRubricsCatalog.byId(state.selectedCompanyId) }
    val roundMinutes = remember(primaryCount, state.kind, activeCompany) {
        if (state.kind == InterviewKind.COMPANY_CV && activeCompany != null) {
            val idx = ((primaryCount - 1).coerceAtLeast(0)) % activeCompany.rounds.size.coerceAtLeast(1)
            activeCompany.rounds.getOrNull(idx)?.durationMinutes ?: 20
        } else 15
    }
    var remainingSec by remember(primaryCount, roundMinutes) { androidx.compose.runtime.mutableIntStateOf(roundMinutes * 60) }
    LaunchedEffect(primaryCount, roundMinutes) {
        while (remainingSec > 0) {
            kotlinx.coroutines.delay(1000L)
            remainingSec--
        }
    }
    val mm = remainingSec / 60
    val ss = remainingSec % 60
    val timerLabel = "%02d:%02d".format(mm, ss)
    val timerColor = if (remainingSec <= 120) LoomPalette.Coral else LoomPalette.GoldBright
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                answerDraft = if (answerDraft.isBlank()) spoken else "${answerDraft.trim()} $spoken"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(LoomPalette.AbyssalBg)) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth().background(LoomPalette.NavObsidian).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoomPalette.TextPrimary)
                }
                Column {
                    val fuTag = if (onFollowUp) " · +FU" else ""
                    val qLabel = if (primaryCount == 0) "Starting" else "Q $primaryCount/${state.totalRounds}$fuTag"
                    Text(
                        text = "${state.mode.label.uppercase()} · $qLabel",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (onFollowUp) LoomPalette.Coral else LoomPalette.GoldBright,
                    )
                    Text(
                        text = if (state.kind == InterviewKind.COMPANY_CV) CompanyRubricsCatalog.byId(state.selectedCompanyId)?.name ?: "Interview" else "Subject Deep Grill",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.TextPrimary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = timerColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, timerColor.copy(alpha = 0.45f)),
                ) {
                    Text(timerLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = timerColor, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                }
                IconButton(onClick = onStartLiveCallWithContext, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Headphones, contentDescription = "Buds voice interview", tint = if (liveCallActive) LoomPalette.Emerald else LoomPalette.Aqua)
                }
                OutlinedButton(
                    onClick = onFinish,
                    border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) { Text("Scorecard", fontSize = 11.sp, color = LoomPalette.Emerald, fontWeight = FontWeight.Bold) }
            }
        }
        HorizontalDivider(color = LoomPalette.Hairline)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.exchanges.size) { idx ->
                val ex = state.exchanges[idx]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (ex.isFollowUp) Color(0xFF1A1418) else LoomPalette.CardElevated,
                        border = BorderStroke(1.dp, if (ex.isFollowUp) LoomPalette.Coral.copy(alpha = 0.45f) else LoomPalette.Aqua.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (ex.isFollowUp) "FOLLOW-UP GRILL · ${ex.topicTag}" else "${ex.roundLabel} · ${ex.topicTag}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (ex.isFollowUp) LoomPalette.Coral else LoomPalette.Aqua,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.07f),
                                    modifier = Modifier.size(30.dp).loomPressable(onClick = { onSpeak(ex.question) }),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Speak question",
                                            tint = LoomPalette.GoldBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Text(ex.question, fontSize = 14.5.sp, lineHeight = 21.sp, color = LoomPalette.TextPrimary)
                            if (idx == state.exchanges.lastIndex && ex.userAnswer.isBlank() && ex.hint.isNotBlank()) {
                                if (state.hintRevealedForCurrent) {
                                    Text("Hint: ${ex.hint}", fontSize = 12.sp, color = LoomPalette.GoldBright)
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clickable { onRevealHint() }) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = LoomPalette.GoldMuted, modifier = Modifier.size(13.dp))
                                        Text("Need a nudge? (tracks hint)", fontSize = 11.sp, color = LoomPalette.GoldMuted)
                                    }
                                }
                            }
                        }
                    }

                    if (ex.userAnswer.isNotBlank() || ex.codeAnswer.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LoomPalette.Aqua.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("YOU", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                                if (ex.userAnswer.isNotBlank()) {
                                    Text(ex.userAnswer, fontSize = 13.5.sp, color = LoomPalette.TextPrimary)
                                }
                                if (ex.codeAnswer.isNotBlank()) {
                                    Text(
                                        text = ex.codeAnswer,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = LoomPalette.ChalkMintAccent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomPalette.ChalkCodeBg)
                                            .border(1.dp, LoomPalette.Hairline, RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Show mid-interview evaluations ONLY in COACH mode (REAL_MOCK & BAR_RAISER reveal feedback at the end!)
                    if (ex.scoreOutOf10 != null && state.mode == InterviewMode.COACH) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = (if (ex.scoreOutOf10 >= 7) LoomPalette.Emerald else LoomPalette.Gold).copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, (if (ex.scoreOutOf10 >= 7) LoomPalette.Emerald else LoomPalette.Gold).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("EVAL: ${ex.scoreOutOf10}/10 · ${ex.nailed}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                                if (ex.missing.isNotBlank()) Text("Missing: ${ex.missing}", fontSize = 11.5.sp, color = LoomPalette.Coral)
                                if (ex.idealAnswer.isNotBlank()) Text("Ideal: ${ex.idealAnswer}", fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                            }
                        }
                    }
                }
            }

            if (state.isThinking) {
                item(key = "iv_thinking") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.GoldBright, modifier = Modifier.size(16.dp))
                        Text("Interviewer thinking & grading depth...", fontSize = 12.sp, color = LoomPalette.GoldBright)
                    }
                }
            }
            if (state.activeError.isNotBlank()) {
                item(key = "iv_err") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LoomPalette.Coral.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(state.activeError, fontSize = 12.sp, color = LoomPalette.Coral, modifier = Modifier.weight(1f))
                            if (state.canRetryGrading) {
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onRetryGrading,
                                    border = BorderStroke(1.dp, LoomPalette.Coral),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = LoomPalette.Coral, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Retry", fontSize = 11.sp, color = LoomPalette.Coral, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(modifier = Modifier.fillMaxWidth().background(LoomPalette.NavObsidian).padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            AnimatedVisibility(visible = showCodeBox) {
                OutlinedTextField(
                    value = codeDraft,
                    onValueChange = { codeDraft = it },
                    placeholder = { Text("Optional code / pseudocode / SQL...") },
                    minLines = 2,
                    maxLines = 5,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LoomPalette.Emerald,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedTextColor = Color(0xFFD1FAE5),
                        unfocusedTextColor = Color(0xFFD1FAE5),
                    ),
                )
            }
            OutlinedTextField(
                value = answerDraft,
                onValueChange = { answerDraft = it },
                placeholder = { Text("Explain your reasoning, complexity & trade-offs...") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.Aqua,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = LoomPalette.TextPrimary,
                    unfocusedTextColor = LoomPalette.TextPrimary,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showCodeBox = !showCodeBox },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp), tint = if (showCodeBox) LoomPalette.Emerald else LoomPalette.TextSecondary)
                    Spacer(Modifier.width(4.dp))
                    Text("Code", fontSize = 11.sp, color = LoomPalette.TextPrimary)
                }
                OutlinedButton(
                    onClick = {
                        val langTag = when {
                            state.preferredLanguage.equals("Telugu", ignoreCase = true) -> "te-IN"
                            state.preferredLanguage.equals("Hindi", ignoreCase = true) -> "hi-IN"
                            else -> "en-IN"
                        }
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your interview answer...")
                        }
                        runCatching { speechLauncher.launch(intent) }.onFailure {
                            Toast.makeText(ctx, "Voice input unavailable on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice answer", modifier = Modifier.size(15.dp), tint = LoomPalette.Aqua)
                    Spacer(Modifier.width(4.dp))
                    Text("Mic", fontSize = 11.sp, color = LoomPalette.Aqua)
                }
                Button(
                    onClick = {
                        if (answerDraft.isNotBlank() || codeDraft.isNotBlank()) {
                            onSubmitAnswer(answerDraft.trim(), codeDraft.trim())
                            answerDraft = ""
                            codeDraft = ""
                        }
                    },
                    enabled = !state.isThinking && (answerDraft.isNotBlank() || codeDraft.isNotBlank()),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Submit →", fontWeight = FontWeight.Bold)
                }
            }

            val liveUserTurns = com.chevi.app.service.BudsService.uiState.collectAsState().value.chatHistory
            val latestLiveUser = liveUserTurns.lastOrNull { it.isUser && it.text.trim().length >= 6 }?.text?.trim().orEmpty()
            if (latestLiveUser.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LoomPalette.Aqua.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            answerDraft = if (answerDraft.isBlank()) latestLiveUser else "${answerDraft.trim()} $latestLiveUser"
                            Toast.makeText(ctx, "Imported voice answer from Live Call", Toast.LENGTH_SHORT).show()
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Use Live Answer: \"${latestLiveUser.take(56)}${if (latestLiveUser.length > 56) "…" else ""}\"",
                            fontSize = 11.sp,
                            color = LoomPalette.Aqua,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InterviewReportScreen(
    state: InterviewUiState,
    onJumpToLearn: (SearchHit) -> Unit,
    onExportPdf: () -> Unit,
    onRetry: () -> Unit,
    onBackHub: () -> Unit,
) {
    val card = state.scorecard
    if (card == null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator(color = LoomPalette.GoldBright)
        }
        return
    }
    val verdictClr = when {
        "Strong Hire" in card.verdict -> LoomPalette.Emerald
        "Hire" in card.verdict && "Lean" !in card.verdict -> LoomPalette.Aqua
        "Lean" in card.verdict -> LoomPalette.GoldBright
        else -> LoomPalette.Coral
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "rep_hero") {
            LoomGlassCard(elevated = true, accentBorder = true, contentPadding = PaddingValues(18.dp)) {
                Text("FINAL INTERVIEW VERDICT", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em, color = LoomPalette.GoldMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(card.verdict, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = verdictClr)
                    Text("${"%.1f".format(card.overallScore)}/10", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = LoomPalette.TextPrimary)
                }
                Text(card.summaryFeedback, fontSize = 13.5.sp, lineHeight = 20.sp, color = LoomPalette.TextPrimary)
            }
        }

        item(key = "rep_axes") {
            LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                Text("5-AXIS HIRING SCORECARD", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Aqua)
                listOf(
                    "Technical Depth" to card.techDepth,
                    "Problem Solving" to card.problemSolving,
                    "CV / Project Defense" to card.cvDefense,
                    "Communication" to card.communication,
                    "Company / Bar Fit" to card.companyFit,
                ).forEach { (label, score) ->
                    val axisColor = if (score >= 70) LoomPalette.Emerald else if (score >= 50) LoomPalette.GoldBright else LoomPalette.Coral
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, fontSize = 12.5.sp, color = LoomPalette.TextPrimary)
                            Text("$score%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = axisColor)
                        }
                        LinearProgressIndicator(
                            progress = { (score / 100f).coerceIn(0f, 1f) },
                            color = axisColor,
                            trackColor = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                    }
                }
            }
        }

        if (card.weakTopics.isNotEmpty()) {
            item(key = "rep_weak_head") {
                Text("WEAK AREAS — TAP TO STUDY IN LOOM LEARN", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.06.em, color = LoomPalette.Coral)
            }
            items(card.weakTopics, key = { it.topic }) { weak ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF191115),
                    border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("⚠ ${weak.topic}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Coral)
                        Text(weak.reason, fontSize = 12.5.sp, color = LoomPalette.TextPrimary)
                        weak.studyHit?.let { hit ->
                            Surface(
                                shape = CircleShape,
                                color = LoomPalette.Aqua.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.5f)),
                                modifier = Modifier.pressScale().clickable { onJumpToLearn(hit) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(14.dp))
                                    Text("Study ${hit.title} →", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (card.cvImprovements.isNotEmpty()) {
            item(key = "rep_cv_tips") {
                LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                    Text("CV IMPROVEMENT CHECKLIST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                    card.cvImprovements.forEach { Text("• $it", fontSize = 12.5.sp, color = LoomPalette.TextPrimary) }
                }
            }
        }

        if (card.nextSteps.isNotEmpty()) {
            item(key = "rep_next") {
                LoomGlassCard(contentPadding = PaddingValues(15.dp)) {
                    Text("NEXT PREP ROADMAP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                    card.nextSteps.forEachIndexed { idx, s -> Text("${idx + 1}. $s", fontSize = 12.5.sp, color = LoomPalette.TextPrimary) }
                }
            }
        }

        item(key = "rep_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onExportPdf,
                    border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = LoomPalette.Coral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export & Share PDF Scorecard", color = LoomPalette.Coral, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onBackHub, modifier = Modifier.weight(1f)) {
                        Text("Back to Hub", color = LoomPalette.TextPrimary)
                    }
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Retake Interview", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRecordDetailSheet(
    record: InterviewRecord,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1218),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SAVED INTERVIEW REPORT · ${record.language.uppercase()}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldMuted)
                    Text(record.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                    Text("${record.mode.label} · ${record.difficulty.label} · ${record.verdict}", fontSize = 11.5.sp, color = LoomPalette.Aqua)
                }
                Text(
                    text = "${"%.1f".format(record.overallScore)}/10",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (record.overallScore >= 7.0) LoomPalette.Emerald else if (record.overallScore >= 5.0) LoomPalette.GoldBright else LoomPalette.Coral,
                )
            }
            if (record.techDepth > 0 || record.problemSolving > 0 || record.cvDefense > 0 || record.communication > 0 || record.companyFit > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        "Technical Depth" to record.techDepth,
                        "Problem Solving" to record.problemSolving,
                        "CV Defense" to record.cvDefense,
                        "Communication" to record.communication,
                        "Company Fit" to record.companyFit,
                    ).forEach { (label, pct) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                            Text("$pct%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                        }
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = if (pct >= 70) LoomPalette.Emerald else if (pct >= 50) LoomPalette.GoldBright else LoomPalette.Coral,
                            trackColor = Color.White.copy(alpha = 0.08f),
                        )
                    }
                }
            }
            if (record.summaryFeedback.isNotBlank()) {
                Text(record.summaryFeedback, fontSize = 12.5.sp, color = LoomPalette.TextPrimary, lineHeight = 18.sp)
            }
            if (record.weakTopics.isNotEmpty()) {
                Text("Weak Topics: ${record.weakTopics.joinToString(", ")}", fontSize = 12.sp, color = LoomPalette.Coral, fontWeight = FontWeight.SemiBold)
            }
            if (record.exchanges.isNotEmpty()) {
                HorizontalDivider(color = LoomPalette.Hairline)
                Text("TRANSCRIPT (${record.exchanges.size} TURNS)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                record.exchanges.forEachIndexed { i, ex ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text("Q${i + 1} · ${ex.topicTag}${ex.scoreOutOf10?.let { " ($it/10)" } ?: ""}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                        Text(ex.question, fontSize = 12.sp, color = LoomPalette.TextPrimary)
                        if (ex.userAnswer.isNotBlank()) Text("You: ${ex.userAnswer}", fontSize = 11.5.sp, color = LoomPalette.TextSecondary)
                        if (ex.codeAnswer.isNotBlank()) Text(ex.codeAnswer, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD1FAE5))
                        if (ex.nailed.isNotBlank()) Text("Nailed: ${ex.nailed}", fontSize = 11.sp, color = LoomPalette.Emerald)
                        if (ex.missing.isNotBlank()) Text("Gap: ${ex.missing}", fontSize = 11.sp, color = LoomPalette.Coral)
                        if (ex.idealAnswer.isNotBlank()) Text("Ideal: ${ex.idealAnswer}", fontSize = 11.sp, color = LoomPalette.TextSecondary)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f),
                ) { Text("Delete", color = LoomPalette.Coral) }
                Button(
                    onClick = onExportPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                    modifier = Modifier.weight(1f),
                ) { Text("Export PDF", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasteCvSheet(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember { mutableStateOf(initialText) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A1218),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("PASTE CV / RESUME TEXT", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.07.em, color = LoomPalette.Aqua)
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Paste skills, projects, internships, metrics, education...") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.Aqua,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = LoomPalette.TextPrimary,
                    unfocusedTextColor = LoomPalette.TextPrimary,
                ),
            )
            Button(
                onClick = { onSave(draft) },
                enabled = draft.trim().length >= 20,
                colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Analyze CV & Check Company Fit", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(14.dp))
        }
    }
}
