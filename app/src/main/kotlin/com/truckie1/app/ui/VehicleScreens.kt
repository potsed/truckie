package com.truckie1.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.profiles.VehicleFluidForm
import com.truckie1.profiles.Vehicle
import com.truckie1.profiles.VehicleDefinitionRules

data class VehicleEditFormState(
    val rego: String = "",
    val nickname: String = "",
    val vehicleType: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val heightM: String = "",
    val widthM: String = "",
    val lengthM: String = "",
    val massT: String = "",
    val tareT: String = "",
    val gvmT: String = "",
    val gcmT: String = "",
    val axles: String = "",
    val networkClass: String = "",
    /** Optional e-TAG serial (ATNA-132); empty = no tag. */
    val electronicTollTagSerial: String = "",
    /** When false, hide the e-TAG serial field (flag off). */
    val showElectronicTollTagSerial: Boolean = true,
    val regoEnabled: Boolean = true,
    /** When true, show definition fields and hide the Mass (t) input. */
    val showVehicleDefinitionFields: Boolean = false,
    val unladenHeightM: String = "",
    val kerbWeightT: String = "",
    val presetId: String = "",
    val myCode: String = "",
    val vin: String = "",
    val bodyType: String = "",
    val roofAccessoryOffsetM: String = "",
    val wheelbaseM: String = "",
    val rearOverhangM: String = "",
    val brakedTowingT: String = "",
    val maxTowballT: String = "",
    val maxSingleAxleLoadT: String = "",
    val sundriesAllowanceT: String = "",
    val networkScheme: String = "",
    val isHazmat: Boolean = false,
    val hardwareUnitId: String = "",
    /** Preserved stored massT when editing. Not shown on the definition form. */
    val existingMassT: Double? = null,
    /** Preserved stored tareT when editing. Not shown as kerb weight. */
    val existingTareT: Double? = null,
    val fluidsExpanded: Boolean = false,
    val fluids: VehicleFluidForm = VehicleFluidForm(),
    val manufacturerFluids: ManufacturerFluidState = ManufacturerFluidState(),
)

@Composable
fun ColumnScope.VehicleListScreen(
    vehicles: List<Vehicle>,
    activeRego: String?,
    onAdd: () -> Unit,
    onSelect: (Vehicle) -> Unit,
    onEdit: (Vehicle) -> Unit,
) {
    val cabView = LocalCabViewEnabled.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cabView) {
            CabViewPrimaryButton(
                text = stringResource(R.string.add_vehicle_cabview),
                onClick = onAdd,
            )
        } else {
            TruckiePrimaryButton(text = stringResource(R.string.add_vehicle), onClick = onAdd)
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    if (!cabView) {
        TruckieBody(text = stringResource(R.string.tap_row_set_active))
        Spacer(modifier = Modifier.height(12.dp))
    }
    if (vehicles.isEmpty()) {
        TruckieBody(
            text = stringResource(
                if (cabView) R.string.no_vehicles_yet_cabview else R.string.no_vehicles_yet,
            ),
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = true)) {
            items(vehicles, key = { it.rego }) { vehicle ->
                VehicleRow(
                    vehicle = vehicle,
                    isActive = vehicle.rego == activeRego,
                    cabView = cabView,
                    onSelect = { onSelect(vehicle) },
                    onEdit = { onEdit(vehicle) },
                )
            }
        }
    }
}

@Composable
private fun VehicleRow(
    vehicle: Vehicle,
    isActive: Boolean,
    cabView: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (cabView) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = vehicle.rego,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (isActive) {
                        Text(
                            text = stringResource(R.string.vehicle_active_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier
                                .padding(start = CabViewSpacing.sm)
                                .background(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(999.dp),
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = "${vehicle.nickname} · ${"%.1f".format(vehicle.heightM)}m",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "${if (isActive) "★" else " "} ${vehicle.rego}  ${vehicle.vehicleType}  ${"%.1f".format(vehicle.heightM)}m",
                    color = TruckiePalette.Navy,
                )
                Text(
                    text = "${vehicle.nickname} · ${vehicle.make} ${vehicle.model} (${vehicle.year})",
                    color = TruckiePalette.Navy,
                )
            }
        }
        TruckieTextButton(text = stringResource(R.string.edit), onClick = onEdit)
    }
}

@Composable
fun VehicleEditScreen(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    onSave: () -> Unit,
) {
    val cabView = LocalCabViewEnabled.current
    Column(modifier = Modifier.fillMaxWidth()) {
        if (state.showVehicleDefinitionFields) {
            VehicleDefinitionFields(state, onChange, onSave, cabView)
        } else if (cabView) {
            VehicleSectionHeader(stringResource(R.string.vehicle_section_identity))
            TruckieField(
                value = state.rego,
                onValueChange = { onChange(state.copy(rego = it)) },
                label = stringResource(R.string.hint_rego),
                enabled = state.regoEnabled,
                keyboardType = KeyboardType.Ascii,
            )
            TruckieField(state.nickname, { onChange(state.copy(nickname = it)) }, stringResource(R.string.hint_nickname))
            TruckieField(state.vehicleType, { onChange(state.copy(vehicleType = it)) }, stringResource(R.string.hint_vehicle_type))
            TruckieField(state.make, { onChange(state.copy(make = it)) }, stringResource(R.string.hint_make))
            TruckieField(state.model, { onChange(state.copy(model = it)) }, stringResource(R.string.hint_model))
            TruckieField(state.year, { onChange(state.copy(year = it)) }, stringResource(R.string.hint_year), KeyboardType.Number)

            VehicleSectionHeader(stringResource(R.string.vehicle_section_dimensions))
            TruckieField(state.heightM, { onChange(state.copy(heightM = it)) }, stringResource(R.string.hint_height_m), KeyboardType.Decimal)
            TruckieField(state.widthM, { onChange(state.copy(widthM = it)) }, stringResource(R.string.hint_width_m), KeyboardType.Decimal)
            TruckieField(state.lengthM, { onChange(state.copy(lengthM = it)) }, stringResource(R.string.hint_length_m), KeyboardType.Decimal)

            VehicleSectionHeader(stringResource(R.string.vehicle_section_mass))
            TruckieField(state.massT, { onChange(state.copy(massT = it)) }, stringResource(R.string.hint_mass_t), KeyboardType.Decimal)
            TruckieField(state.tareT, { onChange(state.copy(tareT = it)) }, stringResource(R.string.hint_tare_t), KeyboardType.Decimal)
            TruckieField(state.gvmT, { onChange(state.copy(gvmT = it)) }, stringResource(R.string.hint_gvm_t), KeyboardType.Decimal)
            TruckieField(state.gcmT, { onChange(state.copy(gcmT = it)) }, stringResource(R.string.hint_gcm_t), KeyboardType.Decimal)
            TruckieField(state.axles, { onChange(state.copy(axles = it)) }, stringResource(R.string.hint_axles), KeyboardType.Number)
            TruckieField(state.networkClass, { onChange(state.copy(networkClass = it)) }, stringResource(R.string.hint_network_class))

            if (state.showElectronicTollTagSerial) {
                VehicleSectionHeader(stringResource(R.string.vehicle_section_toll))
                TruckieField(
                    state.electronicTollTagSerial,
                    { onChange(state.copy(electronicTollTagSerial = it)) },
                    stringResource(R.string.hint_electronic_toll_tag_serial),
                    KeyboardType.Ascii,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            CabViewPrimaryButton(
                text = stringResource(R.string.save),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TruckieField(
                value = state.rego,
                onValueChange = { onChange(state.copy(rego = it)) },
                label = stringResource(R.string.hint_rego),
                enabled = state.regoEnabled,
                keyboardType = KeyboardType.Ascii,
            )
            TruckieField(state.nickname, { onChange(state.copy(nickname = it)) }, stringResource(R.string.hint_nickname))
            TruckieField(state.vehicleType, { onChange(state.copy(vehicleType = it)) }, stringResource(R.string.hint_vehicle_type))
            TruckieField(state.make, { onChange(state.copy(make = it)) }, stringResource(R.string.hint_make))
            TruckieField(state.model, { onChange(state.copy(model = it)) }, stringResource(R.string.hint_model))
            TruckieField(state.year, { onChange(state.copy(year = it)) }, stringResource(R.string.hint_year), KeyboardType.Number)
            TruckieField(state.heightM, { onChange(state.copy(heightM = it)) }, stringResource(R.string.hint_height_m), KeyboardType.Decimal)
            TruckieField(state.widthM, { onChange(state.copy(widthM = it)) }, stringResource(R.string.hint_width_m), KeyboardType.Decimal)
            TruckieField(state.lengthM, { onChange(state.copy(lengthM = it)) }, stringResource(R.string.hint_length_m), KeyboardType.Decimal)
            TruckieField(state.massT, { onChange(state.copy(massT = it)) }, stringResource(R.string.hint_mass_t), KeyboardType.Decimal)
            TruckieField(state.tareT, { onChange(state.copy(tareT = it)) }, stringResource(R.string.hint_tare_t), KeyboardType.Decimal)
            TruckieField(state.gvmT, { onChange(state.copy(gvmT = it)) }, stringResource(R.string.hint_gvm_t), KeyboardType.Decimal)
            TruckieField(state.gcmT, { onChange(state.copy(gcmT = it)) }, stringResource(R.string.hint_gcm_t), KeyboardType.Decimal)
            TruckieField(state.axles, { onChange(state.copy(axles = it)) }, stringResource(R.string.hint_axles), KeyboardType.Number)
            TruckieField(state.networkClass, { onChange(state.copy(networkClass = it)) }, stringResource(R.string.hint_network_class))
            if (state.showElectronicTollTagSerial) {
                TruckieField(
                    state.electronicTollTagSerial,
                    { onChange(state.copy(electronicTollTagSerial = it)) },
                    stringResource(R.string.hint_electronic_toll_tag_serial),
                    KeyboardType.Ascii,
                )
                TruckieBody(text = stringResource(R.string.electronic_toll_tag_serial_help))
            }
            Spacer(modifier = Modifier.height(16.dp))
            TruckiePrimaryButton(
                text = stringResource(R.string.save),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VehicleDefinitionFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    onSave: () -> Unit,
    cabView: Boolean,
) {
    val change = rememberManufacturerFluidChange(state, onChange)
    VehicleDefinitionIdentityFields(state, change, cabView)
    VehicleDefinitionDimensionFields(state, change, cabView)
    VehicleDefinitionWeightFields(state, change, cabView)
    VehicleFluidFields(state, change)
    if (state.showElectronicTollTagSerial) {
        VehicleDefinitionTollFields(state, change, cabView)
    }
    Spacer(modifier = Modifier.height(16.dp))
    VehicleDefinitionSaveButton(cabView, onSave)
}

@Composable
private fun VehicleDefinitionIdentityFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    cabView: Boolean,
) {
    if (cabView) {
        VehicleSectionHeader(stringResource(R.string.vehicle_section_identity))
    }
    TruckieField(
        value = state.rego,
        onValueChange = { onChange(state.copy(rego = it)) },
        label = stringResource(R.string.hint_rego),
        enabled = state.regoEnabled,
        keyboardType = KeyboardType.Ascii,
    )
    TruckieField(state.nickname, { onChange(state.copy(nickname = it)) }, stringResource(R.string.hint_nickname))
    TruckieField(state.vehicleType, { onChange(state.copy(vehicleType = it)) }, stringResource(R.string.hint_vehicle_type))
    TruckieField(state.make, { onChange(state.copy(make = it)) }, stringResource(R.string.hint_make))
    TruckieField(state.model, { onChange(state.copy(model = it)) }, stringResource(R.string.hint_model))
    TruckieField(state.year, { onChange(state.copy(year = it)) }, stringResource(R.string.hint_year), KeyboardType.Number)
    TruckieField(state.vin, { onChange(state.copy(vin = it)) }, stringResource(R.string.hint_vin), KeyboardType.Ascii)
    TruckieField(state.bodyType, { onChange(state.copy(bodyType = it)) }, stringResource(R.string.hint_body_type))
    TruckieField(state.myCode, { onChange(state.copy(myCode = it)) }, stringResource(R.string.hint_my_code))
    TruckieField(state.presetId, { onChange(state.copy(presetId = it)) }, stringResource(R.string.hint_preset_id))
}

@Composable
private fun VehicleDefinitionDimensionFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    cabView: Boolean,
) {
    if (cabView) {
        VehicleSectionHeader(stringResource(R.string.vehicle_section_dimensions))
    }
    TruckieField(
        state.unladenHeightM,
        { onChange(state.copy(unladenHeightM = it, heightM = it)) },
        stringResource(R.string.hint_unladen_height_m),
        KeyboardType.Decimal,
    )
    TruckieField(state.widthM, { onChange(state.copy(widthM = it)) }, stringResource(R.string.hint_width_m), KeyboardType.Decimal)
    TruckieField(state.lengthM, { onChange(state.copy(lengthM = it)) }, stringResource(R.string.hint_length_m), KeyboardType.Decimal)
    TruckieField(
        state.roofAccessoryOffsetM,
        { onChange(state.copy(roofAccessoryOffsetM = it)) },
        stringResource(R.string.hint_roof_offset_m),
        KeyboardType.Decimal,
    )
    TruckieField(
        state.wheelbaseM,
        { onChange(state.copy(wheelbaseM = it)) },
        stringResource(R.string.hint_wheelbase_m),
        KeyboardType.Decimal,
    )
    TruckieField(
        state.rearOverhangM,
        { onChange(state.copy(rearOverhangM = it)) },
        stringResource(R.string.hint_rear_overhang_m),
        KeyboardType.Decimal,
    )
}

@Composable
private fun VehicleDefinitionWeightFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    cabView: Boolean,
) {
    if (cabView) {
        VehicleSectionHeader(stringResource(R.string.vehicle_section_weight))
    }
    TruckieField(
        state.kerbWeightT,
        { onChange(state.copy(kerbWeightT = it)) },
        stringResource(R.string.hint_kerb_weight_t),
        KeyboardType.Decimal,
    )
    TruckieBody(text = stringResource(R.string.kerb_weight_help))
    TruckieField(
        state.tareT,
        { onChange(state.copy(tareT = it)) },
        stringResource(R.string.hint_tare_optional_t),
        KeyboardType.Decimal,
    )
    TruckieField(state.gvmT, { onChange(state.copy(gvmT = it)) }, stringResource(R.string.hint_gvm_t), KeyboardType.Decimal)
    TruckieField(state.gcmT, { onChange(state.copy(gcmT = it)) }, stringResource(R.string.hint_gcm_optional_t), KeyboardType.Decimal)
    TruckieField(state.axles, { onChange(state.copy(axles = it)) }, stringResource(R.string.hint_axles), KeyboardType.Number)
    TruckieField(
        state.sundriesAllowanceT,
        { onChange(state.copy(sundriesAllowanceT = it)) },
        stringResource(R.string.hint_sundries_allowance_t),
        KeyboardType.Decimal,
    )
    TruckieBody(text = stringResource(R.string.sundries_allowance_help))
    TruckieField(
        state.maxSingleAxleLoadT,
        { onChange(state.copy(maxSingleAxleLoadT = it)) },
        stringResource(R.string.hint_max_single_axle_load_t),
        KeyboardType.Decimal,
    )
    TruckieField(
        state.brakedTowingT,
        { onChange(state.copy(brakedTowingT = it)) },
        stringResource(R.string.hint_braked_towing_t),
        KeyboardType.Decimal,
    )
    TruckieField(
        state.maxTowballT,
        { onChange(state.copy(maxTowballT = it)) },
        stringResource(R.string.hint_max_towball_t),
        KeyboardType.Decimal,
    )
    VehicleDefinitionNetworkFields(state, onChange)
    VehicleCalculatedSummary(state)
}

@Composable
private fun VehicleDefinitionNetworkFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
) {
    TruckieField(
        state.networkScheme,
        { onChange(state.copy(networkScheme = it, networkClass = it)) },
        stringResource(R.string.hint_network_scheme),
    )
    TruckieField(
        state.hardwareUnitId,
        { onChange(state.copy(hardwareUnitId = it)) },
        stringResource(R.string.hint_hardware_unit_id),
    )
    TruckieField(
        if (state.isHazmat) "yes" else "no",
        { onChange(state.copy(isHazmat = it.trim().equals("yes", ignoreCase = true))) },
        stringResource(R.string.hint_hazmat),
    )
}

@Composable
private fun VehicleDefinitionTollFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
    cabView: Boolean,
) {
    if (cabView) {
        VehicleSectionHeader(stringResource(R.string.vehicle_section_toll))
    }
    TruckieField(
        state.electronicTollTagSerial,
        { onChange(state.copy(electronicTollTagSerial = it)) },
        stringResource(R.string.hint_electronic_toll_tag_serial),
        KeyboardType.Ascii,
    )
}

@Composable
private fun VehicleDefinitionSaveButton(
    cabView: Boolean,
    onSave: () -> Unit,
) {
    if (cabView) {
        CabViewPrimaryButton(
            text = stringResource(R.string.save),
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        TruckiePrimaryButton(
            text = stringResource(R.string.save),
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun VehicleCalculatedSummary(state: VehicleEditFormState) {
    val height = state.unladenHeightM.toDoubleOrNull()
    val roof = state.roofAccessoryOffsetM.toDoubleOrNull() ?: 0.0
    val kerb = state.kerbWeightT.toDoubleOrNull()
    val gvm = state.gvmT.toDoubleOrNull()
    val gcm = state.gcmT.toDoubleOrNull()
    val axles = state.axles.toIntOrNull()
    if (height == null || kerb == null || gvm == null) return
    if (axles == null || axles <= 0) return
    val sundries = state.sundriesAllowanceT.toDoubleOrNull()
        ?: VehicleDefinitionRules.defaultSundriesAllowanceT(gvm, gcm)
    val totalHeight = height + roof
    val ready = kerb + sundries
    val cargo = gvm - ready
    val axle = state.maxSingleAxleLoadT.toDoubleOrNull() ?: (gvm / axles)
    TruckieBody(
        text = stringResource(
            R.string.vehicle_calculated_summary,
            "%.3f".format(totalHeight),
            "%.3f".format(ready),
            "%.3f".format(cargo),
            "%.3f".format(axle),
        ),
    )
    if (ready > gvm) {
        TruckieBody(text = stringResource(R.string.vehicle_overloaded_warning))
    }
}

@Composable
private fun VehicleFluidFields(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
) {
    val fluids = state.fluids
    TruckieTextButton(
        text = stringResource(
            if (state.fluidsExpanded) R.string.hide_advanced_fluids else R.string.show_advanced_fluids,
        ),
        onClick = { onChange(state.copy(fluidsExpanded = !state.fluidsExpanded)) },
    )
    if (!state.fluidsExpanded) return
    if (ManufacturerFluidAutofill.enabled(state)) {
        ManufacturerFluidControls(state, onChange)
    } else {
        TruckieBody(text = stringResource(R.string.fluid_capacity_help))
    }
    FluidCapacityFields(fluids) { updated -> onChange(state.copy(fluids = updated)) }
}

@Composable
private fun FluidCapacityFields(
    fluids: VehicleFluidForm,
    onChange: (VehicleFluidForm) -> Unit,
) {
    FluidPair(
        fluids.fuelCapacityL,
        fluids.fuelSpec,
        R.string.hint_fuel_capacity_l,
        R.string.hint_fuel_spec,
    ) { c, s ->
        onChange(fluids.copy(fuelCapacityL = c, fuelSpec = s))
    }
    FluidPair(
        fluids.adBlueCapacityL,
        fluids.adBlueSpec,
        R.string.hint_adblue_capacity_l,
        R.string.hint_adblue_spec,
    ) { c, s ->
        onChange(fluids.copy(adBlueCapacityL = c, adBlueSpec = s))
    }
    FluidPair(
        fluids.washerCapacityL,
        fluids.washerSpec,
        R.string.hint_washer_capacity_l,
        R.string.hint_washer_spec,
    ) { c, s ->
        onChange(fluids.copy(washerCapacityL = c, washerSpec = s))
    }
    FluidPair(
        fluids.brakeFluidCapacityL,
        fluids.brakeFluidSpec,
        R.string.hint_brake_capacity_l,
        R.string.hint_brake_spec,
    ) { c, s ->
        onChange(fluids.copy(brakeFluidCapacityL = c, brakeFluidSpec = s))
    }
    FluidCapacityRest(fluids, onChange)
}

@Composable
private fun FluidCapacityRest(
    fluids: VehicleFluidForm,
    onChange: (VehicleFluidForm) -> Unit,
) {
    FluidPair(
        fluids.hydraulicFluidCapacityL,
        fluids.hydraulicFluidSpec,
        R.string.hint_hydraulic_capacity_l,
        R.string.hint_hydraulic_spec,
    ) { c, s ->
        onChange(fluids.copy(hydraulicFluidCapacityL = c, hydraulicFluidSpec = s))
    }
    FluidPair(
        fluids.powerSteeringCapacityL,
        fluids.powerSteeringSpec,
        R.string.hint_power_steering_capacity_l,
        R.string.hint_power_steering_spec,
    ) { c, s ->
        onChange(fluids.copy(powerSteeringCapacityL = c, powerSteeringSpec = s))
    }
    FluidPair(
        fluids.engineOilCapacityL,
        fluids.engineOilSpec,
        R.string.hint_engine_oil_capacity_l,
        R.string.hint_engine_oil_spec,
    ) { c, s ->
        onChange(fluids.copy(engineOilCapacityL = c, engineOilSpec = s))
    }
    FluidPair(
        fluids.coolantCapacityL,
        fluids.coolantSpec,
        R.string.hint_coolant_capacity_l,
        R.string.hint_coolant_spec,
    ) { c, s ->
        onChange(fluids.copy(coolantCapacityL = c, coolantSpec = s))
    }
    FluidPair(
        fluids.transmissionOilCapacityL,
        fluids.transmissionOilSpec,
        R.string.hint_transmission_capacity_l,
        R.string.hint_transmission_spec,
    ) { c, s ->
        onChange(fluids.copy(transmissionOilCapacityL = c, transmissionOilSpec = s))
    }
}

@Composable
private fun FluidPair(
    capacity: String,
    spec: String,
    capacityLabel: Int,
    specLabel: Int,
    onChange: (String, String) -> Unit,
) {
    TruckieField(capacity, { onChange(it, spec) }, stringResource(capacityLabel), KeyboardType.Decimal)
    TruckieField(spec, { onChange(capacity, it) }, stringResource(specLabel))
}

@Composable
private fun VehicleSectionHeader(title: String) {
    Spacer(modifier = Modifier.height(CabViewSpacing.md))
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = CabViewSpacing.xs),
    )
}

@Composable
fun TruckieField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
) {
    val cabView = LocalCabViewEnabled.current
    val focused = if (cabView) MaterialTheme.colorScheme.primary else TruckiePalette.Navy
    val unfocused = if (cabView) {
        MaterialTheme.colorScheme.outline
    } else {
        TruckiePalette.Navy.copy(alpha = 0.5f)
    }
    val textColor = if (cabView) MaterialTheme.colorScheme.onSurface else TruckiePalette.Navy
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedBorderColor = focused,
            unfocusedBorderColor = unfocused,
            focusedLabelColor = focused,
            unfocusedLabelColor = textColor,
            cursorColor = focused,
            disabledTextColor = textColor.copy(alpha = 0.7f),
        ),
    )
}
