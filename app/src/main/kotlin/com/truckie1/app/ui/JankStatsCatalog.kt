package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Optional JankStats hook (Project Butter). Defaults **off** — dogfood / Lab
 * enable only. See docs/project-butter.md and features/project_butter_baseline.feature.
 */
object JankStatsCatalog {
    const val FLAG_KEY: String = FlagKeys.JANK_STATS
    const val DEFAULT_ENABLED: Boolean = false
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = false

    const val libraryCoordinates: String = "androidx.metrics:metrics-performance"
    const val attachesToActivityWindow: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefaults(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
