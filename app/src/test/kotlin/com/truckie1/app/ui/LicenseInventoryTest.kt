package com.truckie1.app.ui

import org.junit.Assert.assertEquals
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
        assertTrue(blob.contains("vicroads"))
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

    private fun entry(id: String): LicenseEntry = loadInventory().entries.single { it.id == id }

    @Test
    fun gnafPackSourceUsesOfficialAdaptedAttribution() {
        val gnaf = entry("gnaf")
        assertEquals(
            "Incorporates or developed using G-NAF © Geoscape Australia licensed by the " +
                "Commonwealth of Australia under the Open Geo-coded National Address File " +
                "(G-NAF) End User Licence Agreement.",
            gnaf.copyright,
        )
        assertEquals("Creative Commons Attribution 4.0 International + G-NAF EULA", gnaf.license)
        assertTrue(gnaf.url.orEmpty().contains("data.gov.au"))
        assertTrue(gnaf.url.orEmpty().contains("creativecommons.org/licenses/by/4.0"))
    }

    @Test
    fun tmrPackSourceUsesOfficialCopyrightAndLicence() {
        val tmr = entry("tmr-structure-clearances")
        assertEquals(
            """
            |© State of Queensland (Transport and Main Roads), 2025
            |Changes were made to the source dataset.
            """.trimMargin(),
            tmr.copyright,
        )
        assertEquals("Creative Commons Attribution 3.0", tmr.license)
        assertTrue(
            tmr.url.orEmpty().contains("data.qld.gov.au/dataset/structure-clearances-queensland"),
        )
        assertTrue(tmr.url.orEmpty().contains("creativecommons.org/licenses/by/3.0/au"))
    }

    @Test
    fun bccPackSourceUsesDatasetAttributionAndDisclaimer() {
        val bcc = entry("bcc-road-height-restrictions")
        assertEquals(
            """
            |© Brisbane City Council 2021
            |Changes were made to the source dataset.
            |The low clearance height restrictions information given is correct and current
            """.trimMargin() +
                " to the best of our knowledge, but we do not guarantee accuracy.\n" +
                "Brisbane City Council does not guarantee that the information posted is " +
                "always current or correct.",
            bcc.copyright,
        )
        assertEquals("CC BY 4.0", bcc.license)
        assertTrue(
            bcc.url.orEmpty().contains("data.brisbane.qld.gov.au/explore/dataset/road-restrictions"),
        )
        assertTrue(bcc.url.orEmpty().contains("creativecommons.org/licenses/by/4.0"))
    }

    @Test
    fun queenslandRailPackSourceUsesOfficialCopyrightNotice() {
        val qr = entry("queensland-rail-seq-bridges")
        assertEquals(
            "Copyright of all materials presented on Queensland Rail websites including source codes, " +
                "content and artwork, except for material produced by others and reproduced with " +
                "permission, is vested in Queensland Rail.",
            qr.copyright,
        )
        assertEquals("Copyright vested in Queensland Rail", qr.license)
        assertFalse(qr.license.contains("Unverified", ignoreCase = true))
        assertTrue(
            qr.url.orEmpty().contains("queenslandrail.com.au/forcustomers/safetysecurity/railbridges"),
        )
        assertTrue(qr.url.orEmpty().contains("queenslandrail.com.au/aboutus/legal/copyright"))
    }

    @Test
    fun tfnswPackSourceUsesRequestedAttributionAndDisclaimer() {
        val tfnsw = entry("tfnsw-state-roads-vertical-clearances")
        assertEquals(TFNSW_COPYRIGHT, tfnsw.copyright)
        assertEquals("Creative Commons Attribution 4.0", tfnsw.license)
        assertTrue(
            tfnsw.url.orEmpty().contains(
                "opendata.transport.nsw.gov.au/dataset/nsw-state-roads-vertical-clearances",
            ),
        )
        assertTrue(tfnsw.url.orEmpty().contains("creativecommons.org/licenses/by/4.0"))
    }

    @Test
    fun inventoryOmitsUnverifiedLicenceCommentary() {
        val blob = inventoryBlob(loadInventory())
        assertFalse(blob.contains("unverified"))
        assertFalse(blob.contains("no open-data licence found"))
    }

    @Test
    fun vicRoadsEntryAcknowledgesCopyrightOwner() {
        val inventory = loadInventory()
        val vic = inventory.entries.first {
            it.id.contains("vicroads", ignoreCase = true) ||
                it.name.contains("VicRoads", ignoreCase = true)
        }
        val text = listOf(vic.copyright.orEmpty(), vic.name, vic.license).joinToString(" ")
        assertTrue(text.contains("Acknowledge VicRoads as the copyright owner"))
        assertTrue(vic.attributionRequired)
        assertTrue(vic.notes.isNullOrBlank())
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

    private companion object {
        const val TFNSW_COPYRIGHT =
            "© State of New South Wales (Transport for NSW)\n" +
                "Changes were made to the source dataset.\n" +
                "The NSW State Roads Vertical Clearances dataset available on or from this " +
                "website is intended as a general reference source and provided for information " +
                "purposes only. Information, data and advice on this website is provided on the " +
                "basis that site users are responsible for assessing the relevance and accuracy " +
                "of its content. We make no representations, express or implied, as to the " +
                "accuracy, currency or usefulness of the content of, or data available, on this " +
                "site. Transport for NSW and the NSW Government accept no liability to any " +
                "person for the information, data or advice (or the use of such information, " +
                "data or advice) which is provided on this website or incorporated into it by " +
                "reference."
    }
}
