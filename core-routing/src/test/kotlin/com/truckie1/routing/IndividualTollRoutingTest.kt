package com.truckie1.routing

import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/individual_toll_selection.feature */
class IndividualTollRoutingTest {
    private val requests = mutableListOf<String>()
    private val resolved = mutableListOf<Set<String>>()
    private var fail = false
    private val shape = encodePolyline6(listOf(LatLngPoint(-27.4, 153.0), LatLngPoint(-27.5, 153.1)))
    private val locations = listOf(
        RouteEndpoint("a", -27.4, 153.0),
        RouteEndpoint("b", -27.42, 153.02),
        RouteEndpoint("c", -27.45, 153.05),
        RouteEndpoint("d", -27.5, 153.1),
    )
    private val bridge = RoutingBridgeConstraint(
        id = "bridge",
        latitude = -27.41,
        longitude = 153.01,
        clearanceHeightM = 2.0,
        passage = BridgePassageRelation.UNDER,
    )
    private val router = LiveValhallaPathRouter(
        baseUrl = "https://vh.example",
        httpClient = { _, body, _ ->
            requests += body
            if (fail) {
                """{"error":"No path found","error_code":442}"""
            } else {
                """
                {"trip":{"locations":[
                  {"original_index":0},{"original_index":1},{"original_index":2},{"original_index":3}
                ],"legs":[{"shape":"$shape"}],"summary":{"time":100.0}}}
                """.trimIndent()
            }
        },
        tollRoadExclusionSource = TollRoadExclusionSource { ids ->
            resolved += ids
            ids.map { id ->
                TollRoadExclusion(
                    roadId = id,
                    roadName = id,
                    locations = listOf(LatLngPoint(-27.45, 153.104)),
                )
            }
        },
    )

    private fun prefs(mode: TollPreference = TollPreference.ALLOW_SOME) = TruckRoutingPreferences.DEFAULT.copy(
        tollPreference = mode,
        disallowedTollRoadIds = setOf("gateway"),
    )

    @Test
    fun routeExcludesDisallowedRoadsAndRetainsBridgeExclusions() = runBlocking {
        val result = router.path(locations[0], locations[3], prefs(), avoidUnderBridges = listOf(bridge))

        assertTrue(result is PathResult.Ok)
        val body = requests.single()
        assertTrue(body.contains(""""exclude_locations": [{"lat": -27.45, "lon": 153.104, "radius": 60}]"""))
        assertTrue(body.contains(""""exclude_polygons""""))
        assertTrue(body.contains("153.01"))
        assertEquals(listOf(setOf("gateway")), resolved)
        assertEquals(setOf("gateway"), (result as PathResult.Ok).path.preferences.disallowedTollRoadIds)
    }

    @Test
    fun optimizedRouteExcludesDisallowedRoadsFromCustomModel() = runBlocking {
        val result = router.optimizedTour(
            locations = locations,
            customModel = TruckRoutingModel.default(preferences = prefs()),
            avoidUnderBridges = listOf(bridge),
        )

        assertTrue(result is OptimizedTourResult.Ok)
        assertTrue(requests.single().contains(""""exclude_locations""""))
        assertTrue(requests.single().contains(""""exclude_polygons""""))
    }

    @Test
    fun otherModesAndEmptySelectionsDoNotExcludeIndividualRoads() = runBlocking {
        for (mode in listOf(TollPreference.AVOID_ALL, TollPreference.ALLOW_ALL)) {
            router.path(locations[0], locations[3], prefs(mode))
        }
        router.path(
            locations[0],
            locations[3],
            TruckRoutingPreferences.DEFAULT.copy(tollPreference = TollPreference.ALLOW_SOME),
        )

        assertEquals(3, requests.size)
        requests.forEach { assertFalse(it.contains("exclude_locations")) }
        assertTrue(resolved.isEmpty())
    }

    @Test
    fun blockedRouteIsNotRetriedWithoutTollExclusions() = runBlocking {
        fail = true
        val result = router.path(locations[0], locations[3], prefs())

        assertTrue(result is PathResult.Blocked)
        assertEquals(1, requests.size)
        assertTrue(requests.single().contains("exclude_locations"))
    }

    private fun encodePolyline6(points: List<LatLngPoint>): String {
        val factor = 1e6
        var prevLat = 0
        var prevLng = 0
        val sb = StringBuilder()
        for (p in points) {
            val lat = Math.round(p.latitude * factor).toInt()
            val lng = Math.round(p.longitude * factor).toInt()
            sb.append(encodeSigned(lat - prevLat))
            sb.append(encodeSigned(lng - prevLng))
            prevLat = lat
            prevLng = lng
        }
        return sb.toString()
    }

    private fun encodeSigned(value: Int): String {
        var v = if (value < 0) (value shl 1).inv() else (value shl 1)
        val out = StringBuilder()
        while (v >= 0x20) {
            out.append(((0x20 or (v and 0x1f)) + 63).toChar())
            v = v shr 5
        }
        out.append((v + 63).toChar())
        return out.toString()
    }
}
