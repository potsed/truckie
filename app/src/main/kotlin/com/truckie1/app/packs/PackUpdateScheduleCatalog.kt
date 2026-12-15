package com.truckie1.app.packs

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Global scheduled pack update checks (ATNA-187).
 *
 * When enabled, a single WorkManager periodic job checks bridge, toll, and
 * address packs on one Daily / Weekly / Monthly cadence (default Monthly).
 * Defaults on.
 *
 * Gherkin: features/pack_update_schedule.feature
 */
object PackUpdateScheduleCatalog {
    const val FLAG_KEY: String = FlagKeys.PACK_UPDATE_SCHEDULE
    const val DEFAULT_ENABLED: Boolean = true
    val DEFAULT_FREQUENCY: PackUpdateFrequency = PackUpdateFrequency.MONTHLY
    const val DEFAULT_UNMETERED_ONLY: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    fun shouldShowInSettings(flags: FeatureFlags?): Boolean = flags != null && isEnabled(flags)
}
