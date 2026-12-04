package com.truckie1.app.trips

/**
 * Merge a G-NAF **state slice** into an AU (or multi-state) pack.
 *
 * Same dataset only — never blends non-G-NAF sources. Rows for the incoming
 * state are replaced; other states are retained. One search path remains
 * [AddressPackIndex] over the merged address list.
 *
 * Gherkin: features/owned_au_address_pack.feature (ATNA-115)
 */
object AddressPackMerge {

    fun mergeStateSlice(base: AddressPack, stateSlice: AddressPack): AddressPack {
        val state = stateSlice.manifest.region.trim().uppercase()
        require(OwnedAddressPack.isValidPackRegion(state) && state != OwnedAddressPack.REGION) {
            "State slice region must be an AU state, got ${stateSlice.manifest.region}"
        }
        require(stateSlice.addresses.all { it.state.equals(state, ignoreCase = true) }) {
            "State slice addresses must all be $state"
        }
        val retained = base.addresses.filterNot { it.state.equals(state, ignoreCase = true) }
        val mergedAddresses = retained + stateSlice.addresses
        val version = when {
            AddressPackVersions.isNewer(stateSlice.manifest.version, base.manifest.version) ->
                stateSlice.manifest.version
            else -> base.manifest.version
        }
        return AddressPack(
            manifest = base.manifest.copy(
                region = OwnedAddressPack.REGION,
                version = version,
                recordCount = mergedAddresses.size,
                downloadUrl = stateSlice.manifest.downloadUrl ?: base.manifest.downloadUrl,
                source = stateSlice.manifest.source,
                generatedAt = stateSlice.manifest.generatedAt,
            ),
            addresses = mergedAddresses,
            source = AddressPackSource.CACHE,
        )
    }
}
