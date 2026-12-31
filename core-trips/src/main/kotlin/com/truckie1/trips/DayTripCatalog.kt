package com.truckie1.trips

/**
 * Daily pickup, drop-off and fuel stops live on a day trip.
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
}
