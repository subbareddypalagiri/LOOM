package com.chevi.app

import com.chevi.app.brain.AnthropicSseAccumulator
import com.chevi.app.brain.GeminiLiveProtocol
import com.chevi.app.brain.GeminiLlmClient
import com.chevi.app.brain.GeminiSseAccumulator
import com.chevi.app.brain.LiveServerEvent
import com.chevi.app.brain.LlmStreamEvent
import com.chevi.app.brain.OpenAiSseAccumulator
import com.chevi.app.data.MemoryStore
import com.chevi.app.speech.CheviLanguage
import com.chevi.app.speech.LanguageDetector
import com.chevi.app.speech.SentenceChunker
import com.chevi.app.speech.WavAudioRecorder
import com.chevi.app.tools.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1UnitTests {

    @Test
    fun languageDetector_handlesScriptsAndRomanizedSpeech() {
        assertEquals(
            CheviLanguage.TELUGU,
            LanguageDetector.detectUserLanguage("అమ్మకు కాల్ చేయి", "auto"),
        )
        assertEquals(
            CheviLanguage.HINDI,
            LanguageDetector.detectUserLanguage("मेरा अलार्म लगाओ", "auto"),
        )
        assertEquals(
            CheviLanguage.TELUGU,
            LanguageDetector.detectUserLanguage("nenu bus lo unna amma ki call cheyyi", "auto"),
        )
        assertEquals(
            CheviLanguage.HINDI,
            LanguageDetector.detectUserLanguage("bhai mera timer set karo", "auto"),
        )
        assertEquals(
            CheviLanguage.ENGLISH,
            LanguageDetector.detectUserLanguage("set a timer for five minutes", "auto"),
        )
    }

    @Test
    fun sentenceChunker_streamsSentencesIncrementally() {
        val chunker = SentenceChunker()
        val first = chunker.push("Hey buddy! ")
        assertEquals(listOf("Hey buddy!"), first)

        // Trailing decimal point across chunk boundary should not split prematurely.
        assertEquals(emptyList<String>(), chunker.push("I set your timer for 2."))
        val second = chunker.push("5 minutes.")
        assertEquals(listOf("I set your timer for 2.5 minutes."), second)

        val third = chunker.push(" Anything else?")
        assertEquals(listOf("Anything else?"), third)
        assertEquals(null, chunker.flush())
    }

    @Test
    fun sseAccumulator_parsesTextAndToolUseDeltas() {
        val acc = AnthropicSseAccumulator()
        acc.processDataJson("""{"type":"content_block_start","index":0,"content_block":{"type":"text","text":""}}""")
        val d1 = acc.processDataJson("""{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Setting it now."}}""")
        assertEquals("Setting it now.", (d1.first() as LlmStreamEvent.TextDelta).text)
        acc.processDataJson("""{"type":"content_block_stop","index":0}""")

        acc.processDataJson("""{"type":"content_block_start","index":1,"content_block":{"type":"tool_use","id":"toolu_1","name":"set_timer","input":{}}}""")
        acc.processDataJson("""{"type":"content_block_delta","index":1,"delta":{"type":"input_json_delta","partial_json":"{\"seconds\":300}"}}""")
        val stop = acc.processDataJson("""{"type":"content_block_stop","index":1}""")
        val tool = stop.first() as LlmStreamEvent.ToolUse
        assertEquals("set_timer", tool.name)
        assertEquals(300, tool.input.getInt("seconds"))

        val blocks = acc.buildAssistantContentArray()
        assertEquals(2, blocks.length())
    }

    @Test
    fun toolRegistry_containsPhase1ToolsAndConfirmationFlag() {
        val registry = ToolRegistry()
        val names = registry.allTools().map { it.name }.toSet()
        assertTrue(names.containsAll(setOf("set_alarm", "set_timer", "call_contact", "play_music", "media_control", "open_maps")))
        assertEquals(true, registry.get("call_contact")?.needsConfirmation)
        assertEquals(false, registry.get("set_timer")?.needsConfirmation)
    }

    @Test
    fun geminiSseAndRequest_parsesFunctionCallAndBuildsContents() {
        val acc = GeminiSseAccumulator()
        val ev1 = acc.processChunkJson(
            """{"candidates":[{"content":{"role":"model","parts":[{"text":"Sure! "},{"functionCall":{"name":"set_timer","args":{"seconds":10}}}]}}]}""",
        )
        assertEquals(2, ev1.size)
        assertEquals("Sure! ", (ev1[0] as LlmStreamEvent.TextDelta).text)
        val fc = ev1[1] as LlmStreamEvent.ToolUse
        assertEquals("set_timer", fc.name)
        assertEquals(10, fc.input.getInt("seconds"))

        val mem = MemoryStore()
        mem.appendUserText("Set a 10s timer")
        mem.appendAssistantContent(acc.buildAssistantContentArray())
        mem.appendToolResults(
            org.json.JSONArray().put(
                org.json.JSONObject()
                    .put("type", "tool_result")
                    .put("tool_use_id", fc.id)
                    .put("content", "Start timer started"),
            ),
        )
        val req = GeminiLlmClient.buildRequestBody(
            messages = mem.snapshotMessages(),
            systemPrompt = "Be concise",
            tools = ToolRegistry().toAnthropicToolsJson(),
        )
        val contents = req.getJSONArray("contents")
        assertEquals(3, contents.length())
        assertEquals("model", contents.getJSONObject(1).getString("role"))
        val fnResp = contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse")
        assertEquals("set_timer", fnResp.getString("name"))
    }

    @Test
    fun geminiModelsParser_filtersGenerateContentAndPrioritizesFlash() {
        val raw = """
            {
              "models": [
                {"name": "models/embedding-001", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/gemini-2.5-pro", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-2.0-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
        """.trimIndent()
        val models = GeminiLlmClient.parseModelsJson(raw)
        assertEquals(listOf("gemini-3.8-flash", "gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.5-pro"), models)
    }

    @Test
    fun openAiSseAccumulator_parsesGroqDeltasAndToolCalls() {
        val acc = OpenAiSseAccumulator()
        val ev1 = acc.processChunkJson("""{"choices":[{"delta":{"content":"Hi buddy!"}}]}""")
        assertEquals("Hi buddy!", (ev1.first() as LlmStreamEvent.TextDelta).text)
        acc.processChunkJson("""{"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","function":{"name":"set_timer","arguments":"{\"seconds\":"}}]}}]}""")
        acc.processChunkJson("""{"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"15}"}}]}}]}""")
        val (tools, blocks) = acc.finalizeEvents()
        assertEquals(1, tools.size)
        assertEquals("set_timer", tools[0].name)
        assertEquals(15, tools[0].input.getInt("seconds"))
        assertEquals(2, blocks.length())
    }

    @Test
    fun wavEncoder_writesValidRiffHeader() {
        val pcm = ByteArray(320)
        val wav = WavAudioRecorder.encodeWav(pcm, 16_000, 1, 16)
        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun geminiLiveProtocol_parsesSetupAudioInterruptAndToolCalls() {
        val setup = GeminiLiveProtocol.buildSetupJson(
            model = "gemini-3.8-live",
            voiceName = "Puck",
            systemPrompt = "Be friendly",
            tools = ToolRegistry().toAnthropicToolsJson(),
        )
        assertEquals("models/gemini-3.8-live", setup.getJSONObject("setup").getString("model"))

        val events = GeminiLiveProtocol.parseServerMessage(
            """{"setupComplete":{},"serverContent":{"interrupted":true,"inputTranscription":{"text":"Hey Chevi"},"outputTranscription":{"text":"Hi!"},"modelTurn":{"parts":[{"inlineData":{"mimeType":"audio/pcm;rate=24000","data":"AQID"}}]},"turnComplete":true},"toolCall":{"functionCalls":[{"id":"c1","name":"set_timer","args":{"seconds":20}}]}}""",
        ) { b64 -> java.util.Base64.getDecoder().decode(b64) }

        assertTrue(events.any { it is LiveServerEvent.SetupComplete })
        assertTrue(events.any { it is LiveServerEvent.Interrupted })
        assertTrue(events.any { it is LiveServerEvent.TurnComplete })
        val audio = events.filterIsInstance<LiveServerEvent.AudioOut24k>().single()
        assertEquals(3, audio.pcmBytes.size)
        val tc = events.filterIsInstance<LiveServerEvent.ToolCall>().single()
        assertEquals("set_timer", tc.name)
        assertEquals(20, tc.args.getInt("seconds"))
    }
}
