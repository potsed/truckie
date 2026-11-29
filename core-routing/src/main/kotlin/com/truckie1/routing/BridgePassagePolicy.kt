package com.truckie1.routing

import com.truckie1.trips.ClearanceBuffer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Canonical bridge passage relation — shared by map filters and routing (ATNA-73).
 *
 * Replaces twin app [BridgePassage] / routing [RoutingBridgePassage] enums with
 * one type. App code may typealias this as `BridgePassage`.
 *
 * - [UNDER] — path goes under (rail underbridges, underpasses, signed under clearance)
 * - [OVER] — drive across the deck (river road bridge roadway)
 * - [BOTH] — deck is driveable over, and a published under-path clearance exists
 * - [UNKNOWN] — not classified without inventing data
 */
enum class BridgePassageRelation {
    UNDER,
    OVER,
    BOTH,
    UNKNOWN,
    ;

    fun wireName(): String = name.lowercase()

    /** True when an under-path clearance restriction may apply. */
    fun restrictsUnder(): Boolean = this == UNDER || this == BOTH

    companion object {
        fun fromWire(raw: String?): BridgePassageRelation {
            val key = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.wireName() == key } ?: UNKNOWN
        }
    }
}

/**
 * Compatibility alias — same type as [BridgePassageRelation] (no twin enum).
 */
typealias RoutingBridgePassage = BridgePassageRelation

/**
 * Single shared passage / conflict policy (ATNA-73).
 *
 * Home-map filters and [MultiStopTourComposer] / [BridgePassageConstraint] all
 * reuse this object — one semantics, no duplex height-conflict rules.
 *
 * Routing rule (Daniel): **OK to drive over** a low bridge deck; **not OK to
 * drive under** when clearance conflicts with vehicle height + buffer.
 *
 * Gherkin: features/bridge_passage_pipeline.feature
 */
object BridgePassagePolicy {
    /**
     * Default metres — treat a path vertex within this radius as "near" the
     * under-road structure. Individual [RoutingBridgeConstraint.nearPathM]
     * values may be tighter (e.g. Loganholme Pacific Hwy under-passages under
     * the M1 deck — ATNA-129) so the overpass carriageway is not avoided.
     */
    const val NEAR_PATH_M: Double = 80.0

    /**
     * Tight under-road radius (metres) when a structure sits directly under an
     * overpass deck (~35 m away). Keeps markers/excludes on the under-road
     * without carving out the overpass (ATNA-129 hard rule).
     */
    const val UNDERPASS_BELOW_OVERPASS_NEAR_M: Double = 20.0

    const val ROUTING_RULE: String =
        "OK to drive over a low bridge deck; not OK to drive under it when " +
            "clearance conflicts with vehicle height + system buffer. " +
            "Low-bridge avoidance applies only to the road passing under the " +
            "bridge — never the overpass carriageway."

    fun restrictsUnder(passage: BridgePassageRelation): Boolean =
        passage.restrictsUnder()

    /**
     * Whether a height conflict blocks travel for the given path relation.
     *
     * - Path [BridgePassageRelation.OVER]: never blocked by under clearance.
     * - Path [BridgePassageRelation.UNDER]: blocked when the structure restricts
     *   under and published clearance is below vehicle height + buffer.
     * Missing heights never invent a value.
     */
    fun heightConflictBlocksPath(
        clearanceHeightM: Double?,
        structurePassage: BridgePassageRelation,
        vehicleHeightM: Double,
        bufferM: Double,
        pathRelation: BridgePassageRelation,
    ): Boolean {
        if (pathRelation == BridgePassageRelation.OVER) return false
        if (!structurePassage.restrictsUnder()) return false
        val clearance = clearanceHeightM ?: return false
        val threshold = vehicleHeightM + ClearanceBuffer.clamp(bufferM)
        return clearance < threshold
    }

    fun bridgesRestrictingUnder(
        bridges: List<RoutingBridgeConstraint>,
    ): List<RoutingBridgeConstraint> =
        bridges.filter { restrictsUnder(it.passage) }

    /**
     * Pack under-bridges (and BOTH) the vehicle cannot clear with height +
     * system buffer. Used for Valhalla `exclude_polygons` on `/route` and
     * `/optimized_route`, and by [PathBlockDetour] conflict filtering.
     * Over-deck and clear under-spans are omitted.
     */
    fun unclearedUnderBridges(
        bridges: List<RoutingBridgeConstraint>,
        vehicleHeightM: Double,
        bufferM: Double,
    ): List<RoutingBridgeConstraint> =
        bridgesRestrictingUnder(bridges).filter { bridge ->
            heightConflictBlocksPath(
                clearanceHeightM = bridge.clearanceHeightM,
                structurePassage = bridge.passage,
                vehicleHeightM = vehicleHeightM,
                bufferM = bufferM,
                pathRelation = BridgePassageRelation.UNDER,
            )
        }

    /**
     * Metres — path vertices within this of an intentional stop are treated as
     * the stop (delivery), not as through under-passage.
     */
    const val ALLOWED_STOP_NEAR_M: Double = NEAR_PATH_M

    /**
     * True when any under-restricting low bridge lies near [points] and conflicts
     * with vehicle height + buffer (assumes under path relation along the tour).
     *
     * [allowedNearPoints] are intentional tour stops / waypoints: proximity to a
     * low structure **at a delivery** is OK (demo Wynnum / Colina St). Intermediate
     * path vertices near a conflicting under-bridge still hard-block.
     */
    fun pathConflictsWithUnderBridges(
        points: List<LatLngPoint>,
        bridges: List<RoutingBridgeConstraint>,
        vehicleHeightM: Double,
        bufferM: Double,
        nearPathM: Double = NEAR_PATH_M,
        allowedNearPoints: List<LatLngPoint> = emptyList(),
        allowedNearM: Double = ALLOWED_STOP_NEAR_M,
    ): Boolean {
        if (points.isEmpty()) return false
        for (bridge in bridgesRestrictingUnder(bridges)) {
            if (!heightConflictBlocksPath(
                    clearanceHeightM = bridge.clearanceHeightM,
                    structurePassage = bridge.passage,
                    vehicleHeightM = vehicleHeightM,
                    bufferM = bufferM,
                    pathRelation = BridgePassageRelation.UNDER,
                )
            ) {
                continue
            }
            val bridgeNearM = bridge.nearPathM.takeIf { it > 0.0 } ?: nearPathM
            if (points.any { point ->
                    !isAllowedStopProximity(point, allowedNearPoints, allowedNearM) &&
                        pointNearBridge(point, bridge, bridgeNearM)
                }
            ) {
                return true
            }
        }
        return false
    }

    private fun isAllowedStopProximity(
        point: LatLngPoint,
        allowedNearPoints: List<LatLngPoint>,
        allowedNearM: Double,
    ): Boolean =
        allowedNearPoints.any { stop ->
            haversineM(
                point.latitude,
                point.longitude,
                stop.latitude,
                stop.longitude,
            ) <= allowedNearM
        }

    private fun pointNearBridge(
        point: LatLngPoint,
        bridge: RoutingBridgeConstraint,
        nearPathM: Double,
    ): Boolean = haversineM(
        point.latitude,
        point.longitude,
        bridge.latitude,
        bridge.longitude,
    ) <= nearPathM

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
