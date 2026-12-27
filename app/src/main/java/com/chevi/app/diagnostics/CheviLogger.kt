package com.chevi.app.diagnostics

import android.util.Log
import com.chevi.app.security.SecurityGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogLevel { INFO, WARN, ERROR }

data class LogEntry(
    val id: Long,
    val time: String,
    val level: LogLevel,
    val tag: String,
    val message: String,
)

/**
 * Structured in-memory ring-buffer logger + Logcat bridge for the in-app Debug Logs screen.
 */
object CheviLogger {
    private const val MAX_ENTRIES = 300
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var nextId = 1L
    private val lock = Any()
    private val buffer = ArrayDeque<LogEntry>(MAX_ENTRIES)
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun i(tag: String, msg: String) {
        val safe = SecurityGuard.redactSensitiveText(msg)
        Log.i("Chevi/$tag", safe)
        append(LogLevel.INFO, tag, safe)
    }

    fun w(tag: String, msg: String, err: Throwable? = null) {
        val raw = if (err != null) "$msg (${err.javaClass.simpleName}: ${err.message})" else msg
        val safe = SecurityGuard.redactSensitiveText(raw)
        Log.w("Chevi/$tag", safe, err)
        append(LogLevel.WARN, tag, safe)
    }

    fun e(tag: String, msg: String, err: Throwable? = null) {
        val raw = if (err != null) "$msg (${err.javaClass.simpleName}: ${err.message})" else msg
        val safe = SecurityGuard.redactSensitiveText(raw)
        Log.e("Chevi/$tag", safe, err)
        append(LogLevel.ERROR, tag, safe)
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
    }

    fun formatRedactedExportText(context: android.content.Context): String {
        val snap = synchronized(lock) { buffer.toList() }
        val header = buildString {
            appendLine("=== Loom Diagnostic Log (Redacted) ===")
            appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (API ${android.os.Build.VERSION.SDK_INT})")
            appendLine("App: ${context.packageName} · Entries: ${snap.size}")
            appendLine("Note: API keys, OTPs, PINs, card numbers, and IDs are automatically redacted.")
            appendLine()
        }
        if (snap.isEmpty()) return header + "(No log entries recorded in this session.)\n"
        val body = snap.joinToString("\n") { e ->
            "[${e.time}] ${e.level.name.first()}/${e.tag}: ${SecurityGuard.redactSensitiveText(e.message)}"
        }
        return header + body + "\n"
    }

    fun shareRedactedLog(context: android.content.Context) {
        runCatching {
            val dir = java.io.File(context.cacheDir, "debug_logs").apply { mkdirs() }
            val file = java.io.File(dir, "loom_debug_log.txt")
            file.writeText(formatRedactedExportText(context), Charsets.UTF_8)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Loom Debug Log (Redacted)")
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = android.content.Intent.createChooser(shareIntent, "Share Redacted Debug Log").apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure { err ->
            e("CheviLogger", "Failed sharing redacted debug log", err)
            android.widget.Toast.makeText(context, "Could not share debug log.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun append(level: LogLevel, tag: String, msg: String) {
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) buffer.removeFirst()
            buffer.addLast(
                LogEntry(
                    id = nextId++,
                    time = fmt.format(Date()),
                    level = level,
                    tag = tag,
                    message = msg,
                )
            )
            _entries.value = buffer.toList()
        }
    }
}
