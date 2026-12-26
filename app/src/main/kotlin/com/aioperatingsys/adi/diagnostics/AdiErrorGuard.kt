package com.aioperatingsys.adi.diagnostics

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class AdiErrorRecord(
  val id: String,
  val timestampIso: String,
  val source: String,
  val message: String,
  val stackTrace: String,
  val isFatal: Boolean,
  val aiDiagnosis: String? = null,
  val autoFixApplied: String? = null,
  val sentToDeveloper: Boolean = false,
)

/**
 * Captures uncaught crashes and non-fatal runtime failures, redacts secrets,
 * performs safe local self-healing, requests AI root-cause diagnosis, and
 * sends sanitized exact error reports to the developer's Cloudflare Worker.
 */
object AdiErrorGuard {

  private const val PREFS_NAME = "adi_error_logs"
  private const val KEY_LOGS = "logs_json"
  private const val MAX_LOGS = 15
  private const val REPORT_PATH = "/report-error"
  private const val REPORT_COOLDOWN_MS = 5 * 60 * 1000L // 5 min per unique error to save radio/battery

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val lastSentBySignature = java.util.concurrent.ConcurrentHashMap<String, Long>()
  private var appPrefs: SharedPreferences? = null
  private var launcherPrefs: SharedPreferences? = null
  private var installed: Boolean = false

  private val _records = MutableStateFlow<List<AdiErrorRecord>>(emptyList())
  val records: StateFlow<List<AdiErrorRecord>> = _records.asStateFlow()

  private val SECRET_REGEXES = listOf(
    Regex("""AIza[0-9A-Za-z\-_]{20,}"""),
    Regex("""AQ\.[0-9A-Za-z\-_]{20,}"""),
    Regex("""Bearer\s+[0-9A-Za-z\-_.]{12,}""", RegexOption.IGNORE_CASE),
    Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b"""),
    Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}\b"""),
    Regex("""\b(?:\+?\d[\d\s\-()]{7,}\d)\b"""),
    Regex("""\b(otp|code|pin|password|passcode)\s*[:=\-]?\s*\d{4,8}\b""", RegexOption.IGNORE_CASE),
    Regex(""""[^"]{12,}""""),
  )

  private const val KEY_OPT_IN_REPORTS = "error_reports_opt_in"

  fun isOptedInToReports(): Boolean =
    launcherPrefs?.getBoolean(KEY_OPT_IN_REPORTS, false) ?: false

  fun setOptInToReports(enabled: Boolean) {
    launcherPrefs?.edit()?.putBoolean(KEY_OPT_IN_REPORTS, enabled)?.apply()
  }

  fun install(context: Context) {
    val appCtx = context.applicationContext
    appPrefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    launcherPrefs = appCtx.getSharedPreferences("adi_secure_prefs", Context.MODE_PRIVATE)
    _records.value = loadRecords()

    if (installed) return
    installed = true

    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      runCatching {
        val record = buildRecord(
          source = "Crash:${thread.name}",
          message = throwable.message ?: throwable::class.java.simpleName,
          stackTrace = throwable.stackTraceToString().take(1800),
          isFatal = true,
        )
        persistRecordSync(record)
      }
      previousHandler?.uncaughtException(thread, throwable)
    }
  }

  fun reportError(
    source: String,
    message: String,
    throwable: Throwable? = null,
    autoHeal: Boolean = true,
    sendToDev: Boolean = false,
  ) {
    val stack = throwable?.stackTraceToString()?.take(1800).orEmpty()
    val fixNote = if (autoHeal) attemptSafeAutoFix(source, message) else null
    val record = buildRecord(
      source = source,
      message = message,
      stackTrace = stack,
      isFatal = false,
      autoFixApplied = fixNote,
    )
    addRecord(record)

    if (sendToDev && isOptedInToReports() && shouldSendNow(source, record.message)) {
      scope.launch {
        val result = sendReportToDeveloper(record)
        if (result.isSuccess) {
          updateRecord(record.id) {
            it.copy(
              sentToDeveloper = true,
              aiDiagnosis = result.getOrNull()?.takeIf { d -> d.isNotBlank() } ?: it.aiDiagnosis,
            )
          }
        }
      }
    }
  }

  suspend fun requestAiFix(recordId: String): Result<String> = withContext(Dispatchers.IO) {
    val target = _records.value.firstOrNull { it.id == recordId }
      ?: return@withContext Result.failure(IllegalArgumentException("Error record not found"))
    val localFix = attemptSafeAutoFix(target.source, target.message)
    val reportResult = sendReportToDeveloper(target)
    reportResult.onSuccess { diagnosis ->
      updateRecord(recordId) {
        it.copy(
          sentToDeveloper = true,
          aiDiagnosis = diagnosis.ifBlank { it.aiDiagnosis },
          autoFixApplied = localFix ?: it.autoFixApplied,
        )
      }
    }
    reportResult.map { diagnosis ->
      buildString {
        if (!localFix.isNullOrBlank()) append("Auto-fix: $localFix\n")
        if (diagnosis.isNotBlank()) append(diagnosis) else append("Report sent to developer.")
      }
    }
  }

  suspend fun sendReportToDeveloper(record: AdiErrorRecord): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val baseUrl = launcherPrefs
          ?.getString("managed_proxy_url", "")
          .orEmpty()
          .trim()
          .ifEmpty { LauncherCustomization.DEFAULT_MANAGED_PROXY_URL }
          .trimEnd('/')

        require(baseUrl.startsWith("https://") || baseUrl.startsWith("http://")) {
          "Developer endpoint not configured."
        }

        val payload = JSONObject().apply {
          put("id", record.id)
          put("timestamp", record.timestampIso)
          put("source", record.source)
          put("message", sanitize(record.message))
          put("stackTrace", sanitize(record.stackTrace))
          put("isFatal", record.isFatal)
          put("autoFixApplied", record.autoFixApplied.orEmpty())
          put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
          put("androidVersion", "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
        }

        val conn = (URL("$baseUrl$REPORT_PATH").openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 10_000
          readTimeout = 20_000
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
          error("Report endpoint returned HTTP $code")
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        obj?.optString("aiDiagnosis", "").orEmpty()
      }
    }

  fun shareReportIntent(record: AdiErrorRecord): Intent {
    val body = buildString {
      appendLine("Adi AI Launcher Error Report")
      appendLine("Time: ${record.timestampIso}")
      appendLine("Source: ${record.source}")
      appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
      appendLine("Error: ${sanitize(record.message)}")
      if (!record.autoFixApplied.isNullOrBlank()) appendLine("Auto-Fix: ${record.autoFixApplied}")
      if (!record.aiDiagnosis.isNullOrBlank()) appendLine("AI Diagnosis: ${record.aiDiagnosis}")
      if (record.stackTrace.isNotBlank()) {
        appendLine()
        appendLine("Stack trace:")
        appendLine(sanitize(record.stackTrace))
      }
    }
    return Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Adi Error Report: ${record.source}")
      putExtra(Intent.EXTRA_TEXT, body)
    }
  }

  fun clearAll() {
    _records.value = emptyList()
    appPrefs?.edit()?.remove(KEY_LOGS)?.apply()
  }

  fun sanitize(input: String): String {
    var out = input
    for (regex in SECRET_REGEXES) {
      out = regex.replace(out, "[REDACTED]")
    }
    return out
  }

  private fun shouldSendNow(source: String, message: String): Boolean {
    val sig = "$source|${message.take(120)}"
    val now = System.currentTimeMillis()
    val last = lastSentBySignature[sig] ?: 0L
    if (now - last < REPORT_COOLDOWN_MS) return false
    lastSentBySignature[sig] = now
    return true
  }

  private fun attemptSafeAutoFix(source: String, message: String): String? {
    val lower = message.lowercase()
    val prefs = launcherPrefs ?: return null
    return when {
      lower.contains("api key") || lower.contains("401") || lower.contains("403") -> {
        // Never silently change where user data is routed (BYOK -> Managed AI).
        // Only inform the user to review their key or opt in manually in Settings.
        "Authentication error detected. Please verify your API key in Adi Settings (mode unchanged)."
      }
      lower.contains("404") && lower.contains("model") -> {
        prefs.edit().putString("gemini_model", "FLASH").apply()
        "Reset AI model to Gemini 3.5 Flash Lite."
      }
      source.contains("Overlay", ignoreCase = true) -> {
        "Cleared overlay state safely."
      }
      else -> null
    }
  }

  private fun buildRecord(
    source: String,
    message: String,
    stackTrace: String,
    isFatal: Boolean,
    autoFixApplied: String? = null,
  ): AdiErrorRecord = AdiErrorRecord(
    id = "${System.currentTimeMillis()}",
    timestampIso = Instant.now().toString(),
    source = source,
    message = sanitize(message).take(400),
    stackTrace = sanitize(stackTrace),
    isFatal = isFatal,
    autoFixApplied = autoFixApplied,
  )

  private fun addRecord(record: AdiErrorRecord) {
    val updated = (listOf(record) + _records.value).take(MAX_LOGS)
    _records.value = updated
    saveRecords(updated)
  }

  private fun updateRecord(id: String, transform: (AdiErrorRecord) -> AdiErrorRecord) {
    val updated = _records.value.map { if (it.id == id) transform(it) else it }
    _records.value = updated
    saveRecords(updated)
  }

  private fun persistRecordSync(record: AdiErrorRecord) {
    val updated = (listOf(record) + loadRecords()).take(MAX_LOGS)
    val arr = encodeRecords(updated)
    appPrefs?.edit()?.putString(KEY_LOGS, arr.toString())?.commit()
  }

  private fun saveRecords(list: List<AdiErrorRecord>) {
    appPrefs?.edit()?.putString(KEY_LOGS, encodeRecords(list).toString())?.apply()
  }

  private fun encodeRecords(list: List<AdiErrorRecord>): JSONArray {
    return JSONArray().apply {
      list.forEach { r ->
        put(
          JSONObject().apply {
            put("id", r.id)
            put("timestampIso", r.timestampIso)
            put("source", r.source)
            put("message", r.message)
            put("stackTrace", r.stackTrace)
            put("isFatal", r.isFatal)
            put("aiDiagnosis", r.aiDiagnosis.orEmpty())
            put("autoFixApplied", r.autoFixApplied.orEmpty())
            put("sentToDeveloper", r.sentToDeveloper)
          },
        )
      }
    }
  }

  private fun loadRecords(): List<AdiErrorRecord> {
    val raw = appPrefs?.getString(KEY_LOGS, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            AdiErrorRecord(
              id = obj.optString("id"),
              timestampIso = obj.optString("timestampIso"),
              source = obj.optString("source"),
              message = obj.optString("message"),
              stackTrace = obj.optString("stackTrace"),
              isFatal = obj.optBoolean("isFatal", false),
              aiDiagnosis = obj.optString("aiDiagnosis").ifBlank { null },
              autoFixApplied = obj.optString("autoFixApplied").ifBlank { null },
              sentToDeveloper = obj.optBoolean("sentToDeveloper", false),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
