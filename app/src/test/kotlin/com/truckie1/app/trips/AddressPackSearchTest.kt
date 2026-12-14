package com.truckie1.app.trips

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Full-AU G-NAF pack search: units, ranges, street-only, abbreviations.
 * Gherkin: features/owned_au_address_pack.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackSearchTest {

    private val source = AddressSource(
        name = "Geoscape G-NAF",
        url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
        retrievedAt = "2026-12-04",
    )

    private val unit21 = AddressPackRecord(
        id = "GAQLD163067541",
        lat = -27.25532783,
        lon = 152.99620218,
        formatted = "U21 1-31 Elsie Street Kallangur QLD 4503",
        number = "1-31",
        street = "Elsie Street",
        locality = "Kallangur",
        state = "QLD",
        postcode = "4503",
        precision = AddressPrecisionLevel.UNIT,
        source = source,
        unit = "21",
        gnafPid = "GAQLD163067541",
    )

    private val unit10 = unit21.copy(
        id = "GAQLD163067529",
        formatted = "U10 1-31 Elsie Street Kallangur QLD 4503",
        unit = "10",
        gnafPid = "GAQLD163067529",
        lat = -27.25526883,
        lon = 152.99539933,
    )

    private val queen10 = AddressPackRecord(
        id = "GAQLD100000010",
        lat = -27.4705,
        lon = 153.0251,
        formatted = "10 Queen Street Brisbane City QLD 4000",
        number = "10",
        street = "Queen Street",
        locality = "Brisbane City",
        state = "QLD",
        postcode = "4000",
        precision = AddressPrecisionLevel.HOUSE,
        source = source,
        gnafPid = "GAQLD100000010",
    )

    private val brandl61 = AddressPackRecord(
        id = "GAQLD100000061",
        lat = -27.5790,
        lon = 153.1010,
        formatted = "61 Brandl Street Eight Mile Plains QLD 4113",
        number = "61",
        street = "Brandl Street",
        locality = "Eight Mile Plains",
        state = "QLD",
        postcode = "4113",
        precision = AddressPrecisionLevel.HOUSE,
        source = source,
        gnafPid = "GAQLD100000061",
    )

    private val index = AddressPackIndex(listOf(unit21, unit10, queen10, brandl61))

    @Test
    fun unitFlatQueryFindsExactUnit() {
        val hits = index.suggest("U21 1-31 Elsie Street Kallangur")
        assertEquals("GAQLD163067541", hits.first().placeId)
        assertEquals(-27.25532783, hits.first().latitude!!, 1e-8)
    }

    @Test
    fun houseRangeQueryMatchesComplex() {
        val hits = index.suggest("1-31 Elsie Street Kallangur")
        assertTrue(hits.any { it.placeId == "GAQLD163067541" })
        assertTrue(hits.any { it.placeId == "GAQLD163067529" })
    }

    @Test
    fun streetOnlyPartialQueryReturnsStreetMatches() {
        val hits = index.suggest("Elsie Street Kallangur")
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { it.label.contains("Elsie", ignoreCase = true) })
        assertFalse(hits.any { it.label.contains("Queen", ignoreCase = true) })
    }

    @Test
    fun streetAbbreviationMatchesFullStreetName() {
        val hits = index.suggest("10 Queen St Brisbane")
        assertTrue("expected Queen Street house from St abbreviation", hits.isNotEmpty())
        assertEquals("GAQLD100000010", hits.first().placeId)
    }

    @Test
    fun sqliteSearchCoversUnitsRangesAndAbbreviations() {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(context, dbName = "gnaf_search_${System.nanoTime()}.db")
        val json = """
            {
              "manifest": {
                "region": "QLD",
                "version": "1.0.0",
                "generatedAt": "2026-12-04",
                "schemaVersion": 1,
                "recordCount": 4,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [
                ${rowJson(unit21)},
                ${rowJson(unit10)},
                ${rowJson(queen10)},
                ${rowJson(brandl61)}
              ]
            }
        """.trimIndent().toByteArray()
        assertEquals(4, store.importStateJson("QLD", "1.0.0", json))

        val u21 = store.suggest("U21 1-31 Elsie Street Kallangur")
        assertEquals("GAQLD163067541", u21.first().placeId)

        val range = store.suggest("1-31 Elsie Street")
        assertTrue(range.any { it.placeId == "GAQLD163067541" })

        val streetOnly = store.suggest("Elsie Street Kallangur")
        assertTrue(streetOnly.isNotEmpty())

        val abbrev = store.suggest("10 Queen St Brisbane")
        assertEquals("GAQLD100000010", abbrev.first().placeId)

        val brandl = store.suggest("61 Brandl Street Eight Mile Plains")
        assertEquals("GAQLD100000061", brandl.first().placeId)
        store.close()
    }

    @Test
    fun bootstrapStreetOnlyDoesNotBlockNominatimTypeahead() = runBlocking {
        val nominatimHit = AddressSuggestion(
            label = "Elsie Street, Kallangur QLD 4503, Australia",
            placeId = "nom-elsie",
            latitude = -27.2543,
            longitude = 152.9958,
            precision = AddressPrecision.STREET,
            source = "nominatim",
        )
        val sampleOnly = AddressPackIndex(listOf(unit21, unit10))
        val autocomplete = OwnedAddressAutocomplete(
            nominatim = AddressAutocomplete { listOf(nominatimHit) },
            pack = sampleOnly,
            sqlite = null,
        )
        // Street-only against bootstrap sample must not exclusively lock Nominatim out.
        val suggestions = autocomplete.suggest("Elsie Street Kallangur")
        assertTrue(
            "expected Nominatim typeahead when sample only has street-only lock-in risk",
            suggestions.any { it.placeId == "nom-elsie" },
        )
    }

    @Test
    fun statePackSpecsCoverAllAustralia() {
        val specs = OwnedAddressPack.statePackSpecs()
        assertEquals(
            listOf("ACT", "NSW", "NT", "QLD", "SA", "TAS", "VIC", "WA"),
            specs.map { it.state },
        )
        assertTrue(specs.all { it.coverage == AddressPackCoverage.FULL })
        assertTrue(specs.all { it.downloadUrl.endsWith(".json.gz") })
    }

    @Test
    fun sqliteHitRemainsGnafSotOverNominatim() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(context, dbName = "gnaf_sot_${System.nanoTime()}.db")
        val json = """
            {
              "manifest": {
                "region": "QLD",
                "version": "1.0.0",
                "generatedAt": "2026-12-04",
                "schemaVersion": 1,
                "recordCount": 1,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [ ${rowJson(unit21)} ]
            }
        """.trimIndent().toByteArray()
        store.importStateJson("QLD", "1.0.0", json)
        val nominatimHit = AddressSuggestion(
            label = "Elsie Street, Kallangur",
            placeId = "street",
            latitude = -27.25,
            longitude = 152.99,
            precision = AddressPrecision.STREET,
            source = "nominatim",
        )
        val autocomplete = OwnedAddressAutocomplete(
            nominatim = AddressAutocomplete { listOf(nominatimHit) },
            pack = AddressPackIndex(emptyList()),
            sqlite = store,
        )
        val suggestions = autocomplete.suggest("U21 1-31 Elsie Street Kallangur")
        assertEquals("GAQLD163067541", suggestions.first().placeId)
        assertEquals(AddressPackIndex.SOURCE_ID, suggestions.first().source)
        store.close()
    }

    private fun rowJson(r: AddressPackRecord): String = """
        {
          "id": "${r.id}",
          "lat": ${r.lat},
          "lon": ${r.lon},
          "formatted": "${r.formatted}",
          "number": "${r.number}",
          "street": "${r.street}",
          "locality": "${r.locality}",
          "state": "${r.state}",
          "postcode": "${r.postcode}",
          "precision": "${r.precision.name.lowercase()}",
          ${r.unit?.let { """"unit": "$it",""" } ?: ""}
          "source": {
            "name": "Geoscape G-NAF",
            "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
            "retrievedAt": "2026-12-04"
          }
        }
    """.trimIndent()
}
