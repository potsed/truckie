package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Project Butter — throttle G-NAF pack import while interacting or on battery.
 *
 * Yields only between packs / at SQLite checkpoints so [AddressPackSqliteStore]
 * insertBatch + bulk FTS flush stay at full speed when this policy says
 * [AddressPackImportThrottleMode.FullSpeed]. Does not change ATNA-166 FGS.
 *
 * Gherkin: features/butter_import_throttle.feature
 */
object AddressPackImportThrottleCatalog {
    const val FLAG_KEY: String = FlagKeys.ADDRESS_PACK_IMPORT_THROTTLE
    const val DEFAULT_ENABLED: Boolean = true

    /** Pause import while a user gesture/typing happened within this window. */
    const val INTERACTION_QUIET_MS: Long = 1_500L

    /** Battery % at or below this (not charging) → slow backoff. */
    const val LOW_BATTERY_PERCENT: Int = 15

    /** Sleep between yield points when [AddressPackImportThrottleMode.Slow]. */
    const val SLOW_BACKOFF_MS: Long = 250L

    /** Poll interval while [AddressPackImportThrottleMode.Pause]. */
    const val PAUSE_POLL_MS: Long = 200L

    /** Catalog contract: expedited worker still overrides getForegroundInfo. */
    const val preservesForegroundInfoOverride: Boolean = true

    /** Catalog contract: throttle never patches insertBatch / bulk FTS flush. */
    const val doesNotTouchInsertBatch: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
