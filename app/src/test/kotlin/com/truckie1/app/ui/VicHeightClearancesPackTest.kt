package com.truckie1.app.ui

import com.truckie1.app.packs.PackFileVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/vic_height_clearances.feature — Victorian pack rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class VicHeightClearancesPackTest {

    @Test
    fun parsesVictorianRowWithPublishedHvMinAndVicRoadsSource() {
        val json = """
            [
              {
                "id": "VIC_DTP_HC_45",
                "name": null,
                "lat": -37.05,
                "lng": 144.55,
                "state": "VIC",
                "lga": null,
                "roadUnder": "Kilmore East Road",
                "roadOver": "Bridge",
                "clearanceHeightM": 3.5,
                "passage": "under",
                "clearanceStatus": "verified",
                "clearanceSourceId": "45",
                "clearanceProvider": "vic_dtp_height_clearances",
                "weightRestriction": null,
                "source": {
                  "name": "VicRoads / DTP — Height Clearances",
                  "url": "https://services2.arcgis.com/18ajPSI0b3ppsmMt/ArcGIS/rest/services/Height_Clearances/FeatureServer/0",
                  "retrievedAt": "2026-12-24"
                }
              }
            ]
        """.trimIndent()
        val verified = PackFileVerifier.verifyBridgePackJson(json).getOrThrow()
        assertEquals(1, verified.size)
        val bridge = verified[0]
        assertEquals("VIC", bridge.state)
        assertEquals(3.5, bridge.clearanceHeightM!!, 0.0)
        assertNull(bridge.lga)
        assertNull(bridge.weightRestriction)
        assertEquals("VicRoads / DTP — Height Clearances", bridge.source!!.name)
        assertTrue(bridge.source!!.url.contains("Height_Clearances"))
        assertEquals("2026-12-24", bridge.source!!.retrievedAt)
        assertEquals("Kilmore East Road", bridge.roadUnder)
    }

    @Test
    fun remotePackVersionIs030() {
        assertEquals("0.3.0", AuLowBridgesPack.REMOTE_VERSION)
        assertTrue(AuLowBridgesPack.DOWNLOAD_URL.contains("au-low-bridges-0.3.0.json"))
    }

    @Test
    fun legalObligationsListKeepsVicRoadsTerms() {
        val list = PackDownloadTermsNoticeCatalog.OBLIGATIONS_BODY
        assertTrue(list.contains("VicRoads"))
        assertTrue(list.contains(PackDownloadTermsNoticeCatalog.PERSONAL_USE))
        assertTrue(list.contains("Acknowledge VicRoads as the copyright owner"))
        assertTrue(list.contains("sign posted height clearance"))
        assertFalse(
            PackDownloadTermsNoticeCatalog.ACKNOWLEDGMENT_BODY.contains("VicRoads"),
        )
    }
}
