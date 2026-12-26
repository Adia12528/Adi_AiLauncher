package com.aioperatingsys.adi.agent.orchestrator

import android.content.Context
import com.aioperatingsys.adi.agent.accessibility.AdiAccessibilityService
import com.aioperatingsys.adi.agent.intent.ActionExecutionResult
import com.aioperatingsys.adi.agent.intent.IntentExecutor
import com.aioperatingsys.adi.ai.cloud.GeminiClient
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.diagnostics.AdiErrorGuard
import com.aioperatingsys.adi.ui.overlay.AdiOverlayService
import com.aioperatingsys.adi.ui.overlay.OverlayController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates Gemini planning, SafetyGate confirmations, IntentExecutor,
 * AdiAccessibilityService UI automation, and the floating overlay pill.
 */
class AgentOrchestrator(
  private val context: Context,
  private val geminiClient: GeminiClient,
  private val intentExecutor: IntentExecutor,
) {

  private val _state = MutableStateFlow<OrchestratorState>(OrchestratorState.Idle)
  val state: StateFlow<OrchestratorState> = _state.asStateFlow()

  private var pendingSteps: List<PlannedStep> = emptyList()
  private var currentIndex: Int = 0
  private var cachedApps: List<AppInfo> = emptyList()
  private var activeApiKey: String = ""
  private var activeProxyUrl: String = ""
  private var activeProxyToken: String = ""
  private var useManagedProxy: Boolean = false
  private var activeModelId: String = "gemini-3.5-flash-lite"
  private var originalPrompt: String = ""
  private var activeConfirmAll: Boolean = false
  private var replanRound: Int = 0
  private var runStartedAtMs: Long = 0L
  private val executionLog = mutableListOf<String>()
  private val recentTurns = mutableListOf<String>()
  @Volatile
  private var cancelled: Boolean = false

  init {
    OverlayController.onStopClicked = { cancelExecution() }
  }

  suspend fun runPrompt(
    apiKey: String,
    prompt: String,
    installedApps: List<AppInfo>,
    confirmAllActions: Boolean = false,
    modelId: String = "gemini-3.5-flash-lite",
    proxyUrl: String = "",
    proxyToken: String = "",
    useProxy: Boolean = false,
  ) {
    cancelled = false
    runStartedAtMs = System.currentTimeMillis()
    activeApiKey = apiKey
    activeProxyUrl = proxyUrl
    activeProxyToken = proxyToken
    useManagedProxy = useProxy
    activeModelId = modelId
    originalPrompt = prompt
    activeConfirmAll = confirmAllActions
    replanRound = 0
    _state.value = OrchestratorState.Planning(prompt)
    AdiOverlayService.show(context, "Adi: Planning...")
    executionLog.clear()
    recentTurns += "User: ${prompt.take(120)}"
    if (recentTurns.size > 6) recentTurns.removeAt(0)
    cachedApps = installedApps

    planAndExecute(prompt, isFollowUp = false)
  }

  private suspend fun planAndExecute(promptForPlanner: String, isFollowUp: Boolean = false) {
    if (System.currentTimeMillis() - runStartedAtMs > MAX_RUN_DURATION_MS) {
      AdiOverlayService.hide(context)
      _state.value = OrchestratorState.Error("Task timed out after 90s.")
      return
    }
    val a11y = AdiAccessibilityService.instance
    val activePkg = AdiAccessibilityService.activePackage.value
    val isSensitiveActiveApp = ActionValidator.isSensitiveApp(activePkg)
    val uiNodes = a11y?.dumpInteractiveNodes().orEmpty()
    val uiTree = if (isSensitiveActiveApp) null else a11y?.formatUiTreeForPrompt()
    val needsVision = a11y != null && !isSensitiveActiveApp && (
      uiNodes.size < 3 ||
        VISION_KEYWORDS.any { promptForPlanner.contains(it, ignoreCase = true) }
      )
    val screenshot = if (needsVision) {
      AdiOverlayService.show(context, "Adi: Sending screenshot...")
      a11y.captureScreenBitmap()
    } else {
      null
    }

    val planResult = if (useManagedProxy) {
      geminiClient.planCommandViaProxy(
        proxyUrl = activeProxyUrl,
        userPrompt = promptForPlanner,
        installedApps = cachedApps,
        currentScreenUiTree = uiTree,
        screenshotBitmap = screenshot,
        modelId = activeModelId,
        proxyAuthToken = activeProxyToken,
        completedSteps = executionLog.toList(),
        recentTurns = recentTurns.toList(),
        isFollowUp = isFollowUp,
      )
    } else {
      geminiClient.planCommand(
        apiKey = activeApiKey,
        userPrompt = promptForPlanner,
        installedApps = cachedApps,
        currentScreenUiTree = uiTree,
        screenshotBitmap = screenshot,
        modelId = activeModelId,
        completedSteps = executionLog.toList(),
        recentTurns = recentTurns.toList(),
        isFollowUp = isFollowUp,
      )
    }
    planResult.fold(
      onSuccess = { plan ->
        if (cancelled) return
        if (plan.steps.isEmpty()) {
          AdiOverlayService.hide(context)
          _state.value = OrchestratorState.Completed(
            plan.thought.ifBlank {
              if (executionLog.isEmpty()) "No actions needed." else executionLog.joinToString(" • ")
            },
          )
          return
        }
        val validation = ActionValidator.validatePlan(
          steps = plan.steps.take(MAX_TOTAL_STEPS),
          confirmAllActions = activeConfirmAll,
          activePackage = activePkg,
        )
        // Strict: do NOT silently run partial plans if any step was invalid/blocked.
        if (validation.rejectedSteps.isNotEmpty()) {
          val reason = validation.rejectedSteps.joinToString("; ") { "${it.action}: ${it.reason}" }
          AdiOverlayService.hide(context)
          _state.value = OrchestratorState.Error("Plan rejected by safety validator: $reason")
          return
        }
        pendingSteps = validation.validSteps
        currentIndex = 0
        executeFromCurrent()
      },
      onFailure = { error ->
        AdiOverlayService.hide(context)
        val msg = error.message ?: "Planning failed"
        AdiErrorGuard.reportError(
          source = "AgentOrchestrator.planAndExecute",
          message = msg,
          throwable = error,
          autoHeal = true,
          sendToDev = false,
        )
        _state.value = OrchestratorState.Error(msg)
      },
    )
  }

  suspend fun confirmPendingStep() {
    if (_state.value !is OrchestratorState.AwaitingConfirmation) return
    val step = pendingSteps.getOrNull(currentIndex) ?: return
    val result = executeStep(step)
    handleStepResult(step, result)
    if (_state.value !is OrchestratorState.Error) {
      currentIndex++
      executeFromCurrent()
    }
  }

  fun cancelExecution() {
    cancelled = true
    pendingSteps = emptyList()
    currentIndex = 0
    AdiOverlayService.hide(context)
    _state.value = OrchestratorState.Completed("Task cancelled.")
  }

  fun resetToIdle() {
    AdiOverlayService.hide(context)
    _state.value = OrchestratorState.Idle
  }

  private suspend fun executeFromCurrent() {
    while (currentIndex < pendingSteps.size) {
      if (cancelled) return
      val step = pendingSteps[currentIndex]
      if (step.requiresConfirmation) {
        AdiOverlayService.show(context, "Adi: Confirm action")
        _state.value = OrchestratorState.AwaitingConfirmation(
          pendingStep = step,
          stepIndex = currentIndex,
          totalSteps = pendingSteps.size,
        )
        return
      }

      val statusText = "Step ${currentIndex + 1}/${pendingSteps.size}: ${step.summary}"
      AdiOverlayService.show(context, statusText)
      _state.value = OrchestratorState.Running(
        stepIndex = currentIndex,
        totalSteps = pendingSteps.size,
        message = step.summary,
      )
      if (step.action == "OBSERVE_SCREEN") {
        if (replanRound >= MAX_REPLAN_ROUNDS) {
          executionLog += "Reached max screen observation rounds"
          break
        }
        replanRound++
        delay(900L)
        val completedSoFar = executionLog.joinToString("; ")
        val followUpPrompt = """
          Original user goal: "$originalPrompt"
          Steps already completed: $completedSoFar
          Look at the current screen UI tree/screenshot and return ONLY the remaining steps needed to finish the goal.
        """.trimIndent()
        planAndExecute(followUpPrompt, isFollowUp = true)
        return
      }
      if (System.currentTimeMillis() - runStartedAtMs > MAX_RUN_DURATION_MS) {
        AdiOverlayService.hide(context)
        _state.value = OrchestratorState.Error("Task timed out after 90s.")
        return
      }
      val result = executeStep(step)
      val shouldContinue = handleStepResult(step, result)
      if (!shouldContinue) {
        AdiOverlayService.hide(context)
        return
      }
      currentIndex++
      if (currentIndex < pendingSteps.size) {
        val waitMs = if (step.action == "OPEN_APP") 1200L else 700L
        delay(waitMs)
      }
    }

    AdiOverlayService.hide(context)
    val summary = if (executionLog.isEmpty()) {
      "Done."
    } else {
      executionLog.joinToString(" • ")
    }
    _state.value = OrchestratorState.Completed(summary)
  }

  private fun handleStepResult(step: PlannedStep, result: ActionExecutionResult): Boolean {
    return when (result) {
      is ActionExecutionResult.Success -> {
        executionLog += result.message
        true
      }
      is ActionExecutionResult.NeedsPermission -> {
        executionLog += result.message
        intentExecutor.launchIntent(result.settingsIntent)
        _state.value = OrchestratorState.Error(result.message)
        false
      }
      is ActionExecutionResult.Failure -> {
        val msg = "${step.summary}: ${result.message}"
        AdiErrorGuard.reportError(
          source = "AgentOrchestrator.${step.action}",
          message = msg,
          autoHeal = true,
          sendToDev = false,
        )
        _state.value = OrchestratorState.Error(msg)
        false
      }
    }
  }

  private suspend fun executeStep(step: PlannedStep): ActionExecutionResult {
    val p = step.params
    return when (step.action) {
      "OPEN_APP" -> intentExecutor.openApp(p["app"].orEmpty(), cachedApps)
      "SET_ALARM" -> intentExecutor.setAlarm(
        hour = p["hour"]?.toIntOrNull() ?: 7,
        minute = p["minute"]?.toIntOrNull() ?: 0,
        message = p["message"],
      )
      "SET_TIMER" -> intentExecutor.setTimer(
        seconds = p["seconds"]?.toIntOrNull() ?: 60,
        message = p["message"],
      )
      "SET_DND" -> intentExecutor.setDnd(p["enabled"]?.toBooleanStrictOrNull() ?: true)
      "SET_BRIGHTNESS" -> intentExecutor.setBrightness(p["percent"]?.toIntOrNull() ?: 50)
      "SEARCH_YOUTUBE" -> intentExecutor.searchYouTube(p["query"].orEmpty())
      "WEB_SEARCH" -> intentExecutor.searchWeb(p["query"].orEmpty())
      "NAVIGATE_MAPS" -> intentExecutor.navigateMaps(p["destination"].orEmpty())
      "DIAL_NUMBER" -> intentExecutor.dialNumber(p["phone"].orEmpty())
      "CREATE_CALENDAR_EVENT" -> intentExecutor.createCalendarEvent(
        title = p["title"].orEmpty().ifBlank { "Adi Event" },
        description = p["description"],
        startTimeMillis = p["startTimeMillis"]?.toLongOrNull(),
      )
      "SEND_WHATSAPP" -> intentExecutor.openWhatsAppMessage(
        recipientNameOrNumber = p["recipient"].orEmpty(),
        message = p["message"].orEmpty(),
      )
      "OPEN_SETTINGS" -> intentExecutor.openSystemSettings(p["setting"].orEmpty())
      "UI_CLICK" -> runAccessibilityAction { service ->
        val target = p["target"].orEmpty()
        if (service.clickByTextOrId(target)) {
          ActionExecutionResult.Success("Clicked \"$target\"")
        } else {
          ActionExecutionResult.Failure("Could not find \"$target\" on screen")
        }
      }
      "UI_INPUT" -> runAccessibilityAction { service ->
        val text = p["text"].orEmpty()
        if (service.inputText(p["target"], text)) {
          ActionExecutionResult.Success("Typed \"$text\"")
        } else {
          ActionExecutionResult.Failure("No editable field found")
        }
      }
      "UI_TAP_COORDS" -> runAccessibilityAction { service ->
        val x = p["x"]?.toFloatOrNull()
        val y = p["y"]?.toFloatOrNull()
        if (x != null && y != null && service.tapAt(x, y)) {
          ActionExecutionResult.Success("Tapped (${x.toInt()}, ${y.toInt()})")
        } else {
          ActionExecutionResult.Failure("Invalid tap coordinates")
        }
      }
      "UI_SCROLL" -> runAccessibilityAction { service ->
        val forward = !p["direction"].equals("up", ignoreCase = true)
        if (service.scroll(forward)) {
          ActionExecutionResult.Success("Scrolled ${if (forward) "down" else "up"}")
        } else {
          ActionExecutionResult.Failure("No scrollable container found")
        }
      }
      "UI_BACK" -> runAccessibilityAction { service ->
        if (service.pressBack()) {
          ActionExecutionResult.Success("Pressed Back")
        } else {
          ActionExecutionResult.Failure("Back action failed")
        }
      }
      "UI_WAIT" -> {
        val ms = (p["ms"]?.toLongOrNull() ?: 1000L).coerceIn(100L, 5000L)
        delay(ms)
        ActionExecutionResult.Success("Waited ${ms}ms")
      }
      "SPEAK_RESPONSE" -> ActionExecutionResult.Success(p["text"].orEmpty().ifBlank { step.summary })
      else -> ActionExecutionResult.Failure("Unsupported action: ${step.action}")
    }
  }

  private inline fun runAccessibilityAction(
    block: (AdiAccessibilityService) -> ActionExecutionResult,
  ): ActionExecutionResult {
    val service = AdiAccessibilityService.instance
      ?: return ActionExecutionResult.Failure(
        "Enable Adi Accessibility Agent in Settings to automate inside apps.",
      )
    return block(service)
  }

  companion object {
    private const val MAX_REPLAN_ROUNDS = 4
    private const val MAX_TOTAL_STEPS = 12
    private const val MAX_RUN_DURATION_MS = 90_000L
    private val VISION_KEYWORDS = listOf("screen", "summarize", "what's on", "what is on", "this page")
  }
}
