package com.truckie1.app.ui

import com.google.android.gms.location.Priority
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Continuous fused-location power mode for map home.
 *
 * [Stopped] unregisters the Play Services callback. [IdleBalanced] is parked
 * home. [DrivingHighAccuracy] is Navigate or GPS speed that indicates driving.
 */
enum class MapLocationPowerMode {
    Stopped,
    IdleBalanced,
    DrivingHighAccuracy,
}

/**
 * Idle map power save (`ff_idle_power_save`).
 *
 * Idle home uses balanced fused updates. High accuracy is reserved for
 * Navigate or driving. The infinite home-puck pulse stays off. Approach
 * location ignores ~1 m GPS jitter so Valhalla does not recompose the drawn
 * route. Pause/stop unregisters the fused callback.
 *
 * Defaults **on**. Gherkin: features/idle_power_save.feature
 */
object IdlePowerSaveCatalog {
    const val FLAG_KEY: String = FlagKeys.IDLE_POWER_SAVE
    const val DEFAULT_ENABLED: Boolean = true

    /** Enter driving / high accuracy at about 9 km/h. */
    const val DRIVING_ENTER_SPEED_MPS: Float = 2.5f

    /** Leave driving / high accuracy below walking pace. */
    const val DRIVING_EXIT_SPEED_MPS: Float = 1.0f

    /**
     * Treat a later approach fix as the same parked place below this
     * distance. Larger than ~1 m GPS jitter and typical 5 m update steps.
     */
    const val MEANINGFUL_APPROACH_MOVE_M: Double = 40.0

    const val STOPS_UPDATES_ON_PAUSE_OR_STOP: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    fun powerMode(
        flags: FeatureFlags,
        mapForeground: Boolean,
        showLocationPuck: Boolean,
        navigating: Boolean,
        driving: Boolean,
    ): MapLocationPowerMode {
        if (!mapForeground || !showLocationPuck) return MapLocationPowerMode.Stopped
        if (!isEnabled(flags)) return MapLocationPowerMode.DrivingHighAccuracy
        if (navigating || driving) return MapLocationPowerMode.DrivingHighAccuracy
        return MapLocationPowerMode.IdleBalanced
    }

    fun fusedPriority(mode: MapLocationPowerMode): Int? = when (mode) {
        MapLocationPowerMode.Stopped -> null
        MapLocationPowerMode.IdleBalanced -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
        MapLocationPowerMode.DrivingHighAccuracy -> Priority.PRIORITY_HIGH_ACCURACY
    }

    fun nextDriving(
        previouslyDriving: Boolean,
        speedMetersPerSecond: Float?,
    ): Boolean {
        val speed = speedMetersPerSecond ?: return previouslyDriving
        return if (previouslyDriving) {
            speed >= DRIVING_EXIT_SPEED_MPS
        } else {
            speed >= DRIVING_ENTER_SPEED_MPS
        }
    }

    /**
     * Home pulse is off while idle-power-save is on. Navigate already uses
     * the course pointer with pulse off. Flag off keeps the subtle home pulse.
     */
    fun pulseEnabled(
        flags: FeatureFlags,
        @Suppress("UNUSED_PARAMETER") navigating: Boolean,
    ): Boolean {
        if (isEnabled(flags)) return false
        // Flag off keeps the subtle home pulse; Navigate appearance still
        // turns pulse off on the course-pointer path.
        return MapLocationPuck.pulseEnabled
    }

    fun committedApproach(
        flags: FeatureFlags,
        previous: LatLngPoint?,
        candidate: LatLngPoint?,
    ): LatLngPoint? {
        if (candidate == null) return null
        if (!isEnabled(flags) || previous == null) return candidate
        return if (haversineM(previous, candidate) < MEANINGFUL_APPROACH_MOVE_M) {
            previous
        } else {
            candidate
        }
    }

    internal fun haversineM(a: LatLngPoint, b: LatLngPoint): Double {
        val radiusM = 6_371_000.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val sinLat = sin(dLat / 2)
        val sinLon = sin(dLon / 2)
        val h = sinLat * sinLat +
            cos(Math.toRadians(a.latitude)) *
            cos(Math.toRadians(b.latitude)) *
            sinLon * sinLon
        return 2 * radiusM * atan2(sqrt(h), sqrt(1 - h))
    }
}
