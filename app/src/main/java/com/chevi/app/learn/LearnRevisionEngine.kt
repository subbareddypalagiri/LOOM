package com.chevi.app.learn

import android.content.Context
import android.content.SharedPreferences
import com.chevi.app.brain.LlmRequestContext
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RevisionCard(
    val id: String,
    val courseTitle: String,
    val chapterNumber: Int,
    val topicTitle: String,
    val prompt: String,
    val answer: String,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextDueMs: Long = 0L,
    val lastResult: String = "",
)

data class ChapterCheatSheet(
    val courseTitle: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val oneLineSummary: String,
    val coreRules: List<String>,
    val formulasOrSyntax: List<String>,
    val traps: List<String>,
    val rapidQa: List<Pair<String, String>>,
    val source: String = "ai",
)

data class StudyPlanConfig(
    val courseTitle: String = "",
    val targetDays: Int = 30,
    val dailyMinutes: Int = 45,
    val startDateEpochMs: Long = 0L,
    val streakDays: Int = 0,
    val lastStudyDayKey: String = "",
    val completedTodayMinutes: Int = 0,
) {
    val daysRemaining: Int
        get() {
            if (startDateEpochMs <= 0L) return targetDays
            val elapsed = ((System.currentTimeMillis() - startDateEpochMs) / 86_400_000L).toInt().coerceAtLeast(0)
            return (targetDays - elapsed).coerceAtLeast(0)
        }
}

data class DailyPlanSlot(
    val dayLabel: String,
    val chapterNumber: Int,
    val subIndex: Int,
    val title: String,
    val minutes: Int,
    val completed: Boolean,
)

data class RevisionHubState(
    val cards: List<RevisionCard> = emptyList(),
    val studyPlan: StudyPlanConfig = StudyPlanConfig(),
    val activeCheatSheet: ChapterCheatSheet? = null,
    val isGeneratingCheatSheet: Boolean = false,
) {
    fun dueCards(nowMs: Long = System.currentTimeMillis()): List<RevisionCard> =
        cards.filter { it.nextDueMs <= nowMs }.sortedBy { it.nextDueMs }
}

/**
 * Pure SM-2 spaced repetition scheduler & study-plan builder (100% unit-testable).
 */
object SpacedRepetitionMath {
    fun scheduleNext(card: RevisionCard, rememberedWell: Boolean, nowMs: Long = System.currentTimeMillis()): RevisionCard {
        val nextReps = if (rememberedWell) card.repetitions + 1 else 0
        val nextInterval = when {
            !rememberedWell -> 1
            nextReps == 1 -> 1
            nextReps == 2 -> 3
            nextReps == 3 -> 7
            nextReps == 4 -> 14
            else -> (card.intervalDays * 2).coerceAtMost(60)
        }
        return card.copy(
            repetitions = nextReps,
            intervalDays = nextInterval,
            nextDueMs = nowMs + nextInterval * 86_400_000L,
            lastResult = if (rememberedWell) "got_it" else "review_again",
        )
    }

    fun buildDailyPlan(
        courseTitle: String,
        chapters: List<LearnChapter>,
        completedKeys: Set<String>,
        dailyMinutes: Int,
        maxItems: Int = 12,
    ): List<DailyPlanSlot> {
        if (chapters.isEmpty()) return emptyList()
        val budget = dailyMinutes.coerceIn(15, 240)
        val pending = mutableListOf<Triple<Int, DeepLearnSubModule, Int>>()
        for (ch in chapters) {
            val subs = MasterDeepLearnCatalog.buildSubModules(courseTitle, ch, completedKeys)
            subs.filterNot { it.completed }.forEach { sub ->
                pending += Triple(ch.number, sub, sub.estimatedMinutes)
            }
        }
        if (pending.isEmpty()) return emptyList()

        val result = mutableListOf<DailyPlanSlot>()
        var day = 1
        var usedToday = 0
        for ((chNum, sub, mins) in pending) {
            if (result.size >= maxItems) break
            if (usedToday > 0 && usedToday + mins > budget) {
                day++
                usedToday = 0
            }
            val label = if (day == 1) "Today" else if (day == 2) "Tomorrow" else "Day $day"
            val clean = sub.title.replace(Regex("^\\d+(?:\\.\\d+)?\\.?\\s*"), "").trim()
            result += DailyPlanSlot(
                dayLabel = label,
                chapterNumber = chNum,
                subIndex = sub.index,
                title = "${chNum}.${sub.index + 1} $clean",
                minutes = mins,
                completed = false,
            )
            usedToday += mins
        }
        return result
    }

    fun parseCheatSheetJson(rawJson: String, courseTitle: String, chapterNumber: Int, chapterTitle: String): ChapterCheatSheet? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            val summary = obj.optString("one_line_summary", obj.optString("summary", "")).trim()
            fun strList(key: String): List<String> {
                val arr = obj.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            }
            val qaArr = obj.optJSONArray("rapid_qa") ?: JSONArray()
            val qas = (0 until qaArr.length()).mapNotNull { i ->
                val o = qaArr.optJSONObject(i) ?: return@mapNotNull null
                val q = o.optString("q", o.optString("question", "")).trim()
                val a = o.optString("a", o.optString("answer", "")).trim()
                if (q.isBlank() || a.isBlank()) null else q to a
            }
            if (summary.isBlank() && strList("core_rules").isEmpty()) return@runCatching null
            ChapterCheatSheet(
                courseTitle = courseTitle,
                chapterNumber = chapterNumber,
                chapterTitle = chapterTitle,
                oneLineSummary = summary.ifBlank { "Quick revision guide for $chapterTitle." },
                coreRules = strList("core_rules"),
                formulasOrSyntax = strList("formulas_or_syntax"),
                traps = strList("traps"),
                rapidQa = qas,
                source = "ai",
            )
        }.getOrNull()
    }
}

class LearnRevisionStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("loom_learn_revision", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<RevisionHubState> = _state.asStateFlow()

    fun addWeakCard(
        courseTitle: String,
        chapterNumber: Int,
        topicTitle: String,
        prompt: String,
        answer: String,
    ) {
        val cleanPrompt = prompt.trim()
        val cleanAnswer = answer.trim()
        if (cleanPrompt.isBlank() || cleanAnswer.isBlank()) return
        val id = "${courseTitle.lowercase()}|$chapterNumber|${cleanPrompt.hashCode()}"
        val now = System.currentTimeMillis()
        val current = _state.value
        val existingIdx = current.cards.indexOfFirst { it.id == id }
        val updated = if (existingIdx >= 0) {
            current.cards.mapIndexed { idx, c ->
                if (idx == existingIdx) c.copy(nextDueMs = now, repetitions = 0, intervalDays = 1, lastResult = "needs_review")
                else c
            }
        } else {
            listOf(
                RevisionCard(
                    id = id,
                    courseTitle = courseTitle.ifBlank { "Study" },
                    chapterNumber = chapterNumber,
                    topicTitle = topicTitle.ifBlank { "Ch $chapterNumber" },
                    prompt = cleanPrompt,
                    answer = cleanAnswer,
                    intervalDays = 1,
                    repetitions = 0,
                    nextDueMs = now,
                ),
            ) + current.cards
        }.take(120)
        saveAndEmit(current.copy(cards = updated))
    }

    fun reviewCard(cardId: String, rememberedWell: Boolean) {
        val cur = _state.value
        val updated = cur.cards.map { c ->
            if (c.id == cardId) SpacedRepetitionMath.scheduleNext(c, rememberedWell) else c
        }
        saveAndEmit(cur.copy(cards = updated))
        recordStudyActivity(minutes = 3)
    }

    fun deleteCard(cardId: String) {
        val cur = _state.value
        saveAndEmit(cur.copy(cards = cur.cards.filterNot { it.id == cardId }))
    }

    fun configureStudyPlan(courseTitle: String, targetDays: Int, dailyMinutes: Int) {
        val cur = _state.value
        val nextPlan = cur.studyPlan.copy(
            courseTitle = courseTitle.ifBlank { cur.studyPlan.courseTitle },
            targetDays = targetDays.coerceIn(3, 180),
            dailyMinutes = dailyMinutes.coerceIn(15, 240),
            startDateEpochMs = System.currentTimeMillis(),
        )
        saveAndEmit(cur.copy(studyPlan = nextPlan))
    }

    fun recordStudyActivity(minutes: Int = 5) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cur = _state.value
        val plan = cur.studyPlan
        val nextStreak = when {
            plan.lastStudyDayKey == today -> plan.streakDays.coerceAtLeast(1)
            isYesterday(plan.lastStudyDayKey) -> plan.streakDays + 1
            else -> 1
        }
        val nextMins = if (plan.lastStudyDayKey == today) plan.completedTodayMinutes + minutes else minutes
        saveAndEmit(
            cur.copy(
                studyPlan = plan.copy(
                    streakDays = nextStreak,
                    lastStudyDayKey = today,
                    completedTodayMinutes = nextMins,
                ),
            ),
        )
    }

    private fun isYesterday(dayKey: String): Boolean {
        if (dayKey.isBlank()) return false
        val yest = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - 86_400_000L))
        return dayKey == yest
    }

    fun generateCheatSheetAsync(
        courseTitle: String,
        chapterNumber: Int,
        chapterTitle: String,
        keyTopics: String,
        language: String,
    ) {
        val cur = _state.value
        _state.value = cur.copy(isGeneratingCheatSheet = true)
        scope.launch {
            val prompt = buildString {
                append("Create a crisp ONE-PAGE exam cheat sheet for '$chapterTitle' (Chapter $chapterNumber) of '$courseTitle' in '$language' (keep code/terms English).\n")
                if (keyTopics.isNotBlank()) append("Topics: $keyTopics\n")
                append("Return ONLY valid JSON object (no markdown fences):\n")
                append("{\"one_line_summary\":\"...\",\"core_rules\":[\"5-7 crisp rules\"],\"formulas_or_syntax\":[\"4-6 exact syntax/formulas\"],\"traps\":[\"3-4 exam traps\"],\"rapid_qa\":[{\"q\":\"...\",\"a\":\"...\"}]}")
            }
            val parsed = runCatching {
                val raw = callLlm("You write ultra-crisp 1-page exam revision cheat sheets. Return ONLY valid JSON.", prompt)
                SpacedRepetitionMath.parseCheatSheetJson(raw, courseTitle, chapterNumber, chapterTitle)
            }.getOrNull()

            val sheet = parsed ?: ChapterCheatSheet(
                courseTitle = courseTitle,
                chapterNumber = chapterNumber,
                chapterTitle = chapterTitle,
                oneLineSummary = "Core exam revision summary for Chapter $chapterNumber: $chapterTitle.",
                coreRules = keyTopics.split(Regex("[,·;]")).map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf(chapterTitle) },
                formulasOrSyntax = listOf("Trace input -> state updates -> output step-by-step."),
                traps = listOf("Check boundary cases (null, empty, 0, max size) before concluding."),
                rapidQa = listOf("What is the core purpose of $chapterTitle?" to "Master its mechanics, syntax/rules, and common edge cases."),
                source = "offline",
            )
            _state.value = _state.value.copy(activeCheatSheet = sheet, isGeneratingCheatSheet = false)
        }
    }

    fun clearCheatSheet() {
        _state.value = _state.value.copy(activeCheatSheet = null)
    }

    private suspend fun callLlm(systemPrompt: String, userPrompt: String): String {
        val settings = SettingsStore.get(appContext).current()
        val usage = UsageTracker.get(appContext).usage.value
        val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
        val messages = JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt))
        val sb = StringBuilder()
        RoutingLlmClient().streamTurn(messages, systemPrompt, JSONArray(), settings, reqCtx).collect { ev ->
            if (ev is LlmStreamEvent.TextDelta) sb.append(ev.text)
        }
        return sb.toString()
    }

    private fun saveAndEmit(next: RevisionHubState) {
        _state.value = next
        val root = JSONObject()
        val arr = JSONArray()
        next.cards.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("courseTitle", c.courseTitle)
                    .put("chapterNumber", c.chapterNumber)
                    .put("topicTitle", c.topicTitle)
                    .put("prompt", c.prompt)
                    .put("answer", c.answer)
                    .put("intervalDays", c.intervalDays)
                    .put("repetitions", c.repetitions)
                    .put("nextDueMs", c.nextDueMs)
                    .put("lastResult", c.lastResult),
            )
        }
        root.put("cards", arr)
        root.put(
            "studyPlan",
            JSONObject()
                .put("courseTitle", next.studyPlan.courseTitle)
                .put("targetDays", next.studyPlan.targetDays)
                .put("dailyMinutes", next.studyPlan.dailyMinutes)
                .put("startDateEpochMs", next.studyPlan.startDateEpochMs)
                .put("streakDays", next.studyPlan.streakDays)
                .put("lastStudyDayKey", next.studyPlan.lastStudyDayKey)
                .put("completedTodayMinutes", next.studyPlan.completedTodayMinutes),
        )
        prefs.edit().putString(KEY_REV_JSON, root.toString()).apply()
    }

    private fun load(): RevisionHubState {
        val raw = prefs.getString(KEY_REV_JSON, null) ?: return RevisionHubState()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("cards") ?: JSONArray()
            val cards = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                RevisionCard(
                    id = o.optString("id"),
                    courseTitle = o.optString("courseTitle"),
                    chapterNumber = o.optInt("chapterNumber", 1),
                    topicTitle = o.optString("topicTitle"),
                    prompt = o.optString("prompt"),
                    answer = o.optString("answer"),
                    intervalDays = o.optInt("intervalDays", 1),
                    repetitions = o.optInt("repetitions", 0),
                    nextDueMs = o.optLong("nextDueMs", 0L),
                    lastResult = o.optString("lastResult"),
                )
            }
            val pObj = root.optJSONObject("studyPlan")
            val plan = if (pObj != null) {
                StudyPlanConfig(
                    courseTitle = pObj.optString("courseTitle"),
                    targetDays = pObj.optInt("targetDays", 30),
                    dailyMinutes = pObj.optInt("dailyMinutes", 45),
                    startDateEpochMs = pObj.optLong("startDateEpochMs", 0L),
                    streakDays = pObj.optInt("streakDays", 0),
                    lastStudyDayKey = pObj.optString("lastStudyDayKey"),
                    completedTodayMinutes = pObj.optInt("completedTodayMinutes", 0),
                )
            } else StudyPlanConfig()
            RevisionHubState(cards = cards, studyPlan = plan)
        }.getOrDefault(RevisionHubState())
    }

    companion object {
        private const val KEY_REV_JSON = "learn_revision_v1"

        @Volatile
        private var instance: LearnRevisionStore? = null

        fun get(context: Context): LearnRevisionStore =
            instance ?: synchronized(this) {
                instance ?: LearnRevisionStore(context).also { instance = it }
            }
    }
}
