package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/cabview_redesign.feature — legal notice once then dismissed.
 */
class LegalBridgeNoticeCatalogTest {

    @Test
    fun bodyAndSettingsLineAreRequiredCopy() {
        assertTrue(
            LegalBridgeNoticeCatalog.BODY.contains("incomplete or inaccurate"),
        )
        assertTrue(
            LegalBridgeNoticeCatalog.BODY.contains("Always watch for low bridges"),
        )
        assertEquals("I understand", LegalBridgeNoticeCatalog.UNDERSTAND_LABEL)
        assertTrue(
            LegalBridgeNoticeCatalog.SETTINGS_LINE.contains("incomplete or inaccurate"),
        )
    }

    @Test
    fun cardShowsOnlyWhenCabViewNavigatingAndNotDismissed() {
        assertTrue(
            LegalBridgeNoticeCatalog.shouldShowCard(
                cabViewEnabled = true,
                navigating = true,
                dismissed = false,
            ),
        )
        assertFalse(
            LegalBridgeNoticeCatalog.shouldShowCard(
                cabViewEnabled = true,
                navigating = true,
                dismissed = true,
            ),
        )
        assertFalse(
            LegalBridgeNoticeCatalog.shouldShowCard(
                cabViewEnabled = true,
                navigating = false,
                dismissed = false,
            ),
        )
        assertFalse(
            LegalBridgeNoticeCatalog.shouldShowCard(
                cabViewEnabled = false,
                navigating = true,
                dismissed = false,
            ),
        )
        assertTrue(LegalBridgeNoticeCatalog.shouldShowSettingsLine(true))
        assertFalse(LegalBridgeNoticeCatalog.shouldShowSettingsLine(false))
    }

    @Test
    fun dismissPersistsInMemoryStore() {
        val store = InMemoryLegalBridgeNoticeStore()
        assertFalse(store.isDismissed())
        store.dismiss()
        assertTrue(store.isDismissed())
        store.dismiss()
        assertTrue(store.isDismissed())
    }
}
