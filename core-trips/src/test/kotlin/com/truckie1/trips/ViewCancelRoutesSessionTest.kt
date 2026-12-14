package com.truckie1.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Gherkin: features/view_cancel_routes.feature — list / open / cancel / delete.
 */
class ViewCancelRoutesSessionTest {

    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun createKeepsPreviousRouteInListAndOpensNewAsActive() {
        val session = ActiveTourSession()
        val first = session.createRoute(
            name = "First job",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            vehicleRego = "ABC123",
        )
        val second = session.createRoute(
            name = "Second job",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            vehicleRego = "ABC123",
        )

        val listed = session.listRoutes()
        assertEquals(2, listed.size)
        assertTrue(listed.any { it.id == first.id && it.name == "First job" })
        assertTrue(listed.any { it.id == second.id && it.name == "Second job" })
        assertEquals(second.id, session.activeRoute()!!.id)
        assertEquals("ABC123", second.vehicleRego)
    }

    @Test
    fun openRouteSetsActive() {
        val session = ActiveTourSession()
        val first = session.createRoute(
            name = "Depot run",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
        )
        session.createRoute(
            name = "Other",
            dateChoice = RouteDateChoice.TOMORROW,
            today = today,
        )
        assertTrue(session.openRoute(first.id))
        assertEquals(first.id, session.activeRoute()!!.id)
        assertEquals("Depot run", session.activeRoute()!!.name)
    }

    @Test
    fun cancelActiveClearsActiveAndRemovesFromList() {
        val session = ActiveTourSession()
        val active = session.createRoute(
            name = "Morning run",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
        )
        session.createRoute(
            name = "Keep",
            dateChoice = RouteDateChoice.TOMORROW,
            today = today,
        )
        session.openRoute(active.id)
        assertTrue(session.cancelRoute(active.id))
        assertNull(session.activeRoute())
        assertFalse(session.listRoutes().any { it.id == active.id })
        assertEquals(1, session.listRoutes().size)
        assertEquals("Keep", session.listRoutes().single().name)
    }

    @Test
    fun deleteNonActiveLeavesActiveUnchanged() {
        val session = ActiveTourSession()
        val planned = session.createRoute(
            name = "Tomorrow job",
            dateChoice = RouteDateChoice.TOMORROW,
            today = today,
        )
        val active = session.createRoute(
            name = "Today job",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
        )
        assertTrue(session.deleteRoute(planned.id))
        assertEquals(active.id, session.activeRoute()!!.id)
        assertFalse(session.listRoutes().any { it.id == planned.id })
        assertEquals(1, session.listRoutes().size)
    }

    @Test
    fun listRowSummaryIncludesNameDateStartEndStopsAndVehicle() {
        val session = ActiveTourSession()
        val route = session.createRoute(
            name = "Airport run",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            start = RouteEndpoint("28 Quarry Road, Stapylton QLD 4207", -27.7, 153.2),
            end = RouteEndpoint("174 Tingal Road, Wynnum QLD 4178", -27.4, 153.1),
            vehicleRego = "TRK001",
        )
        session.addStop(
            RouteStop(id = "s1", addressLabel = "A", kind = StopKind.PICKUP_LOAD),
        )
        session.addStop(
            RouteStop(id = "s2", addressLabel = "B", kind = StopKind.DROP_OFF_UNLOAD),
        )
        val row = RouteListRow.from(session.activeRoute()!!, vehicleLabel = "TRK001 · Demo")
        assertEquals("Airport run", row.name)
        assertEquals(today, row.date)
        assertEquals("28 Quarry Road, Stapylton QLD 4207", row.startLabel)
        assertEquals("174 Tingal Road, Wynnum QLD 4178", row.endLabel)
        assertEquals(2, row.stopsCount)
        assertEquals("TRK001 · Demo", row.vehicleLabel)
        assertEquals(route.id, row.id)
    }

    @Test
    fun countRoutesOnDateSupportsDefaultNameLetters() {
        val session = ActiveTourSession()
        session.createRoute(name = "A", dateChoice = RouteDateChoice.TODAY, today = today)
        session.createRoute(name = "B", dateChoice = RouteDateChoice.TODAY, today = today)
        session.createRoute(name = "C", dateChoice = RouteDateChoice.TOMORROW, today = today)
        assertEquals(2, session.countRoutesOnDate(today.toEpochDay()))
        assertEquals(1, session.countRoutesOnDate(today.plusDays(1).toEpochDay()))
    }
}
