# Loom Privacy Policy

**Last updated:** December 28, 2026

Loom ("we", "our", "the app") is a voice-first Android companion designed for Bluetooth earbuds and hands-free daily productivity. Privacy is enforced directly in code on your device (`SecurityGuard.kt`).

## 1. Data Stored Locally on Your Device
- **Memories, Tasks, Notes, Reminders, Learn Progress & Interview History:** Stored strictly on your device in local SQLite (`chevi_friend_memory.db`) and `SharedPreferences`.
- **API Keys:** Stored locally using Android Keystore-backed `EncryptedSharedPreferences` (`AES256_GCM` / `AES256_SIV`). API keys are **never** hardcoded, logged, or included in JSON backups.
- **Android Cloud Backup Disabled:** `android:allowBackup="false"` prevents automatic OS cloud uploads of your private workspace. You may manually export/import a secret-free JSON backup via **Profile → Backup & Restore**.

## 2. Sensitive Permissions & How They Are Used
- **Microphone (`RECORD_AUDIO`):** Used only when you actively trigger voice input, Live Call, or Meeting Scribe to transcribe/answer your request. Audio is processed in memory and not saved to disk.
- **Camera (`CAMERA`):** Used only when you explicitly invoke Live Camera Vision (`see_with_camera`), Photo-to-Course, or Snap & Read. Captured JPEG frames stay strictly in RAM (`Zero-Disk Camera Frames`).
- **Accessibility Service (`AccessibilityService`):** Used solely to perform user-requested hands-free UI actions (opening apps, scrolling, tapping buttons, reading non-sensitive screens). **Sensitive apps are hard-blocked** — including UPI/banking apps (PhonePe, GPay, Paytm, BHIM, CRED, major banks), password managers, 2FA authenticators, and PIN/OTP/CVV screens.
- **Notification Listener (`NotificationListenerService`):** Used only to read recent messaging notifications aloud, show **Catch-Up** summaries, and send quick replies when requested. Only short text-only snapshots are cached locally so Catch-Up works across restarts.
- **Phone / Contacts / Call State:** Used only to dial contacts you ask to call, announce incoming callers in earbuds, and pause Loom audio/mic automatically during cellular or VoIP calls (`Call Quiet Guard`).
- **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`):** Powers the optional draggable Loom HUD pill.

## 3. Third-Party AI Processing
When you submit a voice prompt, text, image, or audio clip, it is sent directly over HTTPS/WSS to **your configured AI provider** (for example, Google Gemini using your own API key). We do not sell, broker, or run third-party advertising trackers on your data.

## 4. Redaction & Data Deletion
- Diagnostic logs automatically redact API keys (`AIza...`, `gsk_...`, `sk-...`), OTPs, PINs, card numbers, and 12-digit ID numbers before display or export (**Audio → Share Debug Log**).
- You can clear long-term memories anytime under **Profile → Clear Long-Term Memories**, or remove all app data by clearing storage / uninstalling Loom.

## 5. Contact
For privacy questions or reports, please open an issue at:
https://github.com/subbareddypalagiri/LOOM/issues
