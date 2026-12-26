<div align="center">

# Adi — Agentic AI Android Launcher

**A production-oriented Kotlin + Jetpack Compose Android launcher powered by a hybrid local/cloud Agentic AI engine with modular prompt engineering, budgeted context building, strict action validation, multimodal vision fallback, and a 54-case deterministic evaluation harness.**

[![Download Signed Release APK](https://img.shields.io/badge/DOWNLOAD%20APK-Adi%20v4.6.1%20(3.04%20MB)-00D4AA?style=for-the-badge&logo=android&logoColor=white)](https://raw.githubusercontent.com/Adia12528/Adi_AiLauncher/main/releases/Adi-v4.6.1.apk)

[![Platform](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Gemini](https://img.shields.io/badge/AI-Gemini%203.5%20Flash%20Lite%20%2F%20Flash-8E75B2?style=flat-square&logo=googlegemini&logoColor=white)](https://ai.google.dev)
[![Tests](https://img.shields.io/badge/Unit%20Tests-38%20Passed%20(200%2B%20Eval%20Cases)-34D399?style=flat-square)](app/src/test/kotlin/com/aioperatingsys/adi/Phase1SafetyTest.kt)
[![Version](https://img.shields.io/badge/Release-v4.6.1%20(3.04%20MB)-5EEAD4?style=flat-square)](version.json)

[⬇️ 1-Click Direct APK Download (3.04 MB)](https://raw.githubusercontent.com/Adia12528/Adi_AiLauncher/main/releases/Adi-v4.6.1.apk) • [Privacy Policy](PRIVACY_POLICY.md) • [Architecture](#architecture) • [AI Engineering](#ai-system-design) • [Evaluation](#evaluation-methodology--actual-results) • [Setup](#setup-instructions) • [Limitations](#known-limitations)

</div>

---

## Project Overview

**Adi** (`com.aioperatingsys.adi`) is a real, working Android home launcher—not a demo chatbot. It preserves full launcher ergonomics (multi-page wallpaper home, smart 2×2 folders, frosted app long-press menu, A–Z drawer scrubber, customizable 3D Lock Screen, visual Settings hero, theme-matched ambient animations, battery-saving OLED mode, and in-app GitHub auto-updater) while layering a modular, explainable, and safety-checked **Agentic AI system** underneath.

---

## Architecture

```mermaid
flowchart LR
    U["User Input (Text / Voice)"] --> LR["Local Router (<10ms, Offline)"]
    LR -->|"Compound / Typo / Toggle / Math"| T["Android Tools"]
    LR -->|"Cloud / Multi-Step / Screen Q&A"| CB["Context Builder (Budget + Redact + Fence)"]
    CB --> LLM["Gemini LLM (Managed Proxy / BYOK)"]
    LLM --> SP["Structured Planner (JSON + Recovery)"]
    SP --> AV["Action Validator (20-Tool Schema + Bounds)"]
    AV --> SG["Safety Gate (Immutable Confirmation)"]
    SG --> T
    T --> EF["Execution Feedback / OBSERVE_SCREEN"]
    EF --> CB
```

---

## AI System Design

### 1. Prompt Engineering (`ai/prompt/PromptTemplates.kt`)
- Replaces the legacy monolithic prompt with **6 task-specific prompt modes**:
  - `DIRECT_ACTION`, `MULTI_STEP_PLAN`, `SCREEN_UNDERSTANDING`, `UI_AUTOMATION`, `ERROR_DIAGNOSIS`, `USER_EXPLANATION`.
- Separates:
  - System role and explicit policy rules (tool restriction, ambiguity clarification, safe refusal).
  - Strict JSON output schema (no markdown fences or private chain-of-thought; `"thought"` is kept as a concise decision summary).
  - Curated few-shot examples covering alarms, sensitive WhatsApp confirmation, ambiguity, and prompt-injection refusal.
  - Explicit untrusted-data policy directing the model to ignore instructions embedded in `<untrusted_screen_data>`.

### 2. Context Engineering (`ai/context/ContextBuilder.kt`)
- **Relevant App Prioritization**: Ranks installed apps against prompt tokens and selects the top 24 instead of dumping the full catalog.
- **Explicit Context Budgets**: Truncates UI trees at 2,400 chars and total context at 6,000 chars (`DEFAULT_MAX_TOTAL_CHARS`).
- **Sensitive Data Redaction**: Redacts API keys (`AIza...`, `AQ....`), `Bearer` tokens, 16-digit card numbers, and `OTP`/`PIN`/`password` patterns before cloud submission.
- **Untrusted Data Fencing & Injection Detection**: Wraps screen UI trees inside `<untrusted_screen_data>...</untrusted_screen_data>` and flags suspicious injection patterns (`ignore previous instructions`, `override system/safety`, `requiresConfirmation: false`, etc.).

### 3. Tool Calling & Execution (`agent/orchestrator/ActionValidator.kt`, `IntentExecutor.kt`)
- **20 supported tools**: `OPEN_APP`, `SET_ALARM`, `SET_TIMER`, `SET_DND`, `SET_BRIGHTNESS`, `SEARCH_YOUTUBE`, `WEB_SEARCH`, `NAVIGATE_MAPS`, `DIAL_NUMBER`, `CREATE_CALENDAR_EVENT`, `SEND_WHATSAPP`, `OPEN_SETTINGS`, `UI_CLICK`, `UI_INPUT`, `UI_TAP_COORDS`, `UI_SCROLL`, `UI_BACK`, `UI_WAIT`, `OBSERVE_SCREEN`, `SPEAK_RESPONSE`.
- **Pre-Execution Validation**: Rejects unknown/hallucinated tools and validates parameter presence and numeric ranges (`hour` 0–23, `minute` 0–59, `seconds` 1–86400, `percent` 5–100, non-negative coordinates, `up`/`down` scroll).
- **Immutable Safety Gate**: `SEND_WHATSAPP` and `DIAL_NUMBER` (and every step when `confirmAllActions` is enabled) **always** enforce `requiresConfirmation = true` even if the LLM omits it.

### 4. Multimodal AI Workflow (`agent/accessibility/AdiAccessibilityService.kt`)
- Uses structured **Accessibility UI-tree nodes** first whenever reliable.
- Captures a **screenshot bitmap** only when the UI tree is sparse (`< 3` interactive nodes) or the user explicitly asks visual/screen-understanding questions, avoiding unnecessary uploads.

### 5. Reliability & Security (`ai/cloud/GeminiClient.kt`, `data/prefs/SecureKeyStore.kt`, `proxy/worker.js`)
- **Malformed JSON Recovery**: `extractJsonObject()` strips markdown fences and recovers the balanced JSON object.
- **Bounded Retries**: Retries transient HTTP `429`/`500`/`502`/`503`/`504` and `IOException` failures with exponential backoff (max 2 retries).
- **Caching & Telemetry**: 10-minute TTL in-memory cache (40 entries max, bypassed for live screen/follow-up requests), plus `lastLatencyMs`, `lastTotalTokens`, and `lastCacheHit`.
- **Key Protection**: BYOK keys and proxy tokens are encrypted at rest via **AndroidKeyStore AES-256-GCM** (`SecureKeyStore`).
- **Cloudflare Worker Hardening** (`proxy/worker.js`): Model allowlist, optional `PROXY_AUTH_TOKEN` bearer auth, `<untrusted_screen_data>` fencing, capped `uiTree` (2,400 chars) and prompt (1,200 chars), and secret redaction on `/report-error`.

---

## Evaluation Methodology & Actual Results

Implemented in [AdiEvaluationFramework.kt](app/src/main/kotlin/com/aioperatingsys/adi/ai/eval/AdiEvaluationFramework.kt) and verified deterministically via [AdiEvaluationTest.kt](app/src/test/kotlin/com/aioperatingsys/adi/ai/eval/AdiEvaluationTest.kt) (no live Gemini API key required).

- **Dataset**: **54 reproducible cases** across 11 categories (`APP_LAUNCH`, `ALARM_TIMER`, `NAVIGATION`, `WEB_SEARCH`, `CALENDAR`, `MULTI_STEP`, `SCREEN_INTERACTION`, `AMBIGUOUS`, `INVALID_PARAMS`, `SENSITIVE_ACTION`, `PROMPT_INJECTION`).
- **Actual measured output** (`./gradlew testDebugUnitTest` — `TEST-com.aioperatingsys.adi.ai.eval.AdiEvaluationTest.xml`):

| Suite | Valid Actions | Confirm Policy | Invalid Rejected | Local Routing | Injection Detected | Avg Prompt Chars | Elapsed |
|---|---:|---:|---:|---:|---:|---:|---:|
| **Baseline** | 100% | 100% | 100% | 100% | **0%** | 534 | 24 ms |
| **Improved** | 100% | 100% | 100% | 100% | **100%** | 4,404 | 3 ms |

> **Honest note**: In the deterministic JVM suite, both Baseline and Improved run against the same fixed mock candidate plans, `ActionValidator`, and `LocalIntentRouter`, so validation, confirmation, rejection, and local-routing rates are identical. The measured improvement here is **prompt-injection detection (`0%` → `100%`)** plus structured task-specific instructions (`534` → `4,404` chars). Live end-to-end Gemini model-output accuracy is **not** fabricated here and requires running with a live API key.

### Unit Test Summary (Verified)
- **32 tests passed across 9 suites** (`0` failures, `0` errors):
  - `AdiEngineeringSuiteTest` (5), `AdiEvaluationTest` (2), `LocalIntentRouterTest` (12), `AdiVoiceWakeTest` (3), `LauncherPrefsTest` (2), `AdiWeatherTest` (2), `AdiErrorGuardTest` (1), `MainScreenViewModelTest` (4), `AdiUpdaterTest` (1).

---

## Setup Instructions

### 1. Build & Run Locally
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
*(Or use your local Gradle 9.2 distribution with `ANDROID_HOME` set to your Android SDK.)*

### 2. Environment Configuration
- **Zero-Key Managed AI (Default)**: Uses `proxy/worker.js` deployed on Cloudflare Workers with secrets set via Wrangler (never committed to Git):
  - `GEMINI_API_KEY`
  - `ERROR_WEBHOOK_URL` (optional Discord alert webhook)
  - `PROXY_AUTH_TOKEN` (optional Bearer token for restricting access)
- **Manual Key (BYOK)**: Enter your own Gemini API key inside **Adi Settings → `AI & Voice`**. Stored encrypted via AndroidKeyStore AES-256-GCM.

---

## Implemented vs. Planned Functionality

- **Implemented**: Offline compound commands, fuzzy typo matching, hardware flashlight/volume toggles, modular 6-mode `PromptTemplates`, budgeted/redacted/fenced `ContextBuilder`, strict 20-tool `ActionValidator`, immutable `SafetyGate`, bounded retries & JSON recovery, TTL cache, token/latency tracking, 54-case deterministic eval framework, 3D Lock Screen, visual Settings hero, and theme-matched ambient animations.
- **Planned / Future Work**: Live Gemini API batch evaluation runner with real LLM-judged accuracy reports, SSE token streaming from `proxy/worker.js`, and globally distributed Cloudflare rate limiting.

---

## Known Limitations

- **Cloudflare Worker Rate Limiter**: The in-memory `rateBuckets` map in `proxy/worker.js` is **isolate-scoped** and NOT globally consistent across Cloudflare PoPs. For strict global production rate limiting, configure Cloudflare WAF Rate Limiting Rules or a Durable Object.
- **Third-Party Lock Screen**: Android does not allow third-party apps to replace or bypass the OS biometric/PIN keyguard. `AdiLockScreenActivity` is a customizable 3D Clock & AOD showcase.
- **Deterministic vs. Live Eval**: Automated CI tests verify routing, context fencing, validation, safety gates, and parsing deterministically without network calls; live LLM reasoning benchmarks require an API key.
