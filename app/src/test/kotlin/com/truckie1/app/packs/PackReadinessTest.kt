package com.truckie1.app.packs

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/pack_ready_complete.feature — plannedStatesReady. */
class PackReadinessTest {
    @Test
    fun plannedStatesReadyRequiresEveryMatchingVersion() {
        val planned = listOf("QLD", "NSW")
        assertFalse(
            PackReadiness.plannedStatesReady(
                plannedStates = planned,
                completedVersions = mapOf("QLD" to "1.0.0"),
                targetVersion = "1.0.0",
            ),
        )
        assertTrue(
            PackReadiness.plannedStatesReady(
                plannedStates = planned,
                completedVersions = mapOf("QLD" to "1.0.0", "NSW" to "1.0.0"),
                targetVersion = "1.0.0",
            ),
        )
        assertFalse(
            PackReadiness.plannedStatesReady(
                plannedStates = planned,
                completedVersions = mapOf("QLD" to "1.0.0", "NSW" to "0.9.0"),
                targetVersion = "1.0.0",
            ),
        )
        assertFalse(
            PackReadiness.plannedStatesReady(
                plannedStates = emptyList(),
                completedVersions = mapOf("QLD" to "1.0.0"),
                targetVersion = "1.0.0",
            ),
        )
    }
}
