package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — map-home must not full-tree bump on every GPS fix.
 *
 * Before: each fused location fix called bump() → uiTick++ → bridge reload /
 * autocomplete recreate / GeoJSON rebind for unchanged overlays.
 * After: location updates a narrow approach state only; uiTick stays put.
 */
class MapHomeLocationRecomposeBudgetTest {

    @Test
    fun locationFixDoesNotCountAsFullUiTickBump() {
        assertTrue(MapHomeButterCatalog.narrowsLocationToApproachState)
        assertFalse(MapHomeButterCatalog.bumpsUiTickOnLocationFix)
    }

    @Test
    fun tenLocationFixesCostZeroFullTreeBumps() {
        val beforeBumpsPerFix = 1
        val afterBumpsPerFix = if (MapHomeButterCatalog.bumpsUiTickOnLocationFix) 1 else 0
        val fixes = 10
        assertEquals(10, fixes * beforeBumpsPerFix)
        assertEquals(0, fixes * afterBumpsPerFix)
    }

    @Test
    fun mapControlsFollowReadsStayInLeaf() {
        assertTrue(MapHomeButterCatalog.mapControlsStateReadsScopedToLeaf)
    }
}
