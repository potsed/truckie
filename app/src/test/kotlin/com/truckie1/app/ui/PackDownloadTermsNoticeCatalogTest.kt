package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_download_terms.feature — download notice for every pack.
 */
class PackDownloadTermsNoticeCatalogTest {

    @Test
    fun flagKeyAndDefaultOn() {
        assertEquals("ff_pack_download_terms", FlagKeys.PACK_DOWNLOAD_TERMS)
        assertEquals(FlagKeys.PACK_DOWNLOAD_TERMS, PackDownloadTermsNoticeCatalog.FLAG_KEY)
        assertTrue(PackDownloadTermsNoticeCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun bridgeNoticeNamesSourcesPersonalUseAndSourceTermsOnly() {
        val body = PackDownloadTermsNoticeCatalog.bodyFor(PackDownloadKind.BRIDGE)
        assertTrue(body.contains("TMR Structure Clearances"))
        assertTrue(body.contains("Brisbane City Council"))
        assertTrue(body.contains("Queensland Rail"))
        assertTrue(body.contains("Transport for NSW"))
        assertTrue(body.contains("VicRoads"))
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
        assertFalse(body.contains("G-NAF"))
        assertFalse(body.contains("Linkt"))
        assertFalse(body.contains("OpenStreetMap"))
        assertFalse(body.contains("Wikipedia"))
    }

    @Test
    fun addressNoticeIsLimitedToGnafTerms() {
        val body = PackDownloadTermsNoticeCatalog.bodyFor(PackDownloadKind.ADDRESS)
        assertTrue(body.contains("G-NAF"))
        assertTrue(body.contains(PackDownloadTermsNoticeCatalog.PERSONAL_USE))
        val adapted =
            "Incorporates or developed using G-NAF © Geoscape Australia licensed by " +
                "the Commonwealth of Australia under the Open Geo-coded National Address " +
                "File (G-NAF) End User Licence Agreement."
        assertTrue(body.contains(adapted))
        assertTrue(body.contains("must not be used for the generation of an address"))
        assertTrue(body.contains("Australian Privacy Principles"))
        assertFalse(body.contains("VicRoads"))
        assertFalse(body.contains("Linkt"))
        assertFalse(body.contains("Queensland Rail"))
    }

    @Test
    fun tollNoticeIsLimitedToTollSources() {
        val body = PackDownloadTermsNoticeCatalog.bodyFor(PackDownloadKind.TOLL)
        assertTrue(body.contains("Linkt"))
        assertTrue(body.contains("Transport and Main Roads"))
        assertTrue(body.contains("OpenStreetMap"))
        assertTrue(body.contains("Wikipedia"))
        assertTrue(body.contains(PackDownloadTermsNoticeCatalog.PERSONAL_USE))
        assertTrue(body.contains("without our specific written consent"))
        assertTrue(body.contains("Open Database License"))
        assertTrue(body.contains("Creative Commons Attribution-ShareAlike 4.0"))
        assertTrue(body.contains("© The State of Queensland (Department of Transport and Main Roads) 2010"))
        assertFalse(body.contains("VicRoads"))
        assertFalse(body.contains("G-NAF"))
        assertFalse(body.contains("Queensland Rail"))
    }

    @Test
    fun shouldShowWhenFlagOnAndNoticePending() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.PACK_DOWNLOAD_TERMS to true),
        )
        assertTrue(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = listOf(PackDownloadKind.BRIDGE),
            ),
        )
        assertFalse(
            PackDownloadTermsNoticeCatalog.shouldShow(
                flags = flags,
                pending = emptyList(),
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
                pending = listOf(PackDownloadKind.TOLL),
            ),
        )
    }

    @Test
    fun storeKeepsPendingUntilAcknowledged() {
        val store = InMemoryPackDownloadTermsNoticeStore()
        store.markPending(PackDownloadKind.ADDRESS)
        store.markPending(PackDownloadKind.BRIDGE)
        assertEquals(
            listOf(PackDownloadKind.BRIDGE, PackDownloadKind.ADDRESS),
            store.pendingKinds(),
        )
        store.acknowledge(PackDownloadKind.BRIDGE)
        assertEquals(listOf(PackDownloadKind.ADDRESS), store.pendingKinds())
        store.acknowledge(PackDownloadKind.ADDRESS)
        assertTrue(store.pendingKinds().isEmpty())
    }
}
