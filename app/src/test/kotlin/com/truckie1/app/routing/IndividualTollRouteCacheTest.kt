package com.truckie1.app.routing

import com.truckie1.app.ui.MapRoutePolylineSession
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.RoutePath
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Gherkin: features/individual_toll_selection.feature */
class IndividualTollRouteCacheTest {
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

    private val start = RouteEndpoint("Depot", -27.42, 153.10)
    private val end = RouteEndpoint("Depot", -27.42, 153.10)
    private val stopNear = RouteStop(
        id = "near",
        addressLabel = "Near",
        latitude = -27.43,
        longitude = 153.11,
        kind = StopKind.PICKUP_LOAD,
        order = 0,
    )
    private val stopFar = RouteStop(
        id = "far",
        addressLabel = "Far",
        latitude = -27.70,
        longitude = 153.25,
        kind = StopKind.DROP_OFF_UNLOAD,
        order = 1,
    )
    private val current = LatLngPoint(-27.40, 153.08)

    private fun route(): Route = Route(
        id = "r1",
        name = "Airport run",
        dateEpochDay = 20_000L,
        status = RouteStatus.ACTIVE,
        start = start,
        end = end,
        stops = listOf(stopNear, stopFar),
    )

    private fun composer(ids: Set<String>) = MultiStopTourComposer(
        pathRouter = StubPathRouter(),
        tollPreference = TollPreference.ALLOW_SOME,
        preferences = TruckRoutingPreferences.DEFAULT.copy(
            tollPreference = TollPreference.ALLOW_SOME,
            disallowedTollRoadIds = ids,
        ),
    )

    @Test
    fun cachedRouteIsReusedOnlyWhenIndividualTollChoicesMatch() = runBlocking {
        val cached = RoutePath(
            id = "cached",
            points = listOf(LatLngPoint(-27.42, 153.10), LatLngPoint(-27.43, 153.11)),
            preferences = TruckRoutingPreferences.DEFAULT.copy(tollPreference = TollPreference.ALLOW_SOME),
        )
        val same = ActiveTourPath.compose(route(), vehicle, 0.3, composer(emptySet()), cached)
        assertSame(cached, (same as ActiveTourPath.Result.Ready).path)

        val changed = ActiveTourPath.compose(route(), vehicle, 0.3, composer(setOf("gateway")), cached)
        val changedPath = (changed as ActiveTourPath.Result.Ready).path
        assertNotEquals("cached", changedPath.id)
        assertEquals(setOf("gateway"), changedPath.preferences.disallowedTollRoadIds)

        val restored = ActiveTourPath.compose(route(), vehicle, 0.3, composer(emptySet()), changedPath)
        assertEquals(
            emptySet<String>(),
            (restored as ActiveTourPath.Result.Ready).path.preferences.disallowedTollRoadIds,
        )
    }

    @Test
    fun previewCacheKeyIncludesDisallowedRoads() {
        val session = MapRoutePolylineSession()
        val original = session.previewCacheKey(route(), vehicle, 0.3, true, true)
        val changed = session.previewCacheKey(
            route(),
            vehicle,
            0.3,
            true,
            true,
            disallowedTollRoadIds = setOf("gateway"),
        )
        assertNotEquals(original, changed)
    }
}
