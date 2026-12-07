package com.truckie1.app.settings

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Google Maps multi-stop route handoff (`ff_google_maps_route_handoff`, ATNA-134).
 *
 * After Navigate computes the constrained in-app PathRouter / Valhalla tour,
 * optional Settings post-route handoff to installed Google Maps opens a
 * Directions URL with **origin (start) + ordered intermediate stops +
 * destination (end)**. Never substitutes Google Maps for in-app routing.
 *
 * Defaults **on**. Requires [FlagKeys.NAVIGATE] for the Navigate action.
 * Settings [NavigationAppPreference] still decides whether an external app opens.
 *
 * Gherkin: features/google_maps_route_handoff.feature
 */
object GoogleMapsRouteHandoffCatalog {
    const val FLAG_KEY: String = FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF

    /** Ship / dogfood default after ATNA-134. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val GOOGLE_MAPS_PACKAGE: String = "com.google.android.apps.maps"

    /** Hard rule: PathRouter / Valhalla always runs in-app first. */
    const val replacesInAppRouting: Boolean = false

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF, enabled)
    }

    fun isGoogleMapsPackage(packageName: String): Boolean =
        packageName == GOOGLE_MAPS_PACKAGE

    /**
     * Multi-stop Directions URL when flag is on and package is Google Maps;
     * otherwise destination-only `google.navigation` scheme.
     */
    fun usesMultiStopDirections(flags: FeatureFlags, packageName: String): Boolean =
        isEnabled(flags) && isGoogleMapsPackage(packageName)
}
