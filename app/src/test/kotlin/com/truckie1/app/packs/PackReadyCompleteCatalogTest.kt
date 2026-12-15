package com.truckie1.app.packs

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/pack_ready_complete.feature — flag defaults. */
class PackReadyCompleteCatalogTest {
    @Test
    fun flagKeyAndDefaultOn() {
        assertEquals("ff_pack_ready_complete", FlagKeys.PACK_READY_COMPLETE)
        assertEquals(FlagKeys.PACK_READY_COMPLETE, PackReadyCompleteCatalog.FLAG_KEY)
        assertTrue(PackReadyCompleteCatalog.DEFAULT_ENABLED)

        val flags = LocalFeatureFlags()
        assertFalse(flags.isEnabled(FlagKeys.PACK_READY_COMPLETE))
        PackReadyCompleteCatalog.seedDefault(flags)
        assertTrue(PackReadyCompleteCatalog.isEnabled(flags))
    }
}
