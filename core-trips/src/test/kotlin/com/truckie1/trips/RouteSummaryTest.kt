package com.truckie1.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Drawer sheet heading shows the route name only (not endpoints / stop counts).
 * Gherkin: features/map_first_home.feature, features/route_sheet_polish.feature
 */
class RouteSummaryTest {

    @Test
    fun stripIsRouteNameOnly() {
        val route = Route(
            id = "r1",
            name = "14 Dec 2026 - Route A",
            dateEpochDay = 20_000,
            status = RouteStatus.ACTIVE,
            start = RouteEndpoint("1-31 Elsie Street Kallangur QLD 4503", -27.25, 152.95),
            end = RouteEndpoint("1-31 Elsie Street Kallangur QLD 4503", -27.25, 152.95),
            stops = emptyList(),
        )
        assertEquals("14 Dec 2026 - Route A", RouteSummary.strip(route))
        assertFalse(RouteSummary.strip(route).contains("round trip", ignoreCase = true))
        assertFalse(RouteSummary.strip(route).contains("stops", ignoreCase = true))
        assertFalse(RouteSummary.strip(route).contains("Elsie", ignoreCase = true))
        assertFalse(RouteSummary.strip(route).contains("pickup", ignoreCase = true))
    }

    @Test
    fun stripFallsBackToUntitledWhenNameBlank() {
        val route = Route(
            id = "r2",
            name = null,
            dateEpochDay = 20_000,
            start = RouteEndpoint("Depot", -27.4, 153.0),
            end = RouteEndpoint("Customer", -27.5, 153.1),
        )
        assertEquals("Untitled route", RouteSummary.strip(route))
    }

    @Test
    fun emptyStripHasNoStopCount() {
        assertEquals("No active route", RouteSummary.emptyStrip())
    }
}
