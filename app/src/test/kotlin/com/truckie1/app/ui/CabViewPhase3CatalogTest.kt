package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/cabview_redesign.feature — Phase 3 Vehicles / Driver / chrome.
 */
class CabViewPhase3CatalogTest {

    @Test
    fun phase3CatalogRules() {
        assertTrue(CabViewCatalog.hidesVehicleListTapRowHint)
        assertTrue(CabViewCatalog.groupsVehicleEditSections)
        assertTrue(CabViewCatalog.hidesElectronicTollTagHelp)
        assertTrue(CabViewCatalog.hidesLicensesIntro)
        assertTrue(CabViewCatalog.demoPillUsesRestrainedAmber)
        assertTrue(CabViewCatalog.hidesBottomTabBar)
        assertTrue(CabViewCatalog.showsDriverPlaceholder)
        assertTrue(CabViewCatalog.overflowIncludesDriver)
        assertEquals("Active", CabViewCatalog.vehicleActiveBadgeLabel)
    }

    @Test
    fun cabViewHidesBottomBarOnEveryRoute() {
        assertFalse(
            NavChromeCatalog.showBottomBarForRoute(
                route = TruckieRoutes.VEHICLES,
                mapHomeEnabled = true,
                cabViewEnabled = true,
            ),
        )
        assertFalse(
            NavChromeCatalog.showBottomBarForRoute(
                route = TruckieRoutes.SETTINGS,
                mapHomeEnabled = false,
                cabViewEnabled = true,
            ),
        )
        assertFalse(
            NavChromeCatalog.showBottomBarForRoute(
                route = TruckieRoutes.HOME,
                mapHomeEnabled = false,
                cabViewEnabled = true,
            ),
        )
        // Flag off keeps prior NavigationBar on non-map primary routes.
        assertTrue(
            NavChromeCatalog.showBottomBarForRoute(
                route = TruckieRoutes.VEHICLES,
                mapHomeEnabled = true,
                cabViewEnabled = false,
            ),
        )
    }

    @Test
    fun driverDestinationRequiresCabViewFlag() {
        assertEquals(
            FlagKeys.CABVIEW_REDESIGN,
            NavChromeCatalog.requiredFlag(TruckiePrimaryDestination.DRIVER),
        )
        assertEquals(TruckieRoutes.DRIVER, NavChromeCatalog.routeFor(TruckiePrimaryDestination.DRIVER))
        assertEquals(
            TruckiePrimaryDestination.DRIVER,
            NavChromeCatalog.destinationForRoute(TruckieRoutes.DRIVER),
        )
        val off = LocalFeatureFlags()
        assertFalse(NavChromeCatalog.canNavigate(TruckiePrimaryDestination.DRIVER, off))
        val on = LocalFeatureFlags(mapOf(FlagKeys.CABVIEW_REDESIGN to true))
        assertTrue(NavChromeCatalog.canNavigate(TruckiePrimaryDestination.DRIVER, on))
        // Bottom-nav primary list stays trip-first without Driver (overflow-only).
        assertFalse(NavChromeCatalog.primaryDestinations.contains(TruckiePrimaryDestination.DRIVER))
        assertFalse(TruckieRoutes.primaryRoutes.contains(TruckieRoutes.DRIVER))
    }

    @Test
    fun cabViewUpNavigationFromPrimaryTabs() {
        assertTrue(NavChromeCatalog.canNavigateUp(TruckieRoutes.VEHICLES, cabViewEnabled = true))
        assertTrue(NavChromeCatalog.canNavigateUp(TruckieRoutes.ROUTES, cabViewEnabled = true))
        assertTrue(NavChromeCatalog.canNavigateUp(TruckieRoutes.SETTINGS, cabViewEnabled = true))
        assertTrue(NavChromeCatalog.canNavigateUp(TruckieRoutes.DRIVER, cabViewEnabled = true))
        assertFalse(NavChromeCatalog.canNavigateUp(TruckieRoutes.HOME, cabViewEnabled = true))
        assertFalse(NavChromeCatalog.canNavigateUp(TruckieRoutes.VEHICLES, cabViewEnabled = false))
        assertTrue(NavChromeCatalog.canNavigateUp(TruckieRoutes.ADD_STOP, cabViewEnabled = false))
    }

    @Test
    fun vehicleCopyAuditsSayVehicleNeverTruck() {
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Vehicle profiles"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Add Vehicle"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("No Vehicles yet"))
        assertTrue(CabViewCopyAudit.containsForbiddenCommentary("Tap row = set active"))
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                "Leave blank for video-matching rates. Enter your e-TAG serial for tagged rates.",
            ),
        )
    }
}
