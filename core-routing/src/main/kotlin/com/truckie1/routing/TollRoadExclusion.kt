package com.truckie1.routing

import kotlin.math.cos
import kotlin.math.hypot

/** Pack locations used to exclude one disallowed toll road. */
data class TollRoadExclusion(
    val roadId: String,
    val roadName: String,
    val locations: List<LatLngPoint>,
)

/** Resolves saved road ids against the active local toll pack when routing. */
fun interface TollRoadExclusionSource {
    fun resolve(roadIds: Set<String>): List<TollRoadExclusion>
}

/** Raised when a disallowed road cannot be translated into routing exclusions. */
class TollRoadExclusionException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

/** Valhalla exclude_locations encoding, separate from bridge exclude_polygons. */
internal object ValhallaTollExclusions {
    /** Default Valhalla service limit for exclude_locations. */
    const val MAX_LOCATIONS: Int = 50

    /** Covers both carriageways of a divided toll road. */
    const val RADIUS_M: Int = 60

    private const val METRES_PER_DEGREE: Double = 111_320.0

    fun activeIds(preferences: TruckRoutingPreferences): Set<String> = if (preferences.tollPreference == TollPreference.ALLOW_SOME) {
        preferences.disallowedTollRoadIds
    } else {
        emptySet()
    }

    fun json(locations: List<LatLngPoint>): String {
        val distinct = locations.distinct()
        if (distinct.isEmpty()) return ""
        val values = distinct.joinToString(", ") {
            """{"lat": ${it.latitude}, "lon": ${it.longitude}, "radius": $RADIUS_M}"""
        }
        return """,
          "exclude_locations": [$values]"""
    }

    /** True when a route segment passes within the exclusion radius of a toll location. */
    fun crosses(route: List<LatLngPoint>, exclusion: TollRoadExclusion): Boolean = exclusion.locations.any { point ->
        route.zipWithNext().any { (a, b) -> distanceM(point, a, b) <= RADIUS_M }
    }

    private fun distanceM(point: LatLngPoint, a: LatLngPoint, b: LatLngPoint): Double {
        val lngScale = cos(Math.toRadians(point.latitude)) * METRES_PER_DEGREE
        val ax = (a.longitude - point.longitude) * lngScale
        val ay = (a.latitude - point.latitude) * METRES_PER_DEGREE
        val bx = (b.longitude - point.longitude) * lngScale
        val by = (b.latitude - point.latitude) * METRES_PER_DEGREE
        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy
        val t = if (lengthSq == 0.0) 0.0 else (-(ax * dx + ay * dy) / lengthSq).coerceIn(0.0, 1.0)
        return hypot(ax + t * dx, ay + t * dy)
    }
}
