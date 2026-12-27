package com.chevi.app.learn

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.chevi.app.brain.LlmRequestContext
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.RoutingLlmClient
import com.chevi.app.data.SettingsStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Converts a syllabus/notes/whiteboard photo OR pasted syllabus text into a structured
 * Chapter 1..N custom course inside LearnStore using Gemini multimodal Vision / LLM.
 */
object LearnPhotoToCourse {
    data class ExtractedCourse(
        val subjectTitle: String,
        val chaptersRaw: String,
        val chapterCount: Int,
    )

    suspend fun extractFromBitmap(
        context: Context,
        bitmap: Bitmap,
        hintTitle: String = "",
    ): ExtractedCourse? = extractFromBitmapWithReason(context, bitmap, hintTitle).first

    suspend fun extractFromBitmapWithReason(
        context: Context,
        bitmap: Bitmap,
        hintTitle: String = "",
    ): Pair<ExtractedCourse?, String?> = withContext(Dispatchers.IO) {
        val settings = SettingsStore.get(context).current()
        if (settings.provider != com.chevi.app.data.LlmProvider.GEMINI_DIRECT) {
            return@withContext null to "Photo scanning needs Gemini Direct in Settings — or paste your syllabus text below."
        }
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            return@withContext null to "Add your Gemini API key in Settings first — or paste syllabus text below."
        }

        val jpegBytes = ByteArrayOutputStream().use { bos ->
            val maxSide = 1280
            val scaled = if (maxOf(bitmap.width, bitmap.height) > maxSide) {
                val ratio = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
            } else bitmap
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, bos)
            bos.toByteArray()
        }
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val prompt = buildString {
            append("Read this syllabus / textbook / whiteboard photo carefully and extract an ordered complete course (Chapter 1 to end, minimum 8 chapters if inferred).\n")
            if (hintTitle.isNotBlank()) append("Subject hint: $hintTitle\n")
            append("Return ONLY valid JSON (no markdown fences): {\"subject\":\"...\",\"chapters\":[{\"number\":1,\"title\":\"...\",\"topics\":\"subtopic1, subtopic2, subtopic3\"}]}")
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
        var lastErr = "Could not extract chapters — try brighter light or clearer angle."
        for (model in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(model, "UTF-8")}:generateContent"
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 12_000
                    readTimeout = 30_000
                    setRequestProperty("content-type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val text = JSONObject(raw)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")
                        ?.let { parts ->
                            (0 until parts.length()).joinToString("\n") { parts.optJSONObject(it)?.optString("text").orEmpty() }
                        }.orEmpty()
                    val parsed = parseExtractedCourseJson(text, hintTitle)
                    if (parsed != null) return@withContext parsed to null
                } else {
                    lastErr = "Gemini Vision returned HTTP ${conn.responseCode} — check API key or retry."
                }
            } catch (e: Exception) {
                lastErr = "Network error while reading photo: ${e.message ?: "check internet"}"
                CheviLogger.w("LearnPhotoToCourse", "Vision syllabus extract failed on $model", e)
            } finally {
                conn?.disconnect()
            }
        }
        null to lastErr
    }

    suspend fun extractFromText(
        context: Context,
        rawText: String,
        hintTitle: String = "",
    ): ExtractedCourse? = withContext(Dispatchers.IO) {
        val clean = rawText.trim()
        if (clean.length < 12) return@withContext null
        val settings = SettingsStore.get(context).current()
        val usage = UsageTracker.get(context).usage.value
        val reqCtx = LlmRequestContext(usage.clientId, usage.voiceSeconds, usage.requests)
        val prompt = buildString {
            append("Convert the following pasted syllabus / notes into a clean ordered Chapter 1..N course JSON.\n")
            if (hintTitle.isNotBlank()) append("Subject hint: $hintTitle\n")
            append("Input:\n${clean.take(6000)}\n")
            append("Return ONLY valid JSON: {\"subject\":\"...\",\"chapters\":[{\"number\":1,\"title\":\"...\",\"topics\":\"subtopic1, subtopic2\"}]}")
        }
        val sb = StringBuilder()
        runCatching {
            RoutingLlmClient().streamTurn(
                messages = JSONArray().put(JSONObject().put("role", "user").put("content", prompt)),
                systemPrompt = "You structure messy syllabi into clean ordered chapter courses. Output ONLY valid JSON.",
                tools = JSONArray(),
                settings = settings,
                requestContext = reqCtx,
            ).collect { ev ->
                if (ev is LlmStreamEvent.TextDelta) sb.append(ev.text)
            }
        }
        parseExtractedCourseJson(sb.toString(), hintTitle) ?: fallbackFromLines(clean, hintTitle)
    }

    fun parseExtractedCourseJson(raw: String, fallbackSubject: String): ExtractedCourse? {
        val trimmed = LearnAnythingParser.stripJsonFence(raw)
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            val subj = obj.optString("subject", fallbackSubject).trim().ifBlank { fallbackSubject.ifBlank { "Custom Course" } }
            val arr = obj.optJSONArray("chapters") ?: return@runCatching null
            if (arr.length() == 0) return@runCatching null
            val formatted = (0 until arr.length()).mapNotNull { i ->
                val c = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = c.optString("title", "").trim()
                if (title.isBlank()) null
                else {
                    val topics = c.optString("topics", "").trim()
                    if (topics.isNotBlank()) "${i + 1}. $title: $topics" else "${i + 1}. $title"
                }
            }
            if (formatted.isEmpty()) null
            else ExtractedCourse(subj, formatted.joinToString("\n"), formatted.size)
        }.getOrNull()
    }

    private fun fallbackFromLines(text: String, hintTitle: String): ExtractedCourse? {
        val parsed = LearnAnythingParser.parseChapterList(text)
        if (parsed.isEmpty()) return null
        val subj = hintTitle.ifBlank { "Custom Syllabus" }
        val lines = parsed.mapIndexed { i, c ->
            if (c.keyTopics.isNotBlank()) "${i + 1}. ${c.title}: ${c.keyTopics}" else "${i + 1}. ${c.title}"
        }
        return ExtractedCourse(subj, lines.joinToString("\n"), lines.size)
    }
}

/**
 * Generates clean multi-page PDF study documents using Android's built-in PdfDocument API
 * (zero external library bloat) and launches native Android Share Sheet via FileProvider.
 */
object LearnPdfExporter {
    fun buildPlainExportText(state: LearnBoardState, cheatSheet: ChapterCheatSheet?): String = buildString {
        appendLine("LOOM STUDY NOTES — ${state.courseTitle.ifBlank { "Learning" }}")
        appendLine("=".repeat(44))
        if (cheatSheet != null) {
            appendLine("\nCHEAT SHEET · Chapter ${cheatSheet.chapterNumber}: ${cheatSheet.chapterTitle}")
            appendLine(cheatSheet.oneLineSummary)
            if (cheatSheet.coreRules.isNotEmpty()) {
                appendLine("\nCORE RULES:")
                cheatSheet.coreRules.forEachIndexed { i, r -> appendLine("${i + 1}. $r") }
            }
            if (cheatSheet.formulasOrSyntax.isNotEmpty()) {
                appendLine("\nKEY SYNTAX / FORMULAS:")
                cheatSheet.formulasOrSyntax.forEach { appendLine("• $it") }
            }
            if (cheatSheet.traps.isNotEmpty()) {
                appendLine("\nCOMMON EXAM TRAPS:")
                cheatSheet.traps.forEach { appendLine("• $it") }
            }
            if (cheatSheet.rapidQa.isNotEmpty()) {
                appendLine("\nRAPID INTERVIEW Q&A:")
                cheatSheet.rapidQa.forEach { (q, a) ->
                    appendLine("Q: $q")
                    appendLine("A: $a\n")
                }
            }
        }
        if (state.boardPoints.isNotEmpty()) {
            appendLine("\nBLACKBOARD NOTES · ${state.lessonTitle}")
            state.boardPoints.forEachIndexed { i, p -> appendLine("${i + 1}. $p") }
        }
        if (state.liveExampleCode.isNotBlank()) {
            appendLine("\nEXAMPLE CODE:")
            appendLine(state.liveExampleCode)
            if (state.expectedOutput.isNotBlank()) appendLine("OUTPUT: ${state.expectedOutput}")
        }
        if (state.deepLearn.detailsByIndex.isNotEmpty()) {
            appendLine("\nDEEP LEARN MASTERCLASS — CH ${state.deepLearn.chapterNumber}: ${state.deepLearn.chapterTitle}")
            state.deepLearn.detailsByIndex.entries.sortedBy { it.key }.forEach { (idx, d) ->
                appendLine("\n[${state.deepLearn.chapterNumber}.${idx + 1}] ${d.title} (${d.estimatedMinutes} min)")
                if (d.whyItMatters.isNotBlank()) appendLine("Why it matters: ${d.whyItMatters}")
                if (d.fullExplanation.isNotBlank()) appendLine(d.fullExplanation)
                if (d.rules.isNotEmpty()) {
                    appendLine("Core Rules:")
                    d.rules.forEach { appendLine("- ${it.term}: ${it.detail}") }
                }
                if (d.examples.isNotEmpty()) {
                    d.examples.forEach { ex ->
                        appendLine("Example (${ex.label}):\n${ex.code}")
                        if (ex.output.isNotBlank()) appendLine("Output: ${ex.output}")
                        if (ex.trace.isNotBlank()) appendLine("Trace: ${ex.trace}")
                    }
                }
                if (d.commonMistakes.isNotEmpty()) {
                    appendLine("Common Mistakes:")
                    d.commonMistakes.forEach { appendLine("! $it") }
                }
                if (d.interviewQa.isNotEmpty()) {
                    appendLine("Interview Q&A:")
                    d.interviewQa.forEach { (q, a) -> appendLine("Q: $q\nA: $a") }
                }
            }
        }
        if (state.studentNotes.isNotEmpty()) {
            appendLine("\nMY SAVED NOTES (${state.studentNotes.size}):")
            state.studentNotes.forEach { n ->
                appendLine("\n[Ch ${n.chapterNumber} · ${n.chapterTitle}]")
                appendLine(n.text)
            }
        }
    }

    fun exportAndSharePdf(
        context: Context,
        title: String,
        bodyText: String,
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "learn_exports").apply { mkdirs() }
        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(36).ifBlank { "loom_notes" }
        val outFile = File(dir, "$safeName.pdf")

        val doc = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 40f
        val maxTextWidth = pageWidth - margin * 2

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val footerPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
            isAntiAlias = true
        }

        // StaticLayout handles complex Telugu ligatures AND long unspaced code tokens without clipping off A4.
        val fullLayout = StaticLayout.Builder
            .obtain(bodyText, 0, bodyText.length, bodyPaint, maxTextWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2.5f, 1.0f)
            .setIncludePad(false)
            .build()

        val totalLines = fullLayout.lineCount
        var lineIdx = 0
        var pageNum = 1
        while (lineIdx < totalLines || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            val topY = if (pageNum == 1) {
                var y = margin + 12f
                canvas.drawText(title.take(54), margin, y, titlePaint)
                y += 10f
                val linePaint = Paint().apply { color = Color.parseColor("#0D9488"); strokeWidth = 2f }
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y + 14f
            } else {
                margin
            }
            val availHeight = (pageHeight - margin - 26f - topY).coerceAtLeast(100f)
            val startLineTop = if (lineIdx < totalLines) fullLayout.getLineTop(lineIdx) else 0
            var endLine = lineIdx
            while (endLine < totalLines && (fullLayout.getLineBottom(endLine) - startLineTop) <= availHeight) {
                endLine++
            }
            if (endLine == lineIdx && lineIdx < totalLines) endLine++

            if (endLine > lineIdx) {
                canvas.save()
                val clipBottom = topY + (fullLayout.getLineBottom(endLine - 1) - startLineTop)
                canvas.clipRect(margin, topY, pageWidth - margin, clipBottom.coerceAtMost(pageHeight - margin - 24f))
                canvas.translate(margin, topY - startLineTop)
                fullLayout.draw(canvas)
                canvas.restore()
            }
            canvas.drawText("Generated by Loom · Page $pageNum", margin, pageHeight - 20f, footerPaint)
            doc.finishPage(page)
            lineIdx = endLine
            pageNum++
            if (lineIdx >= totalLines) break
        }
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(share, "Share Loom Notes PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        outFile
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        for (rawLine in text.lines()) {
            if (rawLine.isBlank()) {
                out += ""
                continue
            }
            val words = rawLine.split(" ")
            val buf = StringBuilder()
            for (w in words) {
                val candidate = if (buf.isEmpty()) w else "$buf $w"
                if (paint.measureText(candidate) <= maxWidth) {
                    buf.clear()
                    buf.append(candidate)
                } else {
                    if (buf.isNotEmpty()) out += buf.toString()
                    buf.clear()
                    buf.append(w)
                }
            }
            if (buf.isNotEmpty()) out += buf.toString()
        }
        return out
    }
}
