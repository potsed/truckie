package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/butter_import_throttle.feature
 */
class AddressPackImportThrottleTest {

    @Test
    fun disabledAppliesNoDelay() {
        val sleeps = mutableListOf<Long>()
        val throttle = AddressPackImportThrottle(
            enabled = false,
            signals = {
                AddressPackImportThrottleSignals(
                    nowMs = 1_000L,
                    lastUserInteractionMs = 999L,
                    powerSaveMode = true,
                    charging = false,
                    batteryPercent = 5,
                )
            },
            sleeper = { sleeps += it },
        )
        throttle.yieldUntilRunnable(isStopped = { false })
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun fullSpeedAppliesNoDelay() {
        val sleeps = mutableListOf<Long>()
        val throttle = AddressPackImportThrottle(
            enabled = true,
            signals = {
                AddressPackImportThrottleSignals(
                    nowMs = 10_000L,
                    lastUserInteractionMs = null,
                    powerSaveMode = false,
                    charging = true,
                    batteryPercent = 50,
                )
            },
            sleeper = { sleeps += it },
        )
        throttle.yieldOnce()
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun slowAppliesDocumentedBackoffOnce() {
        val sleeps = mutableListOf<Long>()
        val throttle = AddressPackImportThrottle(
            enabled = true,
            signals = {
                AddressPackImportThrottleSignals(
                    nowMs = 10_000L,
                    lastUserInteractionMs = null,
                    powerSaveMode = false,
                    charging = false,
                    batteryPercent = 10,
                )
            },
            sleeper = { sleeps += it },
        )
        throttle.yieldOnce()
        assertEquals(listOf(AddressPackImportThrottleCatalog.SLOW_BACKOFF_MS), sleeps)
    }

    @Test
    fun pausePollsUntilQuietThenStopsWhenStopped() {
        var now = 0L
        var interactions = 0L
        val sleeps = mutableListOf<Long>()
        var checks = 0
        val throttle = AddressPackImportThrottle(
            enabled = true,
            signals = {
                AddressPackImportThrottleSignals(
                    nowMs = now,
                    lastUserInteractionMs = interactions,
                    powerSaveMode = false,
                    charging = false,
                    batteryPercent = 80,
                )
            },
            sleeper = { ms ->
                sleeps += ms
                now += ms
            },
        )
        throttle.yieldUntilRunnable(isStopped = {
            checks += 1
            checks >= 3
        })
        assertTrue(sleeps.isNotEmpty())
        assertTrue(sleeps.all { it == AddressPackImportThrottleCatalog.PAUSE_POLL_MS })
    }

    @Test
    fun userInteractionClockTracksNotes() {
        val clock = UserInteractionClock(elapsedRealtime = { 5_000L })
        assertEquals(null, clock.lastInteractionElapsedMs)
        clock.noteInteraction()
        assertEquals(5_000L, clock.lastInteractionElapsedMs)
    }
}
