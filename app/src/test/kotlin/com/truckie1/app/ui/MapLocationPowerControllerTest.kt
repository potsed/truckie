package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/idle_power_save.feature — fused subscription lifecycle.
 */
class MapLocationPowerControllerTest {

    @Test
    fun idleStartUsesBalancedThenPauseStopsSubscription() {
        val provider = RecordingLocationProvider()
        val controller = MapLocationPowerController(provider)
        val flags = LocalFeatureFlags(mapOf(FlagKeys.IDLE_POWER_SAVE to true))

        controller.sync(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            onUpdate = {},
        )
        assertEquals(listOf(MapLocationPowerMode.IdleBalanced), provider.startedModes)
        assertTrue(provider.running)

        controller.sync(
            flags = flags,
            mapForeground = false,
            showLocationPuck = true,
            navigating = false,
            onUpdate = {},
        )
        assertFalse(provider.running)
        assertEquals(1, provider.stopCount)

        controller.sync(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            onUpdate = {},
        )
        assertEquals(
            listOf(
                MapLocationPowerMode.IdleBalanced,
                MapLocationPowerMode.IdleBalanced,
            ),
            provider.startedModes,
        )
        assertTrue(provider.running)
    }

    @Test
    fun drivingSpeedRestartsHighAccuracyUpdates() {
        val provider = RecordingLocationProvider()
        val controller = MapLocationPowerController(provider)
        val flags = LocalFeatureFlags(mapOf(FlagKeys.IDLE_POWER_SAVE to true))

        controller.sync(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            onUpdate = {},
        )
        controller.onFix(LocationFix(-27.47, 153.02, speedMetersPerSecond = 8f))
        controller.sync(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            onUpdate = {},
        )
        assertEquals(
            listOf(
                MapLocationPowerMode.IdleBalanced,
                MapLocationPowerMode.DrivingHighAccuracy,
            ),
            provider.startedModes,
        )
    }

    @Test
    fun navigateUsesHighAccuracyEvenWhenParked() {
        val provider = RecordingLocationProvider()
        val controller = MapLocationPowerController(provider)
        val flags = LocalFeatureFlags(mapOf(FlagKeys.IDLE_POWER_SAVE to true))

        controller.sync(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = true,
            onUpdate = {},
        )
        assertEquals(
            listOf(MapLocationPowerMode.DrivingHighAccuracy),
            provider.startedModes,
        )
    }

    private class RecordingLocationProvider : CurrentLocationProvider {
        val startedModes = mutableListOf<MapLocationPowerMode>()
        var running: Boolean = false
        var stopCount: Int = 0

        override fun fetchCurrent(onResult: (LocationFix?) -> Unit) {
            onResult(null)
        }

        override fun startUpdates(
            onUpdate: (LocationFix) -> Unit,
            powerMode: MapLocationPowerMode,
        ) {
            startedModes += powerMode
            running = true
        }

        override fun stopUpdates() {
            if (running) stopCount += 1
            running = false
        }
    }
}
