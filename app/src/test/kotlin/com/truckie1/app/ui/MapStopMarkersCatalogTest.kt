package com.truckie1.app.ui

import android.graphics.Color
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.InMemoryVehicleProfileRepository
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Gherkin: features/map_stop_markers.feature — ff_stop_markers on MapLibre home.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MapStopMarkersCatalogTest {

    @Test
    fun stopMarkersFlagKeyIsFfStopMarkers() {
        assertEquals("ff_stop_markers", FlagKeys.STOP_MARKERS)
        assertEquals(FlagKeys.STOP_MARKERS, MapStopMarkersCatalog.FLAG_KEY)
        val flags = LocalFeatureFlags()
        assertFalse(flags.isEnabled(FlagKeys.STOP_MARKERS))
        flags.setEnabled(FlagKeys.STOP_MARKERS, true)
        assertTrue(flags.isEnabled(FlagKeys.STOP_MARKERS))
    }

    @Test
    fun gatedByFlagAndMapHome() {
        val off = LocalFeatureFlags()
        assertFalse(MapStopMarkersCatalog.isEnabled(off))
        assertFalse(MapStopMarkersCatalog.shouldShow(off, mapHomeEnabled = true))
        assertFalse(
            MapStopMarkersCatalog.shouldShow(
                LocalFeatureFlags(mapOf(FlagKeys.STOP_MARKERS to true)),
                mapHomeEnabled = false,
            ),
        )
        val on = LocalFeatureFlags(mapOf(FlagKeys.STOP_MARKERS to true))
        assertTrue(MapStopMarkersCatalog.isEnabled(on))
        assertTrue(MapStopMarkersCatalog.shouldShow(on, mapHomeEnabled = true))
    }

    @Test
    fun usesStyleSymbolLayerNotAnnotationOrDeprecatedMarkerApi() {
        assertTrue(MapStopMarkersCatalog.USES_STYLE_SYMBOL_LAYER)
        assertTrue(MapStopMarkersCatalog.USES_NUMBERED_SPRITE_ICONS)
        assertFalse(MapStopMarkersCatalog.STOP_SYMBOL_LAYER_USES_TEXT_FIELD)
        assertFalse(MapStopMarkersCatalog.USES_SYMBOL_MANAGER)
        assertFalse(MapStopMarkersCatalog.USES_DEPRECATED_MARKER_API)
        assertTrue(MapStopMarkersCatalog.USES_SHARED_STYLE_OVERLAY_BIND_PATH)
        assertTrue(MapStopMarkersCatalog.SHARES_STYLE_LIFECYCLE_WITH_BRIDGES)
        assertTrue(MapSymbolBind.sharesPathWithBridgeAndStopMarkers)
        // Stop index is sprite-baked — stop layer does not need OpenFreeMap glyphs.
        assertFalse(MapStopMarkersCatalog.REQUIRES_OPEN_FREE_MAP_COMPATIBLE_TEXT_FONT)
    }

    @Test
    fun pickupAndDropOffUseDistinctIcons() {
        assertEquals(
            MapStopMarkersCatalog.ICON_PICKUP,
            MapStopMarkersCatalog.iconIdFor(StopKind.PICKUP_LOAD),
        )
        assertEquals(
            MapStopMarkersCatalog.ICON_DROPOFF,
            MapStopMarkersCatalog.iconIdFor(StopKind.DROP_OFF_UNLOAD),
        )
        assertEquals(
            "truckie_stop_pickup_1",
            MapStopMarkersCatalog.iconIdFor(StopKind.PICKUP_LOAD, 1),
        )
        assertEquals(
            "truckie_stop_dropoff_2",
            MapStopMarkersCatalog.iconIdFor(StopKind.DROP_OFF_UNLOAD, 2),
        )
        assertEquals(
            MapStopMarkersCatalog.ICON_START,
            MapStopMarkersCatalog.iconIdFor(StopKind.START),
        )
        assertEquals(
            MapStopMarkersCatalog.ICON_END,
            MapStopMarkersCatalog.iconIdFor(StopKind.END),
        )
        assertNotEquals(
            MapStopMarkersCatalog.ICON_PICKUP,
            MapStopMarkersCatalog.ICON_DROPOFF,
        )
        assertNotEquals(
            MapStopMarkersCatalog.PICKUP_COLOR_HEX,
            MapStopMarkersCatalog.DROPOFF_COLOR_HEX,
        )
    }

    @Test
    fun createsDistinctNonEmptyPickupAndDropOffBitmaps() {
        val pickup = MapStopMarkersCatalog.createStopMarkerBitmap(
            sizePx = 48,
            kind = StopKind.PICKUP_LOAD,
            orderIndex = 1,
        )
        val dropoff = MapStopMarkersCatalog.createStopMarkerBitmap(
            sizePx = 48,
            kind = StopKind.DROP_OFF_UNLOAD,
            orderIndex = 2,
        )
        assertNotNull(pickup)
        assertNotNull(dropoff)
        assertEquals(48, pickup.width)
        assertEquals(48, dropoff.width)
        assertFalse(pickup.isRecycled)
        assertFalse(dropoff.isRecycled)
        // Robolectric Canvas may not rasterise fills — colour contract is the hex + icon ids.
        assertNotEquals(
            MapStopMarkersCatalog.PICKUP_COLOR_HEX,
            MapStopMarkersCatalog.DROPOFF_COLOR_HEX,
        )
        assertEquals(
            Color.parseColor("#0B6E4F"),
            Color.parseColor(MapStopMarkersCatalog.PICKUP_COLOR_HEX),
        )
        assertEquals(
            Color.parseColor("#1A4B7A"),
            Color.parseColor(MapStopMarkersCatalog.DROPOFF_COLOR_HEX),
        )
    }

    @Test
    fun mappableStopsRequireCoordinates() {
        val withCoords = RouteStop(
            id = "a",
            addressLabel = "A",
            latitude = -27.47,
            longitude = 153.02,
            kind = StopKind.PICKUP_LOAD,
        )
        val missing = RouteStop(
            id = "b",
            addressLabel = "B",
            kind = StopKind.DROP_OFF_UNLOAD,
        )
        val mapped = MapStopMarkersCatalog.mappableStops(listOf(withCoords, missing))
        assertEquals(1, mapped.size)
        assertEquals("a", mapped.single().id)
    }

    @Test
    fun demoAndRealStopsComeFromAppDataSource() {
        val today = LocalDate.of(2026, 11, 27)
        val realTour = ActiveTourSession()
        val real = RealAppDataSource(
            vehicles = InMemoryVehicleProfileRepository(),
            tour = realTour,
        )
        val demo = DemoAppDataSource.create(today = today)
        val flags = LocalFeatureFlags(mapOf(FlagKeys.STOP_MARKERS to true))
        val dual = DualModeAppDataSource(real = real, demo = demo, flags = flags)

        assertTrue(MapStopMarkersCatalog.stopsFrom(dual).isEmpty())
        assertTrue(ActiveTourCatalog.sharesSingleTour(real))
        assertTrue(ActiveTourCatalog.sharesSingleTour(demo))

        flags.setEnabled(FlagKeys.DEMO_MODE, true)
        val demoStops = MapStopMarkersCatalog.stopsFrom(dual)
        assertEquals(7, demoStops.size)
        assertEquals(2, demoStops.count { it.kind == StopKind.PICKUP_LOAD })
        // Daniel SEQ seed (ATNA-128): 2 pickups + 5 drop-offs.
        assertEquals(5, demoStops.count { it.kind == StopKind.DROP_OFF_UNLOAD })
        assertTrue(demoStops.all { it.latitude != null && it.longitude != null })

        flags.setEnabled(FlagKeys.DEMO_MODE, false)
        assertTrue(MapStopMarkersCatalog.stopsFrom(dual).isEmpty())

        val seeded = DemoDataset.buildRoute(today = today)
        realTour.replaceActive(seeded)
        val realStops = MapStopMarkersCatalog.stopsFrom(dual)
        assertEquals(7, realStops.size)
        assertEquals(seeded.stops.map { it.id }, realStops.map { it.id })
    }

    @Test
    fun satellitePeekNotInScope() {
        assertFalse(MapStopMarkersCatalog.IMPLEMENTS_SATELLITE_PEEK)
    }
}
