package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * CabView Stitch redesign (`ff_cabview_redesign`, ATNA-149).
 *
 * Unique Truckie cab-mount identity (navy/amber) — not a Spoke clone.
 * Gates theme tokens, shared components, Map home / Navigate / Settings
 * restyle, dismissible legal bridge notice, and commentary-free chrome.
 *
 * Defaults **on in debug**; production stays off until explicitly seeded.
 * Gherkin: features/cabview_redesign.feature
 */
object CabViewCatalog {
    const val FLAG_KEY: String = FlagKeys.CABVIEW_REDESIGN

    /** Production default until Daniel approves a prod seed. */
    const val DEFAULT_ENABLED: Boolean = false
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val DESIGN_SYSTEM_NAME: String = "CabView"
    const val usesSpokeCloneLayout: Boolean = false
    const val saysVehicleNeverTruck: Boolean = true
    const val removesUnhelpfulCommentary: Boolean = true
    const val keepsRequiredLegalDisclaimers: Boolean = true
    const val supportsLightAndDark: Boolean = true
    const val bundlesPlusJakartaSansAndInter: Boolean = true

    /** Course chevron fill when CabView is on (Stitch navy). */
    const val COURSE_POINTER_COLOR_HEX: String = "#0F1E36"

    /** Active-route Navigate CTA uses amber fill when CabView is on (Stitch). */
    const val navigateButtonUsesAmber: Boolean = true
    const val hidesVerifiedAddressHints: Boolean = true
    const val hidesOptimizeLeadInCopy: Boolean = true
    const val hidesListHomeAutoStatus: Boolean = true

    /** Phase 3: Vehicles / Driver / Licenses / Demo / chrome. */
    const val hidesVehicleListTapRowHint: Boolean = true
    const val groupsVehicleEditSections: Boolean = true
    const val hidesElectronicTollTagHelp: Boolean = true
    const val hidesLicensesIntro: Boolean = true
    const val demoPillUsesRestrainedAmber: Boolean = true
    const val hidesBottomTabBar: Boolean = true
    const val showsDriverPlaceholder: Boolean = true
    const val overflowIncludesDriver: Boolean = true
    const val vehicleActiveBadgeLabel: String = "Active"
    const val hidesTripClearanceLine: Boolean = true
    const val collapsesAddStopCargoByDefault: Boolean = true
    const val listHomeUsesCabViewLayout: Boolean = true
    const val appliesCabViewXmlTheme: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.CABVIEW_REDESIGN)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.CABVIEW_REDESIGN, enabled)
    }

    /** Hide stub / status / explanatory notices when CabView is active. */
    fun shouldHideCommentary(flags: FeatureFlags): Boolean = isEnabled(flags)

    fun shouldUseCabViewChrome(flags: FeatureFlags): Boolean = isEnabled(flags)
}
