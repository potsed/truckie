package com.truckie1.app.packs

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Free-space gate before large pack downloads (ATNA-187 PR3).
 *
 * When enabled, requires usable bytes ≥ [ROOM_FACTOR] × expected download size
 * (Vela `AutoUpdate.ROOM_FACTOR = 1.3`). Defaults on.
 *
 * Gherkin: features/pack_free_space.feature
 */
object PackFreeSpaceCatalog {
    const val FLAG_KEY: String = FlagKeys.PACK_FREE_SPACE
    const val DEFAULT_ENABLED: Boolean = true

    /** Same factor as Vela AutoUpdate — headroom for inflate/import. */
    const val ROOM_FACTOR: Double = 1.3

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
