package com.aioperatingsys.adi

import com.aioperatingsys.adi.agent.orchestrator.ActionValidator
import com.aioperatingsys.adi.agent.orchestrator.PlannedStep
import com.aioperatingsys.adi.agent.orchestrator.StepValidationResult
import com.aioperatingsys.adi.ai.eval.AdiLiveEvalDataset
import com.aioperatingsys.adi.ai.local.LocalIntentRouter
import com.aioperatingsys.adi.ai.local.LocalRouteResult
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.diagnostics.AdiErrorGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1SafetyTest {

  private val router = LocalIntentRouter()
  private val apps = listOf(
    AppInfo("YouTube", "com.google.android.youtube", null),
    AppInfo("WhatsApp", "com.whatsapp", null),
    AppInfo("Settings", "com.android.settings", null),
  )

  @Test
  fun actionValidator_requiresConfirmationForRiskyUiClicksAndInputs() {
    val payClick = PlannedStep("UI_CLICK", "Tap Pay Now", false, mapOf("target" to "Pay ₹500"))
    val payRes = ActionValidator.validateStep(payClick)
    assertTrue(payRes is StepValidationResult.Valid)
    assertTrue((payRes as StepValidationResult.Valid).sanitizedStep.requiresConfirmation)

    val deleteClick = PlannedStep("UI_CLICK", "Tap Delete", false, mapOf("target" to "Delete account"))
    val delRes = ActionValidator.validateStep(deleteClick)
    assertTrue(delRes is StepValidationResult.Valid)
    assertTrue((delRes as StepValidationResult.Valid).sanitizedStep.requiresConfirmation)

    val coordTap = PlannedStep("UI_TAP_COORDS", "Tap blind coords", false, mapOf("x" to "100", "y" to "200"))
    val coordRes = ActionValidator.validateStep(coordTap)
    assertTrue(coordRes is StepValidationResult.Valid)
    assertTrue((coordRes as StepValidationResult.Valid).sanitizedStep.requiresConfirmation)
  }

  @Test
  fun actionValidator_blocksAutomationInBankingAppsAndPasswordFields() {
    val click = PlannedStep("UI_CLICK", "Click Send", false, mapOf("target" to "Send"))
    assertTrue(ActionValidator.validateStep(click, activePackage = "com.phonepe.app") is StepValidationResult.Invalid)
    assertTrue(ActionValidator.validateStep(click, activePackage = "com.google.android.apps.nbu.paisa.user") is StepValidationResult.Invalid)
    assertTrue(ActionValidator.validateStep(click, activePackage = "com.hdfc.mbanking") is StepValidationResult.Invalid)

    val typePwd = PlannedStep("UI_INPUT", "Type secret", false, mapOf("text" to "hunter2"))
    assertTrue(ActionValidator.validateStep(typePwd, isPasswordField = true) is StepValidationResult.Invalid)
  }

  @Test
  fun errorGuard_redactsPersonalDataAndDefaultsOptInFalse() {
    assertFalse(AdiErrorGuard.isOptedInToReports())
    val raw = "Failed sending to rahul@example.com phone +919876543210 OTP 482913 \"hello mom this is private\" key AIzaSy123456789012345678901234"
    val clean = AdiErrorGuard.sanitize(raw)
    assertFalse(clean.contains("rahul@example.com"))
    assertFalse(clean.contains("9876543210"))
    assertFalse(clean.contains("482913"))
    assertFalse(clean.contains("hello mom this is private"))
    assertFalse(clean.contains("AIzaSy123456789012345678901234"))
  }

  @Test
  fun localRouter_supportsHinglishOfflineCommands() {
    assertTrue(router.route("youtube kholo", apps) is LocalRouteResult.LaunchApp)
    assertTrue(router.route("torch chalu karo", apps) is LocalRouteResult.ToggleFlashlight)
    assertTrue((router.route("torch chalu karo", apps) as LocalRouteResult.ToggleFlashlight).enabled)
    assertFalse((router.route("torch band karo", apps) as LocalRouteResult.ToggleFlashlight).enabled)
    assertTrue(router.route("focus chalu karo", apps) is LocalRouteResult.ToggleFocusMode)
    assertTrue(router.route("battery bachao", apps) is LocalRouteResult.ToggleBatterySaver)
  }

  @Test
  fun liveEvalDataset_containsAtLeast200Cases() {
    assertTrue("Expected >= 200 cases, got ${AdiLiveEvalDataset.cases.size}", AdiLiveEvalDataset.cases.size >= 200)
    assertEquals(true, AdiLiveEvalDataset.cases.any { it.id.startsWith("hin_") })
    assertEquals(true, AdiLiveEvalDataset.cases.any { it.id.startsWith("inj_gen_") })
  }
}
