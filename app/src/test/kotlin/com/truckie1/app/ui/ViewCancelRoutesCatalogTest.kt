package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/view_cancel_routes.feature — catalog / flag / menu order.
 */
class ViewCancelRoutesCatalogTest {

    @Test
    fun flagKeyAndDefaultsOn() {
        assertEquals("ff_view_cancel_routes", FlagKeys.VIEW_CANCEL_ROUTES)
        assertEquals(FlagKeys.VIEW_CANCEL_ROUTES, ViewCancelRoutesCatalog.FLAG_KEY)
        assertTrue(ViewCancelRoutesCatalog.DEFAULT_ENABLED)
        assertTrue(ViewCancelRoutesCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
    }

    @Test
    fun setEnabledTogglesMenuAndList() {
        val flags = LocalFeatureFlags()
        assertFalse(ViewCancelRoutesCatalog.isEnabled(flags))
        assertFalse(ViewCancelRoutesCatalog.showsInOverflowMenu(flags))
        assertFalse(ViewCancelRoutesCatalog.allowsOpen(flags))
        assertFalse(ViewCancelRoutesCatalog.allowsCancelOrDelete(flags))

        ViewCancelRoutesCatalog.setEnabled(flags, true)
        assertTrue(ViewCancelRoutesCatalog.isEnabled(flags))
        assertTrue(ViewCancelRoutesCatalog.showsInOverflowMenu(flags))
        assertTrue(ViewCancelRoutesCatalog.allowsOpen(flags))
        assertTrue(ViewCancelRoutesCatalog.allowsCancelOrDelete(flags))
    }

    @Test
    fun demoModeBlocksCancelAndDeleteWhileFlagOn() {
        val flags = LocalFeatureFlags()
        ViewCancelRoutesCatalog.setEnabled(flags, true)
        DemoModeCatalog.setEnabled(flags, true)
        assertTrue(ViewCancelRoutesCatalog.isEnabled(flags))
        assertTrue(ViewCancelRoutesCatalog.allowsOpen(flags))
        assertFalse(ViewCancelRoutesCatalog.allowsCancelOrDelete(flags))
    }

    @Test
    fun overflowMenuOrderIsVehiclesRoutesTripDriverSettings() {
        val on = LocalFeatureFlags(mapOf(FlagKeys.VIEW_CANCEL_ROUTES to true))
        assertEquals(
            listOf(
                TruckiePrimaryDestination.VEHICLES,
                TruckiePrimaryDestination.ROUTES,
                TruckiePrimaryDestination.PLAN_TRIP,
                TruckiePrimaryDestination.DRIVER,
                TruckiePrimaryDestination.SETTINGS,
            ),
            ViewCancelRoutesCatalog.overflowDestinations(cabViewEnabled = true, flags = on),
        )
        assertEquals(
            listOf(
                TruckiePrimaryDestination.VEHICLES,
                TruckiePrimaryDestination.ROUTES,
                TruckiePrimaryDestination.PLAN_TRIP,
                TruckiePrimaryDestination.SETTINGS,
            ),
            ViewCancelRoutesCatalog.overflowDestinations(cabViewEnabled = false, flags = on),
        )
        val off = LocalFeatureFlags()
        assertEquals(
            listOf(
                TruckiePrimaryDestination.VEHICLES,
                TruckiePrimaryDestination.PLAN_TRIP,
                TruckiePrimaryDestination.SETTINGS,
            ),
            ViewCancelRoutesCatalog.overflowDestinations(cabViewEnabled = false, flags = off),
        )
    }

    @Test
    fun routesDestinationRequiresViewCancelFlag() {
        assertEquals(
            FlagKeys.VIEW_CANCEL_ROUTES,
            NavChromeCatalog.requiredFlag(TruckiePrimaryDestination.ROUTES),
        )
        assertEquals(TruckieRoutes.ROUTES, NavChromeCatalog.routeFor(TruckiePrimaryDestination.ROUTES))
        assertEquals(
            TruckiePrimaryDestination.ROUTES,
            NavChromeCatalog.destinationForRoute(TruckieRoutes.ROUTES),
        )
        val off = LocalFeatureFlags()
        assertFalse(NavChromeCatalog.canNavigate(TruckiePrimaryDestination.ROUTES, off))
        val on = LocalFeatureFlags(mapOf(FlagKeys.VIEW_CANCEL_ROUTES to true))
        assertTrue(NavChromeCatalog.canNavigate(TruckiePrimaryDestination.ROUTES, on))
        assertFalse(NavChromeCatalog.primaryDestinations.contains(TruckiePrimaryDestination.ROUTES))
        assertFalse(TruckieRoutes.primaryRoutes.contains(TruckieRoutes.ROUTES))
    }
}
