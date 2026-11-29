package com.truckie1.app.ui

import android.content.Context
import android.view.ViewGroup
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Sole MapView construction path (ATNA-133).
 *
 * When flat presentation is on, enables MapLibre [MapLibreMapOptions.textureMode]
 * so the map composites in the view hierarchy (TextureView) instead of a
 * SurfaceView that punches through and stacks under a remounted map during
 * Settings → Home / Navigate remounts.
 *
 * Gherkin: features/map_flat_2d.feature
 */
object MapLibreMapViewFactory {

    /**
     * Pure options contract for unit tests (no Android MapView allocation).
     */
    data class OptionsSpec(
        val textureMode: Boolean,
        val renderSurfaceOnTop: Boolean,
    )

    fun optionsSpec(flatPresentation: Boolean): OptionsSpec =
        OptionsSpec(
            textureMode = flatPresentation && MapFlatPresentationCatalog.usesTextureModeMapView,
            // Never force the GL surface above siblings — that recreates dual overlay.
            renderSurfaceOnTop = false,
        )

    fun create(context: Context, flatPresentation: Boolean): MapView {
        val spec = optionsSpec(flatPresentation)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(spec.textureMode)
            .apply { renderSurfaceOnTop(spec.renderSurfaceOnTop) }
        return MapView(context, options).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            onCreate(null)
        }
    }
}
