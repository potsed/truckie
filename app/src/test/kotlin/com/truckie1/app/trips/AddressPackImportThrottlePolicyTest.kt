package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/butter_import_throttle.feature
 */
class AddressPackImportThrottlePolicyTest {

    private val base = AddressPackImportThrottleSignals(
        nowMs = 10_000L,
        lastUserInteractionMs = null,
        powerSaveMode = false,
        charging = false,
        batteryPercent = 80,
    )

    @Test
    fun chargingAlwaysFullSpeedEvenWhenInteractingOrPowerSave() {
        val interacting = base.copy(
            charging = true,
            powerSaveMode = true,
            batteryPercent = 5,
            lastUserInteractionMs = 9_900L,
        )
        assertEquals(
            AddressPackImportThrottleMode.FullSpeed,
            AddressPackImportThrottlePolicy.decide(interacting),
        )
    }

    @Test
    fun recentInteractionPausesWhenNotCharging() {
        val signals = base.copy(lastUserInteractionMs = 9_000L) // 1s ago < 1.5s
        assertEquals(
            AddressPackImportThrottleMode.Pause,
            AddressPackImportThrottlePolicy.decide(signals),
        )
    }

    @Test
    fun quietAfterInteractionAllowsFullSpeed() {
        val signals = base.copy(lastUserInteractionMs = 8_000L) // 2s ago
        assertEquals(
            AddressPackImportThrottleMode.FullSpeed,
            AddressPackImportThrottlePolicy.decide(signals),
        )
    }

    @Test
    fun powerSaveNotChargingPauses() {
        val signals = base.copy(powerSaveMode = true)
        assertEquals(
            AddressPackImportThrottleMode.Pause,
            AddressPackImportThrottlePolicy.decide(signals),
        )
    }

    @Test
    fun lowBatteryNotChargingSlows() {
        val signals = base.copy(batteryPercent = 15)
        assertEquals(
            AddressPackImportThrottleMode.Slow,
            AddressPackImportThrottlePolicy.decide(signals),
        )
        assertEquals(
            AddressPackImportThrottleMode.Slow,
            AddressPackImportThrottlePolicy.decide(signals.copy(batteryPercent = 10)),
        )
    }

    @Test
    fun aboveLowBatteryRunsFullSpeed() {
        assertEquals(
            AddressPackImportThrottleMode.FullSpeed,
            AddressPackImportThrottlePolicy.decide(base.copy(batteryPercent = 16)),
        )
    }

    @Test
    fun delayMsMatchesMode() {
        assertEquals(0L, AddressPackImportThrottlePolicy.delayMs(AddressPackImportThrottleMode.FullSpeed))
        assertEquals(
            AddressPackImportThrottleCatalog.SLOW_BACKOFF_MS,
            AddressPackImportThrottlePolicy.delayMs(AddressPackImportThrottleMode.Slow),
        )
        assertEquals(
            AddressPackImportThrottleCatalog.PAUSE_POLL_MS,
            AddressPackImportThrottlePolicy.delayMs(AddressPackImportThrottleMode.Pause),
        )
    }

    @Test
    fun interactionQuietWindowIsDocumented1500Ms() {
        assertEquals(1_500L, AddressPackImportThrottleCatalog.INTERACTION_QUIET_MS)
        assertEquals(15, AddressPackImportThrottleCatalog.LOW_BATTERY_PERCENT)
        assertTrue(AddressPackImportThrottleCatalog.preservesForegroundInfoOverride)
        assertTrue(AddressPackImportThrottleCatalog.doesNotTouchInsertBatch)
    }
}
