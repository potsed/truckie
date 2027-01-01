package com.truckie1.app.ui

import com.truckie1.app.settings.InMemoryDailyDefaultStopsStore
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.StubPathRouter
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.DayTripCatalog
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/daily_start_end.feature */
class DailyStartEndPlannerTest {
    private val tour = ActiveTourSession()
    private val flags = LocalFeatureFlags(
        mapOf(
            FlagKeys.STOP_FIRST_PULLUP to true,
            FlagKeys.DAILY_START_END to true,
            FlagKeys.ROUTE_OPTIMIZE to true,
            FlagKeys.GEOGRAPHIC_TOUR_ORDER to true,
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.40, 153.00)
    private val defaults = InMemoryDailyDefaultStopsStore()
    private val planner = StopFirstPlanner(tour, flags, { location }, { "ABC123" }, defaults = defaults)
    private val depot = address("DHL Depot, Brisbane Airport", -27.39)
    private val yard = address("Yard", -27.62)
    private val pickup = address("Far", -27.60)
    private val dropOff = address("Near", -27.42)
    private val fuelStop = address("Fuel", -27.48)

    private fun address(
        label: String,
        lat: Double,
        source: String = "gnaf",
    ) = AddressSuggestion(
        label = label,
        latitude = lat,
        longitude = 153.00,
        source = source,
    )

    private fun day() = requireNotNull(tour.activeRoute())

    private fun labels(kind: StopKind) = day().stops.filter { it.kind == kind }.map { it.addressLabel }

    @Test
    fun noDefaultLeavesOnlyTheStopsTheDriverAdds() {
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertTrue(planner.addStop(dropOff, StopKind.DROP_OFF_UNLOAD))
        assertTrue(planner.addStop(fuelStop, StopKind.FUEL))
        val trip = day()
        assertTrue(DayTripCatalog.isDayTrip(trip))
        assertNull(trip.start)
        assertNull(trip.end)
        assertTrue(labels(StopKind.START).isEmpty())
        assertTrue(labels(StopKind.END).isEmpty())
        assertEquals(
            listOf(StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.FUEL),
            trip.stops.map { it.kind },
        )
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(trip.name)
    }

    @Test
    fun pullUpCannotChooseStartOrEndStops() {
        assertFalse(planner.addStop(depot, StopKind.START))
        assertFalse(planner.addStop(yard, StopKind.END))
        assertFalse(planner.setRoundTrip(true))
        assertNull(tour.activeRoute())
    }

    @Test
    fun sameDefaultPlaceIsAddedAsStartAndEnd() {
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(planner.applyDefaults())
        val trip = day()
        assertTrue(DayTripCatalog.isDayTrip(trip))
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertTrue(planner.roundTrip)
        assertNull(trip.start)
        assertNull(trip.end)
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(trip.name)
        assertEquals(listOf(StopKind.START, StopKind.END), trip.stops.map { it.kind })
    }

    @Test
    fun rejectsUnverifiedDefaultPlaces() {
        val invalid = listOf(
            null,
            AddressSuggestion("No coordinates", source = "gnaf"),
            address("Nominatim", -27.5, source = "nominatim"),
        )
        invalid.forEach {
            assertFalse(DailyDefaultStopsCatalog.saveSamePlace(defaults, it))
            assertFalse(DailyDefaultStopsCatalog.saveStart(defaults, it))
            assertFalse(DailyDefaultStopsCatalog.saveEnd(defaults, it))
        }
        assertNull(defaults.current().start)
        assertNull(defaults.current().end)
        assertFalse(planner.applyDefaults())
        assertNull(tour.activeRoute())
    }

    @Test
    fun separateDefaultStartAndEndPlaces() {
        assertTrue(DailyDefaultStopsCatalog.saveStart(defaults, depot))
        assertTrue(DailyDefaultStopsCatalog.saveEnd(defaults, yard))
        assertTrue(planner.applyDefaults())
        val trip = day()
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(yard.label), labels(StopKind.END))
        assertFalse(planner.roundTrip)
        assertNull(trip.start)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun afterAllStopsAreMadeTheTripEndsAtTheEndStop() {
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(DailyDefaultStopsCatalog.saveEnd(defaults, yard))
        assertTrue(planner.applyDefaults())
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertTrue(planner.addStop(dropOff, StopKind.DROP_OFF_UNLOAD))
        assertTrue(planner.addStop(fuelStop, StopKind.FUEL))
        val trip = day()
        assertEquals(StopKind.START, trip.stops.first().kind)
        assertEquals(StopKind.END, trip.stops.last().kind)
        assertEquals(listOf(yard.label), labels(StopKind.END))
        val routing = requireNotNull(DayTripRouting.routeForGeometry(trip, location))
        assertEquals(depot.label, routing.start?.addressLabel)
        assertEquals(yard.label, routing.end?.addressLabel)
        val waypoints = com.truckie1.app.routing.ActiveTourPath.tourStopsFrom(routing)
        assertEquals(depot.label, waypoints.first().addressLabel)
        assertEquals(yard.label, waypoints.last().addressLabel)
        assertNull(trip.start)
        assertNull(trip.end)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun addingAStopOnANamedRouteDoesNotReopenTheDayTrip() {
        val dayId = planner.dayTripId()
        tour.replaceActive(
            com.truckie1.trips.Route(
                id = dayId,
                name = null,
                dateEpochDay = java.time.LocalDate.now().toEpochDay(),
                stops = listOf(
                    RouteStop("end", yard.label, yard.latitude, yard.longitude, StopKind.END),
                    RouteStop("pickup", pickup.label, pickup.latitude, pickup.longitude, StopKind.PICKUP_LOAD),
                    RouteStop("start", depot.label, depot.latitude, depot.longitude, StopKind.START),
                ),
            ),
        )
        val saved = tour.createRoute(
            name = "Regular",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Other depot", -27.2, 153.0),
            end = RouteEndpoint("Other yard", -27.8, 153.0),
        )
        assertTrue(planner.addStop(dropOff, StopKind.PICKUP_LOAD))
        val active = requireNotNull(tour.activeRoute())
        assertEquals(saved.id, active.id)
        assertEquals("Regular", active.name)
        assertEquals(dropOff.label, active.stops.last().addressLabel)
        assertEquals(
            listOf(yard.label, pickup.label, depot.label),
            tour.routeById(dayId)?.stops?.map { it.addressLabel },
        )
    }

    @Test
    fun addingWorkStopsLeavesDefaultStartAndEndUnchanged() {
        assertTrue(DailyDefaultStopsCatalog.saveStart(defaults, depot))
        assertTrue(DailyDefaultStopsCatalog.saveEnd(defaults, yard))
        assertTrue(planner.applyDefaults())
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertTrue(planner.addStop(dropOff, StopKind.DROP_OFF_UNLOAD))
        assertTrue(planner.addStop(fuelStop, StopKind.FUEL))
        val trip = day()
        assertEquals(
            listOf(StopKind.START, StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.FUEL, StopKind.END),
            trip.stops.map { it.kind },
        )
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(yard.label), labels(StopKind.END))
        assertEquals(depot.label, defaults.current().start?.label)
        assertEquals(yard.label, defaults.current().end?.label)
        assertNull(trip.start)
        assertNull(trip.end)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun currentLocationIsNotUsedAsTheDefaultStart() {
        location = LatLngPoint(-27.47, 153.02)
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertFalse(planner.useCurrentLocation())
        assertTrue(labels(StopKind.START).isEmpty())
        assertNull(day().start)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun missingLocationStillAppliesTheDefaultPlace() {
        location = null
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(planner.applyDefaults())
        assertTrue(planner.addStop(dropOff, StopKind.DROP_OFF_UNLOAD))
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertEquals(listOf(dropOff.label), labels(StopKind.DROP_OFF_UNLOAD))
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun preservesSavedRoutesAndKeepsDailyStopsSeparate() {
        val saved = tour.createRoute(
            name = "Saved",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Saved depot", -27.3, 153.0),
            end = RouteEndpoint("Saved yard", -27.7, 153.0),
        )
        tour.addStop(RouteStop("old", "Old stop", -27.5, 153.0, StopKind.PICKUP_LOAD))
        val existing = requireNotNull(tour.routeById(saved.id))

        assertTrue(planner.startNewStops())
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(planner.applyDefaults())
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertEquals(existing, tour.routeById(saved.id))
        assertEquals(1, tour.listRoutes().size)

        val created = tour.createRoute(
            name = "Regular",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Other depot", -27.2, 153.0),
            end = RouteEndpoint("Other yard", -27.8, 153.0),
        )
        assertTrue(created.stops.isEmpty())
        assertEquals("Other depot", created.start?.addressLabel)
        val dayId = planner.dayTripId()
        val trip = requireNotNull(tour.routeById(dayId))
        assertEquals(listOf(depot.label), trip.stops.filter { it.kind == StopKind.START }.map { it.addressLabel })
        assertEquals(listOf(pickup.label), trip.stops.filter { it.kind == StopKind.PICKUP_LOAD }.map { it.addressLabel })
        assertNull(trip.start)
        assertEquals(2, tour.listRoutes().size)
    }

    @Test
    fun disabledFlagLeavesDailyStartAndEndUnset() {
        flags.setEnabled(FlagKeys.DAILY_START_END, false)
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertFalse(planner.applyDefaults())
        assertTrue(labels(StopKind.START).isEmpty())
        assertNull(day().start)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun demoModeDoesNotChangeDailyStops() {
        val demo = DemoAppDataSource.create().routes
        val before = demo.activeRoute()
        val demoDefaults = InMemoryDailyDefaultStopsStore()
        val demoPlanner = StopFirstPlanner(demo, flags, { location }, defaults = demoDefaults)
        flags.setEnabled(FlagKeys.DEMO_MODE, true)
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(demoDefaults, depot))
        assertFalse(demoPlanner.applyDefaults())
        assertFalse(demoPlanner.addStop(pickup, StopKind.PICKUP_LOAD))
        assertEquals(before, demo.activeRoute())
    }

    @Test
    fun clearingTheDefaultRemovesStartAndEndStops() {
        assertTrue(DailyDefaultStopsCatalog.saveSamePlace(defaults, depot))
        assertTrue(planner.applyDefaults())
        assertTrue(planner.addStop(pickup, StopKind.PICKUP_LOAD))
        defaults.clear()
        assertTrue(planner.applyDefaults())
        val trip = day()
        assertTrue(labels(StopKind.START).isEmpty())
        assertTrue(labels(StopKind.END).isEmpty())
        assertEquals(listOf(pickup.label), labels(StopKind.PICKUP_LOAD))
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun chosenStartAndEndStopsAreUsedWhenOptimising() = runBlocking {
        DailyDefaultStopsCatalog.saveSamePlace(defaults, depot)
        planner.applyDefaults()
        planner.addStop(pickup, StopKind.PICKUP_LOAD)
        planner.addStop(dropOff, StopKind.DROP_OFF_UNLOAD)
        val before = day()
        assertNull(before.start)
        assertNull(before.end)
        assertTrue(planner.roundTrip)

        val optimizer = StopFirstOptimizer(
            routes = { tour },
            trips = { tour },
            flags = flags,
            composer = {
                MultiStopTourComposer(StubPathRouter(), geographicTourOrder = true)
            },
            vehicle = { DemoDataset.vehicle },
            bufferM = { 0.3 },
            polyline = MapRoutePolylineSession(),
            location = { location },
        )
        val result = optimizer.optimizeActive()
        val after = day()
        assertTrue(result is StopFirstOptimizer.Result.Done)
        assertNull(after.start)
        assertNull(after.end)
        assertEquals(listOf(depot.label), after.stops.filter { it.kind == StopKind.START }.map { it.addressLabel })
        assertEquals(listOf(depot.label), after.stops.filter { it.kind == StopKind.END }.map { it.addressLabel })
        assertEquals(StopKind.START, after.stops.first().kind)
        assertEquals(StopKind.END, after.stops.last().kind)
        assertTrue(tour.listRoutes().isEmpty())
    }
}
