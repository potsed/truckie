package com.truckie1.trips

import java.time.LocalDate

/**
 * Presentation row for the Routes list (`ff_view_cancel_routes`, ATNA-161).
 * Built from a saved [Route] plus an optional resolved vehicle label.
 */
data class RouteListRow(
    val id: String,
    val name: String,
    val date: LocalDate,
    val startLabel: String,
    val endLabel: String,
    val stopsCount: Int,
    val vehicleLabel: String,
    val isActive: Boolean = false,
) {
    companion object {
        fun from(
            route: Route,
            vehicleLabel: String,
            isActive: Boolean = false,
        ): RouteListRow = RouteListRow(
            id = route.id,
            name = route.name?.takeIf { it.isNotBlank() } ?: RouteSummary.strip(route),
            date = LocalDate.ofEpochDay(route.dateEpochDay),
            startLabel = route.start?.addressLabel.orEmpty(),
            endLabel = route.end?.addressLabel.orEmpty(),
            stopsCount = route.stops.size,
            vehicleLabel = vehicleLabel,
            isActive = isActive,
        )
    }
}
