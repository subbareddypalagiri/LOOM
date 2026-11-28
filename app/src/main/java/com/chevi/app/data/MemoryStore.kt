package com.chevi.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Thread-safe in-memory conversation buffer for Phase 1 (last 20 messages).
 * Local Room persistence for profile facts & memories will be added in Phase 3.
 */
class MemoryStore(private val maxMessages: Int = 20) {
    private val history = JSONArray()

    @Synchronized
    fun appendUserText(text: String) {
        history.put(JSONObject().put("role", "user").put("content", text))
        trim()
    }

    @Synchronized
    fun appendUserAudio(wavBase64: String) {
        history.put(
            JSONObject()
                .put("role", "user")
                .put("inline_wav_base64", wavBase64)
                .put("content", "[Voice message]"),
        )
        trim()
    }

    @Synchronized
    fun stripInlineAudioFromHistory() {
        for (i in 0 until history.length()) {
            val msg = history.optJSONObject(i) ?: continue
            if (msg.has("inline_wav_base64")) {
                msg.remove("inline_wav_base64")
            }
        }
    }

    @Synchronized
    fun appendAssistantContent(content: JSONArray) {
        history.put(JSONObject().put("role", "assistant").put("content", content))
        trim()
    }

    @Synchronized
    fun appendToolResults(results: JSONArray) {
        history.put(JSONObject().put("role", "user").put("content", results))
        trim()
    }

    @Synchronized
    fun snapshotMessages(): JSONArray = JSONArray(history.toString())

    @Synchronized
    fun clear() {
        while (history.length() > 0) history.remove(0)
    }

    private fun trim() {
        // Keep tool_use / tool_result pairs intact by never starting history with a tool_result user turn.
        while (history.length() > maxMessages) {
            history.remove(0)
        }
        while (history.length() > 0) {
            val first = history.optJSONObject(0) ?: break
            val content = first.opt("content")
            val isToolResultTurn = first.optString("role") == "user" &&
                content is JSONArray &&
                content.optJSONObject(0)?.optString("type") == "tool_result"
            if (isToolResultTurn) {
                history.remove(0)
            } else {
                break
            }
        }
    }
}
