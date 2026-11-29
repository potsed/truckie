package com.truckie1.routing

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Valhalla `exclude_polygons` budget for dogfood hosts (ATNA-127).
 *
 * FOSSGIS / Valhalla rejects requests when the **sum of polygon circumferences**
 * exceeds [MAX_TOTAL_CIRCUMFERENCE_M] (error 167). Shipping every uncleared pack
 * bridge at a large half-side blows that budget and drops Optimise onto the
 * geographic dual path — zig-zag seed order in dogfood.
 *
 * Policy: budget assumes square half-side = [BridgePassagePolicy.NEAR_PATH_M]
 * (per-bridge rings may be tighter — ATNA-129 underpass-below-overpass).
 * Select uncleared under-bridges near the tour corridor (not on intentional
 * stops), nearest-first, until the circumference budget is full.
 */
object ValhallaExcludePolygons {
    /** Valhalla / FOSSGIS documented exclude_polygons circumference cap (metres). */
    const val MAX_TOTAL_CIRCUMFERENCE_M: Double = 10_000.0

    /** Half-side of each exclude square (matches LiveValhallaPathRouter rings). */
    const val HALF_SIDE_M: Double = BridgePassagePolicy.NEAR_PATH_M

    /** Approximate circumference of one exclude square (metres). */
    const val POLYGON_CIRCUMFERENCE_M: Double = 4.0 * (2.0 * HALF_SIDE_M)

    /** Max polygons that fit under the circumference budget. */
    val MAX_POLYGONS: Int =
        (MAX_TOTAL_CIRCUMFERENCE_M / POLYGON_CIRCUMFERENCE_M).toInt().coerceAtLeast(1)

    /**
     * How far a bridge may sit from the nearest tour waypoint and still be a
     * candidate avoid (metres). Wider than a single leg so SEQ tours cover
     * Motorway under-bridges along the run.
     */
    const val TOUR_CORRIDOR_M: Double = 15_000.0

    /**
     * Bridges within this of an intentional stop are **not** excluded — delivery
     * access (e.g. Wynnum / Colina St) must remain reachable.
     */
    const val STOP_ACCESS_CLEARANCE_M: Double =
        BridgePassagePolicy.ALLOWED_STOP_NEAR_M * 3.0

    /**
     * Select uncleared under-bridges for Valhalla exclude_polygons.
     *
     * @param uncleared already filtered by [BridgePassagePolicy.unclearedUnderBridges]
     * @param tourPoints start / stops / end with verified coords
     */
    fun forTour(
        uncleared: List<RoutingBridgeConstraint>,
        tourPoints: List<LatLngPoint>,
        maxPolygons: Int = MAX_POLYGONS,
        corridorM: Double = TOUR_CORRIDOR_M,
        stopAccessClearanceM: Double = STOP_ACCESS_CLEARANCE_M,
    ): List<RoutingBridgeConstraint> {
        if (uncleared.isEmpty() || tourPoints.isEmpty() || maxPolygons <= 0) {
            return emptyList()
        }
        val scored = uncleared.mapNotNull { bridge ->
            val nearestStopM = tourPoints.minOf { point ->
                haversineM(
                    bridge.latitude,
                    bridge.longitude,
                    point.latitude,
                    point.longitude,
                )
            }
            if (nearestStopM <= stopAccessClearanceM) return@mapNotNull null
            if (nearestStopM > corridorM) return@mapNotNull null
            nearestStopM to bridge
        }.sortedBy { it.first }
        return scored.take(maxPolygons).map { it.second }
    }

    fun totalCircumferenceM(polygonCount: Int): Double =
        polygonCount * POLYGON_CIRCUMFERENCE_M

    private fun haversineM(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
