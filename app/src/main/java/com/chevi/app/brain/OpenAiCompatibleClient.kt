package com.chevi.app.brain

import com.chevi.app.data.CheviSettings
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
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
import java.net.UnknownHostException

/**
 * Accumulates OpenAI/Groq streaming SSE chat-completion chunks (`data: {...}`)
 * into TextDelta, ToolUse, and canonical assistant content blocks.
 */
class OpenAiSseAccumulator {
    private val textBuffer = StringBuilder()
    private val toolIds = mutableMapOf<Int, String>()
    private val toolNames = mutableMapOf<Int, String>()
    private val toolArgs = mutableMapOf<Int, StringBuilder>()
    private val toolOrder = mutableListOf<Int>()

    fun processChunkJson(jsonLine: String): List<LlmStreamEvent> {
        val root = JSONObject(jsonLine)
        if (root.has("error")) {
            val err = root.optJSONObject("error")
            val msg = err?.optString("message") ?: "API stream error"
            return listOf(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, msg))
        }
        val choices = root.optJSONArray("choices") ?: return emptyList()
        if (choices.length() == 0) return emptyList()
        val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return emptyList()

        val events = mutableListOf<LlmStreamEvent>()
        if (delta.has("content") && !delta.isNull("content")) {
            val txt = delta.optString("content", "")
            if (txt.isNotEmpty()) {
                textBuffer.append(txt)
                events.add(LlmStreamEvent.TextDelta(txt))
            }
        }
        val toolCalls = delta.optJSONArray("tool_calls")
        if (toolCalls != null) {
            for (i in 0 until toolCalls.length()) {
                val tc = toolCalls.getJSONObject(i)
                val idx = tc.optInt("index", i)
                if (idx !in toolOrder) toolOrder.add(idx)
                tc.optString("id", "").takeIf { it.isNotEmpty() }?.let { toolIds[idx] = it }
                val fn = tc.optJSONObject("function")
                fn?.optString("name", "")?.takeIf { it.isNotEmpty() }?.let { toolNames[idx] = it }
                val argDelta = fn?.optString("arguments", "").orEmpty()
                if (argDelta.isNotEmpty()) {
                    toolArgs.getOrPut(idx) { StringBuilder() }.append(argDelta)
                }
            }
        }
        return events
    }

    fun finalizeEvents(): Pair<List<LlmStreamEvent.ToolUse>, JSONArray> {
        val blocks = JSONArray()
        if (textBuffer.isNotEmpty()) {
            blocks.put(JSONObject().put("type", "text").put("text", textBuffer.toString()))
        }
        val toolUses = mutableListOf<LlmStreamEvent.ToolUse>()
        for (idx in toolOrder) {
            val id = toolIds[idx] ?: "groq_call_$idx"
            val name = toolNames[idx] ?: continue
            val rawArgs = toolArgs[idx]?.toString()?.ifBlank { "{}" } ?: "{}"
            val parsed = runCatching { JSONObject(rawArgs) }.getOrDefault(JSONObject())
            toolUses.add(LlmStreamEvent.ToolUse(id, name, parsed))
            blocks.put(
                JSONObject()
                    .put("type", "tool_use")
                    .put("id", id)
                    .put("name", name)
                    .put("input", parsed),
            )
        }
        return toolUses to blocks
    }
}

/**
 * Streaming OpenAI-compatible client targeting Groq (`api.groq.com`) for
 * ultra-low-latency free-tier voice replies with tool calling.
 */
class OpenAiCompatibleClient : LlmClient {
    override fun streamTurn(
        messages: JSONArray,
        systemPrompt: String,
        tools: JSONArray,
        settings: CheviSettings,
        requestContext: LlmRequestContext,
    ): Flow<LlmStreamEvent> = flow {
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            emit(LlmStreamEvent.Error(ErrorKind.AUTH_OR_CONFIG, "Groq API key is empty"))
            return@flow
        }

        val model = settings.modelName.trim().ifBlank { DEFAULT_GROQ_MODEL }
        val body = buildRequestBody(messages, systemPrompt, tools, model)

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(GROQ_CHAT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 30_000
                setRequestProperty("content-type", "application/json")
                setRequestProperty("authorization", "Bearer $apiKey")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code >= 300) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                CheviLogger.e("GroqClient", "HTTP $code: ${errBody.take(180)}")
                val kind = when (code) {
                    400, 401, 403 -> ErrorKind.AUTH_OR_CONFIG
                    429 -> ErrorKind.QUOTA_EXCEEDED
                    else -> ErrorKind.SERVER_ERROR
                }
                emit(LlmStreamEvent.Error(kind, "HTTP $code: ${errBody.take(120)}"))
                return@flow
            }

            val acc = OpenAiSseAccumulator()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val events = runCatching { acc.processChunkJson(payload) }.getOrElse { emptyList() }
                    for (ev in events) {
                        emit(ev)
                        if (ev is LlmStreamEvent.Error) return@flow
                    }
                }
            }
            val (toolUses, blocks) = acc.finalizeEvents()
            toolUses.forEach { emit(it) }
            emit(LlmStreamEvent.AssistantTurnComplete(blocks))
        } catch (e: UnknownHostException) {
            CheviLogger.w("GroqClient", "No internet / DNS failure", e)
            emit(LlmStreamEvent.Error(ErrorKind.NO_INTERNET, e.message ?: "No internet"))
        } catch (e: SocketTimeoutException) {
            CheviLogger.w("GroqClient", "Groq request timed out", e)
            emit(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, "Server timed out, try again"))
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            CheviLogger.e("GroqClient", "Network I/O error", e)
            emit(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, e.message ?: "Connection error"))
        } finally {
            conn?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        const val DEFAULT_GROQ_MODEL = "llama-3.3-70b-versatile"
        private const val GROQ_CHAT_URL = "https://api.groq.com/openai/v1/chat/completions"
        private const val GROQ_AUDIO_URL = "https://api.groq.com/openai/v1/audio/transcriptions"
        private const val GROQ_MODELS_URL = "https://api.groq.com/openai/v1/models"

        suspend fun transcribeWav(
            wavBytes: ByteArray,
            apiKey: String,
            languageHint: String? = null,
        ): Result<String> = withContext(Dispatchers.IO) {
            val clean = apiKey.replace(Regex("\\s+"), "")
            if (clean.isBlank()) return@withContext Result.failure(IllegalStateException("Groq API key is empty"))
            val boundary = "----CheviBoundary${System.currentTimeMillis()}"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(GROQ_AUDIO_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    setRequestProperty("Authorization", "Bearer $clean")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }
                conn.outputStream.use { out ->
                    fun writeField(name: String, value: String) {
                        out.write("--$boundary\r\n".toByteArray())
                        out.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
                        out.write("$value\r\n".toByteArray())
                    }
                    writeField("model", "whisper-large-v3-turbo")
                    if (!languageHint.isNullOrBlank() && languageHint != "auto") {
                        writeField("language", languageHint.substringBefore("-"))
                    }
                    out.write("--$boundary\r\n".toByteArray())
                    out.write("Content-Disposition: form-data; name=\"file\"; filename=\"voice.wav\"\r\n".toByteArray())
                    out.write("Content-Type: audio/wav\r\n\r\n".toByteArray())
                    out.write(wavBytes)
                    out.write("\r\n--$boundary--\r\n".toByteArray())
                }
                val code = conn.responseCode
                val stream = if (code < 300) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code >= 300) {
                    return@withContext Result.failure(IllegalStateException("Whisper HTTP $code: ${raw.take(120)}"))
                }
                val text = JSONObject(raw).optString("text", "").trim()
                Result.success(text)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

        suspend fun fetchGroqModels(apiKey: String): GeminiLlmClient.ModelCheckResult = withContext(Dispatchers.IO) {
            val clean = apiKey.replace(Regex("\\s+"), "")
            if (clean.isBlank()) return@withContext GeminiLlmClient.ModelCheckResult.Failed("API key is empty")
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(GROQ_MODELS_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("authorization", "Bearer $clean")
                }
                val code = conn.responseCode
                val stream = if (code < 300) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code >= 300) {
                    val msg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty() }
                        .getOrDefault("").ifBlank { "HTTP $code" }
                    return@withContext GeminiLlmClient.ModelCheckResult.Failed(msg)
                }
                val data = JSONObject(raw).optJSONArray("data") ?: JSONArray()
                val ids = mutableListOf<String>()
                for (i in 0 until data.length()) {
                    val id = data.optJSONObject(i)?.optString("id").orEmpty()
                    if (id.isNotBlank() && !id.contains("whisper") && !id.contains("guard") && !id.contains("tts")) {
                        ids.add(id)
                    }
                }
                val sorted = ids.sortedWith(
                    compareBy<String>(
                        { !it.startsWith("llama-3.3") },
                        { !it.contains("8b-instant") },
                        { !it.contains("llama") },
                        { it },
                    ),
                )
                if (sorted.isEmpty()) {
                    GeminiLlmClient.ModelCheckResult.Failed("No chat models returned")
                } else {
                    GeminiLlmClient.ModelCheckResult.Connected(sorted)
                }
            } catch (e: Exception) {
                GeminiLlmClient.ModelCheckResult.Failed(e.message ?: "Connection failed")
            } finally {
                conn?.disconnect()
            }
        }

        fun buildRequestBody(
            messages: JSONArray,
            systemPrompt: String,
            tools: JSONArray,
            model: String = DEFAULT_GROQ_MODEL,
        ): JSONObject {
            val outMsgs = JSONArray().put(
                JSONObject().put("role", "system").put("content", systemPrompt),
            )
            for (i in 0 until messages.length()) {
                val msg = messages.getJSONObject(i)
                val role = msg.getString("role")
                val rawContent = msg.get("content")
                if (rawContent is String) {
                    outMsgs.put(JSONObject().put("role", role).put("content", rawContent))
                } else if (rawContent is JSONArray) {
                    if (role == "assistant") {
                        val textBuf = StringBuilder()
                        val toolCalls = JSONArray()
                        for (j in 0 until rawContent.length()) {
                            val b = rawContent.getJSONObject(j)
                            when (b.optString("type")) {
                                "text" -> textBuf.append(b.optString("text", ""))
                                "tool_use" -> {
                                    toolCalls.put(
                                        JSONObject()
                                            .put("id", b.getString("id"))
                                            .put("type", "function")
                                            .put(
                                                "function",
                                                JSONObject()
                                                    .put("name", b.getString("name"))
                                                    .put("arguments", (b.optJSONObject("input") ?: JSONObject()).toString()),
                                            ),
                                    )
                                }
                            }
                        }
                        val assistantObj = JSONObject().put("role", "assistant")
                        if (textBuf.isNotEmpty()) assistantObj.put("content", textBuf.toString()) else assistantObj.put("content", JSONObject.NULL)
                        if (toolCalls.length() > 0) assistantObj.put("tool_calls", toolCalls)
                        outMsgs.put(assistantObj)
                    } else {
                        for (j in 0 until rawContent.length()) {
                            val b = rawContent.getJSONObject(j)
                            if (b.optString("type") == "tool_result") {
                                outMsgs.put(
                                    JSONObject()
                                        .put("role", "tool")
                                        .put("tool_call_id", b.getString("tool_use_id"))
                                        .put("content", b.optString("content", "")),
                                )
                            }
                        }
                    }
                }
            }

            val openAiTools = JSONArray()
            for (i in 0 until tools.length()) {
                val t = tools.getJSONObject(i)
                openAiTools.put(
                    JSONObject()
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", t.getString("name"))
                                .put("description", t.getString("description"))
                                .put("parameters", t.getJSONObject("input_schema")),
                        ),
                )
            }

            return JSONObject()
                .put("model", model)
                .put("stream", true)
                .put("max_tokens", 1500)
                .put("messages", outMsgs)
                .put("tools", openAiTools)
        }
    }
}
