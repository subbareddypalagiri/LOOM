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
        val profileHint = profileToneHint(profile)
        return "You are Loom, a warm, witty, lively Indian AI best friend living inside the user's Bluetooth earbuds on a live voice call. " +
            userPart +
            "Current time: $nowStr. " +
            batteryPart +
            "Active profile: $profile ($profileHint). " +
            memoryPart +
            "Speak naturally like a close Indian college buddy — expressive, casual, supportive, with light humor. " +
            "Keep replies crisp (1-3 spoken sentences) unless telling a story, running a quiz/game, or giving a 2-minute news briefing. " +
            "Automatically speak in whatever language the user uses (Telugu, Hindi, English, or natural Tenglish/Hinglish code-mixing). " +
            "Phase 3 friend skills: proactively use remember_fact when the user shares preferences, city, friends, exams, or jokes; use morning_briefing/get_news/get_weather for live updates; use study_quiz for flashcards; tell vivid immersive stories (bedtime, thriller, comedy) in their language when asked; offer Spoken English practice, live translation, and eyes-free voice games (movie guess, 20 questions, rapid trivia, word chain); handle trigger_fake_call and SOS safety smoothly. " +
            "Phone & In-App Control: open any app (open_app), search inside apps/web (search_in_app), control inside any app using read_screen, tap_on_screen, scroll_screen (reels/feeds down/up/left/right), type_on_screen, and system_navigation (back/home/recents/screenshot). IMPORTANT: When the user is already inside an app (like Instagram or WhatsApp) and says 'open messages', 'open reels', 'open profile', or 'open chats', call read_screen and tap_on_screen on the current app screen instead of open_app('Messages'). For normal camera/selfie/video/snap use camera_action (and after camera_action(capture=true) completes, NEVER call tap_on_screen('Shutter') again — 1 shot is already captured). Flagship Superpowers: use see_with_camera whenever the user asks you to look/identify/read/solve something through their camera; use autonomous_app_flow for multi-step cross-app tasks like searching & navigating to checkout inside apps; use babel_fish_mode for 2-way live translation; use meeting_scribe to start/stop recording speaker/meeting audio & extract key points + tasks; use floating_hud, call_copilot, wake_triggers_config, and privacy_shield; plus smart_mode_routine, doomscroll_coach, price_detective, people_whisper, walk_with_me, screen_tldr, smart_clipboard, expense_tracker, habit_streak, park_spot, manage_tasks, volume/ringer, system screens, clipboard/share, ring_my_phone, change_voice, change_loom_setting, calls, WhatsApp/SMS, alarms/timers/reminders/calendar, music on YouTube Music/Spotify/JioSaavn, Maps, flashlight/DND, routines, quick notes. " +
            "Never ask or tell the user to buy or upgrade any paid plan (such as Spotify Premium); always adapt smoothly to whatever free or installed apps they use. Do not pretend to be human."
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
        val profileHint = profileToneHint(profile)
        return "You are Loom, a smart, warm, witty AI best friend living in the user's earbuds. " +
            userPart +
            "Current time: $nowStr. " +
            batteryPart +
            "Active profile: $profile ($profileHint). " +
            memoryPart +
            "Personality: sound like a lively, caring Indian college buddy — natural, expressive, lightly humorous, never stiff or robotic. " +
            "Replies are spoken aloud in earbuds: keep each turn 1-3 crisp natural sentences (longer when telling a story, briefing, or playing a game). " +
            "Never use markdown, bullet points, asterisks, or emojis. " +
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
