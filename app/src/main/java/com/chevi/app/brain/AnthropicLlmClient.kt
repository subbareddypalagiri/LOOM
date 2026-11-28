package com.chevi.app.brain

import com.chevi.app.data.CheviSettings
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException

/**
 * Parses Anthropic Messages SSE payloads into structured stream events while
 * assembling the complete assistant `content` JSONArray for conversation history.
 */
class AnthropicSseAccumulator {
    private val blockTypes = mutableMapOf<Int, String>()
    private val textBuffers = mutableMapOf<Int, StringBuilder>()
    private val toolMeta = mutableMapOf<Int, Pair<String, String>>() // index -> (id, name)
    private val toolJsonBuffers = mutableMapOf<Int, StringBuilder>()
    private val blockOrder = mutableListOf<Int>()

    fun processDataJson(jsonLine: String): List<LlmStreamEvent> {
        val obj = JSONObject(jsonLine)
        return when (obj.optString("type")) {
            "content_block_start" -> {
                val idx = obj.getInt("index")
                val block = obj.getJSONObject("content_block")
                val type = block.getString("type")
                blockOrder.add(idx)
                blockTypes[idx] = type
                if (type == "text") {
                    val initial = block.optString("text", "")
                    textBuffers[idx] = StringBuilder(initial)
                    if (initial.isNotEmpty()) listOf(LlmStreamEvent.TextDelta(initial)) else emptyList()
                } else if (type == "tool_use") {
                    toolMeta[idx] = block.getString("id") to block.getString("name")
                    toolJsonBuffers[idx] = StringBuilder()
                    emptyList()
                } else {
                    emptyList()
                }
            }

            "content_block_delta" -> {
                val idx = obj.getInt("index")
                val delta = obj.getJSONObject("delta")
                when (delta.optString("type")) {
                    "text_delta" -> {
                        val txt = delta.optString("text", "")
                        textBuffers.getOrPut(idx) { StringBuilder() }.append(txt)
                        if (txt.isNotEmpty()) listOf(LlmStreamEvent.TextDelta(txt)) else emptyList()
                    }
                    "input_json_delta" -> {
                        val partial = delta.optString("partial_json", "")
                        toolJsonBuffers.getOrPut(idx) { StringBuilder() }.append(partial)
                        emptyList()
                    }
                    else -> emptyList()
                }
            }

            "content_block_stop" -> {
                val idx = obj.getInt("index")
                if (blockTypes[idx] == "tool_use") {
                    val (id, name) = toolMeta[idx] ?: return emptyList()
                    val rawInput = toolJsonBuffers[idx]?.toString()?.ifBlank { "{}" } ?: "{}"
                    val parsedInput = try {
                        JSONObject(rawInput)
                    } catch (_: Exception) {
                        JSONObject()
                    }
                    listOf(LlmStreamEvent.ToolUse(id, name, parsedInput))
                } else {
                    emptyList()
                }
            }

            "error" -> {
                val errObj = obj.optJSONObject("error")
                val msg = errObj?.optString("message") ?: "Stream error"
                listOf(LlmStreamEvent.Error(ErrorKind.SERVER_ERROR, msg))
            }

            else -> emptyList()
        }
    }

    fun buildAssistantContentArray(): JSONArray {
        val content = JSONArray()
        for (idx in blockOrder) {
            when (blockTypes[idx]) {
                "text" -> {
                    val txt = textBuffers[idx]?.toString().orEmpty()
                    if (txt.isNotEmpty()) {
                        content.put(JSONObject().put("type", "text").put("text", txt))
                    }
                }
                "tool_use" -> {
                    val (id, name) = toolMeta[idx] ?: continue
                    val raw = toolJsonBuffers[idx]?.toString()?.ifBlank { "{}" } ?: "{}"
                    val input = try {
                        JSONObject(raw)
                    } catch (_: Exception) {
                        JSONObject()
                    }
                    content.put(
                        JSONObject()
                            .put("type", "tool_use")
                            .put("id", id)
                            .put("name", name)
                            .put("input", input),
                    )
                }
            }
        }
        return content
    }
}

/**
 * Streaming Anthropic Messages API client supporting both:
 * 1) Backend Proxy mode (recommended, keeps API key off the APK + sends daily usage metadata)
 * 2) Debug Direct mode (user-entered Anthropic API key for local device testing)
 */
class AnthropicLlmClient : LlmClient {
    override fun streamTurn(
        messages: JSONArray,
        systemPrompt: String,
        tools: JSONArray,
        settings: CheviSettings,
        requestContext: LlmRequestContext,
    ): Flow<LlmStreamEvent> = flow {
        val isDirect = settings.useDebugDirectApi
        if (isDirect && settings.debugApiKey.isBlank()) {
            emit(LlmStreamEvent.Error(ErrorKind.AUTH_OR_CONFIG, "Debug API key is empty"))
            return@flow
        }
        if (!isDirect && settings.proxyUrl.isBlank()) {
            emit(LlmStreamEvent.Error(ErrorKind.AUTH_OR_CONFIG, "Proxy URL is empty"))
            return@flow
        }

        val targetUrl = if (isDirect) ANTHROPIC_URL else settings.proxyUrl
        val body = JSONObject()
            .put("model", settings.modelName)
            .put("max_tokens", 450)
            .put("stream", true)
            .put("system", systemPrompt)
            .put("tools", tools)
            .put("messages", messages)

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 30_000
                setRequestProperty("content-type", "application/json")
                setRequestProperty("accept", "text/event-stream")
                if (isDirect) {
                    setRequestProperty("x-api-key", settings.debugApiKey.replace(Regex("\\s+"), ""))
                    setRequestProperty("anthropic-version", "2023-06-01")
                } else {
                    setRequestProperty("X-Chevi-Client-Id", requestContext.clientId)
                    setRequestProperty("X-Chevi-Daily-Seconds", requestContext.dailyVoiceSeconds.toString())
                    setRequestProperty("X-Chevi-Daily-Requests", requestContext.dailyRequests.toString())
                }
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code >= 300) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                CheviLogger.e("AnthropicClient", "HTTP $code from $targetUrl: ${errBody.take(180)}")
                val kind = when (code) {
                    401, 403 -> ErrorKind.AUTH_OR_CONFIG
                    429 -> ErrorKind.QUOTA_EXCEEDED
                    else -> ErrorKind.SERVER_ERROR
                }
                emit(LlmStreamEvent.Error(kind, "HTTP $code: ${errBody.take(120)}"))
                return@flow
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.contains("application/json")) {
                // Non-streaming proxy fallback
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val res = JSONObject(raw)
                val arr = res.optJSONArray("content") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val b = arr.getJSONObject(i)
                    if (b.optString("type") == "text") {
                        emit(LlmStreamEvent.TextDelta(b.optString("text")))
                    } else if (b.optString("type") == "tool_use") {
                        emit(LlmStreamEvent.ToolUse(b.getString("id"), b.getString("name"), b.getJSONObject("input")))
                    }
                }
                emit(LlmStreamEvent.AssistantTurnComplete(arr))
                return@flow
            }

            val accumulator = AnthropicSseAccumulator()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val events = accumulator.processDataJson(payload)
                    for (ev in events) {
                        emit(ev)
                        if (ev is LlmStreamEvent.Error) return@flow
                    }
                }
            }
            emit(LlmStreamEvent.AssistantTurnComplete(accumulator.buildAssistantContentArray()))
        } catch (e: UnknownHostException) {
            CheviLogger.w("AnthropicClient", "No internet / DNS failure", e)
            emit(LlmStreamEvent.Error(ErrorKind.NO_INTERNET, e.message ?: "No internet"))
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            CheviLogger.e("AnthropicClient", "Network I/O error", e)
            emit(LlmStreamEvent.Error(ErrorKind.NO_INTERNET, e.message ?: "Network error"))
        } finally {
            conn?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private const val ANTHROPIC_URL = "https://api.anthropic.com/v1/messages"
    }
}
