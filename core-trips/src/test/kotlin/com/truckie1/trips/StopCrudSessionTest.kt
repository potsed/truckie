package com.truckie1.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Gherkin: features/stop_crud.feature — domain add / list / view / edit / delete.
 */
class StopCrudSessionTest {

    private val today = LocalDate.of(2026, 11, 29)

    private fun tourWithEndpoints(): ActiveTourSession {
        val tour = ActiveTourSession()
        tour.createRoute(
            name = "SEQ run",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            start = RouteEndpoint("Depot", -27.4, 153.0),
            end = RouteEndpoint("Depot", -27.4, 153.0),
        )
        return tour
    }

    @Test
    fun addVerifiedPickupStopAppearsOnRoute() {
        val tour = tourWithEndpoints()
        tour.addStop(
            RouteStop(
                id = "s1",
                addressLabel = "28 Quarry Road, Stapylton QLD 4207",
                latitude = -27.733,
                longitude = 153.245,
                kind = StopKind.PICKUP_LOAD,
            ),
        )
        val stop = tour.activeRoute()!!.stops.single()
        assertEquals("28 Quarry Road, Stapylton QLD 4207", stop.addressLabel)
        assertEquals(StopKind.PICKUP_LOAD, stop.kind)
        assertEquals(0, stop.order)
    }

    @Test
    fun listStopsPreservesOrder() {
        val tour = tourWithEndpoints()
        tour.addStop(RouteStop(id = "a", addressLabel = "Depot A", kind = StopKind.PICKUP_LOAD))
        tour.addStop(RouteStop(id = "b", addressLabel = "Site B", kind = StopKind.DROP_OFF_UNLOAD))
        assertEquals(
            listOf("Depot A", "Site B"),
            tour.activeRoute()!!.stops.map { it.addressLabel },
        )
    }

    @Test
    fun viewStopReturnsAddressAndKind() {
        val tour = tourWithEndpoints()
        tour.addStop(
            RouteStop(
                id = "v1",
                addressLabel = "13 Christensen Road, Stapylton QLD 4207",
                kind = StopKind.DROP_OFF_UNLOAD,
                latitude = -27.73,
                longitude = 153.24,
            ),
        )
        val viewed = tour.activeRoute()!!.stops.first { it.id == "v1" }
        assertEquals("13 Christensen Road, Stapylton QLD 4207", viewed.addressLabel)
        assertEquals(StopKind.DROP_OFF_UNLOAD, viewed.kind)
    }

    @Test
    fun editStopUpdatesAddressAndKindKeepingIdAndOrder() {
        val tour = tourWithEndpoints()
        tour.addStop(
            RouteStop(
                id = "e1",
                addressLabel = "Old Address",
                kind = StopKind.PICKUP_LOAD,
                latitude = -27.0,
                longitude = 153.0,
            ),
        )
        tour.addStop(
            RouteStop(id = "e2", addressLabel = "Other", kind = StopKind.DROP_OFF_UNLOAD),
        )

        tour.updateStop(
            RouteStop(
                id = "e1",
                addressLabel = "61 Brandl Street, Eight Mile Plains QLD 4113",
                latitude = -27.58,
                longitude = 153.10,
                kind = StopKind.DROP_OFF_UNLOAD,
                order = 99, // caller order ignored — domain keeps previous order
            ),
        )

        val edited = tour.activeRoute()!!.stops.first { it.id == "e1" }
        assertEquals("e1", edited.id)
        assertEquals(0, edited.order)
        assertEquals("61 Brandl Street, Eight Mile Plains QLD 4113", edited.addressLabel)
        assertEquals(StopKind.DROP_OFF_UNLOAD, edited.kind)
        assertEquals(-27.58, edited.latitude!!, 0.0001)
        assertEquals(
            listOf("e1", "e2"),
            tour.activeRoute()!!.stops.map { it.id },
        )
    }

    @Test
    fun deleteStopRemovesAndRenumbers() {
        val tour = tourWithEndpoints()
        tour.addStop(RouteStop(id = "keep", addressLabel = "Keep", kind = StopKind.PICKUP_LOAD))
        tour.addStop(RouteStop(id = "remove", addressLabel = "Remove", kind = StopKind.DROP_OFF_UNLOAD))

        tour.removeStop("remove")

        assertEquals(listOf("Keep"), tour.activeRoute()!!.stops.map { it.addressLabel })
        assertEquals(listOf(0), tour.activeRoute()!!.stops.map { it.order })
        assertTrue(tour.stops().none { it.id == "remove" })
    }
}
