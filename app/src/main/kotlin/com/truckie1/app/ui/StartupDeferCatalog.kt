// Existing camelCase constants predate the ktlint naming rule.
@file:Suppress("ktlint:standard:property-naming")

package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Project Butter — cold-start deferrals for [com.truckie1.app.TruckieApp.onCreate].
 *
 * Shrinks main-thread work before first frame:
 * - Settings disclaimer + Licenses use [LocalFeatureFlags.seedIfAbsent] (not
 *   force [LocalFeatureFlags.setEnabled] every launch → no DataStore `edit`)
 * - [com.truckie1.app.profiles.RoomActiveTour] hydrates on first read, not ctor
 * - Address pack/index for autocomplete loads on first address-field focus
 *   (or first suggest); G-NAF pack **import** still starts at cold start
 *
 * Gherkin: features/startup_defer.feature
 * Plan: Project Butter (butter-startup)
 */
object StartupDeferCatalog {
    const val CATALOG_ID: String = "startup_defer"

    /** Prefer seedIfAbsent so a persisted user-off is respected. */
    const val seedsDisclaimerAndLicensesIfAbsent: Boolean = true

    /** Historical bug: setEnabled on every cold start forced DataStore writes. */
    const val forceEnablesDisclaimerAndLicensesEveryLaunch: Boolean = false

    /** Room ActiveTour snapshot loads on first facade access, not Application ctor. */
    const val defersRoomActiveTourHydrate: Boolean = true

    /** Autocomplete pack/SQLite/index build waits for address focus / first suggest. */
    const val defersAddressPackIndexUntilFocus: Boolean = true

    /** Background G-NAF refresh must still enqueue at cold start (do not break import). */
    const val keepsAddressPackImportOnColdStart: Boolean = true

    /**
     * Seeds Settings disclaimer + Licenses defaults without DataStore write-through.
     * Call from [com.truckie1.app.TruckieApp.onCreate] instead of setEnabled.
     */
    fun seedStructuralDefaults(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(
            FlagKeys.SETTINGS_DISCLAIMER,
            SettingsDisclaimerCatalog.DEFAULT_ENABLED,
        )
        flags.seedIfAbsent(
            FlagKeys.LICENSES_PAGE,
            LicensesCatalog.DEFAULT_ENABLED,
        )
        SettingsPagesCatalog.seedDefault(flags)
    }
}
