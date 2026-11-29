package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.maps.MapCameraDefaults
import org.maplibre.android.maps.Style

/**
 * Flat 2D MapLibre presentation (ATNA-133).
 *
 * Settings → Home remounts map home fresh ([PrimaryNavigation]) because
 * restoreState left a dead SurfaceView map. That remount plus NavHost
 * crossfade and OpenFreeMap Liberty `building-3d` looked like two maps —
 * a brief 3D layer under/over the flat one — on Settings back and Navigate.
 *
 * One policy: TextureView MapView (no SurfaceView punch-through stack),
 * camera pitch 0, hide 3D extrusion layers, disable NavHost crossfade.
 * No globe. Same OSS Liberty style URI.
 *
 * Gherkin: features/map_flat_2d.feature
 */
object MapFlatPresentationCatalog {
    const val FLAG_KEY: String = FlagKeys.MAP_FLAT_2D

    /** Defaults on — shipped behaviour must not flash dual / 3D maps. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    /** MapLibre [org.maplibre.android.maps.MapLibreMapOptions.textureMode]. */
    const val usesTextureModeMapView: Boolean = true

    /** Root NavHost enter/exit/pop transitions are [androidx.compose.animation.EnterTransition.None]. */
    const val disablesNavHostCrossfade: Boolean = true

    const val usesGlobeProjection: Boolean = false

    /** Single MapView factory + bind path — Navigate does not stack a second map. */
    const val singleMapViewPath: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.MAP_FLAT_2D)

    fun shouldApply(flags: FeatureFlags, mapHomeEnabled: Boolean): Boolean =
        mapHomeEnabled && isEnabled(flags)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.MAP_FLAT_2D, enabled)
    }
}

/**
 * Pure camera / style contract for flat 2D presentation.
 */
data class MapFlatCameraSpec(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    /** Null when flat enforcement is off (legacy camera leave tilt unset). */
    val tiltDegrees: Double?,
    val locksTilt: Boolean,
)

object MapFlatPresentationPolicy {
    const val CAMERA_PITCH_DEGREES: Double = 0.0

    /** Same OpenFreeMap Liberty URI — runtime layer hide only. */
    val styleUri: String = MapCameraDefaults.STYLE_URI

    /**
     * OpenFreeMap Liberty fill-extrusion layer that flashes as a second
     * “3D map” on remount before the flat basemap reads as normal.
     */
    val HIDDEN_3D_LAYER_IDS: List<String> = listOf("building-3d")

    fun cameraSpec(
        latitude: Double,
        longitude: Double,
        zoom: Double,
        enforceFlat: Boolean,
    ): MapFlatCameraSpec =
        MapFlatCameraSpec(
            latitude = latitude,
            longitude = longitude,
            zoom = zoom,
            tiltDegrees = if (enforceFlat) CAMERA_PITCH_DEGREES else null,
            locksTilt = enforceFlat,
        )

    fun adjustments(): List<StyleLayerAdjustment> =
        HIDDEN_3D_LAYER_IDS.map { id ->
            StyleLayerAdjustment(
                layerId = id,
                visibility = LayerVisibilityIntent.NONE,
            )
        }

    fun applyToStyle(mutator: StyleLayerMutator, enabled: Boolean) {
        if (!enabled) return
        adjustments().forEach { tweak ->
            if (!mutator.hasLayer(tweak.layerId)) return@forEach
            when (tweak.visibility) {
                LayerVisibilityIntent.VISIBLE -> mutator.setVisibility(tweak.layerId, true)
                LayerVisibilityIntent.NONE -> mutator.setVisibility(tweak.layerId, false)
                null -> Unit
            }
            tweak.minZoom?.let { mutator.setMinZoom(tweak.layerId, it) }
        }
    }

    fun applyToStyle(style: Style, enabled: Boolean) {
        applyToStyle(MapLibreStyleLayerMutator(style), enabled)
    }
}
