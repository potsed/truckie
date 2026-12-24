package com.truckie1.app.trips

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local G-NAF SQLite / bootstrap suggest surface used by [OwnedAddressAutocomplete].
 * Extracted so unit tests can assert the IO dispatcher hop without a real DB.
 */
interface AddressPackSqliteSuggest {
    fun suggest(query: String, limit: Int = AddressPackIndex.DEFAULT_LIMIT): List<AddressSuggestion>
    fun importedStates(): Set<String>

    /**
     * True when G-NAF rows are on device. State packs write [importedStates];
     * tiled packs write tile_meta only — both count as coverage.
     */
    fun hasImportedCoverage(): Boolean = importedStates().isNotEmpty()
}

/**
 * G-NAF owned-pack SoT autocomplete (ATNA-111 / ATNA-146).
 *
 * Full AU state packs and tiled packs live in [AddressPackSqliteStore].
 * Tile import writes tile_meta, not state_meta. Bootstrap sample is
 * dogfood-only until import finishes — street-only sample hits must not lock
 * out Nominatim typeahead. When SQLite has imported states or tiles,
 * pack/SQLite hits are exclusive SoT; Nominatim remains typeahead on miss only.
 *
 * [suggest] hops to [ioDispatcher] before blocking SQLite / in-memory pack
 * work (Project Butter) so Compose LaunchedEffect never owns the query on main.
 * Nominatim already hops IO internally.
 *
 * Gherkin: features/owned_au_address_pack.feature
 */
class OwnedAddressAutocomplete(
    private val nominatim: AddressAutocomplete,
    private val pack: AddressPackIndex,
    private val sqlite: AddressPackSqliteSuggest? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AddressAutocomplete {

    override suspend fun suggest(query: String): List<AddressSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return withContext(ioDispatcher) {
            val sqliteHits = sqlite?.suggest(trimmed).orEmpty()
            if (sqliteHits.isNotEmpty()) {
                return@withContext sqliteHits
            }
            // Imported AU slices or tiles are the SoT index — miss → Nominatim typeahead only.
            if (sqlite != null && sqlite.hasImportedCoverage()) {
                return@withContext nominatim.suggest(trimmed)
            }

            val premise = AddressPremiseParser.parse(trimmed)
            val packHits = pack.suggest(trimmed)
            // Premise-precise bootstrap hits (unit/house) are usable before full import.
            if (packHits.isNotEmpty() && premise.hasPremise) {
                return@withContext packHits
            }
            // Street-only / partial against the tiny sample must not degrade typeahead.
            val nominatimHits = nominatim.suggest(trimmed)
            if (nominatimHits.isNotEmpty()) {
                return@withContext nominatimHits
            }
            packHits
        }
    }
}
