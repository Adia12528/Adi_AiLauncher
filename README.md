<div align="center">

# Adi — Agentic AI Android Launcher

**A distraction-free, hybrid-AI Android launcher that executes single- and multi-step tasks across your apps.**

[![Platform](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Gemini](https://img.shields.io/badge/AI-Gemini%202.5%20Flash%20%2F%20Pro-8E75B2?style=flat-square&logo=googlegemini&logoColor=white)](https://ai.google.dev)

[Download Debug APK](releases/Adi-v1.0-debug.apk) • [Architecture](#architecture) • [Features](#features) • [Setup & Gestures](#setup--gestures) • [Build from Source](#build-from-source)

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

### 1. Hybrid AI & Agentic Automation
- **Local Router (<10ms, Offline)**: Instant fuzzy matching for installed apps, contacts (`Call <name>`), system settings (`Wi-Fi`, `Bluetooth`, `DND`), alarms (`Set 7 AM alarm`), YouTube searches, Maps navigation, and web searches.
- **Cloud Planner (BYOK)**: Direct REST integration with **Gemini 2.5 Flash** or **Gemini 2.5 Pro** (`x-goog-api-key` header), encrypted locally via **AndroidKeyStore AES-256-GCM** (`SecureKeyStore`).
- **Multi-Turn Screen Observation**: `OBSERVE_SCREEN` loop lets Adi open an app, inspect the newly rendered UI tree or screenshot, and plan the next steps dynamically.
- **Vision Fallback**: Uses Android's `AccessibilityService.takeScreenshot()` to analyze unlabeled UIs or summarize screen content into Calendar events.
- **SafetyGate & Floating Overlay**: Pauses for user confirmation before sensitive actions (`SEND_WHATSAPP`, `DIAL_NUMBER`, or every step when *Confirm Every AI Action* is enabled) and shows a draggable **Stop** pill above third-party apps (`AdiOverlayService`).

### 2. Ergonomic Launcher UX
- **Clean, Clutter-Free Home**: Settings, Guide, and Setup stay hidden from the main canvas—accessed anytime by **pressing & holding empty home space for 2 seconds**.
- **Thumb-Zone Command Bar**: Deep-space animated nebula background (`drawWithCache` dot grid) with a glowing glassmorphic command bar, Speech-to-Text mic, recent command history, and universal inline chips.
- **Smart App Drawer**:
  - Automatic app categorization (`All`, `Social`, `Media`, `Work`, `Tools`).
  - **A–Z Alphabet Scrubber** along the right edge for one-handed jumping.
  - Bottom-anchored search bar and live `BroadcastReceiver` updates on app install/uninstall.
  - Long-press context menu (**Pin/Unpin**, **App Info**, **Hide from Drawer**, **Uninstall**).
- **Inline Notification Peek**: Surfaces recent notifications on the home screen with 1-tap **Open**, **Reply** (pre-fills AI prompt), and **Dismiss**.

### 3. Customization & Accessibility (`Adi Control Center`)
- **Widgets**: Toggle Clock & Date, 24h/12h format, Battery & Agent Status pill, Notification Peek cards, Quick Suggestions, Pinned Dock, and **Minimalist Text-Only Mode**.
- **Icon & Appearance**: Switch icon shapes (*Circle*, *Rounded*, *Soft Square*) and launch the system wallpaper picker.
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
├── agent/
│   ├── accessibility/AdiAccessibilityService.kt   # UI-tree, gestures, takeScreenshot()
│   ├── intent/IntentExecutor.kt                   # Intents, DND, alarms, brightness, deep links
│   ├── notifications/AdiNotificationListenerService.kt
│   └── orchestrator/AgentOrchestrator.kt          # Plan -> Confirm -> Execute -> Observe loop
├── ai/
│   ├── cloud/GeminiClient.kt                      # Gemini 2.5 Flash/Pro multimodal REST client
│   └── local/LocalIntentRouter.kt                 # <10ms offline router
├── data/
│   ├── apps/AppInfo.kt                            # PackageManager loader & classifier
│   ├── contacts/ContactInfo.kt                    # ContactsContract loader
│   └── prefs/
│       ├── LauncherPrefs.kt                       # Widgets, fonts, accessibility, gestures
│       └── SecureKeyStore.kt                      # AndroidKeyStore AES-256-GCM BYOK storage
└── ui/
    ├── main/MainScreen.kt & MainScreenViewModel.kt
    ├── overlay/AdiOverlayService.kt               # Draggable floating Stop pill
    └── settings/AdiSettingsSheet.kt               # Adi Control Center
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

Or sideload the prebuilt APK directly from [releases/Adi-v1.0-debug.apk](releases/Adi-v1.0-debug.apk).
