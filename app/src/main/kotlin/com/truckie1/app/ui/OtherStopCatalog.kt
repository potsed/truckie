package com.truckie1.app.ui

import com.truckie1.app.R
import com.truckie1.trips.StopKind

/**
 * Other stop options on the trip pull-up.
 * The list is exactly Refuel, Break, and Vehicle Maintenance.
 * Break covers a meal, toilets, and similar stops. Meal and Toilets are not separate options.
 * Vehicle Maintenance covers wash, service, and repair.
 * Earlier saved fuel stops stay [StopKind.FUEL] and are shown as Refuel.
 *
 * Gherkin: features/stop_first_pullup.feature
 */
object OtherStopCatalog {
    const val OTHER_TAG: String = "kind_other"

    data class Option(
        val kind: StopKind,
        val labelRes: Int,
        val tag: String,
    )

    val options: List<Option> = listOf(
        Option(StopKind.REFUEL, R.string.stop_kind_refuel, "kind_other_refuel"),
        Option(StopKind.BREAK, R.string.stop_kind_break, "kind_other_break"),
        Option(StopKind.VEHICLE_MAINTENANCE, R.string.stop_kind_vehicle_maintenance, "kind_other_vehicle_maintenance"),
    )

    fun isOther(kind: StopKind): Boolean = kind == StopKind.FUEL || options.any { it.kind == kind }

    fun labelRes(kind: StopKind): Int = when (kind) {
        StopKind.FUEL, StopKind.REFUEL -> R.string.stop_kind_refuel
        StopKind.BREAK -> R.string.stop_kind_break
        StopKind.VEHICLE_MAINTENANCE -> R.string.stop_kind_vehicle_maintenance
        else -> error("Not an Other stop kind: $kind")
    }

    fun editTag(kind: StopKind): String = when (kind) {
        StopKind.FUEL, StopKind.REFUEL -> "edit_kind_refuel"
        StopKind.BREAK -> "edit_kind_break"
        StopKind.VEHICLE_MAINTENANCE -> "edit_kind_vehicle_maintenance"
        else -> error("Not an Other stop kind: $kind")
    }
}
