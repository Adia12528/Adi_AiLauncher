package com.aioperatingsys.adi.ai.cloud

import android.graphics.Bitmap
import android.util.Base64
import com.aioperatingsys.adi.agent.orchestrator.AgentPlan
import com.aioperatingsys.adi.agent.orchestrator.PlannedStep
import com.aioperatingsys.adi.data.apps.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/**
 * Direct BYOK REST client for Gemini 2.5 Flash structured action planning
 * with optional multimodal screenshot input for Vision fallback & screen Q&A.
 */
class GeminiClient {

  suspend fun planCommand(
    apiKey: String,
    userPrompt: String,
    installedApps: List<AppInfo>,
    currentScreenUiTree: String? = null,
    screenshotBitmap: Bitmap? = null,
    modelId: String = "gemini-3.5-flash-lite",
  ): Result<AgentPlan> = withContext(Dispatchers.IO) {
    val canCache = currentScreenUiTree.isNullOrBlank() && screenshotBitmap == null
    val cacheKey = if (canCache) "byok|$modelId|${userPrompt.trim().lowercase()}" else null
    if (cacheKey != null) {
      getCachedPlan(cacheKey)?.let { return@withContext Result.success(it) }
    }
    runCatching {
      val appListPreview = selectRelevantApps(userPrompt, installedApps, maxCount = 24)
        .joinToString(", ") { "${it.label} (${it.packageName})" }

      val screenDimensions = screenshotBitmap?.let {
        "Screen resolution: ${it.width}x${it.height}px."
      }.orEmpty()
      val nowFormatted = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

      val systemInstruction = """
        You are Adi, an agentic Android launcher assistant.
        Current device local date/time: $nowFormatted
        Convert the user's request into a JSON plan of executable Android actions.
        
        Supported actions and their params:
        - OPEN_APP: {"app": "<app label or packageName>"}
        - SET_ALARM: {"hour": "0-23", "minute": "0-59", "message": "<optional label>"}
        - SET_TIMER: {"seconds": "<integer>", "message": "<optional label>"}
        - SET_DND: {"enabled": "true|false"}
        - SET_BRIGHTNESS: {"percent": "5-100"}
        - SEARCH_YOUTUBE: {"query": "<search query>"}
        - WEB_SEARCH: {"query": "<web search query>"}
        - NAVIGATE_MAPS: {"destination": "<place or address>"}
        - DIAL_NUMBER: {"phone": "<phone number>"}
        - CREATE_CALENDAR_EVENT: {"title": "<event title>", "description": "<optional>", "startTimeMillis": "<optional epoch ms>"}
        - SEND_WHATSAPP: {"recipient": "<name or phone>", "message": "<text>"} (MUST set requiresConfirmation=true)
        - OPEN_SETTINGS: {"setting": "wifi|bluetooth|display|sound|battery|general"}
        - UI_CLICK: {"target": "<visible button/item text, description, or viewId>"}
        - UI_INPUT: {"target": "<optional field hint/id>", "text": "<text to type>"}
        - UI_TAP_COORDS: {"x": "<pixel x>", "y": "<pixel y>"} (use when UI tree lacks labels and screenshot is attached)
        - UI_SCROLL: {"direction": "down|up"}
        - UI_BACK: {}
        - UI_WAIT: {"ms": "<milliseconds, e.g. 1000>"}
        - OBSERVE_SCREEN: {} (use after OPEN_APP or UI_CLICK when you need to inspect the new screen before deciding the next UI steps)
        - SPEAK_RESPONSE: {"text": "<short answer or screen summary to user>"}
        
        $screenDimensions
        Installed apps on device: $appListPreview
        
        Return ONLY valid JSON matching this schema:
        {
          "thought": "<brief reasoning>",
          "steps": [
            {
              "action": "<ACTION_NAME>",
              "summary": "<human-readable step description>",
              "requiresConfirmation": false,
              "params": { "<key>": "<value>" }
            }
          ]
        }
      """.trimIndent()

      val screenContext = currentScreenUiTree?.takeIf { it.isNotBlank() }
        ?.let { "\n\nCurrent screen UI tree:\n$it" }
        .orEmpty()

      val userParts = JSONArray().apply {
        put(JSONObject().put("text", "$userPrompt$screenContext"))
        if (screenshotBitmap != null) {
          val jpegBase64 = encodeBitmapAsBase64Jpeg(screenshotBitmap)
          put(
            JSONObject().put(
              "inline_data",
              JSONObject()
                .put("mime_type", "image/jpeg")
                .put("data", jpegBase64),
            ),
          )
        }
      }

      val payload = JSONObject().apply {
        put(
          "system_instruction",
          JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))),
        )
        put(
          "contents",
          JSONArray().put(
            JSONObject()
              .put("role", "user")
              .put("parts", userParts),
          ),
        )
        put(
          "generationConfig",
          JSONObject()
            .put("temperature", 0.2)
            .put("responseMimeType", "application/json"),
        )
      }

      val endpoint = URL(
        "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent",
      )
      val conn = (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 35_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        setRequestProperty("x-goog-api-key", apiKey)
      }

      OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
        writer.write(payload.toString())
      }

      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val rawResponse = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
      conn.disconnect()

      if (code !in 200..299) {
        error("Gemini API error ($code): $rawResponse")
      }

      val root = JSONObject(rawResponse)
      val text = root
        .getJSONArray("candidates")
        .getJSONObject(0)
        .getJSONObject("content")
        .getJSONArray("parts")
        .getJSONObject(0)
        .getString("text")
        .trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()

      val plan = parsePlan(text)
      if (cacheKey != null) putCachedPlan(cacheKey, plan)
      plan
    }
  }

  /**
   * Managed Backend Proxy (Zero-Key Experience).
   * Posts a structured request to a configured backend proxy endpoint that holds
   * the Gemini API key server-side. Supports either a direct `{thought, steps}`
   * JSON response or a standard Gemini `candidates[0].content.parts[0].text` envelope.
   */
  suspend fun planCommandViaProxy(
    proxyUrl: String,
    userPrompt: String,
    installedApps: List<AppInfo>,
    currentScreenUiTree: String? = null,
    screenshotBitmap: Bitmap? = null,
    modelId: String = "gemini-3.5-flash-lite",
    proxyAuthToken: String = "",
  ): Result<AgentPlan> = withContext(Dispatchers.IO) {
    val canCache = currentScreenUiTree.isNullOrBlank() && screenshotBitmap == null
    val cacheKey = if (canCache) "proxy|$modelId|${userPrompt.trim().lowercase()}" else null
    if (cacheKey != null) {
      getCachedPlan(cacheKey)?.let { return@withContext Result.success(it) }
    }
    runCatching {
      val trimmedUrl = proxyUrl.trim()
      require(trimmedUrl.startsWith("https://") || trimmedUrl.startsWith("http://")) {
        "Invalid Managed Proxy URL. Set an https:// endpoint in Adi Settings."
      }

      val appsArray = JSONArray().apply {
        selectRelevantApps(userPrompt, installedApps, maxCount = 24).forEach { app ->
          put(JSONObject().put("label", app.label).put("packageName", app.packageName))
        }
      }

      val body = JSONObject().apply {
        put("prompt", userPrompt)
        put("model", modelId)
        put("clientTime", ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        put("installedApps", appsArray)
        if (!currentScreenUiTree.isNullOrBlank()) {
          put("uiTree", currentScreenUiTree)
        }
        if (screenshotBitmap != null) {
          put("screenshotBase64", encodeBitmapAsBase64Jpeg(screenshotBitmap))
          put("screenWidth", screenshotBitmap.width)
          put("screenHeight", screenshotBitmap.height)
        }
      }

      val conn = (URL(trimmedUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 35_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        if (proxyAuthToken.isNotBlank()) {
          setRequestProperty("Authorization", "Bearer ${proxyAuthToken.trim()}")
        }
      }

      OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
        writer.write(body.toString())
      }

      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val rawResponse = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
      conn.disconnect()

      if (code !in 200..299) {
        error("Managed Proxy error ($code): $rawResponse")
      }

      val trimmed = rawResponse.trim()
      val root = JSONObject(trimmed)
      val planJson = if (root.has("steps")) {
        trimmed
      } else {
        root.getJSONArray("candidates")
          .getJSONObject(0)
          .getJSONObject("content")
          .getJSONArray("parts")
          .getJSONObject(0)
          .getString("text")
          .trim()
          .removePrefix("```json")
          .removePrefix("```")
          .removeSuffix("```")
          .trim()
      }
      val plan = parsePlan(planJson)
      if (cacheKey != null) putCachedPlan(cacheKey, plan)
      plan
    }
  }

  private fun encodeBitmapAsBase64Jpeg(bitmap: Bitmap): String {
    val maxWidth = 1080
    val scaled = if (bitmap.width > maxWidth) {
      val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
      val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true)
    } else {
      bitmap
    }
    val baos = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 75, baos)
    if (scaled !== bitmap) scaled.recycle()
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
  }

  internal fun parsePlan(jsonText: String): AgentPlan {
    val obj = JSONObject(jsonText)
    val thought = obj.optString("thought", "")
    val stepsArray = obj.optJSONArray("steps") ?: JSONArray()
    val steps = buildList {
      for (i in 0 until stepsArray.length()) {
        val stepObj = stepsArray.getJSONObject(i)
        val paramsObj = stepObj.optJSONObject("params") ?: JSONObject()
        val params = buildMap {
          val keys = paramsObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            put(k, paramsObj.optString(k, ""))
          }
        }
        val action = stepObj.optString("action", "SPEAK_RESPONSE").uppercase()
        val requiresConfirm = stepObj.optBoolean("requiresConfirmation", false) ||
          action in SENSITIVE_ACTIONS
        add(
          PlannedStep(
            action = action,
            summary = stepObj.optString("summary", action),
            requiresConfirmation = requiresConfirm,
            params = params,
          ),
        )
      }
    }
    return AgentPlan(thought = thought, steps = steps)
  }

  companion object {
    private val SENSITIVE_ACTIONS = setOf("SEND_WHATSAPP", "DIAL_NUMBER")
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 40
    private val planCache = ConcurrentHashMap<String, Pair<Long, AgentPlan>>()

    private fun getCachedPlan(key: String): AgentPlan? {
      val entry = planCache[key] ?: return null
      return if (System.currentTimeMillis() - entry.first <= CACHE_TTL_MS) {
        entry.second
      } else {
        planCache.remove(key)
        null
      }
    }

    private fun putCachedPlan(key: String, plan: AgentPlan) {
      if (planCache.size >= MAX_CACHE_ENTRIES) {
        val oldestKey = planCache.entries.minByOrNull { it.value.first }?.key
        if (oldestKey != null) planCache.remove(oldestKey)
      }
      planCache[key] = System.currentTimeMillis() to plan
    }

    internal fun selectRelevantApps(
      prompt: String,
      installedApps: List<AppInfo>,
      maxCount: Int = 24,
    ): List<AppInfo> {
      if (installedApps.size <= maxCount) return installedApps
      val tokens = prompt.lowercase()
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length >= 2 }
        .toSet()
      if (tokens.isEmpty()) return installedApps.take(maxCount)
      return installedApps
        .sortedByDescending { app ->
          val label = app.label.lowercase()
          val pkg = app.packageName.lowercase()
          var score = 0
          for (tok in tokens) {
            if (label == tok) score += 10
            else if (label.contains(tok)) score += 6
            else if (pkg.contains(tok)) score += 3
          }
          score
        }
        .take(maxCount)
    }
  }
}
