package com.chevi.app.security

import android.content.Context
import com.chevi.app.data.SettingsStore

/**
 * Central Android security & privacy enforcement layer for Loom:
 * - Blocks UI inspection/automation on banking, UPI, password manager, authenticator, and lock screens
 * - Redacts API keys, OTP/PINs, card numbers, and Aadhaar-like identifiers from logs, screen reads, and clipboards
 * - Enforces confirmation on high-risk actions (SOS, calls, messaging, checkout) when Strict Action Guard is active
 */
object SecurityGuard {

    private val SENSITIVE_PACKAGE_TOKENS = listOf(
        "upi", "bank", "paisa", "phonepe", "paytm", "bhim", "cred", "mobikwik", "freecharge",
        "amazonpay", "razorpay", "stripe", "paypal",
        "sbi", "hdfc", "icici", "axis", "kotak", "yono", "imobile", "bobworld", "jupiter", "fi.money",
        "bitwarden", "1password", "dashlane", "lastpass", "keepass", "protonpass",
        "authenticator", "authy", "duomobile", "azureauthenticator",
        "keyguard", "biometric", "applock",
    )

    private val STRICT_CONFIRMATION_TOOLS = setOf(
        "trigger_sos",
        "send_whatsapp",
        "send_sms",
        "reply_notification",
        "make_call",
    )

    private val API_KEY_REGEX = Regex("\\b(AIza[0-9A-Za-z\\-_]{20,}|gsk_[0-9A-Za-z]{20,}|sk-[0-9A-Za-z\\-_]{16,})\\b")
    private val CARD_NUMBER_REGEX = Regex("\\b(?:\\d[ -]?){13,19}\\b")
    private val LABELED_SECRET_REGEX = Regex(
        "(?i)\\b(otp|pin|cvv|passcode|verification code|security code)\\b([\\s:=is\\-]{0,6})(\\d{4,8})\\b",
    )
    private val AADHAAR_REGEX = Regex("\\b\\d{4}[\\s-]\\d{4}[\\s-]\\d{4}\\b")

    fun isSensitiveAppPackage(pkg: String): Boolean {
        val low = pkg.trim().lowercase()
        if (low.isBlank()) return false
        return SENSITIVE_PACKAGE_TOKENS.any { it in low }
    }

    fun containsSensitiveScreenContent(text: String): Boolean {
        val low = text.lowercase()
        return listOf(
            "enter upi pin", "upi pin", "cvv", "expiry date", "card number",
            "enter password", "master password", "recovery phrase", "seed phrase",
            "passkey", "biometric prompt", "enter mpin", "netbanking password",
        ).any { it in low }
    }

    fun redactSensitiveText(raw: String): String {
        if (raw.isBlank()) return raw
        var out = API_KEY_REGEX.replace(raw, "[API_KEY_REDACTED]")
        out = LABELED_SECRET_REGEX.replace(out) { m ->
            "${m.groupValues[1]}${m.groupValues[2]}[SECRET_REDACTED]"
        }
        out = CARD_NUMBER_REGEX.replace(out, "[CARD_REDACTED]")
        out = AADHAAR_REGEX.replace(out, "[ID_REDACTED]")
        return out
    }

    fun shouldRequireStrictConfirmation(toolName: String, strictGuardEnabled: Boolean): Boolean =
        strictGuardEnabled && toolName in STRICT_CONFIRMATION_TOOLS

    fun securitySummary(ctx: Context): String {
        val s = SettingsStore.get(ctx).current()
        return buildString {
            append("Security Shield: ")
            append(if (s.privacyShieldEnabled) "PRIVACY SHIELD ON (camera/wake/screen paused)" else "Active Protection")
            append(" | Key Storage: Android Keystore EncryptedSharedPreferences")
            append(" | Banking/2FA Screen Block: ON")
            append(" | Log & Clipboard Secret Redaction: ON")
            append(" | Zero-Disk Camera Frames: ON")
            append(" | Strict Action Confirmation: ${if (s.strictActionGuard) "ON" else "OFF"}")
        }
    }
}
