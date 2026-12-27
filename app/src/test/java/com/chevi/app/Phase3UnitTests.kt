package com.chevi.app

import com.chevi.app.brain.AutoStepCommand
import com.chevi.app.brain.AutonomousAgentRunner
import com.chevi.app.brain.GeminiLiveProtocol
import com.chevi.app.brain.LiveServerEvent
import com.chevi.app.brain.MeetingNotesHelper
import com.chevi.app.brain.VisionEyeHelper
import com.chevi.app.data.ExpenseEntry
import com.chevi.app.data.FriendMemoryDb
import com.chevi.app.phone.CallCoPilotManager
import com.chevi.app.phone.CallSessionRecord
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.security.SecurityGuard
import com.chevi.app.tools.AppAndDeviceTools
import com.chevi.app.tools.BriefingHelper
import com.chevi.app.tools.LauncherAppEntry
import com.chevi.app.tools.NextGenTools
import com.chevi.app.tools.ToolRegistry
import com.chevi.app.tools.VoicePowerTools
import com.chevi.app.trigger.ShakeStateMachine
import com.chevi.app.trigger.WakeAndShakeEngine
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3UnitTests {

    @Test
    fun toolRegistry_containsAllPhase3ToolsAndSafetyFlags() {
        val registry = ToolRegistry()
        val names = registry.allTools().map { it.name }.toSet()
        val expected = setOf(
            "remember_fact",
            "recall_memories",
            "log_mood_journal",
            "get_weather",
            "get_news",
            "morning_briefing",
            "study_quiz",
            "set_context_profile",
            "trigger_fake_call",
            "set_emergency_contact",
            "trigger_sos",
            "change_voice",
            "open_app",
            "search_in_app",
            "manage_tasks",
            "device_volume_and_sound",
            "camera_action",
            "open_system_screen",
            "clipboard_and_share",
            "ring_my_phone",
            "change_loom_setting",
            "read_screen",
            "tap_on_screen",
            "scroll_screen",
            "type_on_screen",
            "system_navigation",
            "smart_mode_routine",
            "doomscroll_coach",
            "price_detective",
            "people_whisper",
            "walk_with_me",
            "screen_tldr",
            "smart_clipboard",
            "expense_tracker",
            "habit_streak",
            "park_spot",
            "see_with_camera",
            "autonomous_app_flow",
            "babel_fish_mode",
            "floating_hud",
            "call_copilot",
            "wake_triggers_config",
            "privacy_shield",
            "meeting_scribe",
        )
        assertTrue(names.containsAll(expected))
        assertEquals(true, registry.get("trigger_sos")?.needsConfirmation)
        assertEquals(false, registry.get("set_emergency_contact")?.needsConfirmation)
        assertEquals(false, registry.get("morning_briefing")?.needsConfirmation)
        assertEquals(false, registry.get("change_voice")?.needsConfirmation)

        val waTool = registry.get("send_whatsapp")!!
        assertFalse(waTool.shouldConfirm(JSONObject().put("recipient", "David").put("message", "placeholder")))
        assertTrue(waTool.shouldConfirm(JSONObject().put("recipient", "David").put("message", "Ekkada unnav?")))
    }

    @Test
    fun briefingWeatherParser_formatsCurrentAndDailySummary() {
        val sampleJson = """
            {
              "current": {
                "temperature_2m": 31.4,
                "apparent_temperature": 33.8,
                "relative_humidity_2m": 58,
                "weather_code": 2
              },
              "daily": {
                "temperature_2m_max": [34.2],
                "temperature_2m_min": [23.6],
                "precipitation_probability_max": [40]
              }
            }
        """.trimIndent()
        val formatted = BriefingHelper.parseOpenMeteoForecast("Hyderabad", sampleJson)
        assertTrue(formatted.contains("Hyderabad weather: Partly cloudy, 31°C"))
        assertTrue(formatted.contains("feels like 34°C"))
        assertTrue(formatted.contains("humidity 58%"))
        assertTrue(formatted.contains("rain chance 40%"))
    }

    @Test
    fun briefingRssParser_extractsHeadlinesCleanly() {
        val rss = """
            <rss><channel>
              <item><title>India wins thrilling T20 match - ESPNcricinfo</title></item>
              <item><title>AI chip startup raises funding in Bengaluru - TechCrunch</title></item>
              <item><title>Monsoon showers expected across Telangana - The Hindu</title></item>
            </channel></rss>
        """.trimIndent()
        val headlines = BriefingHelper.parseRssHeadlinesXml(rss, maxItems = 2)
        assertEquals(2, headlines.size)
        assertEquals("India wins thrilling T20 match - ESPNcricinfo", headlines[0])
        assertTrue(BriefingHelper.newsFeedUrlForTopic("cricket").contains("cricket"))
    }

    @Test
    fun appLauncherMatcher_resolvesAliasesAndSearchUris() {
        val apps = listOf(
            LauncherAppEntry("WhatsApp", "com.whatsapp"),
            LauncherAppEntry("Instagram", "com.instagram.android"),
            LauncherAppEntry("YouTube", "com.google.android.youtube"),
            LauncherAppEntry("Google Pay", "com.google.android.apps.nbu.paisa.user"),
        )
        assertEquals("com.instagram.android", AppAndDeviceTools.matchLauncherApp("insta", apps)?.packageName)
        assertEquals("com.google.android.apps.nbu.paisa.user", AppAndDeviceTools.matchLauncherApp("gpay", apps)?.packageName)
        assertEquals("com.whatsapp", AppAndDeviceTools.matchLauncherApp("wa", apps)?.packageName)

        val (amzUrl, amzPkg) = AppAndDeviceTools.searchUriForApp("amazon", "wireless buds")
        assertTrue(amzUrl.contains("amazon.in/s?k=wireless%20buds"))
        assertEquals("in.amazon.mShop.android.shopping", amzPkg)
    }

    @Test
    fun screenNodeMatcher_prioritizesExactClickableLabels() {
        val exact = LoomAccessibilityService.scoreNodeMatch("Messages", "Messages", "msg_tab", isClickable = true)
        val partial = LoomAccessibilityService.scoreNodeMatch("Messages", "Direct Messages", "other", isClickable = false)
        val none = LoomAccessibilityService.scoreNodeMatch("Messages", "Camera", "cam_btn", isClickable = true)
        assertTrue(exact > partial)
        assertTrue(partial > 0)
        assertEquals(0, none)

        assertEquals(
            "warble muse on instagram: \"you know?",
            LoomAccessibilityService.cleanTapQuery("Warble Muse on Instagram: \"You know? | [txt]"),
        )
        assertEquals(
            "go to most recent message",
            LoomAccessibilityService.cleanTapQuery("[tap] Go to most recent message"),
        )
        assertTrue(
            LoomAccessibilityService.scoreNodeMatch(
                "Warble Muse on Instagram | [txt]",
                "Warble Muse on Instagram: \"You know whom to tag?\"",
                "",
                isClickable = true,
            ) > 0,
        )
    }

    @Test
    fun cameraMatcher_distinguishesFrontFlipFromUnrelatedSwitches() {
        assertTrue(LoomAccessibilityService.isFrontCameraToggle("Switch camera", ""))
        assertTrue(LoomAccessibilityService.isFrontCameraToggle("", "com.android.camera:id/camera_switch_btn"))
        assertEquals(false, LoomAccessibilityService.isFrontCameraToggle("Switch to 1080p", "res_switch"))
        assertEquals(false, LoomAccessibilityService.isFrontCameraToggle("Settings", "btn_settings"))
        assertTrue(LoomAccessibilityService.isCameraShutterNode("Shutter", ""))
        assertEquals(false, LoomAccessibilityService.isCameraShutterNode("Night mode", ""))
    }

    @Test
    fun shutterCooldown_preventsDuplicateBurstShots() {
        assertTrue(LoomAccessibilityService.canAcceptShutterTap(0L, 1_000L))
        assertFalse(LoomAccessibilityService.canAcceptShutterTap(1_000L, 2_200L))
        assertTrue(LoomAccessibilityService.canAcceptShutterTap(1_000L, 5_000L))
        assertTrue(LoomAccessibilityService.isShutterQuery("Shutter"))
        assertTrue(LoomAccessibilityService.isShutterQuery("take photo"))
        assertFalse(LoomAccessibilityService.isShutterQuery("Portrait"))
    }

    @Test
    fun nextGenHelpers_extractProductAndTrackFeedPackages() {
        val screenLines = listOf(
            "Back",
            "₹1,499",
            "boAt Nirvana Zenith Pro ANC Earbuds",
            "Add to cart",
            "Share",
        )
        assertEquals("boAt Nirvana Zenith Pro ANC Earbuds", NextGenTools.extractBestProductCandidate(screenLines))
        assertTrue(LoomAccessibilityService.isShortFeedPackage("com.instagram.android"))
        assertFalse(LoomAccessibilityService.isShortFeedPackage("com.whatsapp"))

        LoomAccessibilityService.resetFeedHabit()
        LoomAccessibilityService.recordFeedWindow("com.instagram.android", nowMs = 1_000L)
        LoomAccessibilityService.recordFeedScroll("com.instagram.android", nowMs = 61_000L)
        val snap = LoomAccessibilityService.getFeedHabitSnapshot(nowMs = 181_000L)
        assertEquals("Instagram", snap.appName)
        assertEquals(3L, snap.minutes)
        assertEquals(1, snap.scrollCount)
        LoomAccessibilityService.resetFeedHabit()
    }

    @Test
    fun voicePowerHelpers_maskSensitiveClipboardSummarizeExpensesAndTrackStreaks() {
        assertTrue(VoicePowerTools.looksSensitivePinOrCard("4829"))
        assertTrue(VoicePowerTools.looksSensitivePinOrCard("4532-1234-5678-9010"))
        assertFalse(VoicePowerTools.looksSensitivePinOrCard("Madhapur Metro Station Pillar 12"))

        val sampleExpenses = listOf(
            ExpenseEntry(1L, 250.0, "food", "Biryani", "Rahul", 1000L),
            ExpenseEntry(2L, 80.0, "travel", "Metro", "", 2000L),
            ExpenseEntry(3L, 120.0, "food", "Coffee", "", 3000L),
        )
        val summary = VoicePowerTools.summarizeExpenses("today", sampleExpenses)
        assertTrue(summary.contains("₹450"))
        assertTrue(summary.contains("food: ₹370"))

        assertEquals(1, FriendMemoryDb.computeNextStreak("", "2026-11-28", "2026-11-27", 0))
        assertEquals(6, FriendMemoryDb.computeNextStreak("2026-11-27", "2026-11-28", "2026-11-27", 5))
        assertEquals(5, FriendMemoryDb.computeNextStreak("2026-11-28", "2026-11-28", "2026-11-27", 5))
        assertEquals(1, FriendMemoryDb.computeNextStreak("2026-11-25", "2026-11-28", "2026-11-27", 5))
    }

    @Test
    fun flagshipSuperpowers_parseVisionAutoPilotWakeShakeAndCallCoPilot() {
        val visionJson = VisionEyeHelper.buildVisionRequestJson("What bike warning light is this?", "AAAA")
        val inlineMime = visionJson.getJSONArray("contents").getJSONObject(0)
            .getJSONArray("parts").getJSONObject(1).getJSONObject("inlineData").getString("mimeType")
        assertEquals("image/jpeg", inlineMime)
        val parsedReply = VisionEyeHelper.extractVisionAnswer(
            """{"candidates":[{"content":{"parts":[{"text":"Engine check indicator light."}]}}]}""",
        )
        assertEquals("Engine check indicator light.", parsedReply)

        assertEquals(AutoStepCommand.Tap("Search"), AutonomousAgentRunner.parseStepCommand("TAP: Search"))
        assertEquals(
            AutoStepCommand.Type("Search bar", "chicken biryani", true),
            AutonomousAgentRunner.parseStepCommand("TYPE: Search bar|||chicken biryani|||true"),
        )
        assertTrue(AutonomousAgentRunner.isIrreversibleActionLabel("Proceed to Pay ₹420"))
        assertFalse(AutonomousAgentRunner.isIrreversibleActionLabel("View Cart"))

        val wakeMatch = WakeAndShakeEngine.parseWakePhraseCommand("Hey Loom open Instagram reels")
        assertEquals("hey loom", wakeMatch?.first)
        assertEquals("open instagram reels", wakeMatch?.second)
        assertEquals("ok loom", WakeAndShakeEngine.parseWakePhraseCommand("ok loom play music")?.first)
        assertEquals(null, WakeAndShakeEngine.parseWakePhraseCommand("I went to a room nearby"))

        val shake = ShakeStateMachine()
        assertFalse(shake.onAccelerometerSample(0f, 31f, 0f, 1000L))
        assertTrue(shake.onAccelerometerSample(0f, 31f, 0f, 1300L))
        assertFalse(shake.onAccelerometerSample(0f, 31f, 0f, 1700L)) // cooldown active

        val gate = com.chevi.app.audio.LiveSpeechGate()
        assertFalse(gate.shouldTransmitPcm(rms = 120.0, nowMs = 1_000L, usingHeadset = true))
        gate.markAiAudioPlayed(nowMs = 2_000L)
        // Speaker echo (~600 RMS) during AI playback window is blocked!
        assertFalse(gate.shouldTransmitPcm(rms = 600.0, nowMs = 2_100L, usingHeadset = false))
        // Deliberate close barge-in (~2100 RMS) passes even during AI playback!
        assertTrue(gate.shouldTransmitPcm(rms = 2100.0, nowMs = 2_200L, usingHeadset = false))
        gate.clearAiAudioPlaying()
        assertTrue(gate.shouldTransmitPcm(rms = 900.0, nowMs = 2_400L, usingHeadset = true))

        val missed = CallSessionRecord("Ravi", "missed", 1000L, 2000L, 0L)
        assertTrue(CallCoPilotManager.buildPostCallEarbudPrompt(missed).contains("missed a call from Ravi"))
        assertTrue(CallCoPilotManager.buildMissedCallReplyDraft("Ravi").contains("Hey Ravi"))
    }

    @Test
    fun securityGuard_blocksSensitiveAppsAndRedactsSecrets() {
        assertTrue(SecurityGuard.isSensitiveAppPackage("com.phonepe.app"))
        assertTrue(SecurityGuard.isSensitiveAppPackage("com.x8bit.bitwarden"))
        assertTrue(SecurityGuard.isSensitiveAppPackage("com.google.android.apps.authenticator2"))
        assertFalse(SecurityGuard.isSensitiveAppPackage("com.instagram.android"))

        assertTrue(SecurityGuard.containsSensitiveScreenContent("Enter UPI PIN to authorize"))
        assertFalse(SecurityGuard.containsSensitiveScreenContent("Instagram Reels Feed"))

        val redacted = SecurityGuard.redactSensitiveText(
            "Key AIzaSyDUMMYKEY1234567890ABCD and OTP is 482910 and card 4532 1234 5678 9010",
        )
        assertFalse(redacted.contains("AIzaSyDUMMYKEY1234567890ABCD"))
        assertFalse(redacted.contains("482910"))
        assertFalse(redacted.contains("9010"))
        assertTrue(redacted.contains("[API_KEY_REDACTED]"))
        assertTrue(redacted.contains("[SECRET_REDACTED]"))
        assertTrue(redacted.contains("[CARD_REDACTED]"))

        assertTrue(SecurityGuard.shouldRequireStrictConfirmation("trigger_sos", strictGuardEnabled = true))
        assertTrue(SecurityGuard.shouldRequireStrictConfirmation("send_whatsapp", strictGuardEnabled = true))
        assertFalse(SecurityGuard.shouldRequireStrictConfirmation("open_app", strictGuardEnabled = true))

        assertTrue(CallCoPilotManager.isExternalCallAudioMode(android.media.AudioManager.MODE_IN_CALL, loomHoldsCommAudio = true))
        assertTrue(CallCoPilotManager.isExternalCallAudioMode(android.media.AudioManager.MODE_IN_COMMUNICATION, loomHoldsCommAudio = false))
        assertFalse(CallCoPilotManager.isExternalCallAudioMode(android.media.AudioManager.MODE_IN_COMMUNICATION, loomHoldsCommAudio = true))
        assertFalse(CallCoPilotManager.isExternalCallAudioMode(android.media.AudioManager.MODE_NORMAL, loomHoldsCommAudio = false))

        val audioReq = MeetingNotesHelper.buildAudioSummaryRequestJson("V0FW")
        assertEquals(
            "audio/wav",
            audioReq.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
                .getJSONObject(1).getJSONObject("inlineData").getString("mimeType"),
        )
        val rawNotes = """
            Discussed Q4 release timeline and API limits.
            [TASK]: Share staging APK with team by 5 PM
            [TASK]: Verify WhatsApp call quiet guard
        """.trimIndent()
        val parsedTasks = MeetingNotesHelper.parseTasksFromSummary(rawNotes)
        assertEquals(2, parsedTasks.size)
        assertEquals("Share staging APK with team by 5 PM", parsedTasks[0])
        assertEquals("Discussed Q4 release timeline and API limits.", MeetingNotesHelper.stripTaskMarkersForSpeech(rawNotes))
    }

    @Test
    fun liveSessionGuards_ignoreSupersededSocketsAndStaleGenerations() {
        assertTrue(com.chevi.app.brain.GeminiLiveClient.shouldDispatchSocketEvent(isCurrentSocket = true))
        assertFalse(com.chevi.app.brain.GeminiLiveClient.shouldDispatchSocketEvent(isCurrentSocket = false))
        assertTrue(com.chevi.app.service.BudsService.isGenerationCurrent(expectedGen = 4L, currentGen = 4L))
        assertFalse(com.chevi.app.service.BudsService.isGenerationCurrent(expectedGen = 3L, currentGen = 4L))
    }

    @Test
    fun whatsappIntentHelpers_formatNumbersAndUseNativeScheme() {
        assertEquals("919876543210", ToolRegistry.formatWhatsAppPhoneDigits("+91 98765-43210"))
        assertEquals("919876543210", ToolRegistry.formatWhatsAppPhoneDigits("09876543210"))
        assertEquals("919876543210", ToolRegistry.formatWhatsAppPhoneDigits("9876543210"))
        assertEquals("14155551234", ToolRegistry.formatWhatsAppPhoneDigits("+1 (415) 555-1234"))

        val uri = ToolRegistry.buildWhatsAppSendUri("919876543210", "Hey buddy!")
        assertTrue(uri.startsWith("whatsapp://send?"))
        assertTrue(uri.contains("phone=919876543210"))
        assertTrue(uri.contains("text=Hey%20buddy%21"))
        assertFalse(uri.contains("https://"))
    }

    @Test
    fun learnAnythingParsers_extractSyllabusFlowsAndInternetDiagrams() {
        val reg = ToolRegistry()
        assertTrue(reg.get("learn_start_course") != null)
        assertTrue(reg.get("teach_on_board") != null)
        assertTrue(reg.get("learn_quiz") != null)
        assertTrue(reg.get("learn_deep_module") != null)
        assertTrue(reg.get("learn_progress") != null)

        val chapters = com.chevi.app.learn.LearnAnythingParser.parseChapterList(
            "1. Java Basics & JVM\n2. Variables & Data Types\n3. OOP Concepts: Classes, Objects & Inheritance",
        )
        assertEquals(3, chapters.size)
        assertEquals(1, chapters[0].number)
        assertEquals("Java Basics & JVM", chapters[0].title)
        assertEquals("OOP Concepts", chapters[2].title)
        assertEquals("Classes, Objects & Inheritance", chapters[2].keyTopics)

        val flows = com.chevi.app.learn.LearnAnythingParser.parseDiagramFlows(
            "Source (.java) -> javac Compiler -> Bytecode (.class) -> JVM -> Output",
        )
        assertEquals(1, flows.size)
        assertEquals(listOf("Source (.java)", "javac Compiler", "Bytecode (.class)", "JVM", "Output"), flows[0])

        val commonsJson = """
            {"query":{"pages":{"1":{"title":"File:JVM_architecture_diagram.svg","imageinfo":[{"mime":"image/png","thumburl":"https://upload.wikimedia.org/jvm.png"}]}}}}
        """.trimIndent()
        val parsedCommons = com.chevi.app.learn.LearnAnythingParser.parseWikimediaDiagramJson(commonsJson)
        assertEquals("https://upload.wikimedia.org/jvm.png", parsedCommons?.imageUrl)
        assertEquals("JVM architecture diagram", parsedCommons?.caption)

        // Rasterized SVG thumbnail (SVG mime + PNG thumburl) should pass; raw SVG/logo should be filtered out
        val svgThumbJson = """
            {"query":{"pages":{
                "1":{"title":"File:Bad_app_logo.png","imageinfo":[{"mime":"image/png","thumburl":"https://upload.wikimedia.org/logo.png"}]},
                "2":{"title":"File:Memory_layout_diagram.svg","imageinfo":[{"mime":"image/svg+xml","thumburl":"https://upload.wikimedia.org/thumb/memory.png"}]}
            }}}
        """.trimIndent()
        assertEquals("https://upload.wikimedia.org/thumb/memory.png", com.chevi.app.learn.LearnAnythingParser.parseWikimediaDiagramJson(svgThumbJson)?.imageUrl)

        // MasterSyllabusCatalog word boundary ("Java" != "JavaScript") + full zero-skip coverage
        val javaMaster = com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Core Java")
        assertEquals("Java Programming", javaMaster?.displayTitle)
        assertTrue((javaMaster?.chapters?.size ?: 0) >= 12)
        val jsMaster = com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("JavaScript")
        assertEquals("Web & React Development", jsMaster?.displayTitle)

        // Merging sparse custom chapters pads to >= 10 without dropping user's AI chapters
        val (mergedCustom, source) = com.chevi.app.learn.MasterSyllabusCatalog.mergeWithSyllabus(
            subject = "Thermodynamics",
            parsed = com.chevi.app.learn.LearnAnythingParser.parseChapterList("1. Zeroth Law\n2. First Law: Conservation"),
            minChapters = 10,
        )
        assertEquals("merged", source)
        assertEquals(10, mergedCustom.size)
        assertEquals("Zeroth Law", mergedCustom[0].title)

        // Diagram flows preserve method signatures with parentheses like main(String[] args)
        val methodFlow = com.chevi.app.learn.LearnAnythingParser.parseDiagramFlows(
            "Class Loader -> main(String[] args) -> Print Output",
        )
        assertEquals(listOf("Class Loader", "main(String[] args)", "Print Output"), methodFlow[0])

        // Pure LearnStore transitions separate SYLLABUS from BLACKBOARD and keep all chapters (no .take(5))
        val started = com.chevi.app.learn.LearnStore.computeStartCourseState(
            current = com.chevi.app.learn.LearnBoardState(),
            cleanSubject = "Java Programming",
            preferredLanguage = "Telugu",
            chapters = javaMaster!!.chapters,
            syllabusSource = "master",
            freshStart = false,
            boardRevision = 1L,
            nowMs = 1000L,
        )
        assertEquals(com.chevi.app.learn.LearnScreen.SYLLABUS, started.activeScreen)
        assertTrue(started.boardPoints.isEmpty())
        assertTrue(started.diagramFlow.contains("Ch15:"))

        val taught = com.chevi.app.learn.LearnStore.computeUpdatedBoardState(
            current = started,
            chapterNumber = 2,
            lessonTitle = "Chapter 2: Variables",
            boardPointsRaw = "Primitive types|Casting",
            analogy = "Variables are labeled jars storing values.",
            liveExampleCode = "int x = 10;\nSystem.out.println(x);",
            expectedOutput = "10",
            exampleWalkthrough = "Declares 32-bit int",
            practiceQuestion = "What is the bit width of an int in Java?",
            diagramTitle = "Types",
            diagramFlow = "",
            boardRevision = 2L,
            nowMs = 2000L,
        )
        assertEquals(com.chevi.app.learn.LearnScreen.BLACKBOARD, taught.activeScreen)
        assertEquals(2L, taught.boardRevision)
        assertEquals(2, taught.boardPoints.size)
        assertEquals("10", taught.expectedOutput)
        assertTrue(taught.analogy.contains("jars"))
        assertTrue(taught.practiceQuestion.contains("bit width"))
        assertTrue(taught.diagramFlow.isNotBlank())
        assertTrue(taught.mainSketch.isNotEmpty)
        assertEquals(com.chevi.app.learn.SketchKind.MEMORY_MAP, taught.mainSketch.kind)
        assertTrue(taught.deepSteps.size >= 3)

        // Sketch DSL, DeepStep JSON, and Quiz JSON parsers
        val parsedSketch = com.chevi.app.learn.LearnAnythingParser.parseSketchSpec(
            """{"kind":"FLOW_BRANCH","title":"Loop Check","boxes":[{"label":"Start","zone":"top"},{"label":"i < 3?","zone":"decision"},{"label":"Print i","zone":"true"},{"label":"Exit","zone":"false"}]}""",
        )
        assertEquals(com.chevi.app.learn.SketchKind.FLOW_BRANCH, parsedSketch.kind)
        assertEquals(4, parsedSketch.boxes.size)

        val deepSteps = com.chevi.app.learn.LearnAnythingParser.parseDeepSteps(
            """[{"step":1,"title":"Stack Allocation","headline":"Variable lives on Stack","intuition":"Local int occupies 4 bytes on the call frame.","under_the_hood":"JVM pushes frame onto thread stack.","watch_out":"Uninitialized locals won't compile.","code_trace":"int x = 10;","sketch":{"kind":"MEMORY_MAP","boxes":[{"label":"x = 10","zone":"left"},{"label":"Frame","zone":"right"}]}}]""",
        )
        assertEquals(1, deepSteps.size)
        assertEquals("Stack Allocation", deepSteps[0].title)
        assertEquals(com.chevi.app.learn.SketchKind.MEMORY_MAP, deepSteps[0].sketch.kind)

        val quiz = com.chevi.app.learn.LearnAnythingParser.parseQuizQuestions(
            """[{"question":"What is int size in Java?","code_snippet":"int a = 5;","options":["16 bits","32 bits","64 bits","8 bits"],"correct_index":1,"explanation":"Java int is always signed 32-bit."}]""",
        )
        assertEquals(1, quiz.size)
        assertEquals(1, quiz[0].correctIndex)
        assertEquals(4, quiz[0].options.size)

        // Deep Learn full-hour chapter breakdown & parser
        val javaCh1Subs = com.chevi.app.learn.MasterDeepLearnCatalog.buildSubModules(
            courseTitle = "Java Programming",
            chapter = javaMaster.chapters.first(),
        )
        assertTrue(javaCh1Subs.size >= 6)
        assertTrue(javaCh1Subs.sumOf { it.estimatedMinutes } >= 45)
        val parsedDeepDetail = com.chevi.app.learn.LearnAnythingParser.parseDeepLearnDetail(
            rawJson = """{"title":"JVM Architecture","why_it_matters":"Runs bytecode everywhere.","full_explanation":"ClassLoader loads bytecode, Memory stores frames/heap, Execution Engine runs instructions.","rules":[{"term":"ClassLoader","detail":"Loading, Linking, Initialization."}],"examples":[{"label":"Run Hello","code":"java Hello","output":"Hi","trace":"JVM invokes main()"}],"common_mistakes":["Passing .class extension to java"],"interview_qa":[{"q":"Why is Java WORA?","a":"Because bytecode runs on any OS JVM."}],"sketch":{"kind":"FLOW_PIPELINE","boxes":[{"label":"ClassLoader"},{"label":"Memory"},{"label":"JIT"}]}}""",
            subModule = javaCh1Subs[4],
            courseTitle = "Java Programming",
            chapterTitle = javaMaster.chapters.first().title,
        )
        assertTrue(parsedDeepDetail != null)
        assertEquals(1, parsedDeepDetail?.rules?.size)
        assertEquals(1, parsedDeepDetail?.examples?.size)
        assertEquals(1, parsedDeepDetail?.interviewQa?.size)
        assertEquals("ai", parsedDeepDetail?.source)
    }

    @Test
    fun btechSyllabusCatalog_all19SubjectsHaveFullChaptersAndDeepModules() {
        val all = com.chevi.app.learn.MasterSyllabusCatalog.allTemplates()
        assertEquals("Expected 19 complete B.Tech & Advanced subjects", 19, all.size)

        // Unique IDs and zero alias collisions across all 19 subjects
        val ids = all.map { it.id }
        assertEquals("Duplicate subject IDs detected", ids.size, ids.toSet().size)
        val seenAliases = mutableMapOf<String, String>()
        all.forEach { tpl ->
            assertTrue("Empty aliases for ${tpl.id}", tpl.aliases.isNotEmpty())
            tpl.aliases.forEach { alias ->
                val norm = alias.trim().lowercase()
                val prev = seenAliases.put(norm, tpl.id)
                assertTrue("Alias collision '$norm' between $prev and ${tpl.id}", prev == null)
            }
            // Strictly numbered 1..N with >= 12 chapters and zero blank metadata
            assertTrue("${tpl.id} must have >= 12 chapters", tpl.chapters.size >= 12)
            tpl.chapters.forEachIndexed { idx, ch ->
                assertEquals("${tpl.id} chapter numbering gap", idx + 1, ch.number)
                assertTrue("${tpl.id} ch${ch.number} title blank", ch.title.isNotBlank())
                assertTrue("${tpl.id} ch${ch.number} keyTopics blank", ch.keyTopics.isNotBlank())
                assertTrue("${tpl.id} ch${ch.number} diagramFlow blank", ch.defaultDiagramFlow.isNotBlank())
                assertTrue("${tpl.id} ch${ch.number} diagramQuery blank", ch.defaultDiagramQuery.isNotBlank())

                // Every single chapter across all 19 subjects must have REAL hand-crafted sub-chapters summing >= 45 min
                val subs = com.chevi.app.learn.MasterDeepLearnCatalog.buildSubModules(tpl.displayTitle, ch)
                assertTrue("${tpl.id} ch${ch.number} has < 5 deep sub-modules (${subs.size})", subs.size >= 5)
                val mins = subs.sumOf { it.estimatedMinutes }
                assertTrue("${tpl.id} ch${ch.number} total minutes < 45 ($mins)", mins >= 45)
                subs.forEach { sub ->
                    assertTrue("${tpl.id} ch${ch.number} sub title blank", sub.title.isNotBlank())
                    assertFalse(
                        "${tpl.id} ch${ch.number} still uses generic stub '${sub.title}'",
                        sub.title.contains("Deep Dive:", ignoreCase = true) ||
                            sub.title.startsWith("1. Why ${ch.title} Exists", ignoreCase = true),
                    )
                    assertTrue("${tpl.id} ch${ch.number} sub '${sub.title}' focus too thin", sub.focusAreas.length >= 20)
                }
            }
        }

        // Verify tricky lookup disambiguation
        assertEquals("java", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Java")?.id)
        assertEquals("web_react", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("JavaScript")?.id)
        assertEquals("c_cpp", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("C++")?.id)
        assertEquals("operating_systems", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Operating Systems")?.id)
        assertEquals("computer_networks", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Computer Networks")?.id)
        assertEquals("coa", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("COA")?.id)
        assertEquals("software_eng", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Software Engineering")?.id)
        assertEquals("discrete_toc", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Discrete Math")?.id)
        assertEquals("compiler_design", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Compiler Design")?.id)
        assertEquals("ai_ml", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Machine Learning")?.id)
        assertEquals("dl_genai", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Deep Learning")?.id)
        assertEquals("cloud_devops", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Kubernetes")?.id)
        assertEquals("cyber_crypto", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Cybersecurity")?.id)
        assertEquals("digital_embedded", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Digital Electronics")?.id)
        assertEquals("c_cpp", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Learn C++")?.id)
        assertEquals("cloud_devops", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Docker Architecture")?.id)
        assertEquals("python", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("JSON Parsing in Python")?.id)
        assertEquals("compiler_design", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Compiler")?.id)
        assertEquals("web_react", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("CSS")?.id)
        assertEquals("web_react", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("HTML")?.id)

        // Every single featuredPreset chip must resolve to a valid template
        com.chevi.app.learn.MasterSyllabusCatalog.featuredPresets.forEach { preset ->
            assertTrue("featuredPreset '$preset' failed to resolve!", com.chevi.app.learn.MasterSyllabusCatalog.findTemplate(preset) != null)
        }
    }

    @Test
    fun learnPowerFeatures_searchSpacedRepAudioPracticeInterviewAndPhotoParse() {
        val reg = ToolRegistry()
        assertTrue(reg.get("learn_search") != null)
        assertTrue(reg.get("learn_cheat_sheet") != null)

        // 1. Instant Search across 1,500+ sub-chapters
        val hashHits = com.chevi.app.learn.LearnSearchIndex.search("HashMap")
        assertTrue(hashHits.isNotEmpty())
        assertTrue(hashHits.any { it.templateId == "java" || it.templateId == "dsa" })

        val bankerHits = com.chevi.app.learn.LearnSearchIndex.search("Banker")
        assertTrue(bankerHits.any { it.templateId == "operating_systems" })

        val kmapHits = com.chevi.app.learn.LearnSearchIndex.search("K-Map")
        assertTrue(kmapHits.any { it.templateId == "digital_embedded" })

        val attnHits = com.chevi.app.learn.LearnSearchIndex.search("Attention")
        assertTrue(attnHits.any { it.templateId == "dl_genai" })

        // 2. Spaced Repetition SM-2 intervals (1 -> 3 -> 7 -> 14, reset on miss)
        val baseCard = com.chevi.app.learn.RevisionCard("c1", "Java", 1, "JVM", "What runs bytecode?", "JVM")
        val r1 = com.chevi.app.learn.SpacedRepetitionMath.scheduleNext(baseCard, true, 1000L)
        val r2 = com.chevi.app.learn.SpacedRepetitionMath.scheduleNext(r1, true, 2000L)
        val r3 = com.chevi.app.learn.SpacedRepetitionMath.scheduleNext(r2, true, 3000L)
        val r4 = com.chevi.app.learn.SpacedRepetitionMath.scheduleNext(r3, true, 4000L)
        val reset = com.chevi.app.learn.SpacedRepetitionMath.scheduleNext(r4, false, 5000L)
        assertEquals(1, r1.intervalDays)
        assertEquals(3, r2.intervalDays)
        assertEquals(7, r3.intervalDays)
        assertEquals(14, r4.intervalDays)
        assertEquals(0, reset.repetitions)
        assertEquals(1, reset.intervalDays)

        // 3. Daily Study Plan respects daily minute budget
        val javaTpl = com.chevi.app.learn.MasterSyllabusCatalog.findTemplate("Java")!!
        val plan = com.chevi.app.learn.SpacedRepetitionMath.buildDailyPlan(
            courseTitle = javaTpl.displayTitle,
            chapters = javaTpl.chapters,
            completedKeys = emptySet(),
            dailyMinutes = 30,
            maxItems = 8,
        )
        assertEquals(8, plan.size)
        assertEquals("Today", plan.first().dayLabel)
        assertTrue(plan.any { it.dayLabel != "Today" })

        // 4. Audio lecture script, chunker & neural narrator pacing prompts
        val chunks = com.chevi.app.learn.LearnAudioPlayer.splitIntoChunks(
            "Sentence one explains JVM. Sentence two explains bytecode. Sentence three explains ClassLoader.",
            maxChars = 58,
        )
        assertTrue(chunks.size >= 2)
        val slowPace = com.chevi.app.learn.LearnAudioPlayer.pacingInstructionForSpeed(0.85f)
        val normPace = com.chevi.app.learn.LearnAudioPlayer.pacingInstructionForSpeed(1.0f)
        val fastPace = com.chevi.app.learn.LearnAudioPlayer.pacingInstructionForSpeed(1.5f)
        assertTrue(slowPace.contains("slowly", ignoreCase = true))
        assertTrue(normPace.contains("calm", ignoreCase = true))
        assertTrue(fastPace.contains("fast", ignoreCase = true))
        val narratorSys = com.chevi.app.learn.LearnAudioPlayer.buildTeacherNarratorPrompt("Telugu")
        assertTrue(narratorSys.contains("Telugu"))
        val turnPrompt = com.chevi.app.learn.LearnAudioPlayer.buildNarrationTurnPrompt("JVM executes bytecode.", 1.25f, "Telugu")
        assertTrue(turnPrompt.contains("JVM executes bytecode."))
        assertTrue(turnPrompt.contains("brisk", ignoreCase = true))
        assertTrue(com.chevi.app.learn.LearnAudioPlayer.NEURAL_CHUNK_MAX_CHARS >= 500)

        // 5. Cheat sheet, Practice Lab, Interview & Photo-to-Course JSON parsers
        val cs = com.chevi.app.learn.SpacedRepetitionMath.parseCheatSheetJson(
            """{"one_line_summary":"Core JVM flow","core_rules":["javac compiles"],"formulas_or_syntax":["java Main"],"traps":["Omit .class"],"rapid_qa":[{"q":"WORA?","a":"Bytecode runs on JVM"}]}""",
            "Java", 1, "Intro",
        )
        assertEquals(1, cs?.coreRules?.size)
        assertEquals(1, cs?.rapidQa?.size)

        val ch = com.chevi.app.learn.PracticeInterviewParsers.parseChallengeJson(
            """{"title":"Loop Bug","type":"BUG_FIX","prompt":"Find bug","starter_code":"for(int i=0;i<=5;i++)","hints":["Check bound"],"expected_answer":"i<5","explanation":"Off by one"}""",
            "Loops",
        )
        assertEquals("BUG_FIX", ch?.type)
        assertEquals(1, ch?.hints?.size)

        val iv = com.chevi.app.learn.PracticeInterviewParsers.parseInterviewFeedback(
            """{"score":8,"nailed":"Explained hashing well","missing":"Treeify threshold","ideal_answer":"Java 8 converts >8 nodes to RB tree","next_question":"How does resize work?"}""",
        )
        assertEquals(8, iv?.first)
        assertEquals("How does resize work?", iv?.third)

        val extracted = com.chevi.app.learn.LearnPhotoToCourse.parseExtractedCourseJson(
            """{"subject":"Signals & Systems","chapters":[{"number":1,"title":"Fourier Series","topics":"Harmonics, Convergence"},{"number":2,"title":"Laplace Transform","topics":"ROC, Poles"}]}""",
            "",
        )
        assertEquals("Signals & Systems", extracted?.subjectTitle)
        assertEquals(2, extracted?.chapterCount)
    }

    @Test
    fun interviewStudio_all24CompaniesAndParsersMatchRealBarAndLearnBridge() {
        val all = com.chevi.app.interview.CompanyRubricsCatalog.allCompanies
        assertEquals("Expected 24 real company blueprints", 24, all.size)

        val ids = all.map { it.id }
        assertEquals("Duplicate company IDs found", ids.size, ids.toSet().size)

        val byTierCounts = com.chevi.app.interview.CompanyTier.entries.associateWith { tier ->
            com.chevi.app.interview.CompanyRubricsCatalog.byTier(tier).size
        }
        assertEquals(8, byTierCounts[com.chevi.app.interview.CompanyTier.FAANG_GLOBAL])
        assertEquals(6, byTierCounts[com.chevi.app.interview.CompanyTier.INDIAN_PRODUCT])
        assertEquals(4, byTierCounts[com.chevi.app.interview.CompanyTier.CHIP_SYSTEMS])
        assertEquals(6, byTierCounts[com.chevi.app.interview.CompanyTier.CAMPUS_SERVICE])

        all.forEach { company ->
            assertTrue("${company.id} should have 3-4 rounds", company.rounds.size in 3..4)
            company.rounds.forEachIndexed { idx, rd ->
                assertEquals("${company.id} round numbering gap", idx + 1, rd.number)
                assertTrue("${company.id} rd${rd.number} name blank", rd.name.isNotBlank())
                assertTrue("${company.id} rd${rd.number} duration <= 0", rd.durationMinutes > 0)
            }
            val weightSum = company.topicWeights.sumOf { it.weightPercent }
            assertEquals("${company.id} topic weights must sum to 100", 100, weightSum)
            assertTrue("${company.id} redFlags must be >= 3", company.redFlags.size >= 3)
            assertTrue("${company.id} cvExpectations must be >= 3", company.cvExpectations.size >= 3)
            assertTrue("${company.id} sampleToughQuestions must be >= 3", company.sampleToughQuestions.size >= 3)
            // Every company sample question must avoid basic textbook fluff
            company.sampleToughQuestions.forEach { q ->
                assertFalse("${company.id} trivial question: $q", q.equals("What is OOP?", ignoreCase = true))
                assertTrue("${company.id} question too short: $q", q.length >= 25)
            }
            // Every topic weight learnQuery must map to a valid Learn topic hit
            company.topicWeights.forEach { tw ->
                val hit = com.chevi.app.interview.InterviewParsers.mapWeakTopicToLearn(tw.topic, tw.learnQuery)
                assertTrue("${company.id} topic '${tw.topic}' (query='${tw.learnQuery}') failed to bridge to Learn", hit != null)
            }
        }

        // CV JSON parsing + Gap Analyzer
        val cv = com.chevi.app.interview.InterviewParsers.parseCvJson(
            rawJson = """{"candidate_name":"Arjun","degree":"B.Tech CSE","skills":["Java","Redis","SQL","Graphs"],"projects":[{"name":"FlashCart","tech_stack":"Java, Redis, PostgreSQL","summary":"Handled 2000 req/s with 40% latency drop using cache-aside","likely_grill_question":"How did you avoid cache stampede?"}],"internships":["Backend Intern @ Startup"],"achievements":["ICPC Regionalist"]}""",
            rawTextFallback = "",
            source = "pdf",
        )
        assertTrue(cv != null && cv.isPresent)
        assertEquals("Arjun", cv?.candidateName)
        assertEquals(1, cv?.projects?.size)

        val amazon = com.chevi.app.interview.CompanyRubricsCatalog.byId("amazon")!!
        val gap = com.chevi.app.interview.InterviewParsers.analyzeCvGap(cv!!, amazon)
        assertTrue("Expected positive readiness score", gap.readinessPercent in 15..96)
        assertTrue("Expected grill areas populated", gap.expectedGrillAreas.isNotEmpty())

        // Evaluation & Follow-up parsing
        val eval = com.chevi.app.interview.InterviewParsers.parseEvaluationJson(
            """{"score":6,"nailed":"Identified cache-aside pattern","missing":"Missed stampede lock & TTL jitter","ideal_answer":"Use single-flight mutex + jittered TTL","should_follow_up":true,"follow_up_question":"What if Redis node dies mid-spike?","follow_up_topic":"Caching","follow_up_hint":"Think fallback & rate limiting"}""",
        )
        assertEquals(6, eval?.score)
        assertTrue(eval?.shouldFollowUp == true)
        assertEquals("What if Redis node dies mid-spike?", eval?.followUpQuestion)

        // Scorecard parsing + weak topic bridge
        val exchanges = listOf(
            com.chevi.app.interview.InterviewExchange(1, "Round 1", "HashMap Internals", false, "Explain collisions", scoreOutOf10 = 5, missing = "Missed treeification threshold"),
            com.chevi.app.interview.InterviewExchange(2, "Round 2", "Operating Systems", false, "Deadlock avoidance", scoreOutOf10 = 8, nailed = "Banker safety check"),
        )
        val scorecard = com.chevi.app.interview.InterviewParsers.parseScorecardJson(
            rawJson = """{"verdict":"Lean Hire","overall_score":6.5,"tech_depth":65,"problem_solving":70,"cv_defense":62,"communication":75,"company_fit":72,"summary_feedback":"Good systems base; tighten Java internals.","weak_topics":[{"topic":"HashMap Internals","reason":"Missed Java 8 RB-Tree threshold","learn_query":"HashMap"}],"cv_improvements":["Add p99 metrics"],"next_steps":["Drill Collections Ch 13"]}""",
            fallbackExchanges = exchanges,
            company = amazon,
        )
        assertEquals("Lean Hire", scorecard.verdict)
        assertEquals(65, scorecard.techDepth)
        assertTrue(scorecard.weakTopics.firstOrNull()?.studyHit != null)

        // Primary round counter ignores follow-up grills
        val mixedTurns = listOf(
            com.chevi.app.interview.InterviewExchange(1, "Round 1", "DSA", false, "Q1"),
            com.chevi.app.interview.InterviewExchange(1, "Round 1 · Follow-up", "DSA", true, "FU1"),
            com.chevi.app.interview.InterviewExchange(2, "Round 2", "System Design", false, "Q2"),
        )
        assertEquals(2, com.chevi.app.interview.InterviewParsers.countPrimaryRounds(mixedTurns))

        // Scorecard PDF export text contains all 5 axes & transcript
        val exportTxt = com.chevi.app.interview.InterviewParsers.buildScorecardExportText(
            title = "Amazon",
            modeLabel = "Real Mock",
            difficultyLabel = "Hard",
            card = scorecard,
            exchanges = mixedTurns,
        )
        assertTrue(exportTxt.contains("Technical Depth: 65%"))
        assertTrue(exportTxt.contains("Amazon"))
        assertTrue(exportTxt.contains("TRANSCRIPT:"))

        // Deep Learn cache filenames isolate languages cleanly
        val teFile = com.chevi.app.learn.LearnStore.buildDeepCacheFileName("Java Programming", 3, 1, "Telugu")
        val enFile = com.chevi.app.learn.LearnStore.buildDeepCacheFileName("Java Programming", 3, 1, "English")
        assertTrue(teFile.contains("telugu"))
        assertTrue(enFile.contains("english"))
        assertFalse(teFile == enFile)

        // Confirmation safety: negated affirmatives MUST NOT approve
        assertTrue(com.chevi.app.service.BudsService.shouldApproveConfirmation("yes, go ahead"))
        assertFalse(com.chevi.app.service.BudsService.shouldApproveConfirmation("yes, don't call"))
        assertFalse(com.chevi.app.service.BudsService.shouldApproveConfirmation("ok not now"))
        assertFalse(com.chevi.app.service.BudsService.shouldApproveConfirmation("no cancel"))

        // Wake phrase punctuation & whitespace collapse
        assertEquals("hey loom" to "open youtube", com.chevi.app.trigger.WakeAndShakeEngine.parseWakePhraseCommand("Hey, Loom! Open YouTube"))
        assertEquals("ok loom" to null, com.chevi.app.trigger.WakeAndShakeEngine.parseWakePhraseCommand("OK,   Loom!"))
    }

    @Test
    fun everydayFeatures_voiceModePresetFillerCoachAndCatchUpWorkCleanly() {
        // 1. Atomic 3-way Voice Mode Presets eliminate conflicting flags
        val base = com.chevi.app.data.CheviSettings(provider = com.chevi.app.data.LlmProvider.GEMINI_DIRECT)
        val quick = base.withVoiceModePreset(com.chevi.app.data.VoiceModePreset.QUICK)
        val chat = base.withVoiceModePreset(com.chevi.app.data.VoiceModePreset.CHAT)
        val live = base.withVoiceModePreset(com.chevi.app.data.VoiceModePreset.LIVE_CALL)
        assertEquals(com.chevi.app.data.VoiceModePreset.QUICK, quick.voiceModePreset)
        assertTrue(quick.quickOneShotDefault && !quick.useRealtimeCallMode)
        assertEquals(com.chevi.app.data.VoiceModePreset.CHAT, chat.voiceModePreset)
        assertTrue(!chat.quickOneShotDefault && chat.liveConversationMode && !chat.useRealtimeCallMode)
        assertEquals(com.chevi.app.data.VoiceModePreset.LIVE_CALL, live.voiceModePreset)
        assertTrue(!live.quickOneShotDefault && live.useRealtimeCallMode)

        // 2. Spoken English Filler-Word Analyzer
        val crisp = com.chevi.app.ui.SpeakingCoachAnalyzer.analyze(
            "I built a payment retry queue in Kotlin that cut failed checkouts significantly across mobile users during peak traffic hours.",
        )
        assertEquals(0, crisp.fillerCount)
        assertTrue(crisp.clarityScore >= 90)

        val shaky = com.chevi.app.ui.SpeakingCoachAnalyzer.analyze(
            "Um like I actually basically you know worked on um an app and uh it was like fine.",
        )
        assertTrue(shaky.fillerCount >= 5)
        assertTrue(shaky.clarityScore < crisp.clarityScore)

        // 3. Catch-Up Briefing Builder
        val emptyMsg = com.chevi.app.ui.CatchUpSummaryBuilder.buildSpokenCatchUp(emptyList(), emptyList())
        assertTrue(emptyMsg.contains("all caught up", ignoreCase = true))
        val msg = com.chevi.app.ui.CatchUpSummaryBuilder.buildSpokenCatchUp(
            notifications = listOf(
                com.chevi.app.phone.CapturedNotification("k1", "com.whatsapp", "WhatsApp", "Ramesh", "Meeting at 5 PM", 1000L),
            ),
            openTaskTitles = listOf("Pay rent"),
        )
        assertTrue(msg.contains("Ramesh"))
        assertTrue(msg.contains("Meeting at 5 PM"))
        assertTrue(msg.contains("Pay rent"))
    }

    @Test
    fun resilience_geminiLiveResumptionAndBackupAndNotifCacheRoundTrip() {
        // 1. Gemini Live setup includes sessionResumption handle when provided
        val setupWithHandle = GeminiLiveProtocol.buildSetupJson(
            model = "gemini-2.5-flash-native-audio-preview-12-2025",
            voiceName = "Puck",
            systemPrompt = "Be concise",
            tools = JSONArray(),
            resumptionHandle = "resume_tok_abc",
        )
        val handle = setupWithHandle.getJSONObject("setup").getJSONObject("sessionResumption").optString("handle")
        assertEquals("resume_tok_abc", handle)

        // 2. Parse goAway, sessionResumptionUpdate, and toolCallCancellation frames
        val goAwayEvents = GeminiLiveProtocol.parseServerMessage(
            """{"goAway":{"timeLeft":"30s"}}""",
            decodeBase64 = { ByteArray(0) },
        )
        assertTrue(goAwayEvents.any { it is LiveServerEvent.GoAway && it.timeLeft == "30s" })

        val sruEvents = GeminiLiveProtocol.parseServerMessage(
            """{"sessionResumptionUpdate":{"newHandle":"h_next_123","resumable":true}}""",
            decodeBase64 = { ByteArray(0) },
        )
        assertTrue(sruEvents.any { it is LiveServerEvent.SessionResumptionUpdate && it.handle == "h_next_123" && it.resumable })

        val cancelEvents = GeminiLiveProtocol.parseServerMessage(
            """{"toolCallCancellation":{"ids":["call_1","call_2"]}}""",
            decodeBase64 = { ByteArray(0) },
        )
        val cancel = cancelEvents.filterIsInstance<LiveServerEvent.ToolCallCancellation>().firstOrNull()
        assertEquals(listOf("call_1", "call_2"), cancel?.ids)

        // 3. LoomBackupCodec round-trip & secret exclusion
        val backupJson = com.chevi.app.data.LoomBackupCodec.buildBackupJson(
            facts = listOf(com.chevi.app.data.FriendFact(1L, "note", "bike_parked", "B2 Pillar 4", 100L)),
            tasks = listOf(com.chevi.app.data.UserTask(1L, "Pay internet bill", "general", false, 200L)),
            people = listOf(com.chevi.app.data.PersonNote(1L, "Ravi", "friend", "Trip plan", 300L)),
            journals = listOf(com.chevi.app.data.JournalEntry(1L, "good", "Finished project", 400L)),
            notes = listOf(com.chevi.app.data.QuickNote("n1", "Gate code later", 500L)),
            reminders = listOf(com.chevi.app.data.LocalReminder("r1", "Call mom", 9_999_999L, null, false)),
            learnStateJson = """{"courseTitle":"Java"}""",
            interviewCvJson = """{"name":"Subbu"}""",
            interviewHistoryJson = "[]",
            interviewRounds = 8,
            interviewLanguage = "Telugu",
        )
        assertFalse(backupJson.contains("debugApiKey"))
        assertFalse(backupJson.contains("AIza"))
        val parsed = com.chevi.app.data.LoomBackupCodec.parseBackupJson(backupJson)
        assertNotNull(parsed)
        assertEquals(1, parsed!!.facts.size)
        assertEquals("B2 Pillar 4", parsed.facts.first().third)
        assertEquals(8, parsed.interviewRounds)
        assertEquals("Telugu", parsed.interviewLanguage)
        assertEquals("Java", JSONObject(parsed.learnStateJson).getString("courseTitle"))

        // 4. NotificationCache persistence drops PendingIntent/RemoteInput cleanly
        val serialized = com.chevi.app.phone.NotificationCache.serializeItems(
            listOf(com.chevi.app.phone.CapturedNotification("k1", "com.whatsapp", "WhatsApp", "Anu", "Reach by 7?", 1234L)),
        )
        val restored = com.chevi.app.phone.NotificationCache.deserializeItems(serialized)
        assertEquals(1, restored.size)
        assertEquals("Anu", restored.first().sender)
        assertEquals("Reach by 7?", restored.first().message)
        assertNull(restored.first().replyAction)
        assertNull(restored.first().remoteInput)
    }

    @Test
    fun mediaSessionLectureRouting_routesEarbudKeysOnlyWhenLectureActive() {
        assertTrue(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(true, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertTrue(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(true, android.view.KeyEvent.KEYCODE_MEDIA_NEXT))
        assertTrue(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(true, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertTrue(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(true, android.view.KeyEvent.KEYCODE_HEADSETHOOK))
        assertFalse(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(true, android.view.KeyEvent.KEYCODE_VOICE_ASSIST))
        assertFalse(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(false, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertFalse(com.chevi.app.trigger.TriggerManager.shouldRouteKeyToLecture(false, android.view.KeyEvent.KEYCODE_MEDIA_NEXT))
    }
}
