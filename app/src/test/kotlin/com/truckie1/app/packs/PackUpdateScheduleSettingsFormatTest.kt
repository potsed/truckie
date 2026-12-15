package com.truckie1.app.packs

import com.truckie1.app.ui.PackUpdateScheduleSettingsCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: Settings last/next checked formatting (tiny fixtures). */
class PackUpdateScheduleSettingsFormatTest {
    @Test
    fun nullEpochShowsEmDash() {
        assertEquals("—", PackUpdateScheduleSettingsCatalog.formatEpoch(null))
    }

    @Test
    fun nextCheckDerivedFromLastPlusInterval() {
        val last = 1_700_000_000_000L
        val next =
            PackUpdateScheduleIntervals.nextCheckAtMs(last, PackUpdateFrequency.MONTHLY)
        assertTrue(next > last)
        val formatted = PackUpdateScheduleSettingsCatalog.formatEpoch(next)
        assertTrue(formatted.isNotBlank())
        assertTrue(formatted != "—")
    }
}
