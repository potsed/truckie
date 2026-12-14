package com.truckie1.app.trips

import com.truckie1.app.ui.ButterToolingCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/butter_address_pack_fts.feature
 */
class AddressPackFtsCatalogTest {

    @Test
    fun flagDefaultsOnAndBudgetMatchesButterDocs() {
        assertEquals(FlagKeys.ADDRESS_PACK_FTS, AddressPackFtsCatalog.FLAG_KEY)
        assertTrue(AddressPackFtsCatalog.DEFAULT_ENABLED)
        assertEquals(
            ButterToolingCatalog.ADDRESS_SUGGEST_P50_MS,
            AddressPackFtsCatalog.SUGGEST_P50_BUDGET_MS,
        )
        assertTrue(AddressPackFtsCatalog.LATENCY_HARNESS_ROW_COUNT >= 5_000)
        assertTrue(AddressPackFtsCatalog.IMPORT_BENCHMARK_ROW_COUNT >= 1_000)
        assertTrue(AddressPackFtsCatalog.flushesFtsInBulkAtCheckpoints)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        AddressPackFtsCatalog.seedDefault(flags)
        assertTrue(AddressPackFtsCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.ADDRESS_PACK_FTS to false))
        AddressPackFtsCatalog.seedDefault(off)
        assertFalse(AddressPackFtsCatalog.isEnabled(off))
    }
}
