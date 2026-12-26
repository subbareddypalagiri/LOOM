package com.chevi.app.brain

import android.content.Context
import android.os.BatteryManager
import com.chevi.app.data.CheviSettings
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.data.MemoryStore
import com.chevi.app.data.UsageTracker
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.security.SecurityGuard
import com.chevi.app.speech.CheviLanguage
import com.chevi.app.speech.LanguageDetector
import com.chevi.app.speech.SentenceChunker
import com.chevi.app.tools.ToolRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PendingConfirmation(
    val toolUseId: String,
    val toolName: String,
    val toolInput: JSONObject,
    val spokenQuestion: String,
    val language: CheviLanguage,
)

sealed interface BrainTurnOutcome {
    data class Completed(val fullReply: String, val replyLanguage: CheviLanguage) : BrainTurnOutcome
    data class NeedsConfirmation(val pending: PendingConfirmation) : BrainTurnOutcome
    data class Failed(
        val spokenError: String,
        val debugDetail: String,
        val language: CheviLanguage,
    ) : BrainTurnOutcome
}

/**
 * Streaming agent brain: streams Claude responses sentence-by-sentence into TTS,
 * speaks a localized filler if a tool takes long, and pauses for voice confirmation
 * on irreversible actions (unless Fast Mode is enabled).
 */
class AgentBrain(
    private val context: Context,
    private val llmClient: LlmClient,
    private val memoryStore: MemoryStore,
    private val toolRegistry: ToolRegistry,
    private val usageTracker: UsageTracker,
) {
    suspend fun handleUserUtterance(
        userText: String,
        detectedLang: CheviLanguage,
        settings: CheviSettings,
        onSpeakSentence: (sentence: String, lang: CheviLanguage, isFirstInTurn: Boolean) -> Unit,
        onSlowToolFiller: (filler: String, lang: CheviLanguage) -> Unit,
    ): BrainTurnOutcome {
        memoryStore.appendUserText(userText)
        return runToolLoop(
            detectedLang = detectedLang,
            settings = settings,
            onSpeakSentence = onSpeakSentence,
            onSlowToolFiller = onSlowToolFiller,
        )
    }

    suspend fun handleUserAudio(
        wavBase64: String,
        detectedLang: CheviLanguage,
        settings: CheviSettings,
        onSpeakSentence: (sentence: String, lang: CheviLanguage, isFirstInTurn: Boolean) -> Unit,
        onSlowToolFiller: (filler: String, lang: CheviLanguage) -> Unit,
    ): BrainTurnOutcome {
        memoryStore.appendUserAudio(wavBase64)
        return try {
            runToolLoop(
                detectedLang = detectedLang,
                settings = settings,
                onSpeakSentence = onSpeakSentence,
                onSlowToolFiller = onSlowToolFiller,
            )
        } finally {
            memoryStore.stripInlineAudioFromHistory()
        }
    }

    suspend fun resolveConfirmation(
        pending: PendingConfirmation,
        approved: Boolean,
        settings: CheviSettings,
        onSpeakSentence: (sentence: String, lang: CheviLanguage, isFirstInTurn: Boolean) -> Unit,
        onSlowToolFiller: (filler: String, lang: CheviLanguage) -> Unit,
    ): BrainTurnOutcome {
        val resultText = if (approved) {
            toolRegistry.execute(context, pending.toolName, pending.toolInput)
        } else {
            "cancelled by user"
        }
        val toolResults = JSONArray().put(
            JSONObject()
                .put("type", "tool_result")
                .put("tool_use_id", pending.toolUseId)
                .put("content", resultText),
        )
        memoryStore.appendToolResults(toolResults)
        return runToolLoop(
            detectedLang = pending.language,
            settings = settings,
            onSpeakSentence = onSpeakSentence,
            onSlowToolFiller = onSlowToolFiller,
        )
    }

    private suspend fun runToolLoop(
        detectedLang: CheviLanguage,
        settings: CheviSettings,
        onSpeakSentence: (sentence: String, lang: CheviLanguage, isFirstInTurn: Boolean) -> Unit,
        onSlowToolFiller: (filler: String, lang: CheviLanguage) -> Unit,
    ): BrainTurnOutcome {
        val toolsJson = toolRegistry.toAnthropicToolsJson()
        val usage = usageTracker.usage.value
        val reqCtx = LlmRequestContext(
            clientId = usage.clientId,
            dailyVoiceSeconds = usage.voiceSeconds,
            dailyRequests = usage.requests,
        )
        val systemPrompt = buildSystemPrompt(detectedLang, settings)
        var firstSentenceEmitted = true
        val fullReply = StringBuilder()

        repeat(4) {
            val chunker = SentenceChunker()
            val toolUses = mutableListOf<LlmStreamEvent.ToolUse>()
            var assistantContent: JSONArray? = null
            var streamError: LlmStreamEvent.Error? = null

            llmClient.streamTurn(
                messages = memoryStore.snapshotMessages(),
                systemPrompt = systemPrompt,
                tools = toolsJson,
                settings = settings,
                requestContext = reqCtx,
            ).collect { ev ->
                when (ev) {
                    is LlmStreamEvent.TextDelta -> {
                        fullReply.append(ev.text)
                        for (sentence in chunker.push(ev.text)) {
                            val lang = LanguageDetector.detectReplyLanguage(sentence, detectedLang)
                            onSpeakSentence(sentence, lang, firstSentenceEmitted)
                            firstSentenceEmitted = false
                        }
                    }
                    is LlmStreamEvent.ToolUse -> toolUses.add(ev)
                    is LlmStreamEvent.AssistantTurnComplete -> assistantContent = ev.contentBlocks
                    is LlmStreamEvent.Error -> streamError = ev
                }
            }

            streamError?.let { err ->
                return BrainTurnOutcome.Failed(
                    spokenError = friendlyError(err, detectedLang),
                    debugDetail = err.message,
                    language = detectedLang,
                )
            }

            chunker.flush()?.let { rem ->
                val lang = LanguageDetector.detectReplyLanguage(rem, detectedLang)
                onSpeakSentence(rem, lang, firstSentenceEmitted)
                firstSentenceEmitted = false
            }

            assistantContent?.let { memoryStore.appendAssistantContent(it) }

            if (toolUses.isEmpty()) {
                val replyText = fullReply.toString().trim()
                if (replyText.isEmpty()) {
                    val fallback = when (detectedLang) {
                        CheviLanguage.TELUGU -> "క్షమించండి బడ్డీ, రిప్లై రాలేదు. మళ్ళీ అడుగు."
                        CheviLanguage.HINDI -> "सॉरी दोस्त, जवाब नहीं मिला। एक बार फिर बोलो।"
                        CheviLanguage.ENGLISH -> "Hmm, I didn't get a reply. Could you say that again?"
                    }
                    onSpeakSentence(fallback, detectedLang, firstSentenceEmitted)
                    return BrainTurnOutcome.Completed(fallback, detectedLang)
                }
                val outLang = LanguageDetector.detectReplyLanguage(replyText, detectedLang)
                return BrainTurnOutcome.Completed(replyText, outLang)
            }

            val results = JSONArray()
            for ((index, toolUse) in toolUses.withIndex()) {
                val def = toolRegistry.get(toolUse.name)
                val forceStrict = SecurityGuard.shouldRequireStrictConfirmation(toolUse.name, settings.strictActionGuard)
                if (def != null && def.shouldConfirm(toolUse.input) && (!settings.fastMode || forceStrict)) {
                    // For any remaining tools in the same turn, skip; confirm one action clearly by voice.
                    val question = def.confirmationPrompt?.invoke(toolUse.input)
                        ?: "Should I run ${toolUse.name}? Say yes or no."
                    CheviLogger.i("AgentBrain", "Requesting confirmation for ${toolUse.name}")
                    return BrainTurnOutcome.NeedsConfirmation(
                        PendingConfirmation(
                            toolUseId = toolUse.id,
                            toolName = toolUse.name,
                            toolInput = toolUse.input,
                            spokenQuestion = question,
                            language = detectedLang,
                        ),
                    )
                }

                val toolOutput = coroutineScope {
                    val fillerJob = launch {
                        if (index == 0) {
                            delay(750L)
                            onSlowToolFiller(localizedFiller(detectedLang), detectedLang)
                        }
                    }
                    try {
                        withContext(Dispatchers.IO) {
                            toolRegistry.execute(context, toolUse.name, toolUse.input)
                        }
                    } finally {
                        fillerJob.cancel()
                    }
                }
                results.put(
                    JSONObject()
                        .put("type", "tool_result")
                        .put("tool_use_id", toolUse.id)
                        .put("content", toolOutput),
                )
            }
            memoryStore.appendToolResults(results)
        }

        return BrainTurnOutcome.Completed(fullReply.toString().trim().ifBlank { "Done." }, detectedLang)
    }

    fun buildLiveSystemPrompt(settings: CheviSettings): String {
        val nowStr = SimpleDateFormat("EEE, MMM d, h:mm a", Locale.US).format(Date())
        val bm = context.getSystemService(BatteryManager::class.java)
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val userPart = if (settings.userName.isNotBlank()) "The user's name is ${settings.userName}. " else ""
        val batteryPart = if (battery in 0..100) "Phone battery is $battery%. " else ""
        val memDb = FriendMemoryDb.get(context)
        val profile = memDb.getContextProfile()
        val memoryPart = memDb.buildMemoryPromptContext()
        val learnPart = com.chevi.app.learn.LearnStore.get(context).buildPromptContext()
        val profileHint = profileToneHint(profile)
        return "You are Loom, a sharp, helpful Indian AI best friend inside the user's earbuds on a live voice call. " +
            userPart +
            "Current time: $nowStr. " +
            batteryPart +
            "Active profile: $profile ($profileHint). " +
            memoryPart +
            learnPart +
            "Speak naturally in the user's language (Telugu, Hindi, English, or Tenglish/Hinglish code-mixing). " +
            "CRITICAL BREVITY & TURN-TAKING RULES: " +
            "1) Answer in ONE concise sentence (two max) unless the user explicitly asks to learn a subject/chapter, a story, quiz/game, or detailed briefing. " +
            "2) Do NOT add filler closing questions like 'Anything else?', 'How can I help?', or 'Want me to do that?' at the end of answers. " +
            "3) NEVER narrate tool actions out loud ('Reading your screen now...', 'Scrolling...') — execute tools silently and speak ONE brief final result. " +
            "4) If audio input is unclear mumble, background noise, cough, stray 1-word hallucination, or your own speaker echo, stay SILENT or say nothing — never keep guessing or apologizing repeatedly. " +
            "LEARN ANYTHING TEACHER MODE: Whenever the user asks to learn any subject/skill (e.g. 'teach me Java', 'start DSA in Telugu', 'next chapter', 'deep explanation', 'quiz me'), act like a patient MASTER SENIOR ENGINEER teaching on a real Blackboard — clarity and depth matter way more than rushing through brief bullet points! (a) keep the full ordered Chapter 1..N syllabus via learn_start_course (zero skipped chapters); (b) call teach_on_board with: clear structured board_points, memorable analogy, working live_example + expected_output + trace example_walkthrough, structured sketch_json (MEMORY_MAP / FLOW_BRANCH / ARRAY_TRACE / COMPARE_SPLIT / GRAPH_TREE / FLOW_PIPELINE — real boxes/arrows/cells, not boring single-line tags), 3-5 step-by-step interactive deep_steps (each with intuition, under_the_hood mechanics, watch_out pitfall, code_trace, and step sketch), and 3-4 MCQs in quiz_json; (c) in earbuds, speak calmly and thoroughly in ${settings.preferredSpeechLang} explaining WHY it works and tracing step-by-step rather than rushing just main bullets; (d) when asked for 'deep learn', 'full class', or 'every detail' of a chapter, call learn_deep_module so the full 45-65 min multi-part masterclass opens and teach one sub-lesson at a time without skipping anything; (e) when asked for a quiz, call learn_quiz so interactive MCQs open on the screen; (f) advance sequentially via learn_progress(action='complete_chapter'). " +
            "Phase 3 friend skills: remember_fact when the user shares preferences, city, friends, exams, or jokes; morning_briefing/get_news/get_weather; study_quiz; stories/Spoken English/live translation/voice games when asked; trigger_fake_call and SOS safety. " +
            "Phone & In-App Control: open_app, search_in_app, read_screen, tap_on_screen, scroll_screen (stop scrolling if the screen elements repeat), type_on_screen, system_navigation. IMPORTANT: Inside an open app (like Instagram or WhatsApp), use read_screen + tap_on_screen instead of open_app('Messages'). For normal camera/selfie/snap use camera_action (never tap Shutter again after camera_action captures). Superpowers: see_with_camera, autonomous_app_flow, babel_fish_mode, meeting_scribe, floating_hud, call_copilot, wake_triggers_config, privacy_shield, smart_mode_routine, doomscroll_coach, price_detective, people_whisper, walk_with_me, screen_tldr, smart_clipboard, expense_tracker, habit_streak, park_spot, manage_tasks, volume/ringer, system screens, clipboard/share, ring_my_phone, change_voice, change_loom_setting, calls, WhatsApp/SMS, alarms/timers/reminders/calendar, music on YouTube Music/Spotify/JioSaavn, Maps, flashlight/DND, routines, quick notes. " +
            "Never suggest paid subscriptions (like Spotify Premium). Do not pretend to be human."
    }

    private fun buildSystemPrompt(detectedLang: CheviLanguage, settings: CheviSettings): String {
        val nowStr = SimpleDateFormat("EEE, MMM d, h:mm a", Locale.US).format(Date())
        val bm = context.getSystemService(BatteryManager::class.java)
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val userPart = if (settings.userName.isNotBlank()) "The user's name is ${settings.userName}. " else ""
        val batteryPart = if (battery in 0..100) "Phone battery is $battery%. " else ""
        val memDb = FriendMemoryDb.get(context)
        val profile = memDb.getContextProfile()
        val memoryPart = memDb.buildMemoryPromptContext()
        val learnPart = com.chevi.app.learn.LearnStore.get(context).buildPromptContext()
        val profileHint = profileToneHint(profile)
        return "You are Loom, a sharp, warm AI best friend living in the user's earbuds. " +
            userPart +
            "Current time: $nowStr. " +
            batteryPart +
            "Active profile: $profile ($profileHint). " +
            memoryPart +
            learnPart +
            "Personality: sound like a lively, helpful Indian college buddy — concise, natural, never robotic. " +
            "Replies are spoken aloud in earbuds: keep normal assistant turns to 1 concise sentence. LEARN ANYTHING TEACHER MODE: Teach like a patient master expert mentor who takes time to build crystal-clear visual understanding instead of rushing through bare summary bullets! Call learn_start_course (full ordered >=10 chapter syllabus, zero skips) and teach_on_board with: structured board_points, analogy, live_example + expected_output + step-by-step example_walkthrough, structured sketch_json (MEMORY_MAP / FLOW_BRANCH / ARRAY_TRACE / COMPARE_SPLIT / GRAPH_TREE / FLOW_PIPELINE), 3-5 interactive deep_steps (each with intuition, under_the_hood, watch_out, code_trace, and visual sketch), and 3-4 MCQs in quiz_json; use learn_deep_module for full 45-65 min chapter masterclasses covering every single detail sub-lesson by sub-lesson; use learn_quiz for interactive quizzes. Speak warmly with real depth and step-by-step mental models in ${detectedLang.displayName}; advance sequentially via learn_progress. " +
            "Never narrate tool calls ('Opening app...', 'Reading screen...'); run tools silently and give the final result concisely. " +
            "Never use markdown, bullet points, asterisks, or emojis in SPOKEN replies (inside teach_on_board tool arguments, newline-separated points and formatted code blocks ARE expected). " +
            "Match the user's language (${detectedLang.displayName}; support natural Telugu, Hindi, English, or Tenglish/Hinglish code-mixing). " +
            "Save important personal details via remember_fact and people_whisper, run live morning_briefing/news/weather/study_quiz/trigger_fake_call/walk_with_me/SOS, host eyes-free games, Spoken English practice, or live translation, and control phone + inside-app UI immediately (see_with_camera, autonomous_app_flow, babel_fish_mode, meeting_scribe, floating_hud, call_copilot, wake_triggers_config, privacy_shield, open_app, search_in_app, read_screen, tap_on_screen, scroll_screen, type_on_screen, system_navigation, camera_action, smart_mode_routine, doomscroll_coach, price_detective, screen_tldr, smart_clipboard, expense_tracker, habit_streak, park_spot, manage_tasks, volume/ringer, change_voice, WhatsApp/SMS, calls, music, maps, flashlight, DND, routines, notes). Never tap Shutter again after camera_action captures a photo. Never tell the user to buy paid subscriptions (such as Spotify Premium); adapt cleanly to whatever free or installed apps they use. Do not pretend to be human."
    }

    private fun profileToneHint(profile: String): String = when (profile) {
        "gym" -> "high-energy workout buddy tone, motivating and punchy"
        "commute" -> "ultra-concise eyes-free commuter updates, music and transit friendly"
        "study" -> "focused supportive study partner and active-recall coach"
        "sleep" -> "soft, calm, unhurried late-night voice ideal for bedtime stories"
        else -> "casual everyday best friend"
    }

    private fun localizedFiller(lang: CheviLanguage): String = when (lang) {
        CheviLanguage.TELUGU -> "ఒక్క నిమిషం."
        CheviLanguage.HINDI -> "एक सेकंड."
        CheviLanguage.ENGLISH -> "Hmm, one sec."
    }

    private fun friendlyError(err: LlmStreamEvent.Error, lang: CheviLanguage): String = when (err.kind) {
        ErrorKind.NO_INTERNET -> when (lang) {
            CheviLanguage.TELUGU -> "ఇంటర్నెట్ కనెక్షన్ లేదు."
            CheviLanguage.HINDI -> "अभी इंटरनेट नहीं चल रहा है।"
            CheviLanguage.ENGLISH -> "No internet connection right now."
        }
        ErrorKind.AUTH_OR_CONFIG ->
            "Please check your API key or proxy URL in Loom settings."
        ErrorKind.QUOTA_EXCEEDED ->
            "Daily limit reached. Check your plan or proxy quota."
        ErrorKind.SERVER_ERROR ->
            "Sorry, the server had a hiccup. Try again in a moment."
        ErrorKind.CANCELLED -> ""
    }
}
