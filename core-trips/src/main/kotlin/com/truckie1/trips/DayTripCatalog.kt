package com.truckie1.trips

/**
 * Daily pickup, drop-off and other stops live on a day trip.
 * A day trip is stored with the route library so existing Room rows stay intact,
 * and it is omitted from the saved-routes list until the driver creates a route.
 *
 * Gherkin: features/stop_first_pullup.feature
 */
object DayTripCatalog {
    const val ID_PREFIX: String = "day-trip:"

    fun idFor(epochDay: Long): String = "$ID_PREFIX$epochDay"

    fun isDayTripId(id: String): Boolean = id.startsWith(ID_PREFIX)

    fun isDayTrip(route: Route): Boolean = isDayTripId(route.id)

    fun startStop(route: Route): RouteStop? = route.stops.firstOrNull { it.kind == StopKind.START }

    fun endStop(route: Route): RouteStop? = route.stops.firstOrNull { it.kind == StopKind.END }

    fun workStops(route: Route): List<RouteStop> = route.stops.filter { it.kind != StopKind.START && it.kind != StopKind.END }

    /** Start first, then pickup / drop-off / fuel, then end. */
    fun orderedStops(stops: List<RouteStop>): List<RouteStop> {
        val start = stops.filter { it.kind == StopKind.START }.take(1)
        val end = stops.filter { it.kind == StopKind.END }.take(1)
        val middle = stops.filter { it.kind != StopKind.START && it.kind != StopKind.END }
        return (start + middle + end).mapIndexed { index, stop -> stop.copy(order = index) }
    }

    fun isRoundTrip(route: Route): Boolean {
        val start = startStop(route) ?: return false
        val end = endStop(route) ?: return false
        val startLat = start.latitude ?: return false
        val startLon = start.longitude ?: return false
        return startLat == end.latitude && startLon == end.longitude
    }
}
