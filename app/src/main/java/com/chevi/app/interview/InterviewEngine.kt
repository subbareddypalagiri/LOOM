package com.chevi.app.interview

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Base64
import com.chevi.app.brain.LlmRequestContext
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.LlmProvider
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.learn.LearnAnythingParser
import com.chevi.app.learn.LearnSearchIndex
import com.chevi.app.learn.SearchHit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Core Interview Studio enums & state contracts
// ---------------------------------------------------------------------------

enum class InterviewScreen {
    HUB,
    SETUP,
    ROOM,
    REPORT,
}

enum class InterviewKind {
    COMPANY_CV,
    SUBJECT_DEEP,
}

enum class InterviewMode(val label: String, val subtitle: String) {
    REAL_MOCK("Real Mock", "Tough interviewer first · Feedback at end"),
    COACH("Coach Mode", "Instant guide, missing points & ideal rewrite"),
    BAR_RAISER("Bar-Raiser", "Relentless follow-ups · FAANG strict bar"),
}

enum class InterviewDifficulty(val label: String) {
    FRESHER("Fresher / Intern"),
    INTERMEDIATE("SDE-1 / Mid"),
    HARD("SDE-2 / Hard"),
    FAANG_BAR("FAANG Bar"),
}

data class CvProject(
    val name: String,
    val techStack: String,
    val summary: String,
    val likelyGrillQuestion: String = "",
)

data class CvProfile(
    val rawText: String = "",
    val candidateName: String = "",
    val degree: String = "",
    val skills: List<String> = emptyList(),
    val projects: List<CvProject> = emptyList(),
    val internships: List<String> = emptyList(),
    val achievements: List<String> = emptyList(),
    val parsedSource: String = "",
) {
    val isPresent: Boolean
        get() = rawText.isNotBlank() ||
            skills.isNotEmpty() ||
            projects.isNotEmpty() ||
            internships.isNotEmpty() ||
            achievements.isNotEmpty()
}

data class CvGapReport(
    val strengths: List<String> = emptyList(),
    val missingGaps: List<String> = emptyList(),
    val expectedGrillAreas: List<String> = emptyList(),
    val readinessPercent: Int = 0,
)

data class InterviewExchange(
    val roundNumber: Int,
    val roundLabel: String,
    val topicTag: String,
    val isFollowUp: Boolean,
    val question: String,
    val hint: String = "",
    val userAnswer: String = "",
    val codeAnswer: String = "",
    val usedHint: Boolean = false,
    val scoreOutOf10: Int? = null,
    val nailed: String = "",
    val missing: String = "",
    val idealAnswer: String = "",
)

data class WeakTopicInsight(
    val topic: String,
    val reason: String,
    val studyHit: SearchHit? = null,
)

data class InterviewScorecard(
    val verdict: String,
    val overallScore: Double,
    val techDepth: Int,
    val problemSolving: Int,
    val cvDefense: Int,
    val communication: Int,
    val companyFit: Int,
    val summaryFeedback: String,
    val weakTopics: List<WeakTopicInsight>,
    val cvImprovements: List<String>,
    val nextSteps: List<String>,
)

data class InterviewRecord(
    val id: Long,
    val timestampMs: Long,
    val title: String,
    val kind: InterviewKind,
    val mode: InterviewMode,
    val difficulty: InterviewDifficulty,
    val overallScore: Double,
    val verdict: String,
    val weakTopics: List<String>,
    val techDepth: Int = 0,
    val problemSolving: Int = 0,
    val cvDefense: Int = 0,
    val communication: Int = 0,
    val companyFit: Int = 0,
    val summaryFeedback: String = "",
    val cvImprovements: List<String> = emptyList(),
    val nextSteps: List<String> = emptyList(),
    val exchanges: List<InterviewExchange> = emptyList(),
    val language: String = "English",
)

data class InterviewUiState(
    val screen: InterviewScreen = InterviewScreen.HUB,
    val kind: InterviewKind = InterviewKind.COMPANY_CV,
    val selectedCompanyId: String = "amazon",
    val selectedSubjects: Set<String> = setOf("Java Programming", "Data Structures & Algorithms"),
    val mode: InterviewMode = InterviewMode.REAL_MOCK,
    val difficulty: InterviewDifficulty = InterviewDifficulty.INTERMEDIATE,
    val totalRounds: Int = 6,
    val preferredLanguage: String = "English",
    val cvProfile: CvProfile = CvProfile(),
    val cvGapReport: CvGapReport? = null,
    val isParsingCv: Boolean = false,
    val cvError: String = "",
    val exchanges: List<InterviewExchange> = emptyList(),
    val isThinking: Boolean = false,
    val hintRevealedForCurrent: Boolean = false,
    val scorecard: InterviewScorecard? = null,
    val history: List<InterviewRecord> = emptyList(),
    val activeError: String = "",
    val canRetryGrading: Boolean = false,
    val viewingHistoryRecord: InterviewRecord? = null,
)

// ---------------------------------------------------------------------------
// Pure testable parsers & evaluators
// ---------------------------------------------------------------------------

object InterviewParsers {

    data class EvalResult(
        val score: Int,
        val nailed: String,
        val missing: String,
        val idealAnswer: String,
        val followUpQuestion: String = "",
        val followUpTopic: String = "",
        val followUpHint: String = "",
        val shouldFollowUp: Boolean = false,
    )

    private val STOP_WORDS = setOf(
        "and", "the", "for", "with", "into", "from", "deep", "dive", "basics",
        "fundamentals", "concepts", "advanced", "interview", "questions", "round",
        "principles", "designing", "understanding", "overview", "using", "vs",
    )

    private val TOPIC_SYNONYMS: Map<String, String> = mapOf(
        "dsa" to "data structures algorithms",
        "algorithms" to "data structures algorithms",
        "system design" to "system design scalability",
        "hld" to "system design distributed",
        "lld" to "object oriented design patterns",
        "ood" to "object oriented design",
        "oop" to "object oriented programming",
        "dbms" to "sql database normalization",
        "sql" to "sql indexing transactions",
        "os" to "operating systems processes threads",
        "concurrency" to "threads synchronization deadlock",
        "multithreading" to "threads concurrency synchronization",
        "cn" to "computer networks tcp http",
        "networking" to "computer networks tcp http",
        "java" to "java jvm collections",
        "jvm" to "java memory garbage collection",
        "gc" to "java garbage collection memory",
        "python" to "python internals",
        "cpp" to "c++ pointers memory",
        "c++" to "c++ memory stl",
        "cuda" to "gpu parallel computing architecture",
        "gpu" to "computer architecture parallel",
        "coa" to "computer organization architecture cache",
        "cache" to "memory hierarchy cache",
        "ml" to "machine learning",
        "genai" to "deep learning transformers",
        "llm" to "deep learning transformers",
        "react" to "web react",
        "cloud" to "cloud kubernetes docker",
        "k8s" to "kubernetes containers",
        "security" to "cybersecurity",
        "android" to "kotlin android",
        "kotlin" to "kotlin coroutines android",
        "distributed" to "distributed systems consistency",
        "cap" to "distributed systems consensus",
        "indexing" to "sql b-tree indexing",
        "transactions" to "sql acid isolation",
        "dp" to "dynamic programming",
        "graphs" to "graph algorithms shortest path",
    )

    private val METRIC_REGEX = Regex(
        """\b(\d+(?:\.\d+)?\s*(?:%|ms|s|x|k|m|b|qps|rps|tps|gb|mb|tb|users?|requests?|req/s|latenc[a-z]*|throughput|p95|p99|uptime))\b|\blatency\b""",
        RegexOption.IGNORE_CASE,
    )

    private val ARCHITECTURE_SIGNAL_REGEX = Regex(
        """\b(redis|kafka|rabbitmq|postgres|postgresql|mysql|mongodb|dynamodb|cassandra|docker|kubernetes|k8s|nginx|grpc|graphql|rest|websocket|oauth|jwt|ci/cd|terraform|aws|gcp|azure|prometheus|grafana|sharding|replication|cache|queue|microservice|index|acid|mutex|semaphore|thread|coroutine|async|batch|pipeline|vector|rag|transformer|cuda|mpi|fpga)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun parseCvJson(rawJson: String, rawTextFallback: String, source: String): CvProfile? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) {
            return if (rawTextFallback.trim().length >= 30) {
                CvProfile(rawText = rawTextFallback.trim(), parsedSource = source)
            } else {
                null
            }
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            val rawText = obj.optString("raw_text", obj.optString("rawText", ""))
                .trim()
                .ifBlank { rawTextFallback.trim() }
            val name = obj.optString("candidate_name", obj.optString("name", "")).trim()
            val degree = obj.optString("degree", obj.optString("education", "")).trim()
            val skills = readStringList(obj.optJSONArray("skills")).distinctBy { it.lowercase() }
            val internships = readStringList(
                obj.optJSONArray("internships") ?: obj.optJSONArray("experience"),
            )
            val achievements = readStringList(obj.optJSONArray("achievements"))
            val projectsArr = obj.optJSONArray("projects") ?: JSONArray()
            val projects = (0 until projectsArr.length()).mapNotNull { i ->
                val p = projectsArr.optJSONObject(i) ?: return@mapNotNull null
                val pName = p.optString("name", p.optString("title", "")).trim()
                val tech = p.optString("tech_stack", p.optString("techStack", p.optString("tech", ""))).trim()
                val summary = p.optString("summary", p.optString("description", "")).trim()
                val grill = p.optString("likely_grill_question", p.optString("likelyGrillQuestion", "")).trim()
                if (pName.isBlank() && summary.isBlank()) null
                else CvProject(
                    name = pName.ifBlank { "Project ${i + 1}" },
                    techStack = tech,
                    summary = summary,
                    likelyGrillQuestion = grill,
                )
            }
            val parsedSource = obj.optString("parsed_source", source).trim().ifBlank { source }
            val profile = CvProfile(
                rawText = rawText,
                candidateName = name,
                degree = degree,
                skills = skills,
                projects = projects,
                internships = internships,
                achievements = achievements,
                parsedSource = parsedSource,
            )
            if (profile.isPresent) profile else null
        }.getOrElse {
            if (rawTextFallback.trim().length >= 30) {
                CvProfile(rawText = rawTextFallback.trim(), parsedSource = source)
            } else {
                null
            }
        }
    }

    fun analyzeCvGap(cv: CvProfile, company: CompanyBlueprint?): CvGapReport {
        if (!cv.isPresent) {
            val expected = buildList {
                if (company != null) {
                    company.topicWeights.sortedByDescending { it.weightPercent }.take(4).forEach {
                        add("${it.topic} (${it.weightPercent}% weight)")
                    }
                    company.cvExpectations.take(2).forEach { add(it) }
                } else {
                    add("Attach or paste your resume to unlock tailored project grilling & gap scoring.")
                }
            }
            return CvGapReport(
                strengths = emptyList(),
                missingGaps = listOf(
                    "No CV uploaded yet — Loom will run a standard role rubric instead of project-specific defense.",
                ),
                expectedGrillAreas = expected.distinct(),
                readinessPercent = 0,
            )
        }

        val corpus = buildString {
            append(cv.rawText).append(' ')
            append(cv.degree).append(' ')
            append(cv.skills.joinToString(" ")).append(' ')
            cv.projects.forEach {
                append(it.name).append(' ').append(it.techStack).append(' ').append(it.summary).append(' ')
            }
            append(cv.internships.joinToString(" ")).append(' ')
            append(cv.achievements.joinToString(" "))
        }.lowercase()

        val corpusTokens = corpus
            .split(Regex("[^a-z0-9+#./-]+"))
            .filter { it.length >= 2 }
            .toSet()

        val hasMetrics = METRIC_REGEX.containsMatchIn(corpus)
        val archSignals = ARCHITECTURE_SIGNAL_REGEX.findAll(corpus)
            .map { it.value.lowercase() }
            .toSet()

        val strengths = mutableListOf<String>()
        val missingGaps = mutableListOf<String>()
        val grillAreas = mutableListOf<String>()

        var weightedScore = 0.0
        var totalWeight = 0.0

        if (company != null && company.topicWeights.isNotEmpty()) {
            val sortedWeights = company.topicWeights.sortedByDescending { it.weightPercent }
            for (tw in sortedWeights) {
                totalWeight += tw.weightPercent.coerceAtLeast(1)
                val keywords = extractKeywords("${tw.topic} ${tw.learnQuery}")
                val matchRatio = computeKeywordCoverage(keywords, corpus, corpusTokens)
                when {
                    matchRatio >= 0.45 -> {
                        weightedScore += tw.weightPercent
                        strengths += "Visible signal for ${tw.topic} (${tw.weightPercent}% bar weight)"
                    }
                    matchRatio >= 0.2 -> {
                        weightedScore += tw.weightPercent * 0.55
                        missingGaps += "Shallow evidence for ${tw.topic} (${tw.weightPercent}%) — add concrete trade-offs, complexity, or production metrics."
                    }
                    else -> {
                        missingGaps += "Missing strong CV evidence for ${tw.topic} (${tw.weightPercent}% weight at ${company.name})."
                    }
                }
            }
            sortedWeights.take(2).forEach { tw ->
                grillAreas += "${tw.topic} depth tailored to ${company.name}'s ${company.cultureFramework}"
            }
        } else {
            // Generic readiness when no company blueprint is specified
            if (cv.skills.size >= 6) {
                strengths += "Solid breadth of ${cv.skills.size} listed technical skills."
                weightedScore += 25.0
            } else {
                missingGaps += "Skill section is sparse (${cv.skills.size} items) — group by languages, systems, and tooling."
            }
            totalWeight = 100.0
            if (cv.projects.size >= 2) weightedScore += 30.0
            if (cv.internships.isNotEmpty()) weightedScore += 20.0
            if (hasMetrics) weightedScore += 15.0
            if (archSignals.size >= 3) weightedScore += 10.0
        }

        // Structural CV signal checks
        if (cv.projects.size >= 2) {
            strengths += "${cv.projects.size} distinct projects available for architecture & trade-off defense."
        } else if (cv.projects.size == 1) {
            missingGaps += "Only 1 project listed — strong candidates bring at least 2 deeply owned systems."
        } else {
            missingGaps += "No structured projects detected — add architecture, scale, and ownership bullets."
        }

        if (cv.internships.isNotEmpty()) {
            strengths += "Hands-on experience (${cv.internships.size} internship/experience entries)."
        } else {
            missingGaps += "No internship or industry role listed — expect extra grilling on end-to-end engineering rigor."
        }

        if (hasMetrics) {
            strengths += "Includes quantified engineering impact metrics (latency, throughput, scale, or % gains)."
        } else {
            missingGaps += "No measurable numbers found (e.g., p99 latency, QPS, memory cut, % speedup) — recruiters and bar-raisers flag unquantified claims."
        }

        if (archSignals.size >= 3) {
            strengths += "Concrete stack/infra signals: ${archSignals.take(5).joinToString(", ")}."
        } else if (company != null) {
            missingGaps += "Few concrete production/infra components named — expect 'how would you actually run and scale this?' pushbacks."
        }

        if (company != null && company.cvExpectations.isNotEmpty()) {
            company.cvExpectations.take(2).forEach { exp ->
                val expKeys = extractKeywords(exp)
                if (expKeys.isNotEmpty() && computeKeywordCoverage(expKeys, corpus, corpusTokens) < 0.25) {
                    missingGaps += "${company.name} expects: $exp"
                }
            }
        }

        // Concrete project grill hooks
        cv.projects.take(3).forEach { proj ->
            val hook = proj.likelyGrillQuestion.ifBlank {
                if (proj.techStack.isNotBlank()) {
                    "Why ${proj.techStack} in '${proj.name}', and what fails first at 10x traffic?"
                } else {
                    "Architecture bottlenecks, failure modes, and trade-offs in '${proj.name}'."
                }
            }
            grillAreas += hook
        }

        val topicScorePct = if (totalWeight > 0.0) (weightedScore / totalWeight) * 100.0 else 45.0
        var readiness = (topicScorePct * 0.62).roundToInt()
        readiness += minOf(cv.projects.size * 7, 16)
        readiness += if (cv.internships.isNotEmpty()) 9 else 0
        readiness += if (hasMetrics) 8 else 0
        readiness += if (cv.achievements.isNotEmpty()) 5 else 0
        readiness += minOf(archSignals.size * 2, 8)
        readiness = readiness.coerceIn(15, 96)

        return CvGapReport(
            strengths = strengths.distinct().take(6),
            missingGaps = missingGaps.distinct().take(6),
            expectedGrillAreas = grillAreas.distinct().take(6),
            readinessPercent = readiness,
        )
    }

    fun parseNextQuestionJson(
        rawJson: String,
        roundNum: Int,
        roundLabel: String,
        defaultTopic: String,
    ): InterviewExchange? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            val q = obj.optString("question", "").trim()
            if (q.isBlank()) return@runCatching null
            val topic = obj.optString("topic_tag", obj.optString("topic", defaultTopic))
                .trim()
                .ifBlank { defaultTopic }
            val hint = obj.optString("hint", "").trim()
            val label = obj.optString("round_label", roundLabel).trim().ifBlank { roundLabel }
            val isFollowUp = obj.optBoolean("is_follow_up", false)
            InterviewExchange(
                roundNumber = roundNum,
                roundLabel = label,
                topicTag = topic,
                isFollowUp = isFollowUp,
                question = q,
                hint = hint,
            )
        }.getOrNull()
    }

    fun parseEvaluationJson(rawJson: String): EvalResult? {
        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            val score = obj.optInt("score", obj.optInt("score_out_of_10", 5)).coerceIn(0, 10)
            val nailed = obj.optString("nailed", "").trim()
            val missing = obj.optString("missing", "").trim()
            val ideal = obj.optString("ideal_answer", obj.optString("idealAnswer", "")).trim()
            val followUpQ = obj.optString("follow_up_question", obj.optString("followUpQuestion", "")).trim()
            val followUpTopic = obj.optString("follow_up_topic", obj.optString("followUpTopic", "")).trim()
            val followUpHint = obj.optString("follow_up_hint", obj.optString("followUpHint", "")).trim()
            val shouldFollowUp = obj.optBoolean("should_follow_up", obj.optBoolean("shouldFollowUp", false)) &&
                followUpQ.isNotBlank()
            EvalResult(
                score = score,
                nailed = nailed.ifBlank { "Addressed the core framing." },
                missing = missing.ifBlank { "Deepen edge cases, complexity bounds, and failure modes." },
                idealAnswer = ideal,
                followUpQuestion = followUpQ,
                followUpTopic = followUpTopic,
                followUpHint = followUpHint,
                shouldFollowUp = shouldFollowUp,
            )
        }.getOrNull()
    }

    fun parseScorecardJson(
        rawJson: String,
        fallbackExchanges: List<InterviewExchange>,
        company: CompanyBlueprint?,
    ): InterviewScorecard {
        val scored = fallbackExchanges.mapNotNull { it.scoreOutOf10 }
        val avgOutOf10 = if (scored.isNotEmpty()) scored.average() else 5.0
        val roundedAvg = ((avgOutOf10 * 10.0).roundToInt()) / 10.0
        val avgPct = (avgOutOf10 * 10.0).roundToInt().coerceIn(0, 100)

        val fallbackVerdict = when {
            avgOutOf10 >= 8.5 -> "Strong Hire"
            avgOutOf10 >= 7.0 -> "Hire"
            avgOutOf10 >= 5.5 -> "Lean Hire"
            avgOutOf10 >= 4.0 -> "Lean No Hire"
            else -> "No Hire"
        }

        val fallbackWeakTopics = fallbackExchanges
            .filter { (it.scoreOutOf10 ?: 10) <= 6 }
            .distinctBy { it.topicTag.lowercase() }
            .take(5)
            .map { ex ->
                val hintQ = company?.topicWeights
                    ?.firstOrNull { ex.topicTag.contains(it.topic, ignoreCase = true) || it.topic.contains(ex.topicTag, ignoreCase = true) }
                    ?.learnQuery
                    .orEmpty()
                WeakTopicInsight(
                    topic = ex.topicTag.ifBlank { "Core Fundamentals" },
                    reason = ex.missing.ifBlank { "Scored ${ex.scoreOutOf10 ?: 0}/10 — tighten depth, edge cases, and trade-offs." },
                    studyHit = mapWeakTopicToLearn(ex.topicTag, hintQ),
                )
            }

        val fallbackCvImprovements = buildList {
            if (company != null) {
                add("Quantify impact in every project bullet aligned to ${company.name}'s bar (${company.hiringBar}).")
                company.cvExpectations.firstOrNull()?.let { add("Strengthen proof of: $it") }
            } else {
                add("Replace generic tech-stack lists with architecture decisions, constraints, and measured results.")
            }
            add("Pre-write 2-minute failure-mode and scaling answers for your top 2 resume projects.")
        }

        val fallbackNextSteps = buildList {
            fallbackWeakTopics.take(2).forEach { wt ->
                add("Deep-drill '${wt.topic}' inside Loom Learn and re-attempt a Bar-Raiser round.")
            }
            add("Rehearse answers with explicit Time/Space complexity, bottlenecks, and trade-offs first.")
            if (company != null) {
                add("Review ${company.name}'s red flags: ${company.redFlags.take(2).joinToString("; ")}.")
            }
        }

        val trimmed = LearnAnythingParser.stripJsonFence(rawJson)
        if (!trimmed.startsWith("{")) {
            return InterviewScorecard(
                verdict = fallbackVerdict,
                overallScore = roundedAvg,
                techDepth = avgPct,
                problemSolving = (avgPct - 2).coerceIn(0, 100),
                cvDefense = avgPct,
                communication = (avgPct + 3).coerceIn(0, 100),
                companyFit = avgPct,
                summaryFeedback = buildFallbackSummary(fallbackExchanges, roundedAvg, company),
                weakTopics = fallbackWeakTopics,
                cvImprovements = fallbackCvImprovements,
                nextSteps = fallbackNextSteps,
            )
        }

        return runCatching {
            val obj = JSONObject(trimmed)
            val verdict = obj.optString("verdict", fallbackVerdict).trim().ifBlank { fallbackVerdict }
            val overall = obj.optDouble("overall_score", obj.optDouble("overallScore", roundedAvg))
                .takeIf { !it.isNaN() }
                ?.coerceIn(0.0, 10.0)
                ?.let { ((it * 10.0).roundToInt()) / 10.0 }
                ?: roundedAvg

            val weakArr = obj.optJSONArray("weak_topics") ?: obj.optJSONArray("weakTopics") ?: JSONArray()
            val weakTopics = (0 until weakArr.length()).mapNotNull { i ->
                val item = weakArr.opt(i)
                when (item) {
                    is JSONObject -> {
                        val topic = item.optString("topic", "").trim()
                        if (topic.isBlank()) null
                        else {
                            val reason = item.optString("reason", "Needs sharper depth and concrete trade-offs.").trim()
                            val query = item.optString("learn_query", item.optString("learnQuery", "")).trim()
                            WeakTopicInsight(
                                topic = topic,
                                reason = reason,
                                studyHit = mapWeakTopicToLearn(topic, query),
                            )
                        }
                    }
                    is String -> item.trim().takeIf { it.isNotBlank() }?.let { topic ->
                        WeakTopicInsight(
                            topic = topic,
                            reason = "Flagged during rubric review for deeper mastery.",
                            studyHit = mapWeakTopicToLearn(topic),
                        )
                    }
                    else -> null
                }
            }.ifEmpty { fallbackWeakTopics }

            val cvImprovements = readStringList(
                obj.optJSONArray("cv_improvements") ?: obj.optJSONArray("cvImprovements"),
            ).ifEmpty { fallbackCvImprovements }

            val nextSteps = readStringList(
                obj.optJSONArray("next_steps") ?: obj.optJSONArray("nextSteps"),
            ).ifEmpty { fallbackNextSteps }

            InterviewScorecard(
                verdict = verdict,
                overallScore = overall,
                techDepth = obj.optInt("tech_depth", avgPct).coerceIn(0, 100),
                problemSolving = obj.optInt("problem_solving", avgPct).coerceIn(0, 100),
                cvDefense = obj.optInt("cv_defense", avgPct).coerceIn(0, 100),
                communication = obj.optInt("communication", avgPct).coerceIn(0, 100),
                companyFit = obj.optInt("company_fit", avgPct).coerceIn(0, 100),
                summaryFeedback = obj.optString("summary_feedback", obj.optString("summary", ""))
                    .trim()
                    .ifBlank { buildFallbackSummary(fallbackExchanges, overall, company) },
                weakTopics = weakTopics.take(6),
                cvImprovements = cvImprovements.take(5),
                nextSteps = nextSteps.take(5),
            )
        }.getOrElse {
            InterviewScorecard(
                verdict = fallbackVerdict,
                overallScore = roundedAvg,
                techDepth = avgPct,
                problemSolving = avgPct,
                cvDefense = avgPct,
                communication = avgPct,
                companyFit = avgPct,
                summaryFeedback = buildFallbackSummary(fallbackExchanges, roundedAvg, company),
                weakTopics = fallbackWeakTopics,
                cvImprovements = fallbackCvImprovements,
                nextSteps = fallbackNextSteps,
            )
        }
    }

    fun mapWeakTopicToLearn(topic: String, hintQuery: String = ""): SearchHit? {
        val candidates = buildList {
            if (hintQuery.isNotBlank()) add(hintQuery.trim())
            if (topic.isNotBlank()) add(topic.trim())
            val cleaned = topic
                .lowercase()
                .replace(Regex("[^a-z0-9+#\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 2 && it !in STOP_WORDS }
            if (cleaned.isNotEmpty()) {
                add(cleaned.joinToString(" "))
                cleaned.forEach { tok ->
                    TOPIC_SYNONYMS[tok]?.let { add(it) }
                }
                val joined = cleaned.joinToString(" ")
                val joinedTokens = cleaned.toSet()
                TOPIC_SYNONYMS.forEach { (k, v) ->
                    val hit = if (k.contains(" ")) joined.contains(k) else k in joinedTokens
                    if (hit) add(v)
                }
                cleaned.sortedByDescending { it.length }.take(2).forEach { add(it) }
            }
        }.distinct()

        for (query in candidates) {
            if (query.length < 2) continue
            val hit = runCatching {
                LearnSearchIndex.search(query, maxResults = 3).firstOrNull()
            }.getOrNull()
            if (hit != null) return hit
        }
        return null
    }

    fun countPrimaryRounds(exchanges: List<InterviewExchange>): Int =
        exchanges.count { !it.isFollowUp }

    fun buildScorecardExportText(
        title: String,
        modeLabel: String,
        difficultyLabel: String,
        card: InterviewScorecard,
        exchanges: List<InterviewExchange>,
    ): String = buildString {
        appendLine("LOOM INTERVIEW STUDIO — FINAL SCORECARD")
        appendLine("Target: $title | Mode: $modeLabel | Bar: $difficultyLabel")
        appendLine("Verdict: ${card.verdict} (${String.format(Locale.US, "%.1f", card.overallScore)}/10)")
        appendLine()
        appendLine("5-AXIS RUBRIC SCORES:")
        appendLine("- Technical Depth: ${card.techDepth}%")
        appendLine("- Problem Solving: ${card.problemSolving}%")
        appendLine("- CV / Project Defense: ${card.cvDefense}%")
        appendLine("- Communication: ${card.communication}%")
        appendLine("- Company / Role Fit: ${card.companyFit}%")
        if (card.summaryFeedback.isNotBlank()) {
            appendLine("\nHIRING COMMITTEE SUMMARY:")
            appendLine(card.summaryFeedback)
        }
        if (card.weakTopics.isNotEmpty()) {
            appendLine("\nWEAK TOPICS TO DRILL:")
            card.weakTopics.forEach { appendLine("- ${it.topic}: ${it.reason}") }
        }
        if (card.cvImprovements.isNotEmpty()) {
            appendLine("\nCV IMPROVEMENTS:")
            card.cvImprovements.forEach { appendLine("- $it") }
        }
        if (card.nextSteps.isNotEmpty()) {
            appendLine("\nNEXT PREP STEPS:")
            card.nextSteps.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
        }
        if (exchanges.isNotEmpty()) {
            appendLine("\nTRANSCRIPT:")
            exchanges.forEachIndexed { idx, ex ->
                appendLine("\nQ${idx + 1} [${ex.roundLabel} · ${ex.topicTag}]: ${ex.question}")
                if (ex.userAnswer.isNotBlank()) appendLine("Answer: ${ex.userAnswer}")
                if (ex.codeAnswer.isNotBlank()) appendLine("Code:\n${ex.codeAnswer}")
                if (ex.scoreOutOf10 != null) appendLine("Score: ${ex.scoreOutOf10}/10${if (ex.usedHint) " (used hint)" else ""} — ${ex.nailed}")
                if (ex.missing.isNotBlank()) appendLine("Missing: ${ex.missing}")
                if (ex.idealAnswer.isNotBlank()) appendLine("Ideal: ${ex.idealAnswer}")
            }
        }
    }

    private fun buildFallbackSummary(
        exchanges: List<InterviewExchange>,
        overall: Double,
        company: CompanyBlueprint?,
    ): String {
        val answered = exchanges.count { it.userAnswer.isNotBlank() || it.codeAnswer.isNotBlank() }
        val target = company?.name ?: "Target Technical Bar"
        return "Completed $answered evaluated turn(s) against $target with an average score of $overall/10. Review the flagged weak topics below and tighten quantified trade-offs before your next mock."
    }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length())
            .mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
    }

    private fun extractKeywords(text: String): List<String> {
        val base = text.lowercase()
            .replace(Regex("[^a-z0-9+#\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }
        val expanded = mutableListOf<String>()
        expanded.addAll(base)
        base.forEach { token ->
            TOPIC_SYNONYMS[token]?.split(" ")?.forEach { syn ->
                if (syn.length >= 2) expanded.add(syn)
            }
        }
        return expanded.distinct()
    }

    private fun computeKeywordCoverage(
        keywords: List<String>,
        corpusLower: String,
        corpusTokens: Set<String>,
    ): Double {
        if (keywords.isEmpty()) return 0.0
        val matched = keywords.count { kw ->
            kw in corpusTokens || (kw.length >= 4 && kw in corpusLower)
        }
        return matched.toDouble() / keywords.size.toDouble()
    }
}

// ---------------------------------------------------------------------------
// CV Extraction (PDF via PdfRenderer + Vision, Camera/Gallery Bitmap, Text)
// ---------------------------------------------------------------------------

object CvExtractor {
    private const val TAG = "CvExtractor"
    private const val MAX_RENDER_SIDE = 1280
    private const val MAX_PDF_PAGES = 4

    private const val CV_VISION_PROMPT = """
Extract EVERY visible word from this resume/CV completely and accurately, then structure it into JSON.
Return ONLY a valid JSON object (no markdown code fences, no commentary):
{
  "raw_text": "Complete verbatim extracted text from all provided pages",
  "candidate_name": "Full name or empty string",
  "degree": "Degree, branch, college, grad year/CGPA if visible",
  "skills": ["Java", "SQL", "Redis", "..."],
  "projects": [
    {
      "name": "Project Title",
      "tech_stack": "Exact technologies named",
      "summary": "Core architecture, problem solved, and claimed metrics",
      "likely_grill_question": "One sharp Staff-level engineering question grilling a real bottleneck, consistency issue, scaling limit, or trade-off in this project"
    }
  ],
  "internships": ["Role @ Company (dates) — key systems built & impact metrics"],
  "achievements": ["Hackathons, competitive programming ranks, awards, OSS, certifications"]
}
Preserve exact numbers, latency/scale metrics, technologies, and claims verbatim. Do NOT invent anything not on the resume.
"""

    private const val CV_TEXT_PROMPT_PREFIX = """
Parse the following resume/CV text into structured JSON. Preserve exact technologies, metrics, and claims verbatim — do NOT hallucinate missing details.
Return ONLY a valid JSON object (no markdown code fences):
{
  "raw_text": "cleaned full text",
  "candidate_name": "Full name or empty string",
  "degree": "Degree, branch, institution, year/GPA if present",
  "skills": ["..."],
  "projects": [
    {
      "name": "Project Title",
      "tech_stack": "Exact technologies named",
      "summary": "Architecture, scope, and claimed metrics",
      "likely_grill_question": "One sharp Staff-level engineering question grilling a real bottleneck, failure mode, or trade-off in this exact project"
    }
  ],
  "internships": ["Role @ Company — key impact & systems built"],
  "achievements": ["..."]
}

CV TEXT:
"""

    suspend fun extractFromPdfUri(context: Context, uri: Uri): CvProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val settings = SettingsStore.get(context).current()
            val apiKey = resolveGeminiVisionKey(settings.provider, settings.debugApiKey) ?: run {
                CheviLogger.w(TAG, "Missing Gemini API key for PDF Vision extraction")
                return@runCatching null
            }

            val pageJpegs = mutableListOf<ByteArray>()
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: run {
                CheviLogger.w(TAG, "Could not open PDF file descriptor for $uri")
                return@runCatching null
            }
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val count = minOf(renderer.pageCount, MAX_PDF_PAGES)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val maxDim = maxOf(page.width, page.height).coerceAtLeast(1)
                            val scale = (MAX_RENDER_SIDE.toFloat() / maxDim.toFloat()).coerceIn(0.5f, 3.0f)
                            val outW = (page.width * scale).toInt().coerceIn(1, MAX_RENDER_SIDE)
                            val outH = (page.height * scale).toInt().coerceIn(1, MAX_RENDER_SIDE)
                            val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                            try {
                                val canvas = Canvas(bitmap)
                                canvas.drawColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pageJpegs += compressBitmapToJpeg(bitmap, quality = 84)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }
            if (pageJpegs.isEmpty()) return@runCatching null

            val rawResponse = callGeminiVision(
                apiKey = apiKey,
                preferredModel = settings.modelName,
                prompt = CV_VISION_PROMPT.trim(),
                jpegPages = pageJpegs,
            ) ?: return@runCatching null

            InterviewParsers.parseCvJson(rawResponse, rawTextFallback = "", source = "pdf")
        }.onFailure { err ->
            CheviLogger.e(TAG, "extractFromPdfUri failed", err)
        }.getOrNull()
    }

    suspend fun extractFromBitmap(context: Context, bitmap: Bitmap): CvProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val settings = SettingsStore.get(context).current()
            val apiKey = resolveGeminiVisionKey(settings.provider, settings.debugApiKey) ?: run {
                CheviLogger.w(TAG, "Missing Gemini API key for photo Vision extraction")
                return@runCatching null
            }

            val scaled = scaleBitmapIfNeeded(bitmap, MAX_RENDER_SIDE)
            val jpeg = try {
                compressBitmapToJpeg(scaled, quality = 84)
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }

            val rawResponse = callGeminiVision(
                apiKey = apiKey,
                preferredModel = settings.modelName,
                prompt = CV_VISION_PROMPT.trim(),
                jpegPages = listOf(jpeg),
            ) ?: return@runCatching null

            InterviewParsers.parseCvJson(rawResponse, rawTextFallback = "", source = "photo")
        }.onFailure { err ->
            CheviLogger.e(TAG, "extractFromBitmap failed", err)
        }.getOrNull()
    }

    suspend fun extractFromText(context: Context, rawText: String): CvProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawText.trim()
            if (clean.length < 20) return@runCatching null

            val settings = SettingsStore.get(context).current()
            val usage = UsageTracker.get(context).usage.value
            val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
            val sb = StringBuilder()
            var streamError: String? = null

            RoutingLlmClient().streamTurn(
                messages = JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", CV_TEXT_PROMPT_PREFIX.trim() + "\n" + clean.take(9000)),
                ),
                systemPrompt = "You are a precise Staff-level technical recruiter parsing candidate resumes into strict JSON.",
                tools = JSONArray(),
                settings = settings,
                requestContext = reqCtx,
            ).collect { ev ->
                when (ev) {
                    is LlmStreamEvent.TextDelta -> sb.append(ev.text)
                    is LlmStreamEvent.Error -> streamError = ev.message
                    else -> Unit
                }
            }

            if (sb.isBlank() && streamError != null) {
                CheviLogger.w(TAG, "extractFromText LLM error: $streamError")
                return@runCatching CvProfile(rawText = clean, parsedSource = "text")
            }
            InterviewParsers.parseCvJson(sb.toString(), rawTextFallback = clean, source = "text")
        }.onFailure { err ->
            CheviLogger.e(TAG, "extractFromText failed", err)
        }.getOrNull()
    }

    internal fun hasVisionKey(context: Context): Boolean {
        val settings = SettingsStore.get(context).current()
        return resolveGeminiVisionKey(settings.provider, settings.debugApiKey) != null
    }

    private fun resolveGeminiVisionKey(provider: LlmProvider, rawKey: String): String? {
        val cleaned = rawKey.replace(Regex("\\s+"), "")
        if (cleaned.isBlank()) return null
        return if (provider == LlmProvider.GEMINI_DIRECT || cleaned.startsWith("AIza")) cleaned else null
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun compressBitmapToJpeg(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().use { bos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            bos.toByteArray()
        }

    private fun callGeminiVision(
        apiKey: String,
        preferredModel: String,
        prompt: String,
        jpegPages: List<ByteArray>,
    ): String? {
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        jpegPages.forEach { bytes ->
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", b64),
                ),
            )
        }
        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts),
            ),
        ).toString()

        val candidates = listOf(
            preferredModel.takeIf { it.startsWith("gemini") } ?: "gemini-2.5-flash",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
        ).distinct()

        for (model in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(model, "UTF-8")}:generateContent"
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 45_000
                    setRequestProperty("content-type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val text = JSONObject(raw)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")
                        ?.let { respParts ->
                            (0 until respParts.length())
                                .joinToString("\n") { respParts.optJSONObject(it)?.optString("text").orEmpty() }
                        }.orEmpty().trim()
                    if (text.isNotBlank()) return text
                } else {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(240)
                    CheviLogger.w(TAG, "Gemini Vision HTTP ${conn.responseCode} on $model: $errText")
                }
            } catch (e: Exception) {
                CheviLogger.w(TAG, "Gemini Vision call failed on $model", e)
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }
}

// ---------------------------------------------------------------------------
// Persistent Interview Studio Engine
// ---------------------------------------------------------------------------

class InterviewStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<InterviewUiState> = _state.asStateFlow()

    private fun buildInitialState(): InterviewUiState {
        val cv = loadCvProfile()
        val companyId = "amazon"
        val gap = if (cv.isPresent) InterviewParsers.analyzeCvGap(cv, CompanyRubricsCatalog.byId(companyId)) else null
        val savedRounds = prefs.getInt(KEY_TOTAL_ROUNDS, 6).coerceIn(3, 12)
        val savedLang = prefs.getString(KEY_LANG, "English").orEmpty().ifBlank { "English" }
        val base = InterviewUiState(
            selectedCompanyId = companyId,
            totalRounds = savedRounds,
            preferredLanguage = savedLang,
            cvProfile = cv,
            cvGapReport = gap,
            history = readHistoryFromPrefs(),
        )
        return restoreActiveSession(base)
    }

    fun reloadFromPrefs() {
        _state.value = buildInitialState()
    }

    // --- Navigation & configuration ---

    fun setScreen(screen: InterviewScreen) {
        _state.update { it.copy(screen = screen, activeError = "", canRetryGrading = false) }
    }

    fun setKind(kind: InterviewKind) {
        _state.update { it.copy(kind = kind, activeError = "") }
    }

    fun selectCompany(companyId: String) {
        val blueprint = CompanyRubricsCatalog.byId(companyId) ?: return
        _state.update { cur ->
            val gap = if (cur.cvProfile.isPresent) InterviewParsers.analyzeCvGap(cur.cvProfile, blueprint) else null
            cur.copy(selectedCompanyId = blueprint.id, cvGapReport = gap, activeError = "")
        }
    }

    fun prepareSubjectInterview(subjectTitle: String) {
        val clean = subjectTitle.trim()
        _state.update { cur ->
            val matched = if (clean.isNotBlank()) setOf(clean) else cur.selectedSubjects
            cur.copy(
                screen = InterviewScreen.HUB,
                kind = InterviewKind.SUBJECT_DEEP,
                selectedSubjects = matched,
                activeError = "",
            )
        }
    }

    fun toggleSubject(subject: String) {
        val clean = subject.trim()
        if (clean.isBlank()) return
        _state.update { cur ->
            val next = cur.selectedSubjects.toMutableSet()
            if (clean in next) {
                if (next.size > 1) next.remove(clean)
            } else {
                next.add(clean)
            }
            cur.copy(selectedSubjects = next, activeError = "")
        }
    }

    fun setMode(mode: InterviewMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun setDifficulty(difficulty: InterviewDifficulty) {
        _state.update { it.copy(difficulty = difficulty) }
    }

    fun setTotalRounds(rounds: Int) {
        val clamped = rounds.coerceIn(3, 12)
        prefs.edit().putInt(KEY_TOTAL_ROUNDS, clamped).apply()
        _state.update { it.copy(totalRounds = clamped) }
    }

    fun setPreferredLanguage(language: String) {
        val normalized = language.trim().ifBlank { "English" }
        prefs.edit().putString(KEY_LANG, normalized).apply()
        _state.update { it.copy(preferredLanguage = normalized) }
    }

    fun viewHistoryRecord(record: InterviewRecord?) {
        _state.update { it.copy(viewingHistoryRecord = record) }
    }

    fun deleteHistoryRecord(id: Long) {
        val next = _state.value.history.filterNot { it.id == id }
        saveHistory(next)
        _state.update { cur ->
            cur.copy(
                history = next,
                viewingHistoryRecord = cur.viewingHistoryRecord?.takeUnless { it.id == id },
            )
        }
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
        _state.update { it.copy(history = emptyList(), viewingHistoryRecord = null) }
    }

    fun buildLiveCallContextPrompt(): String {
        val snap = _state.value
        val company = if (snap.kind == InterviewKind.COMPANY_CV) {
            CompanyRubricsCatalog.byId(snap.selectedCompanyId)
        } else null
        val curQ = snap.exchanges.lastOrNull()
        return buildString {
            append("You are conducting a real ${snap.difficulty.label} ${snap.mode.label} interview")
            if (company != null) append(" for ${company.name} (${company.hiringBar})")
            else append(" on ${snap.selectedSubjects.joinToString(", ")}")
            append(". Conduct it in ${snap.preferredLanguage} (keep technical/code terms crisp English). ")
            if (snap.cvProfile.isPresent && snap.kind == InterviewKind.COMPANY_CV) {
                append("Candidate projects: ${snap.cvProfile.projects.joinToString(", ") { it.name }}. ")
            }
            if (curQ != null) {
                append("Current active question [${curQ.roundLabel} · ${curQ.topicTag}]: \"${curQ.question}\". ")
                append("Read this question warmly, listen carefully to my spoken answer, then give sharp follow-up grilling or concise feedback — stay in interviewer character.")
            } else {
                append("Greet me briefly and ask the first tough applied question.")
            }
        }
    }

    // --- CV management ---

    fun parseAndSaveCvFromPdf(uri: Uri) {
        _state.update { it.copy(isParsingCv = true, cvError = "") }
        scope.launch {
            if (!CvExtractor.hasVisionKey(appContext)) {
                _state.update {
                    it.copy(
                        isParsingCv = false,
                        cvError = "PDF parsing requires a Gemini API key in Settings (Gemini Direct). You can also paste CV text below.",
                    )
                }
                return@launch
            }
            val parsed = CvExtractor.extractFromPdfUri(appContext, uri)
            if (parsed != null && parsed.isPresent) {
                applyAndPersistCv(parsed)
            } else {
                _state.update {
                    it.copy(
                        isParsingCv = false,
                        cvError = "Could not extract text from PDF. Ensure it's a readable resume (max 4 pages parsed) or paste CV text directly.",
                    )
                }
            }
        }
    }

    fun parseAndSaveCvFromBitmap(bmp: Bitmap) {
        _state.update { it.copy(isParsingCv = true, cvError = "") }
        scope.launch {
            if (!CvExtractor.hasVisionKey(appContext)) {
                _state.update {
                    it.copy(
                        isParsingCv = false,
                        cvError = "Photo CV scanning requires a Gemini API key in Settings (Gemini Direct). You can also paste CV text below.",
                    )
                }
                return@launch
            }
            val parsed = CvExtractor.extractFromBitmap(appContext, bmp)
            if (parsed != null && parsed.isPresent) {
                applyAndPersistCv(parsed)
            } else {
                _state.update {
                    it.copy(
                        isParsingCv = false,
                        cvError = "Could not read resume photo clearly. Try a sharper, well-lit image or paste CV text directly.",
                    )
                }
            }
        }
    }

    fun parseAndSaveCvFromText(text: String) {
        val clean = text.trim()
        if (clean.length < 20) {
            _state.update { it.copy(cvError = "Paste at least a short resume summary (20+ characters).") }
            return
        }
        _state.update { it.copy(isParsingCv = true, cvError = "") }
        scope.launch {
            val parsed = CvExtractor.extractFromText(appContext, clean)
            if (parsed != null && parsed.isPresent) {
                applyAndPersistCv(parsed)
            } else {
                _state.update {
                    it.copy(
                        isParsingCv = false,
                        cvError = "Failed to parse resume text. Check your API configuration in Settings and retry.",
                    )
                }
            }
        }
    }

    fun clearCv() {
        prefs.edit().remove(KEY_CV_PROFILE).apply()
        _state.update {
            it.copy(
                cvProfile = CvProfile(),
                cvGapReport = null,
                cvError = "",
            )
        }
    }

    private fun applyAndPersistCv(profile: CvProfile) {
        saveCvProfile(profile)
        _state.update { cur ->
            val company = CompanyRubricsCatalog.byId(cur.selectedCompanyId)
            cur.copy(
                cvProfile = profile,
                cvGapReport = InterviewParsers.analyzeCvGap(profile, company),
                isParsingCv = false,
                cvError = "",
            )
        }
    }

    // --- Live interview loop ---

    fun startInterview() {
        val snap = _state.value
        val company = if (snap.kind == InterviewKind.COMPANY_CV) {
            CompanyRubricsCatalog.byId(snap.selectedCompanyId)
        } else {
            null
        }
        _state.update {
            it.copy(
                screen = InterviewScreen.ROOM,
                exchanges = emptyList(),
                isThinking = true,
                hintRevealedForCurrent = false,
                scorecard = null,
                activeError = "",
            )
        }
        scope.launch {
            val (roundLabel, defaultTopic) = pickRoundPlan(snap, company, roundNumber = 1)
            val system = buildInterviewerSystemPrompt(snap, company)
            val prompt = buildNextQuestionPrompt(snap, company, roundNumber = 1, roundLabel = roundLabel, defaultTopic = defaultTopic, history = emptyList())
            val (raw, err) = callLlm(system, prompt)

            if (raw.isBlank() && err != null) {
                _state.update { it.copy(isThinking = false, activeError = err) }
                return@launch
            }

            val exchange = InterviewParsers.parseNextQuestionJson(raw, 1, roundLabel, defaultTopic)
                ?: buildFallbackQuestion(snap, company, 1, roundLabel, defaultTopic)

            _state.update {
                it.copy(
                    exchanges = listOf(exchange),
                    isThinking = false,
                    hintRevealedForCurrent = false,
                    activeError = "",
                )
            }
            saveActiveSession()
        }
    }

    fun revealHint() {
        _state.update { cur ->
            if (cur.exchanges.isEmpty() || cur.hintRevealedForCurrent) return@update cur
            val updated = cur.exchanges.toMutableList()
            val lastIdx = updated.lastIndex
            updated[lastIdx] = updated[lastIdx].copy(usedHint = true)
            cur.copy(exchanges = updated, hintRevealedForCurrent = true)
        }
        saveActiveSession()
    }

    fun submitAnswer(answer: String, codeAnswer: String = "") {
        val cleanAnswer = answer.trim()
        val cleanCode = codeAnswer.trim()
        if (cleanAnswer.isBlank() && cleanCode.isBlank()) return

        val snap = _state.value
        if (snap.isThinking || snap.exchanges.isEmpty()) return

        val currentIdx = snap.exchanges.lastIndex
        val current = snap.exchanges[currentIdx]
        val company = if (snap.kind == InterviewKind.COMPANY_CV) {
            CompanyRubricsCatalog.byId(snap.selectedCompanyId)
        } else {
            null
        }

        // Optimistically record the candidate's response while grading
        val withUserAnswer = snap.exchanges.toMutableList().apply {
            this[currentIdx] = current.copy(
                userAnswer = cleanAnswer,
                codeAnswer = cleanCode,
                usedHint = current.usedHint || snap.hintRevealedForCurrent,
            )
        }
        _state.update { it.copy(exchanges = withUserAnswer, isThinking = true, activeError = "", canRetryGrading = false) }

        scope.launch {
            val system = buildEvaluatorSystemPrompt(snap, company)
            val evalPrompt = buildEvaluationPrompt(snap, company, withUserAnswer, current.copy(userAnswer = cleanAnswer, codeAnswer = cleanCode))
            val (evalRaw, evalErr) = callLlm(system, evalPrompt)

            if (evalRaw.isBlank() && evalErr != null) {
                _state.update { it.copy(isThinking = false, activeError = evalErr, canRetryGrading = true) }
                return@launch
            }

            val eval = InterviewParsers.parseEvaluationJson(evalRaw) ?: InterviewParsers.EvalResult(
                score = 5,
                nailed = "Attempted a structured response.",
                missing = "State explicit time/space complexity, failure modes, and concrete engineering trade-offs.",
                idealAnswer = "Lead with assumptions, defend your architecture with quantitative bottlenecks, then trace edge cases.",
            )

            val gradedExchange = withUserAnswer[currentIdx].copy(
                scoreOutOf10 = eval.score,
                nailed = eval.nailed,
                missing = eval.missing,
                idealAnswer = eval.idealAnswer,
            )
            val gradedList = withUserAnswer.toMutableList().apply { this[currentIdx] = gradedExchange }

            val primaryRoundsDone = gradedList.count { !it.isFollowUp }
            val consecutiveFollowUps = gradedList.takeLastWhile { it.isFollowUp }.size
            val maxFollowUps = if (snap.mode == InterviewMode.BAR_RAISER) 2 else 1

            val triggerFollowUp = eval.followUpQuestion.isNotBlank() &&
                consecutiveFollowUps < maxFollowUps &&
                (eval.shouldFollowUp || (snap.mode == InterviewMode.BAR_RAISER && eval.score < 8))

            if (triggerFollowUp) {
                val followUp = InterviewExchange(
                    roundNumber = current.roundNumber,
                    roundLabel = "${current.roundLabel.substringBefore(" · Follow-up")} · Follow-up",
                    topicTag = eval.followUpTopic.ifBlank { current.topicTag },
                    isFollowUp = true,
                    question = eval.followUpQuestion,
                    hint = eval.followUpHint.ifBlank { "Defend your exact assumption, quantify the bottleneck, and cover one failure mode." },
                )
                _state.update {
                    it.copy(
                        exchanges = gradedList + followUp,
                        isThinking = false,
                        hintRevealedForCurrent = false,
                    )
                }
                saveActiveSession()
                return@launch
            }

            // If all primary rounds completed, transition directly to final scorecard
            if (primaryRoundsDone >= snap.totalRounds) {
                _state.update { it.copy(exchanges = gradedList) }
                saveActiveSession()
                generateAndPersistScorecard(snap.copy(exchanges = gradedList), company)
                return@launch
            }

            // Otherwise generate the next primary round question
            val nextRoundNum = primaryRoundsDone + 1
            val (nextLabel, nextTopic) = pickRoundPlan(snap, company, nextRoundNum)
            val nextSystem = buildInterviewerSystemPrompt(snap, company)
            val nextPrompt = buildNextQuestionPrompt(snap, company, nextRoundNum, nextLabel, nextTopic, gradedList)
            val (nextRaw, nextErr) = callLlm(nextSystem, nextPrompt)

            if (nextRaw.isBlank() && nextErr != null) {
                _state.update {
                    it.copy(
                        exchanges = gradedList,
                        isThinking = false,
                        activeError = nextErr,
                    )
                }
                saveActiveSession()
                return@launch
            }

            val nextExchange = InterviewParsers.parseNextQuestionJson(nextRaw, nextRoundNum, nextLabel, nextTopic)
                ?: buildFallbackQuestion(snap, company, nextRoundNum, nextLabel, nextTopic)

            _state.update {
                it.copy(
                    exchanges = gradedList + nextExchange,
                    isThinking = false,
                    hintRevealedForCurrent = false,
                    activeError = "",
                )
            }
            saveActiveSession()
        }
    }

    fun retryLastAnswerGrading() {
        val snap = _state.value
        val last = snap.exchanges.lastOrNull() ?: return
        if (last.userAnswer.isBlank() && last.codeAnswer.isBlank()) return
        submitAnswer(last.userAnswer, last.codeAnswer)
    }

    fun finishAndBuildScorecard() {
        val snap = _state.value
        if (snap.isThinking) return
        val company = if (snap.kind == InterviewKind.COMPANY_CV) {
            CompanyRubricsCatalog.byId(snap.selectedCompanyId)
        } else {
            null
        }
        if (snap.exchanges.isEmpty()) {
            _state.update { it.copy(screen = InterviewScreen.SETUP) }
            return
        }
        _state.update { it.copy(isThinking = true, activeError = "") }
        scope.launch {
            generateAndPersistScorecard(snap, company)
        }
    }

    private suspend fun generateAndPersistScorecard(snap: InterviewUiState, company: CompanyBlueprint?) {
        val evaluated = snap.exchanges.filter { it.scoreOutOf10 != null || it.userAnswer.isNotBlank() || it.codeAnswer.isNotBlank() }
        val system = buildScorecardSystemPrompt(snap, company)
        val prompt = buildScorecardPrompt(snap, company, evaluated.ifEmpty { snap.exchanges })
        val (raw, err) = callLlm(system, prompt)

        if (raw.isBlank() && err != null) {
            CheviLogger.w(TAG, "Scorecard LLM unavailable, using deterministic fallback: $err")
        }

        val scorecard = InterviewParsers.parseScorecardJson(
            rawJson = raw,
            fallbackExchanges = evaluated.ifEmpty { snap.exchanges },
            company = company,
        )
        val title = when (snap.kind) {
            InterviewKind.COMPANY_CV -> company?.name ?: "Company Mock"
            InterviewKind.SUBJECT_DEEP -> snap.selectedSubjects.take(2).joinToString(" & ").ifBlank { "Subject Deep Dive" }
        }
        val record = InterviewRecord(
            id = System.currentTimeMillis(),
            timestampMs = System.currentTimeMillis(),
            title = title,
            kind = snap.kind,
            mode = snap.mode,
            difficulty = snap.difficulty,
            overallScore = scorecard.overallScore,
            verdict = scorecard.verdict,
            weakTopics = scorecard.weakTopics.map { it.topic },
            techDepth = scorecard.techDepth,
            problemSolving = scorecard.problemSolving,
            cvDefense = scorecard.cvDefense,
            communication = scorecard.communication,
            companyFit = scorecard.companyFit,
            summaryFeedback = scorecard.summaryFeedback,
            cvImprovements = scorecard.cvImprovements,
            nextSteps = scorecard.nextSteps,
            exchanges = snap.exchanges,
            language = snap.preferredLanguage,
        )
        val updatedHistory = (listOf(record) + _state.value.history).take(MAX_HISTORY)
        saveHistory(updatedHistory)
        clearActiveSession()

        _state.update {
            it.copy(
                screen = InterviewScreen.REPORT,
                isThinking = false,
                scorecard = scorecard,
                history = updatedHistory,
                activeError = "",
                canRetryGrading = false,
            )
        }
    }

    fun resetSession() {
        clearActiveSession()
        _state.update {
            it.copy(
                screen = InterviewScreen.HUB,
                exchanges = emptyList(),
                isThinking = false,
                hintRevealedForCurrent = false,
                scorecard = null,
                activeError = "",
            )
        }
    }

    fun loadHistory() {
        _state.update { it.copy(history = readHistoryFromPrefs()) }
    }

    // --- Prompt Engineering (Staff / Bar-Raiser calibration) ---

    private fun pickRoundPlan(
        snap: InterviewUiState,
        company: CompanyBlueprint?,
        roundNumber: Int,
    ): Pair<String, String> {
        if (snap.kind == InterviewKind.COMPANY_CV && company != null) {
            val roundSpec = company.rounds.getOrNull((roundNumber - 1) % company.rounds.size.coerceAtLeast(1))
            val topicSpec = company.topicWeights.getOrNull((roundNumber - 1) % company.topicWeights.size.coerceAtLeast(1))
            val label = roundSpec?.name ?: "Round $roundNumber"
            val topic = topicSpec?.topic ?: roundSpec?.focusType ?: "Technical Depth"
            return label to topic
        }
        val subjects = snap.selectedSubjects.toList().ifEmpty { listOf("Java Programming", "Data Structures & Algorithms") }
        val subject = subjects[(roundNumber - 1) % subjects.size]
        val angle = when {
            roundNumber <= 2 -> "Internals & Edge Cases"
            roundNumber <= 4 -> "Debugging & Trade-offs"
            else -> "Architecture & Optimization"
        }
        return "Round $roundNumber · $angle" to subject
    }

    private fun buildInterviewerSystemPrompt(snap: InterviewUiState, company: CompanyBlueprint?): String = buildString {
        appendLine("You are a Principal Engineer and former Bar-Raiser conducting a real technical interview.")
        appendLine("Mode: ${snap.mode.label} — ${snap.mode.subtitle}")
        appendLine("Difficulty bar: ${snap.difficulty.label}.")
        if (!snap.preferredLanguage.equals("English", ignoreCase = true)) {
            appendLine("Interview language: ${snap.preferredLanguage}. Ask questions and speak naturally in ${snap.preferredLanguage} (keep code keywords, APIs, data structures, and technical terms in crisp English).")
        }
        when (snap.difficulty) {
            InterviewDifficulty.FRESHER ->
                appendLine("Calibrate for strong CS fundamentals, code tracing, edge cases, and genuine ownership of student projects — no unreasonable staff-only cloud trivia.")
            InterviewDifficulty.INTERMEDIATE ->
                appendLine("Calibrate for SDE-1/Mid hiring bar: complexity analysis, concurrency/memory basics, schema & API trade-offs, and debugging real bugs.")
            InterviewDifficulty.HARD ->
                appendLine("Calibrate for SDE-2 bar: deep runtime internals, distributed failure modes, locking/isolation levels, tail latency, backpressure, and production incidents.")
            InterviewDifficulty.FAANG_BAR ->
                appendLine("Calibrate for ruthless FAANG Bar-Raiser rigor: ambiguous constraints, adversarial inputs, quantitative reasoning, exact complexity proofs, and zero tolerance for hand-waving.")
        }
        if (snap.mode == InterviewMode.BAR_RAISER) {
            appendLine("You are relentless: expose hidden assumptions, challenge buzzwords, and force concrete mechanics over textbook slogans.")
        }
        if (company != null) {
            appendLine("\nTarget Company: ${company.name}")
            appendLine("Hiring Bar: ${company.hiringBar}")
            appendLine("Culture/Eval Framework: ${company.cultureFramework}")
            if (company.redFlags.isNotEmpty()) {
                appendLine("Red Flags You Watch For: ${company.redFlags.joinToString(" | ")}")
            }
        }
        appendLine("\nSTRICT ANTI-FLUFF RULES:")
        appendLine("- NEVER ask shallow textbook definitions such as 'What is polymorphism?', 'Define DBMS', 'Explain ACID', or 'What is a deadlock?'.")
        appendLine("- Every question MUST force applied engineering reasoning, concrete trade-offs, a debugging scenario, complexity proof, or direct defense of the candidate's own system.")
        appendLine("- Keep the question crisp and realistic (2-5 sentences), as spoken by a sharp human interviewer.")
        appendLine("- Return ONLY a valid JSON object with NO markdown fences.")
    }

    private fun buildNextQuestionPrompt(
        snap: InterviewUiState,
        company: CompanyBlueprint?,
        roundNumber: Int,
        roundLabel: String,
        defaultTopic: String,
        history: List<InterviewExchange>,
    ): String = buildString {
        appendLine("Generate the NEXT interview question for Round $roundNumber of ${snap.totalRounds}.")
        appendLine("Planned Round Label: $roundLabel")
        appendLine("Target Topic: $defaultTopic")

        if (company != null) {
            val roundSpec = company.rounds.getOrNull((roundNumber - 1) % company.rounds.size.coerceAtLeast(1))
            if (roundSpec != null) {
                appendLine("Round Blueprint: ${roundSpec.focusType} · ${roundSpec.durationMinutes} min — ${roundSpec.description}")
            }
            appendLine("\nCOMPANY TOPIC WEIGHTS:")
            company.topicWeights.forEach { tw ->
                appendLine("- ${tw.topic}: ${tw.weightPercent}%")
            }
            if (company.sampleToughQuestions.isNotEmpty()) {
                appendLine("\nQUALITY BENCHMARK EXAMPLES (do NOT copy verbatim; match this sharpness):")
                company.sampleToughQuestions.take(3).forEach { appendLine("- $it") }
            }
        } else {
            appendLine("\nSELECTED DEEP-DIVE SUBJECTS: ${snap.selectedSubjects.joinToString(", ")}")
        }

        if (snap.kind == InterviewKind.COMPANY_CV && snap.cvProfile.isPresent) {
            appendLine("\nCANDIDATE CV — GRILL DIRECTLY ON THEIR OWN PROJECTS, STACK, & CLAIMS:")
            appendCvContext(snap.cvProfile, snap.cvGapReport)
            if (roundNumber == 1 || roundNumber % 2 == 0) {
                appendLine("PRIORITY: Anchor this question directly in one of the candidate's named projects, internships, or stack claims above — probe their architecture, scaling limits, failure modes, and why they rejected alternatives.")
            }
        }

        if (history.isNotEmpty()) {
            appendLine("\nPREVIOUS EXCHANGES (DO NOT REPEAT OR OVERLAP THESE QUESTIONS):")
            history.forEachIndexed { idx, ex ->
                val ansPreview = (ex.userAnswer + " " + ex.codeAnswer).trim().take(180)
                appendLine("${idx + 1}. [${ex.topicTag}] Q: ${ex.question}")
                if (ansPreview.isNotBlank()) appendLine("   Candidate (${ex.scoreOutOf10 ?: "?"}/10): $ansPreview")
            }
        }

        appendLine("\nReturn ONLY valid JSON:")
        appendLine("""{"round_label":"$roundLabel","topic_tag":"specific topic tag","question":"sharp realistic question","hint":"one concise strategic nudge without giving away the answer","is_follow_up":false}""")
    }

    private fun buildEvaluatorSystemPrompt(snap: InterviewUiState, company: CompanyBlueprint?): String = buildString {
        appendLine("You are a calibrated Staff Engineer and Bar-Raiser scoring a candidate's answer strictly.")
        appendLine("Difficulty Bar: ${snap.difficulty.label} | Mode: ${snap.mode.label}.")
        if (!snap.preferredLanguage.equals("English", ignoreCase = true)) {
            appendLine("Write nailed/missing/ideal_answer/follow_up_question in ${snap.preferredLanguage} while keeping technical/code terms in crisp English.")
        }
        if (company != null) {
            appendLine("Company Rubric: ${company.name} — ${company.hiringBar} (${company.cultureFramework}).")
            if (company.redFlags.isNotEmpty()) {
                appendLine("Penalize these red flags explicitly: ${company.redFlags.joinToString(" | ")}.")
            }
        }
        appendLine("Scoring rubric (0-10):")
        appendLine("- 9-10: Staff-grade precision, quantitative bounds, edge cases, failure modes, and trade-offs nailed unprompted.")
        appendLine("- 7-8: Solid hireable answer covering core mechanics with minor gaps.")
        appendLine("- 5-6: Surface-level/textbook correct but missing complexity, failure modes, concurrency, or concrete defense.")
        appendLine("- 0-4: Incorrect, vague, buzzword-heavy, or dodges the core engineering constraint.")
        if (snap.mode == InterviewMode.BAR_RAISER) {
            appendLine("Set should_follow_up=true whenever the answer is below 8/10, makes an unjustified claim, skips complexity/failure modes, or deserves a harder pushback.")
        } else {
            appendLine("Set should_follow_up=true ONLY when a sharp follow-up genuinely probes an obvious gap or unbacked claim in the candidate's answer.")
        }
        appendLine("Return ONLY a valid JSON object (no markdown fences).")
    }

    private fun buildEvaluationPrompt(
        snap: InterviewUiState,
        company: CompanyBlueprint?,
        history: List<InterviewExchange>,
        current: InterviewExchange,
    ): String = buildString {
        appendLine("Evaluate the candidate's answer to Round ${current.roundNumber} (${current.roundLabel}).")
        appendLine("Topic: ${current.topicTag}")
        appendLine("Question asked: ${current.question}")
        if (current.usedHint) appendLine("Note: Candidate revealed the hint before answering (reflect slight independence penalty if warranted).")
        appendLine("\nCandidate verbal/text answer:\n${current.userAnswer.ifBlank { "(none)" }}")
        if (current.codeAnswer.isNotBlank()) {
            appendLine("\nCandidate code/pseudocode:\n${current.codeAnswer}")
        }
        if (snap.kind == InterviewKind.COMPANY_CV && snap.cvProfile.isPresent) {
            appendLine("\nCandidate CV snapshot (check for consistency with claimed projects/metrics):")
            appendCvContext(snap.cvProfile, null, maxRawChars = 1600)
        }
        if (company != null) {
            appendLine("\nWatch for ${company.name}'s focus weights: ${company.topicWeights.take(4).joinToString { "${it.topic} (${it.weightPercent}%)" }}")
        }
        appendLine("Prior questions count: ${history.size}.")
        appendLine("\nReturn ONLY valid JSON:")
        appendLine("""{"score":0,"nailed":"specific technical points they got right","missing":"exact gaps, edge cases, complexity, or failure modes missed","ideal_answer":"crisp, senior-grade model answer in 4-6 punchy sentences (include complexity/trade-offs)","should_follow_up":false,"follow_up_topic":"specific sub-topic","follow_up_question":"sharp probing follow-up referencing their exact answer claim, or empty string","follow_up_hint":"concise strategic nudge"}""")
    }

    private fun buildScorecardSystemPrompt(snap: InterviewUiState, company: CompanyBlueprint?): String = buildString {
        appendLine("You are writing the final hiring committee debrief packet after a technical interview.")
        appendLine("Difficulty Bar: ${snap.difficulty.label} | Mode: ${snap.mode.label}.")
        if (!snap.preferredLanguage.equals("English", ignoreCase = true)) {
            appendLine("Write summary_feedback, weak topic reasons, cv_improvements, and next_steps in ${snap.preferredLanguage} (keep technical/code terms in crisp English and verdict in English).")
        }
        if (company != null) {
            appendLine("Committee Target: ${company.name} — ${company.hiringBar} (${company.cultureFramework}).")
        }
        appendLine("Be brutally honest, constructive, and specific. Never inflate scores.")
        appendLine("Verdict MUST be one of: \"Strong Hire\", \"Hire\", \"Lean Hire\", \"Lean No Hire\", \"No Hire\".")
        appendLine("Return ONLY a valid JSON object (no markdown fences).")
    }

    private fun buildScorecardPrompt(
        snap: InterviewUiState,
        company: CompanyBlueprint?,
        exchanges: List<InterviewExchange>,
    ): String = buildString {
        appendLine("INTERVIEW TRANSCRIPT SUMMARY:")
        exchanges.forEachIndexed { i, ex ->
            appendLine("Turn ${i + 1} [${ex.roundLabel} | ${ex.topicTag} | Score: ${ex.scoreOutOf10 ?: "unscored"}/10${if (ex.usedHint) " | USED HINT" else ""}]")
            appendLine("Q: ${ex.question}")
            appendLine("A: ${ex.userAnswer.take(600)}")
            if (ex.codeAnswer.isNotBlank()) appendLine("Code: ${ex.codeAnswer.take(400)}")
            if (ex.missing.isNotBlank()) appendLine("Gaps noted: ${ex.missing}")
            appendLine()
        }
        if (snap.kind == InterviewKind.COMPANY_CV && snap.cvProfile.isPresent) {
            appendLine("CANDIDATE CV CONTEXT:")
            appendCvContext(snap.cvProfile, snap.cvGapReport, maxRawChars = 1500)
        }
        if (company != null) {
            appendLine("Company expectations: ${company.cvExpectations.joinToString(" | ")}")
            appendLine("Company red flags: ${company.redFlags.joinToString(" | ")}")
        }
        appendLine("\nReturn ONLY valid JSON (overall_score is 0.0-10.0; all 5 axis scores are integers 0-100):")
        appendLine("""{"verdict":"Strong Hire|Hire|Lean Hire|Lean No Hire|No Hire","overall_score":0.0,"tech_depth":0,"problem_solving":0,"cv_defense":0,"communication":0,"company_fit":0,"summary_feedback":"honest 3-4 sentence hiring committee calibration","weak_topics":[{"topic":"exact topic name","reason":"why it cost points","learn_query":"2-4 keyword search query for CS curriculum"}],"cv_improvements":["specific actionable resume bullet upgrade"],"next_steps":["concrete next practice step"]}""")
    }

    private fun StringBuilder.appendCvContext(
        cv: CvProfile,
        gap: CvGapReport?,
        maxRawChars: Int = 3200,
    ) {
        if (cv.candidateName.isNotBlank()) appendLine("Name: ${cv.candidateName}")
        if (cv.degree.isNotBlank()) appendLine("Education: ${cv.degree}")
        if (cv.skills.isNotEmpty()) appendLine("Skills: ${cv.skills.joinToString(", ")}")
        if (cv.projects.isNotEmpty()) {
            appendLine("Projects:")
            cv.projects.forEach { p ->
                appendLine("- ${p.name} [${p.techStack}]: ${p.summary}")
                if (p.likelyGrillQuestion.isNotBlank()) {
                    appendLine("  (Prime grill angle: ${p.likelyGrillQuestion})")
                }
            }
        }
        if (cv.internships.isNotEmpty()) {
            appendLine("Experience/Internships: ${cv.internships.joinToString(" | ")}")
        }
        if (cv.achievements.isNotEmpty()) {
            appendLine("Achievements: ${cv.achievements.joinToString(" | ")}")
        }
        if (gap != null && gap.missingGaps.isNotEmpty()) {
            appendLine("Detected CV gaps vs rubric: ${gap.missingGaps.joinToString(" | ")}")
        }
        if (cv.projects.isEmpty() && cv.rawText.isNotBlank()) {
            appendLine("Raw Resume Excerpt:\n${cv.rawText.take(maxRawChars)}")
        }
    }

    private fun buildFallbackQuestion(
        snap: InterviewUiState,
        company: CompanyBlueprint?,
        roundNumber: Int,
        roundLabel: String,
        defaultTopic: String,
    ): InterviewExchange {
        val projectHook = if (snap.kind == InterviewKind.COMPANY_CV) {
            snap.cvProfile.projects.getOrNull((roundNumber - 1) % snap.cvProfile.projects.size.coerceAtLeast(1))
        } else {
            null
        }
        val question = when {
            projectHook != null && projectHook.likelyGrillQuestion.isNotBlank() -> projectHook.likelyGrillQuestion
            projectHook != null ->
                "Walk me through the hardest bottleneck in '${projectHook.name}' (${projectHook.techStack.ifBlank { "your stack" }}). If traffic spiked 10x tomorrow and one dependency started timing out, what breaks first and how do you degrade gracefully?"
            company != null && company.sampleToughQuestions.isNotEmpty() ->
                company.sampleToughQuestions[(roundNumber - 1) % company.sampleToughQuestions.size]
            else ->
                "Suppose a production service built around $defaultTopic begins showing p99 latency spikes and intermittent timeouts under peak load. Walk through your exact hypothesis tree, measurements, root-cause isolation, and long-term fix with complexity trade-offs."
        }
        return InterviewExchange(
            roundNumber = roundNumber,
            roundLabel = roundLabel,
            topicTag = defaultTopic,
            isFollowUp = false,
            question = question,
            hint = "Start with constraints and bottlenecks, quantify complexity/scale, then walk through one concrete failure mode.",
        )
    }

    // --- LLM bridge ---

    private suspend fun callLlm(systemPrompt: String, userPrompt: String): Pair<String, String?> {
        val settings = SettingsStore.get(appContext).current()
        val usage = UsageTracker.get(appContext).usage.value
        val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
        val sb = StringBuilder()
        var errMsg: String? = null

        runCatching {
            RoutingLlmClient().streamTurn(
                messages = JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)),
                systemPrompt = systemPrompt,
                tools = JSONArray(),
                settings = settings,
                requestContext = reqCtx,
            ).collect { ev ->
                when (ev) {
                    is LlmStreamEvent.TextDelta -> sb.append(ev.text)
                    is LlmStreamEvent.Error -> errMsg = ev.message
                    else -> Unit
                }
            }
        }.onFailure { err ->
            errMsg = err.message ?: "Network or LLM request failed."
            CheviLogger.e(TAG, "InterviewStore callLlm failed", err)
        }

        if (sb.isNotEmpty()) {
            UsageTracker.get(appContext).recordTurn(1000L, addRequest = true)
        }
        return sb.toString().trim() to errMsg
    }

    // --- Persistence ---

    private fun saveCvProfile(cv: CvProfile) {
        runCatching {
            val projectsArr = JSONArray()
            cv.projects.forEach { p ->
                projectsArr.put(
                    JSONObject()
                        .put("name", p.name)
                        .put("tech_stack", p.techStack)
                        .put("summary", p.summary)
                        .put("likely_grill_question", p.likelyGrillQuestion),
                )
            }
            val obj = JSONObject()
                .put("raw_text", cv.rawText)
                .put("candidate_name", cv.candidateName)
                .put("degree", cv.degree)
                .put("skills", JSONArray(cv.skills))
                .put("projects", projectsArr)
                .put("internships", JSONArray(cv.internships))
                .put("achievements", JSONArray(cv.achievements))
                .put("parsed_source", cv.parsedSource)
            prefs.edit().putString(KEY_CV_PROFILE, obj.toString()).apply()
        }.onFailure { err ->
            CheviLogger.w(TAG, "Failed to persist CvProfile", err)
        }
    }

    private fun loadCvProfile(): CvProfile {
        val raw = prefs.getString(KEY_CV_PROFILE, null)?.takeIf { it.isNotBlank() } ?: return CvProfile()
        return InterviewParsers.parseCvJson(raw, rawTextFallback = "", source = "") ?: CvProfile()
    }

    private fun saveHistory(records: List<InterviewRecord>) {
        runCatching {
            val arr = JSONArray()
            records.take(MAX_HISTORY).forEach { r ->
                val exArr = JSONArray()
                r.exchanges.take(20).forEach { ex ->
                    exArr.put(
                        JSONObject()
                            .put("round_number", ex.roundNumber)
                            .put("round_label", ex.roundLabel)
                            .put("topic_tag", ex.topicTag)
                            .put("is_follow_up", ex.isFollowUp)
                            .put("question", ex.question)
                            .put("user_answer", ex.userAnswer)
                            .put("code_answer", ex.codeAnswer)
                            .put("used_hint", ex.usedHint)
                            .put("score", ex.scoreOutOf10 ?: -1)
                            .put("nailed", ex.nailed)
                            .put("missing", ex.missing)
                            .put("ideal_answer", ex.idealAnswer),
                    )
                }
                arr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("timestamp_ms", r.timestampMs)
                        .put("title", r.title)
                        .put("kind", r.kind.name)
                        .put("mode", r.mode.name)
                        .put("difficulty", r.difficulty.name)
                        .put("overall_score", r.overallScore)
                        .put("verdict", r.verdict)
                        .put("weak_topics", JSONArray(r.weakTopics))
                        .put("tech_depth", r.techDepth)
                        .put("problem_solving", r.problemSolving)
                        .put("cv_defense", r.cvDefense)
                        .put("communication", r.communication)
                        .put("company_fit", r.companyFit)
                        .put("summary_feedback", r.summaryFeedback)
                        .put("cv_improvements", JSONArray(r.cvImprovements))
                        .put("next_steps", JSONArray(r.nextSteps))
                        .put("language", r.language)
                        .put("exchanges", exArr),
                )
            }
            prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        }.onFailure { err ->
            CheviLogger.w(TAG, "Failed to persist interview history", err)
        }
    }

    private fun readHistoryFromPrefs(): List<InterviewRecord> {
        val raw = prefs.getString(KEY_HISTORY, null)?.takeIf { it.isNotBlank() } ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val weakArr = o.optJSONArray("weak_topics") ?: JSONArray()
                val weak = (0 until weakArr.length()).mapNotNull {
                    weakArr.optString(it).trim().takeIf { s -> s.isNotBlank() }
                }
                val cvImpArr = o.optJSONArray("cv_improvements") ?: JSONArray()
                val cvImps = (0 until cvImpArr.length()).mapNotNull {
                    cvImpArr.optString(it).trim().takeIf { s -> s.isNotBlank() }
                }
                val nextArr = o.optJSONArray("next_steps") ?: JSONArray()
                val nextSteps = (0 until nextArr.length()).mapNotNull {
                    nextArr.optString(it).trim().takeIf { s -> s.isNotBlank() }
                }
                val exArr = o.optJSONArray("exchanges") ?: JSONArray()
                val exchanges = buildList {
                    for (idx in 0 until exArr.length()) {
                        val eo = exArr.optJSONObject(idx) ?: continue
                        val sc = eo.optInt("score", -1).takeIf { it in 0..10 }
                        add(
                            InterviewExchange(
                                roundNumber = eo.optInt("round_number", idx + 1),
                                roundLabel = eo.optString("round_label", "Round ${idx + 1}"),
                                topicTag = eo.optString("topic_tag", "Technical"),
                                isFollowUp = eo.optBoolean("is_follow_up", false),
                                question = eo.optString("question", ""),
                                userAnswer = eo.optString("user_answer", ""),
                                codeAnswer = eo.optString("code_answer", ""),
                                usedHint = eo.optBoolean("used_hint", false),
                                scoreOutOf10 = sc,
                                nailed = eo.optString("nailed", ""),
                                missing = eo.optString("missing", ""),
                                idealAnswer = eo.optString("ideal_answer", ""),
                            ),
                        )
                    }
                }
                InterviewRecord(
                    id = o.optLong("id", System.currentTimeMillis()),
                    timestampMs = o.optLong("timestamp_ms", 0L),
                    title = o.optString("title", "Mock Interview"),
                    kind = runCatching { InterviewKind.valueOf(o.optString("kind", "")) }.getOrDefault(InterviewKind.COMPANY_CV),
                    mode = runCatching { InterviewMode.valueOf(o.optString("mode", "")) }.getOrDefault(InterviewMode.REAL_MOCK),
                    difficulty = runCatching { InterviewDifficulty.valueOf(o.optString("difficulty", "")) }.getOrDefault(InterviewDifficulty.INTERMEDIATE),
                    overallScore = o.optDouble("overall_score", 0.0).coerceIn(0.0, 10.0),
                    verdict = o.optString("verdict", "Lean Hire"),
                    weakTopics = weak,
                    techDepth = o.optInt("tech_depth", 0),
                    problemSolving = o.optInt("problem_solving", 0),
                    cvDefense = o.optInt("cv_defense", 0),
                    communication = o.optInt("communication", 0),
                    companyFit = o.optInt("company_fit", 0),
                    summaryFeedback = o.optString("summary_feedback", ""),
                    cvImprovements = cvImps,
                    nextSteps = nextSteps,
                    exchanges = exchanges,
                    language = o.optString("language", "English").ifBlank { "English" },
                )
            }.sortedByDescending { it.timestampMs }.take(MAX_HISTORY)
        }.getOrDefault(emptyList())
    }

    private fun saveActiveSession() {
        val snap = _state.value
        if (snap.screen != InterviewScreen.ROOM || snap.exchanges.isEmpty()) {
            clearActiveSession()
            return
        }
        runCatching {
            val exArr = JSONArray()
            snap.exchanges.take(25).forEach { ex ->
                exArr.put(
                    JSONObject()
                        .put("round_number", ex.roundNumber)
                        .put("round_label", ex.roundLabel)
                        .put("topic_tag", ex.topicTag)
                        .put("is_follow_up", ex.isFollowUp)
                        .put("question", ex.question)
                        .put("hint", ex.hint)
                        .put("user_answer", ex.userAnswer)
                        .put("code_answer", ex.codeAnswer)
                        .put("used_hint", ex.usedHint)
                        .put("score", ex.scoreOutOf10 ?: -1)
                        .put("nailed", ex.nailed)
                        .put("missing", ex.missing)
                        .put("ideal_answer", ex.idealAnswer),
                )
            }
            val root = JSONObject()
                .put("kind", snap.kind.name)
                .put("company_id", snap.selectedCompanyId)
                .put("subjects", JSONArray(snap.selectedSubjects.toList()))
                .put("mode", snap.mode.name)
                .put("difficulty", snap.difficulty.name)
                .put("total_rounds", snap.totalRounds)
                .put("language", snap.preferredLanguage)
                .put("hint_revealed", snap.hintRevealedForCurrent)
                .put("exchanges", exArr)
            prefs.edit().putString(KEY_ACTIVE_SESSION, root.toString()).apply()
        }.onFailure { err ->
            CheviLogger.w(TAG, "Failed saving active interview session", err)
        }
    }

    private fun clearActiveSession() {
        prefs.edit().remove(KEY_ACTIVE_SESSION).apply()
    }

    private fun restoreActiveSession(base: InterviewUiState): InterviewUiState {
        val raw = prefs.getString(KEY_ACTIVE_SESSION, null)?.takeIf { it.isNotBlank() } ?: return base
        return runCatching {
            val o = JSONObject(raw)
            val exArr = o.optJSONArray("exchanges") ?: return base
            val exchanges = (0 until exArr.length()).mapNotNull { idx ->
                val eo = exArr.optJSONObject(idx) ?: return@mapNotNull null
                val q = eo.optString("question", "").trim()
                if (q.isBlank()) return@mapNotNull null
                InterviewExchange(
                    roundNumber = eo.optInt("round_number", idx + 1),
                    roundLabel = eo.optString("round_label", "Round ${idx + 1}"),
                    topicTag = eo.optString("topic_tag", "Technical"),
                    isFollowUp = eo.optBoolean("is_follow_up", false),
                    question = q,
                    hint = eo.optString("hint", ""),
                    userAnswer = eo.optString("user_answer", ""),
                    codeAnswer = eo.optString("code_answer", ""),
                    usedHint = eo.optBoolean("used_hint", false),
                    scoreOutOf10 = eo.optInt("score", -1).takeIf { it in 0..10 },
                    nailed = eo.optString("nailed", ""),
                    missing = eo.optString("missing", ""),
                    idealAnswer = eo.optString("ideal_answer", ""),
                )
            }
            if (exchanges.isEmpty()) return base
            val companyId = o.optString("company_id", base.selectedCompanyId)
            val subArr = o.optJSONArray("subjects") ?: JSONArray()
            val subjects = (0 until subArr.length()).mapNotNull { subArr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
            val gap = if (base.cvProfile.isPresent) InterviewParsers.analyzeCvGap(base.cvProfile, CompanyRubricsCatalog.byId(companyId)) else null
            base.copy(
                screen = InterviewScreen.ROOM,
                kind = runCatching { InterviewKind.valueOf(o.optString("kind", "")) }.getOrDefault(base.kind),
                selectedCompanyId = companyId,
                cvGapReport = gap,
                selectedSubjects = if (subjects.isNotEmpty()) subjects else base.selectedSubjects,
                mode = runCatching { InterviewMode.valueOf(o.optString("mode", "")) }.getOrDefault(base.mode),
                difficulty = runCatching { InterviewDifficulty.valueOf(o.optString("difficulty", "")) }.getOrDefault(base.difficulty),
                totalRounds = o.optInt("total_rounds", base.totalRounds).coerceIn(3, 12),
                preferredLanguage = o.optString("language", base.preferredLanguage).ifBlank { base.preferredLanguage },
                hintRevealedForCurrent = o.optBoolean("hint_revealed", false),
                exchanges = exchanges,
            )
        }.getOrDefault(base)
    }

    companion object {
        private const val TAG = "InterviewStore"
        private const val PREFS_NAME = "loom_interview_store"
        private const val KEY_CV_PROFILE = "cv_profile_json"
        private const val KEY_HISTORY = "interview_history_json"
        private const val KEY_ACTIVE_SESSION = "active_session_json"
        private const val KEY_TOTAL_ROUNDS = "interview_total_rounds"
        private const val KEY_LANG = "interview_language"
        private const val MAX_HISTORY = 30

        @Volatile
        private var instance: InterviewStore? = null

        fun get(context: Context): InterviewStore =
            instance ?: synchronized(this) {
                instance ?: InterviewStore(context).also { instance = it }
            }
    }
}
