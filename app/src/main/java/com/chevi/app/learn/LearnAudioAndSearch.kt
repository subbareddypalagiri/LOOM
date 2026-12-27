package com.chevi.app.learn

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.chevi.app.audio.LiveAudioEngine
import com.chevi.app.brain.GeminiLiveClient
import com.chevi.app.brain.GeminiLlmClient
import com.chevi.app.brain.LiveServerEvent
import com.chevi.app.data.CheviSettings
import com.chevi.app.data.LlmProvider
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.util.Locale
import java.util.concurrent.Executors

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
    val isNeural: Boolean = false,
    val voiceName: String = "",
)

/**
 * Hands-Free Audio Course Player for earbuds ("Podcast / Commute Teacher" mode).
 * Streams a chapter's sub-lessons (X.1 -> X.2 -> ... -> X.N) sequentially using
 * Loom's crystal-clear Gemini Live 24kHz neural voice (Puck/Aoede/Kore/...) over a
 * single warm WebSocket session per lecture, falling back to Android TTS strictly
 * when offline or when no Gemini API key is configured.
 */
class LearnAudioPlayer private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val settingsStore = SettingsStore.get(appContext)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private var focusRequest: AudioFocusRequest? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playbackDispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(r, "LoomLectureAudio").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    private val liveClient = GeminiLiveClient()
    private val liveAudio = LiveAudioEngine()
    private var neuralJob: Job? = null

    @Volatile
    private var lectureGen: Long = 0L

    @Volatile
    private var socketReady: Boolean = false

    @Volatile
    private var socketVoiceKey: String = ""

    @Volatile
    private var usingNeuralMode: Boolean = false

    @Volatile
    private var setupWaiter: CompletableDeferred<Boolean>? = null

    @Volatile
    private var activeTurnDone: CompletableDeferred<Boolean>? = null

    @Volatile
    private var currentChunkGotAudio: Boolean = false

    @Volatile
    private var lastChunkAudioAtMs: Long = 0L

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
    private var detailProviderRef: ((Int) -> DeepLearnDetail?)? = null

    private val _state = MutableStateFlow(AudioLectureState())
    val state: StateFlow<AudioLectureState> = _state.asStateFlow()

    private fun requestLectureAudioFocus() {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                focusRequest = req
                audioManager?.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager?.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    private fun abandonLectureAudioFocus() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(null)
            }
        }
    }

    private fun loadDetailFromMemoryOrDisk(sub: DeepLearnSubModule): DeepLearnDetail? {
        detailProviderRef?.invoke(sub.index)?.let { return it }
        val fileName = LearnStore.buildDeepCacheFileName(playlistCourse, playlistChapter, sub.index, preferredLang)
        val file = java.io.File(java.io.File(appContext.filesDir, "learn_deep_cache"), fileName)
        if (!file.exists()) return null
        return runCatching {
            LearnAnythingParser.parseDeepLearnDetail(file.readText(), sub, playlistCourse, playlistChapterTitle)
        }.getOrNull()
    }

    fun retryCurrentLecture() {
        if (playlist.isEmpty()) return
        cancelActivePlayback(keepSocket = false)
        loadSubChunksAndPlay(currentSubPos.coerceIn(0, playlist.lastIndex), resetChunk = false)
    }

    private fun canUseNeural(settings: CheviSettings = settingsStore.current()): Boolean =
        settings.provider == LlmProvider.GEMINI_DIRECT && settings.debugApiKey.replace(Regex("\\s+"), "").isNotBlank()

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
                        if (!_state.value.isPlaying || _state.value.isPaused || usingNeuralMode) return
                        advanceChunkOrSubTts()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (!_state.value.isPlaying || _state.value.isPaused || usingNeuralMode) return
                        advanceChunkOrSubTts()
                    }
                })
                if (pendingStart && !usingNeuralMode) {
                    pendingStart = false
                    speakCurrentChunkTts()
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
        cancelActivePlayback(keepSocket = true)
        playlist = subModules
        playlistCourse = courseTitle
        playlistChapter = chapterNumber
        playlistChapterTitle = chapterTitle
        preferredLang = language
        onSubAdvanceCallback = onSubChanged
        detailProviderRef = detailProvider
        currentSubPos = startSubIndex.coerceIn(0, subModules.lastIndex)
        currentChunkPos = 0
        loadSubChunksAndPlay(currentSubPos, resetChunk = true)
    }

    private fun loadSubChunksAndPlay(subPos: Int, resetChunk: Boolean = true) {
        val sub = playlist.getOrNull(subPos) ?: return
        val detail = loadDetailFromMemoryOrDisk(sub)
        val settings = settingsStore.current()
        val neural = canUseNeural(settings)
        requestLectureAudioFocus()
        val text = buildLectureScript(playlistCourse, playlistChapter, playlistChapterTitle, sub, detail)
        val chunkLimit = if (neural) NEURAL_CHUNK_MAX_CHARS else FALLBACK_CHUNK_MAX_CHARS
        queue = splitIntoChunks(text, maxChars = chunkLimit)
        if (queue.isEmpty()) return
        if (resetChunk) {
            currentChunkPos = 0
        } else {
            currentChunkPos = currentChunkPos.coerceIn(0, queue.lastIndex)
        }
        onSubAdvanceCallback?.invoke(sub.index)

        if (neural) {
            usingNeuralMode = true
            val vName = settings.liveVoiceName.ifBlank { "Puck" }
            _state.value = _state.value.copy(
                isPlaying = true,
                isPaused = false,
                courseTitle = playlistCourse,
                chapterNumber = playlistChapter,
                chapterTitle = playlistChapterTitle,
                subModuleIndex = sub.index,
                subModuleTitle = sub.title,
                totalSubModules = playlist.size,
                statusText = "Connecting $vName · ${playlistChapter}.${sub.index + 1}",
                chunkIndex = currentChunkPos + 1,
                totalChunks = queue.size,
                isNeural = true,
                voiceName = vName,
            )
            startNeuralPlaybackLoop(settings)
        } else {
            startTtsFallbackAtCurrentPos(
                reasonLabel = if (settings.debugApiKey.isBlank()) "Offline TTS (No API key)" else "Offline TTS",
            )
        }
    }

    private fun startNeuralPlaybackLoop(settings: CheviSettings) {
        val myGen = ++lectureGen
        neuralJob?.cancel()
        neuralJob = scope.launch {
            val liveModel = resolveLiveModel(settings)
            if (myGen != lectureGen) return@launch
            if (liveModel.isNullOrBlank()) {
                CheviLogger.w("LearnAudioPlayer", "No Gemini Live model available; falling back to offline TTS")
                startTtsFallbackAtCurrentPos("Offline TTS (No Live model)")
                return@launch
            }

            val voiceName = settings.liveVoiceName.ifBlank { "Puck" }
            val desiredKey = "$liveModel|$voiceName|$preferredLang"
            var reconnectAttempted = false

            while (isActive && myGen == lectureGen) {
                val sub = playlist.getOrNull(currentSubPos) ?: break
                val chunk = queue.getOrNull(currentChunkPos)

                if (chunk == null) {
                    if (_state.value.autoAdvance && currentSubPos + 1 < playlist.size) {
                        currentSubPos++
                        val nextSub = playlist[currentSubPos]
                        val nextDetail = loadDetailFromMemoryOrDisk(nextSub)
                        val nextText = buildLectureScript(playlistCourse, playlistChapter, playlistChapterTitle, nextSub, nextDetail)
                        queue = splitIntoChunks(nextText, maxChars = NEURAL_CHUNK_MAX_CHARS)
                        currentChunkPos = 0
                        onSubAdvanceCallback?.invoke(nextSub.index)
                        continue
                    } else {
                        stop(completedMsg = "Lecture finished ✓")
                        break
                    }
                }

                if (!socketReady || socketVoiceKey != desiredKey) {
                    val connected = connectWarmSocket(myGen, settings.debugApiKey, liveModel, voiceName, desiredKey)
                    if (myGen != lectureGen) return@launch
                    if (!connected) {
                        CheviLogger.w("LearnAudioPlayer", "Gemini Live connect failed; switching lecture to offline TTS")
                        startTtsFallbackAtCurrentPos("Offline TTS (Fallback)")
                        return@launch
                    }
                }

                _state.value = _state.value.copy(
                    isPlaying = true,
                    isPaused = false,
                    courseTitle = playlistCourse,
                    chapterNumber = playlistChapter,
                    chapterTitle = playlistChapterTitle,
                    subModuleIndex = sub.index,
                    subModuleTitle = sub.title,
                    totalSubModules = playlist.size,
                    statusText = "Neural ($voiceName) · ${playlistChapter}.${sub.index + 1}",
                    chunkIndex = currentChunkPos + 1,
                    totalChunks = queue.size.coerceAtLeast(1),
                    isNeural = true,
                    voiceName = voiceName,
                )

                val turnDone = CompletableDeferred<Boolean>()
                activeTurnDone = turnDone
                currentChunkGotAudio = false
                lastChunkAudioAtMs = System.currentTimeMillis()
                val turnStartMs = lastChunkAudioAtMs

                val prompt = buildNarrationTurnPrompt(
                    chunk = chunk,
                    speed = _state.value.speed,
                    language = preferredLang,
                )
                liveClient.sendClientText(prompt)

                while (isActive && myGen == lectureGen && !turnDone.isCompleted) {
                    delay(400L)
                    val now = System.currentTimeMillis()
                    val idleMs = now - lastChunkAudioAtMs
                    val totalMs = now - turnStartMs
                    if ((!currentChunkGotAudio && idleMs >= 10_000L) ||
                        (currentChunkGotAudio && idleMs >= 7_500L) ||
                        totalMs >= 90_000L
                    ) {
                        CheviLogger.w(
                            "LearnAudioPlayer",
                            "Neural lecture chunk timed out (gotAudio=$currentChunkGotAudio, total=${totalMs}ms)",
                        )
                        turnDone.complete(currentChunkGotAudio)
                        break
                    }
                }

                if (myGen != lectureGen) return@launch
                val ok = if (turnDone.isCompleted && !turnDone.isCancelled) turnDone.await() else false
                if (activeTurnDone === turnDone) activeTurnDone = null

                if (ok) {
                    reconnectAttempted = false
                    withContext(playbackDispatcher) { }
                    delay(220L)
                    if (myGen != lectureGen) return@launch
                    currentChunkPos++
                } else if (!reconnectAttempted) {
                    reconnectAttempted = true
                    socketReady = false
                    liveClient.close()
                    CheviLogger.w("LearnAudioPlayer", "Retrying neural lecture chunk after reconnect")
                } else {
                    CheviLogger.w("LearnAudioPlayer", "Neural chunk retry failed; switching to offline TTS")
                    startTtsFallbackAtCurrentPos("Offline TTS (Fallback)")
                    return@launch
                }
            }
        }
    }

    private suspend fun connectWarmSocket(
        gen: Long,
        apiKey: String,
        model: String,
        voiceName: String,
        desiredKey: String,
    ): Boolean {
        socketReady = false
        socketVoiceKey = desiredKey
        liveClient.close()
        liveAudio.startPlayback(useVoiceCommAttributes = false)

        val setupDeferred = CompletableDeferred<Boolean>()
        setupWaiter = setupDeferred

        liveClient.connect(
            apiKey = apiKey,
            model = model,
            voiceName = voiceName,
            systemPrompt = buildTeacherNarratorPrompt(preferredLang),
            tools = JSONArray(),
        ) { ev ->
            if (gen != lectureGen) return@connect
            when (ev) {
                is LiveServerEvent.SetupComplete -> {
                    socketReady = true
                    setupDeferred.complete(true)
                    CheviLogger.i("LearnAudioPlayer", "Warm Gemini Live lecture connected ($model, voice=$voiceName)")
                }
                is LiveServerEvent.AudioOut24k -> {
                    currentChunkGotAudio = true
                    lastChunkAudioAtMs = System.currentTimeMillis()
                    val pcm = ev.pcmBytes
                    scope.launch(playbackDispatcher) {
                        if (gen == lectureGen) {
                            liveAudio.writePlaybackPcm(pcm)
                        }
                    }
                }
                is LiveServerEvent.TurnComplete -> {
                    activeTurnDone?.complete(currentChunkGotAudio)
                }
                is LiveServerEvent.ClosedOrError -> {
                    socketReady = false
                    setupDeferred.complete(false)
                    activeTurnDone?.complete(currentChunkGotAudio)
                    if (ev.isError) {
                        CheviLogger.w("LearnAudioPlayer", "Lecture socket closed: ${ev.reason}")
                    }
                }
                else -> {}
            }
        }

        val ready = withTimeoutOrNull(10_000L) { setupDeferred.await() } ?: false
        if (setupWaiter === setupDeferred) setupWaiter = null
        return ready && socketReady
    }

    private suspend fun resolveLiveModel(settings: CheviSettings): String? {
        val saved = settings.liveModelName.trim()
        if (saved.isNotBlank()) return saved
        return when (val check = GeminiLlmClient.fetchAvailableModels(settings.debugApiKey)) {
            is GeminiLlmClient.ModelCheckResult.Connected -> {
                val picked = check.liveModels.firstOrNull()?.takeIf { it.isNotBlank() }
                if (picked != null) {
                    settingsStore.update { it.copy(liveModelName = picked) }
                }
                picked
            }
            is GeminiLlmClient.ModelCheckResult.Failed -> {
                CheviLogger.w("LearnAudioPlayer", "Model resolve failed: ${check.reason}")
                null
            }
        }
    }

    private fun startTtsFallbackAtCurrentPos(reasonLabel: String) {
        usingNeuralMode = false
        socketReady = false
        liveClient.close()
        liveAudio.stopPlayback()
        ensureTts()

        val sub = playlist.getOrNull(currentSubPos) ?: return
        val detail = detailProviderRef?.invoke(sub.index)
        val fullText = buildLectureScript(playlistCourse, playlistChapter, playlistChapterTitle, sub, detail)
        if (queue.isEmpty() || queue.any { it.length > FALLBACK_CHUNK_MAX_CHARS + 60 }) {
            queue = splitIntoChunks(fullText, maxChars = FALLBACK_CHUNK_MAX_CHARS)
            currentChunkPos = currentChunkPos.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
        }
        _state.value = _state.value.copy(
            isPlaying = true,
            isPaused = false,
            courseTitle = playlistCourse,
            chapterNumber = playlistChapter,
            chapterTitle = playlistChapterTitle,
            subModuleIndex = sub.index,
            subModuleTitle = sub.title,
            totalSubModules = playlist.size,
            statusText = "$reasonLabel · ${playlistChapter}.${sub.index + 1}",
            chunkIndex = (currentChunkPos + 1).coerceAtLeast(1),
            totalChunks = queue.size.coerceAtLeast(1),
            isNeural = false,
            voiceName = "Offline TTS",
        )
        if (ttsReady) {
            speakCurrentChunkTts()
        } else {
            pendingStart = true
        }
    }

    private fun speakCurrentChunkTts() {
        val chunk = queue.getOrNull(currentChunkPos) ?: return
        val engine = tts ?: return
        applyLanguage(engine, preferredLang, chunk)
        engine.setSpeechRate(_state.value.speed)
        val uid = "loom_lec_${System.nanoTime()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uid)
        }
        engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, uid)
    }

    private fun advanceChunkOrSubTts() {
        if (currentChunkPos + 1 < queue.size) {
            currentChunkPos++
            _state.value = _state.value.copy(
                chunkIndex = currentChunkPos + 1,
                totalChunks = queue.size,
            )
            speakCurrentChunkTts()
        } else if (_state.value.autoAdvance && currentSubPos + 1 < playlist.size) {
            currentSubPos++
            loadSubChunksAndPlay(currentSubPos, resetChunk = true)
        } else {
            stop(completedMsg = "Lecture finished ✓")
        }
    }

    fun togglePauseResume() {
        val s = _state.value
        if (!s.isPlaying) return
        if (s.isPaused) {
            val settings = settingsStore.current()
            requestLectureAudioFocus()
            if (usingNeuralMode && canUseNeural(settings)) {
                _state.value = s.copy(
                    isPaused = false,
                    statusText = "Neural (${settings.liveVoiceName.ifBlank { "Puck" }}) · ${s.chapterNumber}.${s.subModuleIndex + 1}",
                    isNeural = true,
                )
                startNeuralPlaybackLoop(settings)
            } else {
                _state.value = s.copy(
                    isPaused = false,
                    statusText = "Offline TTS · ${s.chapterNumber}.${s.subModuleIndex + 1}",
                    isNeural = false,
                )
                speakCurrentChunkTts()
            }
        } else {
            cancelActivePlayback(keepSocket = true)
            abandonLectureAudioFocus()
            _state.value = s.copy(
                isPaused = true,
                statusText = "Paused at ${s.chapterNumber}.${s.subModuleIndex + 1}",
            )
        }
    }

    fun skipNextSub() {
        if (playlist.isEmpty()) return
        if (currentSubPos + 1 < playlist.size) {
            cancelActivePlayback(keepSocket = true)
            currentSubPos++
            loadSubChunksAndPlay(currentSubPos, resetChunk = true)
        }
    }

    fun skipPrevSub() {
        if (playlist.isEmpty()) return
        cancelActivePlayback(keepSocket = true)
        if (currentSubPos > 0) {
            currentSubPos--
            loadSubChunksAndPlay(currentSubPos, resetChunk = true)
        } else {
            loadSubChunksAndPlay(0, resetChunk = true)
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
        cancelActivePlayback(keepSocket = false)
        abandonLectureAudioFocus()
        _state.value = AudioLectureState(
            speed = _state.value.speed,
            autoAdvance = _state.value.autoAdvance,
            statusText = completedMsg,
        )
    }

    private fun cancelActivePlayback(keepSocket: Boolean) {
        lectureGen++
        neuralJob?.cancel()
        neuralJob = null
        setupWaiter?.cancel()
        setupWaiter = null
        activeTurnDone?.cancel()
        activeTurnDone = null
        tts?.stop()
        if (keepSocket) {
            liveAudio.flushPlayback()
        } else {
            socketReady = false
            socketVoiceKey = ""
            liveClient.close()
            liveAudio.stopPlayback()
        }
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
        const val NEURAL_CHUNK_MAX_CHARS = 580
        const val FALLBACK_CHUNK_MAX_CHARS = 320

        @Volatile
        private var instance: LearnAudioPlayer? = null

        fun get(context: Context): LearnAudioPlayer =
            instance ?: synchronized(this) {
                instance ?: LearnAudioPlayer(context).also { instance = it }
            }

        fun pacingInstructionForSpeed(speed: Float): String = when {
            speed <= 0.9f -> "Speak slowly and deliberately with clear pauses so a beginner absorbs every detail."
            speed <= 1.1f -> "Speak at a calm, warm, natural professor pace."
            speed <= 1.35f -> "Speak at a slightly brisk, energetic, crystal-clear revision pace."
            else -> "Speak at a crisp, fast review pace while keeping every word clear."
        }

        fun buildTeacherNarratorPrompt(language: String): String {
            val lang = language.ifBlank { "English" }
            return "You are Loom, a warm, crystal-clear human-sounding professor teaching inside the student's earbuds. " +
                "Deliver ONLY the provided lesson passage naturally in $lang while keeping code keywords, class names, and technical terms in crisp English. " +
                "Follow the requested pacing. Never add extra greetings, meta-commentary, or skip details."
        }

        fun buildNarrationTurnPrompt(chunk: String, speed: Float, language: String): String {
            val lang = language.ifBlank { "English" }
            val pacing = pacingInstructionForSpeed(speed)
            return "$pacing Teach this passage naturally in $lang (keep technical terms in crisp English), without adding greetings or extra questions:\n\n$chunk"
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
