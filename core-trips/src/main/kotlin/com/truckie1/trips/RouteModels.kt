package com.truckie1.trips

/**
 * Domain for map-first home (Phase A / ATNA-86): a [Route] has ordered [RouteStop]s.
 * Stop kind is start, pickup/load, drop-off/unload, an Other option, or end.
 * FUEL is the saved kind of earlier fuel stops and is shown as Refuel.
 * Daily start and end are stops on the day's trip, not a named route.
 * Cargo lives on [RouteStop]; [TripStop] is a projection for Optimise / clearance / mass.
 *
 * A named route also has verified [start] and [end] endpoints (same place = round trip).
 * Single SoT: [ActiveTourSession] — no parallel TripSession list.
 */
enum class StopKind {
    START,
    PICKUP_LOAD,
    DROP_OFF_UNLOAD,
    FUEL,
    REFUEL,
    BREAK,
    VEHICLE_MAINTENANCE,
    END,
}

enum class RouteStatus {
    DRAFT,
    ACTIVE,
    COMPLETED,
    CANCELLED,
}

enum class RouteDateChoice {
    TODAY,
    TOMORROW,
    CUSTOM,
}

/**
 * Verified place used as a route start or end (formatted address + lat/lng).
 */
data class RouteEndpoint(
    val addressLabel: String,
    val latitude: Double,
    val longitude: Double,
) {
    init {
        require(addressLabel.isNotBlank()) { "addressLabel must not be blank" }
    }

    /** Same place when coordinates match (labels may differ slightly). */
    fun samePlaceAs(other: RouteEndpoint): Boolean = latitude == other.latitude && longitude == other.longitude
}

data class RouteStop(
    val id: String,
    val addressLabel: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val kind: StopKind,
    val order: Int = 0,
    /** On-stop cargo for clearance / mass / Optimise (projected to [TripStop]). */
    val cargo: List<Cargo> = emptyList(),
)

data class Route(
    val id: String,
    val name: String? = null,
    val dateEpochDay: Long,
    val status: RouteStatus = RouteStatus.DRAFT,
    val start: RouteEndpoint? = null,
    val end: RouteEndpoint? = null,
    val stops: List<RouteStop> = emptyList(),
    /** Active vehicle rego when the route was created or last opened; null if unknown. */
    val vehicleRego: String? = null,
) {
    val hasEndpoints: Boolean
        get() = start != null && end != null

    /** Same start and end place is a valid round trip. */
    val isRoundTrip: Boolean
        get() {
            val s = start ?: return false
            val e = end ?: return false
            return s.samePlaceAs(e)
        }
}

/**
 * Peek / sheet heading for the route drag sheet.
 * Shows the route name only — endpoints and stop counts live in the sheet body.
 */
object RouteSummary {
    fun strip(route: Route): String = route.name?.takeIf { it.isNotBlank() } ?: "Untitled route"

    fun emptyStrip(): String = "No active route"
}
