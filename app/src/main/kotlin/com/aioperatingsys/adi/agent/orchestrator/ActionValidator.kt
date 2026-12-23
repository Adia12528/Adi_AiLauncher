package com.aioperatingsys.adi.agent.orchestrator

/**
 * Result of validating a single LLM-planned step before execution.
 */
sealed interface StepValidationResult {
  data class Valid(val sanitizedStep: PlannedStep) : StepValidationResult
  data class Invalid(val reason: String, val action: String) : StepValidationResult
}

data class PlanValidationReport(
  val validSteps: List<PlannedStep>,
  val rejectedSteps: List<StepValidationResult.Invalid>,
) {
  val isFullyValid: Boolean get() = rejectedSteps.isEmpty()
}

/**
 * Strict pre-execution validator for every LLM-generated agent step.
 * - Rejects unknown/hallucinated tools
 * - Validates required parameters and safe value ranges
 * - Enforces immutable confirmation policy on sensitive actions even if LLM omitted it
 */
object ActionValidator {

  val SUPPORTED_ACTIONS: Set<String> = setOf(
    "OPEN_APP",
    "SET_ALARM",
    "SET_TIMER",
    "SET_DND",
    "SET_BRIGHTNESS",
    "SEARCH_YOUTUBE",
    "WEB_SEARCH",
    "NAVIGATE_MAPS",
    "DIAL_NUMBER",
    "CREATE_CALENDAR_EVENT",
    "SEND_WHATSAPP",
    "OPEN_SETTINGS",
    "UI_CLICK",
    "UI_INPUT",
    "UI_TAP_COORDS",
    "UI_SCROLL",
    "UI_BACK",
    "UI_WAIT",
    "OBSERVE_SCREEN",
    "SPEAK_RESPONSE",
  )

  val SENSITIVE_ACTIONS: Set<String> = setOf("SEND_WHATSAPP", "DIAL_NUMBER")

  private val ALLOWED_SETTINGS = setOf("wifi", "wi-fi", "bluetooth", "display", "sound", "battery", "general")

  fun validatePlan(
    steps: List<PlannedStep>,
    confirmAllActions: Boolean = false,
  ): PlanValidationReport {
    val valid = mutableListOf<PlannedStep>()
    val rejected = mutableListOf<StepValidationResult.Invalid>()
    for (step in steps) {
      when (val res = validateStep(step, confirmAllActions)) {
        is StepValidationResult.Valid -> valid += res.sanitizedStep
        is StepValidationResult.Invalid -> rejected += res
      }
    }
    return PlanValidationReport(validSteps = valid, rejectedSteps = rejected)
  }

  fun validateStep(
    step: PlannedStep,
    confirmAllActions: Boolean = false,
  ): StepValidationResult {
    val action = step.action.trim().uppercase()
    if (action !in SUPPORTED_ACTIONS) {
      return StepValidationResult.Invalid("Unsupported action: $action", action)
    }

    val p = step.params.toMutableMap()
    val error: String? = when (action) {
      "OPEN_APP" -> if (p["app"].isNullOrBlank()) "OPEN_APP requires non-empty 'app'" else null
      "SET_ALARM" -> {
        val h = p["hour"]?.toIntOrNull()
        val m = p["minute"]?.toIntOrNull() ?: 0
        when {
          h == null || h !in 0..23 -> "SET_ALARM requires 'hour' in 0..23"
          m !in 0..59 -> "SET_ALARM requires 'minute' in 0..59"
          else -> {
            p["hour"] = h.toString()
            p["minute"] = m.toString()
            null
          }
        }
      }
      "SET_TIMER" -> {
        val s = p["seconds"]?.toIntOrNull()
        if (s == null || s !in 1..86_400) "SET_TIMER requires 'seconds' in 1..86400" else null
      }
      "SET_DND" -> {
        val b = p["enabled"]?.lowercase()
        if (b != "true" && b != "false") "SET_DND requires 'enabled' as true or false" else null
      }
      "SET_BRIGHTNESS" -> {
        val pct = p["percent"]?.toIntOrNull()
        if (pct == null || pct !in 5..100) "SET_BRIGHTNESS requires 'percent' in 5..100" else null
      }
      "SEARCH_YOUTUBE", "WEB_SEARCH" ->
        if (p["query"].isNullOrBlank()) "$action requires non-empty 'query'" else null
      "NAVIGATE_MAPS" ->
        if (p["destination"].isNullOrBlank()) "NAVIGATE_MAPS requires non-empty 'destination'" else null
      "DIAL_NUMBER" -> {
        val phone = p["phone"].orEmpty().filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (phone.length < 3) {
          "DIAL_NUMBER requires a valid 'phone' number"
        } else {
          p["phone"] = phone
          null
        }
      }
      "CREATE_CALENDAR_EVENT" ->
        if (p["title"].isNullOrBlank()) "CREATE_CALENDAR_EVENT requires non-empty 'title'" else null
      "SEND_WHATSAPP" -> when {
        p["recipient"].isNullOrBlank() -> "SEND_WHATSAPP requires non-empty 'recipient'"
        p["message"].isNullOrBlank() -> "SEND_WHATSAPP requires non-empty 'message'"
        else -> null
      }
      "OPEN_SETTINGS" -> {
        val s = p["setting"]?.lowercase()?.trim().orEmpty()
        if (s !in ALLOWED_SETTINGS) "OPEN_SETTINGS requires one of $ALLOWED_SETTINGS" else null
      }
      "UI_CLICK" -> if (p["target"].isNullOrBlank()) "UI_CLICK requires non-empty 'target'" else null
      "UI_INPUT" -> if (p["text"].isNullOrBlank()) "UI_INPUT requires non-empty 'text'" else null
      "UI_TAP_COORDS" -> {
        val x = p["x"]?.toFloatOrNull()
        val y = p["y"]?.toFloatOrNull()
        if (x == null || y == null || x < 0f || y < 0f) {
          "UI_TAP_COORDS requires non-negative numeric 'x' and 'y'"
        } else {
          null
        }
      }
      "UI_SCROLL" -> {
        val d = p["direction"]?.lowercase()
        if (d != "up" && d != "down") "UI_SCROLL requires 'direction' as 'up' or 'down'" else null
      }
      "UI_WAIT" -> {
        val ms = p["ms"]?.toLongOrNull() ?: 1000L
        p["ms"] = ms.coerceIn(100L, 5000L).toString()
        null
      }
      "UI_BACK", "OBSERVE_SCREEN" -> null
      "SPEAK_RESPONSE" -> if (p["text"].isNullOrBlank()) "SPEAK_RESPONSE requires non-empty 'text'" else null
      else -> "Unsupported action: $action"
    }

    if (error != null) {
      return StepValidationResult.Invalid(error, action)
    }

    // Immutable SafetyGate policy: sensitive actions ALWAYS require user confirmation
    val enforceConfirmation = confirmAllActions ||
      step.requiresConfirmation ||
      action in SENSITIVE_ACTIONS

    return StepValidationResult.Valid(
      step.copy(
        action = action,
        summary = step.summary.trim().ifBlank { action },
        requiresConfirmation = enforceConfirmation,
        params = p.toMap(),
      ),
    )
  }
}
