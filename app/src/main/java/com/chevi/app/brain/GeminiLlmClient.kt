package com.chevi.app.brain

import com.chevi.app.data.CheviSettings
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException

/**
 * Accumulates Gemini `streamGenerateContent?alt=sse` chunks into incremental
 * text deltas, tool calls, and canonical assistant content blocks for MemoryStore.
 */
class GeminiSseAccumulator {
    private val textBuffer = StringBuilder()
    private val toolBlocks = mutableListOf<JSONObject>()
    private var callSeq = 1

    fun processChunkJson(jsonLine: String): List<LlmStreamEvent> {
        val root = JSONObject(jsonLine)
        if (root.has("error")) {
            val err = root.getJSONObject("error")
            return listOf(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, err.optString("message", "Gemini API error")))
        }
        val candidates = root.optJSONArray("candidates") ?: return emptyList()
        if (candidates.length() == 0) return emptyList()
        val firstCand = candidates.getJSONObject(0)
        val finishReason = firstCand.optString("finishReason", "")
        val content = firstCand.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        if (parts == null || parts.length() == 0) {
            if (finishReason == "SAFETY" || finishReason == "RECITATION") {
                return listOf(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, "Blocked by safety filter ($finishReason)"))
            }
            return emptyList()
        }

        val events = mutableListOf<LlmStreamEvent>()
        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            if (part.has("text") && !part.optBoolean("thought", false)) {
                val txt = part.optString("text", "")
                if (txt.isNotEmpty()) {
                    textBuffer.append(txt)
                    events.add(LlmStreamEvent.TextDelta(txt))
                }
            } else if (part.has("functionCall")) {
                val fc = part.getJSONObject("functionCall")
                val name = fc.getString("name")
                val args = fc.optJSONObject("args") ?: JSONObject()
                val id = "gemini_call_${callSeq++}"
                val block = JSONObject()
                    .put("type", "tool_use")
                    .put("id", id)
                    .put("name", name)
                    .put("input", args)
                if (part.has("thoughtSignature")) {
                    block.put("thought_signature", part.getString("thoughtSignature"))
                }
                toolBlocks.add(block)
                events.add(LlmStreamEvent.ToolUse(id, name, args))
            }
        }
        return events
    }

    fun buildAssistantContentArray(): JSONArray {
        val arr = JSONArray()
        if (textBuffer.isNotEmpty()) {
            arr.put(JSONObject().put("type", "text").put("text", textBuffer.toString()))
        }
        toolBlocks.forEach { arr.put(it) }
        return arr
    }
}

/**
 * Direct Gemini REST API streaming client (`streamGenerateContent?alt=sse`)
 * supporting function calling and multi-turn conversation history.
 */
class GeminiLlmClient : LlmClient {
    override fun streamTurn(
        messages: JSONArray,
        systemPrompt: String,
        tools: JSONArray,
        settings: CheviSettings,
        requestContext: LlmRequestContext,
    ): Flow<LlmStreamEvent> = flow {
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            emit(LlmStreamEvent.Error(ErrorKind.AUTH_OR_CONFIG, "Gemini API key is empty"))
            return@flow
        }

        val primaryModel = settings.modelName.trim().ifBlank { DEFAULT_GEMINI_MODEL }
        val candidates = (
            listOf(primaryModel) +
                cachedAvailableModels +
                listOf("gemini-3.8-flash", "gemini-2.5-flash-lite", "gemini-2.5-flash", "gemini-2.0-flash")
            ).distinct()

        for ((attemptIdx, model) in candidates.withIndex()) {
            val encodedModel = URLEncoder.encode(model, "UTF-8")
            val targetUrl = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:streamGenerateContent?alt=sse"
            val body = buildRequestBody(messages, systemPrompt, tools, model)

            var conn: HttpURLConnection? = null
            var retrySameModel503 = false
            try {
                // Retry once on transient 503 for the same model, then fall back to next model on 503/404.
                for (subTry in 0..1) {
                    retrySameModel503 = false
                    conn?.disconnect()
                    conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 10_000
                        readTimeout = 30_000
                        setRequestProperty("content-type", "application/json")
                        setRequestProperty("x-goog-api-key", apiKey)
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                    val code = conn.responseCode
                    if (code == 503 && subTry == 0) {
                        CheviLogger.w("GeminiClient", "HTTP 503 on $model, quick retry...")
                        delay(500L)
                        retrySameModel503 = true
                        continue
                    }
                    if ((code == 503 || code == 404) && attemptIdx < candidates.lastIndex) {
                        val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        CheviLogger.w("GeminiClient", "HTTP $code on $model, falling back (${errBody.take(90)})")
                        break
                    }
                    if (code >= 300) {
                        val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        CheviLogger.e("GeminiClient", "HTTP $code on $model: ${errBody.take(180)}")
                        val kind = when (code) {
                            400, 401, 403 -> ErrorKind.AUTH_OR_CONFIG
                            429 -> ErrorKind.QUOTA_EXCEEDED
                            else -> ErrorKind.SERVER_ERROR
                        }
                        emit(LlmStreamEvent.Error(kind, "HTTP $code ($model): ${errBody.take(120)}"))
                        return@flow
                    }

                    val accumulator = GeminiSseAccumulator()
                    var chunkCount = 0
                    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val payload = line.removePrefix("data:").trim()
                            if (payload.isEmpty() || payload == "[DONE]") continue
                            chunkCount++
                            val events = try {
                                accumulator.processChunkJson(payload)
                            } catch (e: Exception) {
                                CheviLogger.w("GeminiClient", "SSE chunk parse skip: ${payload.take(100)}", e)
                                emptyList()
                            }
                            for (ev in events) {
                                emit(ev)
                                if (ev is LlmStreamEvent.Error) return@flow
                            }
                        }
                    }
                    val blocks = accumulator.buildAssistantContentArray()
                    CheviLogger.i("GeminiClient", "Stream complete ($model): chunks=$chunkCount, blocks=${blocks.length()}")
                    emit(LlmStreamEvent.AssistantTurnComplete(blocks))
                    return@flow
                }
                if (retrySameModel503) continue
            } catch (e: UnknownHostException) {
                CheviLogger.w("GeminiClient", "No internet / DNS failure", e)
                emit(LlmStreamEvent.Error(ErrorKind.NO_INTERNET, e.message ?: "No internet"))
                return@flow
            } catch (e: SocketTimeoutException) {
                CheviLogger.w("GeminiClient", "Gemini request timed out", e)
                emit(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, "Server timed out, try again"))
                return@flow
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                CheviLogger.e("GeminiClient", "Network I/O error", e)
                emit(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, e.message ?: "Connection reset"))
                return@flow
            } finally {
                conn?.disconnect()
            }
        }
    }.flowOn(Dispatchers.IO)

    sealed interface ModelCheckResult {
        data class Connected(
            val models: List<String>,
            val liveModels: List<String> = emptyList(),
        ) : ModelCheckResult
        data class Failed(val reason: String) : ModelCheckResult
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"

        @Volatile
        private var cachedAvailableModels: List<String> = emptyList()

        suspend fun fetchAvailableModels(apiKey: String): ModelCheckResult = withContext(Dispatchers.IO) {
            val cleanKey = apiKey.replace(Regex("\\s+"), "")
            if (cleanKey.isBlank()) return@withContext ModelCheckResult.Failed("API key is empty")
            try {
                val betaResp = getModelsJson("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000", cleanKey)
                    ?: return@withContext ModelCheckResult.Failed("Could not connect to Gemini")
                if (betaResp.first >= 300) {
                    val msg = runCatching {
                        JSONObject(betaResp.second).optJSONObject("error")?.optString("message").orEmpty()
                    }.getOrDefault("").ifBlank { "HTTP ${betaResp.first}" }
                    return@withContext ModelCheckResult.Failed(msg)
                }

                val models = parseModelsJson(betaResp.second)
                var liveModels = parseLiveModelsJson(betaResp.second)
                if (liveModels.isEmpty()) {
                    val alphaResp = getModelsJson("https://generativelanguage.googleapis.com/v1alpha/models?pageSize=1000", cleanKey)
                    if (alphaResp != null && alphaResp.first < 300) {
                        liveModels = parseLiveModelsJson(alphaResp.second)
                    }
                }
                CheviLogger.i("GeminiClient", "Fetched chat=${models.size}, live=${liveModels.size}: $liveModels")
                if (models.isEmpty() && liveModels.isEmpty()) {
                    ModelCheckResult.Failed("No compatible models enabled for this key")
                } else {
                    cachedAvailableModels = models
                    ModelCheckResult.Connected(models, liveModels)
                }
            } catch (e: Exception) {
                ModelCheckResult.Failed(e.message ?: "Connection failed")
            }
        }

        private fun getModelsJson(urlStr: String, cleanKey: String): Pair<Int, String>? {
            var conn: HttpURLConnection? = null
            return try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("x-goog-api-key", cleanKey)
                }
                val code = conn.responseCode
                val stream = if (code < 300) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                code to raw
            } finally {
                conn?.disconnect()
            }
        }

        fun parseModelsJson(raw: String): List<String> {
            val arr = JSONObject(raw).optJSONArray("models") ?: return emptyList()
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsChat = false
                for (j in 0 until methods.length()) {
                    if (methods.optString(j) == "generateContent") {
                        supportsChat = true
                        break
                    }
                }
                if (!supportsChat) continue
                val id = m.optString("name").removePrefix("models/")
                if (id.startsWith("gemini-") && !id.contains("tts") && !id.contains("image") && !id.contains("robotics")) {
                    result.add(id)
                }
            }
            return result.sortedWith(
                compareBy<String>(
                    { !it.contains("flash") },
                    { !it.startsWith("gemini-3") },
                    { !it.startsWith("gemini-2.5") },
                    { !it.startsWith("gemini-2.0") },
                    { it.length },
                    { it },
                ),
            ).distinct()
        }

        fun parseLiveModelsJson(raw: String): List<String> {
            val arr = JSONObject(raw).optJSONArray("models") ?: return emptyList()
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsBidi = false
                for (j in 0 until methods.length()) {
                    if (methods.optString(j) == "bidiGenerateContent") {
                        supportsBidi = true
                        break
                    }
                }
                if (!supportsBidi) continue
                val id = m.optString("name").removePrefix("models/")
                if (id.isNotBlank()) result.add(id)
            }
            return result.sortedWith(
                compareBy<String>(
                    { !it.contains("native-audio") && !it.contains("live") },
                    { !it.startsWith("gemini-3") },
                    { !it.startsWith("gemini-2.5") },
                    { it.length },
                    { it },
                ),
            ).distinct()
        }

        fun buildRequestBody(
            messages: JSONArray,
            systemPrompt: String,
            tools: JSONArray,
            model: String = DEFAULT_GEMINI_MODEL,
        ): JSONObject {
            val toolIdToName = mutableMapOf<String, String>()
            val contents = JSONArray()

            for (i in 0 until messages.length()) {
                val msg = messages.getJSONObject(i)
                val role = msg.getString("role")
                val geminiRole = if (role == "assistant") "model" else "user"
                val rawContent = msg.get("content")
                val parts = JSONArray()

                if (msg.has("inline_wav_base64")) {
                    val b64 = msg.getString("inline_wav_base64")
                    parts.put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject()
                                .put("mimeType", "audio/wav")
                                .put("data", b64),
                        ),
                    )
                    parts.put(JSONObject().put("text", "Listen to the user's voice audio above (Telugu, Hindi, English, or mixed) and reply naturally, or invoke a phone tool if requested."))
                } else if (rawContent is String) {
                    parts.put(JSONObject().put("text", rawContent))
                } else if (rawContent is JSONArray) {
                    for (j in 0 until rawContent.length()) {
                        val block = rawContent.getJSONObject(j)
                        when (block.optString("type")) {
                            "text" -> {
                                val t = block.optString("text", "")
                                if (t.isNotEmpty()) parts.put(JSONObject().put("text", t))
                            }
                            "tool_use" -> {
                                val id = block.getString("id")
                                val name = block.getString("name")
                                toolIdToName[id] = name
                                val part = JSONObject().put(
                                    "functionCall",
                                    JSONObject()
                                        .put("name", name)
                                        .put("args", block.optJSONObject("input") ?: JSONObject()),
                                )
                                if (block.has("thought_signature")) {
                                    part.put("thoughtSignature", block.getString("thought_signature"))
                                }
                                parts.put(part)
                            }
                            "tool_result" -> {
                                val id = block.getString("tool_use_id")
                                val fnName = toolIdToName[id] ?: "unknown_tool"
                                val resultText = block.optString("content", "")
                                parts.put(
                                    JSONObject().put(
                                        "functionResponse",
                                        JSONObject()
                                            .put("name", fnName)
                                            .put("response", JSONObject().put("result", resultText)),
                                    ),
                                )
                            }
                        }
                    }
                }
                if (parts.length() > 0) {
                    contents.put(JSONObject().put("role", geminiRole).put("parts", parts))
                }
            }

            val functionDeclarations = JSONArray()
            for (i in 0 until tools.length()) {
                val t = tools.getJSONObject(i)
                functionDeclarations.put(
                    JSONObject()
                        .put("name", t.getString("name"))
                        .put("description", t.getString("description"))
                        .put("parameters", normalizeGeminiSchema(t.getJSONObject("input_schema"))),
                )
            }

            val genConfig = JSONObject().put("maxOutputTokens", 2048)
            if (model.contains("2.5-flash")) {
                genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            }

            return JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                .put("contents", contents)
                .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", functionDeclarations)))
                .put("generationConfig", genConfig)
        }

        fun normalizeGeminiSchema(schema: JSONObject): JSONObject {
            val copy = JSONObject(schema.toString())
            if (copy.has("type")) {
                copy.put("type", copy.getString("type").uppercase())
            }
            copy.optJSONObject("properties")?.let { props ->
                val keys = props.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val propObj = props.optJSONObject(key) ?: continue
                    if (propObj.has("type")) {
                        propObj.put("type", propObj.getString("type").uppercase())
                    }
                }
            }
            return copy
        }
    }
}
