package com.chevi.app.brain

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Base64
import androidx.core.content.ContextCompat
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.VisionCaptureActivity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real-time Live Camera Vision client for Loom: grabs 1 frame via VisionCaptureActivity
 * and analyzes it with Gemini multimodal REST API so Loom sees what the user shows.
 */
object VisionEyeHelper {

    fun captureAndAnalyze(
        context: Context,
        question: String,
        lens: String = "back",
    ): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return "permission_needed: Grant Camera permission in Loom Home or Settings so Loom can see through your camera."
        }
        val settings = SettingsStore.get(context).current()
        if (settings.privacyShieldEnabled) {
            return "Blocked: Privacy Shield is active. Turn off Privacy Shield to allow camera vision."
        }
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            return "Add your Gemini API key in Settings so Loom can analyze live camera scenes."
        }

        val jpegBytes = runBlocking {
            VisionCaptureActivity.captureFrame(context, lens = lens)
        } ?: return "Could not grab a camera frame right now — make sure camera isn't busy in another app."

        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val prompt = question.trim().ifBlank { "Describe clearly what you see in front of the camera and anything helpful." }
        val model = settings.modelName.takeIf { it.startsWith("gemini") } ?: "gemini-2.5-flash"

        return queryGeminiVision(apiKey, model, prompt, b64)
    }

    private fun queryGeminiVision(apiKey: String, model: String, question: String, jpegBase64: String): String {
        val candidates = listOf(model, "gemini-2.5-flash", "gemini-2.0-flash").distinct()
        for (m in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(m, "UTF-8")}:generateContent"
                val body = buildVisionRequestJson(question, jpegBase64).toString()
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 25_000
                    setRequestProperty("content-type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    return extractVisionAnswer(raw)
                }
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                CheviLogger.w("VisionEye", "HTTP $code on $m: ${err.take(120)}")
                if (code !in setOf(404, 503)) {
                    return "Vision check failed (HTTP $code)."
                }
            } catch (e: Exception) {
                CheviLogger.w("VisionEye", "Vision error on $m", e)
            } finally {
                conn?.disconnect()
            }
        }
        return "Could not complete visual analysis right now."
    }

    fun buildVisionRequestJson(question: String, jpegBase64: String): JSONObject {
        val parts = JSONArray()
            .put(
                JSONObject().put(
                    "text",
                    "You are Loom, the user's earbuds AI companion seeing through their phone camera. Answer concisely in 2-4 crisp natural spoken sentences: $question",
                ),
            )
            .put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", jpegBase64),
                ),
            )
        return JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts),
            ),
        )
    }

    fun extractVisionAnswer(rawJson: String): String {
        val root = JSONObject(rawJson)
        val cands = root.optJSONArray("candidates") ?: return "No visual answer returned."
        if (cands.length() == 0) return "No visual answer returned."
        val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return "Empty vision output."
        val text = buildString {
            for (i in 0 until parts.length()) {
                val t = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (t.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append(t.trim())
                }
            }
        }
        return text.ifBlank { "I saw the frame, but couldn't describe it clearly." }
    }
}
