package com.truckie1.app.packs

import androidx.work.NetworkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/pack_update_schedule.feature — constraints + unique job. */
class PackUpdateSchedulerTest {
    @Test
    fun unmeteredToggleMapsToNetworkTypeAndBatteryNotLowAlways() {
        val on = PackUpdateScheduler.constraints(unmeteredOnly = true)
        assertEquals(NetworkType.UNMETERED, on.requiredNetworkType)
        assertTrue(on.requiresBatteryNotLow())

        val off = PackUpdateScheduler.constraints(unmeteredOnly = false)
        assertEquals(NetworkType.CONNECTED, off.requiredNetworkType)
        assertTrue(off.requiresBatteryNotLow())
    }

    @Test
    fun uniqueWorkNameIsSharedAcrossPackTypes() {
        assertEquals("pack-update-check", PackUpdateScheduler.UNIQUE_WORK_NAME)
    }

    @Test
    fun requestSpecUsesFrequencyIntervalAndFlex() {
        val monthly = PackUpdateScheduler.requestSpec(PackUpdateFrequency.MONTHLY, unmeteredOnly = true)
        assertEquals(30L, monthly.repeatIntervalDays)
        assertTrue(monthly.flexIntervalDays > 0L)
        assertEquals(NetworkType.UNMETERED, monthly.networkType)

        val weekly = PackUpdateScheduler.requestSpec(PackUpdateFrequency.WEEKLY, unmeteredOnly = false)
        assertEquals(7L, weekly.repeatIntervalDays)
        assertEquals(NetworkType.CONNECTED, weekly.networkType)
    }
}
