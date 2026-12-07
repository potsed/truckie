package com.truckie1.app.trips

import com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.StubPathRouter
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/google_maps_route_handoff.feature — session handoff payload.
 */
class GoogleMapsRouteHandoffSessionTest {

    private val start = RouteEndpoint("Depot", -27.45, 153.01)
    private val end = RouteEndpoint("Customer", -27.47, 153.03)
    private val stopNear = RouteStop(
        id = "near",
        addressLabel = "Near stop",
        latitude = -27.46,
        longitude = 153.02,
        kind = StopKind.PICKUP_LOAD,
        order = 0,
    )
    private val stopFar = RouteStop(
        id = "far",
        addressLabel = "Far stop",
        latitude = -27.465,
        longitude = 153.025,
        kind = StopKind.DROP_OFF_UNLOAD,
        order = 1,
    )

    private val vehicle = Vehicle(
        rego = "ABC123",
        nickname = "Rigid",
        vehicleType = "Rigid",
        make = "Volvo",
        model = "FM",
        year = 2019,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 12.5,
        massT = 10.0,
        tareT = 8.5,
        gvmT = 26.0,
        gcmT = 42.5,
        axleCount = 3,
        networkClass = "GML",
    )

    private fun flagsOn(): LocalFeatureFlags = LocalFeatureFlags(
        mapOf(
            FlagKeys.NAVIGATE to true,
            FlagKeys.NAVIGATE_MULTI_STOP to true,
            FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to true,
        ),
    )

    private fun session(): RouteNavigateSession = RouteNavigateSession(
        composerProvider = { MultiStopTourComposer(pathRouter = StubPathRouter()) },
    )

    @Test
    fun externalHandoffCarriesOriginOrderedStopsAndDestination() = runBlocking {
        val route = Route(
            id = "r1",
            dateEpochDay = 20_000,
            start = start,
            end = end,
            stops = listOf(stopFar, stopNear), // unordered list; handoff uses order field
        )
        val selection = NavigationAppSelection.External(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            label = "Google Maps",
        )
        when (
            val result = session().start(
                flags = flagsOn(),
                route = route,
                vehicle = vehicle,
                bufferM = 0.15,
                selection = selection,
            )
        ) {
            is RouteNavigateSession.Result.Ready -> {
                assertNotNull(result.path)
                assertTrue(result.path.points.size >= 2)
                val handoff = requireNotNull(result.externalHandoff)
                assertEquals(GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE, handoff.packageName)
                assertEquals(start.latitude, handoff.origin.latitude, 0.0)
                assertEquals(start.longitude, handoff.origin.longitude, 0.0)
                assertEquals(2, handoff.intermediateStops.size)
                assertEquals(stopNear.latitude!!, handoff.intermediateStops[0].latitude, 0.0)
                assertEquals(stopFar.latitude!!, handoff.intermediateStops[1].latitude, 0.0)
                assertEquals(end.latitude, handoff.destination.latitude, 0.0)
                assertEquals(end.longitude, handoff.destination.longitude, 0.0)
            }
            else -> error("expected Ready with handoff, got $result")
        }
    }

    @Test
    fun inAppSelectionYieldsNoExternalHandoff() = runBlocking {
        val route = Route(
            id = "r1",
            dateEpochDay = 20_000,
            start = start,
            end = end,
            stops = listOf(stopNear),
        )
        val result = session().start(
            flags = flagsOn(),
            route = route,
            vehicle = vehicle,
            bufferM = 0.15,
            selection = NavigationAppSelection.InAppTruckie,
        )
        assertTrue(result is RouteNavigateSession.Result.Ready)
        assertNull((result as RouteNavigateSession.Result.Ready).externalHandoff)
    }

    @Test
    fun skipsIntermediateStopsMissingCoordinates() = runBlocking {
        val unverified = RouteStop(
            id = "bad",
            addressLabel = "No coords",
            latitude = null,
            longitude = null,
            kind = StopKind.PICKUP_LOAD,
            order = 0,
        )
        val route = Route(
            id = "r1",
            dateEpochDay = 20_000,
            start = start,
            end = end,
            stops = listOf(unverified, stopNear),
        )
        val selection = NavigationAppSelection.External(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            label = "Google Maps",
        )
        val result = session().start(
            flags = flagsOn(),
            route = route,
            vehicle = vehicle,
            bufferM = 0.15,
            selection = selection,
        ) as RouteNavigateSession.Result.Ready
        val handoff = requireNotNull(result.externalHandoff)
        assertEquals(1, handoff.intermediateStops.size)
        assertEquals("Near stop", handoff.intermediateStops[0].addressLabel)
    }
}
