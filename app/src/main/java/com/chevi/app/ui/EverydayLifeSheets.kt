package com.chevi.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chevi.app.brain.LlmRequestContext
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.LlmProvider
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.phone.CapturedNotification
import com.chevi.app.phone.NotificationCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Pure-Kotlin helper for instant filler-word & fluency analysis (zero network needed).
 */
object SpeakingCoachAnalyzer {
    data class FluencyMetrics(
        val wordCount: Int,
        val fillerCount: Int,
        val fillerHits: Map<String, Int>,
        val clarityScore: Int,
        val tip: String,
    )

    private val FILLER_PHRASES = listOf("you know", "i mean", "kind of", "sort of")
    private val FILLER_WORDS = setOf("um", "uh", "erm", "like", "actually", "basically", "literally", "well")

    fun analyze(transcript: String): FluencyMetrics {
        val low = transcript.lowercase().replace(Regex("[^a-z\\s']"), " ").replace(Regex("\\s+"), " ").trim()
        if (low.isBlank()) {
            return FluencyMetrics(0, 0, emptyMap(), 0, "Tap Mic and speak 2–4 sentences naturally.")
        }
        val words = low.split(" ").filter { it.isNotBlank() }
        val hits = linkedMapOf<String, Int>()
        for (phrase in FILLER_PHRASES) {
            val regex = Regex("""\b${Regex.escape(phrase)}\b""")
            val count = regex.findAll(low).count()
            if (count > 0) hits[phrase] = count
        }
        for (w in words) {
            if (w in FILLER_WORDS) {
                hits[w] = (hits[w] ?: 0) + 1
            }
        }
        val fillerTotal = hits.values.sum()
        val ratio = if (words.isNotEmpty()) fillerTotal.toFloat() / words.size else 0f
        val lengthBonus = when {
            words.size in 18..90 -> 0
            words.size < 10 -> 18
            else -> 6
        }
        val score = (100 - (ratio * 260).toInt() - lengthBonus).coerceIn(25, 100)
        val tip = when {
            words.size < 10 -> "Try expanding with 1 concrete example (aim for 20–60 words)."
            fillerTotal == 0 -> "Super crisp delivery — zero filler words!"
            fillerTotal <= 2 -> "Good flow. Replace fillers with a calm 1-second pause."
            else -> "Pause silently instead of saying '${hits.entries.maxByOrNull { it.value }?.key}'."
        }
        return FluencyMetrics(words.size, fillerTotal, hits, score, tip)
    }

    val DAILY_SCENARIOS = listOf(
        "Self Intro (30 sec)" to "Introduce yourself naturally like you're meeting a hiring manager or new teammate.",
        "HR: Tell Me About Yourself" to "Share your background, 1 proud project/achievement, and why this role excites you.",
        "Team Standup Update" to "Explain what you finished yesterday, what you're doing today, and any blocker.",
        "Disagree Politely" to "Politely push back on a teammate's deadline or idea while proposing a better option.",
        "Explain Simply" to "Explain something you know well to a complete beginner in 3 simple sentences.",
        "Real-Life Small Talk" to "Start a friendly conversation with a colleague or stranger at a coffee shop or event.",
    )
}

/**
 * Pure-Kotlin builder turning unread notifications + open tasks into a crisp earbud catch-up briefing.
 */
object CatchUpSummaryBuilder {
    fun buildSpokenCatchUp(
        notifications: List<CapturedNotification>,
        openTaskTitles: List<String>,
    ): String {
        if (notifications.isEmpty() && openTaskTitles.isEmpty()) {
            return "You're all caught up! No unread messages or pending tasks right now."
        }
        return buildString {
            if (notifications.isNotEmpty()) {
                append("You have ${notifications.size} recent message")
                if (notifications.size > 1) append("s")
                append(". ")
                notifications.take(5).forEach { n ->
                    val who = n.sender.ifBlank { n.appLabel }
                    append("From $who on ${n.appLabel}: ${n.message.take(100)}. ")
                }
            }
            if (openTaskTitles.isNotEmpty()) {
                append("Pending reminders: ${openTaskTitles.take(4).joinToString(", ")}.")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sheet #2: Smart "What Did I Miss?" Catch-Up + Instant Reply
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatchUpSheet(
    onDismiss: () -> Unit,
    onReadInEarbuds: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val memDb = remember { FriendMemoryDb.get(ctx) }
    var notifications by remember {
        NotificationCache.initPersistence(ctx)
        mutableStateOf(NotificationCache.recent("all", limit = 10))
    }
    val tasks = remember { memDb.listTasks(includeCompleted = false, limit = 8) }
    val notifEnabled = remember { NotificationCache.isListenerEnabled(ctx) }
    var replyingKey by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LoomPalette.SheetObsidian,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WHAT DID I MISS?", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em, color = LoomPalette.Aqua)
                    Text("Smart Catch-Up", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
                }
                Button(
                    onClick = {
                        val text = CatchUpSummaryBuilder.buildSpokenCatchUp(notifications, tasks.map { it.title })
                        onReadInEarbuds(text)
                        Toast.makeText(ctx, "Reading catch-up in earbuds...", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Read All", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (!notifEnabled) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LoomPalette.Coral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LoomPalette.Coral.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Enable Notification Access in Settings so Loom can read WhatsApp & SMS updates for you.",
                        fontSize = 12.sp,
                        color = LoomPalette.Coral,
                        modifier = Modifier.padding(11.dp),
                    )
                }
            }

            if (notifications.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.04f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(18.dp))
                        Text("All quiet — no unread messages cached right now.", fontSize = 13.sp, color = LoomPalette.TextSecondary)
                    }
                }
            } else {
                Text("MESSAGES (${notifications.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldMuted)
                notifications.forEach { n ->
                    val canReply = n.replyAction != null && n.remoteInput != null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LoomPalette.CardMatte,
                        border = BorderStroke(1.dp, LoomPalette.Hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${n.sender.ifBlank { "Contact" }} · ${n.appLabel}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                                if (canReply) {
                                    Text(
                                        text = if (replyingKey == n.key) "Cancel" else "Reply",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomPalette.GoldBright,
                                        modifier = Modifier.clickable {
                                            replyingKey = if (replyingKey == n.key) null else n.key
                                            replyDraft = ""
                                        },
                                    )
                                }
                            }
                            Text(n.message, fontSize = 13.sp, color = LoomPalette.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            if (replyingKey == n.key) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = replyDraft,
                                        onValueChange = { replyDraft = it },
                                        placeholder = { Text("Type quick reply...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LoomPalette.Emerald,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                            focusedTextColor = LoomPalette.TextPrimary,
                                            unfocusedTextColor = LoomPalette.TextPrimary,
                                        ),
                                    )
                                    IconButton(
                                        onClick = {
                                            val ok = NotificationCache.sendQuickReply(ctx, n, replyDraft.trim())
                                            Toast.makeText(
                                                ctx,
                                                if (ok) "Sent reply to ${n.sender}!" else "Reply expired — open app directly.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            if (ok) {
                                                NotificationCache.clearReplyAction(n.key)
                                                notifications = NotificationCache.recent("all", limit = 10)
                                                replyingKey = null
                                                replyDraft = ""
                                            }
                                        },
                                        enabled = replyDraft.isNotBlank(),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = LoomPalette.Emerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (tasks.isNotEmpty()) {
                HorizontalDivider(color = LoomPalette.Hairline)
                Text("PENDING REMINDERS & TASKS (${tasks.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                tasks.forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(15.dp))
                        Text(t.title, fontSize = 13.sp, color = LoomPalette.TextPrimary, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Sheet #4: Everyday Spoken English & Confidence Coach
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeakingCoachSheet(
    preferredLanguage: String,
    onDismiss: () -> Unit,
    onReadAloud: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var scenarioIdx by remember { mutableStateOf(0) }
    var spokenText by remember { mutableStateOf("") }
    var coachingLoading by remember { mutableStateOf(false) }
    var improvedText by remember { mutableStateOf("") }
    var coachNote by remember { mutableStateOf("") }

    val scenario = SpeakingCoachAnalyzer.DAILY_SCENARIOS[scenarioIdx]
    val metrics = remember(spokenText) { SpeakingCoachAnalyzer.analyze(spokenText) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (text.isNotBlank()) {
                spokenText = if (spokenText.isBlank()) text else "${spokenText.trim()} $text"
                improvedText = ""
                coachNote = ""
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LoomPalette.SheetObsidian,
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
            Text("3-MIN DAILY FLUENCY", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em, color = LoomPalette.Emerald)
            Text("Speaking Confidence Coach", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SpeakingCoachAnalyzer.DAILY_SCENARIOS.forEachIndexed { idx, (label, _) ->
                    val sel = idx == scenarioIdx
                    Surface(
                        shape = CircleShape,
                        color = if (sel) LoomPalette.Emerald.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) LoomPalette.Emerald else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.clickable {
                            scenarioIdx = idx
                            improvedText = ""
                            coachNote = ""
                        },
                    ) {
                        Text(label, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) LoomPalette.Emerald else LoomPalette.TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LoomPalette.CardElevated,
                border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PROMPT", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                    Text(scenario.second, fontSize = 13.5.sp, color = LoomPalette.TextPrimary, lineHeight = 19.sp)
                }
            }

            OutlinedTextField(
                value = spokenText,
                onValueChange = { spokenText = it },
                placeholder = { Text("Tap Mic to speak, or type what you would say...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.Emerald,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = LoomPalette.TextPrimary,
                    unfocusedTextColor = LoomPalette.TextPrimary,
                ),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, scenario.first)
                        }
                        runCatching { speechLauncher.launch(intent) }.onFailure {
                            Toast.makeText(ctx, "Voice input unavailable on this device.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Speak", color = LoomPalette.Aqua, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        coachingLoading = true
                        scope.launch {
                            val prompt = buildString {
                                append("Coach this spoken English answer for '${scenario.first}'.\n")
                                append("User said: \"$spokenText\"\n")
                                append("Explain tips warmly in ${if (preferredLanguage == "auto") "English or Tenglish" else preferredLanguage}. ")
                                append("Return ONLY valid JSON: {\"improved\":\"natural confident 2-3 sentence English rewrite\",\"tip\":\"1 short actionable tip on grammar, tone, or clarity\"}")
                            }
                            val (improved, tip) = withContext(Dispatchers.IO) {
                                callCoachingLlm(ctx, prompt)
                            }
                            improvedText = improved
                            coachNote = tip
                            coachingLoading = false
                        }
                    },
                    enabled = spokenText.trim().length >= 8 && !coachingLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Emerald, contentColor = LoomPalette.AbyssalBg),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    if (coachingLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.AbyssalBg, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Coach Me", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (metrics.wordCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.04f),
                    border = BorderStroke(1.dp, LoomPalette.Hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CLARITY SCORE: ${metrics.clarityScore}%", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (metrics.clarityScore >= 75) LoomPalette.Emerald else LoomPalette.GoldBright)
                            Text("${metrics.wordCount} words · ${metrics.fillerCount} fillers", fontSize = 11.sp, color = LoomPalette.TextSecondary)
                        }
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { (metrics.clarityScore / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = if (metrics.clarityScore >= 75) LoomPalette.Emerald else LoomPalette.GoldBright,
                            trackColor = Color.White.copy(alpha = 0.08f),
                        )
                        if (metrics.fillerHits.isNotEmpty()) {
                            Text(
                                "Fillers spotted: ${metrics.fillerHits.entries.joinToString(", ") { "${it.key} (${it.value}×)" }}",
                                fontSize = 11.5.sp,
                                color = LoomPalette.Coral,
                            )
                        }
                        Text(metrics.tip, fontSize = 12.sp, color = LoomPalette.TextPrimary)
                    }
                }
            }

            if (improvedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LoomPalette.Emerald.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("MORE CONFIDENT VERSION", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable {
                                        FriendMemoryDb.get(ctx).rememberFact("english", "Coach: ${scenario.first}", improvedText)
                                        Toast.makeText(ctx, "Saved to Memory Vault", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(14.dp))
                                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { onReadAloud(improvedText) },
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(14.dp))
                                    Text("Hear It", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                                }
                            }
                        }
                        Text(improvedText, fontSize = 13.5.sp, color = LoomPalette.TextPrimary, lineHeight = 20.sp)
                        if (coachNote.isNotBlank()) {
                            Text("Tip: $coachNote", fontSize = 12.sp, color = LoomPalette.GoldBright)
                        }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

private suspend fun callCoachingLlm(ctx: Context, prompt: String): Pair<String, String> {
    val settings = SettingsStore.get(ctx).current()
    val usage = UsageTracker.get(ctx).usage.value
    val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
    val sb = StringBuilder()
    var err: String? = null
    runCatching {
        RoutingLlmClient().streamTurn(
            messages = JSONArray().put(JSONObject().put("role", "user").put("content", prompt)),
            systemPrompt = "You are a warm, practical spoken English & confidence coach. Output ONLY valid JSON.",
            tools = JSONArray(),
            settings = settings,
            requestContext = reqCtx,
        ).collect { ev ->
            when (ev) {
                is LlmStreamEvent.TextDelta -> sb.append(ev.text)
                is LlmStreamEvent.Error -> err = ev.message
                else -> Unit
            }
        }
    }.onFailure { err = it.message }
    val raw = LearnAnythingParser.stripJsonFence(sb.toString())
    return runCatching {
        val o = JSONObject(raw)
        o.optString("improved", "").trim() to o.optString("tip", "").trim()
    }.getOrElse {
        "" to (err ?: "Check internet / API key in Settings to get AI rewrite.")
    }
}

// ---------------------------------------------------------------------------
// Sheet #5: Snap Anything -> Explain Simply (Read Aloud in Earbuds)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapExplainSheet(
    preferredLanguage: String,
    initialSharedText: String? = null,
    initialSharedImageUri: android.net.Uri? = null,
    onDismiss: () -> Unit,
    onReadInEarbuds: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var questionHint by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var explanation by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var sharedText by remember(initialSharedText) { mutableStateOf(initialSharedText?.trim().orEmpty()) }

    fun explainBitmap(bmp: Bitmap) {
        loading = true
        explanation = ""
        errorMsg = ""
        scope.launch {
            val lang = if (preferredLanguage.isBlank() || preferredLanguage == "auto") "simple English" else preferredLanguage
            val (res, err) = withContext(Dispatchers.IO) {
                callSnapExplainVision(ctx, bmp, lang, questionHint)
            }
            loading = false
            if (res.isNotBlank()) explanation = res else errorMsg = err.orEmpty()
        }
    }

    fun explainSharedTextContent(text: String) {
        if (text.isBlank()) return
        loading = true
        explanation = ""
        errorMsg = ""
        scope.launch {
            val lang = if (preferredLanguage.isBlank() || preferredLanguage == "auto") "simple English" else preferredLanguage
            val (res, err) = withContext(Dispatchers.IO) {
                callTextExplainLlm(ctx, text, lang, questionHint)
            }
            loading = false
            if (res.isNotBlank()) explanation = res else errorMsg = err.orEmpty()
        }
    }

    LaunchedEffect(initialSharedImageUri) {
        val uri = initialSharedImageUri ?: return@LaunchedEffect
        val bmp = withContext(Dispatchers.IO) {
            runCatching { ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
        if (bmp != null) explainBitmap(bmp) else errorMsg = "Couldn't open shared image."
    }

    LaunchedEffect(initialSharedText) {
        val txt = initialSharedText?.trim().orEmpty()
        if (txt.isNotBlank() && initialSharedImageUri == null) {
            explainSharedTextContent(txt)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) explainBitmap(bmp)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null) explainBitmap(bmp) else errorMsg = "Couldn't open that image."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LoomPalette.SheetObsidian,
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
            Text("EVERYDAY VISUAL HELPER", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em, color = LoomPalette.GoldBright)
            Text("Snap Anything → Explain", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)
            Text("Bills, medical reports, circulars, error screenshots, or product labels — explained simply and read in your earbuds.", fontSize = 12.5.sp, color = LoomPalette.TextSecondary)

            OutlinedTextField(
                value = questionHint,
                onValueChange = { questionHint = it },
                placeholder = { Text("Optional question (e.g. 'is anything urgent?')") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.GoldBright,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = LoomPalette.TextPrimary,
                    unfocusedTextColor = LoomPalette.TextPrimary,
                ),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.GoldBright, contentColor = LoomPalette.AbyssalBg),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Photo", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    enabled = !loading,
                    border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", color = LoomPalette.Aqua, fontWeight = FontWeight.Bold)
                }
            }

            if (sharedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.04f),
                    border = BorderStroke(1.dp, LoomPalette.Aqua.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SHARED TO LOOM", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                        Text(sharedText.take(260), fontSize = 12.sp, color = LoomPalette.TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (loading) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = LoomPalette.GoldBright, modifier = Modifier.size(18.dp))
                    Text("Reading & simplifying...", fontSize = 13.sp, color = LoomPalette.GoldBright)
                }
            }
            if (errorMsg.isNotBlank()) {
                Text(errorMsg, fontSize = 12.sp, color = LoomPalette.Coral)
            }
            if (explanation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LoomPalette.CardElevated,
                    border = BorderStroke(1.dp, LoomPalette.Emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PLAIN SUMMARY", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable {
                                        val label = questionHint.trim().ifBlank { "Snap Summary" }
                                        FriendMemoryDb.get(ctx).rememberFact("snap", label, explanation.take(400))
                                        Toast.makeText(ctx, "Saved to Memory Vault", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = LoomPalette.Aqua, modifier = Modifier.size(14.dp))
                                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { onReadInEarbuds(explanation) },
                                ) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(14.dp))
                                    Text("Read in Buds", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.GoldBright)
                                }
                            }
                        }
                        Text(explanation, fontSize = 13.5.sp, color = LoomPalette.TextPrimary, lineHeight = 20.sp)
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

private suspend fun callTextExplainLlm(
    ctx: Context,
    text: String,
    language: String,
    questionHint: String,
): Pair<String, String?> {
    val settings = SettingsStore.get(ctx).current()
    val usage = UsageTracker.get(ctx).usage.value
    val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
    val prompt = buildString {
        append("Summarize and explain this shared text clearly in super-simple $language for listening in earbuds. ")
        append("Start with a 1-sentence takeaway, then 2-4 crisp bullet points and any action/deadline.\n")
        if (questionHint.isNotBlank()) append("User question: $questionHint\n")
        append("\nText:\n${text.take(4000)}")
    }
    val sb = StringBuilder()
    var err: String? = null
    runCatching {
        RoutingLlmClient().streamTurn(
            messages = JSONArray().put(JSONObject().put("role", "user").put("content", prompt)),
            systemPrompt = "You are Loom, a helpful everyday voice companion. Keep explanations clear, warm, and jargon-free.",
            tools = JSONArray(),
            settings = settings,
            requestContext = reqCtx,
        ).collect { ev ->
            when (ev) {
                is LlmStreamEvent.TextDelta -> sb.append(ev.text)
                is LlmStreamEvent.Error -> err = ev.message
                else -> Unit
            }
        }
    }.onFailure { err = it.message }
    val out = sb.toString().trim()
    return if (out.isNotBlank()) out to null else "" to (err ?: "Check internet / API key in Settings.")
}

private fun callSnapExplainVision(
    ctx: Context,
    bitmap: Bitmap,
    language: String,
    questionHint: String,
): Pair<String, String?> {
    val settings = SettingsStore.get(ctx).current()
    if (settings.provider != LlmProvider.GEMINI_DIRECT || settings.debugApiKey.isBlank()) {
        return "" to "Snap & Explain needs a Gemini Direct API key in Settings."
    }
    val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
    val jpegBytes = ByteArrayOutputStream().use { bos ->
        val maxSide = 1280
        val scaled = if (maxOf(bitmap.width, bitmap.height) > maxSide) {
            val r = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * r).toInt().coerceAtLeast(1), (bitmap.height * r).toInt().coerceAtLeast(1), true)
        } else bitmap
        scaled.compress(Bitmap.CompressFormat.JPEG, 84, bos)
        bos.toByteArray()
    }
    val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    val prompt = buildString {
        append("Explain this image in super-simple, clear $language for an everyday person (no jargon). ")
        append("Start with a 1-sentence main takeaway, then 3-4 short bullet points and any action/amount/deadline to know. ")
        if (questionHint.isNotBlank()) append("User question: $questionHint")
    }
    val body = JSONObject().put(
        "contents",
        JSONArray().put(
            JSONObject().put("role", "user").put(
                "parts",
                JSONArray()
                    .put(JSONObject().put("text", prompt))
                    .put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", b64))),
            ),
        ),
    ).toString()

    val candidates = listOf(settings.modelName.takeIf { it.startsWith("gemini") } ?: "gemini-2.5-flash", "gemini-2.5-flash", "gemini-2.0-flash").distinct()
    var lastErr = "Could not analyze image — try brighter lighting."
    for (model in candidates) {
        var conn: HttpURLConnection? = null
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(model, "UTF-8")}:generateContent"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 28_000
                setRequestProperty("content-type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val text = JSONObject(raw)
                    .optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                    ?.let { parts -> (0 until parts.length()).joinToString("\n") { parts.optJSONObject(it)?.optString("text").orEmpty() } }
                    .orEmpty().trim()
                if (text.isNotBlank()) return text to null
            } else {
                lastErr = "Vision HTTP ${conn.responseCode} — check API key."
            }
        } catch (e: Exception) {
            lastErr = e.message ?: "Network error"
            CheviLogger.w("SnapExplain", "Vision failed on $model", e)
        } finally {
            conn?.disconnect()
        }
    }
    return "" to lastErr
}

// ---------------------------------------------------------------------------
// Sheet #6: Quick Life Notes / Memory Vault + Recent Actions Log
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryVaultSheet(
    recentActions: List<String>,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val memDb = remember { FriendMemoryDb.get(ctx) }
    var query by remember { mutableStateOf("") }
    var newKey by remember { mutableStateOf("") }
    var newVal by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var editingCategory by remember { mutableStateOf("note") }
    var facts by remember { mutableStateOf(memDb.searchFacts("", limit = 40)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LoomPalette.SheetObsidian,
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
            Text("PERSONAL VAULT & TRANSPARENCY", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em, color = LoomPalette.Aqua)
            Text("Memory Vault", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoomPalette.TextPrimary)

            // Quick Add Note
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LoomPalette.CardMatte,
                border = BorderStroke(1.dp, LoomPalette.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (editingId != null) "EDIT SAVED NOTE" else "SAVE A QUICK NOTE",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (editingId != null) LoomPalette.GoldBright else LoomPalette.GoldMuted,
                        )
                        if (editingId != null) {
                            Text(
                                "Cancel",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoomPalette.TextSecondary,
                                modifier = Modifier.clickable {
                                    editingId = null
                                    editingCategory = "note"
                                    newKey = ""
                                    newVal = ""
                                },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        placeholder = { Text("Label (e.g. Bike Parked, Wi-Fi, Rent Due)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LoomPalette.Aqua,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                            focusedTextColor = LoomPalette.TextPrimary,
                            unfocusedTextColor = LoomPalette.TextPrimary,
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newVal,
                            onValueChange = { newVal = it },
                            placeholder = { Text("Value (e.g. B2 Pillar 4)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoomPalette.Aqua,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                                focusedTextColor = LoomPalette.TextPrimary,
                                unfocusedTextColor = LoomPalette.TextPrimary,
                            ),
                        )
                        Button(
                            onClick = {
                                if (newKey.isNotBlank() && newVal.isNotBlank()) {
                                    val prevId = editingId
                                    if (prevId != null) memDb.deleteFactById(prevId)
                                    memDb.rememberFact(editingCategory, newKey.trim(), newVal.trim())
                                    facts = memDb.searchFacts(query, limit = 40)
                                    newKey = ""
                                    newVal = ""
                                    editingId = null
                                    editingCategory = "note"
                                    Toast.makeText(ctx, if (prevId != null) "Updated in Vault" else "Saved to Memory Vault", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = newKey.isNotBlank() && newVal.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = LoomPalette.Aqua, contentColor = LoomPalette.AbyssalBg),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(if (editingId != null) Icons.Rounded.Check else Icons.Rounded.Add, contentDescription = "Save", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    facts = memDb.searchFacts(it, limit = 40)
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LoomPalette.TextSecondary, modifier = Modifier.size(18.dp)) },
                placeholder = { Text("Search saved notes & facts...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoomPalette.GoldBright,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = LoomPalette.TextPrimary,
                    unfocusedTextColor = LoomPalette.TextPrimary,
                ),
            )

            if (facts.isEmpty()) {
                Text("No saved memories yet. Say 'Remember my bike is parked at B2' or add above!", fontSize = 12.5.sp, color = LoomPalette.TextSecondary)
            } else {
                facts.forEach { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = LoomPalette.GoldBright, modifier = Modifier.size(15.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.key.replace('_', ' ').replaceFirstChar { it.uppercase() }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Aqua)
                            Text(f.value, fontSize = 13.sp, color = LoomPalette.TextPrimary)
                        }
                        IconButton(
                            onClick = {
                                editingId = f.id
                                editingCategory = f.category
                                newKey = f.key.replace('_', ' ')
                                newVal = f.value
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = LoomPalette.Aqua, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                if (editingId == f.id) {
                                    editingId = null
                                    newKey = ""
                                    newVal = ""
                                }
                                memDb.deleteFactById(f.id)
                                facts = memDb.searchFacts(query, limit = 40)
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = LoomPalette.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (recentActions.isNotEmpty()) {
                HorizontalDivider(color = LoomPalette.Hairline)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = LoomPalette.Emerald, modifier = Modifier.size(15.dp))
                    Text("RECENT ACTIONS LOG", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                }
                recentActions.take(10).forEach { act ->
                    Text("• $act", fontSize = 12.sp, color = LoomPalette.TextSecondary)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}
