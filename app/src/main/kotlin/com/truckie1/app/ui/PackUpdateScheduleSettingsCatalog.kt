package com.truckie1.app.ui

import com.truckie1.app.R
import com.truckie1.app.packs.PackUpdateFrequency
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PackUpdateScheduleSettingsCatalog {
    const val TEST_TAG: String = "pack_update_schedule_section"
    const val FREQUENCY_TEST_TAG: String = "pack_update_frequency"
    const val UNMETERED_TEST_TAG: String = "pack_update_unmetered"
    const val LAST_CHECKED_TEST_TAG: String = "pack_update_last_checked"
    const val NEXT_CHECK_TEST_TAG: String = "pack_update_next_check"

    fun labelFor(frequency: PackUpdateFrequency): Int = when (frequency) {
        PackUpdateFrequency.DAILY -> R.string.settings_pack_update_daily
        PackUpdateFrequency.WEEKLY -> R.string.settings_pack_update_weekly
        PackUpdateFrequency.MONTHLY -> R.string.settings_pack_update_monthly
    }

    fun formatEpoch(
        epochMs: Long?,
        zoneId: String = "Australia/Brisbane",
    ): String {
        if (epochMs == null) return "—"
        val format =
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
        format.timeZone = TimeZone.getTimeZone(zoneId)
        return format.format(Date(epochMs))
    }
}
