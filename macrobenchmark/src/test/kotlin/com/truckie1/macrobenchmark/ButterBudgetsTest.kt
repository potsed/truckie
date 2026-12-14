package com.truckie1.macrobenchmark

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Smoke / catalog assertions for Project Butter Macrobenchmark budgets.
 * Runs on JVM — no emulator required.
 */
class ButterBudgetsTest {

    @Test
    fun budgetsMatchProjectButterDoc() {
        assertEquals("com.truckie1.app", ButterBudgets.TARGET_PACKAGE)
        assertEquals(2_500L, ButterBudgets.COLD_START_P50_MS)
        assertEquals(4_000L, ButterBudgets.COLD_START_P95_MS)
        assertEquals(300L, ButterBudgets.SCREEN_TRANSITION_MS)
        assertEquals(16.7, ButterBudgets.FRAME_BUDGET_MS, 0.001)
        assertEquals(0.05, ButterBudgets.JANK_FRAME_SHARE_MAX, 0.0001)
        assertEquals(100L, ButterBudgets.INPUT_LATENCY_MS)
        assertEquals(150L, ButterBudgets.ADDRESS_SUGGEST_P50_MS)
    }

    @Test
    fun budgetHelpersClassifySamples() {
        assertTrue(ButterBudgets.coldStartWithinP50(2_400.0))
        assertFalse(ButterBudgets.coldStartWithinP50(2_600.0))
        assertTrue(ButterBudgets.coldStartWithinP95(3_900.0))
        assertFalse(ButterBudgets.coldStartWithinP95(4_100.0))
    }

    @Test
    fun hardAssertsRemainOffUntilBaselineRecorded() {
        assertFalse(ButterBudgets.assertBudgetsEnabled)
    }
}
