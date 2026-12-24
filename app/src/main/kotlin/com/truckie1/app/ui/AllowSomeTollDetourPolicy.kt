package com.truckie1.app.ui

import com.truckie1.routing.BridgePassageRelation
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.RoutingBridgeConstraint
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Official pack points and route-length maths for Allow some detour distance.
 *
 * Distance around the toll is the extra kilometres of leaving the toll and
 * rejoining after it, minus travelling the toll between those same two points.
 * The two points come only from pack geometry: first/last vertices of exactly
 * one open centreline, otherwise first/last of two or more linked positions.
 *
 * [MATCH_METRES] is a geometry match tolerance used only to decide whether a
 * live route travelled or left a pack centreline. It is never shown as a
 * distance.
 *
 * Gherkin: features/allow_some_toll_list.feature
 */
data class TollDetourEndpoints(
    val leave: TollPathPoint,
    val rejoin: TollPathPoint,
    val corridor: List<TollPathPoint>,
)

object AllowSomeTollDetourPolicy {
    const val MATCH_METRES: Double = 100.0
    const val MIN_GEOMETRY_POINTS: Int = 2

    fun rowKey(roadId: String, tollPointId: String): String = "$roadId:$tollPointId"

    fun endpoints(road: TollRoad, point: TollPoint): TollDetourEndpoints? {
        val positions = linkedPositions(road, point)
        val openPaths = positions.map { it.path }.filter { isOpenCentreline(it) }
        return when {
            openPaths.size == 1 -> centrelineEndpoints(openPaths.single())

            openPaths.isEmpty() && positions.size >= MIN_GEOMETRY_POINTS ->
                gantryEndpoints(positions)

            else -> null
        }
    }

    fun routeKm(points: List<LatLngPoint>): Double {
        var km = 0.0
        for (i in 0 until points.lastIndex) {
            val from = points[i]
            val to = points[i + 1]
            km += BridgeMarkersVisibility.distanceKm(
                from.latitude,
                from.longitude,
                to.latitude,
                to.longitude,
            )
        }
        return km
    }

    fun formatKm(km: Double): String = String.format(Locale.US, "%.1f %s", km, AllowSomeTollListCatalog.DISTANCE_UNIT)

    fun extraKm(aroundKm: Double, onTollKm: Double): Double = aroundKm - onTollKm

    fun travelOrders(endpoints: TollDetourEndpoints): List<Pair<TollPathPoint, TollPathPoint>> = listOf(
        endpoints.leave to endpoints.rejoin,
        endpoints.rejoin to endpoints.leave,
    )

    fun corridorExclusions(endpoints: TollDetourEndpoints): List<RoutingBridgeConstraint> {
        if (endpoints.corridor.size < MIN_GEOMETRY_POINTS) return emptyList()
        val mid = endpoints.corridor[endpoints.corridor.size / 2]
        return listOf(
            RoutingBridgeConstraint(
                id = "toll-detour-corridor",
                latitude = mid.latitude,
                longitude = mid.longitude,
                clearanceHeightM = null,
                passage = BridgePassageRelation.UNKNOWN,
                nearPathM = MATCH_METRES,
            ),
        )
    }

    fun corridorHits(route: List<LatLngPoint>, corridor: List<TollPathPoint>): Int = corridor.count { point -> nearRoute(point, route) }

    fun travelsCorridor(route: List<LatLngPoint>, corridor: List<TollPathPoint>): Boolean {
        if (corridor.size < MIN_GEOMETRY_POINTS) return true
        return nearRoute(corridor[corridor.size / 2], route)
    }

    fun leavesCorridor(route: List<LatLngPoint>, corridor: List<TollPathPoint>): Boolean {
        if (corridor.size < MIN_GEOMETRY_POINTS) return true
        return !nearRoute(corridor[corridor.size / 2], route)
    }

    fun routesDiffer(onToll: List<LatLngPoint>, around: List<LatLngPoint>): Boolean {
        if (onToll.size != around.size) return true
        return onToll.indices.any { i ->
            onToll[i].latitude != around[i].latitude || onToll[i].longitude != around[i].longitude
        }
    }

    private fun centrelineEndpoints(path: List<TollPathPoint>): TollDetourEndpoints = TollDetourEndpoints(
        leave = path.first(),
        rejoin = path.last(),
        corridor = path,
    )

    private fun gantryEndpoints(positions: List<TollPosition>): TollDetourEndpoints? {
        val leave = TollPathPoint(positions.first().latitude, positions.first().longitude)
        val rejoin = TollPathPoint(positions.last().latitude, positions.last().longitude)
        if (leave.latitude == rejoin.latitude && leave.longitude == rejoin.longitude) return null
        return TollDetourEndpoints(leave = leave, rejoin = rejoin, corridor = emptyList())
    }

    private fun linkedPositions(road: TollRoad, point: TollPoint): List<TollPosition> {
        val ids = buildList {
            point.positionId?.let { add(it) }
            addAll(point.positionIds)
        }.distinct()
        return ids.mapNotNull { id -> road.positions.firstOrNull { it.id == id } }
    }

    private fun isOpenCentreline(path: List<TollPathPoint>): Boolean {
        if (path.size < MIN_GEOMETRY_POINTS) return false
        val first = path.first()
        val last = path.last()
        return first.latitude != last.latitude || first.longitude != last.longitude
    }

    private fun nearRoute(point: TollPathPoint, route: List<LatLngPoint>): Boolean {
        val matchKm = MATCH_METRES / METRES_PER_KM
        if (route.any { vertex ->
                BridgeMarkersVisibility.distanceKm(
                    point.latitude,
                    point.longitude,
                    vertex.latitude,
                    vertex.longitude,
                ) <= matchKm
            }
        ) {
            return true
        }
        for (i in 0 until route.lastIndex) {
            if (distanceToSegmentKm(point, route[i], route[i + 1]) <= matchKm) return true
        }
        return false
    }

    private fun distanceToSegmentKm(point: TollPathPoint, from: LatLngPoint, to: LatLngPoint): Double {
        val lat0 = Math.toRadians(point.latitude)
        fun x(lng: Double) = (lng - point.longitude) * cos(lat0) * METRES_PER_DEGREE_LNG
        fun y(lat: Double) = (lat - point.latitude) * METRES_PER_DEGREE_LAT
        val ax = x(from.longitude)
        val ay = y(from.latitude)
        val bx = x(to.longitude)
        val by = y(to.latitude)
        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy
        val metres = if (lengthSq == 0.0) {
            hypot(ax, ay)
        } else {
            val t = (-(ax * dx + ay * dy) / lengthSq).coerceIn(0.0, 1.0)
            hypot(ax + t * dx, ay + t * dy)
        }
        return metres / METRES_PER_KM
    }

    private const val METRES_PER_DEGREE_LAT: Double = 110_540.0
    private const val METRES_PER_DEGREE_LNG: Double = 111_320.0
    private const val METRES_PER_KM: Double = 1_000.0
}
