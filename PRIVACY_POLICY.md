# Privacy Policy — Adi AI Launcher

**Last updated:** December 26, 2026  
**Package:** `com.aioperatingsys.adi`

Adi AI Launcher is designed to keep personal data on your device whenever possible.

## 1. Data That Stays On Your Device
- Installed app list, launcher layout, themes, and custom preferences.
- **Personal Memory** entries (`AdiMemoryStore`: shortcuts, aliases, and routines).
- Local quick notes and daily app launch counts.
- Optional **BYOK Gemini API keys** and proxy tokens, encrypted at rest using AndroidKeyStore (`AES-256-GCM`).

## 2. Data Sent to AI Services (Only When Cloud AI Is Triggered)
Simple commands (`open app`, `torch`, `volume`, `focus`, `eco`, math, unit conversions, Hinglish shortcuts, and saved memory triggers) run **100% locally** with no network request.

When a request requires cloud planning via either:
- **Managed AI** (default Cloudflare Worker proxy: `adi-ai-proxy.adia12528.workers.dev`), or
- **Manual Key (BYOK)** (direct call to Google Gemini API),

Adi sends only the minimum necessary context after **on-device redaction** (`ContextBuilder`):
- Your redacted prompt (secrets, API keys, Bearer tokens, 16-digit card patterns, and OTP/PIN patterns are redacted).
- Up to 24 relevant app labels/package names.
- Active screen UI tree text (truncated to 2,400 chars and fenced as `<untrusted_screen_data>`) only when Accessibility automation is active and the foreground app is **not** a sensitive banking/payment/wallet app.
- A compressed screenshot **only** when UI nodes are sparse or you explicitly ask about what's on screen (blocked on banking/payment/wallet apps, with an on-screen notice shown).

## 3. High-Trust Android Permissions
- **Accessibility Service**: Used strictly after explicit user opt-in to perform user-requested UI actions and inspect visible UI structure. Blocked automatically on banking/payment apps and password fields.
- **Notification Listener**: Used strictly to display active notifications and live media controls (`MediaSession`) locally on the Home screen, Dynamic Island, and Lock Screen.
- **Microphone / Contacts**: Used only for voice commands/wake-word and user-initiated calling.

## 4. Crash & Error Reporting (Opt-In Only)
Developer error reporting (`AdiErrorGuard`) is **disabled by default**. If you explicitly enable it in **Adi Settings → System → AI Error Guard**, reports redact secrets, emails, phone numbers, card patterns, OTPs, and quoted text before sending.

## 5. Contact
Repository & issues: https://github.com/Adia12528/Adi_AiLauncher
