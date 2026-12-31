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
}
