package com.truckie1.app

import com.truckie1.app.trips.AddressTileGrid
import com.truckie1.app.trips.AddressTileSelector
import com.truckie1.app.trips.BoundedViewportAddressTiles
import com.truckie1.app.trips.GeoPoint
import com.truckie1.app.trips.TiledAddressPackCatalog

/**
 * Viewport / travel / route G-NAF tile requests.
 *
 * Automatic pan and travel stay blocked after Cancel. Route create may resume.
 *
 * Gherkin: features/cancel_pack_downloads.feature
 */
fun TruckieApp.packDownloadRequestTilesForViewport(
    minLat: Double,
    minLon: Double,
    maxLat: Double,
    maxLon: Double,
): Boolean {
    val catalog = cachedAddressTileCatalog() ?: return false
    val ids =
        BoundedViewportAddressTiles.tileIdsToRequest(
            flags = featureFlags,
            catalog = catalog,
            installedTileIds = addressTileSelectionStore.installedTileIds(),
            minLat = minLat,
            minLon = minLon,
            maxLat = maxLat,
            maxLon = maxLon,
        )
    return requestAddressPackTiles(ids, resumeAfterCancel = false)
}

fun TruckieApp.packDownloadRequestTilesForTravel(location: GeoPoint): Boolean {
    val catalog = cachedAddressTileCatalog() ?: return false
    val tileId = AddressTileGrid.tileIdFor(location.lat, location.lon)
    if (tileId == lastTravelTileId) return false
    lastTravelTileId = tileId
    val missing =
        AddressTileSelector.missingTiles(
            needed = AddressTileSelector.firstRunTiles(catalog, location),
            installedTileIds = addressTileSelectionStore.installedTileIds(),
        )
    val pending =
        missing.map { it.tileId }
            .filter { it !in addressTileSelectionStore.requestedTileIds() }
    return requestAddressPackTiles(pending, resumeAfterCancel = false)
}

fun TruckieApp.packDownloadRequestTilesForRoute(points: List<GeoPoint>): Boolean {
    val catalog = cachedAddressTileCatalog() ?: return false
    val missing =
        AddressTileSelector.missingTiles(
            needed =
            AddressTileSelector.tilesAlongCorridor(
                catalog = catalog,
                points = points,
                corridorKm = TiledAddressPackCatalog.CORRIDOR_KM,
            ),
            installedTileIds = addressTileSelectionStore.installedTileIds(),
        )
    return requestAddressPackTiles(missing.map { it.tileId })
}
