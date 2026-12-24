package com.truckie1.app.trips

import kotlin.math.max
import kotlin.math.min

/**
 * Pure tile selection for first-run disk, route corridor, and map viewport.
 *
 * Gherkin: features/tiled_address_pack_selection.feature
 */
object AddressTileSelector {
    fun firstRunTiles(
        catalog: AddressTileCatalog,
        location: GeoPoint?,
        radiusKm: Double = TiledAddressPackCatalog.RADIUS_KM,
    ): List<AddressTileSpec> {
        val center = location ?: NearestAddressPackCatalog.DEFAULT_LOCATION
        return tilesWithinRadius(catalog, center, radiusKm)
    }

    fun tilesWithinRadius(
        catalog: AddressTileCatalog,
        center: GeoPoint,
        radiusKm: Double,
    ): List<AddressTileSpec> = catalog.tiles.filter { bboxIntersectsDisk(it, center, radiusKm) }

    fun tilesAlongCorridor(
        catalog: AddressTileCatalog,
        points: List<GeoPoint>,
        corridorKm: Double,
    ): List<AddressTileSpec> {
        if (points.isEmpty()) return emptyList()
        return catalog.tiles.filter { tile ->
            bboxIntersectsCorridor(tile, points, corridorKm)
        }
    }

    fun tilesInViewport(
        catalog: AddressTileCatalog,
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ): List<AddressTileSpec> = catalog.tiles.filter { tile ->
        tile.minLat <= maxLat &&
            tile.maxLat >= minLat &&
            tile.minLon <= maxLon &&
            tile.maxLon >= minLon
    }

    fun missingTiles(
        needed: List<AddressTileSpec>,
        installedTileIds: Set<String>,
    ): List<AddressTileSpec> {
        val installed = installedTileIds.map { it.trim() }.toSet()
        return needed.filter { it.tileId !in installed }
    }

    fun aggregateBytes(tiles: List<AddressTileSpec>): Long? {
        if (tiles.isEmpty()) return null
        var sum = 0L
        for (tile in tiles) {
            val bytes = tile.bytes ?: return null
            sum += bytes
        }
        return sum.takeIf { it > 0L }
    }

    fun bboxIntersectsDisk(
        tile: AddressTileSpec,
        center: GeoPoint,
        radiusKm: Double,
    ): Boolean {
        val closestLat = center.lat.coerceIn(tile.minLat, tile.maxLat)
        val closestLon = center.lon.coerceIn(tile.minLon, tile.maxLon)
        return AddressPackImportOrder.haversineKm(center, GeoPoint(closestLat, closestLon)) <= radiusKm
    }

    private fun bboxIntersectsCorridor(
        tile: AddressTileSpec,
        points: List<GeoPoint>,
        corridorKm: Double,
    ): Boolean {
        for (point in points) {
            if (bboxIntersectsDisk(tile, point, corridorKm)) return true
        }
        for (i in 0 until points.lastIndex) {
            if (segmentNearBbox(points[i], points[i + 1], tile, corridorKm)) return true
        }
        return false
    }

    private fun segmentNearBbox(
        a: GeoPoint,
        b: GeoPoint,
        tile: AddressTileSpec,
        corridorKm: Double,
    ): Boolean {
        val steps = 8
        for (i in 0..steps) {
            val t = i.toDouble() / steps
            val sample = GeoPoint(
                lat = a.lat + (b.lat - a.lat) * t,
                lon = a.lon + (b.lon - a.lon) * t,
            )
            if (bboxIntersectsDisk(tile, sample, corridorKm)) return true
        }
        val padLat = corridorKm / AddressTileGrid.KM_PER_DEG_LAT
        val padLon = corridorKm / (AddressTileGrid.KM_PER_DEG_LAT * 0.7)
        val minLat = min(a.lat, b.lat) - padLat
        val maxLat = max(a.lat, b.lat) + padLat
        val minLon = min(a.lon, b.lon) - padLon
        val maxLon = max(a.lon, b.lon) + padLon
        return tile.minLat <= maxLat &&
            tile.maxLat >= minLat &&
            tile.minLon <= maxLon &&
            tile.maxLon >= minLon
    }
}
