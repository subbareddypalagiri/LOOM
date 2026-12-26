package com.chevi.app.learn

import android.content.Context
import android.content.SharedPreferences
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class LearnChapter(
    val number: Int,
    val title: String,
    val keyTopics: String = "",
    val completed: Boolean = false,
)

data class StudentNote(
    val id: Long,
    val chapterNumber: Int,
    val chapterTitle: String,
    val text: String,
    val createdMs: Long,
)

data class LearnBoardState(
    val courseTitle: String = "",
    val preferredLanguage: String = "Telugu",
    val chapters: List<LearnChapter> = emptyList(),
    val currentChapterNumber: Int = 1,
    val lessonTitle: String = "",
    val boardPoints: List<String> = emptyList(),
    val liveExampleCode: String = "",
    val exampleWalkthrough: String = "",
    val diagramTitle: String = "",
    val diagramFlow: String = "",
    val diagramImagePath: String = "",
    val diagramImageUrl: String = "",
    val diagramCaption: String = "",
    val internetSummary: String = "",
    val isFetchingDiagram: Boolean = false,
    val studentNotes: List<StudentNote> = emptyList(),
    val updatedAtMs: Long = 0L,
)

data class FetchedDiagramInfo(
    val imageUrl: String,
    val caption: String,
    val summary: String,
)

/**
 * Parses chapter syllabi, box-and-arrow diagrams, and Wikimedia Commons / Wikipedia
 * visual diagrams for Loom's "Learn Anything" student mentor & Teacher Notepad.
 */
object LearnAnythingParser {

    fun parseChapterList(raw: String): List<LearnChapter> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()

        // Try JSON array first if LLM passed structured strings/objects
        if (trimmed.startsWith("[")) {
            val parsed = runCatching {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).mapNotNull { i ->
                    when (val el = arr.get(i)) {
                        is JSONObject -> {
                            val title = el.optString("title").trim()
                            if (title.isBlank()) null
                            else LearnChapter(
                                number = el.optInt("number", i + 1),
                                title = stripChapterPrefix(title),
                                keyTopics = el.optString("topics", el.optString("key_topics", "")).trim(),
                            )
                        }
                        else -> {
                            val title = el.toString().trim()
                            if (title.isBlank()) null
                            else LearnChapter(number = i + 1, title = stripChapterPrefix(title))
                        }
                    }
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed.mapIndexed { idx, ch -> ch.copy(number = idx + 1) }
        }

        val delimiter = when {
            "\n" in trimmed -> Regex("\\r?\\n")
            "|" in trimmed -> Regex("\\|")
            ";" in trimmed -> Regex(";")
            else -> Regex(",")
        }
        val items = trimmed.split(delimiter)
            .map { stripChapterPrefix(it) }
            .filter { it.isNotBlank() }
        return items.mapIndexed { idx, title ->
            val parts = title.split(":", limit = 2)
            if (parts.size == 2 && parts[0].trim().length in 3..48 && parts[1].trim().length > 6) {
                LearnChapter(number = idx + 1, title = parts[0].trim(), keyTopics = parts[1].trim())
            } else {
                LearnChapter(number = idx + 1, title = title)
            }
        }
    }

    private fun stripChapterPrefix(raw: String): String =
        raw.trim()
            .replace(Regex("^(?:chapter|ch|module|unit|lesson)\\s*\\d+\\s*[:.\\-]?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^\\d+\\s*[).:\\-]+\\s*"), "")
            .trim()

    fun parseBoardPoints(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()
        if (trimmed.startsWith("[")) {
            val arrList = runCatching {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).trim().takeIf { it.isNotBlank() } }
            }.getOrNull()
            if (!arrList.isNullOrEmpty()) return arrList
        }
        val sep = if ("\n" in trimmed) Regex("\\r?\\n") else Regex("\\s*\\|\\s*")
        return trimmed.split(sep)
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.isNotBlank() }
    }

    /**
     * Turns LLM diagram strings like:
     *   "Java File (.java) -> javac Compiler -> Bytecode (.class) -> JVM -> Output"
     * or multi-branch lines separated by ';' or '\n' into step chains for Canvas drawing.
     */
    fun parseDiagramFlows(raw: String): List<List<String>> {
        val clean = raw.trim()
        if (clean.isBlank()) return emptyList()
        val lines = clean.split(Regex("\\r?\\n|;"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val arrowRegex = Regex("\\s*(?:-->|->|=>|→|\\|)\\s*")
        return lines.mapNotNull { line ->
            val nodes = line.split(arrowRegex)
                .map { it.trim().removeSurrounding("[", "]").removeSurrounding("(", ")").trim() }
                .filter { it.isNotBlank() }
            nodes.takeIf { it.isNotEmpty() }
        }.take(6)
    }

    fun parseWikimediaDiagramJson(rawJson: String): FetchedDiagramInfo? {
        return runCatching {
            val pages = JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            var best: FetchedDiagramInfo? = null
            var bestScore = -1
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").removePrefix("File:").trim()
                val ii = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = ii.optString("mime").lowercase()
                val thumbUrl = ii.optString("thumburl").ifBlank { ii.optString("url") }.trim()
                if (thumbUrl.isBlank()) continue
                if ("svg" in thumbUrl.lowercase() && ii.optString("thumburl").isBlank()) continue
                if (!("image/" in mime)) continue
                val low = "$title $thumbUrl".lowercase()
                if ("logo" in low || "icon" in low || "flag" in low) continue
                val score = (if ("diagram" in low || "architecture" in low || "flowchart" in low) 10 else 0) +
                    (if ("png" in low || "jpg" in low || "jpeg" in low) 5 else 0)
                if (score > bestScore) {
                    bestScore = score
                    best = FetchedDiagramInfo(
                        imageUrl = thumbUrl,
                        caption = title.substringBeforeLast('.').replace('_', ' ').take(90),
                        summary = "",
                    )
                }
            }
            best
        }.getOrNull()
    }

    fun parseWikipediaExtractJson(rawJson: String): FetchedDiagramInfo? {
        return runCatching {
            val pages = JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            var bestExtract = ""
            var bestTitle = ""
            var bestThumb = ""
            var bestScore = -1
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").trim()
                val extract = page.optString("extract").trim()
                val thumb = page.optJSONObject("thumbnail")?.optString("source").orEmpty().trim()
                val score = (if (thumb.isNotBlank()) 10 else 0) + (if (extract.length > 40) 5 else 0)
                if (score > bestScore) {
                    bestScore = score
                    bestTitle = title
                    bestExtract = extract
                    bestThumb = thumb
                }
            }
            if (bestTitle.isBlank() && bestExtract.isBlank()) return null
            val conciseSummary = bestExtract
                .split(Regex("(?<=[.!?])\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" ")
                .take(360)
            FetchedDiagramInfo(
                imageUrl = bestThumb,
                caption = bestTitle,
                summary = conciseSummary,
            )
        }.getOrNull()
    }
}

object DiagramFetcher {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun fetchAndCache(context: Context, query: String): Triple<String, String, FetchedDiagramInfo?> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return Triple("", "", null)
        val encWiki = URLEncoder.encode(cleanQuery, "UTF-8")
        val encCommons = URLEncoder.encode("$cleanQuery diagram", "UTF-8")

        val wikiUrl = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encWiki&gsrlimit=4&prop=pageimages|extracts&piprop=thumbnail&pithumbsize=900&exintro=1&explaintext=1&format=json"
        val commonsUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encCommons&gsrlimit=6&prop=imageinfo&iiprop=url|mime&iiurlwidth=900&format=json"

        val commonsInfo = getString(commonsUrl)?.let { LearnAnythingParser.parseWikimediaDiagramJson(it) }
        val wikiInfo = getString(wikiUrl)?.let { LearnAnythingParser.parseWikipediaExtractJson(it) }

        val chosenImageUrl = commonsInfo?.imageUrl?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.imageUrl.orEmpty()
        val chosenCaption = commonsInfo?.caption?.takeIf { it.isNotBlank() }
            ?: wikiInfo?.caption.orEmpty()
        val summary = wikiInfo?.summary.orEmpty()

        val localPath = if (chosenImageUrl.isNotBlank()) {
            downloadToCache(context, chosenImageUrl)
        } else {
            ""
        }
        return Triple(
            localPath,
            chosenImageUrl,
            FetchedDiagramInfo(chosenImageUrl, chosenCaption, summary),
        )
    }

    private fun getString(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "LoomStudentMentor/1.0 (https://github.com/subbareddypalagiri/LOOM)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.onFailure { e ->
            CheviLogger.w("DiagramFetcher", "Query failed for $url", e)
        }.getOrNull()
    }

    private fun downloadToCache(context: Context, imageUrl: String): String {
        return runCatching {
            val dir = File(context.filesDir, "learn_diagrams").apply { mkdirs() }
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(imageUrl.toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(20)
            val dest = File(dir, "$hash.img")
            if (dest.exists() && dest.length() > 512L) return dest.absolutePath

            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", "LoomStudentMentor/1.0 (https://github.com/subbareddypalagiri/LOOM)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val bytes = resp.body?.bytes() ?: return ""
                if (bytes.size < 256 || bytes.size > 5 * 1024 * 1024) return ""
                dest.writeBytes(bytes)
                dest.absolutePath
            }
        }.onFailure { e ->
            CheviLogger.w("DiagramFetcher", "Image download failed for $imageUrl", e)
        }.getOrDefault("")
    }
}

/**
 * Reactive persistent store backing Loom's Learn Anything classroom & Teacher Notepad.
 */
class LearnStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("loom_learn_store", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<LearnBoardState> = _state.asStateFlow()

    fun setPreferredLanguage(lang: String) {
        val clean = lang.trim().ifBlank { "Telugu" }
        updateAndSave { it.copy(preferredLanguage = clean) }
    }

    fun startCourse(
        subject: String,
        preferredLanguage: String,
        rawChapters: String,
    ): LearnBoardState {
        val cleanSubject = subject.trim().ifBlank { "General Subject" }
        val lang = preferredLanguage.trim().ifBlank { _state.value.preferredLanguage.ifBlank { "Telugu" } }
        var chapters = LearnAnythingParser.parseChapterList(rawChapters)
        if (chapters.isEmpty()) {
            chapters = listOf(
                LearnChapter(1, "$cleanSubject Basics & Overview"),
                LearnChapter(2, "Core Building Blocks"),
                LearnChapter(3, "Control Flow & Logic"),
                LearnChapter(4, "Functions / Methods & Modularity"),
                LearnChapter(5, "Data Structures & Real Examples"),
                LearnChapter(6, "Intermediate Patterns & Best Practices"),
                LearnChapter(7, "Error Handling & Debugging"),
                LearnChapter(8, "Capstone Practice & Interview Prep"),
            )
        }
        val roadmapPoints = chapters.map { ch ->
            val topics = if (ch.keyTopics.isNotBlank()) " — ${ch.keyTopics}" else ""
            "Ch ${ch.number}: ${ch.title}$topics"
        }
        return updateAndSave { cur ->
            cur.copy(
                courseTitle = cleanSubject,
                preferredLanguage = lang,
                chapters = chapters,
                currentChapterNumber = 1,
                lessonTitle = "$cleanSubject — Complete Syllabus (Ch 1 to ${chapters.size})",
                boardPoints = roadmapPoints,
                liveExampleCode = "",
                exampleWalkthrough = "Ready to start Chapter 1: ${chapters.first().title} in $lang.",
                diagramTitle = "$cleanSubject Learning Roadmap",
                diagramFlow = chapters.take(5).joinToString(" -> ") { "Ch${it.number}: ${it.title.take(22)}" },
                diagramImagePath = "",
                diagramImageUrl = "",
                diagramCaption = "",
                internetSummary = "",
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun updateBoard(
        chapterNumber: Int?,
        lessonTitle: String,
        boardPointsRaw: String,
        liveExampleCode: String,
        exampleWalkthrough: String,
        diagramTitle: String,
        diagramFlow: String,
        diagramSearchQuery: String,
    ): LearnBoardState {
        val current = _state.value
        val chNum = (chapterNumber ?: current.currentChapterNumber).coerceAtLeast(1)
        val parsedPoints = LearnAnythingParser.parseBoardPoints(boardPointsRaw)
        val finalTitle = lessonTitle.trim().ifBlank {
            current.chapters.firstOrNull { it.number == chNum }?.let { "Chapter ${it.number}: ${it.title}" }
                ?: current.courseTitle.ifBlank { "Teacher Board" }
        }
        val next = updateAndSave { cur ->
            cur.copy(
                currentChapterNumber = chNum,
                lessonTitle = finalTitle,
                boardPoints = if (parsedPoints.isNotEmpty()) parsedPoints else cur.boardPoints,
                liveExampleCode = if (liveExampleCode.isNotBlank()) liveExampleCode.trim() else cur.liveExampleCode,
                exampleWalkthrough = if (exampleWalkthrough.isNotBlank()) exampleWalkthrough.trim() else cur.exampleWalkthrough,
                diagramTitle = if (diagramTitle.isNotBlank()) diagramTitle.trim() else cur.diagramTitle,
                diagramFlow = if (diagramFlow.isNotBlank()) diagramFlow.trim() else cur.diagramFlow,
                updatedAtMs = System.currentTimeMillis(),
            )
        }

        val queryToFetch = diagramSearchQuery.trim().ifBlank {
            if (next.courseTitle.isNotBlank()) "${next.courseTitle} ${next.chapters.firstOrNull { it.number == chNum }?.title ?: finalTitle}"
            else ""
        }
        if (queryToFetch.isNotBlank()) {
            fetchDiagramAsync(queryToFetch)
        }
        return next
    }

    fun fetchDiagramAsync(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        updateAndSave { it.copy(isFetchingDiagram = true) }
        scope.launch {
            val (localPath, imageUrl, info) = DiagramFetcher.fetchAndCache(appContext, clean)
            updateAndSave { cur ->
                cur.copy(
                    isFetchingDiagram = false,
                    diagramImagePath = localPath.ifBlank { cur.diagramImagePath },
                    diagramImageUrl = imageUrl.ifBlank { cur.diagramImageUrl },
                    diagramCaption = info?.caption?.takeIf { it.isNotBlank() } ?: cur.diagramCaption,
                    internetSummary = info?.summary?.takeIf { it.isNotBlank() } ?: cur.internetSummary,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
        }
    }

    fun completeChapterAndNext(chapterNumber: Int?): Pair<LearnChapter?, List<LearnChapter>> {
        val cur = _state.value
        val targetNum = chapterNumber ?: cur.currentChapterNumber
        val updated = cur.chapters.map { ch ->
            if (ch.number == targetNum) ch.copy(completed = true) else ch
        }
        val nextCh = updated.firstOrNull { !it.completed && it.number > targetNum }
            ?: updated.firstOrNull { !it.completed }
        updateAndSave { state ->
            state.copy(
                chapters = updated,
                currentChapterNumber = nextCh?.number ?: targetNum,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        return nextCh to updated
    }

    fun selectChapter(chapterNumber: Int): LearnChapter? {
        val ch = _state.value.chapters.firstOrNull { it.number == chapterNumber } ?: return null
        updateAndSave { it.copy(currentChapterNumber = chapterNumber) }
        return ch
    }

    fun addStudentNote(rawText: String): StudentNote? {
        val clean = rawText.trim()
        if (clean.isBlank()) return null
        val cur = _state.value
        val note = StudentNote(
            id = System.currentTimeMillis(),
            chapterNumber = cur.currentChapterNumber,
            chapterTitle = cur.lessonTitle.ifBlank { cur.courseTitle.ifBlank { "Study Note" } },
            text = clean,
            createdMs = System.currentTimeMillis(),
        )
        updateAndSave { state ->
            state.copy(studentNotes = (listOf(note) + state.studentNotes).take(40))
        }
        return note
    }

    fun pinCurrentBoardToNotes(): StudentNote? {
        val cur = _state.value
        if (cur.boardPoints.isEmpty() && cur.liveExampleCode.isBlank()) return null
        val summary = buildString {
            if (cur.boardPoints.isNotEmpty()) {
                append(cur.boardPoints.take(5).joinToString("\n• ", prefix = "• "))
            }
            if (cur.liveExampleCode.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("Example:\n${cur.liveExampleCode.take(450)}")
            }
        }
        return addStudentNote(summary)
    }

    fun deleteStudentNote(id: Long) {
        updateAndSave { state ->
            state.copy(studentNotes = state.studentNotes.filterNot { it.id == id })
        }
    }

    fun clearCourse() {
        updateAndSave { cur ->
            LearnBoardState(
                preferredLanguage = cur.preferredLanguage,
                studentNotes = cur.studentNotes,
            )
        }
    }

    fun buildPromptContext(): String {
        val s = _state.value
        if (s.courseTitle.isBlank()) return ""
        val doneCount = s.chapters.count { it.completed }
        val active = s.chapters.firstOrNull { it.number == s.currentChapterNumber }
        return "Active Learn Course: '${s.courseTitle}' (${s.preferredLanguage}), progress $doneCount/${s.chapters.size} chapters done, current chapter=${s.currentChapterNumber}${active?.let { " (${it.title})" } ?: ""}. "
    }

    private fun updateAndSave(transform: (LearnBoardState) -> LearnBoardState): LearnBoardState {
        val next = transform(_state.value)
        _state.value = next
        save(next)
        return next
    }

    private fun save(state: LearnBoardState) {
        val root = JSONObject()
            .put("courseTitle", state.courseTitle)
            .put("preferredLanguage", state.preferredLanguage)
            .put("currentChapterNumber", state.currentChapterNumber)
            .put("lessonTitle", state.lessonTitle)
            .put("boardPoints", JSONArray(state.boardPoints))
            .put("liveExampleCode", state.liveExampleCode)
            .put("exampleWalkthrough", state.exampleWalkthrough)
            .put("diagramTitle", state.diagramTitle)
            .put("diagramFlow", state.diagramFlow)
            .put("diagramImagePath", state.diagramImagePath)
            .put("diagramImageUrl", state.diagramImageUrl)
            .put("diagramCaption", state.diagramCaption)
            .put("internetSummary", state.internetSummary)
            .put("updatedAtMs", state.updatedAtMs)

        val chArr = JSONArray()
        state.chapters.forEach { ch ->
            chArr.put(
                JSONObject()
                    .put("number", ch.number)
                    .put("title", ch.title)
                    .put("keyTopics", ch.keyTopics)
                    .put("completed", ch.completed),
            )
        }
        root.put("chapters", chArr)

        val notesArr = JSONArray()
        state.studentNotes.forEach { n ->
            notesArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("chapterNumber", n.chapterNumber)
                    .put("chapterTitle", n.chapterTitle)
                    .put("text", n.text)
                    .put("createdMs", n.createdMs),
            )
        }
        root.put("studentNotes", notesArr)
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    private fun load(): LearnBoardState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return LearnBoardState()
        return runCatching {
            val root = JSONObject(raw)
            val chArr = root.optJSONArray("chapters") ?: JSONArray()
            val chapters = (0 until chArr.length()).mapNotNull { i ->
                val o = chArr.optJSONObject(i) ?: return@mapNotNull null
                LearnChapter(
                    number = o.optInt("number", i + 1),
                    title = o.optString("title"),
                    keyTopics = o.optString("keyTopics"),
                    completed = o.optBoolean("completed", false),
                )
            }
            val bpArr = root.optJSONArray("boardPoints") ?: JSONArray()
            val points = (0 until bpArr.length()).mapNotNull { i -> bpArr.optString(i).takeIf { it.isNotBlank() } }

            val nArr = root.optJSONArray("studentNotes") ?: JSONArray()
            val notes = (0 until nArr.length()).mapNotNull { i ->
                val o = nArr.optJSONObject(i) ?: return@mapNotNull null
                StudentNote(
                    id = o.optLong("id", i.toLong()),
                    chapterNumber = o.optInt("chapterNumber", 1),
                    chapterTitle = o.optString("chapterTitle", "Note"),
                    text = o.optString("text"),
                    createdMs = o.optLong("createdMs", 0L),
                )
            }
            LearnBoardState(
                courseTitle = root.optString("courseTitle"),
                preferredLanguage = root.optString("preferredLanguage", "Telugu"),
                chapters = chapters,
                currentChapterNumber = root.optInt("currentChapterNumber", 1),
                lessonTitle = root.optString("lessonTitle"),
                boardPoints = points,
                liveExampleCode = root.optString("liveExampleCode"),
                exampleWalkthrough = root.optString("exampleWalkthrough"),
                diagramTitle = root.optString("diagramTitle"),
                diagramFlow = root.optString("diagramFlow"),
                diagramImagePath = root.optString("diagramImagePath"),
                diagramImageUrl = root.optString("diagramImageUrl"),
                diagramCaption = root.optString("diagramCaption"),
                internetSummary = root.optString("internetSummary"),
                studentNotes = notes,
                updatedAtMs = root.optLong("updatedAtMs", 0L),
            )
        }.getOrDefault(LearnBoardState())
    }

    companion object {
        private const val KEY_STATE_JSON = "learn_board_state_v1"

        @Volatile
        private var instance: LearnStore? = null

        fun get(context: Context): LearnStore =
            instance ?: synchronized(this) {
                instance ?: LearnStore(context).also { instance = it }
            }
    }
}
