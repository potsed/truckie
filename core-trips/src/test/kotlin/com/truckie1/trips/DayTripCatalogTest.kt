package com.truckie1.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Gherkin: features/stop_first_pullup.feature — daily stops are not listed as routes. */
class DayTripCatalogTest {
    @Test
    fun dayTripIdIsStableForTheDateAndHiddenFromSavedRoutes() {
        val today = LocalDate.of(2026, 12, 31)
        val id = DayTripCatalog.idFor(today.toEpochDay())
        assertTrue(id.startsWith(DayTripCatalog.ID_PREFIX))
        assertTrue(DayTripCatalog.isDayTripId(id))
        assertFalse(DayTripCatalog.isDayTripId("saved-route"))

        val session = ActiveTourSession()
        session.replaceActive(
            Route(
                id = id,
                name = null,
                dateEpochDay = today.toEpochDay(),
                stops = listOf(RouteStop("s1", "Far", -27.6, 153.0, StopKind.PICKUP_LOAD)),
            ),
        )
        val saved = session.createRoute(
            name = "Regular",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
        )

        assertEquals(listOf("Regular"), session.listRoutes().map { it.name })
        assertEquals(1, session.countRoutesOnDate(today.toEpochDay()))
        assertEquals(saved.id, session.activeRoute()?.id)
        assertEquals(1, session.routeById(id)?.stops?.size)
        assertEquals(2, session.storedRoutes().size)
    }

    @Test
    fun orderedStopsKeepStartFirstAndEndLast() {
        val stops = listOf(
            RouteStop("end", "Yard", -27.7, 153.0, StopKind.END, order = 0),
            RouteStop("fuel", "Fuel", -27.5, 153.0, StopKind.FUEL, order = 1),
            RouteStop("start", "Depot", -27.4, 153.0, StopKind.START, order = 2),
            RouteStop("pickup", "Pickup", -27.6, 153.0, StopKind.PICKUP_LOAD, order = 3),
        )
        val ordered = DayTripCatalog.orderedStops(stops)
        assertEquals(listOf(StopKind.START, StopKind.FUEL, StopKind.PICKUP_LOAD, StopKind.END), ordered.map { it.kind })
        assertEquals(listOf(0, 1, 2, 3), ordered.map { it.order })
    }

    @Test
    fun roundTripWhenStartAndEndStopsShareAPlace() {
        val route = Route(
            id = DayTripCatalog.idFor(LocalDate.of(2026, 12, 31).toEpochDay()),
            name = null,
            dateEpochDay = LocalDate.of(2026, 12, 31).toEpochDay(),
            stops = listOf(
                RouteStop("start", "Depot", -27.4, 153.0, StopKind.START),
                RouteStop("end", "Depot", -27.4, 153.0, StopKind.END),
            ),
        )
        assertTrue(DayTripCatalog.isRoundTrip(route))
        assertFalse(
            DayTripCatalog.isRoundTrip(
                route.copy(
                    stops = route.stops.dropLast(1) + RouteStop("end", "Yard", -27.7, 153.0, StopKind.END),
                ),
            ),
        )
    }
}
