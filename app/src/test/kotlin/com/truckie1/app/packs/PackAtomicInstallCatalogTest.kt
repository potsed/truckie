package com.truckie1.app.packs

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_atomic_install.feature
 */
class PackAtomicInstallCatalogTest {
    @Test
    fun flagDefaultsOn() {
        assertEquals(FlagKeys.PACK_ATOMIC_INSTALL, PackAtomicInstallCatalog.FLAG_KEY)
        assertEquals("ff_pack_atomic_install", PackAtomicInstallCatalog.FLAG_KEY)
        assertTrue(PackAtomicInstallCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        PackAtomicInstallCatalog.seedDefault(flags)
        assertTrue(PackAtomicInstallCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.PACK_ATOMIC_INSTALL to false))
        PackAtomicInstallCatalog.seedDefault(off)
        assertFalse(PackAtomicInstallCatalog.isEnabled(off))
    }
}
