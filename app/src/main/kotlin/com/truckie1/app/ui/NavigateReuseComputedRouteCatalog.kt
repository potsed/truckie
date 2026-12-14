package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Navigate reuses already-computed constrained route geometry (ATNA-135).
 *
 * When on, Navigate prefers [MapRoutePolylineSession] Optimise / home-preview
 * [com.truckie1.routing.RoutePath] via existing [com.truckie1.app.routing.ActiveTourPath]
 * `optimisedPath` preference — no full PathRouter tour recalculation and no
 * identical-point polyline redraw. No new navigation stack.
 *
 * Defaults **on**. Requires [com.truckie1.flags.FlagKeys.NAVIGATE] + [com.truckie1.flags.FlagKeys.NAVIGATE_MULTI_STOP].
 *
 * Gherkin: features/navigate_reuse_computed_route.feature
 */
object NavigateReuseComputedRouteCatalog {
    const val FLAG_KEY: String = FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE

    /** Ship / dogfood default after ATNA-135. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    /** Reuse MapRoutePolylineSession Optimise then matching preview. */
    const val prefersPolylineSessionConstrainedPath: Boolean = true
    /** Skip polylineRevision bump when Ready points equal current display. */
    const val skipsIdenticalPolylineRedraw: Boolean = true
    /** Must not introduce a second navigation / routing stack. */
    const val introducesNewNavigationStack: Boolean = false

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE, enabled)
    }
}
