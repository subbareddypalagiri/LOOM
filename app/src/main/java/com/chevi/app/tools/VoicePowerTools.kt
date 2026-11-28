package com.chevi.app.tools

import android.content.ClipboardManager
import android.content.Context
import com.chevi.app.data.ExpenseEntry
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.security.SecurityGuard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Additional hands-free earbuds companion superpowers:
 * 1) screen_tldr: summarize long articles, group chats, or pages aloud
 * 2) smart_clipboard: read clipboard or paste directly into the open screen input
 * 3) expense_tracker: voice expense & friend-split ledger
 * 4) habit_streak: daily micro-habit check-ins & consecutive streak tracking
 * 5) park_spot: voice parking/locker/item location memory with timestamp
 */
object VoicePowerTools {

    fun registerAll(register: (ToolDefinition) -> Unit) {
        register(
            ToolDefinition(
                name = "screen_tldr",
                description = "Read and extract ordered visible text from the current article, chat thread, email, or web page so Loom can summarize it aloud hands-free",
                properties = emptyList(),
                executor = { _, _ ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition "permission_needed: Enable 'Loom Screen Control' in Accessibility Settings to read the current screen."
                    svc.extractOrderedScreenContent(maxItems = 80)
                },
            ),
        )

        register(
            ToolDefinition(
                name = "smart_clipboard",
                description = "Read the phone clipboard aloud or paste the copied text directly into the active input box on screen (with safety masking for bare PINs/cards)",
                properties = listOf(
                    ToolProp("action", "string", "One of: read, paste_here, paste_and_send"),
                    ToolProp("field_hint", "string", "Optional input box hint when pasting", required = false),
                ),
                executor = { ctx, a ->
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim().orEmpty()
                    if (clip.isBlank()) {
                        return@ToolDefinition "Your clipboard is currently empty."
                    }
                    if (looksSensitivePinOrCard(clip) || SecurityGuard.containsSensitiveScreenContent(clip)) {
                        return@ToolDefinition "Clipboard looks like a private PIN, OTP, or card number, so Loom masked it for your safety."
                    }
                    val safeClip = SecurityGuard.redactSensitiveText(clip)
                    when (a.optString("action", "read").trim().lowercase()) {
                        "paste_here", "paste" -> {
                            val svc = LoomAccessibilityService.instance
                                ?: return@ToolDefinition "Clipboard has '${safeClip.take(120)}'. Enable 'Loom Screen Control' to auto-paste into apps."
                            svc.typeText(text = safeClip, fieldHint = a.optString("field_hint", ""), submit = false)
                        }
                        "paste_and_send", "paste_submit" -> {
                            val svc = LoomAccessibilityService.instance
                                ?: return@ToolDefinition "Clipboard has '${safeClip.take(120)}'. Enable 'Loom Screen Control' to auto-paste & send."
                            svc.typeText(text = safeClip, fieldHint = a.optString("field_hint", ""), submit = true)
                        }
                        else -> "Clipboard content: ${safeClip.take(500)}"
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "expense_tracker",
                description = "Track daily voice expenses, split bills with friends, or hear daily/weekly/monthly spending totals",
                properties = listOf(
                    ToolProp("action", "string", "One of: add, summary, split_status, clear"),
                    ToolProp("amount", "number", "Amount spent (in rupees/local currency) when adding", required = false),
                    ToolProp("category", "string", "e.g. food, travel, shopping, bills, entertainment, other", required = false),
                    ToolProp("note", "string", "Short description e.g. biryani, metro ticket, groceries", required = false),
                    ToolProp("split_with", "string", "Optional friend name if split evenly with them", required = false),
                    ToolProp("period", "string", "For summary: today, week, or month (default week)", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val action = a.optString("action", "summary").trim().lowercase()
                    when (action) {
                        "add" -> {
                            val amt = a.optDouble("amount", 0.0)
                            if (amt <= 0.0) {
                                return@ToolDefinition "Tell me the expense amount to log (e.g. 250 rupees for lunch)."
                            }
                            val cat = a.optString("category", "general").ifBlank { "general" }
                            val note = a.optString("note", cat).ifBlank { cat }
                            val split = a.optString("split_with", "").trim()
                            val saved = db.addExpense(amt, cat, note, split)
                            val splitNote = if (saved.splitWith.isNotBlank()) {
                                " Split 50/50 with ${saved.splitWith} (each owes ₹${formatRupees(amt / 2.0)})."
                            } else {
                                ""
                            }
                            "Logged ₹${formatRupees(saved.amount)} for ${saved.note} (${saved.category}).$splitNote"
                        }
                        "split_status" -> {
                            val rows = db.listExpensesSince(sinceDaysAgoMs(30), limit = 80).filter { it.splitWith.isNotBlank() }
                            if (rows.isEmpty()) {
                                "No shared/split expenses logged in the last 30 days."
                            } else {
                                val byPerson = rows.groupBy { it.splitWith }
                                byPerson.entries.joinToString(" | ") { (person, list) ->
                                    val share = list.sumOf { it.amount / 2.0 }
                                    "$person: half-share ₹${formatRupees(share)} across ${list.size} item(s)"
                                }
                            }
                        }
                        "clear" -> {
                            val removed = db.clearExpenses()
                            "Cleared $removed expense entries."
                        }
                        else -> {
                            val period = a.optString("period", "week").trim().lowercase()
                            val sinceMs = when (period) {
                                "today" -> startOfTodayMs()
                                "month" -> sinceDaysAgoMs(30)
                                else -> sinceDaysAgoMs(7)
                            }
                            val entries = db.listExpensesSince(sinceMs, limit = 100)
                            summarizeExpenses(period, entries)
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "habit_streak",
                description = "Check in on a daily personal habit (gym, water, reading, coding, walk) to build consecutive day streaks or list current streaks",
                properties = listOf(
                    ToolProp("action", "string", "One of: check_in, status"),
                    ToolProp("habit", "string", "Habit name e.g. gym, water, reading, walk, meditation", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val action = a.optString("action", "status").trim().lowercase()
                    val habit = a.optString("habit", "").trim()
                    if (action == "check_in" && habit.isNotBlank()) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val cal = Calendar.getInstance()
                        val today = fmt.format(cal.time)
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                        val yesterday = fmt.format(cal.time)
                        val updated = db.checkInHabit(habit, today, yesterday)
                        "Checked in '${updated.name}'! Current streak: ${updated.streakCount} day(s)."
                    } else {
                        val list = db.listHabitStreaks(12)
                        if (list.isEmpty()) {
                            "No habit streaks started yet — say something like 'Gym done today' to start Day 1!"
                        } else {
                            list.joinToString(" | ") { "${it.name}: ${it.streakCount} day(s) (last ${it.lastDay})" }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "park_spot",
                description = "Save, recall, or clear where the user parked their bike/car or kept an important item",
                properties = listOf(
                    ToolProp("action", "string", "One of: save, find, clear"),
                    ToolProp("location", "string", "Parking bay, pillar, floor, or landmark note", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    when (a.optString("action", "find").trim().lowercase()) {
                        "save" -> {
                            val loc = a.optString("location", "").trim()
                            if (loc.isBlank()) {
                                "Tell me the spot note (e.g. Basement 2, pillar C4 near lift)."
                            } else {
                                db.setState(FriendMemoryDb.STATE_PARK_SPOT, loc)
                                db.setState(FriendMemoryDb.STATE_PARK_AT_MS, System.currentTimeMillis().toString())
                                "Pinned your spot: $loc"
                            }
                        }
                        "clear" -> {
                            db.setState(FriendMemoryDb.STATE_PARK_SPOT, "")
                            db.setState(FriendMemoryDb.STATE_PARK_AT_MS, "")
                            "Cleared saved parking spot."
                        }
                        else -> {
                            val spot = db.getState(FriendMemoryDb.STATE_PARK_SPOT, "")
                            if (spot.isBlank()) {
                                "No parking or spot note saved right now."
                            } else {
                                val savedMs = db.getState(FriendMemoryDb.STATE_PARK_AT_MS, "").toLongOrNull() ?: 0L
                                val mins = if (savedMs > 0L) ((System.currentTimeMillis() - savedMs) / 60_000L).coerceAtLeast(0L) else -1L
                                val ago = if (mins >= 60L) "${mins / 60L}h ${mins % 60L}m ago" else if (mins >= 0L) "${mins}m ago" else "recently"
                                "Saved spot ($ago): $spot"
                            }
                        }
                    }
                },
            ),
        )
    }

    fun looksSensitivePinOrCard(text: String): Boolean {
        val trimmed = text.trim()
        val compact = trimmed.replace(Regex("[\\s\\-]"), "")
        val hasSecretApiKey = Regex("^(AIza|gsk_|sk-)").containsMatchIn(trimmed)
        return hasSecretApiKey || compact.matches(Regex("^\\d{4,6}$")) || compact.matches(Regex("^\\d{13,19}$"))
    }

    fun summarizeExpenses(periodLabel: String, entries: List<ExpenseEntry>): String {
        if (entries.isEmpty()) return "No expenses logged for $periodLabel yet."
        val total = entries.sumOf { it.amount }
        val topCats = entries.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .joinToString(", ") { "${it.key}: ₹${formatRupees(it.value)}" }
        return "${periodLabel.replaceFirstChar { it.uppercase() }} spending total: ₹${formatRupees(total)} across ${entries.size} item(s). Top categories: $topCats."
    }

    private fun formatRupees(value: Double): String {
        val rounded = Math.round(value)
        return if (kotlin.math.abs(value - rounded) < 0.01) rounded.toString() else String.format(Locale.US, "%.2f", value)
    }

    private fun startOfTodayMs(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun sinceDaysAgoMs(days: Int): Long = System.currentTimeMillis() - days * 86_400_000L
}
