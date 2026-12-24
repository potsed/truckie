package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags

data class TiledAddressPackPlan(
    val useTiles: Boolean,
    val tileIds: List<String>,
    val tiles: List<AddressTileSpec>,
    val stateSpecs: List<OwnedAddressPack.StatePackSpec>,
    val bytesTotal: Long?,
)

/**
 * Chooses tiled first-run vs whole-state packs.
 * Catalog miss or flag off keeps the current state-pack path.
 */
object TiledAddressPackPlanner {
    fun planFirstRun(
        flags: FeatureFlags,
        catalog: AddressTileCatalog?,
        location: GeoPoint?,
        catalogAvailable: Boolean,
        extraTileIds: Collection<String> = emptyList(),
    ): TiledAddressPackPlan {
        val loaded = catalog
        val tiled = TiledAddressPackCatalog.isEnabled(flags) &&
            catalogAvailable &&
            loaded != null &&
            loaded.tiles.isNotEmpty()
        if (!tiled) {
            val specs = NearestAddressPackSelector.selectSpecs(
                location = location,
                flags = flags,
            )
            return TiledAddressPackPlan(
                useTiles = false,
                tileIds = emptyList(),
                tiles = emptyList(),
                stateSpecs = specs,
                bytesTotal = OwnedAddressPack.aggregateCompressedBytes(specs),
            )
        }
        val readyCatalog = checkNotNull(loaded)
        val first = AddressTileSelector.firstRunTiles(readyCatalog, location)
        val extra = extraTileIds.mapNotNull { readyCatalog.tile(it) }
        val tiles = (first + extra).distinctBy { it.tileId }
        return TiledAddressPackPlan(
            useTiles = true,
            tileIds = tiles.map { it.tileId },
            tiles = tiles,
            stateSpecs = emptyList(),
            bytesTotal = AddressTileSelector.aggregateBytes(tiles),
        )
    }
}
