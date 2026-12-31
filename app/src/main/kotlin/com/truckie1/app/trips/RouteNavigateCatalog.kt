package com.truckie1.app.trips

import com.truckie1.app.routing.ActiveTourPath
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.ui.NavigateMultiStopCatalog
import com.truckie1.app.ui.RoutePathFromLocationCatalog
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.RoutePath
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint

/**
 * Catalog for home Navigate (`ff_navigate`).
 *
 * Path finding is **always** in-app PathRouter (stub until live HTTP) so vehicle
 * constraints can apply. Settings may select an installed nav app for **optional
 * post-route handoff** only — never as a substitute for PathRouter.
 * With `ff_google_maps_route_handoff` (ATNA-134), Google Maps handoff carries
 * start + ordered intermediate stops + end.
 *
 * With `ff_navigate_multi_stop` (defaults on), geometry comes from
 * [ActiveTourPath] / [MultiStopTourComposer] — same ordered PathRouter legs as
 * Optimise + map polyline (ATNA-87). Start→end-only Navigate is deleted.
 * With `ff_route_path_from_location` (ATNA-99), path starts at current location.
 */
object RouteNavigateCatalog {
    const val FLAG: String = FlagKeys.NAVIGATE

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.NAVIGATE)

    fun canNavigate(
        flags: FeatureFlags,
        route: Route?,
        vehicle: Vehicle? = null,
    ): Boolean {
        if (!isEnabled(flags) || route == null || !route.hasEndpoints) return false
        if (NavigateMultiStopCatalog.isEnabled(flags) && vehicle == null) return false
        return true
    }

    fun showsNavigateAction(flags: FeatureFlags): Boolean = isEnabled(flags)
}

/**
 * Starts Navigate: always computes a constrained PathRouter tour in-app for
 * MapLibre. External handoff (when Settings selects an installed app) is
 * prepared from the verified route stop sequence via [prepareExternalHandoff]
 * and must launch **without waiting** on this compose (ATNA-148).
 *
 * [composerProvider] must be the app-owned [MultiStopTourComposer] (same as
 * Optimise / polyline). Production wiring: `TruckieApp.routeOptimizer`.
 */
class RouteNavigateSession(
    private val composerProvider: () -> MultiStopTourComposer,
) {
    private var activePath: RoutePath? = null

    fun activePath(): RoutePath? = activePath

    fun clear() {
        activePath = null
    }

    sealed class Result {
        /**
         * Constrained path ready on the map. [externalHandoff] mirrors
         * [prepareExternalHandoff] for tests / callers that still read Ready;
         * Map-home launches the intent eagerly before compose finishes (ATNA-148).
         */
        data class Ready(
            val path: RoutePath,
            val externalHandoff: ExternalHandoff? = null,
        ) : Result()

        data object FlagOff : Result()
        data object MissingEndpoints : Result()
        data class Blocked(val reason: String) : Result()
    }

    data class ExternalHandoff(
        val packageName: String,
        val label: String,
        /** Route start — Maps Directions origin (ATNA-134). */
        val origin: RouteEndpoint,
        /**
         * Ordered intermediate stops with verified lat/lng (route stop order).
         * Not PathRouter polyline samples.
         */
        val intermediateStops: List<RouteEndpoint>,
        /** Route end — Maps Directions destination. */
        val destination: RouteEndpoint,
    )

    suspend fun start(
        flags: FeatureFlags,
        route: Route?,
        vehicle: Vehicle?,
        bufferM: Double,
        selection: NavigationAppSelection = NavigationAppSelection.InAppTruckie,
        optimisedPath: RoutePath? = null,
        currentLocation: LatLngPoint? = null,
    ): Result {
        if (!RouteNavigateCatalog.isEnabled(flags)) return Result.FlagOff
        if (!NavigateMultiStopCatalog.isEnabled(flags)) return Result.FlagOff
        val routing = route?.let {
            com.truckie1.app.ui.DayTripRouting.routeForGeometry(it, currentLocation)
        }
        if (routing == null || !routing.hasEndpoints) return Result.MissingEndpoints

        val composeStartedAtMs = System.currentTimeMillis()
        val composed = ActiveTourPath.compose(
            route = routing,
            vehicle = vehicle,
            bufferM = bufferM,
            composer = composerProvider(),
            optimisedPath = optimisedPath,
            currentLocation = RoutePathFromLocationCatalog.approachFix(
                flags = flags,
                currentLocation = currentLocation,
            ),
        )
        val composeElapsedMs = System.currentTimeMillis() - composeStartedAtMs
        com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog.logTiming(
            "navigate_compose_ms=$composeElapsedMs " +
                "reused=${optimisedPath != null} " +
                "result=${composed::class.simpleName}",
        )
        val path = when (composed) {
            is ActiveTourPath.Result.Ready -> composed.path

            is ActiveTourPath.Result.MissingEndpoints -> return Result.MissingEndpoints

            is ActiveTourPath.Result.MissingVehicle ->
                return Result.Blocked("Active vehicle required for constrained Navigate")

            is ActiveTourPath.Result.Blocked -> return Result.Blocked(composed.reason)
        }
        activePath = path

        return Result.Ready(
            path = path,
            externalHandoff = prepareExternalHandoff(routing, selection),
        )
    }

    companion object {
        /**
         * Sync handoff payload from the verified route stop sequence.
         * Does **not** call PathRouter / Valhalla — safe to launch Maps while
         * [start] composes the in-app constrained tour (ATNA-148).
         */
        fun prepareExternalHandoff(
            route: Route?,
            selection: NavigationAppSelection,
        ): ExternalHandoff? {
            if (selection.isInApp) return null
            if (route == null || !route.hasEndpoints) return null
            val start = route.start ?: return null
            val end = route.end ?: return null
            return ExternalHandoff(
                packageName = selection.packageName,
                label = selection.label,
                origin = start,
                intermediateStops = orderedIntermediateStops(route),
                destination = end,
            )
        }

        /**
         * Verified intermediate stops in tour order (by [com.truckie1.trips.RouteStop.order]).
         * Skips stops missing coordinates — G-NAF verification is required for handoff.
         */
        fun orderedIntermediateStops(route: Route): List<RouteEndpoint> = route.stops
            .sortedBy { it.order }
            .mapNotNull { stop ->
                val lat = stop.latitude ?: return@mapNotNull null
                val lng = stop.longitude ?: return@mapNotNull null
                RouteEndpoint(
                    addressLabel = stop.addressLabel,
                    latitude = lat,
                    longitude = lng,
                )
            }
    }
}
