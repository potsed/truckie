package com.truckie1.app.ui

import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.RouteNavigateSession
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.RoutingBridgeConstraint
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/navigate_reuse_computed_route.feature — ATNA-135.
 * Navigate reuses MapRoutePolylineSession constrained geometry; no full
 * PathRouter recalculation; identical points skip polyline redraw bump.
 */
class NavigateReuseComputedRouteTest {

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

    private fun flagsReuseOn(): LocalFeatureFlags = LocalFeatureFlags(
        mapOf(
            FlagKeys.MAP_HOME to true,
            FlagKeys.ROUTE_START_END to true,
            FlagKeys.ADDRESS_AUTOCOMPLETE to true,
            FlagKeys.NAVIGATE to true,
            FlagKeys.NAVIGATE_MULTI_STOP to true,
            FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE to true,
            FlagKeys.MAP_ROUTE_POLYLINE to true,
        ),
    )

    private fun verified(label: String, lat: Double, lng: Double) =
        AddressSuggestion(label = label, latitude = lat, longitude = lng)

    @Test
    fun navigateReusesPreviewWithoutPathRouterTourRecalc() = runBlocking {
        val recording = RecordingPathRouter(StubPathRouter())
        val polylineSession = MapRoutePolylineSession()
        val tour = ActiveTourSession()
        val controller = MapHomeController(
            routeSession = tour,
            navigateSession = RouteNavigateSession(
                composerProvider = { MultiStopTourComposer(pathRouter = recording) },
            ),
            polylineSession = polylineSession,
            flags = flagsReuseOn(),
            bridgeLoader = { emptyList() },
            activeVehicleHeightM = { vehicle.heightM },
            clearanceBufferM = { 0.15 },
        )
        assertTrue(
            controller.createRoute(
                CreateRouteInput(
                    name = "Run",
                    dateChoice = RouteDateChoice.TODAY,
                    customDate = null,
                    start = verified("Depot", -27.42, 153.10),
                    end = verified("Yard", -27.50, 153.20),
                ),
            ),
        )
        val preview = RoutePath(
            id = "home-preview",
            points = listOf(
                LatLngPoint(-27.42, 153.10),
                LatLngPoint(-27.46, 153.15),
                LatLngPoint(-27.50, 153.20),
            ),
            source = RoutePath.SOURCE_STUB,
        )
        val key = polylineSession.previewCacheKey(
            route = controller.route,
            vehicle = vehicle,
            bufferM = 0.15,
            bridgePassage = false,
            valhallaLive = false,
        )
        polylineSession.rememberPreview(key, preview)
        // Simulate home polyline already displaying the constrained path.
        // Navigate must reuse it — RecordingPathRouter stays at 0 calls.
        val beforeRev = controller.polylineRevision
        val result = controller.navigate(
            vehicle = vehicle,
            selection = NavigationAppSelection.InAppTruckie,
        )
        assertTrue(result is RouteNavigateSession.Result.Ready)
        val ready = result as RouteNavigateSession.Result.Ready
        assertEquals("home-preview", ready.path.id)
        assertEquals(preview.points, ready.path.points)
        assertEquals(0, recording.calls)
        // Home already showed this preview — do not bump solely to redraw it.
        assertEquals(beforeRev, controller.polylineRevision)
        assertEquals(preview.points, controller.navigatePathPoints)
    }

    @Test
    fun identicalReusedGeometrySkipsPolylineRevisionBump() = runBlocking {
        val polylineSession = MapRoutePolylineSession()
        val tour = ActiveTourSession()
        val controller = MapHomeController(
            routeSession = tour,
            navigateSession = RouteNavigateSession(
                composerProvider = { MultiStopTourComposer(StubPathRouter()) },
            ),
            polylineSession = polylineSession,
            flags = flagsReuseOn(),
            bridgeLoader = { emptyList() },
            activeVehicleHeightM = { vehicle.heightM },
            clearanceBufferM = { 0.15 },
        )
        assertTrue(
            controller.createRoute(
                CreateRouteInput(
                    name = "Run",
                    dateChoice = RouteDateChoice.TODAY,
                    customDate = null,
                    start = verified("Depot", -27.42, 153.10),
                    end = verified("Yard", -27.50, 153.20),
                ),
            ),
        )
        val points = listOf(
            LatLngPoint(-27.42, 153.10),
            LatLngPoint(-27.50, 153.20),
        )
        val preview = RoutePath(id = "same", points = points, source = RoutePath.SOURCE_STUB)
        val key = polylineSession.previewCacheKey(
            route = controller.route,
            vehicle = vehicle,
            bufferM = 0.15,
            bridgePassage = false,
            valhallaLive = false,
        )
        polylineSession.rememberPreview(key, preview)
        // Seed display points as if home polyline already showed this geometry.
        controller.navigate(vehicle = vehicle, selection = NavigationAppSelection.InAppTruckie)
        val revAfterFirst = controller.polylineRevision
        val second = controller.navigate(
            vehicle = vehicle,
            selection = NavigationAppSelection.InAppTruckie,
        )
        assertTrue(second is RouteNavigateSession.Result.Ready)
        assertEquals(points, (second as RouteNavigateSession.Result.Ready).path.points)
        assertEquals(
            "Identical reused geometry must not bump polylineRevision",
            revAfterFirst,
            controller.polylineRevision,
        )
    }

    @Test
    fun withoutCacheNavigateStillComposesViaPathRouter() = runBlocking {
        val recording = RecordingPathRouter(StubPathRouter())
        val controller = MapHomeController(
            routeSession = ActiveTourSession(),
            navigateSession = RouteNavigateSession(
                composerProvider = { MultiStopTourComposer(pathRouter = recording) },
            ),
            polylineSession = MapRoutePolylineSession(),
            flags = flagsReuseOn(),
            bridgeLoader = { emptyList() },
            activeVehicleHeightM = { vehicle.heightM },
            clearanceBufferM = { 0.15 },
        )
        assertTrue(
            controller.createRoute(
                CreateRouteInput(
                    name = "Run",
                    dateChoice = RouteDateChoice.TODAY,
                    customDate = null,
                    start = verified("Depot", -27.42, 153.10),
                    end = verified("Yard", -27.50, 153.20),
                ),
            ),
        )
        val result = controller.navigate(
            vehicle = vehicle,
            selection = NavigationAppSelection.InAppTruckie,
        )
        assertTrue(result is RouteNavigateSession.Result.Ready)
        assertTrue(recording.calls >= 1)
        assertTrue((result as RouteNavigateSession.Result.Ready).path.points.size >= 2)
    }

    private class RecordingPathRouter(
        private val delegate: PathRouter,
    ) : PathRouter {
        var calls: Int = 0
            private set

        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<RoutingBridgeConstraint>,
        ): PathResult {
            calls++
            return delegate.path(start, end, preferences, customModel, avoidUnderBridges)
        }
    }
}
