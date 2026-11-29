package com.truckie1.routing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/valhalla_optimized_route.feature —
 * exclude_polygons must fit Valhalla circumference budget (ATNA-127).
 */
class ValhallaExcludePolygonsTest {

    @Test
    fun maxPolygonsFitUnderCircumferenceBudget() {
        assertEquals(10_000.0, ValhallaExcludePolygons.MAX_TOTAL_CIRCUMFERENCE_M, 0.0)
        assertEquals(640.0, ValhallaExcludePolygons.POLYGON_CIRCUMFERENCE_M, 0.0)
        assertEquals(15, ValhallaExcludePolygons.MAX_POLYGONS)
        assertTrue(
            ValhallaExcludePolygons.totalCircumferenceM(ValhallaExcludePolygons.MAX_POLYGONS) <=
                ValhallaExcludePolygons.MAX_TOTAL_CIRCUMFERENCE_M,
        )
        assertTrue(
            ValhallaExcludePolygons.totalCircumferenceM(52) >
                ValhallaExcludePolygons.MAX_TOTAL_CIRCUMFERENCE_M,
        )
    }

    @Test
    fun forTourPrefersNearestCorridorBridgesAndSkipsStopAccess() {
        val tour = listOf(
            LatLngPoint(-27.42, 153.10),
            LatLngPoint(-27.45, 153.13),
            LatLngPoint(-27.44, 153.17),
        )
        val atStop = RoutingBridgeConstraint(
            id = "at-stop",
            latitude = -27.44,
            longitude = 153.17,
            clearanceHeightM = 1.9,
            passage = BridgePassageRelation.UNDER,
        )
        val near = RoutingBridgeConstraint(
            id = "near",
            latitude = -27.46,
            longitude = 153.14,
            clearanceHeightM = 2.0,
            passage = BridgePassageRelation.UNDER,
        )
        val far = RoutingBridgeConstraint(
            id = "far",
            latitude = -28.50,
            longitude = 153.50,
            clearanceHeightM = 2.0,
            passage = BridgePassageRelation.UNDER,
        )
        val mid = RoutingBridgeConstraint(
            id = "mid",
            latitude = -27.48,
            longitude = 153.12,
            clearanceHeightM = 2.5,
            passage = BridgePassageRelation.UNDER,
        )
        val picked = ValhallaExcludePolygons.forTour(
            uncleared = listOf(far, atStop, mid, near),
            tourPoints = tour,
            maxPolygons = 2,
        )
        assertEquals(listOf("near", "mid"), picked.map { it.id })
        assertFalse(picked.any { it.id == "at-stop" })
        assertFalse(picked.any { it.id == "far" })
    }

    @Test
    fun forTourCapsAtMaxPolygons() {
        val tour = listOf(LatLngPoint(-27.42, 153.10), LatLngPoint(-27.50, 153.15))
        val many = (0 until 40).map { i ->
            RoutingBridgeConstraint(
                id = "b$i",
                latitude = -27.42 - i * 0.001,
                longitude = 153.10 + i * 0.001,
                clearanceHeightM = 2.0,
                passage = BridgePassageRelation.UNDER,
            )
        }
        val picked = ValhallaExcludePolygons.forTour(
            uncleared = many,
            tourPoints = tour,
        )
        assertTrue(picked.size <= ValhallaExcludePolygons.MAX_POLYGONS)
        assertTrue(
            ValhallaExcludePolygons.totalCircumferenceM(picked.size) <=
                ValhallaExcludePolygons.MAX_TOTAL_CIRCUMFERENCE_M,
        )
    }
}
