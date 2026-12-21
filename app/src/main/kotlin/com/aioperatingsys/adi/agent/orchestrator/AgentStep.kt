package com.aioperatingsys.adi.agent.orchestrator

data class PlannedStep(
  val action: String,
  val summary: String,
  val requiresConfirmation: Boolean = false,
  val params: Map<String, String> = emptyMap(),
)

data class AgentPlan(
  val thought: String,
  val steps: List<PlannedStep>,
)

sealed interface OrchestratorState {
  data object Idle : OrchestratorState
  data class Planning(val prompt: String) : OrchestratorState
  data class Running(val stepIndex: Int, val totalSteps: Int, val message: String) : OrchestratorState
  data class AwaitingConfirmation(
    val pendingStep: PlannedStep,
    val stepIndex: Int,
    val totalSteps: Int,
  ) : OrchestratorState
  data class Completed(val summary: String) : OrchestratorState
  data class Error(val message: String) : OrchestratorState
}
