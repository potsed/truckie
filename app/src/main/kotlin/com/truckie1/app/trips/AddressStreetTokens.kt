package com.truckie1.app.trips

/**
 * Normalises AU street tokens so "St" matches "Street", "Rd" → "Road", etc.
 * Used by G-NAF pack / SQLite search (one G-NAF path).
 */
object AddressStreetTokens {
    private val expansions: Map<String, String> = mapOf(
        "st" to "street",
        "rd" to "road",
        "ave" to "avenue",
        "av" to "avenue",
        "dr" to "drive",
        "ct" to "court",
        "pl" to "place",
        "blvd" to "boulevard",
        "ln" to "lane",
        "cres" to "crescent",
        "pde" to "parade",
        "cct" to "circuit",
        "tce" to "terrace",
        "cl" to "close",
        "hwy" to "highway",
    )

    /** Expanded street-type words — too generic alone to score a hit. */
    val streetTypeWords: Set<String> = expansions.values.toSet() + expansions.keys

    fun expand(token: String): String {
        val t = token.lowercase().trim().trimEnd('.')
        return expansions[t] ?: t
    }

    /** Tokens for LIKE / scoring, with abbreviations expanded. */
    fun queryTokens(raw: String, max: Int = 6): List<String> =
        raw.lowercase()
            .split(Regex("\\s+"))
            .map { it.trim().trimEnd(',') }
            .filter { it.length >= 2 }
            .map { expand(it) }
            .distinct()
            .take(max)

    fun streetMatches(addressStreet: String, queryStreetName: String): Boolean {
        val addr = addressStreet.lowercase()
        val query = queryStreetName.lowercase().trim()
        if (addr.contains(query)) return true
        val qExpanded = query.split(Regex("\\s+")).joinToString(" ") { expand(it) }
        if (addr.contains(qExpanded)) return true
        val first = expand(query.substringBefore(" "))
        return first.length >= 2 && addr.contains(first)
    }

    /** Extra searchable aliases so "st" finds rows indexed as "street". */
    fun searchAliases(street: String): String {
        val parts = street.lowercase().split(Regex("\\s+"))
        val aliases = parts.mapNotNull { part ->
            expansions.entries.firstOrNull { it.value == part }?.key
        }
        return aliases.joinToString(" ")
    }
}
