package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Tiled G-NAF pack distribution (ATNA-196).
 *
 * Fixed ~50 km grid. First install is a 250 km radius (500 km diameter).
 * No region or electorate labels. Flag off keeps whole-state packs.
 *
 * Gherkin: features/tiled_address_pack_catalog.feature
 */
object TiledAddressPackCatalog {
    const val FLAG_KEY: String = FlagKeys.TILED_ADDRESS_PACKS
    const val DEFAULT_ENABLED: Boolean = true

    /** Grid cell size in kilometres. */
    const val TILE_KM: Double = 50.0

    /** First-install disk radius (500 km diameter). */
    const val RADIUS_KM: Double = 250.0

    /** Route corridor buffer around the polyline. */
    const val CORRIDOR_KM: Double = 30.0

    const val TILE_SCHEME: String = "grid-50km"
    const val REMOTE_VERSION: String = OwnedAddressPack.REMOTE_VERSION
    const val RELEASE_TAG: String = "address-tiles-v$REMOTE_VERSION"
    const val MANIFEST_ASSET: String = "tile-manifest.json"

    const val MANIFEST_URL: String =
        "${OwnedAddressPack.REPO_URL}/releases/download/$RELEASE_TAG/$MANIFEST_ASSET"

    fun tileUrl(tileId: String, version: String = REMOTE_VERSION): String = "${OwnedAddressPack.REPO_URL}/releases/download/$RELEASE_TAG/" +
        "${tileId.trim()}-gnaf-$version.json.gz"

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
