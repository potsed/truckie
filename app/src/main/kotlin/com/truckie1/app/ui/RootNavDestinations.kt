package com.truckie1.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.truckie1.app.AndroidAutoGate
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.profiles.HomeVehicleSummary
import com.truckie1.app.profiles.ManufacturerFluidDataset
import com.truckie1.app.profiles.VehicleDefinitionCatalog
import com.truckie1.app.profiles.VehicleDefinitionFormParser
import com.truckie1.app.profiles.VehicleFormParser
import com.truckie1.app.profiles.toForm
import com.truckie1.app.routing.ActiveTourPath
import com.truckie1.app.routing.GeographicTourOrderCatalog
import com.truckie1.app.routing.ValhallaOptimizedCatalog
import com.truckie1.app.trips.HomeTripSummary
import com.truckie1.app.trips.OptimizeForVehicleGate
import com.truckie1.app.trips.OptimizeResultSummary
import com.truckie1.app.trips.StopFormParser
import com.truckie1.flags.FlagKeys
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.OptimizeResult
import com.truckie1.trips.CargoAction
import com.truckie1.trips.ClearanceCalculator
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.TourOptimizeGoals
import com.truckie1.trips.TripStop
import kotlinx.coroutines.launch

/**
 * Root NavHost destination controllers (ATNA-90 / P1-5).
 * Extracted from TruckieRootNav so the chrome shell stays thin.
 * Legacy Activities are **not** deleted here (ATNA-74).
 *
 * Gherkin: features/map_home_orchestration.feature
 */

internal fun bindHomeState(app: TruckieApp): HomeUiState {
    val activeSummary = HomeVehicleSummary.text(app.featureFlags, app.vehicleProfiles)
    val active = app.vehicleProfiles.activeRego?.let { app.vehicleProfiles.findByRego(it) }
    val clearanceLine = if (activeSummary == null) {
        null
    } else {
        HomeTripSummary.clearanceLine(
            flags = app.featureFlags,
            session = app.tripSession,
            vehicleHeightM = active?.heightM,
            bufferM = app.clearanceBufferM,
        ) ?: app.getString(R.string.set_vehicle_for_clearance)
    }
    val autoStatus = when {
        AndroidAutoGate.isEnabled(app.featureFlags) -> "Android Auto: available"
        !AndroidAutoGate.isSupportedApi() -> app.getString(R.string.auto_unavailable)
        else -> "Android Auto: flag ${FlagKeys.ANDROID_AUTO} off"
    }
    return HomeUiState(
        activeVehicle = activeSummary,
        clearanceLine = clearanceLine,
        tripSummary = HomeTripSummary.text(app.featureFlags, app.tripSession),
        autoStatus = autoStatus,
        showPlanTrip = app.featureFlags.isEnabled(FlagKeys.MULTI_STOP),
        showVehicleProfiles = app.featureFlags.isEnabled(FlagKeys.VEHICLE_PROFILES),
    )
}

@Composable
internal fun ColumnScope.TripStopsRoute(
    app: TruckieApp,
    demoRevision: Int = 0,
    onAddStop: () -> Unit,
    onViewStop: (String) -> Unit = {},
    onBlocked: (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val optimizeScope = rememberCoroutineScope()
    var stops by remember { mutableStateOf(app.tripSession.stops()) }
    var clearanceSummary by remember { mutableStateOf("") }
    var showOptimize by remember {
        mutableStateOf(OptimizeForVehicleGate.isAvailable(app.featureFlags))
    }
    var optimizeGoals by remember { mutableStateOf(TourOptimizeGoals.DEFAULT) }
    var optimizeStatus by remember { mutableStateOf<String?>(null) }

    fun bindList() {
        val current = app.tripSession.stops()
        stops = current
        clearanceSummary = tripClearanceText(app, current)
        showOptimize = OptimizeForVehicleGate.isAvailable(app.featureFlags)
    }

    LaunchedEffect(demoRevision) { bindList() }

    TripStopsScreen(
        stops = stops,
        clearanceSummary = clearanceSummary,
        showOptimize = showOptimize,
        optimizeGoals = optimizeGoals,
        optimizeStatus = optimizeStatus,
        onAddStop = onAddStop,
        showStopCrud = StopCrudCatalog.allowsViewAndEdit(app.featureFlags),
        onViewStop = { stop -> onViewStop(stop.id) },
        onMoveUp = { index ->
            if (index > 0) {
                app.tripSession.moveStop(index, index - 1)
                acceptManualStopOrder(app, clearPath = true)
                bindList()
            }
        },
        onMoveDown = { index ->
            if (index < stops.lastIndex) {
                app.tripSession.moveStop(index, index + 1)
                acceptManualStopOrder(app, clearPath = true)
                bindList()
            }
        },
        onDelete = { stop ->
            app.tripSession.removeStop(stop.id)
            bindList()
        },
        onGoalsChange = { optimizeGoals = it },
        onOptimize = {
            if (!OptimizeForVehicleGate.isAvailable(app.featureFlags)) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.flag_off, FlagKeys.ROUTE_OPTIMIZE),
                    Toast.LENGTH_SHORT,
                ).show()
                return@TripStopsScreen
            }
            val vehicle = app.vehicleProfiles.activeRego?.let { app.vehicleProfiles.findByRego(it) }
            if (vehicle == null) {
                Toast.makeText(context, resources.getString(R.string.optimize_need_vehicle), Toast.LENGTH_SHORT).show()
                return@TripStopsScreen
            }
            val currentStops = app.tripSession.stops()
            if (currentStops.isEmpty()) {
                Toast.makeText(context, resources.getString(R.string.optimize_need_stops), Toast.LENGTH_SHORT).show()
                return@TripStopsScreen
            }
            val geographic = GeographicTourOrderCatalog.isEnabled(app.featureFlags)
            val valhallaOptimized = ValhallaOptimizedCatalog.isEnabled(app.featureFlags)
            val route = app.routeSession.activeRoute()
            // Live /optimized_route and geographic tour both need start→stops→end.
            val useTourWaypoints = (geographic || valhallaOptimized) &&
                route != null && route.hasEndpoints
            val optimizeStops = if (useTourWaypoints) {
                ActiveTourPath.tourStopsFrom(route)
            } else {
                currentStops
            }
            optimizeScope.launch {
                when (
                    val result = app.routeOptimizer.optimize(
                        stops = optimizeStops,
                        vehicle = vehicle,
                        bufferM = app.clearanceBufferM,
                        goals = optimizeGoals,
                    )
                ) {
                    is OptimizeResult.Ok -> {
                        val persisted = if (useTourWaypoints) {
                            GeographicTourOrderCatalog.intermediateStops(result.orderedStops)
                        } else {
                            result.orderedStops
                        }
                        app.tripSession.replaceStops(persisted)
                        app.tripSession.lastOptimizeMode =
                            optimizeGoals.asLegacyMode() ?: OptimizeMode.FASTEST
                        app.mapRoutePolylineSession.rememberOptimised(result.path)
                        acceptManualStopOrder(app, clearPath = false)
                        optimizeStatus = resources.getString(
                            R.string.optimize_success,
                            result.mode.name.lowercase().replaceFirstChar { it.titlecase() },
                            result.route.durationSeconds,
                            OptimizeResultSummary.pathSourceLabel(result),
                        )
                        bindList()
                    }

                    is OptimizeResult.Blocked -> onBlocked(result.reason)
                }
            }
        },
    )
}

private fun acceptManualStopOrder(app: TruckieApp, clearPath: Boolean) {
    if (!StopFirstCatalog.isEnabled(app.featureFlags)) return
    if (clearPath) {
        app.mapRoutePolylineSession.clear()
        app.routeNavigateSession.clear()
    }
    app.stopFirstOptimizer.acceptCurrent()
}

internal fun tripClearanceText(app: TruckieApp, stops: List<TripStop>): String {
    val vehicle = app.vehicleProfiles.activeRego?.let { app.vehicleProfiles.findByRego(it) }
    if (vehicle == null) return app.getString(R.string.set_vehicle_for_clearance)
    val effective = if (app.featureFlags.isEnabled(FlagKeys.STOP_CARGO)) {
        ClearanceCalculator.maxEffectiveHeightAlongTripM(
            vehicleHeightM = vehicle.heightM,
            stops = stops,
            bufferM = app.clearanceBufferM,
        )
    } else {
        ClearanceCalculator.effectiveHeightM(
            vehicleHeightM = vehicle.heightM,
            cargoHeightsM = emptyList(),
            bufferM = app.clearanceBufferM,
        )
    }
    return app.getString(R.string.trip_eff_clearance, "%.2f".format(effective))
}

@Composable
internal fun ColumnScope.VehicleListRoute(
    app: TruckieApp,
    demoRevision: Int = 0,
    onAdd: () -> Unit,
    onEdit: (Vehicle) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var vehicles by remember { mutableStateOf(app.vehicleProfiles.all()) }
    var activeRego by remember { mutableStateOf(app.vehicleProfiles.activeRego) }

    fun bindList() {
        vehicles = app.vehicleProfiles.all()
        activeRego = app.vehicleProfiles.activeRego
    }

    LaunchedEffect(demoRevision) { bindList() }

    VehicleListScreen(
        vehicles = vehicles,
        activeRego = activeRego,
        onAdd = onAdd,
        onSelect = { vehicle ->
            app.vehicleProfiles.setActive(vehicle.rego)
            bindList()
            Toast.makeText(
                context,
                resources.getString(R.string.active_set, vehicle.rego),
                Toast.LENGTH_SHORT,
            ).show()
        },
        onEdit = onEdit,
    )
}

@Composable
internal fun ColumnScope.RoutesListRoute(
    app: TruckieApp,
    demoRevision: Int = 0,
    onOpened: () -> Unit,
    onOpenTrip: (() -> Unit)? = null,
) {
    var rows by remember { mutableStateOf(emptyList<com.truckie1.trips.RouteListRow>()) }
    val allowCancel = ViewCancelRoutesCatalog.allowsCancelOrDelete(app.featureFlags)

    fun bindList() {
        val activeId = app.routeSession.activeRoute()?.id
        rows = app.routeSession.listRoutes().map { route ->
            val vehicleLabel = route.vehicleRego
                ?.let { rego ->
                    app.vehicleProfiles.findByRego(rego)
                        ?.let { "${it.rego} · ${it.nickname}" }
                        ?: rego
                }
                .orEmpty()
            com.truckie1.trips.RouteListRow.from(
                route = route,
                vehicleLabel = vehicleLabel,
                isActive = route.id == activeId,
            )
        }
    }

    LaunchedEffect(demoRevision) { bindList() }

    val stopFirst = StopFirstCatalog.isEnabled(app.featureFlags)
    if (stopFirst) {
        StopFirstRoutesActions(app = app, onOpened = onOpened, onOpenTrip = onOpenTrip)
    }
    RoutesListScreen(
        rows = rows,
        allowCancelOrDelete = allowCancel,
        onOpen = { row ->
            if (!ViewCancelRoutesCatalog.allowsOpen(app.featureFlags)) return@RoutesListScreen
            if (app.routeSession.openRoute(row.id)) {
                if (stopFirst) {
                    app.routeNavigateSession.clear()
                    app.mapRoutePolylineSession.clear()
                }
                onOpened()
            }
        },
        onCancelOrDelete = { row ->
            if (!allowCancel) return@RoutesListScreen
            if (row.isActive) {
                app.routeSession.cancelRoute(row.id)
            } else {
                app.routeSession.deleteRoute(row.id)
            }
            bindList()
        },
    )
}

@Composable
internal fun ColumnScope.AddStopRoute(
    app: TruckieApp,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val pendingCargo = remember { mutableListOf<StopFormParser.CargoInput>() }
    var form by remember {
        mutableStateOf(
            AddStopFormState(cargoEnabled = app.featureFlags.isEnabled(FlagKeys.STOP_CARGO)),
        )
    }
    val cargoEnabled = form.cargoEnabled
    val stopCrud = StopCrudCatalog.isEnabled(app.featureFlags)
    val requireVerified = stopCrud &&
        com.truckie1.app.trips.VerifiedAddressCatalog.requiresVerifiedSuggestion(app.featureFlags)

    if (stopCrud) {
        val autocomplete = remember(app.featureFlags) {
            com.truckie1.app.trips.AddressAutocompleteFactory.create(context, app.featureFlags)
        }
        var editForm by remember {
            mutableStateOf(EditStopFormState(kind = com.truckie1.trips.StopKind.PICKUP_LOAD))
        }
        EditStopScreen(
            state = editForm,
            onChange = { editForm = it },
            onSave = {
                when (
                    val built = com.truckie1.app.trips.VerifiedRouteStopBuilder.build(
                        id = java.util.UUID.randomUUID().toString(),
                        kind = editForm.kind,
                        suggestion = editForm.selectedSuggestion,
                        freeTextLabel = editForm.address,
                        requireVerified = requireVerified,
                    )
                ) {
                    is com.truckie1.app.trips.VerifiedRouteStopBuilder.Result.Err ->
                        Toast.makeText(context, built.message, Toast.LENGTH_SHORT).show()

                    is com.truckie1.app.trips.VerifiedRouteStopBuilder.Result.Ok -> {
                        app.routeSession.addStop(built.stop)
                        Toast.makeText(
                            context,
                            resources.getString(R.string.saved_stop, built.stop.addressLabel),
                            Toast.LENGTH_SHORT,
                        ).show()
                        onSaved()
                    }
                }
            },
            autocomplete = autocomplete,
            requireVerifiedAddress = requireVerified,
            creating = true,
            installedAddressPackStates = app.installedAddressPackStates(),
            featureFlags = app.featureFlags,
            onRequestAddressPackState = { state -> app.requestAddressPackState(state) },
            installedAddressTileIds = app.addressTileSelectionStore.installedTileIds(),
            addressTileCatalog = app.cachedAddressTileCatalog(),
            onRequestAddressPackTile = { tileId -> app.requestAddressPackTiles(listOf(tileId)) },
        )
        return
    }

    AddStopScreen(
        state = form,
        onChange = { form = it },
        onAddAnotherCargo = {
            if (!cargoEnabled) return@AddStopScreen
            stageCurrentCargoRow(form)?.let { pendingCargo += it }
            form = form.copy(
                cargoDescription = "",
                cargoHeightM = "",
                cargoWidthM = "",
                cargoLengthM = "",
                cargoMassT = "",
                cargoAction = CargoAction.PICK_UP,
                pendingCargoLines = pendingCargo.mapIndexed { index, cargo ->
                    val action = if (cargo.action == CargoAction.DROP_OFF.name) "drop" else "pick"
                    "${index + 1}. $action · ${cargo.description} · ${cargo.heightM}m / ${cargo.massT}t"
                },
            )
        },
        onSave = {
            val cargoItems = pendingCargo.toMutableList()
            if (cargoEnabled) {
                stageCurrentCargoRow(form)?.let { cargoItems += it }
            }
            when (
                val result = StopFormParser.parse(
                    StopFormParser.Input(
                        addressLabel = form.address,
                        cargoEnabled = cargoEnabled,
                        cargoItems = cargoItems,
                    ),
                )
            ) {
                is StopFormParser.Result.Err ->
                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()

                is StopFormParser.Result.Ok -> {
                    app.tripSession.addStop(result.stop)
                    Toast.makeText(
                        context,
                        resources.getString(R.string.saved_stop, result.stop.addressLabel),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onSaved()
                }
            }
        },
    )
}

@Composable
internal fun ColumnScope.ViewStopRoute(
    app: TruckieApp,
    stopId: String,
    onEdit: (String) -> Unit,
    onDeleted: () -> Unit,
) {
    val stop = app.routeSession.activeRoute()?.stops?.firstOrNull { it.id == stopId }
    if (stop == null) {
        TruckieBody(text = androidx.compose.ui.res.stringResource(R.string.stop_not_found))
        return
    }
    val demoReadOnly = DemoModeCatalog.isEnabled(app.featureFlags)
    ViewStopScreen(
        stop = stop,
        showActions = StopCrudCatalog.isEnabled(app.featureFlags) && !demoReadOnly,
        onEdit = { onEdit(stop.id) },
        onDelete = {
            app.routeSession.removeStop(stop.id)
            onDeleted()
        },
    )
}

@Composable
internal fun ColumnScope.EditStopRoute(
    app: TruckieApp,
    stopId: String,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val existing = app.routeSession.activeRoute()?.stops?.firstOrNull { it.id == stopId }
    if (existing == null) {
        TruckieBody(text = androidx.compose.ui.res.stringResource(R.string.stop_not_found))
        return
    }
    val requireVerified =
        com.truckie1.app.trips.VerifiedAddressCatalog.requiresVerifiedSuggestion(app.featureFlags)
    val autocomplete = remember(app.featureFlags) {
        com.truckie1.app.trips.AddressAutocompleteFactory.create(context, app.featureFlags)
    }
    val seededSuggestion = if (existing.latitude != null && existing.longitude != null) {
        com.truckie1.app.trips.AddressSuggestion(
            label = existing.addressLabel,
            latitude = existing.latitude,
            longitude = existing.longitude,
        )
    } else {
        null
    }
    var form by remember(existing.id) {
        mutableStateOf(
            EditStopFormState(
                address = existing.addressLabel,
                kind = existing.kind,
                selectedSuggestion = seededSuggestion,
            ),
        )
    }

    EditStopScreen(
        state = form,
        onChange = { form = it },
        onSave = {
            when (
                val built = com.truckie1.app.trips.VerifiedRouteStopBuilder.build(
                    id = existing.id,
                    kind = form.kind,
                    suggestion = form.selectedSuggestion,
                    freeTextLabel = form.address,
                    requireVerified = requireVerified,
                )
            ) {
                is com.truckie1.app.trips.VerifiedRouteStopBuilder.Result.Err ->
                    Toast.makeText(context, built.message, Toast.LENGTH_SHORT).show()

                is com.truckie1.app.trips.VerifiedRouteStopBuilder.Result.Ok -> {
                    app.routeSession.updateStop(built.stop.copy(cargo = existing.cargo))
                    Toast.makeText(
                        context,
                        resources.getString(R.string.saved_stop, built.stop.addressLabel),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onSaved()
                }
            }
        },
        autocomplete = autocomplete,
        requireVerifiedAddress = requireVerified,
        installedAddressPackStates = app.installedAddressPackStates(),
        featureFlags = app.featureFlags,
        onRequestAddressPackState = { state -> app.requestAddressPackState(state) },
        installedAddressTileIds = app.addressTileSelectionStore.installedTileIds(),
        addressTileCatalog = app.cachedAddressTileCatalog(),
        onRequestAddressPackTile = { tileId -> app.requestAddressPackTiles(listOf(tileId)) },
    )
}

internal fun stageCurrentCargoRow(form: AddStopFormState): StopFormParser.CargoInput? {
    val description = form.cargoDescription
    val height = form.cargoHeightM
    val width = form.cargoWidthM
    val length = form.cargoLengthM
    val mass = form.cargoMassT
    if (description.isBlank() && height.isBlank() && width.isBlank() && length.isBlank() && mass.isBlank()) {
        return null
    }
    return StopFormParser.CargoInput(
        action = form.cargoAction.name,
        description = description,
        heightM = height,
        widthM = width,
        lengthM = length,
        massT = mass,
    )
}

@Composable
internal fun VehicleEditRoute(
    app: TruckieApp,
    existingRego: String?,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val showTollTagSerial = ElectronicTollTagCatalog.isEnabled(app.featureFlags)
    val showDefinition = VehicleDefinitionCatalog.isEnabled(app.featureFlags)
    val manufacturerFluids = showDefinition && ManufacturerFluidDataset.isEnabled(app.featureFlags)
    var form by remember {
        val existing = existingRego?.let { app.vehicleProfiles.findByRego(it) }
        val initial = existing?.toEditFormState(
            regoEnabled = false,
            showElectronicTollTagSerial = showTollTagSerial,
            showVehicleDefinitionFields = showDefinition,
        ) ?: VehicleEditFormState(
            showElectronicTollTagSerial = showTollTagSerial,
            showVehicleDefinitionFields = showDefinition,
            roofAccessoryOffsetM = if (showDefinition) "0" else "",
            networkScheme = if (showDefinition) "GENERAL_ACCESS" else "",
        )
        mutableStateOf(
            if (manufacturerFluids) {
                ManufacturerFluidAutofill.refresh(
                    initial.copy(
                        manufacturerFluids = ManufacturerFluidState(
                            enabled = true,
                            matchModelDetails = com.truckie1.app.profiles.GenericVehicleInformationCatalog
                                .isEnabled(app.featureFlags),
                        ),
                    ),
                    ManufacturerFluidDataset.load(context),
                )
            } else {
                initial
            },
        )
    }

    VehicleEditScreen(
        state = form,
        onChange = { form = it },
        onSave = {
            val saveResult = parseVehicleEditSave(form, showDefinition)
            when (saveResult) {
                is VehicleFormParser.Result.Err ->
                    Toast.makeText(context, saveResult.message, Toast.LENGTH_SHORT).show()

                is VehicleFormParser.Result.Ok -> {
                    app.vehicleProfiles.save(saveResult.vehicle)
                    Toast.makeText(
                        context,
                        resources.getString(R.string.saved_vehicle, saveResult.vehicle.rego),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onSaved()
                }
            }
        },
    )
}

internal fun parseVehicleEditSave(
    form: VehicleEditFormState,
    showDefinition: Boolean,
    currentYear: Int = java.time.Year.now().value,
): VehicleFormParser.Result {
    if (showDefinition) {
        return when (
            val parsed = VehicleDefinitionFormParser.parse(
                form.toDefinitionInput(),
                currentYear = currentYear,
                existingMassT = form.existingMassT,
                existingTareT = form.existingTareT,
            )
        ) {
            is VehicleDefinitionFormParser.Result.Err ->
                VehicleFormParser.Result.Err(parsed.message)

            is VehicleDefinitionFormParser.Result.Ok ->
                VehicleFormParser.Result.Ok(parsed.vehicle)
        }
    }
    return VehicleFormParser.parse(
        VehicleFormParser.Input(
            rego = form.rego,
            nickname = form.nickname,
            vehicleType = form.vehicleType,
            make = form.make,
            model = form.model,
            year = form.year,
            heightM = form.heightM,
            widthM = form.widthM,
            lengthM = form.lengthM,
            massT = form.massT,
            tareT = form.tareT,
            gvmT = form.gvmT,
            gcmT = form.gcmT,
            axles = form.axles,
            networkClass = form.networkClass,
            electronicTollTagSerial = form.electronicTollTagSerial,
        ),
    )
}

internal fun Vehicle.toEditFormState(
    regoEnabled: Boolean,
    showElectronicTollTagSerial: Boolean = true,
    showVehicleDefinitionFields: Boolean = false,
): VehicleEditFormState = VehicleEditFormState(
    rego = rego,
    nickname = nickname,
    vehicleType = vehicleType,
    make = make,
    model = model,
    year = year.toString(),
    heightM = if (showVehicleDefinitionFields) unladenHeightM.toString() else heightM.toString(),
    widthM = widthM.toString(),
    lengthM = lengthM.toString(),
    massT = massT.toString(),
    tareT = if (showVehicleDefinitionFields) {
        tareEnteredT?.toString() ?: if (kerbWeightT == null) tareT.toString() else ""
    } else {
        tareT.toString()
    },
    gvmT = gvmT.toString(),
    gcmT = if (showVehicleDefinitionFields) {
        (gcmEnteredT ?: gcmT).toString()
    } else {
        gcmT.toString()
    },
    axles = axleCount.toString(),
    networkClass = networkClass.orEmpty(),
    electronicTollTagSerial = electronicTollTagSerial.orEmpty(),
    showElectronicTollTagSerial = showElectronicTollTagSerial,
    regoEnabled = regoEnabled,
    showVehicleDefinitionFields = showVehicleDefinitionFields,
    unladenHeightM = unladenHeightM.toString(),
    kerbWeightT = kerbWeightT?.toString().orEmpty(),
    presetId = presetId.orEmpty(),
    vin = vin.orEmpty(),
    bodyType = bodyType.orEmpty(),
    roofAccessoryOffsetM = roofAccessoryOffsetM.toString(),
    wheelbaseM = wheelbaseM?.toString().orEmpty(),
    rearOverhangM = rearOverhangM?.toString().orEmpty(),
    brakedTowingT = brakedTowingT?.toString().orEmpty(),
    maxTowballT = maxTowballT?.toString().orEmpty(),
    maxSingleAxleLoadT = maxSingleAxleLoadT?.toString().orEmpty(),
    sundriesAllowanceT = sundriesAllowanceT?.toString().orEmpty(),
    fluids = fluids.toForm(),
    networkScheme = (networkScheme ?: networkClass).orEmpty(),
    isHazmat = isHazmat,
    hardwareUnitId = hardwareUnitId.orEmpty(),
    existingMassT = massT,
    existingTareT = tareT,
)

internal fun VehicleEditFormState.toDefinitionInput(): VehicleDefinitionFormParser.Input = VehicleDefinitionFormParser.Input(
    rego = rego,
    nickname = nickname,
    vehicleType = vehicleType,
    make = make,
    model = model,
    year = year,
    unladenHeightM = unladenHeightM.ifBlank { heightM },
    widthM = widthM,
    lengthM = lengthM,
    kerbWeightT = kerbWeightT,
    gvmT = gvmT,
    axleCount = axles,
    presetId = presetId,
    vin = vin,
    bodyType = bodyType,
    roofAccessoryOffsetM = roofAccessoryOffsetM,
    wheelbaseM = wheelbaseM,
    rearOverhangM = rearOverhangM,
    gcmT = gcmT,
    brakedTowingT = brakedTowingT,
    maxTowballT = maxTowballT,
    maxSingleAxleLoadT = maxSingleAxleLoadT,
    sundriesAllowanceT = sundriesAllowanceT,
    fluids = fluids,
    tareT = tareT,
    networkScheme = networkScheme.ifBlank { networkClass },
    isHazmat = isHazmat,
    hardwareUnitId = hardwareUnitId,
    electronicTollTagSerial = electronicTollTagSerial,
)
