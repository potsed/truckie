package com.truckie1.app.ui

import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.NoOpAddressAutocomplete
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.Route
import com.truckie1.trips.RouteStop
import com.truckie1.trips.RouteSummary
import com.truckie1.trips.StopKind
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.UUID
import kotlin.math.roundToInt

data class MapHomeUiState(
    val route: Route?,
    val sheetValue: RouteSheetValue = RouteSheetValue.Peek,
    val summaryStrip: String = RouteSummary.emptyStrip(),
    val navigatePathPoints: List<LatLngPoint> = emptyList(),
    /**
     * ATNA-123: degraded stub PathRouter notice for Create / Optimise / Navigate.
     * Null or blank when live Valhalla road-network geometry is active.
     */
    val routingGeometryNotice: String? = null,
)

/**
 * Map-first home layout host: full-bleed MapLibre + draggable route sheet
 * (peek / half / full). Domain mutations live in [MapHomeController];
 * sheet widgets live in RouteSheetContent.kt (ATNA-90).
 * Global TopAppBar / bottom nav are suppressed for this destination.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapHomeScreen(
    state: MapHomeUiState,
    onSheetValueChange: (RouteSheetValue) -> Unit,
    onCreateRoute: (CreateRouteInput) -> Unit,
    onAddStop: (addressLabel: String, kind: StopKind, suggestion: AddressSuggestion?) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateRoute: () -> Unit = {},
    onNavigatePrimary: (TruckiePrimaryDestination) -> Unit = {},
    canNavigatePrimary: (TruckiePrimaryDestination) -> Boolean = { true },
    autocomplete: AddressAutocomplete = NoOpAddressAutocomplete,
    requireVerifiedAddress: Boolean = false,
    requireStartEnd: Boolean = false,
    showNavigateAction: Boolean = false,
    stopCrudEnabled: Boolean = false,
    onViewStop: (com.truckie1.trips.RouteStop) -> Unit = {},
    onDeleteStop: (com.truckie1.trips.RouteStop) -> Unit = {},
    showLocationPuck: Boolean = false,
    /** Navigate session active — high-accuracy location (`ff_idle_power_save`). */
    navigatingActive: Boolean = false,
    locationFollowEnabled: Boolean = false,
    /** Course-up while following (`ff_map_heading_up`). */
    headingUpEnabled: Boolean = false,
    /** Map-chrome orientation lock (Recenter-style), gated by follow flags. */
    showOrientationLock: Boolean = false,
    onOrientationLockChange: (Boolean) -> Unit = {},
    /** Fused fix for ActiveTourPath approach (ATNA-99). */
    onLocationFixChange: (LocationFix?) -> Unit = {},
    bridges: List<BridgePoint> = emptyList(),
    showBridgeMarkers: Boolean = false,
    showStopMarkers: Boolean = false,
    /** Prefer street names over POI clutter (`ff_map_street_labels`). */
    prioritiseStreetLabels: Boolean = false,
    /**
     * Upcoming stop / end address while Navigate is active
     * (`ff_next_destination_display`). Null hides the banner.
     */
    nextDestinationAddress: String? = null,
    /** CabView Vehicle limit pill label (e.g. `4.3m  42.5t`). */
    vehicleProfilePillLabel: String? = null,
    vehicleRestrictionDetected: Boolean = false,
    /** CabView dismissible legal notice (Navigate, once). */
    showLegalBridgeNotice: Boolean = false,
    onDismissLegalBridgeNotice: () -> Unit = {},
    /** Once-only download acknowledgment pointing to the legal obligations list. */
    packDownloadTermsBody: String? = null,
    onDismissPackDownloadTermsNotice: () -> Unit = {},
    onOpenLegalObligations: () -> Unit = {},
    cabViewEnabled: Boolean = false,
    featureFlags: com.truckie1.flags.LocalFeatureFlags? = null,
    existingRouteCountOnDate: (java.time.LocalDate) -> Int = { 0 },
) {
    var followState by remember { mutableStateOf(MapLocationFollow.initial()) }
    var recenterToken by remember { mutableIntStateOf(0) }
    val app = LocalContext.current.applicationContext as? TruckieApp
    val dragState = remember {
        AnchoredDraggableState(initialValue = state.sheetValue)
    }
    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(state = dragState)
    val sheetScroll = rememberScrollState()

    // Drawer drag counts as user interaction for pack-import throttle.
    LaunchedEffect(dragState, app) {
        var lastOffset = Float.NaN
        snapshotFlow { dragState.offset }
            .collect { offset ->
                if (!lastOffset.isNaN() && offset != lastOffset) {
                    app?.noteUserInteraction()
                }
                lastOffset = offset
            }
    }
    LaunchedEffect(dragState) {
        snapshotFlow { dragState.settledValue }
            .distinctUntilChanged()
            .collect { onSheetValueChange(it) }
    }

    LaunchedEffect(state.sheetValue) {
        // Do not interrupt an in-flight fling/settle — that leaves the sheet mid-anchor.
        if (!dragState.isAnimationRunning &&
            dragState.settledValue != state.sheetValue &&
            dragState.anchors.hasPositionFor(state.sheetValue)
        ) {
            dragState.animateTo(state.sheetValue)
        }
    }

    val nestedScroll = remember(dragState, flingBehavior) {
        RouteSheetSnap.nestedScrollConnection(
            state = dragState,
            flingBehavior = flingBehavior,
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("map_home_root"),
    ) {
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val anchors = remember(containerHeightPx) {
            val offsets = MapHomeCatalog.sheetAnchorOffsets(containerHeightPx)
            DraggableAnchors {
                RouteSheetValue.Peek at offsets.getValue(RouteSheetValue.Peek)
                RouteSheetValue.Half at offsets.getValue(RouteSheetValue.Half)
                RouteSheetValue.Full at offsets.getValue(RouteSheetValue.Full)
            }
        }
        // Sync before draw so requireOffset() is safe on first layout.
        SideEffect {
            if (dragState.anchors != anchors) {
                dragState.updateAnchors(anchors, dragState.targetValue)
            }
        }

        MapLibreMap(
            stops = state.route?.stops.orEmpty(),
            showLocationPuck = showLocationPuck,
            locationFollowEnabled = locationFollowEnabled && showLocationPuck,
            headingUpEnabled = headingUpEnabled && locationFollowEnabled && showLocationPuck,
            followState = followState,
            onFollowStateChange = { followState = it },
            onLocationFixChange = onLocationFixChange,
            recenterToken = recenterToken,
            routePathPoints = state.navigatePathPoints,
            navigatingActive = navigatingActive,
            bridges = bridges,
            showBridgeMarkers = showBridgeMarkers,
            showStopMarkers = showStopMarkers,
            prioritiseStreetLabels = prioritiseStreetLabels,
            modifier = Modifier
                .fillMaxSize()
                .testTag("map_libre_surface"),
        )

        // ATNA-170: Recenter + Navigation are map-layer content — composed
        // before the sheet so the drawer paints over them (not above it).
        if (locationFollowEnabled && showLocationPuck) {
            MapHomeMapLayerControls(
                showOrientationLock = showOrientationLock,
                headingUpEnabled = headingUpEnabled,
                onOrientationLockChange = onOrientationLockChange,
                followState = followState,
                onRecenter = {
                    followState = MapLocationFollow.onRecenter(followState)
                    recenterToken += 1
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        MapHomeOverflowMenu(
            onNavigatePrimary = onNavigatePrimary,
            canNavigatePrimary = canNavigatePrimary,
            cabViewEnabled = cabViewEnabled,
            featureFlags = featureFlags,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp),
        )

        val nextAddress = nextDestinationAddress
        if (!nextAddress.isNullOrBlank()) {
            // Compact phone chip — Auto gets a clearer surface at ATNA-10.
            NextDestinationBanner(
                address = nextAddress,
                cabViewEnabled = cabViewEnabled,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 64.dp, vertical = 8.dp),
            )
        }

        val sheetShape = RoundedCornerShape(
            topStart = if (cabViewEnabled) {
                24.dp
            } else {
                RouteSheetPolishCatalog.topCornerRadiusDp.dp
            },
            topEnd = if (cabViewEnabled) {
                24.dp
            } else {
                RouteSheetPolishCatalog.topCornerRadiusDp.dp
            },
        )
        val contentPad = RouteSheetPolishCatalog.contentHorizontalPaddingDp.dp
        // Visible-height sheet: top offset + height = container bottom. Scroll and
        // nav/IME insets stay inside the on-screen drawer (ATNA-67).
        // Read dragState.offset only in Modifier layout/offset lambdas — it is
        // @FrequentlyChangingValue and must not be sampled during composition.
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val sheetTopOffsetPx = resolveSheetTopOffsetPx(
                        rawOffset = dragState.offset,
                        fallbackOffsetPx = MapHomeCatalog.sheetAnchorOffsets(containerHeightPx)
                            .getValue(dragState.targetValue),
                    )
                    val visibleHeightPx = MapHomeCatalog.visibleSheetHeightPx(
                        containerHeightPx = containerHeightPx,
                        sheetTopOffsetPx = sheetTopOffsetPx,
                    ).roundToInt().coerceAtLeast(0)
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = constraints.maxWidth,
                            maxWidth = constraints.maxWidth,
                            minHeight = visibleHeightPx,
                            maxHeight = visibleHeightPx,
                        ),
                    )
                    layout(placeable.width, visibleHeightPx) {
                        placeable.placeRelative(0, 0)
                    }
                }
                .offset {
                    val sheetTopOffsetPx = resolveSheetTopOffsetPx(
                        rawOffset = dragState.offset,
                        fallbackOffsetPx = MapHomeCatalog.sheetAnchorOffsets(containerHeightPx)
                            .getValue(dragState.targetValue),
                    )
                    IntOffset(
                        x = 0,
                        y = sheetTopOffsetPx
                            .roundToInt()
                            .coerceIn(0, containerHeightPx.roundToInt()),
                    )
                }
                .anchoredDraggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    flingBehavior = flingBehavior,
                )
                .nestedScroll(nestedScroll)
                .clip(sheetShape)
                .testTag("route_drag_sheet")
                .semantics {
                    contentDescription = "Route drag sheet ${dragState.currentValue}"
                },
            shape = sheetShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = RouteSheetPolishCatalog.tonalElevationDp.dp,
            shadowElevation = RouteSheetPolishCatalog.shadowElevationDp.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // Drag handle only — no clickable here so vertical drag reaches
                // AnchoredDraggable (clickable was consuming the gesture).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BottomSheetDefaults.DragHandle(
                        modifier = Modifier.testTag("sheet_drag_handle"),
                        width = RouteSheetPolishCatalog.dragHandleWidthDp.dp,
                        height = RouteSheetPolishCatalog.dragHandleHeightDp.dp,
                        color = if (RouteSheetPolishCatalog.dragHandleUsesOnSurfaceVariant) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        },
                    )
                }

                if (MapHomeCatalog.showsSummaryStrip(dragState.currentValue)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = contentPad)
                            .padding(
                                top = RouteSheetPolishCatalog.peekContentVerticalPaddingDp.dp,
                                bottom = 8.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = state.summaryStrip,
                            style = if (cabViewEnabled) {
                                MaterialTheme.typography.headlineMedium
                            } else if (RouteSheetPolishCatalog.summaryUsesTitleSmall) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("route_summary_strip"),
                        )
                        val pill = vehicleProfilePillLabel
                        if (cabViewEnabled && !pill.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            VehicleProfilePill(
                                label = pill,
                                restrictionDetected = vehicleRestrictionDetected,
                            )
                        }
                    }
                }

                val stopFirst = LocalStopFirstSheet.current
                if (stopFirst != null && MapHomeCatalog.showsStopList(dragState.currentValue)) {
                    StopFirstSheet(
                        state = stopFirst.copy(
                            stopActions = StopFirstListActions(stopCrudEnabled, onViewStop, onDeleteStop),
                        ),
                        route = state.route,
                        autocomplete = autocomplete,
                        onNavigateRoute = if (showNavigateAction) onNavigateRoute else null,
                        routingNotice = if (cabViewEnabled) null else state.routingGeometryNotice,
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .fillMaxWidth()
                            .verticalScroll(sheetScroll)
                            .padding(horizontal = contentPad)
                            .padding(bottom = 24.dp),
                    )
                } else if (MapHomeCatalog.showsCreateRouteForm(dragState.currentValue) ||
                    MapHomeCatalog.showsStopList(dragState.currentValue)
                ) {
                    RouteSheetBody(
                        route = state.route,
                        sheetValue = dragState.currentValue,
                        onCreateRoute = onCreateRoute,
                        onAddStop = onAddStop,
                        onNavigateRoute = onNavigateRoute,
                        autocomplete = autocomplete,
                        requireVerifiedAddress = requireVerifiedAddress,
                        requireStartEnd = requireStartEnd,
                        showNavigateAction = showNavigateAction,
                        stopCrudEnabled = stopCrudEnabled,
                        onViewStop = onViewStop,
                        onDeleteStop = onDeleteStop,
                        routingGeometryNotice = if (cabViewEnabled) {
                            null
                        } else {
                            state.routingGeometryNotice
                        },
                        existingRouteCountOnDate = existingRouteCountOnDate,
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .fillMaxWidth()
                            .verticalScroll(sheetScroll)
                            .padding(horizontal = contentPad)
                            .padding(bottom = 24.dp),
                    )
                }
            }
        }

        if (!packDownloadTermsBody.isNullOrBlank()) {
            PackDownloadTermsNoticeCard(
                body = packDownloadTermsBody,
                onDismiss = onDismissPackDownloadTermsNotice,
                onOpenObligations = onOpenLegalObligations,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 88.dp),
            )
        } else if (showLegalBridgeNotice) {
            LegalBridgeNoticeCard(
                onDismiss = onDismissLegalBridgeNotice,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 88.dp),
            )
        }
    }
}

/**
 * Recenter + Navigation (orientation lock) as map-layer chrome.
 *
 * [followState.showsRecenter] is read here only (Project Butter leaf scope).
 * Padding / styling match [MapChromeIconControls] / [MapControlsUnderDrawerCatalog].
 */
@Composable
private fun MapHomeMapLayerControls(
    showOrientationLock: Boolean,
    headingUpEnabled: Boolean,
    onOrientationLockChange: (Boolean) -> Unit,
    followState: MapFollowState,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        if (showOrientationLock) {
            val lockBottom = if (followState.showsRecenter) {
                MapControlsUnderDrawerCatalog.orientationLockBottomPaddingWhenRecenterVisibleDp.dp
            } else {
                MapControlsUnderDrawerCatalog.orientationLockBottomPaddingWhenRecenterHiddenDp.dp
            }
            MapOrientationLockButton(
                locked = headingUpEnabled,
                onClick = { onOrientationLockChange(!headingUpEnabled) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        end = MapControlsUnderDrawerCatalog.endPaddingDp.dp,
                        bottom = lockBottom,
                    ),
            )
        }

        if (followState.showsRecenter) {
            MapRecenterButton(
                onClick = onRecenter,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        end = MapControlsUnderDrawerCatalog.endPaddingDp.dp,
                        bottom = MapControlsUnderDrawerCatalog.recenterBottomPaddingDp.dp,
                    ),
            )
        }
    }
}

@Composable
private fun MapOrientationLockButton(
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = if (locked) {
        stringResource(R.string.map_orientation_lock_on)
    } else {
        stringResource(R.string.map_orientation_lock_off)
    }
    MapChromeIconButton(
        onClick = onClick,
        imageVector = if (locked) Icons.Filled.Navigation else Icons.Filled.Explore,
        contentDescription = description,
        testTag = MapHeadingUpCatalog.MAP_CONTROL_TEST_TAG,
        modifier = modifier,
    )
}

@Composable
private fun MapRecenterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.map_recenter)
    MapChromeIconButton(
        onClick = onClick,
        imageVector = Icons.Filled.MyLocation,
        contentDescription = description,
        testTag = MapChromeIconControls.RECENTER_TEST_TAG,
        modifier = modifier,
    )
}

/**
 * Shared primary circle FAB used by Recenter and orientation lock.
 * Core requirement: consistent visual treatment — only the glyph differs.
 * CabView: surface circle + ambient shadow (Stitch floating controls).
 */
@Composable
private fun MapChromeIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cabView = LocalCabViewEnabled.current
    if (cabView) {
        CabViewFloatingMapControl(
            onClick = onClick,
            imageVector = imageVector,
            contentDescription = contentDescription,
            testTag = testTag,
            modifier = modifier,
        )
        return
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = MapChromeIconControls.shadowElevationDp.dp,
        modifier = modifier
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription },
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun MapHomeOverflowMenu(
    onNavigatePrimary: (TruckiePrimaryDestination) -> Unit,
    canNavigatePrimary: (TruckiePrimaryDestination) -> Boolean,
    modifier: Modifier = Modifier,
    cabViewEnabled: Boolean = false,
    featureFlags: com.truckie1.flags.FeatureFlags? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        if (cabViewEnabled) {
            CabViewFloatingMapControl(
                onClick = { expanded = true },
                imageVector = Icons.Filled.Menu,
                contentDescription = stringResource(R.string.map_home_menu),
                testTag = "map_home_menu",
            )
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("map_home_menu"),
            ) {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.map_home_menu),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            val destinations = ViewCancelRoutesCatalog.overflowDestinations(
                cabViewEnabled = cabViewEnabled,
                flags = featureFlags,
            )
            destinations.forEach { destination ->
                val enabled = canNavigatePrimary(destination)
                DropdownMenuItem(
                    text = { Text(stringResource(destination.labelRes)) },
                    leadingIcon = {
                        Icon(
                            imageVector = overflowIcon(destination),
                            contentDescription = null,
                        )
                    },
                    enabled = enabled,
                    onClick = {
                        expanded = false
                        onNavigatePrimary(destination)
                    },
                )
            }
        }
    }
}

private fun overflowIcon(destination: TruckiePrimaryDestination): ImageVector = when (destination) {
    TruckiePrimaryDestination.VEHICLES -> Icons.Filled.DirectionsCar
    TruckiePrimaryDestination.ROUTES -> Icons.Filled.Route
    TruckiePrimaryDestination.PLAN_TRIP -> Icons.Filled.Place
    TruckiePrimaryDestination.DRIVER -> Icons.Filled.Person
    TruckiePrimaryDestination.SETTINGS -> Icons.Filled.Settings
    TruckiePrimaryDestination.HOME -> Icons.Filled.Place
}

/**
 * Resolves the sheet top Y for AnchoredDraggable: prefer the live offset when
 * finite; otherwise fall back to the target anchor (first layout / NaN).
 */
internal fun resolveSheetTopOffsetPx(
    rawOffset: Float,
    fallbackOffsetPx: Float,
): Float = if (rawOffset.isNaN()) fallbackOffsetPx else rawOffset

internal fun nearestSheetValue(fraction: Float): RouteSheetValue {
    val peek = MapHomeCatalog.peekFraction
    val half = MapHomeCatalog.halfFraction
    val full = MapHomeCatalog.fullFraction
    val dPeek = kotlin.math.abs(fraction - peek)
    val dHalf = kotlin.math.abs(fraction - half)
    val dFull = kotlin.math.abs(fraction - full)
    return when {
        dPeek <= dHalf && dPeek <= dFull -> RouteSheetValue.Peek
        dHalf <= dFull -> RouteSheetValue.Half
        else -> RouteSheetValue.Full
    }
}

/** Test helper — builds a stop id without leaking UUID into callers. */
fun newStopId(): String = UUID.randomUUID().toString()
