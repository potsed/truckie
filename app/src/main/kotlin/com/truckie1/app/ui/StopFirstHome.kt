package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.GeoPoint
import kotlinx.coroutines.delay

/** Binds the stop-first pull-up to the active data source. */
internal class StopFirstHome(
    private val app: TruckieApp,
    private val controller: MapHomeController,
) {
    private val planner = StopFirstPlanner(
        routes = app.routeSession,
        flags = app.featureFlags,
        location = { controller.currentLocation },
        vehicleRego = { app.vehicleProfiles.activeRego },
        defaults = DailyDefaultStopsCatalog.shared(app),
    )
    var revision by mutableIntStateOf(0)
        private set
    var locationAvailable by mutableStateOf(controller.currentLocation != null)
        private set

    private var onChanged: () -> Unit = {}

    fun bind(onChanged: () -> Unit) {
        this.onChanged = onChanged
    }

    fun changed() {
        app.mapRoutePolylineSession.clear()
        controller.syncStopFirstRoute(clearNavigation = true)
        revision += 1
        onChanged()
    }

    fun onLocationFix() {
        locationAvailable = controller.currentLocation != null
    }

    fun applyDefaults(): Boolean = planner.applyDefaults()

    private fun mutate(action: () -> Boolean): Boolean {
        val ok = action()
        if (ok) changed()
        return ok
    }

    private fun endpoint(action: (AddressSuggestion) -> Boolean, suggestion: AddressSuggestion): Boolean {
        val ok = mutate { action(suggestion) }
        if (ok) {
            val lat = suggestion.latitude
            val lon = suggestion.longitude
            if (lat != null && lon != null) app.requestTilesForRoute(listOf(GeoPoint(lat, lon)))
        }
        return ok
    }

    fun state(): StopFirstSheetState {
        val available = locationAvailable
        val active = app.routeSession.activeRoute()
        val dayTrip = active == null || com.truckie1.trips.DayTripCatalog.isDayTrip(active)
        return StopFirstSheetState(
            start = planner.start,
            end = planner.end,
            roundTrip = planner.roundTrip,
            canUseCurrentLocation = available && planner.canUseCurrentLocation,
            showDailyEndpoints = false,
            readOnly = DemoModeCatalog.isEnabled(app.featureFlags),
            notice = app.stopFirstOptimizer.blockedReason(),
            optimizing = app.stopFirstOptimizer.isPending(),
            actions = StopFirstSheetActions(
                onAddStop = { suggestion, kind ->
                    val ok = mutate { planner.addStop(suggestion, kind) }
                    val lat = suggestion.latitude
                    val lon = suggestion.longitude
                    if (ok && lat != null && lon != null) {
                        app.requestTilesForRoute(listOf(GeoPoint(lat, lon)))
                    }
                    ok
                },
                onSetStart = { endpoint(planner::setStart, it) },
                onSetEnd = { endpoint(planner::setEnd, it) },
                onUseCurrentLocation = { mutate(planner::useCurrentLocation) },
                onRoundTrip = { enabled -> mutate { planner.setRoundTrip(enabled) } },
            ),
        )
    }
}

@Composable
internal fun rememberStopFirstHome(
    app: TruckieApp,
    controller: MapHomeController,
    demoRevision: Int,
    onChanged: () -> Unit,
): StopFirstHome? {
    if (!StopFirstCatalog.isEnabled(app.featureFlags)) return null
    val home = remember(app, controller, demoRevision) { StopFirstHome(app, controller) }
    home.bind(onChanged)
    LaunchedEffect(home, demoRevision) {
        if (home.applyDefaults()) home.changed()
    }

    val optimizer = app.stopFirstOptimizer
    val route = controller.route
    val vehicle = app.vehicleProfiles.activeRego?.let { app.vehicleProfiles.findByRego(it) }
    val tolls = app.tollRoadSelection.effectiveDisallowedRoads()
    LaunchedEffect(
        home,
        route,
        vehicle,
        app.clearanceBufferM,
        app.effectiveTollPreference(),
        tolls,
        home.revision,
    ) {
        if (optimizer.isPending()) {
            delay(OPTIMISE_DEBOUNCE_MS)
            val before = app.routeSession.activeRoute()
            val result = optimizer.optimizeActive()
            if (result != StopFirstOptimizer.Result.Stale) {
                val reordered = before != app.routeSession.activeRoute()
                controller.syncStopFirstRoute(clearNavigation = reordered)
                onChanged()
            }
        } else {
            // Restore this route's cached optimised path after returning to the map.
            optimizer.optimizeActive()
        }
    }
    return home
}

private const val OPTIMISE_DEBOUNCE_MS = 300L

internal fun StopFirstHome?.defersPreview(app: TruckieApp): Boolean {
    if (this == null) return false
    val optimizer = app.stopFirstOptimizer
    return optimizer.isPending() || optimizer.blockedReason() != null
}
