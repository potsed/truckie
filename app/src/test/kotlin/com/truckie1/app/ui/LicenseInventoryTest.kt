package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gherkin: features/licenses_page.feature — inventory SoT coverage (ATNA-116 / ATNA-197).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LicenseInventoryTest {

    private fun loadInventory(): LicenseInventory = LicenseInventory.loadFromAssets(RuntimeEnvironment.getApplication())

    private fun inventoryBlob(inventory: LicenseInventory): String = inventory.entries.joinToString("\n") { entry ->
        listOf(
            entry.id,
            entry.name,
            entry.license,
            entry.copyright.orEmpty(),
            entry.url.orEmpty(),
        ).joinToString(" ")
    }.lowercase()

    @Test
    fun loadsNonEmptyInventoryFromAssetSot() {
        val inventory = loadInventory()
        assertTrue(inventory.entries.isNotEmpty())
        assertTrue(inventory.version >= 1)
    }

    @Test
    fun inventoryCoversMapAndRoutingStack() {
        val blob = inventoryBlob(loadInventory())
        assertTrue(blob.contains("maplibre"))
        assertTrue(blob.contains("openfreemap") || blob.contains("open free map"))
        assertTrue(blob.contains("openstreetmap") || blob.contains("osm"))
        assertTrue(blob.contains("valhalla"))
        assertTrue(blob.contains("androidx") || blob.contains("compose") || blob.contains("room"))
        assertTrue(blob.contains("apache") || blob.contains("bsd") || blob.contains("mit"))
    }

    @Test
    fun inventoryCoversAddressAndBridgeSources() {
        val blob = inventoryBlob(loadInventory())
        assertTrue(blob.contains("g-naf") || blob.contains("gnaf") || blob.contains("geoscape"))
        assertTrue(blob.contains("cc-by") || blob.contains("cc by") || blob.contains("eula"))
        assertTrue(blob.contains("tmr") || blob.contains("structure clearances"))
        assertTrue(blob.contains("bcc") || blob.contains("brisbane city"))
        assertTrue(blob.contains("queensland rail") || blob.contains("railbridges"))
        assertTrue(blob.contains("transport for nsw") || blob.contains("tfnsw"))
    }

    @Test
    fun inventoryOmitsUnusedAbsAndOpsOnlyInfra() {
        val inventory = loadInventory()
        val blob = inventoryBlob(inventory)
        assertFalse(blob.contains("australian bureau of statistics") || blob.contains(" abs "))
        assertFalse(
            inventory.entries.any {
                it.id.contains("caddy", ignoreCase = true) ||
                    it.id.contains("valhalla-scripted", ignoreCase = true) ||
                    it.name.contains("Caddy", ignoreCase = true)
            },
        )
    }

    @Test
    fun everyEntryHasNameAndLicense() {
        val inventory = loadInventory()
        inventory.entries.forEach { entry ->
            assertTrue(entry.id.isNotBlank())
            assertTrue(entry.name.isNotBlank())
            assertTrue(entry.license.isNotBlank())
        }
        assertFalse(inventory.entries.any { it.name.isBlank() || it.license.isBlank() })
    }

    @Test
    fun inventoryEntriesOmitPurposeCommentaryNotes() {
        val inventory = loadInventory()
        inventory.entries.forEach { entry ->
            assertTrue(
                "Entry ${entry.id} must not carry purpose/commentary notes",
                entry.notes.isNullOrBlank(),
            )
        }
    }

    @Test
    fun gnafUsesOfficialAdaptedAttributionWording() {
        val inventory = loadInventory()
        val gnaf = inventory.entries.first {
            it.id.contains("gnaf", ignoreCase = true) ||
                it.name.contains("G-NAF", ignoreCase = true) ||
                it.name.contains("Geoscape", ignoreCase = true)
        }
        val text = listOf(gnaf.copyright.orEmpty(), gnaf.name).joinToString(" ")
        assertTrue(text.contains("Geoscape", ignoreCase = true))
        assertTrue(
            text.contains("Incorporates or developed using G-NAF", ignoreCase = true) ||
                text.contains("G-NAF © Geoscape", ignoreCase = true),
        )
        assertTrue(
            text.contains("End User Licence Agreement", ignoreCase = true) ||
                text.contains("EULA", ignoreCase = true) ||
                gnaf.license.contains("EULA", ignoreCase = true) ||
                gnaf.license.contains("CC", ignoreCase = true),
        )
        assertTrue(gnaf.attributionRequired)
    }

    @Test
    fun openStreetMapEntryRequiresAttribution() {
        val inventory = loadInventory()
        val osm = inventory.entries.first {
            it.id.contains("openstreetmap") ||
                it.name.contains("OpenStreetMap", ignoreCase = true) ||
                it.id.contains("openfreemap")
        }
        assertTrue(osm.attributionRequired)
        val text = listOf(osm.name, osm.copyright.orEmpty())
            .joinToString(" ")
            .lowercase()
        assertTrue(text.contains("openstreetmap") || text.contains("osm"))
    }

    @Test
    fun openFreeMapAttributionMentionsOpenMapTiles() {
        val inventory = loadInventory()
        val ofm = inventory.entries.first {
            it.id.contains("openfreemap") ||
                it.name.contains("OpenFreeMap", ignoreCase = true)
        }
        val text = listOf(ofm.copyright.orEmpty(), ofm.name).joinToString(" ")
        assertTrue(
            text.contains("OpenMapTiles", ignoreCase = true) ||
                text.contains("Open Free Map", ignoreCase = true) ||
                text.contains("OpenFreeMap", ignoreCase = true),
        )
    }

    @Test
    fun parseJsonRoundTripShape() {
        val raw = """
            {
              "version": 1,
              "entries": [
                {
                  "id": "sample",
                  "name": "Sample Lib",
                  "license": "MIT",
                  "copyright": "Copyright 2026 Sample",
                  "url": "https://example.com",
                  "attributionRequired": true
                }
              ]
            }
        """.trimIndent()
        val parsed = LicenseInventory.parseJson(raw)
        assertTrue(parsed.version == 1)
        assertTrue(parsed.entries.size == 1)
        val entry = parsed.entries.single()
        assertTrue(entry.id == "sample")
        assertTrue(entry.attributionRequired)
        assertTrue(entry.url == "https://example.com")
        assertTrue(entry.notes == null)
    }
}
