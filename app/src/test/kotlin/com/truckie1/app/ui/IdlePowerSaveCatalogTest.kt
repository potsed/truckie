package com.truckie1.app.ui

import com.google.android.gms.location.Priority
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/idle_power_save.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class IdlePowerSaveCatalogTest {

    @Test
    fun flagKeyAndCatalogDefaultsOn() {
        assertEquals("ff_idle_power_save", FlagKeys.IDLE_POWER_SAVE)
        assertEquals(FlagKeys.IDLE_POWER_SAVE, IdlePowerSaveCatalog.FLAG_KEY)
        assertTrue(IdlePowerSaveCatalog.DEFAULT_ENABLED)
        val flags = LocalFeatureFlags()
        assertFalse(IdlePowerSaveCatalog.isEnabled(flags))
        IdlePowerSaveCatalog.seedDefault(flags)
        assertTrue(IdlePowerSaveCatalog.isEnabled(flags))
    }

    @Test
    fun idleHomeUsesBalancedPriorityWhenFlagOn() {
        val flags = flagsOn()
        val mode = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            driving = false,
        )
        assertEquals(MapLocationPowerMode.IdleBalanced, mode)
        assertEquals(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            IdlePowerSaveCatalog.fusedPriority(mode),
        )
    }

    @Test
    fun navigatingOrDrivingUsesHighAccuracyWhenFlagOn() {
        val flags = flagsOn()
        val navigating = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = true,
            driving = false,
        )
        val driving = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            driving = true,
        )
        assertEquals(MapLocationPowerMode.DrivingHighAccuracy, navigating)
        assertEquals(MapLocationPowerMode.DrivingHighAccuracy, driving)
        assertEquals(
            Priority.PRIORITY_HIGH_ACCURACY,
            IdlePowerSaveCatalog.fusedPriority(navigating),
        )
    }

    @Test
    fun pausedOrStoppedMapUnregistersContinuousUpdates() {
        val flags = flagsOn()
        val paused = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = false,
            showLocationPuck = true,
            navigating = true,
            driving = true,
        )
        assertEquals(MapLocationPowerMode.Stopped, paused)
        assertNull(IdlePowerSaveCatalog.fusedPriority(paused))
        assertTrue(IdlePowerSaveCatalog.STOPS_UPDATES_ON_PAUSE_OR_STOP)
    }

    @Test
    fun flagOffKeepsHighAccuracyWhileForeground() {
        val flags = LocalFeatureFlags()
        val mode = IdlePowerSaveCatalog.powerMode(
            flags = flags,
            mapForeground = true,
            showLocationPuck = true,
            navigating = false,
            driving = false,
        )
        assertEquals(MapLocationPowerMode.DrivingHighAccuracy, mode)
        assertEquals(
            MapLocationPowerMode.Stopped,
            IdlePowerSaveCatalog.powerMode(
                flags = flags,
                mapForeground = false,
                showLocationPuck = true,
                navigating = false,
                driving = false,
            ),
        )
    }

    @Test
    fun drivingHysteresisUsesGpsSpeed() {
        assertFalse(
            IdlePowerSaveCatalog.nextDriving(
                previouslyDriving = false,
                speedMetersPerSecond = 0.4f,
            ),
        )
        assertTrue(
            IdlePowerSaveCatalog.nextDriving(
                previouslyDriving = false,
                speedMetersPerSecond = IdlePowerSaveCatalog.DRIVING_ENTER_SPEED_MPS,
            ),
        )
        assertTrue(
            IdlePowerSaveCatalog.nextDriving(
                previouslyDriving = true,
                speedMetersPerSecond = 1.4f,
            ),
        )
        assertFalse(
            IdlePowerSaveCatalog.nextDriving(
                previouslyDriving = true,
                speedMetersPerSecond = 0.4f,
            ),
        )
        assertTrue(
            IdlePowerSaveCatalog.nextDriving(
                previouslyDriving = true,
                speedMetersPerSecond = null,
            ),
        )
    }

    @Test
    fun idleHomePulseStopsWhenFlagOn() {
        val on = flagsOn()
        assertFalse(
            IdlePowerSaveCatalog.pulseEnabled(
                flags = on,
                navigating = false,
            ),
        )
        assertFalse(
            IdlePowerSaveCatalog.pulseEnabled(
                flags = on,
                navigating = true,
            ),
        )
        val off = LocalFeatureFlags()
        assertTrue(
            IdlePowerSaveCatalog.pulseEnabled(
                flags = off,
                navigating = false,
            ),
        )
    }

    @Test
    fun oneMetreJitterDoesNotMoveCommittedApproach() {
        val flags = flagsOn()
        val parked = LatLngPoint(-27.470000, 153.023000)
        val jitter = LatLngPoint(-27.470009, 153.023000)
        val moved = LatLngPoint(-27.470500, 153.023000)
        assertEquals(
            parked,
            IdlePowerSaveCatalog.committedApproach(
                flags = flags,
                previous = parked,
                candidate = jitter,
            ),
        )
        assertEquals(
            moved,
            IdlePowerSaveCatalog.committedApproach(
                flags = flags,
                previous = parked,
                candidate = moved,
            ),
        )
        assertEquals(
            jitter,
            IdlePowerSaveCatalog.committedApproach(
                flags = LocalFeatureFlags(),
                previous = parked,
                candidate = jitter,
            ),
        )
        assertNull(
            IdlePowerSaveCatalog.committedApproach(
                flags = flags,
                previous = parked,
                candidate = null,
            ),
        )
    }

    @Test
    fun jitterKeepsPreviewCacheKeyStable() {
        val session = MapRoutePolylineSession()
        val flags = flagsOn()
        val route = Route(
            id = "r1",
            name = "Run",
            dateEpochDay = 20_000L,
            status = RouteStatus.ACTIVE,
            start = RouteEndpoint("A", -27.4, 153.0),
            end = RouteEndpoint("B", -27.5, 153.1),
        )
        val parked = LatLngPoint(-27.470000, 153.023000)
        val jitter = LatLngPoint(-27.470009, 153.023000)
        val committed = IdlePowerSaveCatalog.committedApproach(
            flags = flags,
            previous = parked,
            candidate = jitter,
        )
        val parkedKey = session.previewCacheKey(
            route = route,
            vehicle = null,
            bufferM = 0.15,
            bridgePassage = false,
            valhallaLive = false,
            currentLocation = parked,
            routePathFromLocation = true,
        )
        val committedKey = session.previewCacheKey(
            route = route,
            vehicle = null,
            bufferM = 0.15,
            bridgePassage = false,
            valhallaLive = false,
            currentLocation = committed,
            routePathFromLocation = true,
        )
        val rawJitterKey = session.previewCacheKey(
            route = route,
            vehicle = null,
            bufferM = 0.15,
            bridgePassage = false,
            valhallaLive = false,
            currentLocation = jitter,
            routePathFromLocation = true,
        )
        assertEquals(parkedKey, committedKey)
        assertTrue(parkedKey != rawJitterKey)
    }

    private fun flagsOn(): LocalFeatureFlags = LocalFeatureFlags(mapOf(FlagKeys.IDLE_POWER_SAVE to true))
}
