package com.chevi.app.speech

import java.util.Locale

enum class CheviLanguage(
    val code: String,
    val speechTag: String,
    val ttsLocale: Locale,
    val displayName: String,
) {
    TELUGU("te", "te-IN", Locale("te", "IN"), "Telugu"),
    HINDI("hi", "hi-IN", Locale("hi", "IN"), "Hindi"),
    ENGLISH("en", "en-IN", Locale("en", "IN"), "English"),
}

/**
 * Lightweight on-device language detector for Telugu, Hindi, English, and mixed speech.
 * Detects native Unicode scripts first, then common Romanized Telugu/Hindi words so
 * TTS locale switches cleanly per turn without any network call.
 */
object LanguageDetector {
    private val teluguWords = setOf(
        "nenu", "nuvvu", "cheppu", "cheppandi", "emiti", "enti", "ela", "unnav", "unna",
        "amma", "nanna", "kavali", "vaddu", "avunu", "ledu", "oka", "padha", "ra", "andi",
        "telugu", "paata", "call", "cheyyi", "chey", "pettu", "ikkada", "akkada", "evaru",
    )

    private val hindiWords = setOf(
        "main", "tum", "aap", "kya", "kaise", "kaisa", "kaisi", "hai", "hain", "hoon",
        "mera", "meri", "mere", "karo", "bolo", "batao", "sunao", "namaste", "bhai",
        "yaar", "haan", "nahi", "theek", "accha", "chalo", "lagao", "bajao", "hindi",
    )

    private val tokenSplit = Regex("[^\\p{L}]+")

    fun resolveSpeechRecognizerTag(preferredSetting: String): String = when (preferredSetting) {
        "te-IN", "hi-IN", "en-IN", "en-US" -> preferredSetting
        else -> "en-IN" // Auto mode: Indian English recognizer handles English + Romanized Telugu/Hindi well.
    }

    fun fromSetting(preferredSetting: String): CheviLanguage = when {
        preferredSetting.startsWith("te") -> CheviLanguage.TELUGU
        preferredSetting.startsWith("hi") -> CheviLanguage.HINDI
        else -> CheviLanguage.ENGLISH
    }

    fun detectUserLanguage(text: String, preferredSetting: String): CheviLanguage {
        val fallback = if (preferredSetting == "auto") CheviLanguage.ENGLISH else fromSetting(preferredSetting)
        if (text.isBlank()) return fallback

        var teluguChars = 0
        var devanagariChars = 0
        for (ch in text) {
            when (ch.code) {
                in 0x0C00..0x0C7F -> teluguChars++
                in 0x0900..0x097F -> devanagariChars++
            }
        }
        if (teluguChars > 0 && teluguChars >= devanagariChars) return CheviLanguage.TELUGU
        if (devanagariChars > 0) return CheviLanguage.HINDI

        val tokens = text.lowercase(Locale.ROOT).split(tokenSplit).filter { it.isNotEmpty() }
        val teHits = tokens.count { it in teluguWords }
        val hiHits = tokens.count { it in hindiWords }
        return when {
            teHits > hiHits && teHits >= 1 -> CheviLanguage.TELUGU
            hiHits > teHits && hiHits >= 1 -> CheviLanguage.HINDI
            else -> fallback
        }
    }

    /**
     * Picks the best TTS locale for an assistant reply sentence.
     * Native script overrides immediately; otherwise Romanized or fallback turn language is used.
     */
    fun detectReplyLanguage(sentence: String, userTurnLang: CheviLanguage): CheviLanguage {
        var teluguChars = 0
        var devanagariChars = 0
        var latinChars = 0
        for (ch in sentence) {
            when (ch.code) {
                in 0x0C00..0x0C7F -> teluguChars++
                in 0x0900..0x097F -> devanagariChars++
                in 'A'.code..'Z'.code, in 'a'.code..'z'.code -> latinChars++
            }
        }
        if (teluguChars > 0 && teluguChars >= devanagariChars) return CheviLanguage.TELUGU
        if (devanagariChars > 0) return CheviLanguage.HINDI
        if (latinChars > 0) return CheviLanguage.ENGLISH
        return userTurnLang
    }
}
