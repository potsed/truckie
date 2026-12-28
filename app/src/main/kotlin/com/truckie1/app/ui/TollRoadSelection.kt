package com.truckie1.app.ui

import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollRoadExclusion
import com.truckie1.routing.TollRoadExclusionException
import com.truckie1.routing.TollRoadExclusionSource

/**
 * Driver choices for individual toll roads under Allow some.
 * Pack geometry is loaded only when a route needs exclusions.
 *
 * Gherkin: features/individual_toll_selection.feature
 */
class TollRoadSelection(
    private val flags: FeatureFlags,
    private val store: () -> TollPreferenceRepository?,
    private val pack: () -> TollRoadPack,
) : TollRoadExclusionSource {

    fun effectiveDisallowedRoads(): Set<String> {
        if (!isEnabled(flags)) return emptySet()
        val current = store() ?: return emptySet()
        return if (current.mode() == TollPreference.ALLOW_SOME) current.disallowedRoads() else emptySet()
    }

    override fun resolve(roadIds: Set<String>): List<TollRoadExclusion> {
        val active = try {
            pack()
        } catch (e: java.io.IOException) {
            throw TollRoadExclusionException("Toll road data is unavailable", e)
        } catch (e: IllegalStateException) {
            throw TollRoadExclusionException("Toll road data is unavailable", e)
        }
        return active.roads.filter { it.id in roadIds }.map { road ->
            val locations = road.positions.map(::exclusionPoint).distinct()
            if (locations.isEmpty()) {
                throw TollRoadExclusionException("No toll location is available for ${road.name}")
            }
            TollRoadExclusion(roadId = road.id, roadName = road.name, locations = locations)
        }
    }

    private fun exclusionPoint(position: TollPosition): LatLngPoint {
        val path = position.path
        val point = if (path.size >= 2 && path.first() != path.last()) {
            path[path.size / 2]
        } else {
            TollPathPoint(position.latitude, position.longitude)
        }
        return LatLngPoint(point.latitude, point.longitude)
    }

    companion object {
        const val DEFAULT_ENABLED: Boolean = true

        fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.INDIVIDUAL_TOLL_SELECTION) &&
            TollsCatalog.isEnabled(flags) &&
            TollRoadCatalog.isEnabled(flags)
    }
}

/** Selection state and callback for the per-road Allow some checkboxes. */
data class TollRoadSelectionUi(
    val disallowedRoads: Set<String>,
    val onRoadAllowedChange: (roadId: String, allowed: Boolean) -> Unit,
)
