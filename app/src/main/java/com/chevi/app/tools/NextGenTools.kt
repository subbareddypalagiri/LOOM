package com.chevi.app.tools

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.phone.MediaControlHelper
import com.chevi.app.phone.SafetyCallHelper

/**
 * Standout voice-first AI companion features tailored for earbuds + phone automation:
 * 1) 1-Word Smart Routines (ride/focus/gym/sleep/normal)
 * 2) Doomscroll Brake & Screen Focus Coach
 * 3) Live In-App Price Detective (reads screen product title & checks stores)
 * 4) Earbud People Whisper (relationship + promise/topic recall)
 * 5) Walk-With-Me Bodyguard mode (active check-ins, instant rescue ring, SOS summary)
 */
object NextGenTools {

    fun registerAll(
        register: (ToolDefinition) -> Unit,
        launchOrNotify: (Context, Intent, String) -> String,
    ) {
        register(
            ToolDefinition(
                name = "smart_mode_routine",
                description = "Run a multi-step 1-word smart phone mode: ride (maps + driving music + volume), focus (exit social feed + DND + study tone), gym (high volume + workout music), sleep (DND + low volume), or normal",
                properties = listOf(
                    ToolProp("mode", "string", "One of: ride, focus, gym, sleep, normal"),
                    ToolProp("destination", "string", "Optional destination for ride mode (uses saved home if omitted)", required = false),
                    ToolProp("music_query", "string", "Optional playlist/song vibe for ride or gym mode", required = false),
                ),
                executor = { ctx, a ->
                    val mode = a.getString("mode").trim().lowercase()
                    val db = FriendMemoryDb.get(ctx)
                    val am = ctx.getSystemService(AudioManager::class.java)
                    val nm = ctx.getSystemService(NotificationManager::class.java)
                    val actions = mutableListOf<String>()

                    when (mode) {
                        "ride", "drive", "commute" -> {
                            db.setContextProfile("commute")
                            setMediaPercent(am, 75)
                            actions += "commute profile + 75% media audio"
                            val dest = a.optString("destination", "").trim()
                                .ifBlank { db.getState(FriendMemoryDb.STATE_HOME_PLACE, "") }
                            if (dest.isNotBlank()) {
                                val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(dest)}&mode=d"))
                                    .setPackage("com.google.android.apps.maps")
                                val resolved = if (mapIntent.resolveActivity(ctx.packageManager) != null) mapIntent else Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(dest)}"))
                                actions += launchOrNotify(ctx, resolved, "Ride Maps to $dest")
                            }
                            val q = a.optString("music_query", "Telugu driving hits").ifBlank { "Telugu driving hits" }
                            actions += MediaControlHelper.playSearch(ctx, q, "auto") { i, lbl -> launchOrNotify(ctx, i, lbl) }
                        }
                        "focus", "study" -> {
                            db.setContextProfile("study")
                            if (nm.isNotificationPolicyAccessGranted) {
                                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                                actions += "DND priority on"
                            }
                            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                            LoomAccessibilityService.instance?.performGlobal("home")
                            LoomAccessibilityService.resetFeedHabit()
                            actions += "paused media + exited distracting screen"
                        }
                        "gym", "workout" -> {
                            db.setContextProfile("gym")
                            setMediaPercent(am, 85)
                            val q = a.optString("music_query", "high energy Telugu gym mass beats").ifBlank { "workout mass hits" }
                            actions += "85% workout volume"
                            actions += MediaControlHelper.playSearch(ctx, q, "auto") { i, lbl -> launchOrNotify(ctx, i, lbl) }
                        }
                        "sleep", "night" -> {
                            db.setContextProfile("sleep")
                            setMediaPercent(am, 25)
                            if (nm.isNotificationPolicyAccessGranted) {
                                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                                actions += "DND priority on"
                            }
                            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                            actions += "sleep profile + 25% gentle audio"
                        }
                        else -> {
                            db.setContextProfile("normal")
                            if (nm.isNotificationPolicyAccessGranted) {
                                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                            }
                            actions += "restored normal mode"
                        }
                    }
                    "Activated $mode mode: ${actions.joinToString(" | ")}"
                },
            ),
        )

        register(
            ToolDefinition(
                name = "doomscroll_coach",
                description = "Check how long the user has been scrolling short-video/social feeds (Instagram, YouTube, etc.) or break the scroll loop by exiting to Home",
                properties = listOf(
                    ToolProp("action", "string", "One of: status, brake, reset"),
                ),
                executor = { _, a ->
                    val action = a.getString("action").trim().lowercase()
                    when (action) {
                        "brake", "stop", "exit" -> {
                            val snap = LoomAccessibilityService.getFeedHabitSnapshot()
                            LoomAccessibilityService.instance?.performGlobal("home")
                            LoomAccessibilityService.resetFeedHabit()
                            "Doomscroll brake applied: left ${snap.appName} after ${snap.minutes}m (${snap.scrollCount} swipes) and returned Home."
                        }
                        "reset" -> {
                            LoomAccessibilityService.resetFeedHabit()
                            "Reset scroll habit counter."
                        }
                        else -> {
                            val snap = LoomAccessibilityService.getFeedHabitSnapshot()
                            if (snap.appName == "none") {
                                "No active short-video scroll streak right now."
                            } else {
                                "Active feed streak in ${snap.appName}: ${snap.minutes} min(s), ${snap.scrollCount} scroll events."
                            }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "price_detective",
                description = "Compare price for whatever product is on the user's current screen (or spoken product name) across Amazon, Flipkart, or Google Shopping",
                properties = listOf(
                    ToolProp("product", "string", "Optional product name; leave blank to auto-read from current app screen", required = false),
                    ToolProp("store", "string", "Preferred store: amazon, flipkart, or google", required = false),
                ),
                executor = { ctx, a ->
                    val spoken = a.optString("product", "").trim()
                    val candidate = spoken.ifBlank {
                        val visible = LoomAccessibilityService.instance?.extractVisibleLabels(maxItems = 35).orEmpty()
                        extractBestProductCandidate(visible)
                    }
                    if (candidate.isBlank()) {
                        return@ToolDefinition "Could not spot a product title on screen — tell me the product name and I will check Amazon or Flipkart right away."
                    }
                    val store = a.optString("store", "amazon").trim().lowercase()
                    val (uri, pkg) = AppAndDeviceTools.searchUriForApp(store, candidate)
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                    if (pkg != null && isPkgInstalled(ctx, pkg)) {
                        intent.setPackage(pkg)
                    }
                    val launched = launchOrNotify(ctx, intent, "Price check '$candidate' on $store")
                    "$launched | Checked '$candidate' on $store."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "people_whisper",
                description = "Remember or whisper quick 1-line context about a friend, family member, or colleague before a chat or call (last topic, promise, relation)",
                properties = listOf(
                    ToolProp("action", "string", "One of: save, who, list"),
                    ToolProp("name", "string", "Person name e.g. Rahul, Priya, Boss", required = false),
                    ToolProp("relation", "string", "Relationship e.g. friend, cousin, manager", required = false),
                    ToolProp("note", "string", "Topic, promise, birthday, or detail to whisper later", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val action = a.getString("action").trim().lowercase()
                    val name = a.optString("name", "").trim()
                    when (action) {
                        "save" -> {
                            val note = a.optString("note", "").trim()
                            if (name.isBlank() || note.isBlank()) {
                                "Need both person name and note to save people context."
                            } else {
                                val saved = db.upsertPersonNote(name, a.optString("relation", "friend"), note)
                                "Saved whisper note for ${saved.name} (${saved.relation}): ${saved.lastTopic}"
                            }
                        }
                        "list" -> {
                            val list = db.listPeopleNotes(10)
                            if (list.isEmpty()) {
                                "No people whisper notes saved yet."
                            } else {
                                list.joinToString(" | ") { "${it.name} (${it.relation}): ${it.lastTopic}" }
                            }
                        }
                        else -> {
                            val match = if (name.isNotBlank()) db.findPersonNote(name) else null
                            if (match == null) {
                                "No saved whisper note for '${name.ifBlank { "that person" }}' yet."
                            } else {
                                "${match.name} (${match.relation}): ${match.lastTopic}"
                            }
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "walk_with_me",
                description = "Start, check in, stop, or trigger panic rescue during a solo night walk-with-me bodyguard session",
                properties = listOf(
                    ToolProp("action", "string", "One of: start, checkin, panic, stop"),
                    ToolProp("note", "string", "Optional route or landmark note e.g. walking from metro to hostel", required = false),
                ),
                executor = { ctx, a ->
                    val db = FriendMemoryDb.get(ctx)
                    val action = a.getString("action").trim().lowercase()
                    val note = a.optString("note", "").trim()
                    when (action) {
                        "start" -> {
                            val now = System.currentTimeMillis()
                            db.setState(FriendMemoryDb.STATE_WALK_SESSION_START, now.toString())
                            if (note.isNotBlank()) db.rememberFact("safety", "walk_route", note)
                            val sos = db.getSosContact()?.let { "${it.first} (${it.second})" } ?: "not configured yet"
                            "Walk-With-Me bodyguard active. Route: ${note.ifBlank { "local walk" }}. SOS contact: $sos. Say 'red signal' anytime for rescue ring/SOS."
                        }
                        "panic" -> {
                            val fake = SafetyCallHelper.triggerFakeCall(ctx, "Amma", delaySeconds = 0)
                            val sos = db.getSosContact()
                            if (sos != null) {
                                "$fake Also say 'trigger SOS' if you want me to dial ${sos.first} (${sos.second}) immediately."
                            } else {
                                "$fake No SOS contact saved yet — tell me one anytime."
                            }
                        }
                        "stop" -> {
                            db.setState(FriendMemoryDb.STATE_WALK_SESSION_START, "")
                            SafetyCallHelper.stopFakeCall(ctx)
                            "Glad you reached safely! Ended Walk-With-Me session."
                        }
                        else -> {
                            val started = db.getState(FriendMemoryDb.STATE_WALK_SESSION_START, "").toLongOrNull() ?: 0L
                            if (started <= 0L) {
                                "No active Walk-With-Me session right now."
                            } else {
                                val mins = ((System.currentTimeMillis() - started) / 60_000L).coerceAtLeast(0L)
                                "Walk-With-Me active for $mins min(s). Everything normal — say 'reached safely' when home."
                            }
                        }
                    }
                },
            ),
        )
    }

    private fun setMediaPercent(am: AudioManager, pct: Int) {
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val steps = Math.round((pct.coerceIn(0, 100) / 100f) * maxVol).coerceIn(0, maxVol)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, steps, 0)
    }

    private fun isPkgInstalled(ctx: Context, pkg: String): Boolean =
        runCatching {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    private val UI_NOISE_EXACT = setOf(
        "back", "home", "search", "cart", "add to cart", "buy now", "share", "like", "save",
        "wishlist", "follow", "message", "comments", "reels", "profile", "menu", "more", "skip",
    )

    fun extractBestProductCandidate(visibleLabels: List<String>): String {
        return visibleLabels
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { line ->
                val low = line.lowercase()
                line.length in 6..90 &&
                    low !in UI_NOISE_EXACT &&
                    !low.startsWith("₹") &&
                    !low.startsWith("rs.") &&
                    !low.matches(Regex("^[\\d,.₹$%\\s/+\\-:]+$")) &&
                    line.any { it.isLetter() }
            }
            .maxByOrNull { line ->
                val words = line.split(" ").size
                val wordScore = if (words in 2..8) 25 else 5
                wordScore + line.length.coerceAtMost(50)
            }
            .orEmpty()
    }
}
