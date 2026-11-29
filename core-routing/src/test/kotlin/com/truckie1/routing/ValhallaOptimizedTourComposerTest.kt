package com.truckie1.routing

import com.truckie1.profiles.Vehicle
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.TripStop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun liveOptimizedBlockedDoesNotRunGeographicDual() = runBlocking {
        // ATNA-127 — live Valhalla Optimise must not dual with geographic N×/route.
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
                return OptimizedTourResult.Blocked("optimized unavailable")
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
        assertTrue(result is OptimizeResult.Blocked)
        assertEquals(1, optimizedCalls)
        assertEquals(0, routeCalls)
    }

    @Test
    fun geographicTourOnlyWhenNativeOptimizedClientAbsent() = runBlocking {
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(),
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = null,
        )
        val result = composer.optimize(
            stops = listOf(start, far, near, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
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

    @Test
    fun optimizedTourPassesOnlyUnclearedUnderBridgesAsAvoids() = runBlocking {
        val underLow = RoutingBridgeConstraint(
            id = "low-under",
            latitude = -27.425,
            longitude = 153.105,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.UNDER,
        )
        val underHigh = RoutingBridgeConstraint(
            id = "high-under",
            latitude = -27.48,
            longitude = 153.14,
            clearanceHeightM = 5.0,
            passage = BridgePassageRelation.UNDER,
        )
        val overDeck = RoutingBridgeConstraint(
            id = "over-deck",
            latitude = -27.476,
            longitude = 153.029,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.OVER,
        )
        var capturedAvoids: List<RoutingBridgeConstraint> = emptyList()
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                capturedAvoids = avoidUnderBridges
                return OptimizedTourResult.Ok(
                    orderedOriginalIndices = listOf(0, 1, 2, 3),
                    path = RoutePath(
                        id = "opt-safe",
                        points = listOf(
                            LatLngPoint(-27.42, 153.10),
                            LatLngPoint(-27.50, 153.15),
                            LatLngPoint(-27.70, 153.25),
                            LatLngPoint(-27.42, 153.10),
                        ),
                        durationSeconds = 800L,
                        source = RoutePath.SOURCE_VALHALLA,
                        preferences = preferences,
                    ),
                )
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(),
            bridges = listOf(underLow, underHigh, overDeck),
            bridgePassageEnabled = true,
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        assertEquals(listOf("low-under"), capturedAvoids.map { it.id })
    }

    @Test
    fun keepsValhallaOrderWhenOptimizedPathStillUnderUnclearedBridge() = runBlocking {
        // ATNA-127 — unsafe shape → PathBlockDetour recompose; order stays Valhalla's.
        val underLow = RoutingBridgeConstraint(
            id = "mid-under",
            latitude = -27.425,
            longitude = 153.105,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.UNDER,
        )
        var optimizedCalls = 0
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                optimizedCalls++
                // Input start, far, mid, end → Valhalla puts mid before far.
                return OptimizedTourResult.Ok(
                    orderedOriginalIndices = listOf(0, 2, 1, 3),
                    path = RoutePath(
                        id = "opt-unsafe",
                        points = listOf(
                            LatLngPoint(-27.42, 153.10),
                            LatLngPoint(-27.425, 153.105),
                            LatLngPoint(-27.70, 153.25),
                            LatLngPoint(-27.42, 153.10),
                        ),
                        durationSeconds = 700L,
                        source = RoutePath.SOURCE_VALHALLA,
                        preferences = preferences,
                    ),
                )
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(intermediatePoints = 8),
            bridges = listOf(underLow),
            bridgePassageEnabled = true,
            pathBlockDetourEnabled = true,
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertEquals(1, optimizedCalls)
        assertTrue(result is OptimizeResult.Ok)
        val ok = result as OptimizeResult.Ok
        assertEquals(listOf("start", "mid", "far", "end"), ok.orderedStops.map { it.id })
        val path = requireNotNull(ok.path)
        // PathRouter + PathBlockDetour must not keep the unsafe opt id.
        assertTrue(path.id != "opt-unsafe")
        assertTrue(path.points.size >= 2)
    }

    @Test
    fun optimizedAvoidsAreBudgetedNearTourNotFullPack() = runBlocking {
        // ATNA-127 — FOSSGIS error 167 when every uncleared pack bridge is sent.
        // Co-located with start waypoint — must not be excluded (stop access).
        val tourNear = RoutingBridgeConstraint(
            id = "tour-near",
            latitude = start.latitude!!,
            longitude = start.longitude!!,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.UNDER,
        )
        // Off intentional stops so STOP_ACCESS keeps it; still in corridor.
        val corridor = RoutingBridgeConstraint(
            id = "corridor",
            latitude = -27.455,
            longitude = 153.12,
            clearanceHeightM = 2.0,
            passage = BridgePassageRelation.UNDER,
        )
        val farAway = RoutingBridgeConstraint(
            id = "far-away",
            latitude = -28.90,
            longitude = 153.90,
            clearanceHeightM = 2.0,
            passage = BridgePassageRelation.UNDER,
        )
        val manyFar = (0 until 40).map { i ->
            RoutingBridgeConstraint(
                id = "pack-$i",
                latitude = -29.0 - i * 0.01,
                longitude = 154.0,
                clearanceHeightM = 2.0,
                passage = BridgePassageRelation.UNDER,
            )
        }
        var capturedAvoids: List<RoutingBridgeConstraint> = emptyList()
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                capturedAvoids = avoidUnderBridges
                return OptimizedTourResult.Ok(
                    orderedOriginalIndices = listOf(0, 2, 1, 3),
                    path = RoutePath(
                        id = "opt",
                        points = listOf(
                            LatLngPoint(-27.42, 153.10),
                            LatLngPoint(-27.50, 153.15),
                            LatLngPoint(-27.70, 153.25),
                            LatLngPoint(-27.42, 153.10),
                        ),
                        durationSeconds = 800L,
                        source = RoutePath.SOURCE_VALHALLA,
                        preferences = preferences,
                    ),
                )
            }
        }
        val composer = MultiStopTourComposer(
            pathRouter = StubPathRouter(),
            bridges = listOf(tourNear, corridor, farAway) + manyFar,
            bridgePassageEnabled = true,
            geographicTourOrder = true,
            valhallaOptimized = true,
            optimizedTourRouter = optimized,
        )
        val result = composer.optimize(
            stops = listOf(start, far, mid, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        assertTrue(capturedAvoids.size <= ValhallaExcludePolygons.MAX_POLYGONS)
        assertTrue(capturedAvoids.any { it.id == "corridor" })
        assertFalse(capturedAvoids.any { it.id == "far-away" })
        assertFalse(capturedAvoids.any { it.id.startsWith("pack-") })
        // tour-near sits on a waypoint — excluded from avoid list (stop access).
        assertFalse(capturedAvoids.any { it.id == "tour-near" })
        assertEquals(
            listOf("start", "mid", "far", "end"),
            (result as OptimizeResult.Ok).orderedStops.map { it.id },
        )
    }

    @Test
    fun demoLyttonHemmantSwapFromOriginalIndex() = runBlocking {
        // FOSSGIS demo tour: start, eagle, lytton, hemmant, … → hemmant before lytton.
        val eagle = TripStop("eagle", "Eagle Farm", -27.4305, 153.0912)
        val lytton = TripStop("lytton", "Lytton", -27.4168, 153.1542)
        val hemmant = TripStop("hemmant", "Hemmant", -27.4502, 153.1295)
        val wynnum = TripStop("wynnum", "Wynnum", -27.44395, 153.16905)
        var routeCalls = 0
        val optimized = object : OptimizedTourRouter {
            override suspend fun optimizedTour(
                locations: List<RouteEndpoint>,
                preferences: TruckRoutingPreferences,
                customModel: TruckRoutingModel?,
                avoidUnderBridges: List<RoutingBridgeConstraint>,
            ): OptimizedTourResult {
                assertEquals(6, locations.size)
                return OptimizedTourResult.Ok(
                    // Indices: 0 start, 1 eagle, 2 lytton, 3 hemmant, 4 wynnum, 5 end
                    orderedOriginalIndices = listOf(0, 1, 3, 2, 4, 5),
                    path = RoutePath(
                        id = "opt-demo",
                        points = listOf(
                            LatLngPoint(-27.42, 153.10),
                            LatLngPoint(-27.43, 153.09),
                            LatLngPoint(-27.45, 153.13),
                            LatLngPoint(-27.42, 153.15),
                            LatLngPoint(-27.44, 153.17),
                            LatLngPoint(-27.42, 153.10),
                        ),
                        durationSeconds = 1200L,
                        source = RoutePath.SOURCE_VALHALLA,
                        preferences = preferences,
                    ),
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
            stops = listOf(start, eagle, lytton, hemmant, wynnum, end),
            vehicle = vehicle,
            bufferM = 0.15,
            mode = OptimizeMode.FASTEST,
        )
        assertTrue(result is OptimizeResult.Ok)
        val ids = (result as OptimizeResult.Ok).orderedStops.map { it.id }
        assertEquals(listOf("start", "eagle", "hemmant", "lytton", "wynnum", "end"), ids)
        assertTrue(ids.indexOf("hemmant") < ids.indexOf("lytton"))
        assertEquals(0, routeCalls)
    }
}
