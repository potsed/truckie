package com.truckie1.app.packs

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/pack_update_schedule.feature — defaults + options. */
class PackUpdateScheduleCatalogTest {
    @Test
    fun flagDefaultsOnWithMonthlyAndUnmetered() {
        assertEquals("ff_pack_update_schedule", FlagKeys.PACK_UPDATE_SCHEDULE)
        val flags = LocalFeatureFlags()
        PackUpdateScheduleCatalog.seedDefault(flags)
        assertTrue(PackUpdateScheduleCatalog.isEnabled(flags))

        val store = InMemoryPackUpdateScheduleStore()
        assertEquals(PackUpdateFrequency.MONTHLY, store.frequency())
        assertTrue(store.unmeteredOnly())
        assertEquals(
            listOf(
                PackUpdateFrequency.DAILY,
                PackUpdateFrequency.WEEKLY,
                PackUpdateFrequency.MONTHLY,
            ),
            PackUpdateFrequency.OPTIONS,
        )
        assertFalse(PackUpdateFrequency.OPTIONS.any { it.name.equals("OFF", ignoreCase = true) })
    }

    @Test
    fun intervalsMapToDaysWithFlex() {
        assertEquals(1L, PackUpdateScheduleIntervals.repeatIntervalDays(PackUpdateFrequency.DAILY))
        assertEquals(7L, PackUpdateScheduleIntervals.repeatIntervalDays(PackUpdateFrequency.WEEKLY))
        assertEquals(30L, PackUpdateScheduleIntervals.repeatIntervalDays(PackUpdateFrequency.MONTHLY))
        assertTrue(PackUpdateScheduleIntervals.flexIntervalDays(PackUpdateFrequency.MONTHLY) > 0L)
    }

    @Test
    fun nextCheckIsLastPlusInterval() {
        val last = 1_000_000L
        val next =
            PackUpdateScheduleIntervals.nextCheckAtMs(
                lastCheckedAtMs = last,
                frequency = PackUpdateFrequency.WEEKLY,
            )
        assertEquals(last + 7L * 24L * 60L * 60L * 1000L, next)
    }
}
