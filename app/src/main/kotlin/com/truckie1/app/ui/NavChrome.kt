package com.truckie1.app.ui

import com.truckie1.app.R
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys

/**
 * Primary bottom-nav destinations for Truckie chrome (`ff_nav_chrome`).
 *
 * Order is trip-first for single-owner-operator drivers: Home → Trip (pickups/dropoffs
 * + optimize) → Vehicles → Settings (secondary). Product flags still gate Trip / Vehicles.
 */
enum class TruckiePrimaryDestination(
    val id: String,
    val labelRes: Int,
    val titleRes: Int,
    val contentDescriptionRes: Int? = null,
) {
    HOME("home", R.string.nav_home, R.string.home_title),
    PLAN_TRIP(
        "plan_trip",
        R.string.nav_plan_trip,
        R.string.trip_stops,
        R.string.nav_plan_trip_cd,
    ),
    VEHICLES("vehicles", R.string.nav_vehicles, R.string.vehicle_profiles),
    /** Routes list — overflow menu (ATNA-161); product area between Vehicles and Navigation. */
    ROUTES("routes", R.string.nav_routes, R.string.routes_title, R.string.nav_routes_cd),
    DRIVER("driver", R.string.nav_driver, R.string.driver_title),
    SETTINGS("settings", R.string.nav_settings, R.string.settings),
}

/**
 * Catalog + policy for Material3 TopAppBar / NavigationBar chrome.
 * Gherkin: features/nav_chrome.feature
 *
 * When [com.truckie1.flags.FlagKeys.NAV_CHROME] is on, chrome is a **global fixed** shell: one
 * TopAppBar + NavigationBar at the single-activity NavHost root. Destination
 * content swaps/scrolls in the middle; bars never remount on tab changes.
 */
object NavChromeCatalog {
    /** Trip sits immediately after Home — core job before Vehicles/Settings. */
    val primaryDestinations: List<TruckiePrimaryDestination> =
        listOf(
            TruckiePrimaryDestination.HOME,
            TruckiePrimaryDestination.PLAN_TRIP,
            TruckiePrimaryDestination.VEHICLES,
            TruckiePrimaryDestination.SETTINGS,
        )

    /** Index of the trip tab — asserted so Settings never outranks trip chrome. */
    val tripDestinationIndex: Int = 1

    const val topBarUsesStatusBarInsets: Boolean = true
    const val bottomBarUsesNavigationBarInsets: Boolean = true

    /** Chrome Scaffold lives once at the root — not recreated per screen Activity. */
    const val chromeHostedOnceAtRoot: Boolean = true

    /** Primary tabs use a single-activity Compose NavHost when nav chrome is on. */
    const val usesSingleActivityNavHost: Boolean = true

    const val headerPinnedAtRoot: Boolean = true
    const val footerPinnedAtRoot: Boolean = true
    const val contentOnlyScrollsBetweenBars: Boolean = true

    /**
     * Hard product constraint: Material3 Compose chrome only
     * (Scaffold / TopAppBar / NavigationBar + NavHost). No XML layouts,
     * AppCompat ActionBar, or view-based chrome.
     */
    const val composeOnlyChrome: Boolean = true
    const val allowsXmlLayouts: Boolean = false
    const val allowsAppCompatActionBar: Boolean = false

    const val rootHostActivitySimpleName: String = "MainActivity"
    fun requiredFlag(destination: TruckiePrimaryDestination): String? = when (destination) {
        TruckiePrimaryDestination.PLAN_TRIP -> FlagKeys.MULTI_STOP
        TruckiePrimaryDestination.VEHICLES -> FlagKeys.VEHICLE_PROFILES
        TruckiePrimaryDestination.ROUTES -> FlagKeys.VIEW_CANCEL_ROUTES
        TruckiePrimaryDestination.DRIVER -> FlagKeys.CABVIEW_REDESIGN
        TruckiePrimaryDestination.HOME,
        TruckiePrimaryDestination.SETTINGS,
        -> null
    }

    fun canNavigate(destination: TruckiePrimaryDestination, flags: FeatureFlags): Boolean {
        val required = requiredFlag(destination) ?: return true
        return flags.isEnabled(required)
    }

    fun routeFor(destination: TruckiePrimaryDestination): String = when (destination) {
        TruckiePrimaryDestination.HOME -> TruckieRoutes.HOME
        TruckiePrimaryDestination.PLAN_TRIP -> TruckieRoutes.PLAN_TRIP
        TruckiePrimaryDestination.VEHICLES -> TruckieRoutes.VEHICLES
        TruckiePrimaryDestination.ROUTES -> TruckieRoutes.ROUTES
        TruckiePrimaryDestination.DRIVER -> TruckieRoutes.DRIVER
        TruckiePrimaryDestination.SETTINGS -> TruckieRoutes.SETTINGS
    }

    fun destinationForRoute(route: String?): TruckiePrimaryDestination? {
        val base = TruckieRoutes.baseRoute(route) ?: return null
        return when (base) {
            TruckieRoutes.HOME -> TruckiePrimaryDestination.HOME
            TruckieRoutes.PLAN_TRIP,
            TruckieRoutes.ADD_STOP,
            TruckieRoutes.VIEW_STOP,
            TruckieRoutes.EDIT_STOP,
            TruckieRoutes.BLOCKED_ROUTE,
            -> TruckiePrimaryDestination.PLAN_TRIP
            TruckieRoutes.VEHICLES,
            TruckieRoutes.VEHICLE_EDIT,
            -> TruckiePrimaryDestination.VEHICLES
            TruckieRoutes.ROUTES -> TruckiePrimaryDestination.ROUTES
            TruckieRoutes.DRIVER -> TruckiePrimaryDestination.DRIVER
            TruckieRoutes.SETTINGS,
            TruckieRoutes.LICENSES,
            -> TruckiePrimaryDestination.SETTINGS
            else -> null
        }
    }

    fun showBottomBarForRoute(route: String?): Boolean {
        val base = TruckieRoutes.baseRoute(route) ?: return false
        return base in TruckieRoutes.primaryRoutes
    }

    /**
     * Map-first home owns the full viewport (map + drag sheet). Suppress global
     * TopAppBar / NavigationBar so they do not compete with the sheet.
     * Non-map primary screens keep chrome.
     */
    fun showGlobalChromeForRoute(route: String?, mapHomeEnabled: Boolean): Boolean {
        val base = TruckieRoutes.baseRoute(route) ?: return true
        if (mapHomeEnabled && base == TruckieRoutes.HOME) return false
        return true
    }

    /**
     * CabView: no bottom tab bar (map-first overflow menu). Flag off keeps the
     * previous NavigationBar on non-map screens.
     */
    fun showBottomBarForRoute(
        route: String?,
        mapHomeEnabled: Boolean,
        cabViewEnabled: Boolean = false,
    ): Boolean {
        if (cabViewEnabled) return false
        if (!showGlobalChromeForRoute(route, mapHomeEnabled)) return false
        return showBottomBarForRoute(route)
    }

    fun showTopBarForRoute(route: String?, mapHomeEnabled: Boolean): Boolean =
        showGlobalChromeForRoute(route, mapHomeEnabled)

    /**
     * CabView map-first: primary tabs (Trip / Vehicles / Routes / Settings / Driver)
     * opened from the overflow menu still show Up so the driver can return to the map.
     * Flag off keeps the prior bottom-nav rule (no Up on primary roots).
     */
    fun canNavigateUp(route: String?, cabViewEnabled: Boolean = false): Boolean {
        val base = TruckieRoutes.baseRoute(route) ?: return false
        if (cabViewEnabled) return base != TruckieRoutes.HOME
        return base !in TruckieRoutes.primaryRoutes
    }
}

/** NavHost route ids for the single-activity chrome shell (`ff_nav_chrome`). */
object TruckieRoutes {
    const val HOME = "home"
    const val PLAN_TRIP = "plan_trip"
    const val VEHICLES = "vehicles"
    /** Routes list (`ff_view_cancel_routes`, ATNA-161) — overflow menu. */
    const val ROUTES = "routes"
    const val SETTINGS = "settings"
    /** CabView Driver placeholder. */
    const val DRIVER = "driver"
    /** Settings → Licenses (`ff_licenses_page`, ATNA-116). */
    const val LICENSES = LicensesCatalog.ROUTE
    const val ADD_STOP = "add_stop"
    /** View stop detail (`ff_stop_crud`, ATNA-130). */
    const val VIEW_STOP = "view_stop"
    /** Edit stop (`ff_stop_crud`, ATNA-130). */
    const val EDIT_STOP = "edit_stop"
    const val VEHICLE_EDIT = "vehicle_edit"
    const val BLOCKED_ROUTE = "blocked_route"

    const val ARG_REGO = "rego"
    const val ARG_REASON = "reason"
    const val ARG_STOP_ID = "stopId"

    val primaryRoutes: Set<String> = setOf(HOME, PLAN_TRIP, VEHICLES, SETTINGS)

    const val VEHICLE_EDIT_WITH_REGO = "$VEHICLE_EDIT/{$ARG_REGO}"
    const val BLOCKED_ROUTE_WITH_REASON = "$BLOCKED_ROUTE/{$ARG_REASON}"
    const val VIEW_STOP_WITH_ID = "$VIEW_STOP/{$ARG_STOP_ID}"
    const val EDIT_STOP_WITH_ID = "$EDIT_STOP/{$ARG_STOP_ID}"

    fun vehicleEdit(rego: String? = null): String =
        if (rego.isNullOrBlank()) VEHICLE_EDIT else "$VEHICLE_EDIT/$rego"

    fun blockedRoute(reason: String): String =
        "$BLOCKED_ROUTE/${android.net.Uri.encode(reason)}"

    fun viewStop(stopId: String): String =
        "$VIEW_STOP/${android.net.Uri.encode(stopId)}"

    fun editStop(stopId: String): String =
        "$EDIT_STOP/${android.net.Uri.encode(stopId)}"

    fun baseRoute(route: String?): String? {
        if (route.isNullOrBlank()) return null
        return route.substringBefore('?').substringBefore('/')
    }
}
