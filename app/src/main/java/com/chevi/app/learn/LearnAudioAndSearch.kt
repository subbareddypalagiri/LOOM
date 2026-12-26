package com.chevi.app.learn

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SearchHit(
    val templateId: String,
    val courseTitle: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val subIndex: Int?,
    val title: String,
    val snippet: String,
    val estimatedMinutes: Int,
    val score: Int,
)

/**
 * Instant full-text search index across all 19 subjects, 251 chapters, and ~1,500 sub-chapters.
 * Pure Kotlin so it runs instantaneously on device and is directly unit-testable.
 */
object LearnSearchIndex {
    fun search(
        query: String,
        templates: List<MasterSyllabusTemplate> = MasterSyllabusCatalog.allTemplates(),
        maxResults: Int = 24,
    ): List<SearchHit> {
        val raw = query.trim().lowercase()
        if (raw.length < 2) return emptyList()
        val tokens = raw.split(Regex("\\s+")).filter { it.length >= 2 }.ifEmpty { listOf(raw) }
        val hits = mutableListOf<SearchHit>()

        for (tpl in templates) {
            val tplLow = tpl.displayTitle.lowercase()
            val tplScore = scoreMatch(tplLow, raw, tokens, baseBonus = 60)
            if (tplScore > 0) {
                hits += SearchHit(
                    templateId = tpl.id,
                    courseTitle = tpl.displayTitle,
                    chapterNumber = 1,
                    chapterTitle = tpl.chapters.firstOrNull()?.title.orEmpty(),
                    subIndex = null,
                    title = tpl.displayTitle,
                    snippet = "${tpl.chapters.size} chapters · Full course syllabus",
                    estimatedMinutes = 0,
                    score = tplScore,
                )
            }

            for (ch in tpl.chapters) {
                val chTitleLow = ch.title.lowercase()
                val chTopicsLow = ch.keyTopics.lowercase()
                val chScore = maxOf(
                    scoreMatch(chTitleLow, raw, tokens, baseBonus = 40),
                    scoreMatch(chTopicsLow, raw, tokens, baseBonus = 20),
                )
                if (chScore > 0) {
                    hits += SearchHit(
                        templateId = tpl.id,
                        courseTitle = tpl.displayTitle,
                        chapterNumber = ch.number,
                        chapterTitle = ch.title,
                        subIndex = null,
                        title = "Ch ${ch.number}: ${ch.title}",
                        snippet = ch.keyTopics,
                        estimatedMinutes = 0,
                        score = chScore,
                    )
                }

                val subs = MasterDeepLearnCatalog.buildSubModules(tpl.displayTitle, ch)
                for (sub in subs) {
                    val subTitleLow = sub.title.lowercase()
                    val subFocusLow = sub.focusAreas.lowercase()
                    val subScore = maxOf(
                        scoreMatch(subTitleLow, raw, tokens, baseBonus = 30),
                        scoreMatch(subFocusLow, raw, tokens, baseBonus = 15),
                    )
                    if (subScore > 0) {
                        val cleanTitle = sub.title.replace(Regex("^\\d+(?:\\.\\d+)?\\.?\\s*"), "").trim()
                        hits += SearchHit(
                            templateId = tpl.id,
                            courseTitle = tpl.displayTitle,
                            chapterNumber = ch.number,
                            chapterTitle = ch.title,
                            subIndex = sub.index,
                            title = "${ch.number}.${sub.index + 1} $cleanTitle",
                            snippet = sub.focusAreas,
                            estimatedMinutes = sub.estimatedMinutes,
                            score = subScore,
                        )
                    }
                }
            }
        }

        return hits
            .sortedWith(compareByDescending<SearchHit> { it.score }.thenBy { it.subIndex == null }.thenBy { it.chapterNumber })
            .take(maxResults)
    }

    private fun scoreMatch(haystack: String, fullQuery: String, tokens: List<String>, baseBonus: Int): Int {
        if (haystack.isBlank()) return 0
        if (haystack == fullQuery) return baseBonus + 100
        if (fullQuery in haystack) return baseBonus + 55
        val matched = tokens.count { it in haystack }
        if (matched == tokens.size && tokens.isNotEmpty()) return baseBonus + 28 + matched * 4
        if (matched >= 2) return baseBonus + matched * 6
        return 0
    }
}

data class AudioLectureState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val courseTitle: String = "",
    val chapterNumber: Int = 1,
    val chapterTitle: String = "",
    val subModuleIndex: Int = 0,
    val subModuleTitle: String = "",
    val totalSubModules: Int = 0,
    val speed: Float = 1.0f,
    val autoAdvance: Boolean = true,
    val statusText: String = "",
    val chunkIndex: Int = 0,
    val totalChunks: Int = 0,
)

/**
 * Hands-Free Audio Course Player for earbuds ("Podcast / Commute Teacher" mode).
 * Streams a chapter's sub-lessons (X.1 -> X.2 -> ... -> X.N) sequentially with
 * adjustable playback speed, pause/resume, skip, and doubt interrupt resume.
 */
class LearnAudioPlayer private constructor(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var queue: List<String> = emptyList()
    private var playlist: List<DeepLearnSubModule> = emptyList()
    private var playlistCourse = ""
    private var playlistChapter = 1
    private var playlistChapterTitle = ""
    private var preferredLang = "Telugu"
    private var currentSubPos = 0
    private var currentChunkPos = 0
    private var pendingStart = false
    private var onSubAdvanceCallback: ((Int) -> Unit)? = null

    private val _state = MutableStateFlow(AudioLectureState())
    val state: StateFlow<AudioLectureState> = _state.asStateFlow()

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (!_state.value.isPlaying || _state.value.isPaused) return
                        advanceChunkOrSub()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (!_state.value.isPlaying || _state.value.isPaused) return
                        advanceChunkOrSub()
                    }
                })
                if (pendingStart) {
                    pendingStart = false
                    speakCurrentChunk()
                }
            } else {
                CheviLogger.w("LearnAudioPlayer", "TTS init failed: $status")
            }
        }
    }

    fun startChapterLecture(
        courseTitle: String,
        chapterNumber: Int,
        chapterTitle: String,
        subModules: List<DeepLearnSubModule>,
        startSubIndex: Int,
        language: String,
        detailProvider: (Int) -> DeepLearnDetail?,
        onSubChanged: ((Int) -> Unit)? = null,
    ) {
        if (subModules.isEmpty()) return
        ensureTts()
        playlist = subModules
        playlistCourse = courseTitle
        playlistChapter = chapterNumber
        playlistChapterTitle = chapterTitle
        preferredLang = language
        onSubAdvanceCallback = onSubChanged
        detailProviderRef = detailProvider
        currentSubPos = startSubIndex.coerceIn(0, subModules.lastIndex)
        loadSubChunksAndPlay(currentSubPos)
    }

    private var detailProviderRef: ((Int) -> DeepLearnDetail?)? = null

    private fun loadSubChunksAndPlay(subPos: Int) {
        val sub = playlist.getOrNull(subPos) ?: return
        val detail = detailProviderRef?.invoke(sub.index)
        val text = buildLectureScript(playlistCourse, playlistChapter, playlistChapterTitle, sub, detail)
        queue = splitIntoChunks(text, maxChars = 320)
        currentChunkPos = 0
        onSubAdvanceCallback?.invoke(sub.index)
        _state.value = _state.value.copy(
            isPlaying = true,
            isPaused = false,
            courseTitle = playlistCourse,
            chapterNumber = playlistChapter,
            chapterTitle = playlistChapterTitle,
            subModuleIndex = sub.index,
            subModuleTitle = sub.title,
            totalSubModules = playlist.size,
            statusText = "Playing ${playlistChapter}.${sub.index + 1}",
            chunkIndex = 1,
            totalChunks = queue.size.coerceAtLeast(1),
        )
        if (ttsReady) {
            speakCurrentChunk()
        } else {
            pendingStart = true
        }
    }

    private fun speakCurrentChunk() {
        val chunk = queue.getOrNull(currentChunkPos) ?: return
        val engine = tts ?: return
        applyLanguage(engine, preferredLang, chunk)
        engine.setSpeechRate(_state.value.speed)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "loom_lec_${System.nanoTime()}")
        }
        engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, "loom_lec_${System.nanoTime()}")
    }

    private fun advanceChunkOrSub() {
        if (currentChunkPos + 1 < queue.size) {
            currentChunkPos++
            _state.value = _state.value.copy(
                chunkIndex = currentChunkPos + 1,
                totalChunks = queue.size,
            )
            speakCurrentChunk()
        } else if (_state.value.autoAdvance && currentSubPos + 1 < playlist.size) {
            currentSubPos++
            loadSubChunksAndPlay(currentSubPos)
        } else {
            stop(completedMsg = "Lecture finished ✓")
        }
    }

    fun togglePauseResume() {
        val s = _state.value
        if (!s.isPlaying) return
        if (s.isPaused) {
            _state.value = s.copy(isPaused = false, statusText = "Playing ${s.chapterNumber}.${s.subModuleIndex + 1}")
            speakCurrentChunk()
        } else {
            tts?.stop()
            _state.value = s.copy(isPaused = true, statusText = "Paused at ${s.chapterNumber}.${s.subModuleIndex + 1}")
        }
    }

    fun skipNextSub() {
        if (playlist.isEmpty()) return
        if (currentSubPos + 1 < playlist.size) {
            tts?.stop()
            currentSubPos++
            loadSubChunksAndPlay(currentSubPos)
        }
    }

    fun skipPrevSub() {
        if (playlist.isEmpty()) return
        if (currentSubPos > 0) {
            tts?.stop()
            currentSubPos--
            loadSubChunksAndPlay(currentSubPos)
        } else {
            tts?.stop()
            currentChunkPos = 0
            speakCurrentChunk()
        }
    }

    fun cycleSpeed(): Float {
        val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f)
        val curIdx = speeds.indexOfFirst { kotlin.math.abs(it - _state.value.speed) < 0.05f }
        val next = speeds[(curIdx + 1) % speeds.size]
        _state.value = _state.value.copy(speed = next)
        tts?.setSpeechRate(next)
        return next
    }

    fun stop(completedMsg: String = "") {
        pendingStart = false
        tts?.stop()
        _state.value = AudioLectureState(
            speed = _state.value.speed,
            autoAdvance = _state.value.autoAdvance,
            statusText = completedMsg,
        )
    }

    private fun applyLanguage(engine: TextToSpeech, langPref: String, sample: String) {
        val hasTelugu = sample.any { it in '\u0C00'..'\u0C7F' }
        val hasHindi = sample.any { it in '\u0900'..'\u097F' }
        val locale = when {
            hasTelugu || langPref.equals("Telugu", ignoreCase = true) -> Locale("te", "IN")
            hasHindi || langPref.equals("Hindi", ignoreCase = true) -> Locale("hi", "IN")
            else -> Locale("en", "IN")
        }
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale("en", "IN"))
        }
    }

    companion object {
        @Volatile
        private var instance: LearnAudioPlayer? = null

        fun get(context: Context): LearnAudioPlayer =
            instance ?: synchronized(this) {
                instance ?: LearnAudioPlayer(context).also { instance = it }
            }

        fun buildLectureScript(
            courseTitle: String,
            chapterNumber: Int,
            chapterTitle: String,
            sub: DeepLearnSubModule,
            detail: DeepLearnDetail?,
        ): String = buildString {
            append("$courseTitle, Chapter $chapterNumber, $chapterTitle. ")
            append("Sub-chapter ${chapterNumber}.${sub.index + 1}: ${sub.title}. ")
            if (detail != null) {
                if (detail.whyItMatters.isNotBlank()) append("Why this matters: ${detail.whyItMatters}. ")
                if (detail.fullExplanation.isNotBlank()) append("${detail.fullExplanation}. ")
                if (detail.rules.isNotEmpty()) {
                    append("Key rules: ")
                    detail.rules.forEach { append("${it.term}: ${it.detail}. ") }
                }
                if (detail.commonMistakes.isNotEmpty()) {
                    append("Common mistakes to avoid: ${detail.commonMistakes.joinToString(". ")}. ")
                }
            } else {
                append("Focus topics for this ${sub.estimatedMinutes} minute lesson: ${sub.focusAreas}. ")
            }
        }

        fun splitIntoChunks(text: String, maxChars: Int = 320): List<String> {
            val clean = text.replace(Regex("\\s+"), " ").trim()
            if (clean.isBlank()) return emptyList()
            val sentences = clean.split(Regex("(?<=[.!?।])\\s+"))
            val out = mutableListOf<String>()
            val buf = StringBuilder()
            for (s in sentences) {
                if (buf.isNotEmpty() && buf.length + s.length + 1 > maxChars) {
                    out += buf.toString().trim()
                    buf.clear()
                }
                if (buf.isNotEmpty()) buf.append(' ')
                buf.append(s)
            }
            if (buf.isNotEmpty()) out += buf.toString().trim()
            return out
        }
    }
}
