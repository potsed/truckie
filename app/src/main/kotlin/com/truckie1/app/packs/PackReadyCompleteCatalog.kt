package com.truckie1.app.packs

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Ready-only-when-complete + honest manifest failure (ATNA-187 PR2).
 *
 * When enabled:
 * - Address Installed/Done requires SQLite `state_meta` for every planned state
 * - Small-slice import failure → [com.truckie1.app.trips.AddressPackRefreshResult.Failed]
 * - Unreadable on-disk manifest ≠ missing (no soft-empty bootstrap as “nothing to do”)
 * - Bridge/toll empty or unparseable remote body → Failed; keep previous pack
 *
 * Defaults on. Gherkin: features/pack_ready_complete.feature
 */
object PackReadyCompleteCatalog {
    const val FLAG_KEY: String = FlagKeys.PACK_READY_COMPLETE
    const val DEFAULT_ENABLED: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
