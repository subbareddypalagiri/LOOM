package com.chevi.app.tools

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.LocalWorkspaceStore
import com.chevi.app.data.SettingsStore
import com.chevi.app.phone.SafetyCallHelper
import com.chevi.app.service.BudsService
import org.json.JSONObject

/**
 * Registers Phase 3 AI Friend Companion tools:
 * long-term SQLite memory, mood journaling, live weather & 2-min news briefing,
 * voice flashcards/study quiz, context profiles, fake rescue call, and SOS alert.
 */
object Phase3Tools {
    fun registerAll(
        register: (ToolDefinition) -> Unit,
        launchOrNotify: (Context, Intent, String) -> String,
    ) {
        register(
            ToolDefinition(
                name = "remember_fact",
                description = "Save an important personal fact, preference, friend/family name, city, exam/goal, or joke to long-term memory",
                properties = listOf(
                    ToolProp("category", "string", "One of: preference, person, goal, habit, joke, city, other"),
                    ToolProp("key", "string", "Short descriptive key e.g. hometown, best_friend, exam_date, coffee_order"),
                    ToolProp("value", "string", "Fact value to remember across sessions"),
                ),
                executor = { ctx, a ->
                    val cat = a.optString("category", "other")
                    val key = a.getString("key")
                    val value = a.getString("value")
                    FriendMemoryDb.get(ctx).rememberFact(cat, key, value)
                    "Remembered ($cat): $key = $value"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "recall_memories",
                description = "Search long-term memories, saved personal facts, and recent mood journal check-ins",
                properties = listOf(
                    ToolProp("query", "string", "Optional keyword to filter memories (leave empty for latest facts)", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val query = a.optString("query", "")
                    val facts = db.searchFacts(query, limit = 10)
                    val journals = db.recentJournal(limit = 3)
                    if (facts.isEmpty() && journals.isEmpty()) {
                        "No saved memories match '$query' yet."
                    } else {
                        buildString {
                            if (facts.isNotEmpty()) {
                                append("Facts: ")
                                append(facts.joinToString("; ") { "${it.key.replace('_', ' ')}=${it.value}" })
                            }
                            if (journals.isNotEmpty()) {
                                if (isNotEmpty()) append(" | ")
                                append("Recent journal: ")
                                append(journals.joinToString("; ") { "[${it.mood}] ${it.summary}" })
                            }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "log_mood_journal",
                description = "Save a daily mood check-in or personal journal reflection locally",
                properties = listOf(
                    ToolProp("mood", "string", "Mood label e.g. happy, stressed, tired, excited, calm"),
                    ToolProp("summary", "string", "Short 1-2 sentence summary of what the user shared"),
                ),
                executor = { ctx, a ->
                    val mood = a.getString("mood")
                    val summary = a.getString("summary")
                    FriendMemoryDb.get(ctx).addJournal(mood, summary)
                    "Logged journal check-in ($mood)."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "get_weather",
                description = "Get live current weather and forecast for a city (uses saved home city if omitted)",
                properties = listOf(
                    ToolProp("city", "string", "City name e.g. Hyderabad, Bengaluru, Mumbai", required = false),
                ),
                executor = { ctx, a ->
                    val city = a.optString("city", "").ifBlank {
                        FriendMemoryDb.get(ctx).getState(FriendMemoryDb.STATE_DEFAULT_CITY, "Hyderabad")
                    }
                    BriefingHelper.fetchWeather(city)
                },
            ),
        )

        register(
            ToolDefinition(
                name = "get_news",
                description = "Fetch concise live news headlines for a topic (india, cricket, tech, business, or custom query)",
                properties = listOf(
                    ToolProp("topic", "string", "Topic like india, cricket, tech, telugu, hyderabad", required = false),
                ),
                executor = { _, a ->
                    val topic = a.optString("topic", "india")
                    BriefingHelper.fetchNewsHeadlines(topic, maxItems = 5)
                },
            ),
        )

        register(
            ToolDefinition(
                name = "morning_briefing",
                description = "Fetch a 2-minute friend briefing combining live weather, top news headlines, and saved reminders",
                properties = listOf(
                    ToolProp("city", "string", "Optional city for weather", required = false),
                    ToolProp("topic", "string", "Optional news focus e.g. india, cricket, tech", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val city = a.optString("city", "").ifBlank {
                        db.getState(FriendMemoryDb.STATE_DEFAULT_CITY, "Hyderabad")
                    }
                    val topic = a.optString("topic", "india")
                    val weather = BriefingHelper.fetchWeather(city)
                    val news = BriefingHelper.fetchNewsHeadlines(topic, maxItems = 4)
                    val reminders = LocalWorkspaceStore.get(ctx).getReminders()
                    val reminderText = if (reminders.isEmpty()) {
                        "No pending reminders."
                    } else {
                        "Reminders: " + reminders.take(4).joinToString(", ") { it.title } + "."
                    }
                    "$weather $reminderText Headlines: $news"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "study_quiz",
                description = "Eyes-free study & interview flashcard companion: pick next question, add a flashcard, record answer result, or list topics",
                properties = listOf(
                    ToolProp("action", "string", "One of: next_question, add_card, mark_correct, mark_review, list_topics"),
                    ToolProp("topic", "string", "Optional topic e.g. Interview Prep, Spoken English, Biology", required = false),
                    ToolProp("card_id", "integer", "Card ID for mark_correct or mark_review", required = false),
                    ToolProp("question", "string", "Question text when adding a card", required = false),
                    ToolProp("answer", "string", "Answer text when adding a card", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    when (a.getString("action").trim().lowercase()) {
                        "add_card" -> {
                            val topic = a.optString("topic", "General")
                            val q = a.optString("question", "")
                            val ans = a.optString("answer", "")
                            if (q.isBlank() || ans.isBlank()) {
                                "Need both question and answer to save a study card."
                            } else {
                                db.addStudyCard(topic, q, ans)
                                "Added study card under $topic."
                            }
                        }
                        "mark_correct" -> {
                            val id = a.optLong("card_id", -1L)
                            if (id > 0) db.markCardReviewed(id, true)
                            "Marked mastered! Ready for the next card whenever you are."
                        }
                        "mark_review" -> {
                            val id = a.optLong("card_id", -1L)
                            if (id > 0) db.markCardReviewed(id, false)
                            "Marked for review again soon."
                        }
                        "list_topics" -> {
                            val topics = db.listStudyTopics()
                            if (topics.isEmpty()) "No study topics yet." else "Study topics: ${topics.joinToString(", ")}"
                        }
                        else -> {
                            val card = db.nextStudyCard(a.optString("topic", ""))
                            if (card == null) {
                                "No study cards found for that topic yet. Want to add one?"
                            } else {
                                "Card #${card.id} (${card.topic}): Question: ${card.question} | Answer hint (hold until user answers): ${card.answer}"
                            }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "set_context_profile",
                description = "Switch Loom's adaptive context profile (normal, commute, gym, study, sleep)",
                properties = listOf(
                    ToolProp("profile", "string", "One of: normal, commute, gym, study, sleep"),
                ),
                executor = { ctx, a ->
                    val p = a.getString("profile").trim().lowercase()
                    val valid = setOf("normal", "commute", "gym", "study", "sleep")
                    val chosen = if (p in valid) p else "normal"
                    FriendMemoryDb.get(ctx).setContextProfile(chosen)
                    if (chosen == "study" || chosen == "sleep") {
                        val nm = ctx.getSystemService(NotificationManager::class.java)
                        if (nm.isNotificationPolicyAccessGranted) {
                            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                        }
                    }
                    "Context profile set to $chosen."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "trigger_fake_call",
                description = "Trigger or stop a realistic simulated incoming phone call ringtone to rescue the user from awkward situations",
                properties = listOf(
                    ToolProp("action", "string", "start or stop", required = false),
                    ToolProp("caller_name", "string", "Caller name to show e.g. Amma, Boss, Ravi", required = false),
                    ToolProp("delay_seconds", "integer", "Seconds before ringtone starts (0-120, default 5)", required = false),
                ),
                executor = { ctx, a ->
                    val action = a.optString("action", "start").trim().lowercase()
                    if (action == "stop" || action == "cancel") {
                        SafetyCallHelper.stopFakeCall(ctx)
                    } else {
                        val name = a.optString("caller_name", "Amma")
                        val delay = a.optInt("delay_seconds", 5)
                        SafetyCallHelper.triggerFakeCall(ctx, name, delay)
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "set_emergency_contact",
                description = "Save or check the user's SOS emergency contact name and phone number",
                properties = listOf(
                    ToolProp("name", "string", "Emergency contact name"),
                    ToolProp("phone", "string", "Emergency phone number"),
                ),
                executor = { ctx, a ->
                    val name = a.getString("name")
                    val phone = a.getString("phone")
                    FriendMemoryDb.get(ctx).setSosContact(name, phone)
                    "Saved SOS emergency contact: $name ($phone)."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "trigger_sos",
                description = "Initiate an emergency SOS call and alert to the saved emergency contact",
                properties = listOf(
                    ToolProp("message", "string", "Optional SOS message context", required = false),
                ),
                needsConfirmation = true,
                confirmationPrompt = { _ -> "Start emergency SOS call to your saved emergency contact now? Say yes or no." },
                executor = { ctx, a ->
                    val sos = FriendMemoryDb.get(ctx).getSosContact()
                        ?: return@ToolDefinition "No SOS emergency contact saved yet. Tell me a name and phone number first or set it in Settings."
                    val (_, phone) = sos
                    val msg = a.optString("message", "I need help urgently. Please call me back.")
                    val hasCall = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) ==
                        PackageManager.PERMISSION_GRANTED
                    val callResult = if (hasCall) {
                        launchOrNotify(ctx, Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(phone)}")), "SOS Call ${sos.first}")
                    } else {
                        launchOrNotify(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")), "SOS Dial ${sos.first}")
                    }
                    val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}"))
                        .putExtra("sms_body", "SOS from Loom: $msg")
                    launchOrNotify(ctx, smsIntent, "SOS SMS ${sos.first}")
                    "SOS initiated for ${sos.first} ($callResult)."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "change_voice",
                description = "Switch Loom's neural speaking voice immediately (Puck, Aoede, Kore, Charon, Fenrir, Zephyr, or male/female/calm)",
                properties = listOf(
                    ToolProp("voice", "string", "Voice name (Puck, Aoede, Kore, Charon, Fenrir, Zephyr) or style like female/male/calm/upbeat"),
                ),
                executor = { ctx, a ->
                    val raw = a.getString("voice").trim().lowercase()
                    val picked = when {
                        "aoede" in raw -> "Aoede"
                        "kore" in raw -> "Kore"
                        "charon" in raw -> "Charon"
                        "fenrir" in raw -> "Fenrir"
                        "zephyr" in raw -> "Zephyr"
                        "puck" in raw -> "Puck"
                        "female" in raw || "girl" in raw || "woman" in raw -> {
                            if (SettingsStore.get(ctx).current().liveVoiceName == "Aoede") "Kore" else "Aoede"
                        }
                        "calm" in raw || "soft" in raw || "bright" in raw -> "Zephyr"
                        "deep" in raw || "serious" in raw -> "Charon"
                        "male" in raw || "boy" in raw -> "Puck"
                        else -> {
                            val options = listOf("Puck", "Aoede", "Kore", "Charon", "Fenrir", "Zephyr")
                            val cur = SettingsStore.get(ctx).current().liveVoiceName
                            options[(options.indexOf(cur) + 1) % options.size]
                        }
                    }
                    SettingsStore.get(ctx).update { it.copy(liveVoiceName = picked) }
                    BudsService.reconnectLiveForNewVoice(ctx)
                    "Switched Loom voice to $picked."
                },
            ),
        )
    }
}
