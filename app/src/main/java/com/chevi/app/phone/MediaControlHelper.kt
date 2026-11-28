package com.chevi.app.phone

import android.Manifest
import android.app.SearchManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class YouTubeSearchHit(
    val videoId: String,
    val title: String,
)

/**
 * Adaptive hands-free music controller:
 * - Never pushes users toward paid subscriptions; adapts to free & installed music apps.
 * - Uses Gemini Google Search grounding (or YouTube Data API v3 when enabled) to resolve exact song IDs
 *   and launch direct watch/track URIs (`music.youtube.com/watch?v=...` / `spotify:track:...:play`)
 *   instead of dumping the user into a manual Search box.
 * - Controls whatever app is actively playing for pause/next/prev/now_playing.
 */
object MediaControlHelper {
    const val PKG_SPOTIFY = "com.spotify.music"
    const val PKG_YT_MUSIC = "com.google.android.apps.youtube.music"
    const val PKG_JIOSAAVN = "com.jio.media.jiobeats"
    const val PKG_AMAZON = "com.amazon.mp3"
    const val PKG_GAANA = "com.gaana"
    const val PKG_WYNK = "tv.accedo.airtel.wynk"

    private val main = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newCachedThreadPool()
    @Volatile
    private var ytDataApiUnavailable = false
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4000, TimeUnit.MILLISECONDS)
        .readTimeout(5000, TimeUnit.MILLISECONDS)
        .build()
    private val noRedirectClient = httpClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val ytRegex = Regex("""(?:music\.youtube\.com/watch\?[^"\s]*v=|youtube\.com/watch\?[^"\s]*v=|youtu\.be/|youtube\.com/shorts/)([A-Za-z0-9_-]{11})""")
    private val ytVideoRendererRegex = Regex(""""videoRenderer"\s*:\s*\{\s*"videoId"\s*:\s*"([A-Za-z0-9_-]{11})"""")
    private val ytAnyVideoIdRegex = Regex(""""videoId"\s*:\s*"([A-Za-z0-9_-]{11})"""")
    private val spotifyRegex = Regex("""(?:open\.spotify\.com/(?:intl-[a-z-]+/)?track/|spotify:track:)([A-Za-z0-9]{22})""")

    fun playSearch(
        context: Context,
        query: String,
        app: String,
        launchActivity: (Intent, String) -> String,
    ): String {
        val settings = SettingsStore.get(context).current()
        val apiKey = settings.debugApiKey.trim()
        val installedPkgs = listOf(PKG_YT_MUSIC, PKG_JIOSAAVN, PKG_AMAZON, PKG_GAANA, PKG_WYNK, PKG_SPOTIFY)
            .filterTo(linkedSetOf()) { isInstalled(context, it) }

        val activePlayingPkg = findController(context, null)
            ?.takeIf { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?.packageName

        val choice = resolveMusicTarget(
            requestedApp = app,
            preferredApp = settings.preferredMusicApp,
            installedPackages = installedPkgs,
            activePlayingPkg = activePlayingPkg,
        )

        CheviLogger.i(
            "MediaControl",
            "playSearch('$query') req='$app' -> target='$choice' key=${apiKey.isNotBlank()}",
        )

        if (choice == "local") {
            val localPlayed = tryPlayLocalAudio(context, query, launchActivity)
            if (localPlayed != null) return localPlayed
            return "Could not find '$query' in local phone audio (or audio permission is not enabled)."
        }

        val targetPkg = choice.takeIf { it.contains('.') }

        // 1) Direct watch link for YouTube Music (opens straight into playback view, no search screen!)
        if (targetPkg == PKG_YT_MUSIC) {
            val ytHit = resolveYouTubeTrack(query, apiKey, settings.modelName)
            if (ytHit != null) {
                val watchIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://music.youtube.com/watch?v=${ytHit.videoId}"),
                ).setPackage(PKG_YT_MUSIC)
                val launchStatus = launchActivity(watchIntent, "Play ${ytHit.title}")
                schedulePlaybackNudge(context, PKG_YT_MUSIC, query, sendPlayFromSearch = false)
                CheviLogger.i("MediaControl", "Launched direct YT Music watch videoId=${ytHit.videoId}")
                return "Playing ${ytHit.title} on YouTube Music ($launchStatus)."
            }
        }

        // 2) Direct track URI for Spotify (opens exact track instead of search box)
        if (targetPkg == PKG_SPOTIFY && apiKey.isNotBlank()) {
            val trackId = resolveSpotifyTrackId(query, apiKey, settings.modelName)
            if (trackId != null) {
                val trackIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("spotify:track:$trackId:play"),
                ).setPackage(PKG_SPOTIFY)
                val launchStatus = launchActivity(trackIntent, "Play $query on Spotify")
                schedulePlaybackNudge(context, PKG_SPOTIFY, query, sendPlayFromSearch = false)
                CheviLogger.i("MediaControl", "Launched direct Spotify trackId=$trackId")
                return if (PKG_YT_MUSIC in installedPkgs) {
                    "Opened track '$query' in Spotify ($launchStatus). Note: Spotify Free may pause or shuffle; ask me to play on YouTube Music for instant hands-free playback."
                } else {
                    "Opened track '$query' in Spotify ($launchStatus)."
                }
            }
        }

        // 3) Fallback: standard Android audio-focused play-from-search + MediaSession nudge.
        val audioExtras = Bundle().apply {
            putString(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_CONTENT_TYPE)
            putString(MediaStore.EXTRA_MEDIA_TITLE, query)
            putString(SearchManager.QUERY, query)
        }

        val searchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtras(audioExtras)
            if (targetPkg != null) setPackage(targetPkg)
        }
        val launched = if (targetPkg != null && searchIntent.resolveActivity(context.packageManager) == null) {
            val fallbackUri = when (targetPkg) {
                PKG_SPOTIFY -> Uri.parse("spotify:search:${Uri.encode(query)}")
                PKG_YT_MUSIC -> Uri.parse("https://music.youtube.com/search?q=${Uri.encode(query)}")
                else -> Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            }
            launchActivity(Intent(Intent.ACTION_VIEW, fallbackUri).setPackage(targetPkg), "Open ${friendlyAppName(targetPkg)}")
        } else {
            launchActivity(searchIntent, "Play $query")
        }

        if (targetPkg != null) {
            schedulePlaybackNudge(context, targetPkg, query, sendPlayFromSearch = targetPkg == PKG_YT_MUSIC)
        }

        val notifTip = if (!NotificationCache.isListenerEnabled(context)) {
            " Enable Notification Access in Diagnostics so pause, next, and track info work hands-free."
        } else {
            ""
        }

        return when {
            targetPkg == PKG_SPOTIFY && PKG_YT_MUSIC in installedPkgs ->
                "$launched in Spotify. If Spotify Free stops on the search list, ask me to play it on YouTube Music instead.$notifTip"
            targetPkg != null ->
                "$launched in ${friendlyAppName(targetPkg)}.$notifTip"
            else ->
                "$launched.$notifTip"
        }
    }

    fun control(context: Context, action: String): String {
        val norm = action.trim().lowercase()
        val am = context.getSystemService(AudioManager::class.java)
        when (norm) {
            "volume_up" -> {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
                return "Volume raised"
            }
            "volume_down" -> {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
                return "Volume lowered"
            }
        }

        val controller = findController(context, null)
        if (controller != null) {
            val tc = controller.transportControls
            return when (norm) {
                "now_playing", "status" -> {
                    val title = controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                    val artist = controller.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
                    if (title.isBlank()) {
                        "Nothing is playing right now."
                    } else {
                        "Playing $title${if (artist.isNotBlank()) " by $artist" else ""} on ${friendlyAppName(controller.packageName)}."
                    }
                }
                "play" -> { tc.play(); "Playing" }
                "pause" -> { tc.pause(); "Paused" }
                "stop" -> { tc.stop(); "Stopped" }
                "next" -> { tc.skipToNext(); "Skipped to next track" }
                "previous" -> { tc.skipToPrevious(); "Playing previous track" }
                else -> {
                    val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                    if (isPlaying) { tc.pause(); "Paused" } else { tc.play(); "Resumed" }
                }
            }
        }

        return when (norm) {
            "now_playing", "status" -> "Enable Notification Access in Loom Settings to read track details."
            "next" -> { dispatchKey(am, KeyEvent.KEYCODE_MEDIA_NEXT); "Next track" }
            "previous" -> { dispatchKey(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS); "Previous track" }
            "play" -> { dispatchKey(am, KeyEvent.KEYCODE_MEDIA_PLAY); "Play" }
            "pause" -> { dispatchKey(am, KeyEvent.KEYCODE_MEDIA_PAUSE); "Pause" }
            else -> { dispatchKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); "Toggled play/pause" }
        }
    }

    /**
     * Resolves which player package (or "local") should handle a voice search query.
     * In "auto" mode, adapts seamlessly to free & installed players (prefers direct-play friendly YouTube Music
     * unless user explicitly requested Spotify or chose a default player in Settings).
     */
    fun resolveMusicTarget(
        requestedApp: String,
        preferredApp: String,
        installedPackages: Set<String>,
        activePlayingPkg: String?,
    ): String {
        val explicit = requestedApp.trim().lowercase()
        val chosen = if (explicit.isNotBlank() && explicit != "auto") explicit else preferredApp.trim().lowercase()

        return when (chosen) {
            "youtube_music", "yt_music", "youtube" ->
                if (PKG_YT_MUSIC in installedPackages) PKG_YT_MUSIC else firstInstalledOrAuto(installedPackages)
            "spotify" ->
                if (PKG_SPOTIFY in installedPackages) PKG_SPOTIFY else firstInstalledOrAuto(installedPackages)
            "jiosaavn", "saavn" ->
                if (PKG_JIOSAAVN in installedPackages) PKG_JIOSAAVN else firstInstalledOrAuto(installedPackages)
            "amazon", "amazon_music" ->
                if (PKG_AMAZON in installedPackages) PKG_AMAZON else firstInstalledOrAuto(installedPackages)
            "local", "offline" -> "local"
            else -> {
                when {
                    activePlayingPkg == PKG_YT_MUSIC && PKG_YT_MUSIC in installedPackages -> PKG_YT_MUSIC
                    activePlayingPkg == PKG_JIOSAAVN && PKG_JIOSAAVN in installedPackages -> PKG_JIOSAAVN
                    PKG_YT_MUSIC in installedPackages -> PKG_YT_MUSIC
                    PKG_JIOSAAVN in installedPackages -> PKG_JIOSAAVN
                    PKG_AMAZON in installedPackages -> PKG_AMAZON
                    PKG_SPOTIFY in installedPackages -> PKG_SPOTIFY
                    PKG_GAANA in installedPackages -> PKG_GAANA
                    PKG_WYNK in installedPackages -> PKG_WYNK
                    else -> "auto"
                }
            }
        }
    }

    private fun firstInstalledOrAuto(installedPackages: Set<String>): String = when {
        PKG_YT_MUSIC in installedPackages -> PKG_YT_MUSIC
        PKG_JIOSAAVN in installedPackages -> PKG_JIOSAAVN
        PKG_SPOTIFY in installedPackages -> PKG_SPOTIFY
        PKG_AMAZON in installedPackages -> PKG_AMAZON
        else -> "auto"
    }

    fun extractYouTubeVideoId(textOrUrl: String): String? =
        ytRegex.find(textOrUrl)?.groupValues?.getOrNull(1)

    fun extractSpotifyTrackId(textOrUrl: String): String? =
        spotifyRegex.find(textOrUrl)?.groupValues?.getOrNull(1)

    fun parseYouTubeSearchResult(jsonText: String): YouTubeSearchHit? {
        return try {
            val items = JSONObject(jsonText).optJSONArray("items") ?: return null
            if (items.length() == 0) return null
            val first = items.getJSONObject(0)
            val id = first.optJSONObject("id")?.optString("videoId").orEmpty().trim()
            if (id.isBlank()) return null
            val title = first.optJSONObject("snippet")?.optString("title").orEmpty().trim().ifBlank { "track" }
            YouTubeSearchHit(videoId = id, title = title)
        } catch (_: Exception) {
            null
        }
    }

    fun parseGeminiGroundedTrackId(
        responseJson: String,
        isSpotify: Boolean,
        resolveRedirect: (String) -> String? = { null },
    ): String? {
        return try {
            val root = JSONObject(responseJson)
            val cand = root.optJSONArray("candidates")?.optJSONObject(0) ?: return null
            val extractor: (String) -> String? = if (isSpotify) ::extractSpotifyTrackId else ::extractYouTubeVideoId

            val parts = cand.optJSONObject("content")?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val txt = parts.optJSONObject(i)?.optString("text").orEmpty()
                    extractor(txt)?.let { return it }
                }
            }

            val chunks = cand.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val web = chunks.optJSONObject(i)?.optJSONObject("web") ?: continue
                    val uri = web.optString("uri")
                    extractor(uri)?.let { return it }
                    val resolved = if (uri.startsWith("http")) resolveRedirect(uri) else null
                    if (resolved != null) {
                        extractor(resolved)?.let { return it }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun extractVideoIdFromSearchHtml(html: String): String? =
        ytVideoRendererRegex.find(html)?.groupValues?.getOrNull(1)
            ?: ytAnyVideoIdRegex.find(html)?.groupValues?.getOrNull(1)

    private fun resolveYouTubeTrack(query: String, apiKey: String, configuredModel: String): YouTubeSearchHit? {
        return runWithShortTimeout {
            if (apiKey.isNotBlank()) {
                fetchYouTubeDataApi(query, apiKey)?.let { return@runWithShortTimeout it }
            }
            fetchYouTubeWebSearch(query)?.let { return@runWithShortTimeout it }
            if (apiKey.isNotBlank()) {
                val prompt = "Find the official YouTube watch URL (https://www.youtube.com/watch?v=...) for the song \"$query\". Reply with only the URL."
                val json = callGeminiGroundedSearch(prompt, apiKey, configuredModel)
                val vid = json?.let { parseGeminiGroundedTrackId(it, isSpotify = false, resolveRedirect = ::peekRedirectLocation) }
                if (vid != null) return@runWithShortTimeout YouTubeSearchHit(vid, query)
            }
            null
        }
    }

    private fun fetchYouTubeWebSearch(query: String): YouTubeSearchHit? {
        return try {
            val encoded = URLEncoder.encode("$query song", "UTF-8")
            val url = "https://www.youtube.com/results?search_query=$encoded"
            val req = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                )
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    CheviLogger.w("MediaControl", "YouTube web search HTTP ${resp.code}")
                    return null
                }
                val body = resp.body?.string().orEmpty()
                val vid = extractVideoIdFromSearchHtml(body) ?: return null
                CheviLogger.i("MediaControl", "Resolved '$query' -> videoId=$vid via web search")
                YouTubeSearchHit(videoId = vid, title = query)
            }
        } catch (e: Exception) {
            CheviLogger.w("MediaControl", "YouTube web search error", e)
            null
        }
    }

    private fun resolveSpotifyTrackId(query: String, apiKey: String, configuredModel: String): String? {
        return runWithShortTimeout {
            val prompt = "Find the official Spotify track URL (https://open.spotify.com/track/...) for the song \"$query\". Reply with only the URL."
            val json = callGeminiGroundedSearch(prompt, apiKey, configuredModel) ?: return@runWithShortTimeout null
            parseGeminiGroundedTrackId(json, isSpotify = true, resolveRedirect = ::peekRedirectLocation)
        }
    }

    private fun <T> runWithShortTimeout(block: () -> T?): T? {
        return try {
            CompletableFuture.supplyAsync({ block() }, ioExecutor)
                .get(5500, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            CheviLogger.w("MediaControl", "Track resolver timed out or failed", e)
            null
        }
    }

    private fun fetchYouTubeDataApi(query: String, apiKey: String): YouTubeSearchHit? {
        if (ytDataApiUnavailable) return null
        return try {
            val encoded = URLEncoder.encode("$query song", "UTF-8")
            val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoCategoryId=10&maxResults=1&q=$encoded&key=${URLEncoder.encode(apiKey, "UTF-8")}"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    if (resp.code == 401 || resp.code == 403) {
                        ytDataApiUnavailable = true
                    }
                    CheviLogger.i("MediaControl", "YouTube Data API HTTP ${resp.code}; switching to fast web lookup")
                    null
                } else {
                    parseYouTubeSearchResult(body)
                }
            }
        } catch (e: Exception) {
            CheviLogger.w("MediaControl", "YouTube Data API check failed", e)
            null
        }
    }

    private fun callGeminiGroundedSearch(prompt: String, apiKey: String, configuredModel: String): String? {
        val candidates = listOf(
            configuredModel.trim(),
            "gemini-3.8-flash",
            "gemini-3.5-flash",
            "gemini-2.5-flash",
        ).filter {
            it.startsWith("gemini") && !it.contains("live", ignoreCase = true) && !it.contains("audio", ignoreCase = true)
        }.distinct()

        for (model in candidates) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${URLEncoder.encode(apiKey, "UTF-8")}"
            val payload = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                    ),
                )
                .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                .put("generationConfig", JSONObject().put("temperature", 0.0))

            try {
                val req = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        return body
                    }
                    CheviLogger.w("MediaControl", "Gemini grounding ($model) HTTP ${resp.code}")
                }
            } catch (e: Exception) {
                CheviLogger.w("MediaControl", "Gemini grounding error ($model)", e)
            }
        }
        return null
    }

    private fun peekRedirectLocation(url: String): String? {
        return try {
            val req = Request.Builder().url(url).head().build()
            noRedirectClient.newCall(req).execute().use { resp ->
                resp.header("Location")
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun schedulePlaybackNudge(
        context: Context,
        targetPkg: String,
        query: String,
        sendPlayFromSearch: Boolean,
    ) {
        main.postDelayed(
            {
                val ctrl = findController(context, targetPkg)
                if (ctrl != null && sendPlayFromSearch) {
                    runCatching {
                        val b = Bundle().apply {
                            putString(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_CONTENT_TYPE)
                            putString(MediaStore.EXTRA_MEDIA_TITLE, query)
                        }
                        ctrl.transportControls.playFromSearch(query, b)
                        CheviLogger.i("MediaControl", "Sent delayed playFromSearch to $targetPkg")
                    }
                }
                schedulePlayIfPaused(context, targetPkg)
            },
            1500L,
        )
    }

    private fun schedulePlayIfPaused(context: Context, targetPkg: String) {
        main.postDelayed(
            {
                val c = findController(context, targetPkg)
                if (c != null && c.playbackState?.state != PlaybackState.STATE_PLAYING) {
                    runCatching {
                        c.transportControls.play()
                        CheviLogger.i("MediaControl", "Sent play() nudge to $targetPkg")
                    }
                }
            },
            900L,
        )
    }

    private fun tryPlayLocalAudio(
        context: Context,
        query: String,
        launchActivity: (Intent, String) -> String,
    ): String? {
        val perm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            @Suppress("DEPRECATION")
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
        )
        val pattern = "%${query.trim()}%"
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND (${MediaStore.Audio.Media.TITLE} LIKE ? OR ${MediaStore.Audio.Media.ARTIST} LIKE ?)",
            arrayOf(pattern, pattern),
            "${MediaStore.Audio.Media.DATE_ADDED} DESC",
        ) ?: return null

        var foundUri: Uri? = null
        var foundTitle = query
        cursor.use {
            if (it.moveToFirst()) {
                val id = it.getLong(0)
                foundTitle = it.getString(1).orEmpty().ifBlank { query }
                foundUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            }
        }
        val uri = foundUri ?: return null
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "audio/*")
        return launchActivity(intent, "Play $foundTitle")
    }

    private fun isInstalled(context: Context, pkg: String): Boolean =
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    private fun findController(context: Context, preferredPkg: String?): MediaController? {
        if (!NotificationCache.isListenerEnabled(context)) return null
        return try {
            val msm = context.getSystemService(MediaSessionManager::class.java) ?: return null
            val comp = ComponentName(context, CheviNotificationListener::class.java)
            val sessions = msm.getActiveSessions(comp)
            if (preferredPkg != null) {
                sessions.firstOrNull { it.packageName == preferredPkg }
            } else {
                sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                    ?: sessions.firstOrNull {
                        it.packageName in setOf(PKG_YT_MUSIC, PKG_SPOTIFY, PKG_JIOSAAVN, PKG_AMAZON)
                    }
                    ?: sessions.firstOrNull()
            }
        } catch (e: Exception) {
            CheviLogger.w("MediaControl", "getActiveSessions failed", e)
            null
        }
    }

    private fun dispatchKey(am: AudioManager, code: Int) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun friendlyAppName(pkg: String): String = when (pkg) {
        PKG_SPOTIFY -> "Spotify"
        PKG_YT_MUSIC -> "YouTube Music"
        PKG_JIOSAAVN -> "JioSaavn"
        PKG_AMAZON -> "Amazon Music"
        PKG_GAANA -> "Gaana"
        PKG_WYNK -> "Wynk Music"
        else -> pkg.substringAfterLast(".")
    }
}
