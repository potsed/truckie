package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Recenter + Navigation (orientation lock) attach to the map layer under the drawer.
 *
 * Gherkin: features/map_controls_under_drawer.feature
 */
class MapControlsUnderDrawerTest {

    @Test
    fun flagKeyAndCatalogDefaults() {
        assertEquals("ff_map_controls_under_drawer", FlagKeys.MAP_CONTROLS_UNDER_DRAWER)
        assertEquals(FlagKeys.MAP_CONTROLS_UNDER_DRAWER, MapControlsUnderDrawerCatalog.FLAG_KEY)
        assertTrue(MapControlsUnderDrawerCatalog.DEFAULT_ENABLED)
        assertTrue(MapControlsUnderDrawerCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertTrue(MapControlsUnderDrawerCatalog.attachesControlsToMapLayer)
        assertTrue(MapControlsUnderDrawerCatalog.drawerDrawsAboveMapControls)
        assertFalse(MapControlsUnderDrawerCatalog.controlsFloatAboveDrawer)
        assertTrue(MapControlsUnderDrawerCatalog.keepsExistingSizesSpacingAndStyling)
        assertFalse(MapControlsUnderDrawerCatalog.introducesCommentaryText)
        assertTrue(MapControlsUnderDrawerCatalog.scopesFollowStateReadsToLeaf)
        val flags = LocalFeatureFlags()
        assertFalse(MapControlsUnderDrawerCatalog.isEnabled(flags))
        MapControlsUnderDrawerCatalog.setEnabled(flags, true)
        assertTrue(MapControlsUnderDrawerCatalog.isEnabled(flags))
    }

    @Test
    fun chromeBottomToTopPlacesMapControlsUnderRouteSheet() {
        val order = MapControlsUnderDrawer.chromeBottomToTop()
        assertEquals(
            listOf(
                MapControlsUnderDrawer.ChromeLayer.MapSurface,
                MapControlsUnderDrawer.ChromeLayer.MapAttachedControls,
                MapControlsUnderDrawer.ChromeLayer.OverflowMenu,
                MapControlsUnderDrawer.ChromeLayer.NextDestinationBanner,
                MapControlsUnderDrawer.ChromeLayer.RouteDragSheet,
                MapControlsUnderDrawer.ChromeLayer.LegalBridgeNotice,
            ),
            order,
        )
        assertTrue(MapControlsUnderDrawer.drawerDrawsAboveMapControls(order))
        assertFalse(MapControlsUnderDrawer.controlsFloatAboveDrawer(order))
    }

    @Test
    fun detectsWhenControlsFloatAboveDrawer() {
        val wrong = listOf(
            MapControlsUnderDrawer.ChromeLayer.MapSurface,
            MapControlsUnderDrawer.ChromeLayer.OverflowMenu,
            MapControlsUnderDrawer.ChromeLayer.NextDestinationBanner,
            MapControlsUnderDrawer.ChromeLayer.RouteDragSheet,
            MapControlsUnderDrawer.ChromeLayer.LegalBridgeNotice,
            MapControlsUnderDrawer.ChromeLayer.MapAttachedControls,
        )
        assertFalse(MapControlsUnderDrawer.drawerDrawsAboveMapControls(wrong))
        assertTrue(MapControlsUnderDrawer.controlsFloatAboveDrawer(wrong))
    }

    @Test
    fun chromePaddingMatchesExistingMapChromeIconControls() {
        assertEquals(
            MapChromeIconControls.endPaddingDp,
            MapControlsUnderDrawerCatalog.endPaddingDp,
        )
        assertEquals(
            MapChromeIconControls.bottomPaddingAboveNavBarsDp,
            MapControlsUnderDrawerCatalog.recenterBottomPaddingDp,
        )
        assertEquals(
            MapChromeIconControls.bottomPaddingAboveNavBarsDp +
                MapChromeIconControls.stackedControlStepDp,
            MapControlsUnderDrawerCatalog.orientationLockBottomPaddingWhenRecenterVisibleDp,
        )
        assertEquals(
            MapChromeIconControls.bottomPaddingAboveNavBarsDp,
            MapControlsUnderDrawerCatalog.orientationLockBottomPaddingWhenRecenterHiddenDp,
        )
    }

    @Test
    fun butterLeafScopeContract() {
        assertTrue(MapHomeButterCatalog.mapControlsStateReadsScopedToLeaf)
        assertTrue(MapControlsUnderDrawerCatalog.scopesFollowStateReadsToLeaf)
    }
}
