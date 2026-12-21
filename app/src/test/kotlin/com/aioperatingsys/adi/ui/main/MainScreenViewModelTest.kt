package com.aioperatingsys.adi.ui.main

import com.aioperatingsys.adi.agent.orchestrator.OrchestratorState
import com.aioperatingsys.adi.agent.orchestrator.PlannedStep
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
}
