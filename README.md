# Loom — AI Earbuds Companion & Hands-Free Android Agent

**Loom** is an Android voice-first AI companion and hands-free phone automation agent built in Kotlin and Jetpack Compose (`Obsidian & Champagne Gold` theme). Designed for Bluetooth earbuds and everyday one-handed or eyes-free workflows, Loom pairs low-latency voice execution with deep OS integrations, multimodal camera & audio intelligence, and privacy-first guardrails.

---

## Key Capabilities

### Voice & Trigger Architecture
- **Quick 1-Shot Default + Optional Live Call**: Earbud taps, Floating HUD, Pocket Double-Shake, and quick prompts run crisp 1-shot commands and immediately return to low-power standby — or switch into continuous 24kHz **Gemini Live** neural calls on demand.
- **Hands-Free Triggers**: Bluetooth headset `MediaSession` controls, Digital Assistant (`ASSIST` / `VOICE_COMMAND`), Home widget, Quick Settings tile, Pocket Double-Shake accelerometer trigger, Floating AI HUD Pill, and optional standby `"Hey Loom"` wake phrase.
- **Call Quiet Guard**: Automatically detects active **cellular** (`PHONE_STATE` `OFFHOOK`/`RINGING`) and **VoIP** calls (such as WhatsApp via `AudioManager.OnModeChangedListener` + ongoing call notifications) and immediately pauses wake mic, double-shake, and TTS playback so calls are never interrupted.
- **Multilingual Natural Voice**: Supports Telugu, Hindi, English, and natural Tenglish/Hinglish code-mixing (`LanguageDetector` + `GeminiLiveClient` voices + `SpeechOutput` fallback).

### Multimodal & Cross-App Automation
- **Live Camera Vision (`see_with_camera`)**: Captures a 1-shot compressed JPEG frame in memory via `VisionCaptureActivity` (`Camera2`) and analyzes menus, hardware error screens, products, or scenes live in your earbuds.
- **Multi-Step Cross-App Auto-Pilot (`autonomous_app_flow`)**: Observe -> Decide -> Act UI automation loop (up to 7 steps) using `LoomAccessibilityService`, halting for explicit confirmation before Pay / Checkout / Order / Send actions.
- **1-Tap Meeting & Speaker Key-Points Scribe (`meeting_scribe`)**: Records explicit speaker/room audio in memory (`16kHz` WAV), extracts bullet Key Points via Gemini Multimodal Audio, and saves `[TASK]` action items straight into To-Do tasks.
- **Floating Obsidian & Gold HUD (`FloatingHudController`)**: Draggable system overlay (`Talk`, `See`, `Read`, `Notes/Sum`) with active foreground app context tags (`IG`, `YT`, `WA`, `Maps`, `Web`).
- **Universal Screen & Camera Control**: Scroll feeds/reels, tap buttons, enter text, navigate (`back`, `home`, `recents`, `screenshot`), launch stock Camera safely, flip front/rear lens, and snap with a 3.5s anti-burst shutter cooldown.

### Daily Companion, Smart Modes & Memory (`SQLite v4`)
- **Smart Modes (`smart_mode_routine`)**: 1-word routines for `ride` (driving volume + Google Maps + driving music), `focus` (DND + exit distracting app + study tone), `gym`, `sleep`, and `normal`.
- **Productivity & Coaching**: `doomscroll_coach` (short-video feed timer & exit brake), `price_detective` (reads screen product title to search Amazon/Flipkart/Google), `screen_tldr`, `smart_clipboard` (read/paste with secret masking), `babel_fish_mode` (2-way interpreter + speaker voice-out).
- **Personal Memory & Trackers**: Long-term `FriendMemoryDb` storing personal facts, `people_whisper` relationship notes, open tasks, daily `habit_streak` counters, `expense_tracker` (with 50/50 splits), `park_spot` pins, mood journal check-ins, and `study_quiz` flashcards.
- **Music, Messaging & Safety**: Multi-player music routing (YouTube Music organic direct play, Spotify, JioSaavn, local), WhatsApp/SMS quick-reply via `NotificationListenerService`, `trigger_fake_call` rescue ringtone, `walk_with_me` check-ins, and SOS dialing.

---

## Security & Privacy Guardrails

Implemented centrally in [`SecurityGuard.kt`](app/src/main/java/com/chevi/app/security/SecurityGuard.kt) and enforced across services and tools:
- **Keystore-Encrypted Secrets**: API keys are stored locally using `EncryptedSharedPreferences` (`AES256_GCM` / `AES256_SIV`), never embedded in the APK or repository.
- **Sensitive Screen Blocker**: Blocks Accessibility inspection, typing, scrolling, and Auto-Pilot inside banking/UPI apps (PhonePe, GPay, Paytm, BHIM, CRED, major banks), password managers (Bitwarden, 1Password, LastPass, KeePass), 2FA authenticators, AppLock, and keyguard/PIN/CVV/OTP screens.
- **PII & Secret Redaction**: Strips API keys (`AIza...`, `gsk_...`, `sk-...`), OTP/PIN codes, card numbers, and 12-digit IDs from `CheviLogger` logs, tool outputs, screen text, and clipboard reads.
- **Strict Action Confirmation Guard**: Requires explicit verbal confirmation for SOS, phone calls, WhatsApp/SMS sends, and checkout taps even when `Fast Mode` is toggled on.
- **Zero-Disk Media Capture & Privacy Shield**: Camera Vision JPEGs and Meeting Scribe audio stay strictly in RAM; enabling **Privacy Shield** (`privacy_shield`) immediately pauses wake listening, shake detection, Floating HUD, camera vision, and screen control.

---

## Project Structure

```text
app/src/main/java/com/chevi/app/
├── audio/        # Bluetooth A2DP/SCO/BLE routing & 16kHz/24kHz live audio
├── brain/        # Gemini Live WebSocket, REST LLM clients, Vision, Auto-Pilot, Meeting Scribe
├── data/         # Encrypted SettingsStore, SQLite FriendMemoryDb (v4), MemoryStore, UsageTracker
├── diagnostics/  # PII-redacting logger bridge
├── phone/        # Accessibility screen agent, Notification listener, Call Co-Pilot, Media & Camera
├── security/     # Central package blocklist, OTP/key redaction & confirmation enforcement
├── service/      # Foreground BudsService voice & trigger coordinator
├── speech/       # Direct VAD WAV recorder, SpeechRecognizer wrapper, TTS & language detector
├── tools/        # ToolRegistry + Phase 3, App/Device, ScreenControl, NextGen, VoicePower & Superpowers
├── trigger/      # Double-Shake sensor, Hey Loom wake, Assistant activity, Widget & Quick Settings tile
└── ui/           # Jetpack Compose Obsidian/Gold MainActivity (Home/Settings/Audio/Profile) & Floating HUD
```

---

## Build, Test & Run

### Prerequisites
- Android Studio / Android SDK (`compileSdk 34`, `minSdk 26`, `targetSdk 34`)
- JDK 17

### Run Unit Tests & Build Debug APK
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
Test suites live under [`app/src/test/java/com/chevi/app/`](app/src/test/java/com/chevi/app/):
- `Phase1UnitTests.kt` (9 tests)
- `Phase2UnitTests.kt` (6 tests)
- `Phase3UnitTests.kt` (11 tests)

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
Then build the release APK:
```powershell
.\gradlew.bat assembleRelease
```

---

## First-Time Android Setup
1. Open **Loom -> Settings -> AI Engine Connection**, select **Gemini Key** (or Groq/Claude/Proxy), paste your API key, and tap **Test & Fetch Models**.
2. Open **Settings -> 1. Permissions** and allow:
   - Voice, Bluetooth & Notifications
   - Live Camera Vision Eye
   - Screen Control (`AccessibilityService`) & Display Over Apps (`SYSTEM_ALERT_WINDOW`)
   - Notification Access (`NotificationListenerService`)
   - Calling & Contacts, Do Not Disturb, and Background Survival (Unrestricted Battery)
   > *Android 13/14 tip*: If Accessibility or Notification Access toggles appear greyed out after sideloading an APK, open **App Info -> 3 dots (top-right) -> Allow restricted settings** first.
