<div align="center">

# Adi — Agentic AI Android Launcher

**A distraction-free, hybrid-AI Android launcher that executes single- and multi-step tasks across your apps.**

[![Platform](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Gemini](https://img.shields.io/badge/AI-Gemini%203.5%20Flash%20Lite%20%2F%20Flash-8E75B2?style=flat-square&logo=googlegemini&logoColor=white)](https://ai.google.dev)
[![Version](https://img.shields.io/badge/Release-v2.5.0%20(2.90%20MB)-5EEAD4?style=flat-square)](version.json)

[Download Signed Release APK (2.90 MB)](releases/Adi-v2.5.0.apk) • [Architecture](#architecture) • [Features](#features) • [Setup & Gestures](#setup--gestures) • [Build from Source](#build-from-source)

</div>

---

## Overview

**Adi** (`com.aioperatingsys.adi`) is a native **Kotlin + Jetpack Compose** Android launcher built around a **Hybrid AI** architecture. It combines the fastest one-handed UX patterns from modern launchers (thumb-zone ergonomics, A–Z alphabet scrubber, smart app categorization, inline notifications, minimalist text mode) with an **agentic execution engine** powered by Android Intents, `AccessibilityService` UI-tree automation, and Gemini Vision fallback.

---

## Architecture

```mermaid
flowchart TD
    A["User Prompt (Text / Voice)"] --> B["LocalIntentRouter (<10ms)"]
    B -->|"App / Contact / Alarm / Wi-Fi / YouTube / Maps / Web"| C["IntentExecutor"]
    B -->|"Multi-step / Screen Q&A"| D["GeminiClient (BYOK, AES-256-GCM)"]
    D --> E{"Next Step"}
    E -->|"Intent / Deep Link"| C
    E -->|"UI Interaction"| F["AdiAccessibilityService (UI Tree)"]
    E -->|"OBSERVE_SCREEN"| D
    F -->|"Unlabeled UI / Vision"| G["takeScreenshot() -> Gemini Vision"]
    C --> H{"Sensitive Action?"}
    F --> H
    G --> H
    H -->|"Yes (SafetyGate)"| I["User Confirmation Dialog"]
    H -->|"No"| J["Execute & Update Floating Pill"]
```

---

## Features

### 1. Hybrid AI, Zero-Key Managed Proxy & Voice Wake-Up
- **Zero-Key Managed AI (Default)**: Pre-configured **Cloudflare Worker proxy** (`proxy/worker.js`) powered by **Gemini 3.5 Flash Lite / Flash** so users get AI automation right out of the box with no API key required.
- **Manual Key (BYOK) Option**: Direct REST integration with your own Gemini API key, encrypted locally via **AndroidKeyStore AES-256-GCM** (`SecureKeyStore`), plus **1-tap AI Studio link + clipboard auto-detect**.
- **Smart Voice Wake-Up ("Adi")**: Foreground `SpeechRecognizer` wake-word mode (`"Adi"`, `"Hey Adi"`, `"Ok Adi open YouTube"`) with an animated glowing radial aura overlay reacting live to voice volume, quick-command chips, and battery-safe exponential backoff.
- **Local Router (<10ms, Offline)**: Instant fuzzy matching for installed apps, contacts (`Call <name>`), system settings (`Wi-Fi`, `Bluetooth`, `DND`), alarms (`Set 7 AM alarm`), YouTube/Maps/web search, **instant calculator** (`245 * 18`, `15% of 1200`), **quick notes** (`note buy milk`), **Focus Mode** (`focus mode`), and **Battery Saver** (`battery saver`).
- **Multi-Turn Screen Observation & Vision Fallback**: `OBSERVE_SCREEN` loop + `AccessibilityService.takeScreenshot()` for unlabeled UIs and screen summaries.
- **SafetyGate & Floating Overlay**: Pauses for user confirmation before sensitive actions (`SEND_WHATSAPP`, `DIAL_NUMBER`, or every step when *Confirm Every AI Action* is enabled) and shows a draggable **Stop** pill (`AdiOverlayService`).

### 2. AI Error Guard & In-App Auto-Updater
- **Self-Healing Error Guard** (`AdiErrorGuard` + `AdiApplication`): Captures crashes and non-fatal failures, redacts secrets (`AIza...`, `AQ....`, `Bearer ...`), applies safe local auto-fixes, returns a plain-English Gemini diagnosis, and forwards sanitized reports to the developer's `/report-error` endpoint (Cloudflare Logs + optional Discord webhook).
- **GitHub-Backed Auto-Updater** (`AdiUpdater` + `version.json`): Checks every 12 hours (or manually in **Adi Settings → `Updates`**), downloads the APK with live progress, and installs via `FileProvider`.

### 2. Ergonomic Launcher UX
- **Clean, Clutter-Free Home**: Settings, Guide, and Setup stay hidden from the main canvas—accessed anytime by **pressing & holding empty home space for 2 seconds**.
- **Thumb-Zone Command Bar**: Deep-space animated nebula background (`drawWithCache` dot grid) with a glowing glassmorphic command bar, Speech-to-Text mic, recent command history, and universal inline chips.
- **Smart App Drawer**:
  - Automatic app categorization (`All`, `Social`, `Media`, `Work`, `Tools`).
  - **A–Z Alphabet Scrubber** along the right edge for one-handed jumping.
  - Bottom-anchored search bar and live `BroadcastReceiver` updates on app install/uninstall.
  - Long-press context menu (**Pin/Unpin**, **App Info**, **Hide from Drawer**, **Uninstall**).
- **Inline Notification Peek**: Surfaces recent notifications on the home screen with 1-tap **Open**, **Reply** (pre-fills AI prompt), and **Dismiss**.

### 3. Dedicated `Adi Settings` App, Battery Saver & Accessibility
- **Dedicated Settings App** (`AdiSettingsActivity`): Standalone launcher entry (`Adi Settings`), also opened via 2s hold menu, `"adi settings"`, or `Full App` button — searchable with 1-tap chips (`All`, `AI`, `Battery`, `Voice`, `Updates`, `Errors`, `Widgets`, `Permissions`).
- **Ultra-Low Battery Stack**: Event-driven `ACTION_TIME_TICK` clock (no polling), passive accessibility (`typeWindowStateChanged`, 500ms timeout), cached notification labels, filtered package receiver, voice-wake backoff, 5-minute error-report cooldown, and **True OLED `#000000` Ultra-Low Power Mode** (+ `Auto Battery Saver` below 25%).
- **Widgets & Appearance**: Clock & Date, 24h/12h format, Battery & Agent Status pill, Notification Peek cards, Quick Suggestions, Pinned Dock, **Minimalist Text-Only Mode**, **Focus Mode**, icon shapes (*Circle*, *Rounded*, *Soft Square*), and system wallpaper picker.
- **Text & Font**: *Modern Sans*, *Editorial Serif*, *Terminal Mono*; text scale (*Compact*, *Default*, *Large*, *XL*); Bold Clock numerals.
- **Accessibility**: *High Contrast Mode*, *Reduce Motion*, *Large Touch Targets*, *Haptic Feedback*, and *Confirm Every AI Action*.

---

## Setup & Gestures

1. **First-Launch Onboarding**: After installing, Adi walks you through granting **Voice & Contacts**, **Default Home Launcher**, **Accessibility Agent**, **Floating Overlay**, and **Notification Peek Access** (with a manual setup option anytime).
2. **Home Gestures**:
   - **Press & Hold (2s)** on empty home space -> Open **Customize Adi Home** / **Control Center**
   - **Swipe Up** -> Open **All Apps** drawer
   - **Swipe Down** -> Pull down **Notification Shade**
   - **Double-Tap** empty home space -> **Lock Screen**
   - **Long-Press App** -> Pin, Hide, App Info, or Uninstall

---

## Project Structure

```text
app/src/main/kotlin/com/aioperatingsys/adi/
├── AdiApplication.kt                              # Installs AdiErrorGuard globally
├── agent/
│   ├── accessibility/AdiAccessibilityService.kt   # UI-tree, gestures, takeScreenshot()
│   ├── intent/IntentExecutor.kt                   # Intents, DND, alarms, brightness, deep links
│   ├── notifications/AdiNotificationListenerService.kt
│   └── orchestrator/AgentOrchestrator.kt          # Plan -> Confirm -> Execute -> Observe loop
├── ai/
│   ├── cloud/GeminiClient.kt                      # Managed Proxy + BYOK Gemini REST client
│   ├── local/LocalIntentRouter.kt                 # <10ms offline router, math, notes, focus
│   └── voice/AdiVoiceWakeManager.kt               # Foreground "Adi" wake-word recognizer
├── data/
│   ├── apps/AppInfo.kt                            # PackageManager loader & classifier
│   ├── contacts/ContactInfo.kt                    # ContactsContract loader
│   └── prefs/
│       ├── LauncherPrefs.kt                       # Widgets, AI mode, battery, voice, gestures
│       └── SecureKeyStore.kt                      # AndroidKeyStore AES-256-GCM encryption
├── diagnostics/AdiErrorGuard.kt                   # Crash capture, redaction, auto-fix & reports
├── update/AdiUpdater.kt                           # GitHub-backed in-app auto-updater
└── ui/
    ├── main/MainScreen.kt & MainScreenViewModel.kt
    ├── overlay/AdiOverlayService.kt               # Draggable floating Stop pill
    └── settings/
        ├── AdiSettingsActivity.kt                 # Dedicated full-screen Adi Settings app
        └── AdiSettingsSheet.kt                    # Quick Control Center sheet
proxy/
├── worker.js                                      # Cloudflare Worker (Zero-Key AI + /report-error)
├── wrangler.toml
└── README.md
version.json                                       # Live release manifest for AdiUpdater
```

---

## Build from Source

### Prerequisites
- JDK 17+
- Android SDK (`compileSdk = 36`, `minSdk = 31`)

### Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Build minified release APK
./gradlew assembleRelease
```

Or sideload the signed production APK directly from [releases/Adi-v2.5.0.apk](releases/Adi-v2.5.0.apk) (**2.90 MB**).
