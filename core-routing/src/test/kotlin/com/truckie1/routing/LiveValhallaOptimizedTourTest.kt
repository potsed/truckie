package com.truckie1.routing

import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/valhalla_optimized_route.feature —
 * LiveValhallaPathRouter /optimized_route (ATNA-124).
 */
class LiveValhallaOptimizedTourTest {

    @Test
    fun postsOptimizedRouteWithTruckCostingAndParsesReorder() = runBlocking {
        val shapeNear = encodePolyline6(
            listOf(
                LatLngPoint(-27.42, 153.10),
                LatLngPoint(-27.425, 153.105),
                LatLngPoint(-27.43, 153.11),
            ),
        )
        val shapeFar = encodePolyline6(
            listOf(
                LatLngPoint(-27.43, 153.11),
                LatLngPoint(-27.44, 153.115),
                LatLngPoint(-27.45, 153.12),
            ),
        )
        val shapeHome = encodePolyline6(
            listOf(
                LatLngPoint(-27.45, 153.12),
                LatLngPoint(-27.435, 153.11),
                LatLngPoint(-27.42, 153.10),
            ),
        )
        var capturedUrl = ""
        var capturedBody = ""
        val json = """
            {
              "trip": {
                "locations": [
                  {"lat": -27.42, "lon": 153.10, "original_index": 0},
                  {"lat": -27.43, "lon": 153.11, "original_index": 2},
                  {"lat": -27.45, "lon": 153.12, "original_index": 1},
                  {"lat": -27.42, "lon": 153.10, "original_index": 3}
                ],
                "legs": [
                  {"summary": {"time": 100.0}, "shape": "$shapeNear"},
                  {"summary": {"time": 200.0}, "shape": "$shapeFar"},
                  {"summary": {"time": 150.0}, "shape": "$shapeHome"}
                ],
                "summary": {"time": 450.0, "length": 12.0}
              }
            }
        """.trimIndent()
        val router = LiveValhallaPathRouter(
            baseUrl = "https://valhalla1.openstreetmap.de",
            httpClient = { url, body, _ ->
                capturedUrl = url
                capturedBody = body
                json
            },
        )
        val locations = listOf(
            RouteEndpoint("start", -27.42, 153.10),
            RouteEndpoint("far", -27.45, 153.12),
            RouteEndpoint("near", -27.43, 153.11),
            RouteEndpoint("end", -27.42, 153.10),
        )
        when (
            val result = router.optimizedTour(
                locations = locations,
                preferences = TruckRoutingPreferences.DEFAULT,
                customModel = TruckRoutingModel.default(),
            )
        ) {
            is OptimizedTourResult.Ok -> {
                assertEquals(
                    "https://valhalla1.openstreetmap.de/optimized_route",
                    capturedUrl,
                )
                assertTrue(capturedBody.contains("\"costing\": \"truck\""))
                assertTrue(capturedBody.contains("\"height\""))
                assertEquals(4, capturedBody.split("\"lat\"").size - 1)
                assertEquals(listOf(0, 2, 1, 3), result.orderedOriginalIndices)
                assertEquals(RoutePath.SOURCE_VALHALLA, result.path.source)
                assertTrue(result.path.followsRoadNetwork)
                assertTrue(result.path.points.size >= 2)
                assertEquals(450L, result.path.durationSeconds)
            }
            is OptimizedTourResult.Blocked -> error(result.reason)
        }
    }

    @Test
    fun optimizedRequestIncludesExcludePolygonsForAvoidBridges() = runBlocking {
        val shape = encodePolyline6(
            listOf(
                LatLngPoint(-27.42, 153.10),
                LatLngPoint(-27.43, 153.11),
                LatLngPoint(-27.45, 153.12),
                LatLngPoint(-27.42, 153.10),
            ),
        )
        var capturedBody = ""
        val json = """
            {
              "trip": {
                "locations": [
                  {"lat": -27.42, "lon": 153.10, "original_index": 0},
                  {"lat": -27.43, "lon": 153.11, "original_index": 1},
                  {"lat": -27.45, "lon": 153.12, "original_index": 2},
                  {"lat": -27.42, "lon": 153.10, "original_index": 3}
                ],
                "legs": [
                  {"summary": {"time": 100.0}, "shape": "$shape"},
                  {"summary": {"time": 100.0}, "shape": "$shape"},
                  {"summary": {"time": 100.0}, "shape": "$shape"}
                ],
                "summary": {"time": 300.0, "length": 8.0}
              }
            }
        """.trimIndent()
        val underLow = RoutingBridgeConstraint(
            id = "low-under",
            latitude = -27.425,
            longitude = 153.105,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.UNDER,
        )
        val router = LiveValhallaPathRouter(
            baseUrl = "https://valhalla1.openstreetmap.de",
            httpClient = { _, body, _ ->
                capturedBody = body
                json
            },
        )
        val result = router.optimizedTour(
            locations = listOf(
                RouteEndpoint("a", -27.42, 153.10),
                RouteEndpoint("b", -27.43, 153.11),
                RouteEndpoint("c", -27.45, 153.12),
                RouteEndpoint("d", -27.42, 153.10),
            ),
            avoidUnderBridges = listOf(underLow),
        )
        assertTrue(result is OptimizedTourResult.Ok)
        assertTrue(capturedBody.contains("\"exclude_polygons\""))
        assertTrue(capturedBody.contains("153.105"))
        assertTrue(capturedBody.contains("-27.425"))
        assertTrue(capturedBody.contains("\"costing\": \"truck\""))
        assertTrue(capturedBody.contains("\"height\""))
    }

    @Test
    fun blocksWhenFewerThanFourLocations() = runBlocking {
        val router = LiveValhallaPathRouter(
            baseUrl = "https://vh.example",
            httpClient = { _, _, _ -> error("should not call HTTP") },
        )
        val result = router.optimizedTour(
            locations = listOf(
                RouteEndpoint("a", -27.42, 153.10),
                RouteEndpoint("b", -27.43, 153.11),
                RouteEndpoint("c", -27.42, 153.10),
            ),
        )
        assertTrue(result is OptimizedTourResult.Blocked)
    }

    @Test
    fun blocksWhenTripMissing() = runBlocking {
        val router = LiveValhallaPathRouter(
            baseUrl = "https://vh.example",
            httpClient = { _, _, _ -> """{"error":"No path found","error_code":442}""" },
        )
        val result = router.optimizedTour(
            locations = listOf(
                RouteEndpoint("a", -27.42, 153.10),
                RouteEndpoint("b", -27.43, 153.11),
                RouteEndpoint("c", -27.44, 153.12),
                RouteEndpoint("d", -27.42, 153.10),
            ),
        )
        assertTrue(result is OptimizedTourResult.Blocked)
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
