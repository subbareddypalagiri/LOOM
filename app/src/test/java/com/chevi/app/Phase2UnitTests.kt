package com.chevi.app

import com.chevi.app.phone.CapturedNotification
import com.chevi.app.phone.MediaControlHelper
import com.chevi.app.phone.NotificationCache
import com.chevi.app.tools.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2UnitTests {

    @Test
    fun toolRegistry_containsAllPhase2ToolsAndConfirmationFlags() {
        val registry = ToolRegistry()
        val names = registry.allTools().map { it.name }.toSet()
        val expected = setOf(
            "set_alarm", "set_timer", "call_contact", "play_music", "media_control", "open_maps",
            "answer_call", "reject_call", "read_notifications", "reply_notification",
            "send_whatsapp", "send_sms", "set_reminder", "list_reminders", "add_calendar_event",
            "toggle_flashlight", "device_settings_toggle", "get_device_status",
            "run_routine", "save_routine", "save_note", "search_notes",
        )
        assertTrue(names.containsAll(expected))
        assertEquals(true, registry.get("call_contact")?.needsConfirmation)
        assertEquals(true, registry.get("send_whatsapp")?.needsConfirmation)
        assertEquals(true, registry.get("send_sms")?.needsConfirmation)
        assertEquals(true, registry.get("reply_notification")?.needsConfirmation)
        assertEquals(false, registry.get("toggle_flashlight")?.needsConfirmation)
        assertEquals(false, registry.get("run_routine")?.needsConfirmation)
    }

    @Test
    fun notificationCache_filtersByAppAndRecordsCaller() {
        NotificationCache.record(
            CapturedNotification(
                key = "k1",
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                sender = "Amma",
                message = "Reached home?",
                timestampMs = 1000L,
            ),
        )
        NotificationCache.record(
            CapturedNotification(
                key = "k2",
                packageName = "com.google.android.apps.messaging",
                appLabel = "SMS",
                sender = "Bank",
                message = "OTP 1234",
                timestampMs = 2000L,
            ),
        )
        val wa = NotificationCache.recent("whatsapp", 5)
        assertEquals(1, wa.size)
        assertEquals("Amma", wa.first().sender)

        val sms = NotificationCache.recent("sms", 5)
        assertEquals(1, sms.size)
        assertEquals("Bank", sms.first().sender)

        NotificationCache.recordCaller("Ravi")
        assertEquals("Ravi", NotificationCache.lastCallerName)

        // Verify filter="whatsapp" matches packageName & last caller updated
        val clearKeyTest = CapturedNotification(
            key = "k3",
            packageName = "com.whatsapp",
            appLabel = "WhatsApp",
            sender = "Kiran",
            message = "Ready?",
            timestampMs = 3000L,
        )
        NotificationCache.record(clearKeyTest)
        NotificationCache.clearReplyAction("k3")
        assertNull(NotificationCache.findReplyTarget("kiran"))
    }

    @Test
    fun mediaRouter_adaptsToInstalledAndExplicitPlayers() {
        val installed = setOf(MediaControlHelper.PKG_SPOTIFY, MediaControlHelper.PKG_YT_MUSIC)
        // Auto mode picks free autoplay-friendly YouTube Music even if Spotify Free is installed
        assertEquals(
            MediaControlHelper.PKG_YT_MUSIC,
            MediaControlHelper.resolveMusicTarget("auto", "auto", installed, MediaControlHelper.PKG_SPOTIFY),
        )
        // Explicit voice request ("on Spotify") always wins
        assertEquals(
            MediaControlHelper.PKG_SPOTIFY,
            MediaControlHelper.resolveMusicTarget("spotify", "auto", installed, null),
        )
        // Only Spotify installed -> routes cleanly to Spotify
        assertEquals(
            MediaControlHelper.PKG_SPOTIFY,
            MediaControlHelper.resolveMusicTarget("auto", "auto", setOf(MediaControlHelper.PKG_SPOTIFY), null),
        )
    }

    @Test
    fun youtubeParser_extractsVideoIdAndTitle() {
        val sample = """{"items":[{"id":{"videoId":"BddP6PYo2gs"},"snippet":{"title":"Kesariya - Brahmastra"}}]}"""
        val hit = MediaControlHelper.parseYouTubeSearchResult(sample)
        assertNotNull(hit)
        assertEquals("BddP6PYo2gs", hit?.videoId)
        assertEquals("Kesariya - Brahmastra", hit?.title)
        assertNull(MediaControlHelper.parseYouTubeSearchResult("""{"items":[]}"""))
    }

    @Test
    fun geminiGroundedParser_extractsYouTubeAndSpotifyTrackIds() {
        val ytResp = """{"candidates":[{"content":{"parts":[{"text":"https://www.youtube.com/watch?v=BddP6PYo2gs"}]}}]}"""
        assertEquals("BddP6PYo2gs", MediaControlHelper.parseGeminiGroundedTrackId(ytResp, isSpotify = false))

        val spRedirectResp = """{"candidates":[{"content":{"parts":[{"text":"Found it"}]},"groundingMetadata":{"groundingChunks":[{"web":{"uri":"https://vertexaisearch.cloud.google.com/grounding-api-redirect/abc","title":"Spotify"}}]}}]}"""
        val resolvedSp = MediaControlHelper.parseGeminiGroundedTrackId(
            spRedirectResp,
            isSpotify = true,
            resolveRedirect = { "https://open.spotify.com/track/6VBhH7CyP56BXjp8VsDFPZ?si=123" },
        )
        assertEquals("6VBhH7CyP56BXjp8VsDFPZ", resolvedSp)
    }

    @Test
    fun searchHtmlParser_prefersFirstOrganicVideoRendererId() {
        val html = """{"promoted":{"videoId":"ADVIDEO1234"},"videoRenderer":{"videoId":"BddP6PYo2gs","title":{"runs":[{"text":"Kesariya"}]}}}"""
        assertEquals("BddP6PYo2gs", MediaControlHelper.extractVideoIdFromSearchHtml(html))
    }
}
