package com.truckie1.app.ui

import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.OptimizedTourResult
import com.truckie1.routing.OptimizedTourRouter
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.ActiveTourSession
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
            FlagKeys.ROUTE_OPTIMIZE to true,
            FlagKeys.GEOGRAPHIC_TOUR_ORDER to true,
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.40, 153.00)
    private val planner = StopFirstPlanner(tour, flags, { location }, { "ABC123" })
    private val far = address("Far", -27.60)
    private val near = address("Near", -27.42)
    private val middle = address("Middle", -27.50)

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
    )

    @Test
    fun firstStopCreatesRoundTripFromCurrentLocation() {
        assertNull(tour.activeRoute())
        assertEquals("Current location", planner.start?.addressLabel)
        assertTrue(planner.roundTrip)

        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        location = LatLngPoint(-27.70, 153.10)
        assertTrue(planner.addStop(near, StopKind.DROP_OFF_UNLOAD))

        val route = requireNotNull(tour.activeRoute())
        assertEquals(1, tour.listRoutes().size)
        assertEquals(RouteEndpoint("Current location", -27.40, 153.00), route.start)
        assertEquals(route.start, route.end)
        assertEquals("ABC123", route.vehicleRego)
        assertEquals(listOf(StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD), route.stops.map { it.kind })
        assertEquals(listOf("Far", "Near"), route.stops.map { it.addressLabel })
    }

    @Test
    fun missingLocationStillSavesStopsAndUsesLaterFix() {
        location = null
        assertNull(planner.start)
        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        assertNull(tour.activeRoute()?.start)

        location = LatLngPoint(-27.40, 153.00)
        assertTrue(planner.onLocationAvailable())
        assertEquals(-27.40, tour.activeRoute()?.start?.latitude)
        assertTrue(tour.activeRoute()?.isRoundTrip == true)
    }

    @Test
    fun driverCanChooseStartAndEndBeforeOrAfterAddingStops() {
        assertTrue(planner.setStart(near))
        assertTrue(planner.setRoundTrip(false))
        assertTrue(planner.setEnd(far))
        assertTrue(tour.listRoutes().isEmpty())

        assertTrue(planner.addStop(middle, StopKind.DROP_OFF_UNLOAD))
        assertEquals("Near", tour.activeRoute()?.start?.addressLabel)
        assertEquals("Far", tour.activeRoute()?.end?.addressLabel)

        assertTrue(planner.setRoundTrip(true))
        assertEquals(tour.activeRoute()?.start, tour.activeRoute()?.end)
        assertTrue(planner.setStart(middle))
        assertEquals("Middle", tour.activeRoute()?.end?.addressLabel)

        assertTrue(planner.setRoundTrip(false))
        assertTrue(planner.setEnd(far))
        assertTrue(planner.useCurrentLocation())
        assertEquals("Current location", tour.activeRoute()?.start?.addressLabel)
        assertEquals("Far", tour.activeRoute()?.end?.addressLabel)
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
            assertFalse(planner.setStart(it))
            assertFalse(planner.setEnd(it))
        }
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun preservesExistingRoutesAndTheirEndpoints() {
        val saved = tour.createRoute(
            name = "Saved",
            dateChoice = RouteDateChoice.TODAY,
            start = RouteEndpoint("Depot", -27.3, 153.0),
            end = RouteEndpoint("Yard", -27.7, 153.0),
        )
        tour.addStop(RouteStop("old", "Old stop", -27.5, 153.0, StopKind.PICKUP_LOAD))
        val existing = requireNotNull(tour.routeById(saved.id))

        assertTrue(planner.startNewStops())
        assertNull(tour.activeRoute())
        assertTrue(planner.addStop(near, StopKind.DROP_OFF_UNLOAD))
        assertEquals(existing, tour.routeById(saved.id))
        assertEquals(2, tour.listRoutes().size)

        tour.openRoute(saved.id)
        assertTrue(planner.addStop(far, StopKind.PICKUP_LOAD))
        val updated = requireNotNull(tour.activeRoute())
        assertEquals(existing.start, updated.start)
        assertEquals(existing.end, updated.end)
        assertEquals(existing.stops.first(), updated.stops.first())
    }

    @Test
    fun disabledFlagAndDemoModeDoNotChangeRoutes() {
        flags.setEnabled(FlagKeys.STOP_FIRST_PULLUP, false)
        assertFalse(planner.addStop(far, StopKind.PICKUP_LOAD))
        assertFalse(planner.setStart(near))
        assertTrue(tour.listRoutes().isEmpty())

        flags.setEnabled(FlagKeys.STOP_FIRST_PULLUP, true)
        val demo = DemoAppDataSource.create().routes
        val before = demo.activeRoute()
        val demoPlanner = StopFirstPlanner(demo, flags, { location })
        flags.setEnabled(FlagKeys.DEMO_MODE, true)
        assertFalse(demoPlanner.addStop(far, StopKind.PICKUP_LOAD))
        assertFalse(demoPlanner.setRoundTrip(false))
        assertFalse(demoPlanner.startNewStops())
        assertEquals(before, demo.activeRoute())
    }

    @Test
    fun automaticallyOptimisesAndKeepsEndpointsFixed() = runBlocking {
        planner.addStop(far, StopKind.PICKUP_LOAD)
        planner.addStop(near, StopKind.DROP_OFF_UNLOAD)
        planner.addStop(middle, StopKind.DROP_OFF_UNLOAD)
        val before = requireNotNull(tour.activeRoute())

        val result = optimizer().optimizeActive()

        val after = requireNotNull(tour.activeRoute())
        assertTrue(result is StopFirstOptimizer.Result.Done)
        assertEquals(before.start, after.start)
        assertEquals(before.end, after.end)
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
