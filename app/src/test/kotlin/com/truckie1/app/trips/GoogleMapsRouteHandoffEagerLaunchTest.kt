package com.truckie1.app.trips

import com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.ui.DemoDataset
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.RoutingBridgeConstraint
import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.system.measureTimeMillis

/**
 * Gherkin: features/google_maps_route_handoff.feature — eager Maps launch
 * must not wait on Valhalla / PathRouter tour recompute (ATNA-148).
 *
 * Demo mode dogfood: 7 intermediate stops ⇒ 8 serial `/route` legs against
 * FOSSGIS (15s connect / 60s read). Handoff only needs the route stop
 * sequence, so prepare + launch must stay off that critical path.
 */
class GoogleMapsRouteHandoffEagerLaunchTest {

    private val mapsSelection = NavigationAppSelection.External(
        packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
        label = "Google Maps",
    )

    private fun flagsOn(): LocalFeatureFlags = LocalFeatureFlags(
        mapOf(
            FlagKeys.NAVIGATE to true,
            FlagKeys.NAVIGATE_MULTI_STOP to true,
            FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to true,
        ),
    )

    @Test
    fun catalogLaunchesHandoffWithoutWaitingForInAppPath() {
        assertTrue(GoogleMapsRouteHandoffCatalog.launchesBeforeInAppPathReady)
        assertFalse(GoogleMapsRouteHandoffCatalog.replacesInAppRouting)
    }

    @Test
    fun prepareExternalHandoffUsesDemoStopSequenceWithoutPathRouter() {
        val route = DemoDataset.buildRoute()
        val handoff = RouteNavigateSession.prepareExternalHandoff(
            route = route,
            selection = mapsSelection,
        )
        assertNotNull(handoff)
        val ready = requireNotNull(handoff)
        assertEquals(DemoDataset.depot.latitude, ready.origin.latitude, 0.0)
        assertEquals(DemoDataset.depot.longitude, ready.origin.longitude, 0.0)
        assertEquals(DemoDataset.STOP_COUNT, ready.intermediateStops.size)
        assertEquals(DemoDataset.depot.latitude, ready.destination.latitude, 0.0)
        assertEquals(
            DemoDataset.stops.first().latitude,
            ready.intermediateStops.first().latitude,
            0.0,
        )
        assertEquals(
            DemoDataset.stops.last().latitude,
            ready.intermediateStops.last().latitude,
            0.0,
        )
    }

    @Test
    fun prepareExternalHandoffIsImmediateEvenWhenPathRouterIsSlow() {
        val route = DemoDataset.buildRoute()
        val slow = SlowPathRouter(delayMsPerLeg = 400L)
        val session = RouteNavigateSession(
            composerProvider = { MultiStopTourComposer(pathRouter = slow) },
        )

        val prepareMs = measureTimeMillis {
            val handoff = RouteNavigateSession.prepareExternalHandoff(
                route = route,
                selection = mapsSelection,
            )
            assertNotNull(handoff)
            assertEquals(0, slow.pathCalls)
        }
        assertTrue(
            "prepareExternalHandoff must not touch PathRouter (took ${prepareMs}ms)",
            prepareMs < 100L,
        )

        val composeMs = measureTimeMillis {
            runBlocking {
                session.start(
                    flags = flagsOn(),
                    route = route,
                    vehicle = DemoDataset.vehicle,
                    bufferM = 0.15,
                    selection = mapsSelection,
                )
            }
        }
        assertTrue(
            "slow PathRouter compose should take multiple delayed legs (took ${composeMs}ms)",
            composeMs >= 400L,
        )
        assertTrue(slow.pathCalls >= 2)
        assertTrue(
            "handoff must not wait on compose: prepare ${prepareMs}ms << compose ${composeMs}ms",
            prepareMs * 10 < composeMs,
        )
        // Measured timings (unit proxy for FOSSGIS serial /route latency):
        // prepareExternalHandoff stays near-instant; compose waits on every leg.
        println(
            "ATNA-148 timings: prepare_ms=$prepareMs compose_ms=$composeMs " +
                "path_calls=${slow.pathCalls} legs_proxy=${DemoDataset.STOP_COUNT + 1}",
        )
    }

    @Test
    fun prepareExternalHandoffSkipsInAppSelectionAndMissingEndpoints() {
        val route = DemoDataset.buildRoute()
        assertNull(
            RouteNavigateSession.prepareExternalHandoff(
                route = route,
                selection = NavigationAppSelection.InAppTruckie,
            ),
        )
        assertNull(
            RouteNavigateSession.prepareExternalHandoff(
                route = null,
                selection = mapsSelection,
            ),
        )
        assertNull(
            RouteNavigateSession.prepareExternalHandoff(
                route = route.copy(start = null, end = null, stops = emptyList()),
                selection = mapsSelection,
            ),
        )
    }

    /**
     * Simulates FOSSGIS latency: each PathRouter leg sleeps before returning
     * a trivial straight stub — mirrors serial Valhalla `/route` on Navigate
     * when MapRoutePolylineSession has no warm preview cache.
     */
    private class SlowPathRouter(
        private val delayMsPerLeg: Long,
    ) : PathRouter {
        @Volatile
        var pathCalls: Int = 0
            private set

        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<RoutingBridgeConstraint>,
        ): PathResult {
            pathCalls += 1
            delay(delayMsPerLeg)
            return PathResult.Ok(
                RoutePath(
                    id = "slow-${pathCalls}",
                    points = listOf(
                        LatLngPoint(start.latitude, start.longitude),
                        LatLngPoint(end.latitude, end.longitude),
                    ),
                    durationSeconds = 60L,
                    source = RoutePath.SOURCE_STUB,
                    preferences = preferences,
                ),
            )
        }
    }
}
