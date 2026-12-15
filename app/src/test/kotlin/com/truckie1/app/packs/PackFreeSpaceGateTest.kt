package com.truckie1.app.packs

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/pack_free_space.feature — tiny numeric fixtures only. */
class PackFreeSpaceGateTest {
    @Test
    fun flagDefaultsOn() {
        assertEquals("ff_pack_free_space", FlagKeys.PACK_FREE_SPACE)
        assertEquals(1.3, PackFreeSpaceCatalog.ROOM_FACTOR, 0.0)
        val flags = LocalFeatureFlags()
        PackFreeSpaceCatalog.seedDefault(flags)
        assertTrue(PackFreeSpaceCatalog.isEnabled(flags))
    }

    @Test
    fun allowsWhenUsableMeetsOnePointThreeTimes() {
        val decision =
            PackFreeSpaceGate.check(
                expectedBytes = 1000L,
                usableBytes = 1300L,
                enabled = true,
            )
        assertEquals(PackFreeSpaceGate.Decision.Allow, decision)
        assertEquals(1300L, PackFreeSpaceGate.requiredBytes(1000L))
    }

    @Test
    fun refusesWhenUsableBelowRequirement() {
        val decision =
            PackFreeSpaceGate.check(
                expectedBytes = 1000L,
                usableBytes = 1299L,
                enabled = true,
            )
        assertTrue(decision is PackFreeSpaceGate.Decision.Refuse)
        val refuse = decision as PackFreeSpaceGate.Decision.Refuse
        assertEquals(1300L, refuse.requiredBytes)
        assertEquals(1299L, refuse.usableBytes)
    }

    @Test
    fun flagOffSkipsGate() {
        val decision =
            PackFreeSpaceGate.check(
                expectedBytes = 1_000_000L,
                usableBytes = 0L,
                enabled = false,
            )
        assertEquals(PackFreeSpaceGate.Decision.Allow, decision)
    }
}
