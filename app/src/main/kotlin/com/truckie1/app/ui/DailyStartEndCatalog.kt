package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Daily start and end from Settings, added as stops on today's trip.
 * The place is a verified depot or address chosen in Settings.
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
