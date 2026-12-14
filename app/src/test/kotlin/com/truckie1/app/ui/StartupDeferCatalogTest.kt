package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/startup_defer.feature — Project Butter cold-start deferrals.
 */
class StartupDeferCatalogTest {

    @Test
    fun catalogDocumentsStartupDeferContracts() {
        assertEquals("startup_defer", StartupDeferCatalog.CATALOG_ID)
        assertTrue(StartupDeferCatalog.seedsDisclaimerAndLicensesIfAbsent)
        assertFalse(StartupDeferCatalog.forceEnablesDisclaimerAndLicensesEveryLaunch)
        assertTrue(StartupDeferCatalog.defersRoomActiveTourHydrate)
        assertTrue(StartupDeferCatalog.defersAddressPackIndexUntilFocus)
        assertTrue(StartupDeferCatalog.keepsAddressPackImportOnColdStart)
    }

    @Test
    fun seedDisclaimerAndLicensesRespectsPersistedOff() {
        val writes = mutableListOf<Pair<String, Boolean>>()
        val flags = LocalFeatureFlags(
            initial = mapOf(
                FlagKeys.SETTINGS_DISCLAIMER to false,
                FlagKeys.LICENSES_PAGE to false,
            ),
            onOverrideChanged = { key, enabled -> writes += key to enabled },
        )

        StartupDeferCatalog.seedStructuralDefaults(flags)

        assertFalse(flags.isEnabled(FlagKeys.SETTINGS_DISCLAIMER))
        assertFalse(flags.isEnabled(FlagKeys.LICENSES_PAGE))
        assertTrue(writes.isEmpty())
    }

    @Test
    fun seedDisclaimerAndLicensesFillsMissingWithoutDataStoreWrite() {
        val writes = mutableListOf<Pair<String, Boolean>>()
        val flags = LocalFeatureFlags(onOverrideChanged = { key, enabled ->
            writes += key to enabled
        })

        StartupDeferCatalog.seedStructuralDefaults(flags)

        assertTrue(flags.isEnabled(FlagKeys.SETTINGS_DISCLAIMER))
        assertTrue(flags.isEnabled(FlagKeys.LICENSES_PAGE))
        assertTrue(writes.isEmpty())
    }
}
