# Loom — AI Earbuds Companion & Hands-Free Android Agent

**Loom** is an Android voice-first AI companion and hands-free phone automation agent built in Kotlin and Jetpack Compose (`Obsidian & Champagne Gold` theme). Designed for Bluetooth earbuds and everyday one-handed or eyes-free workflows, Loom pairs low-latency voice execution with deep OS integrations, Learn Studio, Interview Studio, multimodal camera & audio intelligence, and privacy-first guardrails.

---

## Key Capabilities

### Voice, Everyday Toolkit & OS Integrations
- **3-Way Voice Mode**: Switch atomically between **Quick 1-Shot**, **Continuous Chat**, and **24kHz Gemini Live Call** with earcon cues, Bluetooth `AudioFocus`, earbud disconnect auto-pause, and Auto-Sleep when buds disconnect.
- **2×2 Everyday Toolkit** (`Home`):
  - **Catch-Up ("What Did I Miss?")**: Persistent text-only notification cache across restarts + pending reminders read aloud in earbuds with inline quick-reply.
  - **Speaking Coach**: Instant offline filler-word & clarity analyzer + AI confident rewrite, **Hear It**, and **Save to Vault**.
  - **Snap & Read**: Camera/gallery photo explainer for bills, reports, screenshots, and labels — plus **Share → Loom (`ACTION_SEND`)** support for images and text from any app.
  - **Memory Vault**: Search, add, **inline edit**, and delete saved personal facts alongside a live Recent Actions transparency log.
- **App Icon Long-Press Shortcuts (`shortcuts.xml`)**: Jump straight into **Live Call**, **Catch-Up**, **Snap & Read**, or **Speak Coach** from the launcher icon.
- **Reboot-Safe Reminders (`BootReceiver`)**: Automatically re-schedules future timed reminders with `AlarmManager` after phone restart or app updates.
- **Hands-Free Triggers**: Bluetooth headset `MediaSession` controls, Digital Assistant (`ASSIST` / `VOICE_COMMAND`), Home widget, Quick Settings tile, Pocket Double-Shake, Floating HUD Pill, and optional standby `"Hey Loom"` wake phrase.
- **Call Quiet Guard**: Detects cellular and VoIP calls (including WhatsApp) and pauses wake mic, double-shake, and TTS playback automatically.
- **3-Step First-Run Setup Card**: Configure **Name → Language → Gemini API Key** right on Home when launching fresh.

### Learn Studio & Interview Studio
- **Learn Anything Board**: B.Tech & CS master syllabus with sub-chapters, interactive chalkboard sketches, Deep Learn mode, **24kHz Gemini Live Neural Lecture Voice**, PDF export (`StaticLayout` Telugu/code support), and Photo-to-Course.
- **Interview Studio**: Company-specific rubrics + CV gap analysis, subject deep dives, voice mic input (`en-IN` / `te-IN` / `hi-IN`), live countdown timer, mid-session process-death persistence, retryable grading, clickable history reports, and PDF Scorecard export.

### Multimodal & Cross-App Automation
- **Live Camera Vision (`see_with_camera`)**: Zero-disk in-memory JPEG frame capture via `VisionCaptureActivity` (`Camera2`).
- **Multi-Step Cross-App Auto-Pilot (`autonomous_app_flow`)**: Guided `LoomAccessibilityService` loop with explicit confirmation before Pay / Checkout / Order / Send.
- **Meeting & Speaker Key-Points Scribe (`meeting_scribe`)**: Records speaker/room audio in RAM (`16kHz` WAV) and extracts bullet takeaways + To-Do tasks.

---

## Security, Backup & Diagnostics

- **Keystore-Encrypted Secrets**: API keys are stored locally using `EncryptedSharedPreferences` (`AES256_GCM` / `AES256_SIV`), never committed to the repo or exported in backups.
- **Sensitive Screen Blocker & PII Redaction** ([`SecurityGuard.kt`](app/src/main/java/com/chevi/app/security/SecurityGuard.kt)): Blocks banking/UPI apps, password managers, authenticators, and OTP/CVV/PIN screens; redacts API keys, OTPs, card numbers, and IDs from logs and clipboards.
- **1-Tap Backup & Restore (JSON)** (`Profile`): Export/import memories, tasks, notes, reminders, Learn progress, and Interview history via Android Storage Access Framework (`allowBackup="false"` stays intact; API keys excluded).
- **1-Tap Share Redacted Debug Log** (`Audio`): Export a secret-stripped `.txt` diagnostic log for quick troubleshooting across OEM devices.
- **Privacy Policy**: Ready-to-host document at [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) covering all Android permissions (`RECORD_AUDIO`, `CAMERA`, `AccessibilityService`, `NotificationListenerService`).
- **R8 Shrinking & ProGuard**: Enabled on `release` builds with keep rules in [`app/proguard-rules.pro`](app/proguard-rules.pro).

---

## Project Structure

```text
app/src/main/java/com/chevi/app/
├── audio/        # Bluetooth A2DP/SCO/BLE routing, 16kHz/24kHz live audio & earcons
├── brain/        # Gemini Live WebSocket (goAway/resumption/cancel), REST LLM clients, Vision, Auto-Pilot
├── data/         # Encrypted SettingsStore, SQLite FriendMemoryDb (v4), LocalWorkspaceStore, LoomBackupManager
├── diagnostics/  # PII-redacting CheviLogger + 1-tap redacted log share
├── interview/    # Company rubrics, CV gap analyzer, InterviewStore (with active session persistence)
├── learn/        # Syllabus catalogs, LearnStore, 24kHz neural lecture player, PDF & revision engines
├── phone/        # Accessibility agent, persistent NotificationCache, Call Co-Pilot, Reminder & BootReceiver
├── security/     # Central package blocklist, OTP/key redaction & confirmation enforcement
├── service/      # Foreground BudsService (microphone|mediaPlayback)
├── speech/       # Direct VAD WAV recorder, SpeechRecognizer wrapper, queued/cached TTS & language detector
├── tools/        # ToolRegistry + Phase 3, App/Device, ScreenControl, NextGen, VoicePower & Superpowers
├── trigger/      # Double-Shake sensor, Hey Loom wake, Assistant activity, Widget & Quick Settings tile
└── ui/           # Compose Obsidian/Gold UI (Home, Learn, Interview, Audio, Settings, Profile, Everyday Sheets)
```

---

## Build, Test & Run

### Prerequisites
- Android Studio / Android SDK (`compileSdk 34`, `minSdk 26`, `targetSdk 34`)
- JDK 17

### Run Unit Tests, Debug & Release Builds
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease -x lintVitalAnalyzeRelease --no-daemon
```

### Install via ADB
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.chevi.app/.ui.MainActivity
```

### Signed Release APK Setup
Create `~/.android/loom-keystore.properties` (never commit keystores or credentials):
```properties
storeFile=C:\\Users\\<user>\\.android\\loom-release.jks
storePassword=<password>
keyAlias=loom
keyPassword=<password>
```
