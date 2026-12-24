package com.truckie1.app.ui

import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.ClearanceBuffer
import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Gherkin: features/allow_some_toll_list.feature — detour distance from pack
 * endpoints and fake Valhalla routes. Tiny fixture only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AllowSomeTollDetourPolicyTest {

    private fun fixturePack(): TollRoadPack {
        val json = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"),
        ) { "tiny toll fixture missing" }.bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

    private fun hcvVehicle() = com.truckie1.profiles.Vehicle(
        rego = "ABC123",
        nickname = "Rigid HCV",
        vehicleType = "Rigid",
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = 12.0,
        gcmT = 18.0,
        axleCount = 2,
    )

    @Test
    fun openCentrelineUsesFirstAndLastPathVertices() {
        val pack = fixturePack()
        val road = pack.roads.single { it.id == "fix-path" }
        val point = road.tollPoints.single { it.id == "path-corridor" }
        val endpoints = AllowSomeTollDetourPolicy.endpoints(road, point)
        assertNotNull(endpoints)
        assertEquals(-27.4700, endpoints!!.leave.latitude, 0.0)
        assertEquals(153.0000, endpoints.leave.longitude, 0.0)
        assertEquals(-27.4720, endpoints.rejoin.latitude, 0.0)
        assertEquals(153.0020, endpoints.rejoin.longitude, 0.0)
        assertEquals(3, endpoints.corridor.size)
    }

    @Test
    fun twoLinkedGantriesAreTheTwoPoints() {
        val pack = fixturePack()
        val road = pack.roads.single { it.id == "fix-gateway" }
        val point = road.tollPoints.single { it.id == "kuraby-compton-road" }
        val endpoints = AllowSomeTollDetourPolicy.endpoints(road, point)
        assertNotNull(endpoints)
        assertEquals(-27.6086368, endpoints!!.leave.latitude, 0.0)
        assertEquals(-27.6156908, endpoints.rejoin.latitude, 0.0)
        assertTrue(endpoints.corridor.isEmpty())
    }

    @Test
    fun singleGantryClosedOutlineAndCentroidHaveNoTwoPoints() {
        val pack = fixturePack()
        val gateway = pack.roads.single { it.id == "fix-gateway" }
        assertNull(
            AllowSomeTollDetourPolicy.endpoints(
                gateway,
                gateway.tollPoints.single { it.id == "murarrie" },
            ),
        )
        val pathRoad = pack.roads.single { it.id == "fix-path" }
        assertNull(
            AllowSomeTollDetourPolicy.endpoints(
                pathRoad,
                pathRoad.tollPoints.single { it.id == "closed-outline" },
            ),
        )
        val tunnel = pack.roads.single { it.id == "fix-tunnel" }
        assertNull(
            AllowSomeTollDetourPolicy.endpoints(
                tunnel,
                tunnel.tollPoints.single { it.id == "tunnel" },
            ),
        )
    }

    @Test
    fun extraDistanceIsAvoidRouteMinusOnTollRoute() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val path = pack.roads.single { it.id == "fix-path" }
        val endpoints = AllowSomeTollDetourPolicy.endpoints(
            path,
            path.tollPoints.single { it.id == "path-corridor" },
        )!!
        val onTollKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.ON_TOLL_PATH)
        val aroundKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.AROUND_PATH)
        val extraKm = aroundKm - onTollKm
        val centrelineKm = BridgeMarkersVisibility.distanceKm(-27.4700, 153.0000, -27.4710, 153.0010) +
            BridgeMarkersVisibility.distanceKm(-27.4710, 153.0010, -27.4720, 153.0020)
        assertEquals(
            String.format(Locale.US, "%.1f km", extraKm),
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
        assertTrue(extraKm != centrelineKm)
        assertEquals(endpoints.leave.latitude, FixtureTollDetourRouter.ON_TOLL_PATH.first().latitude, 0.0)
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            labels[AllowSomeTollDetourPolicy.rowKey("fix-gateway", "murarrie")],
        )
    }

    @Test
    fun stubBlockedOrMissingVehicleStayUnavailable() = runBlocking {
        val pack = fixturePack()
        val stubLabels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = StubPathRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            stubLabels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )

        val blockedLabels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = BlockedPathRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            blockedLabels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )

        val noVehicle = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = null,
            pathRouter = FixtureTollDetourRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            noVehicle[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun routeThatDoesNotTravelOrLeaveTheCorridorStaysUnavailable() = runBlocking {
        val pack = fixturePack()
        val missedToll = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(onTollFollowsCorridor = false),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            missedToll[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )

        val stayedOnToll = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(avoidLeavesCorridor = false),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            stayedOnToll[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun avoidRouteThatIsNotLongerThanTheOnTollRouteStaysUnavailable() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(onTollFollowsCorridor = true, avoidLeavesCorridor = true, onTollWinds = true),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val onTollKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.WINDING_ON_TOLL_PATH)
        val aroundKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.AROUND_PATH)
        assertTrue(aroundKm < onTollKm)
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun corridorMatchUsesRouteSegmentsWhenVerticesSkipTheMidpoint() {
        val corridor = listOf(
            TollPathPoint(-27.4700, 153.0000),
            TollPathPoint(-27.4710, 153.0010),
            TollPathPoint(-27.4720, 153.0020),
        )
        val sparseOnToll = listOf(
            LatLngPoint(-27.4700, 153.0000),
            LatLngPoint(-27.4720, 153.0020),
        )
        assertTrue(AllowSomeTollDetourPolicy.travelsCorridor(sparseOnToll, corridor))
        assertTrue(
            AllowSomeTollDetourPolicy.leavesCorridor(
                FixtureTollDetourRouter.AROUND_PATH,
                corridor,
            ),
        )
    }

    @Test
    fun prefersTheTravelOrderWhoseOnTollRouteFollowsMoreOfTheCorridor() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = CoveragePreferringTollDetourRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val reverseExtra = AllowSomeTollDetourPolicy.routeKm(CoveragePreferringTollDetourRouter.REVERSE_AROUND) -
            AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.ON_TOLL_PATH)
        val forwardExtra = AllowSomeTollDetourPolicy.routeKm(CoveragePreferringTollDetourRouter.FORWARD_AROUND) -
            AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.WINDING_ON_TOLL_PATH)
        assertTrue(forwardExtra > 0.0)
        assertTrue(reverseExtra > 0.0)
        assertTrue(
            AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.ON_TOLL_PATH) <
                AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.WINDING_ON_TOLL_PATH),
        )
        assertEquals(
            String.format(Locale.US, "%.1f km", reverseExtra),
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun reversePackOrderStillShowsDetourWhenForwardRouteMissesTheCorridor() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = DirectionalTollDetourRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val onTollKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.ON_TOLL_PATH)
        val aroundKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.AROUND_PATH)
        assertEquals(
            String.format(Locale.US, "%.1f km", aroundKm - onTollKm),
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun avoidRouteThatStaysOnTheTollLeavesWhenValhallaExcludesTheCorridor() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(avoidLeavesCorridor = false, leaveWhenCorridorExcluded = true),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val onTollKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.ON_TOLL_PATH)
        val aroundKm = AllowSomeTollDetourPolicy.routeKm(FixtureTollDetourRouter.AROUND_PATH)
        assertEquals(
            String.format(Locale.US, "%.1f km", aroundKm - onTollKm),
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun corridorThatValhallaCannotLeaveStaysUnavailable() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = FixtureTollDetourRouter(avoidLeavesCorridor = false, leaveWhenCorridorExcluded = false),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            labels[AllowSomeTollDetourPolicy.rowKey("fix-path", "path-corridor")],
        )
    }

    @Test
    fun gantryPairShowsDetourWhenTheReverseOrderRoutesDiffer() = runBlocking {
        val pack = fixturePack()
        val labels = AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = hcvVehicle(),
            pathRouter = ReverseGantryDetourRouter(),
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        val extraKm = AllowSomeTollDetourPolicy.routeKm(ReverseGantryDetourRouter.AROUND_PATH) -
            AllowSomeTollDetourPolicy.routeKm(ReverseGantryDetourRouter.ON_TOLL_PATH)
        assertTrue(extraKm > 0.0)
        assertEquals(
            String.format(Locale.US, "%.1f km", extraKm),
            labels[AllowSomeTollDetourPolicy.rowKey("fix-gateway", "kuraby-compton-road")],
        )
    }

    @Test
    fun selectedVehicleModelIsSentOnBothRoutes() = runBlocking {
        val router = FixtureTollDetourRouter()
        AllowSomeTollDetourResolver.distanceLabels(
            pack = fixturePack(),
            vehicle = hcvVehicle(),
            pathRouter = router,
            clearanceBufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertTrue(router.models.isNotEmpty())
        router.models.forEach { model ->
            assertEquals(3.5 + ClearanceBuffer.DEFAULT_M, model.requiredClearanceHeightM, 0.0)
            assertEquals(2.5, model.vehicleWidthM, 0.0)
            assertEquals(8.0, model.vehicleLengthM, 0.0)
            assertEquals(5.0, model.requiredMassT, 0.0)
        }
        assertTrue(router.tollModes.contains(TollPreference.ALLOW_ALL))
        assertTrue(router.tollModes.contains(TollPreference.AVOID_ALL))
    }

    /**
     * Fake Valhalla: on-toll follows the fixture centreline; avoid-toll leaves it
     * via a fixed offset. Never calls a live host.
     */
    private class FixtureTollDetourRouter(
        private val onTollFollowsCorridor: Boolean = true,
        private val avoidLeavesCorridor: Boolean = true,
        private val onTollWinds: Boolean = false,
        private val leaveWhenCorridorExcluded: Boolean = false,
    ) : PathRouter {
        val models = mutableListOf<TruckRoutingModel>()
        val tollModes = mutableListOf<TollPreference>()

        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
        ): PathResult {
            customModel?.let { models += it }
            tollModes += preferences.tollPreference
            val excluded = avoidUnderBridges.isNotEmpty()
            val points = when {
                preferences.tollPreference == TollPreference.AVOID_ALL &&
                    (avoidLeavesCorridor || (leaveWhenCorridorExcluded && excluded)) ->
                    AROUND_PATH

                preferences.tollPreference == TollPreference.AVOID_ALL ->
                    ON_TOLL_PATH

                onTollFollowsCorridor && onTollWinds -> WINDING_ON_TOLL_PATH

                onTollFollowsCorridor -> ON_TOLL_PATH

                else -> AROUND_PATH
            }
            return PathResult.Ok(
                RoutePath(
                    id = "fixture-${preferences.tollPreference}",
                    points = points,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                ),
            )
        }

        companion object {
            val ON_TOLL_PATH: List<LatLngPoint> = listOf(
                LatLngPoint(-27.4700, 153.0000),
                LatLngPoint(-27.4710, 153.0010),
                LatLngPoint(-27.4720, 153.0020),
            )
            val AROUND_PATH: List<LatLngPoint> = listOf(
                LatLngPoint(-27.4700, 153.0000),
                LatLngPoint(-27.4710, 153.0200),
                LatLngPoint(-27.4720, 153.0020),
            )
            val WINDING_ON_TOLL_PATH: List<LatLngPoint> = listOf(
                LatLngPoint(-27.4700, 153.0000),
                LatLngPoint(-27.4705, 152.9800),
                LatLngPoint(-27.4710, 153.0010),
                LatLngPoint(-27.4715, 153.0220),
                LatLngPoint(-27.4720, 153.0020),
            )
        }
    }

    /**
     * Forward on-toll clips the corridor midpoint on a longer path; reverse
     * follows the pack centreline. Prefer the reverse extra.
     */
    private class CoveragePreferringTollDetourRouter : PathRouter {
        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
        ): PathResult {
            val reverse = start.latitude == -27.4720 && start.longitude == 153.0020
            val points = when {
                reverse && preferences.tollPreference == TollPreference.AVOID_ALL -> REVERSE_AROUND
                reverse -> FixtureTollDetourRouter.ON_TOLL_PATH.reversed()
                preferences.tollPreference == TollPreference.AVOID_ALL -> FORWARD_AROUND
                else -> FixtureTollDetourRouter.WINDING_ON_TOLL_PATH
            }
            return PathResult.Ok(
                RoutePath(
                    id = "coverage-${preferences.tollPreference}",
                    points = points,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                ),
            )
        }

        companion object {
            val REVERSE_AROUND: List<LatLngPoint> =
                FixtureTollDetourRouter.AROUND_PATH.reversed()
            val FORWARD_AROUND: List<LatLngPoint> = listOf(
                LatLngPoint(-27.4700, 153.0000),
                LatLngPoint(-27.4710, 153.0800),
                LatLngPoint(-27.4720, 153.0020),
            )
        }
    }

    /**
     * Forward pack order misses the corridor; reverse order travels it and the
     * avoid-toll route leaves.
     */
    private class DirectionalTollDetourRouter : PathRouter {
        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
        ): PathResult {
            val reverse = start.latitude == -27.4720 && start.longitude == 153.0020
            val points = when {
                !reverse -> FixtureTollDetourRouter.AROUND_PATH

                preferences.tollPreference == TollPreference.AVOID_ALL ->
                    FixtureTollDetourRouter.AROUND_PATH.reversed()

                else -> FixtureTollDetourRouter.ON_TOLL_PATH.reversed()
            }
            return PathResult.Ok(
                RoutePath(
                    id = "directional-${preferences.tollPreference}",
                    points = points,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                ),
            )
        }
    }

    /**
     * Forward gantry order returns the same loop both ways; reverse order has a
     * longer avoid-toll route. Never calls a live host.
     */
    private class ReverseGantryDetourRouter : PathRouter {
        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
        ): PathResult {
            val reverse = start.latitude == COMPTON.latitude
            val points = when {
                !reverse -> ON_TOLL_PATH
                preferences.tollPreference == TollPreference.AVOID_ALL -> AROUND_PATH
                else -> ON_TOLL_PATH
            }
            return PathResult.Ok(
                RoutePath(
                    id = "gantry-${preferences.tollPreference}",
                    points = points,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                ),
            )
        }

        companion object {
            private val COMPTON = LatLngPoint(-27.6156908, 153.0785171)
            val ON_TOLL_PATH: List<LatLngPoint> = listOf(
                LatLngPoint(-27.6156908, 153.0785171),
                LatLngPoint(-27.6086368, 153.082044),
            )
            val AROUND_PATH: List<LatLngPoint> = listOf(
                LatLngPoint(-27.6156908, 153.0785171),
                LatLngPoint(-27.6120000, 153.0900000),
                LatLngPoint(-27.6086368, 153.082044),
            )
        }
    }

    private class BlockedPathRouter : PathRouter {
        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<com.truckie1.routing.RoutingBridgeConstraint>,
        ): PathResult = PathResult.Blocked(reason = "fixture blocked")
    }
}
