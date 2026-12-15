package com.truckie1.app.packs

import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Gherkin: schedule gate respects flag; process-once reset works. */
class PackUpdateScheduleGateTest {
    @Before
    fun reset() {
        PackUpdateScheduleGate.resetForTests()
    }

    @Test
    fun disabledFlagReportsNotEnabled() {
        val flags = LocalFeatureFlags()
        assertFalse(PackUpdateScheduleCatalog.isEnabled(flags))
        PackUpdateScheduleCatalog.seedDefault(flags)
        assertTrue(PackUpdateScheduleCatalog.isEnabled(flags))
    }
}
