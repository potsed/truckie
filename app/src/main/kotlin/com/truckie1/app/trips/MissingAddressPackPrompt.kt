package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags

/**
 * Minimal prompt when a verified address needs a state pack that is not
 * installed yet (ATNA-176). Same flag as nearest-pack-only.
 *
 * Gherkin: features/nearest_address_pack_only.feature
 */
object MissingAddressPackPrompt {
    const val TEST_TAG: String = "missing_address_pack_prompt"
    const val ACTION_TEST_TAG: String = "missing_address_pack_download"

    val TITLE: String = NearestAddressPackCatalog.MISSING_PACK_PROMPT_TITLE
    val ACTION_LABEL: String = NearestAddressPackCatalog.MISSING_PACK_PROMPT_ACTION

    fun shouldOffer(flags: FeatureFlags): Boolean = NearestAddressPackCatalog.shouldOfferOnDemandPacks(flags)

    /**
     * Covering state for a verified suggestion (no border buffer) — the pack
     * required for premise G-NAF hits at that coordinate.
     */
    fun coveringStateFor(lat: Double, lon: Double): String? {
        val covering = NearestAddressPackSelector.selectStates(
            location = GeoPoint(lat, lon),
            flags = AlwaysOnNearestFlags,
            bufferKm = 0.0,
        )
        return covering.firstOrNull()
    }

    fun missingStateForSuggestion(
        suggestion: AddressSuggestion,
        installedStates: Set<String>,
        flags: FeatureFlags,
    ): String? {
        if (!shouldOffer(flags)) return null
        val lat = suggestion.latitude ?: return null
        val lon = suggestion.longitude ?: return null
        val state = coveringStateFor(lat, lon) ?: return null
        val installed = installedStates.map { it.trim().uppercase() }.toSet()
        return state.takeIf { it !in installed }
    }

    fun messageFor(state: String): String = NearestAddressPackSelector.promptMessage(state)

    fun missingTileForSuggestion(
        suggestion: AddressSuggestion,
        catalog: AddressTileCatalog?,
        installedTileIds: Set<String>,
        flags: FeatureFlags,
    ): String? {
        if (!TiledAddressPackCatalog.isEnabled(flags) || catalog == null) return null
        val lat = suggestion.latitude ?: return null
        val lon = suggestion.longitude ?: return null
        val tileId = AddressTileGrid.tileIdFor(lat, lon)
        if (catalog.tile(tileId) == null) return null
        return tileId.takeIf { it !in installedTileIds }
    }

    const val TILE_PROMPT_MESSAGE: String = "Download address data for this area."

    /** Forces nearest-pack selection path for covering-only lookups. */
    private object AlwaysOnNearestFlags : FeatureFlags {
        override fun isEnabled(key: String): Boolean = key == NearestAddressPackCatalog.FLAG_KEY ||
            key == OwnedAddressPack.FLAG_KEY
    }
}
