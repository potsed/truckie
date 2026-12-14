package com.truckie1.app.settings

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Google Maps multi-stop route handoff (`ff_google_maps_route_handoff`, ATNA-134 /
 * ATNA-148).
 *
 * On Navigate, Settings-selected Google Maps opens a Directions URL with
 * **origin (start) + ordered intermediate stops + destination (end)** from the
 * verified route stop sequence. Launch is **eager** (ATNA-148): it must not wait
 * on PathRouter / Valhalla tour composition — in-app constrained geometry still
 * draws on MapLibre in parallel. Never substitutes Google Maps for in-app routing.
 *
 * Defaults **on**. Requires [com.truckie1.flags.FlagKeys.NAVIGATE] for the Navigate action.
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

    /** Hard rule: PathRouter / Valhalla always runs in-app (never replaced). */
    const val replacesInAppRouting: Boolean = false

    /**
     * ATNA-148: Maps intent launches from the route stop sequence as soon as
     * Navigate is tapped — not after Valhalla / PathRouter Ready.
     */
    const val launchesBeforeInAppPathReady: Boolean = true

    const val LOG_TAG: String = "TruckieMapsHandoff"

    /**
     * Dogfood timing line (`adb logcat -s TruckieMapsHandoff`). Safe under JVM
     * unit tests where `android.util.Log` is not mocked.
     */
    fun logTiming(message: String) {
        runCatching { android.util.Log.i(LOG_TAG, message) }
    }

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
