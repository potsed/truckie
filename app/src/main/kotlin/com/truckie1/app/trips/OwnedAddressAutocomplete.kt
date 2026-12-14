package com.truckie1.app.trips

/**
 * G-NAF owned-pack SoT autocomplete (ATNA-111 / ATNA-146).
 *
 * Full AU state packs live in [AddressPackSqliteStore]. Bootstrap sample is
 * dogfood-only until import finishes — street-only sample hits must not lock
 * out Nominatim typeahead. When SQLite has imported states, pack/SQLite hits
 * are exclusive SoT; Nominatim remains typeahead on miss only.
 *
 * Gherkin: features/owned_au_address_pack.feature
 */
class OwnedAddressAutocomplete(
    private val nominatim: AddressAutocomplete,
    private val pack: AddressPackIndex,
    private val sqlite: AddressPackSqliteStore? = null,
) : AddressAutocomplete {

    override suspend fun suggest(query: String): List<AddressSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val sqliteHits = sqlite?.suggest(trimmed).orEmpty()
        if (sqliteHits.isNotEmpty()) {
            return sqliteHits
        }
        // Imported AU slices are the SoT index — miss → Nominatim typeahead only.
        if (sqlite != null && sqlite.importedStates().isNotEmpty()) {
            return nominatim.suggest(trimmed)
        }

        val premise = AddressPremiseParser.parse(trimmed)
        val packHits = pack.suggest(trimmed)
        // Premise-precise bootstrap hits (unit/house) are usable before full import.
        if (packHits.isNotEmpty() && premise.hasPremise) {
            return packHits
        }
        // Street-only / partial against the tiny sample must not degrade typeahead.
        val nominatimHits = nominatim.suggest(trimmed)
        if (nominatimHits.isNotEmpty()) {
            return nominatimHits
        }
        return packHits
    }
}
