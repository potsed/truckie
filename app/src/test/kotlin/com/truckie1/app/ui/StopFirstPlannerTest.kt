package com.truckie1.app.ui

import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.OptimizedTourResult
import com.truckie1.routing.OptimizedTourRouter
import com.truckie1.routing.PathRouter
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.DayTripCatalog
import com.truckie1.trips.Route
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

/** Gherkin: features/stop_first_pullup.feature */
class StopFirstPlannerTest {
    private val tour = ActiveTourSession()
    private val flags = LocalFeatureFlags(
        mapOf(
            FlagKeys.STOP_FIRST_PULLUP to true,
            FlagKeys.DAILY_START_END to false,
            FlagKeys.ROUTE_OPTIMIZE to true,
            FlagKeys.GEOGRAPHIC_TOUR_ORDER to true,
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.40, 153.00)
    private val planner = StopFirstPlanner(tour, flags, { location }, { "ABC123" })
    private val far = address("Far", -27.60)
    private val near = address("Near", -27.42)
    private val middle = address("Middle", -27.50)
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

    private fun optimizer(
        composer: MultiStopTourComposer = MultiStopTourComposer(
            StubPathRouter(),
            geographicTourOrder = true,
        ),
    ) = StopFirstOptimizer(
        routes = { tour },
        trips = { tour },
        flags = flags,
        composer = { composer },
        vehicle = { DemoDataset.vehicle },
        bufferM = { 0.3 },
        polyline = MapRoutePolylineSession(),
        location = { location },
    )

    @Test
    fun firstStopSavesTheDayWithoutCreatingARoute() {
        assertNull(tour.activeRoute())

        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        location = LatLngPoint(-27.70, 153.10)
        assertTrue(planner.addStop(near, StopKind.DROP_OFF_UNLOAD))
        assertTrue(planner.addStop(fuelStop, StopKind.FUEL))

        val day = requireNotNull(tour.activeRoute())
        assertTrue(DayTripCatalog.isDayTrip(day))
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(day.name)
        assertNull(day.start)
        assertNull(day.end)
        assertEquals("ABC123", day.vehicleRego)
        assertEquals(
            listOf(StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.FUEL),
            day.stops.map { it.kind },
        )
        assertEquals(listOf("Far", "Near", "Fuel"), day.stops.map { it.addressLabel })
    }

    @Test
    fun missingLocationStillSavesDailyStops() {
        location = null
        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(tour.activeRoute()?.start)
    }

    @Test
    fun rejectsFreeTextUnverifiedAndNonGnafAddresses() {
        val invalid = listOf(
            null,
            AddressSuggestion("No coordinates", source = "gnaf"),
            address("Nominatim", -27.5, source = "nominatim"),
            address("Unknown source", -27.5, source = ""),
        )
        invalid.forEach {
            assertFalse(planner.addStop(it, StopKind.PICKUP_LOAD))
        }
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(tour.activeRoute())
    }

    @Test
    fun preservesExistingRoutesAndKeepsDailyStopsSeparate() {
        val saved = tour.createRoute(
            name = "Saved",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Depot", -27.3, 153.0),
            end = RouteEndpoint("Yard", -27.7, 153.0),
        )
        tour.addStop(RouteStop("old", "Old stop", -27.5, 153.0, StopKind.PICKUP_LOAD))
        val existing = requireNotNull(tour.routeById(saved.id))

        assertTrue(planner.startNewStops())
        assertTrue(tour.activeRoute() == null || DayTripCatalog.isDayTrip(tour.activeRoute()!!))
        assertTrue(planner.addStop(near, StopKind.DROP_OFF_UNLOAD))
        assertEquals(existing, tour.routeById(saved.id))
        assertEquals(1, tour.listRoutes().size)
        assertEquals(listOf("Near"), tour.activeRoute()?.stops?.map { it.addressLabel })

        tour.openRoute(saved.id)
        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        val updated = requireNotNull(tour.activeRoute())
        assertEquals(existing.start, updated.start)
        assertEquals(existing.end, updated.end)
        assertEquals(existing.stops.first(), updated.stops.first())
        assertEquals("Far", updated.stops.last().addressLabel)
        assertEquals(listOf("Near"), tour.routeById(requireNotNull(planner.dayTripId()))?.stops?.map { it.addressLabel })
    }

    @Test
    fun creatingARouteDoesNotCopyDailyStops() {
        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        assertTrue(planner.addStop(near, StopKind.DROP_OFF_UNLOAD))
        val dayId = requireNotNull(tour.activeRoute()?.id)

        val created = tour.createRoute(
            name = "Regular",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Depot", -27.3, 153.0),
            end = RouteEndpoint("Yard", -27.7, 153.0),
        )
        assertTrue(created.stops.isEmpty())
        assertEquals(listOf("Far", "Near"), tour.routeById(dayId)?.stops?.map { it.addressLabel })
        assertEquals(1, tour.listRoutes().size)
        assertEquals("Regular", tour.listRoutes().single().name)

        assertTrue(planner.addStop(fuelStop, StopKind.FUEL))
        assertEquals(listOf("Fuel"), tour.activeRoute()?.stops?.map { it.addressLabel })
        assertEquals(listOf("Far", "Near"), tour.routeById(dayId)?.stops?.map { it.addressLabel })

        assertTrue(planner.startNewStops())
        assertEquals(listOf("Far", "Near"), tour.activeRoute()?.stops?.map { it.addressLabel })
        assertEquals(listOf("Fuel"), tour.routeById(created.id)?.stops?.map { it.addressLabel })
    }

    @Test
    fun disabledFlagAndDemoModeDoNotChangeRoutes() {
        flags.setEnabled(FlagKeys.STOP_FIRST_PULLUP, false)
        assertFalse(planner.addStop(far, StopKind.PICKUP_LOAD))
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(tour.activeRoute())

        flags.setEnabled(FlagKeys.STOP_FIRST_PULLUP, true)
        val demo = DemoAppDataSource.create().routes
        val before = demo.activeRoute()
        val demoPlanner = StopFirstPlanner(demo, flags, { location })
        flags.setEnabled(FlagKeys.DEMO_MODE, true)
        assertFalse(demoPlanner.addStop(far, StopKind.PICKUP_LOAD))
        assertFalse(demoPlanner.startNewStops())
        assertEquals(before, demo.activeRoute())
    }

    @Test
    fun automaticallyOptimisesDailyStopsWithoutSavingEndpoints() = runBlocking {
        planner.addStop(far, StopKind.PICKUP_LOAD)
        planner.addStop(near, StopKind.DROP_OFF_UNLOAD)
        planner.addStop(middle, StopKind.DROP_OFF_UNLOAD)
        val before = requireNotNull(tour.activeRoute())
        assertNull(before.start)
        assertNull(before.end)

        val result = optimizer().optimizeActive()

        val after = requireNotNull(tour.activeRoute())
        assertTrue(result is StopFirstOptimizer.Result.Done)
        assertNull(after.start)
        assertNull(after.end)
        assertTrue(tour.listRoutes().isEmpty())
        assertEquals(before.stops.associateBy { it.id }.keys, after.stops.associateBy { it.id }.keys)
        assertEquals(
            before.stops.associate { it.id to it.copy(order = 0) },
            after.stops.associate { it.id to it.copy(order = 0) },
        )
        assertTrue(before.stops.map { it.id } != after.stops.map { it.id })
    }

    @Test
    fun singleStopIsRoutedWhenNativeOptimiserNeedsMoreLocations() = runBlocking {
        planner.addStop(far, StopKind.PICKUP_LOAD)
        val native = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
            ): OptimizedTourResult = error("Single stop does not need native optimisation")
        }
        val composer = MultiStopTourComposer(
            StubPathRouter(),
            valhallaOptimized = true,
            optimizedTourRouter = native,
        )
        assertTrue(optimizer(composer).optimizeActive() is StopFirstOptimizer.Result.Done)
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun discardsOptimisationWhenActiveRouteChanges() = runBlocking {
        planner.addStop(far, StopKind.PICKUP_LOAD)
        planner.addStop(near, StopKind.DROP_OFF_UNLOAD)
        val original = requireNotNull(tour.activeRoute())
        val other = Route(id = "other", name = "Other", dateEpochDay = 1)
        val stub = StubPathRouter()
        val switching = object : PathRouter by stub {
            override suspend fun path(
                start: RouteEndpoint,
                end: RouteEndpoint,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
            ) = stub.path(start, end, preferences, customModel, avoidUnderBridges).also {
                tour.replaceActive(other)
            }
        }
        val result = optimizer(MultiStopTourComposer(switching, geographicTourOrder = true)).optimizeActive()
        assertEquals(StopFirstOptimizer.Result.Stale, result)
        assertEquals(other, tour.activeRoute())
        assertEquals(original, tour.routeById(original.id))
    }
}
