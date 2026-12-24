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
 * the toll is the kilometre length of an official open centreline path on a
 * linked pack position, or the great-circle chain of two or more linked
 * positions. A single point, closed outline, or missing path → Unavailable.
 *
 * Gherkin: features/allow_some_toll_list.feature
 */
object AllowSomeTollListCatalog {
    const val LIST_TAG: String = "settings_allow_some_toll_list"
    const val UNAVAILABLE: String = "Unavailable"
    const val DISTANCE_UNIT: String = "km"
    const val VALUE_COLUMN_WIDTH_MULTIPLIER: Int = 4
    const val MIN_GEOMETRY_POINTS: Int = 2

    data class Row(
        val roadId: String,
        val tollPointId: String,
        val name: String,
        val priceLabel: String,
        val distanceLabel: String,
    )

    fun rowTestTag(roadId: String, tollPointId: String): String = "settings_allow_some_toll_${roadId}_$tollPointId"

    fun shouldShow(flags: FeatureFlags, preference: TollPreference): Boolean = TollsCatalog.isEnabled(flags) &&
        TollRoadCatalog.isEnabled(flags) &&
        preference == TollPreference.ALLOW_SOME

    fun rows(
        flags: FeatureFlags,
        preference: TollPreference,
        pack: TollRoadPack?,
        vehicle: Vehicle?,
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
                    distanceLabel = distanceLabel(road, point),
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

    private fun distanceLabel(road: TollRoad, point: TollPoint): String {
        val ids = buildList {
            point.positionId?.let { add(it) }
            addAll(point.positionIds)
        }.distinct()
        val positions = ids.mapNotNull { id -> road.positions.firstOrNull { it.id == id } }
        val openPaths = positions.map { it.path }.filter { isOpenCentreline(it) }
        val km = when {
            openPaths.size == 1 -> pathKm(openPaths.single())

            openPaths.isEmpty() && positions.size >= MIN_GEOMETRY_POINTS ->
                chainKm(positions.map { TollPathPoint(it.latitude, it.longitude) })

            else -> null
        }
        return km?.let { String.format(Locale.US, "%.1f %s", it, DISTANCE_UNIT) } ?: UNAVAILABLE
    }

    private fun isOpenCentreline(path: List<TollPathPoint>): Boolean {
        if (path.size < MIN_GEOMETRY_POINTS) return false
        val first = path.first()
        val last = path.last()
        return first.latitude != last.latitude || first.longitude != last.longitude
    }

    private fun pathKm(path: List<TollPathPoint>): Double = chainKm(path)

    private fun chainKm(points: List<TollPathPoint>): Double {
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

    private fun formatAud(amount: Double): String = String.format(Locale.US, "$%.2f", amount)
}
