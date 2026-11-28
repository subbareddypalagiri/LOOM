package com.chevi.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DailyUsage(
    val dateKey: String,
    val voiceSeconds: Long,
    val requests: Int,
    val clientId: String,
)

/**
 * Tracks per-day voice seconds and request counts so backend proxy limits
 * (free tier daily voice-minute quota) can be enforced per request.
 */
class UsageTracker private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("chevi_usage", Context.MODE_PRIVATE)
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _usage = MutableStateFlow(loadToday())
    val usage: StateFlow<DailyUsage> = _usage.asStateFlow()

    fun recordTurn(voiceDurationMs: Long, addRequest: Boolean = true) {
        synchronized(this) {
            val today = currentDateKey()
            val prev = if (prefs.getString("date", "") == today) loadToday() else DailyUsage(today, 0L, 0, getOrCreateClientId())
            val addedSec = (voiceDurationMs / 1000L).coerceAtLeast(1L)
            val next = prev.copy(
                voiceSeconds = prev.voiceSeconds + addedSec,
                requests = prev.requests + if (addRequest) 1 else 0,
            )
            prefs.edit()
                .putString("date", today)
                .putLong("seconds", next.voiceSeconds)
                .putInt("requests", next.requests)
                .apply()
            _usage.value = next
        }
    }

    fun isFreeQuotaReached(limitMinutes: Int): Boolean {
        val current = refreshIfNewDay()
        return limitMinutes > 0 && current.voiceSeconds >= limitMinutes * 60L
    }

    fun refreshIfNewDay(): DailyUsage {
        val today = currentDateKey()
        if (_usage.value.dateKey != today) {
            val fresh = DailyUsage(today, 0L, 0, getOrCreateClientId())
            prefs.edit().putString("date", today).putLong("seconds", 0L).putInt("requests", 0).apply()
            _usage.value = fresh
        }
        return _usage.value
    }

    private fun loadToday(): DailyUsage {
        val today = currentDateKey()
        val storedDate = prefs.getString("date", "")
        val id = getOrCreateClientId()
        return if (storedDate == today) {
            DailyUsage(today, prefs.getLong("seconds", 0L), prefs.getInt("requests", 0), id)
        } else {
            DailyUsage(today, 0L, 0, id)
        }
    }

    private fun getOrCreateClientId(): String {
        val existing = prefs.getString("client_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString("client_id", created).apply()
        return created
    }

    private fun currentDateKey(): String = dateFmt.format(Date())

    companion object {
        @Volatile
        private var instance: UsageTracker? = null

        fun get(context: Context): UsageTracker =
            instance ?: synchronized(this) {
                instance ?: UsageTracker(context).also { instance = it }
            }
    }
}
