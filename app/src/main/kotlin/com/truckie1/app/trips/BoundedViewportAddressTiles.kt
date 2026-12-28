package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import kotlin.math.cos

/**
 * Viewport G-NAF tile requests stay limited to a nearby map span.
 *
 * A zoomed-out or wide pan can cover Australia and intersect the published
 * national tile catalog. When [FLAG_KEY] is on, those wide views request no
 * tiles. Nearby pan, first-run 250 km, route corridors, travel, and a missing
 * verified address keep their own selection paths.
 *
 * Defaults **on**. Gherkin: features/bounded_viewport_address_tiles.feature
 */
object BoundedViewportAddressTiles {
    const val FLAG_KEY: String = FlagKeys.BOUNDED_VIEWPORT_ADDRESS_TILES
    const val DEFAULT_ENABLED: Boolean = true

    /** Viewport north-south or east-west span above this is a wide view. */
    const val MAX_SPAN_KM: Double = TiledAddressPackCatalog.RADIUS_KM

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    fun isWideViewport(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
        maxSpanKm: Double = MAX_SPAN_KM,
    ): Boolean {
        if (maxLat < minLat || maxLon < minLon) return true
        val latSpanKm = (maxLat - minLat) * AddressTileGrid.KM_PER_DEG_LAT
        val midLatRad = Math.toRadians((minLat + maxLat) / 2.0)
        val lonSpanKm = (maxLon - minLon) * AddressTileGrid.KM_PER_DEG_LAT * cos(midLatRad)
        return latSpanKm > maxSpanKm || lonSpanKm > maxSpanKm
    }

    /**
     * Missing tile ids for a map viewport. Wide views return empty when the
     * flag is on. Flag off keeps every missing tile that intersects the view.
     */
    fun tileIdsToRequest(
        flags: FeatureFlags,
        catalog: AddressTileCatalog,
        installedTileIds: Set<String>,
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ): List<String> {
        if (isEnabled(flags) && isWideViewport(minLat, minLon, maxLat, maxLon)) {
            return emptyList()
        }
        return AddressTileSelector.missingTiles(
            needed = AddressTileSelector.tilesInViewport(
                catalog,
                minLat,
                minLon,
                maxLat,
                maxLon,
            ),
            installedTileIds = installedTileIds,
        ).map { it.tileId }
    }
}
