package com.chevi.app.speech

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.chevi.app.audio.AudioRouter
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Splits streaming LLM deltas into natural spoken sentences so TTS begins
 * speaking immediately after the first sentence without waiting for the full reply.
 */
class SentenceChunker {
    private val buf = StringBuilder()

    fun push(delta: String): List<String> {
        if (delta.isEmpty()) return emptyList()
        buf.append(delta)
        val ready = mutableListOf<String>()
        while (true) {
            val splitIdx = findSplitIndex(buf)
            if (splitIdx < 0) break
            val sentence = cleanForSpeech(buf.substring(0, splitIdx + 1))
            buf.delete(0, splitIdx + 1)
            if (sentence.isNotBlank()) ready.add(sentence)
        }
        return ready
    }

    fun flush(): String? {
        if (buf.isEmpty()) return null
        val rem = cleanForSpeech(buf.toString())
        buf.clear()
        return rem.takeIf { it.isNotBlank() }
    }

    private fun findSplitIndex(sb: StringBuilder): Int {
        for (i in 0 until sb.length) {
            val c = sb[i]
            if (c == '\n' || c == '!' || c == '?' || c == '।') return i
            if (c == '.') {
                // Avoid splitting numbers like "2.5" across chunk boundaries; split if followed by whitespace,
                // or at buffer end when preceded by a non-digit (e.g. "minutes.").
                val prev = if (i > 0) sb[i - 1] else ' '
                val atEndAfterWord = (i + 1 == sb.length) && !prev.isDigit()
                val followedBySpace = (i + 1 < sb.length) && sb[i + 1].isWhitespace()
                if (followedBySpace || atEndAfterWord) return i
            }
            if ((c == ',' || c == ';') && i >= 90) return i
        }
        return -1
    }

    companion object {
        fun cleanForSpeech(raw: String): String =
            raw.replace(Regex("[*_`#>]"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
    }
}

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
)

/**
 * Text-to-Speech manager supporting sentence-by-sentence streaming, per-sentence
 * language switching (Telugu / Hindi / English), user-selected voice/speed, and instant interruption.
 */
class SpeechOutput(
    context: Context,
    private val audioRouter: AudioRouter,
) {
    private val appContext = context.applicationContext
    private val settingsStore = SettingsStore.get(appContext)
    private val main = Handler(Looper.getMainLooper())
    private val idCounter = AtomicInteger(0)
    private val pendingUtterances = mutableSetOf<String>()
    private val preInitQueue = ArrayDeque<Triple<String, CheviLanguage, Boolean>>()

    @Volatile
    private var cachedVoices: List<Voice> = emptyList()

    @Volatile
    private var ready = false

    @Volatile
    private var onIdleCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            val engine = tts
            ready = (status == TextToSpeech.SUCCESS && engine != null)
            _isReady.value = ready
            if (ready && engine != null) {
                engine.setAudioAttributes(audioRouter.audioAttributesForTts())
                engine.setSpeechRate(settingsStore.current().ttsSpeechRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        finishUtterance(utteranceId)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        finishUtterance(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        CheviLogger.w("SpeechOutput", "TTS error code=$errorCode for $utteranceId")
                        finishUtterance(utteranceId)
                    }
                })
                cachedVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
                CheviLogger.i("SpeechOutput", "TTS initialized successfully (${cachedVoices.size} voices cached)")
                main.post {
                    while (preInitQueue.isNotEmpty()) {
                        val (queuedText, queuedLang, flush) = preInitQueue.removeFirst()
                        enqueueInternal(queuedText, queuedLang, flushQueue = flush)
                    }
                }
            } else {
                CheviLogger.e("SpeechOutput", "TTS initialization failed: status=$status")
                main.post {
                    preInitQueue.clear()
                    _isSpeaking.value = false
                    val cb = onIdleCallback
                    onIdleCallback = null
                    cb?.invoke()
                }
            }
        }
    }

    fun speakImmediate(text: String, language: CheviLanguage, onAllDone: (() -> Unit)? = null) {
        val cleaned = SentenceChunker.cleanForSpeech(text)
        if (cleaned.isBlank()) {
            onAllDone?.invoke()
            return
        }
        main.post {
            onIdleCallback = onAllDone
            synchronized(pendingUtterances) { pendingUtterances.clear() }
            enqueueInternal(cleaned, language, flushQueue = true)
        }
    }

    fun enqueueSentence(text: String, language: CheviLanguage, isFirstInTurn: Boolean) {
        val cleaned = SentenceChunker.cleanForSpeech(text)
        if (cleaned.isBlank()) return
        main.post {
            if (isFirstInTurn) {
                synchronized(pendingUtterances) { pendingUtterances.clear() }
            }
            enqueueInternal(cleaned, language, flushQueue = isFirstInTurn)
        }
    }

    fun setOnAllDone(callback: () -> Unit) {
        main.post {
            val emptyNow = synchronized(pendingUtterances) { pendingUtterances.isEmpty() }
            if (emptyNow && !_isSpeaking.value) {
                callback()
            } else {
                onIdleCallback = callback
            }
        }
    }

    fun stop() {
        main.post {
            onIdleCallback = null
            preInitQueue.clear()
            synchronized(pendingUtterances) { pendingUtterances.clear() }
            _isSpeaking.value = false
            if (ready) tts?.stop()
        }
    }

    fun checkLanguageAvailability(): Map<CheviLanguage, Boolean> {
        val engine = tts ?: return emptyMap()
        if (!ready) return emptyMap()
        return CheviLanguage.entries.associateWith { lang ->
            val res = engine.isLanguageAvailable(lang.ttsLocale)
            res >= TextToSpeech.LANG_AVAILABLE
        }
    }

    fun availableVoices(): List<TtsVoiceOption> {
        val engine = tts
        if (!ready || engine == null) return emptyList()
        val allowed = setOf("en", "te", "hi")
        val voices = cachedVoices.ifEmpty {
            runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList()).also { cachedVoices = it }
        }
        return voices
            .filter { v -> v.locale.language in allowed }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.locale.toLanguageTag() }
                    .thenBy { it.name },
            )
            .distinctBy { "${it.locale.toLanguageTag()}:${it.name}" }
            .take(12)
            .map { v ->
                val shortId = v.name.substringAfterLast("-x-").ifBlank { v.name }
                val loc = v.locale.toLanguageTag()
                val hdTag = if (v.quality >= Voice.QUALITY_HIGH) " HD" else ""
                TtsVoiceOption(
                    name = v.name,
                    label = "$loc$hdTag • $shortId",
                    localeTag = loc,
                )
            }
    }

    fun previewVoice(sampleText: String, language: CheviLanguage) {
        speakImmediate(sampleText, language)
    }

    fun shutdown() {
        main.post {
            onIdleCallback = null
            synchronized(pendingUtterances) { pendingUtterances.clear() }
            _isReady.value = false
            tts?.shutdown()
            tts = null
        }
    }

    private fun enqueueInternal(text: String, language: CheviLanguage, flushQueue: Boolean) {
        val engine = tts
        if (!ready || engine == null) {
            if (flushQueue) preInitQueue.clear()
            if (preInitQueue.size >= MAX_PRE_INIT_QUEUE) preInitQueue.removeFirst()
            preInitQueue.addLast(Triple(text, language, flushQueue))
            CheviLogger.i("SpeechOutput", "TTS warming up; queued utterance (${preInitQueue.size} pending)")
            return
        }
        applyLocaleAndVoice(engine, language.ttsLocale)
        val uttId = "chevi_${idCounter.incrementAndGet()}"
        synchronized(pendingUtterances) { pendingUtterances.add(uttId) }
        _isSpeaking.value = true
        val mode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val params = Bundle()
        val rc = runCatching { engine.speak(text, mode, params, uttId) }.getOrDefault(TextToSpeech.ERROR)
        if (rc == TextToSpeech.ERROR) {
            CheviLogger.w("SpeechOutput", "engine.speak returned ERROR for $uttId")
            finishUtterance(uttId)
        }
    }

    private fun applyLocaleAndVoice(engine: TextToSpeech, target: Locale) {
        val currentSettings = settingsStore.current()
        engine.setSpeechRate(currentSettings.ttsSpeechRate.coerceIn(0.75f, 1.5f))

        val voices = cachedVoices.ifEmpty {
            runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList()).also { cachedVoices = it }
        }
        val preferredName = currentSettings.ttsVoiceName
        if (preferredName.isNotBlank()) {
            val chosen = voices.firstOrNull { it.name == preferredName }
            if (chosen != null && chosen.locale.language == target.language) {
                engine.voice = chosen
                return
            }
        }

        val bestMatch = voices
            .filter { v -> v.locale.language == target.language }
            .maxWithOrNull(
                compareBy<Voice> { it.locale.country == "IN" }
                    .thenBy { it.quality }
                    .thenBy { !it.isNetworkConnectionRequired },
            )
        if (bestMatch != null) {
            engine.voice = bestMatch
            return
        }

        val avail = engine.isLanguageAvailable(target)
        if (avail >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = target
        } else {
            val fallback = Locale("en", "IN")
            val bestFallback = voices
                .filter { v -> v.locale.language == fallback.language }
                .maxWithOrNull(
                    compareBy<Voice> { it.locale.country == "IN" }
                        .thenBy { it.quality }
                        .thenBy { !it.isNetworkConnectionRequired },
                )
            if (bestFallback != null) {
                engine.voice = bestFallback
            } else if (engine.isLanguageAvailable(fallback) >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = fallback
            } else {
                engine.language = Locale.getDefault()
            }
        }
    }

    companion object {
        private const val MAX_PRE_INIT_QUEUE = 8
    }

    private fun finishUtterance(utteranceId: String?) {
        val allDone = synchronized(pendingUtterances) {
            if (utteranceId != null) pendingUtterances.remove(utteranceId)
            pendingUtterances.isEmpty()
        }
        if (allDone) {
            _isSpeaking.value = false
            val cb = onIdleCallback
            onIdleCallback = null
            cb?.let { main.post(it) }
        }
    }
}
