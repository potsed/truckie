package com.truckie1.routing

import com.truckie1.profiles.Vehicle
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.TripStop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/valhalla_optimized_route.feature —
 * MultiStopTourComposer prefers native /optimized_route (ATNA-124).
 */
class ValhallaOptimizedTourComposerTest {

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

    private val start = TripStop(
        id = "start",
        addressLabel = "Start",
        latitude = -27.42,
        longitude = 153.10,
    )
    private val far = TripStop(
        id = "far",
        addressLabel = "Far",
        latitude = -27.70,
        longitude = 153.25,
    )
    private val near = TripStop(
        id = "near",
        addressLabel = "Near",
        latitude = -27.43,
        longitude = 153.11,
    )
    private val mid = TripStop(
        id = "mid",
        addressLabel = "Mid",
        latitude = -27.50,
        longitude = 153.15,
    )
    private val end = TripStop(
        id = "end",
        addressLabel = "End",
        latitude = -27.42,
        longitude = 153.10,
    )

    @Test
    fun usesSingleOptimizedCallAndReordersIntermediates() = runBlocking {
        var optimizedCalls = 0
        var routeCalls = 0
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                optimizedCalls++
                // Input: start, far, near, mid, end → reorder middle to near, mid, far
                assertEquals(5, locations.size)
                val path = RoutePath(
                    id = "opt",
                    points = listOf(
                        LatLngPoint(-27.42, 153.10),
                        LatLngPoint(-27.43, 153.11),
                        LatLngPoint(-27.50, 153.15),
                        LatLngPoint(-27.70, 153.25),
                        LatLngPoint(-27.42, 153.10),
                    ),
                    durationSeconds = 900L,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                    customModelSnippet = "truck",
                )
                return OptimizedTourResult.Ok(
                    orderedOriginalIndices = listOf(0, 2, 3, 1, 4),
                    path = path,
                )
            }
        }
        val countingRouter = object : PathRouter {
            override suspend fun path(
                start: RouteEndpoint,
                end: RouteEndpoint,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): PathResult {
                routeCalls++
                return StubPathRouter().path(start, end, preferences, customModel, avoidUnderBridges)
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = countingRouter,
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, near, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        val ok = result as OptimizeResult.Ok
        assertEquals(listOf("start", "near", "mid", "far", "end"), ok.orderedStops.map { it.id })
        assertEquals(1, optimizedCalls)
        assertEquals(0, routeCalls)
        val path = requireNotNull(ok.path)
        assertTrue(path.followsRoadNetwork)
        assertEquals(900L, path.durationSeconds)
    }

    @Test
    fun fallsBackToPathRouterTourWhenOptimizedBlocked() = runBlocking {
        var optimizedCalls = 0
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                optimizedCalls++
                return OptimizedTourResult.Blocked("optimized unavailable")
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(),
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, near, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        assertEquals(1, optimizedCalls)
        val ok = result as OptimizeResult.Ok
        assertEquals("start", ok.orderedStops.first().id)
        assertEquals("end", ok.orderedStops.last().id)
    }

    @Test
    fun skipsOptimizedWhenFlagOff() = runBlocking {
        var optimizedCalls = 0
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                optimizedCalls++
                error("must not call")
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(),
            geographicTourOrder = true,
            valhallaOptimized = false,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, near, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        assertEquals(0, optimizedCalls)
    }
}
