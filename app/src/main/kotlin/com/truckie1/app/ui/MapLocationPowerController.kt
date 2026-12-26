package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags

/**
 * Owns the fused continuous-update subscription for map home.
 *
 * Restarts Play Services updates when idle/driving priority changes, and
 * unregisters the callback when the map is paused, stopped, or the puck is
 * hidden. Gherkin: features/idle_power_save.feature
 */
class MapLocationPowerController(
    private val provider: CurrentLocationProvider,
) {
    var driving: Boolean = false
        private set

    private var runningMode: MapLocationPowerMode = MapLocationPowerMode.Stopped

    fun onFix(fix: LocationFix): Boolean {
        val next = IdlePowerSaveCatalog.nextDriving(
            previouslyDriving = driving,
            speedMetersPerSecond = fix.speedMetersPerSecond,
        )
        val changed = next != driving
        driving = next
        return changed
    }

    fun sync(
        flags: FeatureFlags,
        mapForeground: Boolean,
        showLocationPuck: Boolean,
        navigating: Boolean,
        onUpdate: (LocationFix) -> Unit,
    ) {
        val mode = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = mapForeground,
            showLocationPuck = showLocationPuck,
            navigating = navigating,
            driving = driving,
        )
        if (mode == MapLocationPowerMode.Stopped) {
            stop()
            return
        }
        if (runningMode == mode) return
        provider.startUpdates(onUpdate, mode)
        runningMode = mode
    }

    fun stop() {
        if (runningMode == MapLocationPowerMode.Stopped) {
            provider.stopUpdates()
            return
        }
        provider.stopUpdates()
        runningMode = MapLocationPowerMode.Stopped
    }
}
