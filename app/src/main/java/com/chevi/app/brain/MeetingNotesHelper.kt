package com.chevi.app.brain

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Base64
import androidx.core.content.ContextCompat
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.LocalWorkspaceStore
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.speech.WavAudioRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 1-Tap Meeting & Speaker-Call Key-Points Scribe:
 * Explicitly captures speaker/room audio into in-memory 16kHz WAV (never persisted as raw audio to disk),
 * summarizes into 3-5 key points via Gemini Multimodal Audio, extracts action items directly into
 * FriendMemoryDb To-Do tasks, and archives a quick text note.
 */
object MeetingNotesHelper {
    private const val SAMPLE_RATE = 16_000
    private const val MAX_RECORD_MS = 180_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var recordingActive = false

    @Volatile
    private var recordingJob: Job? = null

    @Volatile
    private var recordedStartedMs = 0L

    private var pcmBuffer: ByteArrayOutputStream? = null
    private val bufLock = Any()

    fun isRecording(): Boolean = recordingActive

    @SuppressLint("MissingPermission")
    fun startRecording(context: Context): String {
        val settings = SettingsStore.get(context).current()
        if (settings.privacyShieldEnabled) {
            return "Blocked: Privacy Shield is active. Turn off Privacy Shield to start Meeting Scribe."
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return "permission_needed: Grant Microphone permission in Loom Settings first."
        }
        if (recordingActive) {
            val secs = ((System.currentTimeMillis() - recordedStartedMs) / 1000L).coerceAtLeast(1L)
            return "Meeting Scribe is already recording (${secs}s elapsed)."
        }

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(3200)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            return "Could not access microphone right now — check if another app is locking mic."
        }

        val stream = ByteArrayOutputStream(SAMPLE_RATE * 2 * 15)
        synchronized(bufLock) { pcmBuffer = stream }
        recordingActive = true
        recordedStartedMs = System.currentTimeMillis()

        recordingJob = scope.launch {
            val shortBuf = ShortArray(800)
            try {
                recorder.startRecording()
                CheviLogger.i("MeetingScribe", "Started 1-tap speaker/meeting audio capture")
                while (isActive && recordingActive) {
                    if (System.currentTimeMillis() - recordedStartedMs >= MAX_RECORD_MS) {
                        CheviLogger.i("MeetingScribe", "Reached 3-minute max scribe segment")
                        break
                    }
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read > 0) {
                        val bb = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until read) bb.putShort(shortBuf[i])
                        synchronized(bufLock) {
                            stream.write(bb.array())
                        }
                    }
                }
            } catch (e: Exception) {
                CheviLogger.w("MeetingScribe", "Meeting recording interrupted", e)
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
            }
        }
        return "Listening and recording meeting/speaker key points now. Tap Sum or say 'stop meeting notes' when done."
    }

    fun stopAndSummarize(context: Context): String {
        if (!recordingActive && synchronized(bufLock) { pcmBuffer == null }) {
            return "No active meeting recording right now. Tap Notes on Floating HUD or say 'start meeting notes' first."
        }
        recordingActive = false
        val job = recordingJob
        recordingJob = null
        runCatching { Thread.sleep(160L) }
        job?.cancel()

        val pcmBytes = synchronized(bufLock) {
            val out = pcmBuffer?.toByteArray() ?: ByteArray(0)
            pcmBuffer = null
            out
        }
        if (pcmBytes.size < 6400) {
            return "Captured audio was too short to summarize — record for at least a few seconds."
        }

        val settings = SettingsStore.get(context).current()
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            return "Add your Gemini API key in Settings so Loom can summarize meeting audio."
        }

        val wavBytes = WavAudioRecorder.encodeWav(pcmBytes, SAMPLE_RATE, 1, 16)
        val b64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
        val model = settings.modelName.takeIf { it.startsWith("gemini") } ?: "gemini-2.5-flash"

        val rawSummary = queryAudioSummary(apiKey, model, b64)
        val tasks = parseTasksFromSummary(rawSummary)
        val memDb = FriendMemoryDb.get(context)
        tasks.forEach { taskTitle ->
            memDb.addTask(taskTitle, category = "meeting")
        }
        val cleanSummary = stripTaskMarkersForSpeech(rawSummary)
        LocalWorkspaceStore.get(context).addNote("Meeting Notes: ${cleanSummary.take(280)}")
        val taskSuffix = if (tasks.isNotEmpty()) " Saved ${tasks.size} action task(s) automatically." else ""
        return "$cleanSummary$taskSuffix"
    }

    private fun queryAudioSummary(apiKey: String, model: String, wavBase64: String): String {
        val candidates = listOf(model, "gemini-2.5-flash", "gemini-2.0-flash").distinct()
        for (m in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(m, "UTF-8")}:generateContent"
                val body = buildAudioSummaryRequestJson(wavBase64).toString()
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 30_000
                    setRequestProperty("content-type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    return VisionEyeHelper.extractVisionAnswer(raw)
                }
                if (conn.responseCode !in setOf(404, 503)) {
                    return "Audio summary failed (HTTP ${conn.responseCode})."
                }
            } catch (e: Exception) {
                CheviLogger.w("MeetingScribe", "Audio summary error on $m", e)
            } finally {
                conn?.disconnect()
            }
        }
        return "Could not summarize recorded audio right now."
    }

    fun buildAudioSummaryRequestJson(wavBase64: String): JSONObject {
        val parts = JSONArray()
            .put(
                JSONObject().put(
                    "text",
                    "Listen carefully to this meeting/lecture/speaker audio clip. Give 3 to 5 concise spoken Key Points in plain text (no markdown asterisks). If clear follow-up tasks or deadlines are mentioned, list each on a new line prefixed strictly with '[TASK]: '.",
                ),
            )
            .put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "audio/wav")
                        .put("data", wavBase64),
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

    fun parseTasksFromSummary(raw: String): List<String> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("[TASK]:", ignoreCase = true) }
            .map { it.substringAfter(":").trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
            .toList()

    fun stripTaskMarkersForSpeech(raw: String): String =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("[TASK]:", ignoreCase = true) }
            .joinToString(" ")
            .ifBlank { raw.trim() }
}
