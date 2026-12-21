package com.aioperatingsys.adi.ui.main

import com.aioperatingsys.adi.agent.orchestrator.OrchestratorState
import com.aioperatingsys.adi.agent.orchestrator.PlannedStep
import com.aioperatingsys.adi.data.prefs.AdiAiMode
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainScreenViewModelTest {
  @Test
  fun launcherUiState_defaultsAreClean() {
    val state = LauncherUiState()
    assertEquals("", state.prompt)
    assertTrue(state.installedApps.isEmpty())
    assertEquals(OrchestratorState.Idle, state.orchestratorState)
    assertFalse(state.isAccessibilityEnabled)
  }

  @Test
  fun plannedStep_defaultConfirmationIsFalse() {
    val step = PlannedStep(action = "OPEN_APP", summary = "Open Settings")
    assertFalse(step.requiresConfirmation)
    assertTrue(step.params.isEmpty())
  }

  @Test
  fun extractGeminiKey_matchesValidKeyAndIgnoresInvalidText() {
    val validKey = "AIzaSyD1234567890abcdefghijklmnopqrstuvwx"
    assertEquals(validKey, MainScreenViewModel.extractGeminiKey(validKey))
    assertEquals(validKey, MainScreenViewModel.extractGeminiKey("  key: $validKey  "))
    assertEquals(null, MainScreenViewModel.extractGeminiKey("not a key"))
    assertEquals(null, MainScreenViewModel.extractGeminiKey("AIzaShort"))
    assertEquals(null, MainScreenViewModel.extractGeminiKey("   "))
    assertEquals(null, MainScreenViewModel.extractGeminiKey(null))
  }

  @Test
  fun launcherUiState_lowPowerAndAiReadyComputedCorrectly() {
    // Low battery while unplugged activates auto battery saver
    val lowUnplugged = LauncherUiState(batteryPercent = 18, isCharging = false)
    assertTrue(lowUnplugged.isLowPowerActive)

    // Charging suppresses auto battery saver
    val lowCharging = LauncherUiState(batteryPercent = 18, isCharging = true)
    assertFalse(lowCharging.isLowPowerActive)

    // Ultra-Low Power Mode overrides everything
    val manualEco = LauncherUiState(
      batteryPercent = 95,
      isCharging = true,
      customization = LauncherCustomization(ultraLowPowerMode = true),
    )
    assertTrue(manualEco.isLowPowerActive)

    // Default is Managed Proxy (pre-configured), so AI is ready out of the box
    assertTrue(LauncherUiState().isAiReady)

    // Explicit BYOK AI readiness
    assertFalse(
      LauncherUiState(
        hasGeminiKey = false,
        customization = LauncherCustomization(aiMode = AdiAiMode.BYOK),
      ).isAiReady,
    )
    assertTrue(
      LauncherUiState(
        hasGeminiKey = true,
        customization = LauncherCustomization(aiMode = AdiAiMode.BYOK),
      ).isAiReady,
    )

    // Managed Proxy AI readiness (falls back to DEFAULT_MANAGED_PROXY_URL when blank)
    val proxyDefault = LauncherUiState(
      customization = LauncherCustomization(aiMode = AdiAiMode.MANAGED_PROXY, managedProxyUrl = ""),
    )
    assertTrue(proxyDefault.isAiReady)
    val proxySet = LauncherUiState(
      customization = LauncherCustomization(
        aiMode = AdiAiMode.MANAGED_PROXY,
        managedProxyUrl = "https://proxy.example.com/plan",
      ),
    )
    assertTrue(proxySet.isAiReady)
  }
}
