package com.aioperatingsys.adi.ai.cloud

import android.graphics.Bitmap
import android.util.Base64
import com.aioperatingsys.adi.agent.orchestrator.AgentPlan
import com.aioperatingsys.adi.agent.orchestrator.PlannedStep
import com.aioperatingsys.adi.ai.context.AgentContext
import com.aioperatingsys.adi.ai.context.ContextBuilder
import com.aioperatingsys.adi.ai.prompt.PromptTemplates
import com.aioperatingsys.adi.data.apps.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

  @Volatile
  var lastLatencyMs: Long = 0L
    private set

  @Volatile
  var lastTotalTokens: Int? = null
    private set

  @Volatile
  var lastCacheHit: Boolean = false
    private set

  suspend fun planCommand(
    apiKey: String,
    userPrompt: String,
    installedApps: List<AppInfo>,
    currentScreenUiTree: String? = null,
    screenshotBitmap: Bitmap? = null,
    modelId: String = "gemini-3.5-flash-lite",
    completedSteps: List<String> = emptyList(),
    recentTurns: List<String> = emptyList(),
    isFollowUp: Boolean = false,
  ): Result<AgentPlan> = withContext(Dispatchers.IO) {
    val startMs = System.currentTimeMillis()
    lastCacheHit = false
    runCatching {
      val builtContext = ContextBuilder.build(
        AgentContext(
          userPrompt = userPrompt,
          relevantApps = installedApps,
          uiTree = currentScreenUiTree,
          hasScreenshot = screenshotBitmap != null,
          completedSteps = completedSteps,
          executionState = if (isFollowUp) "OBSERVING_SCREEN" else "PLANNING",
          recentTurns = recentTurns,
        ),
      )

      val task = PromptTemplates.selectTask(
        prompt = userPrompt,
        hasUiTree = !currentScreenUiTree.isNullOrBlank(),
        hasScreenshot = screenshotBitmap != null,
        isFollowUp = isFollowUp,
      )
      val screenResolution = screenshotBitmap?.let { "${it.width}x${it.height}px" }
      val nowFormatted = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

      val systemInstruction = PromptTemplates.buildSystemInstruction(
        task = task,
        deviceTimeIso = nowFormatted,
        relevantAppsSummary = builtContext.appsSummary,
        screenResolution = screenResolution,
      )

      val userParts = JSONArray().apply {
        put(JSONObject().put("text", builtContext.userMessage))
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
            .put("responseMimeType", "application/json")
            .put("responseSchema", buildPlanResponseSchema()),
        )
      }

      val endpoint = URL(
        "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent",
      )
      val rawResponse = postJsonWithRetry(
        url = endpoint,
        body = payload.toString(),
        headers = mapOf("x-goog-api-key" to apiKey),
      )

      val root = JSONObject(rawResponse)
      lastTotalTokens = root.optJSONObject("usageMetadata")?.optInt("totalTokenCount")?.takeIf { it > 0 }
      val text = root
        .getJSONArray("candidates")
        .getJSONObject(0)
        .getJSONObject("content")
        .getJSONArray("parts")
        .getJSONObject(0)
        .getString("text")

      val plan = parsePlan(extractJsonObject(text))
      lastLatencyMs = System.currentTimeMillis() - startMs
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
    completedSteps: List<String> = emptyList(),
    recentTurns: List<String> = emptyList(),
    isFollowUp: Boolean = false,
  ): Result<AgentPlan> = withContext(Dispatchers.IO) {
    val startMs = System.currentTimeMillis()
    lastCacheHit = false
    runCatching {
      val trimmedUrl = proxyUrl.trim()
      require(trimmedUrl.startsWith("https://") || trimmedUrl.startsWith("http://")) {
        "Invalid Managed Proxy URL. Set an https:// endpoint in Adi Settings."
      }

      // Always redact and fence on-device for Managed mode too (never send raw PII/secrets)
      val builtContext = ContextBuilder.build(
        AgentContext(
          userPrompt = userPrompt,
          relevantApps = installedApps,
          uiTree = currentScreenUiTree,
          hasScreenshot = screenshotBitmap != null,
          completedSteps = completedSteps,
          executionState = if (isFollowUp) "OBSERVING_SCREEN" else "PLANNING",
          recentTurns = recentTurns,
        ),
      )

      val appsArray = JSONArray().apply {
        selectRelevantApps(userPrompt, installedApps, maxCount = 24).forEach { app ->
          put(JSONObject().put("label", app.label).put("packageName", app.packageName))
        }
      }

      val task = PromptTemplates.selectTask(
        prompt = userPrompt,
        hasUiTree = !currentScreenUiTree.isNullOrBlank(),
        hasScreenshot = screenshotBitmap != null,
        isFollowUp = isFollowUp,
      )

      val body = JSONObject().apply {
        put("prompt", builtContext.userMessage)
        put("promptVersion", "2.0")
        put("taskMode", task.name)
        put("model", modelId)
        put("clientTime", ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        put("installedApps", appsArray)
        if (completedSteps.isNotEmpty()) {
          put("completedSteps", JSONArray(completedSteps.takeLast(8)))
        }
        if (isFollowUp) {
          put("isFollowUp", true)
        }
        if (screenshotBitmap != null) {
          put("screenshotBase64", encodeBitmapAsBase64Jpeg(screenshotBitmap))
          put("screenWidth", screenshotBitmap.width)
          put("screenHeight", screenshotBitmap.height)
        }
      }

      val headers = buildMap {
        if (proxyAuthToken.isNotBlank()) put("Authorization", "Bearer ${proxyAuthToken.trim()}")
      }
      val rawResponse = postJsonWithRetry(
        url = URL(trimmedUrl),
        body = body.toString(),
        headers = headers,
      )

      val trimmed = rawResponse.trim()
      val root = JSONObject(trimmed)
      lastTotalTokens = root.optJSONObject("usageMetadata")?.optInt("totalTokenCount")?.takeIf { it > 0 }
      val planJson = if (root.has("steps")) {
        trimmed
      } else {
        extractJsonObject(
          root.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text"),
        )
      }
      val plan = parsePlan(planJson)
      lastLatencyMs = System.currentTimeMillis() - startMs
      plan
    }
  }

  private fun buildPlanResponseSchema(): JSONObject = JSONObject().apply {
    put("type", "OBJECT")
    put(
      "properties",
      JSONObject()
        .put("thought", JSONObject().put("type", "STRING"))
        .put(
          "steps",
          JSONObject()
            .put("type", "ARRAY")
            .put(
              "items",
              JSONObject()
                .put("type", "OBJECT")
                .put(
                  "properties",
                  JSONObject()
                    .put("action", JSONObject().put("type", "STRING"))
                    .put("summary", JSONObject().put("type", "STRING"))
                    .put("requiresConfirmation", JSONObject().put("type", "BOOLEAN"))
                    .put("params", JSONObject().put("type", "OBJECT")),
                )
                .put("required", JSONArray().put("action").put("summary").put("requiresConfirmation")),
            ),
        ),
    )
    put("required", JSONArray().put("thought").put("steps"))
  }

  private suspend fun postJsonWithRetry(
    url: URL,
    body: String,
    headers: Map<String, String>,
    maxRetries: Int = 2,
  ): String {
    var attempt = 0
    var lastError: Throwable? = null
    while (attempt <= maxRetries) {
      var conn: HttpURLConnection? = null
      try {
        conn = (url.openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 15_000
          readTimeout = 35_000
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=UTF-8")
          headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code in 200..299) return raw
        if (code in RETRYABLE_HTTP_CODES && attempt < maxRetries) {
          delay(500L * (1 shl attempt))
          attempt++
          continue
        }
        error("LLM API error ($code): ${raw.take(300)}")
      } catch (e: java.io.IOException) {
        lastError = e
        if (attempt < maxRetries) {
          delay(500L * (1 shl attempt))
          attempt++
        } else {
          throw e
        }
      } finally {
        conn?.disconnect()
      }
    }
    throw lastError ?: IllegalStateException("Network request failed")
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
    private val RETRYABLE_HTTP_CODES = setOf(429, 500, 502, 503, 504)
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 40
    private val planCache = ConcurrentHashMap<String, Pair<Long, AgentPlan>>()

    /**
     * Recovers a valid JSON object string even when wrapped in markdown fences
     * or surrounded by brief stray text.
     */
    internal fun extractJsonObject(raw: String): String {
      val cleaned = raw.trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
      val start = cleaned.indexOf('{')
      val end = cleaned.lastIndexOf('}')
      return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
    }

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
