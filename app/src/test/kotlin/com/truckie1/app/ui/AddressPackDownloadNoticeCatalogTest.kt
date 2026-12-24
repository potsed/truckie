package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/address_pack_download_notice.feature
 */
class AddressPackDownloadNoticeCatalogTest {

    @Test
    fun flagKeyDefaultsOn() {
        assertEquals(
            "ff_address_pack_download_notice",
            FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE,
        )
        assertEquals(
            FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE,
            AddressPackDownloadNoticeCatalog.FLAG_KEY,
        )
        assertTrue(AddressPackDownloadNoticeCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        AddressPackDownloadNoticeCatalog.seedDefault(flags)
        assertTrue(AddressPackDownloadNoticeCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(
            mapOf(FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE to false),
        )
        AddressPackDownloadNoticeCatalog.seedDefault(off)
        assertFalse(AddressPackDownloadNoticeCatalog.isEnabled(off))
    }

    @Test
    fun bodyShowsSourcePersonalUseAndRequiredGnafTerms() {
        val body = AddressPackDownloadNoticeCatalog.BODY
        assertTrue(body.contains("Geoscape G-NAF"))
        assertTrue(body.contains("personal use"))
        assertTrue(
            body.contains(AddressPackDownloadNoticeCatalog.ADAPTED_ATTRIBUTION),
        )
        assertEquals(
            "Incorporates or developed using G-NAF © Geoscape Australia licensed by " +
                "the Commonwealth of Australia under the Open Geo-coded National " +
                "Address File (G-NAF) End User Licence Agreement.",
            AddressPackDownloadNoticeCatalog.ADAPTED_ATTRIBUTION,
        )
        assertTrue(body.contains("Open Geo-coded National Address File (G-NAF)"))
        assertTrue(body.contains("CC BY 4.0"))
        assertTrue(
            body.contains(
                "https://data.gov.au/data/dataset/geocoded-national-address-file-g-naf",
            ),
        )
        assertTrue(body.contains("as-is"))
        assertTrue(body.contains("sending of mail"))
        assertTrue(body.contains("Australian Privacy Principles"))
        assertEquals("I understand", AddressPackDownloadNoticeCatalog.UNDERSTAND_LABEL)
        assertTrue(CabViewCopyAudit.assertCleanCabViewCopy(body))
    }

    @Test
    fun bodyOmitsInventedAttribution() {
        val body = AddressPackDownloadNoticeCatalog.BODY
        assertFalse(body.contains("PSMA"))
        assertFalse(body.contains("OpenAddresses"))
        assertFalse(body.contains("personal use only"))
        assertTrue(body.contains("Incorporates or developed using G-NAF"))
        assertFalse(body.contains("Preferred attribution for the Licensed Material"))
    }

    @Test
    fun cardShowsOnceWhileDownloadRunsThenStaysDismissed() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE to true,
                FlagKeys.OWNED_ADDRESS_PACK to true,
            ),
        )
        assertTrue(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = flags,
                downloadRunning = true,
                noticePending = false,
                dismissed = false,
            ),
        )
        assertTrue(
            AddressPackDownloadNoticeCatalog.nextNoticePending(
                previouslyPending = false,
                downloadRunning = true,
                dismissed = false,
            ),
        )
        assertTrue(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = flags,
                downloadRunning = false,
                noticePending = true,
                dismissed = false,
            ),
        )
        val store = InMemoryAddressPackDownloadNoticeStore()
        assertFalse(store.isDismissed())
        store.dismiss()
        assertTrue(store.isDismissed())
        assertFalse(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = flags,
                downloadRunning = true,
                noticePending = true,
                dismissed = true,
            ),
        )
    }

    @Test
    fun flagOffIdleOrOwnedPackOffHidesCard() {
        val on = LocalFeatureFlags(
            mapOf(
                FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE to true,
                FlagKeys.OWNED_ADDRESS_PACK to true,
            ),
        )
        val noticeOff = LocalFeatureFlags(
            mapOf(
                FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE to false,
                FlagKeys.OWNED_ADDRESS_PACK to true,
            ),
        )
        val packOff = LocalFeatureFlags(
            mapOf(
                FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE to true,
                FlagKeys.OWNED_ADDRESS_PACK to false,
            ),
        )
        assertFalse(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = noticeOff,
                downloadRunning = true,
                noticePending = false,
                dismissed = false,
            ),
        )
        assertFalse(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = on,
                downloadRunning = false,
                noticePending = false,
                dismissed = false,
            ),
        )
        assertFalse(
            AddressPackDownloadNoticeCatalog.shouldShowCard(
                flags = packOff,
                downloadRunning = true,
                noticePending = false,
                dismissed = false,
            ),
        )
        assertFalse(
            AddressPackDownloadNoticeCatalog.downloadRunning(
                AddressPackImportPhase.Idle,
            ),
        )
        assertTrue(
            AddressPackDownloadNoticeCatalog.downloadRunning(
                AddressPackImportPhase.Running,
            ),
        )
    }
}
