package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.maplibre.android.location.LocationComponentConstants
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Layer

/**
 * MapLibre native overlay stack order (ATNA-122 + puck topmost 2026-12-03).
 *
 * Bottom → top among Truckie style overlays: bridges → route line → stops.
 * LocationComponent blue puck layers stay **above** Truckie overlays.
 * Placement uses [Style.addLayerAbove] / [Style.addLayerBelow] — not Annotation
 * zIndex. No new control path — same `ff_map_overlay_z_order`.
 *
 * Gherkin: features/map_overlay_z_order.feature
 */
object MapOverlayZOrderCatalog {
    const val FLAG_KEY: String = FlagKeys.MAP_OVERLAY_Z_ORDER

    /** Defaults on — puck topmost; stops over polyline is select-user SoT. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val usesNativeAddLayerAbove: Boolean = true
    const val usesAnnotationZIndex: Boolean = false
    /** LocationComponent layers must sit above Truckie stop/route/bridge. */
    const val locationPuckTopmost: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.MAP_OVERLAY_Z_ORDER)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.MAP_OVERLAY_Z_ORDER, enabled)
    }
}

/**
 * Pure policy + Style helpers for Truckie overlay z-order.
 *
 * Truckie [bottomToTop]: bridges → route → stops. LocationComponent puck
 * layers (native `mapbox-location-*-layer`) stay above that stack.
 */
object MapOverlayZOrder {
    /** Bottom → top among Truckie overlay layer ids. */
    val bottomToTop: List<String> = listOf(
        MapStyleOverlayIds.BRIDGE_LAYER,
        MapStyleOverlayIds.ROUTE_LAYER,
        MapStyleOverlayIds.STOP_LAYER,
    )

    /**
     * LocationComponent layer ids bottom → top (MapLibre native constants).
     * Shadow / accuracy / pulse sit under the foreground puck.
     */
    val locationLayerIdsBottomToTop: List<String> = listOf(
        LocationComponentConstants.SHADOW_LAYER,
        LocationComponentConstants.ACCURACY_LAYER,
        LocationComponentConstants.PULSING_CIRCLE_LAYER,
        LocationComponentConstants.BACKGROUND_LAYER,
        LocationComponentConstants.FOREGROUND_LAYER,
        LocationComponentConstants.BEARING_LAYER,
    )

    val bottomOverlayLayerId: String = bottomToTop.first()
    val topOverlayLayerId: String = bottomToTop.last()

    sealed class Placement {
        data object Top : Placement()
        data class Above(val layerId: String) : Placement()
        data class Below(val layerId: String) : Placement()
    }

    fun isLocationLayerId(layerId: String): Boolean =
        layerId.startsWith("mapbox-location-") && layerId.endsWith("-layer")

    /** Overlay ids from [layersBottomToTop] preserving relative stack order. */
    fun overlayIdsInStackOrder(layersBottomToTop: List<String>): List<String> {
        val wanted = bottomToTop.toSet()
        return layersBottomToTop.filter { it in wanted }
    }

    /** LocationComponent layer ids present, preserving style stack order. */
    fun locationLayerIdsInStackOrder(layersBottomToTop: List<String>): List<String> =
        layersBottomToTop.filter { isLocationLayerId(it) }

    /**
     * True when present Truckie overlays appear in [bottomToTop] order
     * (missing siblings are ignored).
     */
    fun isCorrectRelativeOrder(layersBottomToTop: List<String>): Boolean {
        val present = overlayIdsInStackOrder(layersBottomToTop)
        if (present.size <= 1) return true
        var lastIndex = -1
        for (id in present) {
            val idx = bottomToTop.indexOf(id)
            if (idx < lastIndex) return false
            lastIndex = idx
        }
        return true
    }

    /**
     * True when every LocationComponent layer sits above the top Truckie
     * overlay (or no puck / no Truckie overlays are present).
     */
    fun isLocationPuckAboveOverlays(layersBottomToTop: List<String>): Boolean {
        val topTruckie = overlayIdsInStackOrder(layersBottomToTop).lastOrNull()
            ?: return true
        val location = locationLayerIdsInStackOrder(layersBottomToTop)
        if (location.isEmpty()) return true
        val truckieIdx = layersBottomToTop.indexOf(topTruckie)
        return location.all { layersBottomToTop.indexOf(it) > truckieIdx }
    }

    fun needsReconcile(layersBottomToTop: List<String>): Boolean =
        !isCorrectRelativeOrder(layersBottomToTop) ||
            !isLocationPuckAboveOverlays(layersBottomToTop)

    /**
     * Where to insert [layerId] given siblings already on the style.
     * Prefers [Placement.Above] the nearest lower sibling, else
     * [Placement.Below] the nearest higher sibling, else [Placement.Top].
     */
    fun placementFor(layerId: String, presentIds: Set<String>): Placement {
        val index = bottomToTop.indexOf(layerId)
        require(index >= 0) { "Unknown overlay layer id: $layerId" }
        val below = bottomToTop.take(index).lastOrNull { it in presentIds }
        if (below != null) return Placement.Above(below)
        val above = bottomToTop.drop(index + 1).firstOrNull { it in presentIds }
        if (above != null) return Placement.Below(above)
        return Placement.Top
    }

    /** Apply [placement] via MapLibre native Style layer APIs. */
    fun addLayer(style: Style, layer: Layer, placement: Placement) {
        when (placement) {
            is Placement.Top -> style.addLayer(layer)
            is Placement.Above -> style.addLayerAbove(layer, placement.layerId)
            is Placement.Below -> style.addLayerBelow(layer, placement.layerId)
        }
    }

    /**
     * Re-stack present Truckie overlays bottom→top, then lift LocationComponent
     * layers above the top Truckie overlay so the blue puck stays topmost.
     */
    fun reconcile(style: Style) {
        val present = bottomToTop.mapNotNull { id ->
            style.getLayer(id)?.let { id to it }
        }
        if (present.isEmpty()) {
            // Still lift puck above any non-Truckie layers if needed — no-op
            // when no location layers either.
            return
        }
        restackTruckieThenLiftPuck(style, present)
    }

    private fun restackTruckieThenLiftPuck(
        style: Style,
        present: List<Pair<String, Layer>>,
    ) {
        // Preserve LocationComponent relative order before Truckie restack.
        val locationLayers = style.layers.filter { isLocationLayerId(it.id) }
        present.forEach { (_, layer) -> style.removeLayer(layer) }
        present.forEachIndexed { i, (_, layer) ->
            if (i == 0) {
                style.addLayer(layer)
            } else {
                style.addLayerAbove(layer, present[i - 1].first)
            }
        }
        if (locationLayers.isEmpty()) return
        val topTruckie = present.last().first
        var anchor = topTruckie
        for (layer in locationLayers) {
            style.removeLayer(layer)
            style.addLayerAbove(layer, anchor)
            anchor = layer.id
        }
    }
}
