package com.truckie1.app.ui

import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.RouteNavigateCatalog
import com.truckie1.app.trips.RouteNavigateSession
import com.truckie1.app.trips.RouteStartEndCatalog
import com.truckie1.app.trips.VerifiedAddressCatalog
import com.truckie1.app.trips.VerifiedRouteEndpointBuilder
import com.truckie1.app.trips.VerifiedRouteStopBuilder
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.Route
import com.truckie1.trips.RouteRepository
import com.truckie1.trips.RouteStop
import com.truckie1.trips.RouteSummary
import com.truckie1.trips.StopKind

/**
 * Map-home domain controller (ATNA-90 / P1-5).
 *
 * Owns create-route, add-stop, Navigate session clears, sheet value, demo rebind,
 * heading-up lock, location approach fix, and bridge visibility — so
 * [MapHomeRoute] stays a thin Compose binder.
 *
 * Gherkin: features/map_home_orchestration.feature
 */
class MapHomeController(
    private val routeSession: RouteRepository,
    private val navigateSession: RouteNavigateSession,
    private val polylineSession: MapRoutePolylineSession,
    private val flags: FeatureFlags,
    private val bridgeLoader: () -> List<BridgePoint>,
    private val activeVehicleHeightM: () -> Double?,
    private val clearanceBufferM: () -> Double,
    private val stopIdFactory: () -> String = { newStopId() },
    private val activeVehicleRego: () -> String? = { null },
    private val disallowedTollRoads: () -> Set<String> = { emptySet() },
) {
    var sheetValue: RouteSheetValue = RouteSheetValue.Peek
        private set
    var route: Route? = routeSession.activeRoute()
        private set
    var navigatePathPoints: List<LatLngPoint> =
        navigateSession.activePath()?.points.orEmpty()
        private set
    var polylineRevision: Int = 0
        private set
    var currentLocation: LatLngPoint? = null
        private set
    var headingUpEnabled: Boolean = MapHeadingUpCatalog.isEnabled(flags)
        private set

    /**
     * Non-blank when the last Navigate attempt was blocked / missing endpoints.
     * Surfaced on the route sheet via [MapHomeUiState.routingGeometryNotice]
     * (same strip Optimise / Valhalla degraded already uses) — no silent failure.
     */
    var navigateNotice: String? = null
        private set

    fun setSheetValue(value: RouteSheetValue) {
        sheetValue = value
    }

    /** ATNA-75: data source already swapped; rebind active route + clear navigate. */
    fun onDemoRevision() {
        route = routeSession.activeRoute()
        if (DemoModeCatalog.isEnabled(flags)) {
            navigateSession.clear()
            polylineSession.clear()
            navigatePathPoints = emptyList()
            navigateNotice = null
            polylineRevision += 1
            if (route != null && route!!.stops.isNotEmpty()) {
                sheetValue = RouteSheetValue.Half
            }
        }
    }

    /**
     * @return true when a route was created; false when verified endpoints were required
     * and missing/invalid.
     */
    fun createRoute(input: CreateRouteInput): Boolean {
        val requireStartEnd = RouteStartEndCatalog.requiresEndpointsOnCreate(flags)
        val start = if (requireStartEnd) {
            when (val built = VerifiedRouteEndpointBuilder.build(input.start)) {
                is VerifiedRouteEndpointBuilder.Result.Ok -> built.endpoint
                is VerifiedRouteEndpointBuilder.Result.Err -> return false
            }
        } else {
            null
        }
        val end = if (requireStartEnd) {
            when (val built = VerifiedRouteEndpointBuilder.build(input.end)) {
                is VerifiedRouteEndpointBuilder.Result.Ok -> built.endpoint
                is VerifiedRouteEndpointBuilder.Result.Err -> return false
            }
        } else {
            null
        }
        route = routeSession.createRoute(
            name = input.name,
            dateChoice = input.dateChoice,
            customDate = input.customDate,
            start = start,
            end = end,
            vehicleRego = activeVehicleRego(),
        )
        navigateSession.clear()
        polylineSession.clear()
        navigatePathPoints = emptyList()
        navigateNotice = null
        polylineRevision += 1
        sheetValue = RouteSheetValue.Half
        return true
    }

    /**
     * @return true when a stop was added; false when verified mode rejected free text.
     */
    fun addStop(
        addressLabel: String,
        kind: StopKind,
        suggestion: AddressSuggestion?,
    ): Boolean {
        val requireVerified = VerifiedAddressCatalog.requiresVerifiedSuggestion(flags)
        return when (
            val built = VerifiedRouteStopBuilder.build(
                id = stopIdFactory(),
                kind = kind,
                suggestion = suggestion,
                freeTextLabel = addressLabel,
                requireVerified = requireVerified,
            )
        ) {
            is VerifiedRouteStopBuilder.Result.Ok -> {
                routeSession.addStop(built.stop)
                route = routeSession.activeRoute()
                polylineSession.clear()
                polylineRevision += 1
                true
            }

            is VerifiedRouteStopBuilder.Result.Err -> false
        }
    }

    /**
     * Deletes a stop when [StopCrudCatalog] is on.
     * @return true when the stop was removed (or already absent after remove).
     */
    fun deleteStop(id: String): Boolean {
        if (!StopCrudCatalog.isEnabled(flags)) return false
        routeSession.removeStop(id)
        route = routeSession.activeRoute()
        polylineSession.clear()
        polylineRevision += 1
        return true
    }

    /**
     * Updates an existing stop (verified address when required).
     * @return true when the stop was updated.
     */
    fun updateStop(
        existingId: String,
        addressLabel: String,
        kind: StopKind,
        suggestion: AddressSuggestion?,
        cargo: List<com.truckie1.trips.Cargo> = emptyList(),
    ): Boolean {
        if (!StopCrudCatalog.isEnabled(flags)) return false
        val requireVerified = VerifiedAddressCatalog.requiresVerifiedSuggestion(flags)
        return when (
            val built = VerifiedRouteStopBuilder.build(
                id = existingId,
                kind = kind,
                suggestion = suggestion,
                freeTextLabel = addressLabel,
                requireVerified = requireVerified,
            )
        ) {
            is VerifiedRouteStopBuilder.Result.Ok -> {
                routeSession.updateStop(built.stop.copy(cargo = cargo))
                route = routeSession.activeRoute()
                polylineSession.clear()
                polylineRevision += 1
                true
            }

            is VerifiedRouteStopBuilder.Result.Err -> false
        }
    }

    /** Drop displayed navigation geometry computed with different individual toll choices. */
    fun refreshTollSelection(composer: com.truckie1.routing.MultiStopTourComposer): Boolean {
        val active = navigateSession.activePath() ?: return false
        if (composer.matchesTollSelection(active)) return false
        navigateSession.clear()
        navigatePathPoints = emptyList()
        polylineRevision += 1
        return true
    }

    /** Synchronise home with a stop-first change or a completed background optimisation. */
    fun syncStopFirstRoute(clearNavigation: Boolean) {
        route = routeSession.activeRoute()
        if (clearNavigation) {
            navigateSession.clear()
            navigatePathPoints = emptyList()
            navigateNotice = null
        }
        polylineRevision += 1
    }

    fun findStop(id: String): RouteStop? = routeSession.activeRoute()?.stops?.firstOrNull { it.id == id }

    suspend fun navigate(
        vehicle: Vehicle?,
        selection: NavigationAppSelection,
    ): RouteNavigateSession.Result {
        val bufferM = clearanceBufferM()
        val reuse = NavigateReuseComputedRouteCatalog.isEnabled(flags)
        val previewKey = polylineSession.previewCacheKey(
            route = route,
            vehicle = vehicle,
            bufferM = bufferM,
            bridgePassage = flags.isEnabled(FlagKeys.BRIDGE_PASSAGE),
            valhallaLive = flags.isEnabled(FlagKeys.VALHALLA_LIVE),
            currentLocation = RoutePathFromLocationCatalog.approachFix(
                flags = flags,
                currentLocation = currentLocation,
            ),
            routePathFromLocation = flags.isEnabled(FlagKeys.ROUTE_PATH_FROM_LOCATION),
            disallowedTollRoadIds = disallowedTollRoads(),
        )
        val computed = if (reuse) {
            polylineSession.lastConstrainedPath(previewKey)
        } else {
            polylineSession.lastOptimisedPath()
        }
        val result = navigateSession.start(
            flags = flags,
            route = route,
            vehicle = vehicle,
            bufferM = bufferM,
            selection = selection,
            optimisedPath = computed,
            currentLocation = currentLocation,
        )
        when (result) {
            is RouteNavigateSession.Result.Ready -> {
                val points = result.path.points
                // Home polyline already shows session preview/Optimise; skip revision
                // bump when reuse hits that cache (empty or identical navigate points).
                val skipRedraw = reuse &&
                    computed != null &&
                    NavigateReuseComputedRouteCatalog.skipsIdenticalPolylineRedraw &&
                    (navigatePathPoints.isEmpty() || points == navigatePathPoints)
                navigatePathPoints = points
                navigateNotice = null
                if (!skipRedraw) {
                    polylineRevision += 1
                }
            }

            is RouteNavigateSession.Result.Blocked -> {
                navigateNotice = result.reason
            }

            RouteNavigateSession.Result.MissingEndpoints -> {
                navigateNotice = "Add verified start and end before Navigate"
            }

            RouteNavigateSession.Result.FlagOff -> {
                // Capability gated off — no sheet spam.
                navigateNotice = null
            }
        }
        return result
    }

    /**
     * Updates in-memory heading-up and persists when [flags] is a
     * [com.truckie1.flags.LocalFeatureFlags] (production wiring).
     */
    fun setHeadingUp(locked: Boolean) {
        headingUpEnabled = locked
        val local = flags as? com.truckie1.flags.LocalFeatureFlags ?: return
        MapHeadingUpCatalog.setEnabled(local, enabled = locked)
    }

    fun onLocationFix(fix: LocationFix?) {
        currentLocation = IdlePowerSaveCatalog.committedApproach(
            flags = flags,
            previous = currentLocation,
            candidate = fix?.let { LatLngPoint(it.latitude, it.longitude) },
        )
        StopFirstMapLocation.latest = currentLocation
    }

    fun visibleBridges(showBridgeMarkers: Boolean): List<BridgePoint> {
        if (!showBridgeMarkers) return emptyList()
        return BridgeVisibilityPipeline.filter(
            BridgeVisibilityPipeline.Input(
                bridges = bridgeLoader(),
                flags = flags,
                vehicleHeightM = activeVehicleHeightM(),
                bufferM = clearanceBufferM(),
            ),
        )
    }

    fun summaryStrip(): String = route?.let { RouteSummary.strip(it) } ?: RouteSummary.emptyStrip()

    fun uiState(displayPathPoints: List<LatLngPoint>): MapHomeUiState = MapHomeUiState(
        route = route,
        sheetValue = sheetValue,
        summaryStrip = summaryStrip(),
        navigatePathPoints = displayPathPoints,
    )

    fun requireStartEnd(): Boolean = RouteStartEndCatalog.requiresEndpointsOnCreate(flags)

    fun showNavigateAction(): Boolean = RouteNavigateCatalog.showsNavigateAction(flags)

    fun showOrientationLock(): Boolean = MapHeadingUpCatalog.shouldShowOnMap(flags)

    fun nextDestinationAddress(): String? {
        val navigating = navigatePathPoints.size >= 2
        return NextDestinationDisplayCatalog.displayAddress(
            flags = flags,
            route = route,
            navigating = navigating,
        )
    }
}
