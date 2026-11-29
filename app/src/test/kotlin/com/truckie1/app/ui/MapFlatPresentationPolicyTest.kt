package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.maps.MapCameraDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/map_flat_2d.feature — ATNA-133 dual MapView / 3D flash.
 */
class MapFlatPresentationPolicyTest {

    @Test
    fun flat2dFlagKeyDefaultsOnForShippedBehaviour() {
        assertEquals("ff_map_flat_2d", FlagKeys.MAP_FLAT_2D)
        assertEquals(FlagKeys.MAP_FLAT_2D, MapFlatPresentationCatalog.FLAG_KEY)
        assertTrue(MapFlatPresentationCatalog.DEFAULT_ENABLED)
        assertTrue(MapFlatPresentationCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.MAP_FLAT_2D to MapFlatPresentationCatalog.DEFAULT_ENABLED),
        )
        assertTrue(MapFlatPresentationCatalog.isEnabled(flags))
    }

    @Test
    fun catalogRequiresMapHomeAndFlag() {
        val on = LocalFeatureFlags(mapOf(FlagKeys.MAP_FLAT_2D to true))
        assertTrue(MapFlatPresentationCatalog.shouldApply(on, mapHomeEnabled = true))
        assertFalse(MapFlatPresentationCatalog.shouldApply(on, mapHomeEnabled = false))
        assertFalse(
            MapFlatPresentationCatalog.shouldApply(
                LocalFeatureFlags(),
                mapHomeEnabled = true,
            ),
        )
    }

    @Test
    fun onePathUsesTextureModePitchZeroAndHidesBuilding3d() {
        assertTrue(MapFlatPresentationCatalog.usesTextureModeMapView)
        assertTrue(MapFlatPresentationCatalog.disablesNavHostCrossfade)
        assertFalse(MapFlatPresentationCatalog.usesGlobeProjection)
        assertEquals(0.0, MapFlatPresentationPolicy.CAMERA_PITCH_DEGREES, 0.0)
        assertEquals(0.0, MapCameraDefaults.PITCH, 0.0)
        assertTrue(
            MapFlatPresentationPolicy.HIDDEN_3D_LAYER_IDS.contains("building-3d"),
        )
        assertEquals(
            MapCameraDefaults.STYLE_URI,
            MapFlatPresentationPolicy.styleUri,
        )
    }

    @Test
    fun cameraSpecLocksTiltAtZeroWhilePreservingTargetZoom() {
        val spec = MapFlatPresentationPolicy.cameraSpec(
            latitude = -27.5,
            longitude = 153.0,
            zoom = 15.5,
            enforceFlat = true,
        )
        assertEquals(-27.5, spec.latitude, 0.0)
        assertEquals(153.0, spec.longitude, 0.0)
        assertEquals(15.5, spec.zoom, 0.0)
        assertEquals(0.0, requireNotNull(spec.tiltDegrees), 0.0)
        assertTrue(spec.locksTilt)

        val free = MapFlatPresentationPolicy.cameraSpec(
            latitude = -27.5,
            longitude = 153.0,
            zoom = 15.5,
            enforceFlat = false,
        )
        assertFalse(free.locksTilt)
        assertNull(free.tiltDegrees)
    }

    @Test
    fun applyStyleHidesBuilding3dWhenEnabled() {
        val recorder = RecordingStyleLayerMutator()
        MapFlatPresentationPolicy.applyToStyle(mutator = recorder, enabled = true)
        assertTrue(recorder.calls.any { it == "visibility:building-3d:none" })

        recorder.calls.clear()
        MapFlatPresentationPolicy.applyToStyle(mutator = recorder, enabled = false)
        assertTrue(recorder.calls.isEmpty())
    }

    @Test
    fun applyStyleSkipsMissingLayersSafely() {
        val recorder = RecordingStyleLayerMutator()
        recorder.missingLayers.add("building-3d")
        MapFlatPresentationPolicy.applyToStyle(mutator = recorder, enabled = true)
        assertFalse(recorder.calls.any { it.contains("building-3d") })
    }

    @Test
    fun mapViewFactoryRequestsTextureModeWhenFlat() {
        val flat = MapLibreMapViewFactory.optionsSpec(flatPresentation = true)
        assertTrue(flat.textureMode)
        assertFalse(flat.renderSurfaceOnTop)

        val legacy = MapLibreMapViewFactory.optionsSpec(flatPresentation = false)
        assertFalse(legacy.textureMode)
    }

    @Test
    fun settingsHomeRemountStillFreshUnderFlatPolicy() {
        assertTrue(PrimaryNavigation.remountsMapHomeFresh)
        val command = PrimaryNavigation.commandFor(
            destination = TruckiePrimaryDestination.HOME,
            fromRoute = TruckieRoutes.SETTINGS,
            mapHomeEnabled = true,
        )
        assertTrue(command.remountsDestinationFresh)
        assertTrue(MapFlatPresentationCatalog.disablesNavHostCrossfade)
        assertTrue(MapFlatPresentationCatalog.singleMapViewPath)
    }

    private class RecordingStyleLayerMutator : StyleLayerMutator {
        val calls = mutableListOf<String>()
        val missingLayers = mutableSetOf<String>()

        override fun hasLayer(layerId: String): Boolean = layerId !in missingLayers

        override fun setVisibility(layerId: String, visible: Boolean) {
            calls += "visibility:$layerId:${if (visible) "visible" else "none"}"
        }

        override fun setMinZoom(layerId: String, minZoom: Double) {
            calls += "minZoom:$layerId:$minZoom"
        }
    }
}
