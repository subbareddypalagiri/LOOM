package com.chevi.app.learn

import android.content.Context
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

data class PracticeChallenge(
    val title: String,
    val type: String, // "BUG_FIX", "PREDICT_OUTPUT", "DESIGN_TRACE"
    val prompt: String,
    val starterCode: String,
    val hints: List<String>,
    val expectedOutputOrFix: String,
    val solutionExplanation: String,
)

data class PracticeEvaluation(
    val passed: Boolean,
    val scoreOutOf10: Int,
    val feedback: String,
)

data class InterviewTurn(
    val question: String,
    val topicTag: String,
    val userAnswer: String = "",
    val scoreOutOf10: Int? = null,
    val nailed: String = "",
    val missing: String = "",
    val idealAnswer: String = "",
)

data class PracticeAndInterviewState(
    val isGeneratingChallenge: Boolean = false,
    val activeChallenge: PracticeChallenge? = null,
    val revealedHints: Int = 0,
    val showSolution: Boolean = false,
    val isGradingChallenge: Boolean = false,
    val challengeEval: PracticeEvaluation? = null,
    val challengeError: String = "",
    val interviewActive: Boolean = false,
    val interviewRole: String = "Java Backend & Core CS",
    val interviewTurns: List<InterviewTurn> = emptyList(),
    val isInterviewThinking: Boolean = false,
)

object PracticeInterviewParsers {
    fun parseChallengeJson(rawJson: String, fallbackTitle: String): PracticeChallenge? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val o = JSONObject(trimmed)
            val prompt = o.optString("prompt", "").trim()
            if (prompt.isBlank()) return@runCatching null
            val hArr = o.optJSONArray("hints") ?: JSONArray()
            val hints = (0 until hArr.length()).mapNotNull { hArr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            PracticeChallenge(
                title = o.optString("title", fallbackTitle).trim().ifBlank { fallbackTitle },
                type = o.optString("type", "PREDICT_OUTPUT").trim(),
                prompt = prompt,
                starterCode = o.optString("starter_code", o.optString("code", "")).trim(),
                hints = hints.ifEmpty { listOf("Trace initial variable values carefully.", "Check edge conditions line by line.") },
                expectedOutputOrFix = o.optString("expected_answer", o.optString("solution", "")).trim(),
                solutionExplanation = o.optString("explanation", "").trim(),
            )
        }.getOrNull()
    }

    fun parseEvaluationJson(rawJson: String): PracticeEvaluation? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val o = JSONObject(trimmed)
            val score = o.optInt("score", 5).coerceIn(0, 10)
            PracticeEvaluation(
                passed = o.optBoolean("passed", score >= 7),
                scoreOutOf10 = score,
                feedback = o.optString("feedback", "Review the expected trace carefully.").trim(),
            )
        }.getOrNull()
    }

    fun parseInterviewQuestion(rawJson: String, defaultTopic: String): InterviewTurn? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val o = JSONObject(trimmed)
            val q = o.optString("question", "").trim()
            if (q.isBlank()) return@runCatching null
            InterviewTurn(
                question = q,
                topicTag = o.optString("topic", defaultTopic).trim().ifBlank { defaultTopic },
            )
        }.getOrNull()
    }

    fun parseInterviewFeedback(rawJson: String): Triple<Int, Triple<String, String, String>, String?>? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val o = JSONObject(trimmed)
            val score = o.optInt("score", 6).coerceIn(0, 10)
            val nailed = o.optString("nailed", "Good attempt.").trim()
            val missing = o.optString("missing", "").trim()
            val ideal = o.optString("ideal_answer", "").trim()
            val followUp = o.optString("next_question", "").trim().takeIf { it.isNotBlank() }
            Triple(score, Triple(nailed, missing, ideal), followUp)
        }.getOrNull()
    }
}

class LearnCoachEngine private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(PracticeAndInterviewState())
    val state: StateFlow<PracticeAndInterviewState> = _state.asStateFlow()

    fun generateChallenge(courseTitle: String, topicTitle: String, language: String) {
        _state.value = _state.value.copy(
            isGeneratingChallenge = true,
            activeChallenge = null,
            revealedHints = 0,
            showSolution = false,
            challengeEval = null,
        )
        scope.launch {
            val prompt = buildString {
                append("Create ONE hands-on coding/dry-run/bug-fix practice challenge on '$topicTitle' in '$courseTitle' (explanations in $language, code in English).\n")
                append("Return ONLY valid JSON object (no markdown fences):\n")
                append("{\"title\":\"...\",\"type\":\"BUG_FIX or PREDICT_OUTPUT\",\"prompt\":\"clear problem statement\",\"starter_code\":\"short 6-12 line snippet with a subtle bug or output to predict\",\"hints\":[\"gentle hint 1\",\"stronger hint 2\"],\"expected_answer\":\"exact output or fixed line(s)\",\"explanation\":\"step-by-step expert explanation\"}")
            }
            val parsed = runCatching {
                val raw = callLlm("You design placement-grade dry-run & debugging labs. Return ONLY valid JSON.", prompt)
                PracticeInterviewParsers.parseChallengeJson(raw, topicTitle)
            }.getOrNull()

            val fallback = PracticeChallenge(
                title = "Trace Lab: $topicTitle",
                type = "PREDICT_OUTPUT",
                prompt = "Explain step-by-step what happens with a normal input AND one edge case (null/empty/0) in '$topicTitle'.",
                starterCode = "// Write or trace your solution for:\n// $courseTitle — $topicTitle",
                hints = listOf(
                    "Start by listing input state before step 1.",
                    "Trace the boundary condition right before the final output.",
                ),
                expectedOutputOrFix = "Clear trace showing initial state -> transitions -> edge-case check -> final output.",
                solutionExplanation = "Strong engineers always verify both the happy path and boundary cases.",
            )
            _state.value = _state.value.copy(
                isGeneratingChallenge = false,
                activeChallenge = parsed ?: fallback,
            )
        }
    }

    fun revealNextHint() {
        val ch = _state.value.activeChallenge ?: return
        _state.value = _state.value.copy(
            revealedHints = (_state.value.revealedHints + 1).coerceAtMost(ch.hints.size),
        )
    }

    fun toggleSolution() {
        _state.value = _state.value.copy(showSolution = !_state.value.showSolution)
    }

    fun gradeChallengeAnswer(userAnswer: String, language: String) {
        val ch = _state.value.activeChallenge ?: return
        if (userAnswer.isBlank()) return
        _state.value = _state.value.copy(isGradingChallenge = true, challengeError = "", challengeEval = null)
        scope.launch {
            val prompt = buildString {
                append("Grade the student's answer fairly in $language.\n")
                append("Problem: ${ch.prompt}\nCode:\n${ch.starterCode}\nExpected: ${ch.expectedOutputOrFix}\n")
                append("Student answer: $userAnswer\n")
                append("Return ONLY valid JSON: {\"passed\":true/false,\"score\":0-10,\"feedback\":\"concise 2-3 sentence expert feedback\"}")
            }
            var errorMsg: String? = null
            val parsed = runCatching {
                val raw = callLlm("You are a fair technical lab evaluator. Return ONLY valid JSON.", prompt)
                PracticeInterviewParsers.parseEvaluationJson(raw)
                    ?: run {
                        errorMsg = "Couldn't grade right now — invalid AI response. Tap Retry or reveal solution."
                        null
                    }
            }.onFailure { err ->
                errorMsg = "Grading failed: ${err.message ?: "check internet / API key in Settings"}"
            }.getOrNull()

            _state.value = _state.value.copy(
                isGradingChallenge = false,
                challengeEval = parsed,
                challengeError = if (parsed == null) errorMsg.orEmpty().ifBlank { "Grading failed — check connection and retry." } else "",
            )
        }
    }

    fun startMockInterview(role: String, topics: String, language: String) {
        _state.value = _state.value.copy(
            interviewActive = true,
            interviewRole = role,
            interviewTurns = emptyList(),
            isInterviewThinking = true,
        )
        scope.launch {
            val prompt = "You are a senior FAANG interviewer interviewing a B.Tech student for '$role' focusing on '$topics'. Ask Round 1 (fundamental yet insightful) question. Speak clearly in $language (keep technical terms English). Return ONLY valid JSON: {\"topic\":\"short tag\",\"question\":\"...\"}"
            val turn = runCatching {
                val raw = callLlm("You are a realistic technical interviewer. Return ONLY valid JSON.", prompt)
                PracticeInterviewParsers.parseInterviewQuestion(raw, role)
            }.getOrNull() ?: InterviewTurn(
                question = "Walk me through the core idea and one real-world use case of $topics.",
                topicTag = role,
            )
            _state.value = _state.value.copy(
                interviewTurns = listOf(turn),
                isInterviewThinking = false,
            )
        }
    }

    fun submitInterviewAnswer(answer: String, language: String) {
        val cur = _state.value
        val lastIdx = cur.interviewTurns.lastIndex
        if (lastIdx < 0 || answer.isBlank()) return
        val last = cur.interviewTurns[lastIdx]
        val updatedWithAnswer = cur.interviewTurns.toMutableList().apply {
            this[lastIdx] = last.copy(userAnswer = answer.trim())
        }
        _state.value = cur.copy(interviewTurns = updatedWithAnswer, isInterviewThinking = true)

        scope.launch {
            val roundNum = updatedWithAnswer.size
            val askNext = roundNum < 5
            val prompt = buildString {
                append("Role: ${cur.interviewRole}. Round $roundNum/5. Language: $language.\n")
                append("Question: ${last.question}\nCandidate Answer: $answer\n")
                append("Evaluate strictly and helpfully. Return ONLY valid JSON:\n")
                append("{\"score\":0-10,\"nailed\":\"1 sentence what was strong\",\"missing\":\"1-2 key points missed\",\"ideal_answer\":\"concise strong answer\"")
                if (askNext) append(",\"next_question\":\"follow-up or next deeper question\"")
                append("}")
            }
            val parsed = runCatching {
                val raw = callLlm("You are a senior interviewer giving crisp scored feedback. Return ONLY valid JSON.", prompt)
                PracticeInterviewParsers.parseInterviewFeedback(raw)
            }.getOrNull()

            val turnsNow = _state.value.interviewTurns.toMutableList()
            if (parsed != null) {
                val (score, triple, followUp) = parsed
                turnsNow[lastIdx] = turnsNow[lastIdx].copy(
                    scoreOutOf10 = score,
                    nailed = triple.first,
                    missing = triple.second,
                    idealAnswer = triple.third,
                )
                if (askNext && !followUp.isNullOrBlank()) {
                    turnsNow += InterviewTurn(question = followUp, topicTag = "Round ${roundNum + 1}")
                }
            } else {
                turnsNow[lastIdx] = turnsNow[lastIdx].copy(
                    scoreOutOf10 = 6,
                    nailed = "Clear attempt at explaining the core idea.",
                    missing = "Include concrete time/memory trade-offs and an edge case.",
                    idealAnswer = "Structure answers as: Definition -> How it works internally -> Real example -> Trade-off.",
                )
            }
            _state.value = _state.value.copy(interviewTurns = turnsNow, isInterviewThinking = false)
        }
    }

    fun endInterview() {
        _state.value = _state.value.copy(interviewActive = false, isInterviewThinking = false)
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

    companion object {
        @Volatile
        private var instance: LearnCoachEngine? = null

        fun get(context: Context): LearnCoachEngine =
            instance ?: synchronized(this) {
                instance ?: LearnCoachEngine(context).also { instance = it }
            }
    }
}
