/**
 * Adi AI Launcher — Zero-Key Managed Backend Proxy (Cloudflare Worker)
 *
 * Keeps your GEMINI_API_KEY secret on Cloudflare's servers so users never
 * have to enter a key inside the Android app.
 *
 * Deploy in 3 commands:
 *   cd proxy
 *   npx wrangler login
 *   npx wrangler secret put GEMINI_API_KEY
 *   npx wrangler deploy
 */

const ALLOWED_MODELS = new Set(["gemini-2.5-flash", "gemini-2.5-pro"]);

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: corsHeaders(),
      });
    }

    if (request.method !== "POST") {
      return jsonResponse({ error: "Method not allowed. Use POST." }, 405);
    }

    // Optional token protection: set PROXY_AUTH_TOKEN as a Wrangler secret if desired.
    if (env.PROXY_AUTH_TOKEN) {
      const auth = request.headers.get("Authorization") || "";
      if (auth !== `Bearer ${env.PROXY_AUTH_TOKEN}`) {
        return jsonResponse({ error: "Unauthorized" }, 401);
      }
    }

    if (!env.GEMINI_API_KEY) {
      return jsonResponse({ error: "Server missing GEMINI_API_KEY secret." }, 500);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return jsonResponse({ error: "Invalid JSON body." }, 400);
    }

    const prompt = String(body.prompt || "").trim();
    if (!prompt) {
      return jsonResponse({ error: "Missing prompt." }, 400);
    }

    const requestedModel = String(body.model || "gemini-2.5-flash");
    const model = ALLOWED_MODELS.has(requestedModel) ? requestedModel : "gemini-2.5-flash";
    const clientTime = body.clientTime || new Date().toISOString();
    const installedApps = Array.isArray(body.installedApps) ? body.installedApps.slice(0, 80) : [];
    const appListPreview = installedApps
      .map((a) => `${a.label} (${a.packageName})`)
      .join(", ");

    const screenDimensions =
      body.screenWidth && body.screenHeight
        ? `Screen resolution: ${body.screenWidth}x${body.screenHeight}px.`
        : "";

    const systemInstruction = [
      "You are Adi, an agentic Android launcher assistant.",
      `Current device local date/time: ${clientTime}`,
      "Convert the user's request into a JSON plan of executable Android actions.",
      "Supported actions: OPEN_APP, SET_ALARM, SET_TIMER, SET_DND, SET_BRIGHTNESS, SEARCH_YOUTUBE, WEB_SEARCH, NAVIGATE_MAPS, DIAL_NUMBER, CREATE_CALENDAR_EVENT, SEND_WHATSAPP (requiresConfirmation=true), OPEN_SETTINGS, UI_CLICK, UI_INPUT, UI_TAP_COORDS, UI_SCROLL, UI_BACK, UI_WAIT, OBSERVE_SCREEN, SPEAK_RESPONSE.",
      screenDimensions,
      `Installed apps on device: ${appListPreview}`,
      'Return ONLY valid JSON: { "thought": "...", "steps": [ { "action": "...", "summary": "...", "requiresConfirmation": false, "params": {} } ] }',
    ]
      .filter(Boolean)
      .join("\n");

    const screenContext = body.uiTree ? `\n\nCurrent screen UI tree:\n${body.uiTree}` : "";
    const userParts = [{ text: `${prompt}${screenContext}` }];

    if (body.screenshotBase64) {
      userParts.push({
        inline_data: {
          mime_type: "image/jpeg",
          data: String(body.screenshotBase64),
        },
      });
    }

    const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`;
    const geminiRes = await fetch(geminiUrl, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": env.GEMINI_API_KEY,
      },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: systemInstruction }] },
        contents: [{ role: "user", parts: userParts }],
        generationConfig: {
          temperature: 0.2,
          responseMimeType: "application/json",
        },
      }),
    });

    const rawText = await geminiRes.text();
    if (!geminiRes.ok) {
      return jsonResponse({ error: `Gemini API error (${geminiRes.status})`, details: rawText }, geminiRes.status);
    }

    // Forward raw Gemini JSON response — Adi supports both direct plans and Gemini envelopes.
    return new Response(rawText, {
      status: 200,
      headers: {
        "Content-Type": "application/json; charset=UTF-8",
        ...corsHeaders(),
      },
    });
  },
};

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
  };
}

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=UTF-8",
      ...corsHeaders(),
    },
  });
}
