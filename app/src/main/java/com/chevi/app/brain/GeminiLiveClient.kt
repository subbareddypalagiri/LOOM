package com.chevi.app.brain

import android.util.Base64
import com.chevi.app.diagnostics.CheviLogger
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface LiveServerEvent {
    data object SetupComplete : LiveServerEvent
    data class AudioOut24k(val pcmBytes: ByteArray) : LiveServerEvent
    data class InputTranscript(val text: String) : LiveServerEvent
    data class OutputTranscript(val text: String) : LiveServerEvent
    data object Interrupted : LiveServerEvent
    data object TurnComplete : LiveServerEvent
    data class ToolCall(val id: String, val name: String, val args: JSONObject) : LiveServerEvent
    data class ClosedOrError(val reason: String, val isError: Boolean) : LiveServerEvent
}

/**
 * Pure-Kotlin parser for Gemini BidiGenerateContent WebSocket JSON frames.
 */
object GeminiLiveProtocol {
    fun buildSetupJson(
        model: String,
        voiceName: String,
        systemPrompt: String,
        tools: JSONArray,
    ): JSONObject {
        val fullModel = if (model.startsWith("models/")) model else "models/$model"
        val functionDeclarations = JSONArray()
        for (i in 0 until tools.length()) {
            val t = tools.getJSONObject(i)
            functionDeclarations.put(
                JSONObject()
                    .put("name", t.getString("name"))
                    .put("description", t.getString("description"))
                    .put("parameters", GeminiLlmClient.normalizeGeminiSchema(t.getJSONObject("input_schema"))),
            )
        }

        val genConfig = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put(
                "speechConfig",
                JSONObject().put(
                    "voiceConfig",
                    JSONObject().put(
                        "prebuiltVoiceConfig",
                        JSONObject().put("voiceName", voiceName.ifBlank { "Puck" }),
                    ),
                ),
            )

        val setup = JSONObject()
            .put("model", fullModel)
            .put("generationConfig", genConfig)
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
            )
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())
            .put(
                "realtimeInputConfig",
                JSONObject().put(
                    "automaticActivityDetection",
                    JSONObject()
                        .put("startOfSpeechSensitivity", "START_SENSITIVITY_LOW")
                        .put("endOfSpeechSensitivity", "END_SENSITIVITY_LOW")
                        .put("silenceDurationMs", 750),
                ),
            )

        if (functionDeclarations.length() > 0) {
            setup.put("tools", JSONArray().put(JSONObject().put("functionDeclarations", functionDeclarations)))
        }
        return JSONObject().put("setup", setup)
    }

    fun buildAudioChunkJson(base64Pcm16k: String): String =
        JSONObject()
            .put(
                "realtimeInput",
                JSONObject().put(
                    "audio",
                    JSONObject()
                        .put("mimeType", "audio/pcm;rate=16000")
                        .put("data", base64Pcm16k),
                ),
            )
            .toString()

    fun buildClientTextJson(text: String): String =
        JSONObject()
            .put(
                "clientContent",
                JSONObject()
                    .put(
                        "turns",
                        JSONArray().put(
                            JSONObject()
                                .put("role", "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", text))),
                        ),
                    )
                    .put("turnComplete", true),
            )
            .toString()

    fun buildToolResponseJson(id: String, name: String, result: String): String =
        JSONObject()
            .put(
                "toolResponse",
                JSONObject().put(
                    "functionResponses",
                    JSONArray().put(
                        JSONObject()
                            .put("id", id)
                            .put("name", name)
                            .put("response", JSONObject().put("result", result)),
                    ),
                ),
            )
            .toString()

    fun parseServerMessage(
        rawJson: String,
        decodeBase64: (String) -> ByteArray,
    ): List<LiveServerEvent> {
        val root = JSONObject(rawJson)
        val events = mutableListOf<LiveServerEvent>()

        if (root.has("setupComplete")) {
            events.add(LiveServerEvent.SetupComplete)
        }

        root.optJSONObject("serverContent")?.let { sc ->
            if (sc.optBoolean("interrupted", false)) {
                events.add(LiveServerEvent.Interrupted)
            }
            sc.optJSONObject("inputTranscription")?.optString("text", "")?.takeIf { it.isNotEmpty() }?.let {
                events.add(LiveServerEvent.InputTranscript(it))
            }
            sc.optJSONObject("outputTranscription")?.optString("text", "")?.takeIf { it.isNotEmpty() }?.let {
                events.add(LiveServerEvent.OutputTranscript(it))
            }
            sc.optJSONObject("modelTurn")?.optJSONArray("parts")?.let { parts ->
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    val inline = part.optJSONObject("inlineData")
                    if (inline != null) {
                        val data = inline.optString("data", "")
                        if (data.isNotEmpty()) {
                            events.add(LiveServerEvent.AudioOut24k(decodeBase64(data)))
                        }
                    }
                }
            }
            if (sc.optBoolean("turnComplete", false)) {
                events.add(LiveServerEvent.TurnComplete)
            }
        }

        root.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { calls ->
            for (i in 0 until calls.length()) {
                val c = calls.optJSONObject(i) ?: continue
                val id = c.optString("id", "live_call_$i")
                val name = c.optString("name", "")
                val args = c.optJSONObject("args") ?: JSONObject()
                if (name.isNotEmpty()) {
                    events.add(LiveServerEvent.ToolCall(id, name, args))
                }
            }
        }
        return events
    }
}

/**
 * Bidirectional WebSocket client for Gemini Live (`BidiGenerateContent`), enabling
 * natural sub-second phone-call-style voice conversations with native barge-in and tool calls.
 */
class GeminiLiveClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeSocket: WebSocket? = null

    @Volatile
    private var setupConfirmed = false

    fun connect(
        apiKey: String,
        model: String,
        voiceName: String,
        systemPrompt: String,
        tools: JSONArray,
        onEvent: (LiveServerEvent) -> Unit,
    ) {
        val prevSocket = activeSocket
        activeSocket = null
        setupConfirmed = false
        runCatching { prevSocket?.close(1000, "Reconnecting live session") }

        val cleanKey = apiKey.replace(Regex("\\s+"), "")
        if (cleanKey.isBlank()) {
            onEvent(LiveServerEvent.ClosedOrError("Gemini API key is empty", isError = true))
            return
        }

        val req = Request.Builder()
            .url(LIVE_WS_URL)
            .addHeader("x-goog-api-key", cleanKey)
            .build()

        activeSocket = httpClient.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (!shouldDispatchSocketEvent(activeSocket === webSocket)) return
                    CheviLogger.i("GeminiLive", "WebSocket connected; sending setup ($model, voice=$voiceName)")
                    val setupJson = GeminiLiveProtocol.buildSetupJson(
                        model = model,
                        voiceName = voiceName,
                        systemPrompt = systemPrompt,
                        tools = tools,
                    ).toString()
                    webSocket.send(setupJson)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (!shouldDispatchSocketEvent(activeSocket === webSocket)) return
                    handleIncomingText(text, onEvent)
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    if (!shouldDispatchSocketEvent(activeSocket === webSocket)) return
                    handleIncomingText(bytes.utf8(), onEvent)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    CheviLogger.i("GeminiLive", "WebSocket closing code=$code reason=$reason")
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    val isCurrent = activeSocket === webSocket
                    if (isCurrent) activeSocket = null
                    CheviLogger.i("GeminiLive", "WebSocket closed code=$code reason=$reason current=$isCurrent")
                    if (!shouldDispatchSocketEvent(isCurrent)) return
                    val isErr = code != 1000
                    val msg = reason.ifBlank { if (isErr) "Session closed ($code)" else "Call ended" }
                    onEvent(LiveServerEvent.ClosedOrError(msg, isError = isErr))
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    val isCurrent = activeSocket === webSocket
                    if (isCurrent) activeSocket = null
                    val code = response?.code
                    val errBody = runCatching { response?.body?.string()?.take(180) }.getOrNull()
                    val detail = errBody?.takeIf { it.isNotBlank() } ?: (t.message ?: "Connection failed")
                    CheviLogger.e("GeminiLive", "WebSocket failure (http=$code, current=$isCurrent): $detail", t)
                    if (!shouldDispatchSocketEvent(isCurrent)) return
                    onEvent(LiveServerEvent.ClosedOrError(detail, isError = true))
                }
            },
        )
    }

    fun sendPcm16k(pcmBytes: ByteArray) {
        val sock = activeSocket ?: return
        if (!setupConfirmed) return
        val b64 = Base64.encodeToString(pcmBytes, Base64.NO_WRAP)
        sock.send(GeminiLiveProtocol.buildAudioChunkJson(b64))
    }

    fun sendClientText(text: String) {
        val sock = activeSocket ?: return
        if (!setupConfirmed) return
        sock.send(GeminiLiveProtocol.buildClientTextJson(text))
    }

    fun sendToolResponse(id: String, name: String, result: String) {
        val sock = activeSocket ?: return
        if (!setupConfirmed) return
        sock.send(GeminiLiveProtocol.buildToolResponseJson(id, name, result))
    }

    fun close() {
        setupConfirmed = false
        activeSocket?.let { sock ->
            runCatching { sock.close(1000, "User ended call") }
        }
        activeSocket = null
    }

    private fun handleIncomingText(text: String, onEvent: (LiveServerEvent) -> Unit) {
        try {
            val events = GeminiLiveProtocol.parseServerMessage(text) { b64 ->
                Base64.decode(b64, Base64.DEFAULT)
            }
            events.forEach { ev ->
                when (ev) {
                    is LiveServerEvent.SetupComplete -> {
                        setupConfirmed = true
                        CheviLogger.i("GeminiLive", "Live session ready")
                    }
                    is LiveServerEvent.InputTranscript ->
                        CheviLogger.i("GeminiLive", "User: ${ev.text}")
                    is LiveServerEvent.ToolCall ->
                        CheviLogger.i("GeminiLive", "ToolCall: ${ev.name}")
                    else -> {}
                }
                onEvent(ev)
            }
        } catch (e: Exception) {
            CheviLogger.w("GeminiLive", "Failed parsing live frame: ${text.take(120)}", e)
        }
    }

    companion object {
        private const val LIVE_WS_URL =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

        fun shouldDispatchSocketEvent(isCurrentSocket: Boolean): Boolean = isCurrentSocket

        val NEURAL_VOICES = listOf(
            "Puck" to "Puck (Lively buddy)",
            "Aoede" to "Aoede (Warm female)",
            "Kore" to "Kore (Calm female)",
            "Charon" to "Charon (Deep male)",
            "Fenrir" to "Fenrir (Bold male)",
            "Zephyr" to "Zephyr (Friendly)",
        )
    }
}
