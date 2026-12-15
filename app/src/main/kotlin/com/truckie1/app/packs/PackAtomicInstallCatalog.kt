package com.truckie1.app.packs

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Atomic stage+replace + header/schema verify for on-disk packs (ATNA-187).
 *
 * When enabled, address / bridge / toll pack files are written via [AtomicFiles]
 * and verified with [PackFileVerifier] before promote. Defaults on.
 *
 * Gherkin: features/pack_atomic_install.feature
 */
object PackAtomicInstallCatalog {
    const val FLAG_KEY: String = FlagKeys.PACK_ATOMIC_INSTALL
    const val DEFAULT_ENABLED: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
