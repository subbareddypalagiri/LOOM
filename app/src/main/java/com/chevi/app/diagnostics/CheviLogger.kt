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
