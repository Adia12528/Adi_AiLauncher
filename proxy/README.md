# Adi Managed AI Proxy (Free Cloudflare Worker)

This tiny server keeps your **Gemini API key hidden** so anyone using Adi can pick **Managed AI** and use it without entering a key.

## 3-Step Setup

1. Open a terminal inside the `proxy` folder:
   ```powershell
   cd proxy
   ```
2. Sign in to Cloudflare (free account) and save your Gemini key as a secret:
   ```powershell
   npx wrangler login
   npx wrangler secret put GEMINI_API_KEY
   ```
   *(Paste your key from https://aistudio.google.com/apikey when asked.)*
3. Deploy:
   ```powershell
   npx wrangler deploy
   ```

Cloudflare will print a link like:
```
https://adi-ai-proxy.<your-name>.workers.dev
```

## Connect It to Adi

Paste that link into `DEFAULT_MANAGED_PROXY_URL` inside:
`app/src/main/kotlin/com/aioperatingsys/adi/data/prefs/LauncherPrefs.kt`

Rebuild the app, and **Managed AI** will work out of the box with zero setup for users!
