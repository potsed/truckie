package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Daily start, end and round trip on the stop-first pull-up.
 * Start is a verified place the driver chooses, such as a depot or address.
 *
 * Gherkin: features/daily_start_end.feature
 */
object DailyStartEndCatalog {
    const val FLAG_KEY: String = FlagKeys.DAILY_START_END
    const val DEFAULT_ENABLED: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = StopFirstCatalog.isEnabled(flags) && flags.isEnabled(FLAG_KEY)

    /** Seeds this flag on, and the stop-first pull-up it requires. */
    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(StopFirstCatalog.FLAG_KEY, true)
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
