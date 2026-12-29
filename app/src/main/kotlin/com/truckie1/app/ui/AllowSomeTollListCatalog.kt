package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.TollPreference
import java.util.Locale

/**
 * Allow some Settings list of pack tolls (name, vehicle price, distance).
 *
 * Gated by existing [TollsCatalog] (`ff_tolls`) and [TollRoadCatalog]
 * (`ff_au_toll_roads_pack`). Prices are pack `amountAud` for the selected
 * vehicle's Linkt class — missing amounts stay Unavailable. Distance around
 * the toll is the extra Valhalla kilometres of leaving the toll and rejoining,
 * minus travelling the toll between the same two official pack points.
 * Unresolved distances stay Unavailable. Corridor length is not used.
 *
 * Gherkin: features/allow_some_toll_list.feature
 */
object AllowSomeTollListCatalog {
    const val LIST_TAG: String = "settings_allow_some_toll_list"
    const val UNAVAILABLE: String = "Unavailable"
    const val DISTANCE_UNIT: String = "km"
    const val VALUE_COLUMN_WIDTH_MULTIPLIER: Int = 4

    data class Row(
        val roadId: String,
        val tollPointId: String,
        val name: String,
        val priceLabel: String,
        val distanceLabel: String,
        val roadName: String = name,
        val tollPointName: String = name,
    )

    fun selectionTestTag(roadId: String): String = "settings_toll_road_selection_$roadId"

    fun rowTestTag(roadId: String, tollPointId: String): String = "settings_allow_some_toll_${roadId}_$tollPointId"

    fun shouldShow(flags: FeatureFlags, preference: TollPreference): Boolean = TollsCatalog.isEnabled(flags) &&
        TollRoadCatalog.isEnabled(flags) &&
        preference == TollPreference.ALLOW_SOME

    fun rows(
        flags: FeatureFlags,
        preference: TollPreference,
        pack: TollRoadPack?,
        vehicle: Vehicle?,
        detourDistanceLabels: Map<String, String> = emptyMap(),
    ): List<Row> {
        if (!shouldShow(flags, preference) || pack == null) return emptyList()
        val vehicleClass = TollVehicleClassPolicy.linktClass(vehicle)
        return pack.roads.flatMap { road ->
            road.tollPoints.map { point ->
                Row(
                    roadId = road.id,
                    tollPointId = point.id,
                    name = displayName(road.name, point.name),
                    priceLabel = priceLabel(point, vehicleClass),
                    distanceLabel = detourDistanceLabels[
                        AllowSomeTollDetourPolicy.rowKey(road.id, point.id),
                    ] ?: UNAVAILABLE,
                    roadName = road.name,
                    tollPointName = point.name,
                )
            }
        }
    }

    private fun displayName(roadName: String, tollPointName: String): String = if (tollPointName.equals(roadName, ignoreCase = true)) {
        roadName
    } else {
        "$roadName · $tollPointName"
    }

    private fun priceLabel(point: TollPoint, vehicleClass: String?): String {
        val fees = point.fees.filter {
            it.type == "toll" && it.vehicleClass == vehicleClass && it.amountAud != null
        }
        val allDay = fees.firstOrNull { it.period == TollRoadFeePolicy.PERIOD_ALL_DAY }?.amountAud
        val peak = fees.firstOrNull { it.period == TollRoadFeePolicy.PERIOD_PEAK }?.amountAud
        val offPeak = fees.firstOrNull { it.period == TollRoadFeePolicy.PERIOD_OFF_PEAK }?.amountAud
        return when {
            vehicleClass == null || fees.isEmpty() -> UNAVAILABLE
            allDay != null -> formatAud(allDay)
            peak != null && offPeak != null -> "${formatAud(peak)} / ${formatAud(offPeak)}"
            else -> (peak ?: offPeak ?: fees.first().amountAud)?.let { formatAud(it) } ?: UNAVAILABLE
        }
    }

    private fun formatAud(amount: Double): String = String.format(Locale.US, "$%.2f", amount)
}
