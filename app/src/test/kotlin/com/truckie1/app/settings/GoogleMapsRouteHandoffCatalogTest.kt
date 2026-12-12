package com.truckie1.app.settings

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/google_maps_route_handoff.feature — catalog + flag.
 */
class GoogleMapsRouteHandoffCatalogTest {

    @Test
    fun flagKeyAndCatalogDefaults() {
        assertEquals("ff_google_maps_route_handoff", FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF)
        assertEquals(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF, GoogleMapsRouteHandoffCatalog.FLAG_KEY)
        assertTrue(GoogleMapsRouteHandoffCatalog.DEFAULT_ENABLED)
        assertTrue(GoogleMapsRouteHandoffCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertEquals(
            "com.google.android.apps.maps",
            GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
        )
        assertFalse(GoogleMapsRouteHandoffCatalog.replacesInAppRouting)
        assertTrue(GoogleMapsRouteHandoffCatalog.launchesBeforeInAppPathReady)
        val flags = LocalFeatureFlags()
        assertFalse(GoogleMapsRouteHandoffCatalog.isEnabled(flags))
        GoogleMapsRouteHandoffCatalog.setEnabled(flags, true)
        assertTrue(GoogleMapsRouteHandoffCatalog.isEnabled(flags))
    }
}
