package com.truckie1.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.truckie1.app.TruckieApp
import com.truckie1.app.routing.ValhallaLiveCatalog
import com.truckie1.app.trips.AddressAutocompleteFactory
import com.truckie1.app.trips.GeoPoint
import com.truckie1.app.trips.RouteNavigateSession
import com.truckie1.app.trips.VerifiedAddressCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.routing.LatLngPoint
import kotlinx.coroutines.launch

/**
 * Thin Compose binder for map-home (ATNA-90 / P1-5).
 *
 * Domain mutations live in [MapHomeController]; this file only remembers the
 * controller, derives display path / chrome flags, and wires [MapHomeScreen].
 *
 * Gherkin: features/map_home_orchestration.feature
 */
@Composable
internal fun MapHomeRouteContent(
    app: TruckieApp,
    demoRevision: Int = 0,
    onNavigatePrimary: (TruckiePrimaryDestination) -> Unit,
    onViewStop: (String) -> Unit = {},
    onOpenLegalObligations: () -> Unit = {},
) {
    val context = LocalContext.current
    val controller = remember(app) {
        MapHomeController(
            routeSession = app.routeSession,
            navigateSession = app.routeNavigateSession,
            polylineSession = app.mapRoutePolylineSession,
            flags = app.featureFlags,
            bridgeLoader = { app.bridgePackRepository.loadActive().bridges },
            activeVehicleHeightM = {
                app.vehicleProfiles.activeRego
                    ?.let { app.vehicleProfiles.findByRego(it)?.heightM }
            },
            clearanceBufferM = { app.clearanceBufferM },
            activeVehicleRego = { app.vehicleProfiles.activeRego },
            disallowedTollRoads = { app.tollRoadSelection.effectiveDisallowedRoads() },
        )
    }
    // Force recomposition when controller mutates (plain vars, not Snapshot state).
    var uiTick by remember { mutableIntStateOf(0) }
    fun bump() {
        uiTick += 1
    }
    // Project Butter: location fixes update approach only — do not bump uiTick.
    var approachLocation by remember { mutableStateOf<LatLngPoint?>(null) }

    LaunchedEffect(demoRevision) {
        controller.onDemoRevision()
        bump()
    }
    // Read tick so Compose tracks recompositions after mutations.
    @Suppress("UNUSED_EXPRESSION")
    uiTick

    val showBridgeMarkers = BridgeMarkersCatalog.shouldShow(
        flags = app.featureFlags,
        mapHomeEnabled = true,
    )
    val showStopMarkers = MapStopMarkersCatalog.shouldShow(
        flags = app.featureFlags,
        mapHomeEnabled = true,
    )
    val showRoutePolyline = MapRoutePolylineCatalog.shouldShow(
        flags = app.featureFlags,
        mapHomeEnabled = true,
    )
    val prioritiseStreetLabels = MapStreetLabelPolicy.shouldApply(
        flags = app.featureFlags,
        mapHomeEnabled = true,
    )
    val activeVehicle = remember(app.vehicleProfiles.activeRego, demoRevision, uiTick) {
        app.vehicleProfiles.activeRego?.let { app.vehicleProfiles.findByRego(it) }
    }
    val routingScope = rememberCoroutineScope()
    val composer = app.routeOptimizer
    val disallowedTollRoads = composer.disallowedTollRoadIds
    LaunchedEffect(controller, disallowedTollRoads) {
        if (controller.refreshTollSelection(composer)) bump()
    }
    val stopFirst = rememberStopFirstHome(
        app = app,
        controller = controller,
        demoRevision = demoRevision,
        onChanged = { bump() },
    )
    val displayPathPoints = MapRoutePolylineState.rememberDisplayPoints(
        flags = app.featureFlags,
        mapHomeEnabled = true,
        route = controller.route,
        vehicle = activeVehicle,
        bufferM = app.clearanceBufferM,
        pathRouter = app.pathRouter(),
        composer = composer,
        session = app.mapRoutePolylineSession,
        navigatePathPoints = controller.navigatePathPoints,
        showRoutePolyline = showRoutePolyline,
        revision = controller.polylineRevision + demoRevision + uiTick,
        currentLocation = if (MapHomeButterCatalog.narrowsLocationToApproachState) {
            approachLocation
        } else {
            controller.currentLocation
        },
        deferPreview = stopFirst.defersPreview(app),
    )
    val bridges = remember(
        showBridgeMarkers,
        app.bridgePackRepository,
        app.featureFlags,
        activeVehicle?.heightM,
        app.clearanceBufferM,
        demoRevision,
        uiTick,
    ) {
        controller.visibleBridges(showBridgeMarkers)
    }
    val nextDestinationAddress = remember(
        controller.route,
        controller.navigatePathPoints,
        app.featureFlags.isEnabled(FlagKeys.NEXT_DESTINATION_DISPLAY),
        uiTick,
    ) {
        controller.nextDestinationAddress()
    }

    val cabViewEnabled = CabViewCatalog.isEnabled(app.featureFlags)
    val routingGeometryNotice = remember(
        app.featureFlags,
        controller.navigateNotice,
        uiTick,
        cabViewEnabled,
    ) {
        if (cabViewEnabled) {
            // CabView: no stub/status commentary; block reasons still via navigateNotice only when needed.
            controller.navigateNotice
        } else {
            // Prefer Navigate block reason over Valhalla degraded stub notice.
            controller.navigateNotice
                ?: ValhallaLiveCatalog.homeSheetDegradedNotice(app.featureFlags).ifBlank { null }
        }
    }
    val vehiclePill = remember(activeVehicle, uiTick) {
        VehicleProfilePillFormatter.format(
            heightM = activeVehicle?.heightM,
            massT = activeVehicle?.gvmT,
        )
    }
    var legalDismissed by remember {
        mutableStateOf(app.legalBridgeNoticeStore.isDismissed())
    }
    val packDownloadTermsNotice = rememberPackDownloadTermsNotice(app)
    val navigating = NavigateLocationPointerCatalog.isNavigating(displayPathPoints.size)
    val showLegal = LegalBridgeNoticeCatalog.shouldShowCard(
        cabViewEnabled = cabViewEnabled,
        navigating = navigating,
        dismissed = legalDismissed,
    )
    val stopFirstState = stopFirst?.state()
    androidx.compose.runtime.CompositionLocalProvider(LocalStopFirstSheet provides stopFirstState) {
        MapHomeScreen(
            state = controller.uiState(displayPathPoints = displayPathPoints).copy(
                routingGeometryNotice = routingGeometryNotice,
                summaryStrip = stopFirstSummaryOrRoute(stopFirst, context, controller),
            ),
            onSheetValueChange = {
                controller.setSheetValue(it)
                bump()
            },
            onCreateRoute = { input ->
                controller.createRoute(input)
                app.requestTilesForRoute(routeEndpointTilePoints(input))
                bump()
            },
            onAddStop = { addressLabel, kind, suggestion ->
                controller.addStop(addressLabel, kind, suggestion)
                bump()
            },
            stopCrudEnabled = StopCrudCatalog.showsListActions(app.featureFlags),
            onViewStop = { stop -> onViewStop(stop.id) },
            onDeleteStop = { stop ->
                deleteStopFirst(controller, stopFirst, stop.id)
                bump()
            },
            onNavigateRoute = {
                val selection = app.navigationAppStore.selection { pkg ->
                    app.navigationAppQuery.list().firstOrNull { it.packageName == pkg }?.label
                }
                // ATNA-148: launch Maps from the verified stop sequence immediately —
                // do not wait on Valhalla / PathRouter tour compose (demo cold-cache
                // was 30s–1min on FOSSGIS). In-app constrained path still draws below.
                val tapAtMs = android.os.SystemClock.elapsedRealtime()
                val earlyHandoff = RouteNavigateSession.prepareExternalHandoff(
                    route = stopFirstHandoffRoute(controller),
                    selection = selection,
                )
                earlyHandoff?.let { handoff ->
                    val intent = com.truckie1.app.settings.ExternalNavigationHandoff.buildRouteIntent(
                        packageName = handoff.packageName,
                        origin = handoff.origin,
                        intermediateStops = handoff.intermediateStops,
                        destination = handoff.destination,
                        flags = app.featureFlags,
                    )
                    val launchResult = runCatching { context.startActivity(intent) }
                    val launchMs = android.os.SystemClock.elapsedRealtime() - tapAtMs
                    com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog.logTiming(
                        "handoff_launch_ms=$launchMs " +
                            "stops=${handoff.intermediateStops.size} " +
                            "pkg=${handoff.packageName} " +
                            "ok=${launchResult.isSuccess}",
                    )
                }
                routingScope.launch {
                    val composeStartedAtMs = android.os.SystemClock.elapsedRealtime()
                    when (val result = controller.navigate(activeVehicle, selection)) {
                        is RouteNavigateSession.Result.Ready -> {
                            val composeMs = android.os.SystemClock.elapsedRealtime() - composeStartedAtMs
                            com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog.logTiming(
                                "in_app_path_ready_ms=$composeMs " +
                                    "points=${result.path.points.size} " +
                                    "since_tap_ms=${android.os.SystemClock.elapsedRealtime() - tapAtMs}",
                            )
                            bump()
                            // Handoff already launched eagerly above — do not startActivity again.
                        }

                        else -> bump() // Surface Blocked / MissingEndpoints via navigateNotice
                    }
                }
            },
            onNavigatePrimary = onNavigatePrimary,
            canNavigatePrimary = { destination ->
                NavChromeCatalog.canNavigate(destination, app.featureFlags)
            },
            // Project Butter / ANR: do not open the shared G-NAF SQLite store here.
            // remember{} runs on the main thread — eager shared-store open used to
            // openOrCreateDatabase + FTS upgrade backfill during first composition
            // (blank grey + "Truckie isn't responding"). DeferredAddressAutocomplete
            // resolves the shared store on address focus / first suggest (IO).
            // Also do not recreate on uiTick (GPS bump reopen jank).
            autocomplete = remember(app, app.featureFlags) {
                AddressAutocompleteFactory.create(
                    context = context,
                    flags = app.featureFlags,
                )
            },
            requireVerifiedAddress = VerifiedAddressCatalog.requiresVerifiedSuggestion(app.featureFlags),
            requireStartEnd = controller.requireStartEnd(),
            showNavigateAction = controller.showNavigateAction(),
            showLocationPuck = MapLocationPuck.isEnabled(app.featureFlags),
            navigatingActive = controller.navigatePathPoints.size >= 2,
            locationFollowEnabled = MapLocationFollow.isEnabled(app.featureFlags),
            headingUpEnabled = controller.headingUpEnabled,
            showOrientationLock = controller.showOrientationLock(),
            onOrientationLockChange = { locked ->
                controller.setHeadingUp(locked)
                bump()
            },
            onLocationFixChange = { fix ->
                controller.onLocationFix(fix)
                stopFirst?.onLocationFix()
                if (fix != null) {
                    val point = com.truckie1.app.trips.GeoPoint(fix.latitude, fix.longitude)
                    app.addressPackImportLocation.remember(point)
                    app.requestTilesForTravel(point)
                }
                if (MapHomeButterCatalog.narrowsLocationToApproachState) {
                    approachLocation = controller.currentLocation
                }
                if (MapHomeButterCatalog.bumpsUiTickOnLocationFix) {
                    bump()
                }
            },
            bridges = bridges,
            showBridgeMarkers = showBridgeMarkers,
            showStopMarkers = showStopMarkers,
            prioritiseStreetLabels = prioritiseStreetLabels,
            nextDestinationAddress = nextDestinationAddress,
            vehicleProfilePillLabel = if (cabViewEnabled) vehiclePill else null,
            showLegalBridgeNotice = showLegal,
            onDismissLegalBridgeNotice = {
                app.legalBridgeNoticeStore.dismiss()
                legalDismissed = true
            },
            packDownloadTermsBody = packDownloadTermsNotice.body,
            onDismissPackDownloadTermsNotice = packDownloadTermsNotice.onDismiss,
            onOpenLegalObligations = onOpenLegalObligations,
            cabViewEnabled = cabViewEnabled,
            featureFlags = app.featureFlags,
            existingRouteCountOnDate = { date ->
                app.routeSession.countRoutesOnDate(date.toEpochDay())
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private fun stopFirstSummaryOrRoute(
    stopFirst: StopFirstHome?,
    context: android.content.Context,
    controller: MapHomeController,
): String = if (stopFirst != null) {
    stopFirstSummary(context, controller.route?.stops?.size ?: 0)
} else {
    controller.summaryStrip()
}

private fun deleteStopFirst(
    controller: MapHomeController,
    stopFirst: StopFirstHome?,
    stopId: String,
) {
    if (controller.deleteStop(stopId)) stopFirst?.changed()
}

private fun stopFirstHandoffRoute(controller: MapHomeController) = controller.route?.let {
    DayTripRouting.routeForGeometry(it, controller.currentLocation)
}

private fun stopFirstSummary(context: android.content.Context, count: Int): String = if (count == 0) {
    context.getString(com.truckie1.app.R.string.stop_first_add)
} else {
    context.resources.getQuantityString(com.truckie1.app.R.plurals.stop_first_count, count, count)
}

private fun routeEndpointTilePoints(input: CreateRouteInput): List<GeoPoint> = listOfNotNull(
    input.start?.let { geoPointOrNull(it.latitude, it.longitude) },
    input.end?.let { geoPointOrNull(it.latitude, it.longitude) },
)

private fun geoPointOrNull(
    lat: Double?,
    lon: Double?,
): GeoPoint? {
    if (lat == null || lon == null) return null
    return GeoPoint(lat, lon)
}

private data class PackDownloadTermsNoticeUi(
    val body: String?,
    val onDismiss: () -> Unit,
)

@Composable
private fun rememberPackDownloadTermsNotice(app: TruckieApp): PackDownloadTermsNoticeUi {
    var packDownloadTermsTick by remember { mutableIntStateOf(0) }
    DisposableEffect(app.packDownloadTermsNoticeStore) {
        val unsubscribe = app.packDownloadTermsNoticeStore.addListener {
            packDownloadTermsTick += 1
        }
        onDispose { unsubscribe() }
    }
    val pending = remember(packDownloadTermsTick) {
        app.packDownloadTermsNoticeStore.isPending()
    }
    val acknowledged = remember(packDownloadTermsTick) {
        app.packDownloadTermsNoticeStore.isAcknowledged()
    }
    val showPackDownloadTerms = PackDownloadTermsNoticeCatalog.shouldShow(
        flags = app.featureFlags,
        pending = pending,
        acknowledged = acknowledged,
    )
    val body = if (showPackDownloadTerms) {
        PackDownloadTermsNoticeCatalog.ACKNOWLEDGMENT_BODY
    } else {
        null
    }
    return PackDownloadTermsNoticeUi(
        body = body,
        onDismiss = {
            app.packDownloadTermsNoticeStore.acknowledge()
        },
    )
}
