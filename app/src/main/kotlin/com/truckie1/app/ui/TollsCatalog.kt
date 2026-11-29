package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference

/**
 * Toll preferences Settings (`ff_tolls`, ATNA-7).
 *
 * Defaults **on** (prod + debug) so Settings exposes Avoid all / Allow some /
 * Allow all and Valhalla truck costing applies the stored mode. Flag remains
 * for later app configurations that turn the surface off.
 *
 * Gherkin: features/toll_preferences.feature
 */
object TollsCatalog {
    const val FLAG_KEY: String = FlagKeys.TOLLS

    /** Ship / select-user default after ATNA-7. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true
    const val showsInSettings: Boolean = true

    const val SETTINGS_SECTION_TAG: String = "settings_toll_preferences"
    const val SETTINGS_LABEL: String = "Toll roads"

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.TOLLS)

    fun shouldShow(flags: FeatureFlags): Boolean = isEnabled(flags)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.TOLLS, enabled)
    }

    fun modeTestTag(mode: TollPreference): String =
        "settings_toll_${mode.name.lowercase()}"
}
