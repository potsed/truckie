package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_download_terms.feature — one acknowledgment and obligations list.
 */
class PackDownloadTermsNoticeCatalogTest {

    @Test
    fun flagKeyAndDefaultOn() {
        assertEquals("ff_pack_download_terms", FlagKeys.PACK_DOWNLOAD_TERMS)
        assertEquals(FlagKeys.PACK_DOWNLOAD_TERMS, PackDownloadTermsNoticeCatalog.FLAG_KEY)
        assertTrue(PackDownloadTermsNoticeCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun acknowledgmentIsShortAndPointsToTheObligationsList() {
        val body = PackDownloadTermsNoticeCatalog.ACKNOWLEDGMENT_BODY
        assertTrue(body.contains(PackDownloadTermsNoticeCatalog.PERSONAL_USE))
        assertTrue(body.contains(PackDownloadTermsNoticeCatalog.OBLIGATIONS_LABEL))
        assertEquals("I understand", PackDownloadTermsNoticeCatalog.UNDERSTAND_LABEL)
        assertEquals("Legal obligations", PackDownloadTermsNoticeCatalog.OBLIGATIONS_LABEL)
        assertFalse(body.contains("TMR Structure Clearances"))
        assertFalse(body.contains("VicRoads"))
        assertFalse(body.contains("G-NAF"))
        assertFalse(body.contains("Linkt"))
        assertFalse(body.contains("Acknowledge VicRoads as the copyright owner"))
        assertTrue(CabViewCopyAudit.assertCleanCabViewCopy(body))
    }

    @Test
    fun obligationsListKeepsEveryPackSourceAndRequiredTerms() {
        val body = PackDownloadTermsNoticeCatalog.OBLIGATIONS_BODY
        assertTrue(body.contains("TMR Structure Clearances"))
        assertTrue(body.contains("Brisbane City Council"))
        assertTrue(body.contains("Queensland Rail"))
        assertTrue(body.contains("Transport for NSW"))
        assertTrue(body.contains("VicRoads"))
        assertTrue(body.contains("G-NAF"))
        assertTrue(body.contains("Linkt"))
        assertTrue(body.contains("Transport and Main Roads"))
        assertTrue(body.contains("OpenStreetMap"))
        assertTrue(body.contains("Wikipedia"))
        assertTrue(body.contains(PackDownloadTermsNoticeCatalog.PERSONAL_USE))
        assertTrue(body.contains("Acknowledge VicRoads as the copyright owner"))
        assertTrue(body.contains("The material is not modified for use in any way"))
        assertTrue(body.contains("You do not charge anyone for use of the material"))
        assertTrue(body.contains("You may not sell or rebrand"))
        assertTrue(body.contains("sign posted height clearance"))
        assertTrue(body.contains("consult VicRoads"))
        assertTrue(body.contains("You gain the permission of any third party"))
        assertTrue(body.contains("VicRoads excludes liability"))
        assertTrue(body.contains("Creative Commons Attribution 3.0 Australia"))
        assertTrue(body.contains("© Brisbane City Council 2021"))
        assertTrue(body.contains("does not guarantee a safe route"))
        assertTrue(body.contains("written permission of Queensland Rail"))
        assertTrue(body.contains("© State of New South Wales (Transport for NSW)"))
        assertTrue(body.contains("without our specific written consent"))
        assertTrue(body.contains("Open Database License"))
        assertTrue(body.contains("Creative Commons Attribution-ShareAlike 4.0"))
        assertTrue(body.contains("© The State of Queensland (Department of Transport and Main Roads) 2010"))
        val adapted =
            "Incorporates or developed using G-NAF © Geoscape Australia licensed by " +
                "the Commonwealth of Australia under the Open Geo-coded National Address " +
                "File (G-NAF) End User Licence Agreement."
        assertTrue(body.contains(adapted))
        assertTrue(body.contains("must not be used for the generation of an address"))
        assertTrue(body.contains("Australian Privacy Principles"))
        assertTrue(body.contains(AddressPackDownloadNoticeCatalog.ADAPTED_ATTRIBUTION))
        assertTrue(body.contains(AddressPackDownloadNoticeCatalog.SOURCE_URI))
        assertTrue(body.contains("as-is"))
        assertTrue(body.contains("CC BY 4.0"))
    }

    @Test
    fun shouldShowOnceWhenFlagOnAndPending() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.PACK_DOWNLOAD_TERMS to true),
        )
        assertTrue(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = true,
                acknowledged = false,
            ),
        )
        assertFalse(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = false,
                acknowledged = false,
            ),
        )
        assertFalse(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = true,
                acknowledged = true,
            ),
        )
    }

    @Test
    fun flagOffHidesNotice() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.PACK_DOWNLOAD_TERMS to false),
        )
        assertFalse(PackDownloadTermsNoticeCatalog.isEnabled(flags))
        assertFalse(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = true,
                acknowledged = false,
            ),
        )
    }

    @Test
    fun storeShowsOnceThenIgnoresLaterPackOrTileDownloads() {
        val store = InMemoryPackDownloadTermsNoticeStore()
        store.markPending(PackDownloadKind.ADDRESS)
        store.markPending(PackDownloadKind.BRIDGE)
        store.markPending(PackDownloadKind.TOLL)
        assertTrue(store.isPending())
        assertFalse(store.isAcknowledged())
        store.acknowledge()
        assertFalse(store.isPending())
        assertTrue(store.isAcknowledged())
        store.markPending(PackDownloadKind.ADDRESS)
        store.markPending(PackDownloadKind.BRIDGE)
        assertFalse(store.isPending())
        assertTrue(store.isAcknowledged())
    }
}
