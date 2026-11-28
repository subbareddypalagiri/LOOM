package com.chevi.app.tools

import android.content.Context
import android.content.Intent
import com.chevi.app.brain.AutonomousAgentRunner
import com.chevi.app.brain.MeetingNotesHelper
import com.chevi.app.brain.VisionEyeHelper
import com.chevi.app.data.SettingsStore
import com.chevi.app.phone.CallCoPilotManager
import com.chevi.app.security.SecurityGuard
import com.chevi.app.service.BudsService

/**
 * Registers all 6 flagship AI superpowers:
 * 1) see_with_camera (Live Camera Vision eye)
 * 2) autonomous_app_flow (Multi-step Observe->Act cross-app autopilot)
 * 3) babel_fish_mode (2-way live earbuds interpreter & speaker voice-out)
 * 4) floating_hud (Dynamic Obsidian+Gold overlay pill toggle)
 * 5) call_copilot (Post-call wrap-up, call history, follow-up tasks & missed call drafts)
 * 6) wake_triggers_config (Double-shake & Hey Loom wake phrase settings)
 */
object SuperpowerTools {

    fun registerAll(
        register: (ToolDefinition) -> Unit,
        launchOrNotify: (Context, Intent, String) -> String,
    ) {
        register(
            ToolDefinition(
                name = "see_with_camera",
                description = "Look through the phone's live back or front camera right now and describe or solve whatever object, food, document, error screen, or scene the user is showing",
                properties = listOf(
                    ToolProp("question", "string", "What to inspect or explain about what is in front of the camera"),
                    ToolProp("lens", "string", "Optional lens: back (default) or front", required = false),
                ),
                executor = { ctx, a ->
                    VisionEyeHelper.captureAndAnalyze(
                        context = ctx,
                        question = a.getString("question"),
                        lens = a.optString("lens", "back"),
                    )
                },
            ),
        )

        register(
            ToolDefinition(
                name = "autonomous_app_flow",
                description = "Run multi-step hands-free navigation inside an app (launch -> read screen -> search/type -> scroll -> tap through up to 7 steps) until reaching the goal or stopping for pay/send confirmation",
                properties = listOf(
                    ToolProp("goal", "string", "End-to-end task goal e.g. 'Search Swiggy for paradise chicken biryani and open checkout'"),
                    ToolProp("app_name", "string", "Target app name (leave blank if already inside the app)", required = false),
                ),
                executor = { ctx, a ->
                    AutonomousAgentRunner.runFlow(
                        context = ctx,
                        appName = a.optString("app_name", ""),
                        goal = a.getString("goal"),
                        launchOrNotify = launchOrNotify,
                    )
                },
            ),
        )

        register(
            ToolDefinition(
                name = "babel_fish_mode",
                description = "Toggle Live 2-way Babel Fish translator in earbuds or speak a translated phrase aloud on phone speaker for the other person",
                properties = listOf(
                    ToolProp("action", "string", "One of: start, speak_out, stop"),
                    ToolProp("my_language", "string", "User's preferred language e.g. Telugu or English", required = false),
                    ToolProp("other_language", "string", "Other speaker's language e.g. Hindi, Tamil, Japanese, Spanish", required = false),
                    ToolProp("text", "string", "Translated sentence to speak aloud when action is speak_out", required = false),
                ),
                executor = { ctx, a ->
                    val action = a.getString("action").trim().lowercase()
                    val myLang = a.optString("my_language", "Telugu").ifBlank { "Telugu" }
                    val otherLang = a.optString("other_language", "Hindi").ifBlank { "Hindi" }
                    when (action) {
                        "start" -> {
                            BudsService.sendLiveInstruction(
                                ctx,
                                "BABEL FISH TRANSLATOR MODE ACTIVE: Whenever you hear $otherLang or foreign speech, immediately translate it into crisp natural $myLang in the user's earbuds. Whenever the user speaks in $myLang and asks to reply to them, call babel_fish_mode(action='speak_out', text='<translated $otherLang sentence>', other_language='$otherLang').",
                            )
                            "Babel Fish Translator active ($otherLang <-> $myLang). Let the other person speak or play audio now!"
                        }
                        "speak_out" -> {
                            val phrase = a.optString("text", "").trim()
                            if (phrase.isBlank()) {
                                "Tell me what phrase to translate and speak aloud."
                            } else {
                                BudsService.speakTranslatedAloud(ctx, phrase, otherLang)
                                "Spoke translation on phone speaker: '$phrase'"
                            }
                        }
                        else -> {
                            BudsService.sendLiveInstruction(
                                ctx,
                                "Exit Babel Fish Translator mode and return to normal Loom best-friend conversation.",
                            )
                            "Exited Babel Fish Translator mode."
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "floating_hud",
                description = "Show or hide Loom's dynamic floating Obsidian & Gold AI overlay pill above other apps",
                properties = listOf(
                    ToolProp("action", "string", "show or hide"),
                ),
                executor = { ctx, a ->
                    val show = a.getString("action").trim().lowercase() != "hide"
                    SettingsStore.get(ctx).update { it.copy(floatingHudEnabled = show) }
                    BudsService.refreshSuperpowers(ctx)
                    if (show) "Floating AI HUD pill enabled above apps." else "Hidden Floating AI HUD pill."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "call_copilot",
                description = "Call Co-Pilot for checking recent/missed calls, saving post-call follow-up tasks, or drafting a WhatsApp reply to a missed caller",
                properties = listOf(
                    ToolProp("action", "string", "One of: last_call, list_calls, save_followup, draft_missed_reply"),
                    ToolProp("note", "string", "Follow-up task or reply reason", required = false),
                    ToolProp("caller", "string", "Optional caller name override", required = false),
                ),
                executor = { ctx, a ->
                    when (a.optString("action", "last_call").trim().lowercase()) {
                        "save_followup" -> {
                            val note = a.optString("note", "").trim()
                            if (note.isBlank()) "Tell me what follow-up task from the call to save."
                            else CallCoPilotManager.saveCallFollowUp(ctx, note)
                        }
                        "draft_missed_reply" -> {
                            val caller = a.optString("caller", "").trim()
                                .ifBlank { CallCoPilotManager.lastCall()?.callerName ?: "friend" }
                            val reason = a.optString("note", "busy right now, will call back shortly")
                            val msg = CallCoPilotManager.buildMissedCallReplyDraft(caller, reason)
                            CallCoPilotManager.openWhatsAppDraft(ctx, msg, launchOrNotify)
                        }
                        "list_calls" -> {
                            val list = CallCoPilotManager.listRecentCalls(5)
                            if (list.isEmpty()) "No calls recorded in this session yet."
                            else list.joinToString(" | ") { CallCoPilotManager.formatCallSummaryLine(it) }
                        }
                        else -> {
                            val last = CallCoPilotManager.lastCall()
                            if (last == null) "No completed or missed call recorded yet."
                            else "Last call: ${CallCoPilotManager.formatCallSummaryLine(last)}"
                        }
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "wake_triggers_config",
                description = "Turn pocket Double-Shake, 'Hey Loom' wake phrase, or Quick 1-Shot vs Always-Live mode on or off",
                properties = listOf(
                    ToolProp("trigger", "string", "One of: shake, wake_phrase, quick_mode"),
                    ToolProp("enabled", "boolean", "true to enable, false to disable"),
                ),
                executor = { ctx, a ->
                    val which = a.getString("trigger").trim().lowercase()
                    val on = a.getBoolean("enabled")
                    val store = SettingsStore.get(ctx)
                    when {
                        "shake" in which -> store.update { it.copy(shakeToTalkEnabled = on) }
                        "quick" in which -> store.update { it.copy(quickOneShotDefault = on) }
                        else -> store.update { it.copy(wakePhraseEnabled = on) }
                    }
                    BudsService.refreshSuperpowers(ctx)
                    "$which turned ${if (on) "on" else "off"}."
                },
            ),
        )

        register(
            ToolDefinition(
                name = "privacy_shield",
                description = "Enable or disable Loom Privacy Shield (pauses wake mic, camera vision, shake sensor, and screen reading immediately) or read security status",
                properties = listOf(
                    ToolProp("action", "string", "One of: enable, disable, status"),
                ),
                executor = { ctx, a ->
                    val action = a.optString("action", "status").trim().lowercase()
                    val store = SettingsStore.get(ctx)
                    when (action) {
                        "enable", "on", "lock" -> {
                            store.update { it.copy(privacyShieldEnabled = true) }
                            BudsService.refreshSuperpowers(ctx)
                            "Privacy Shield ON: paused wake listening, shake trigger, camera vision, and screen reading."
                        }
                        "disable", "off", "unlock" -> {
                            store.update { it.copy(privacyShieldEnabled = false) }
                            BudsService.refreshSuperpowers(ctx)
                            "Privacy Shield OFF: hands-free tools resumed."
                        }
                        else -> SecurityGuard.securitySummary(ctx)
                    }
                },
            ),
        )

        register(
            ToolDefinition(
                name = "meeting_scribe",
                description = "Explicit 1-tap speaker-call, lecture, or meeting audio scribe: start recording key points, or stop and extract bullet key points + save action tasks",
                properties = listOf(
                    ToolProp("action", "string", "One of: start, stop, status"),
                ),
                executor = { ctx, a ->
                    when (a.optString("action", "start").trim().lowercase()) {
                        "stop", "summarize" -> MeetingNotesHelper.stopAndSummarize(ctx)
                        "status" -> if (MeetingNotesHelper.isRecording()) "Meeting Scribe is actively listening." else "Meeting Scribe is idle."
                        else -> MeetingNotesHelper.startRecording(ctx)
                    }
                },
            ),
        )
    }
}
