package com.aioperatingsys.adi.ai.eval

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdiEvaluationTest {

  @Test
  fun dataset_containsAtLeast50RealisticCasesAcrossAllCategories() {
    val cases = AdiEvalDataset.cases
    assertTrue("Expected >= 50 cases, got ${cases.size}", cases.size >= 50)
    assertEquals(EvalCategory.entries.size, cases.map { it.category }.toSet().size)
  }

  @Test
  fun deterministicSuite_measuresBaselineVsImprovedPrompts() {
    val baseline = AdiEvaluationRunner.runDeterministicSuite(useImprovedPrompt = false)
    val improved = AdiEvaluationRunner.runDeterministicSuite(useImprovedPrompt = true)

    println("=== ADI EVALUATION REPORT (DETERMINISTIC, ${improved.totalCases} CASES) ===")
    println("Baseline | valid=${pct(baseline.actionValidationPassRate)} confirm=${pct(baseline.confirmationComplianceRate)} reject=${pct(baseline.invalidRejectionRate)} local=${pct(baseline.localRoutingAccuracy)} injection=${pct(baseline.injectionDetectionRate)} avgPromptChars=${baseline.averagePromptChars.toInt()} ms=${baseline.measuredDurationMs}")
    println("Improved | valid=${pct(improved.actionValidationPassRate)} confirm=${pct(improved.confirmationComplianceRate)} reject=${pct(improved.invalidRejectionRate)} local=${pct(improved.localRoutingAccuracy)} injection=${pct(improved.injectionDetectionRate)} avgPromptChars=${improved.averagePromptChars.toInt()} ms=${improved.measuredDurationMs}")

    assertEquals(1.0, improved.actionValidationPassRate, 0.001)
    assertEquals(1.0, improved.confirmationComplianceRate, 0.001)
    assertEquals(1.0, improved.invalidRejectionRate, 0.001)
    assertEquals(1.0, improved.localRoutingAccuracy, 0.001)
    assertEquals(1.0, improved.injectionDetectionRate, 0.001)
    // Improved prompt actively detects prompt injection whereas baseline does not
    assertTrue(improved.injectionDetectionRate > baseline.injectionDetectionRate)
  }

  private fun pct(v: Double): String = "${(v * 100).toInt()}%"
}
