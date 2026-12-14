package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * View and cancel routes (`ff_view_cancel_routes`, ATNA-161).
 *
 * App-menu **Routes** entry (product areas: Vehicles, Routes, Navigation/Trip,
 * Driver, Settings), list of saved/planned routes, open (set active → map home),
 * cancel/delete with confirm. Defaults **on**.
 *
 * Gherkin: features/view_cancel_routes.feature
 */
object ViewCancelRoutesCatalog {
    const val FLAG_KEY: String = FlagKeys.VIEW_CANCEL_ROUTES

    /** Ship / dogfood default after ATNA-161. */
    const val DEFAULT_ENABLED: Boolean = true

    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.VIEW_CANCEL_ROUTES)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.VIEW_CANCEL_ROUTES, enabled)
    }

    fun showsInOverflowMenu(flags: FeatureFlags): Boolean = isEnabled(flags)

    fun allowsOpen(flags: FeatureFlags): Boolean = isEnabled(flags)

    /** Cancel / delete — demo blocks structural removals. */
    fun allowsCancelOrDelete(flags: FeatureFlags): Boolean =
        isEnabled(flags) && !DemoModeCatalog.isEnabled(flags)

    /**
     * Map-home overflow order matching product areas:
     * Vehicles → Routes → Navigation (Trip) → Driver → Settings.
     * [ROUTES] is omitted when the flag is off.
     */
    fun overflowDestinations(
        cabViewEnabled: Boolean,
        flags: FeatureFlags? = null,
    ): List<TruckiePrimaryDestination> {
        val showRoutes = flags == null || showsInOverflowMenu(flags)
        val items = mutableListOf(TruckiePrimaryDestination.VEHICLES)
        if (showRoutes) {
            items.add(TruckiePrimaryDestination.ROUTES)
        }
        items.add(TruckiePrimaryDestination.PLAN_TRIP)
        if (cabViewEnabled) {
            items.add(TruckiePrimaryDestination.DRIVER)
        }
        items.add(TruckiePrimaryDestination.SETTINGS)
        return items
    }
}
