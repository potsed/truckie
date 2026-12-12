package com.truckie1.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.trips.CargoAction
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.TourOptimizeGoals
import com.truckie1.trips.TripStop
import com.truckie1.trips.TripStopSummary

@Composable
fun ColumnScope.TripStopsScreen(
    stops: List<TripStop>,
    clearanceSummary: String,
    showOptimize: Boolean,
    optimizeStatus: String?,
    onAddStop: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onDelete: (TripStop) -> Unit,
    onViewStop: (TripStop) -> Unit = {},
    showStopCrud: Boolean = false,
    onOptimize: () -> Unit,
    /** Fastest + Cost Effective checkboxes (both on by default = AND). */
    optimizeGoals: TourOptimizeGoals = TourOptimizeGoals.DEFAULT,
    onGoalsChange: (TourOptimizeGoals) -> Unit = {},
    /**
     * Legacy single-axis radio shim — prefer [optimizeGoals] / [onGoalsChange].
     * When provided without goals callbacks, maps to checkbox goals.
     */
    optimizeMode: OptimizeMode = optimizeGoals.asLegacyMode() ?: OptimizeMode.FASTEST,
    onModeChange: (OptimizeMode) -> Unit = {},
    /** Optional PathRouter-optimised order / source line (ATNA-68). Default null keeps RootNav call sites unchanged. */
    optimizeOrderSummary: String? = null,
) {
    val cabView = LocalCabViewEnabled.current
    // CabView: no clearance / set-vehicle status strip — stop list + Optimise only.
    if (!cabView) {
        TruckieBody(text = clearanceSummary)
        Spacer(modifier = Modifier.height(12.dp))
    }
    if (stops.isEmpty()) {
        TruckieBody(
            text = stringResource(
                if (LocalCabViewEnabled.current) {
                    R.string.no_stops_yet_cabview
                } else {
                    R.string.no_stops_yet
                },
            ),
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = true)) {
            itemsIndexed(stops, key = { _, stop -> stop.id }) { index, stop ->
                StopRow(
                    title = TripStopSummary.title(index, stop),
                    onMoveUp = { onMoveUp(index) },
                    onMoveDown = { onMoveDown(index) },
                    onDelete = { onDelete(stop) },
                    onView = if (showStopCrud) {
                        { onViewStop(stop) }
                    } else {
                        null
                    },
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    TruckiePrimaryButton(
        text = stringResource(
            if (cabView) R.string.add_stop_cabview else R.string.add_stop,
        ),
        onClick = onAddStop,
        modifier = Modifier.fillMaxWidth(),
    )
    if (showOptimize) {
        Spacer(modifier = Modifier.height(12.dp))
        // CabView: checkboxes + Optimize only — no "Optimize for this vehicle" lead-in.
        if (!cabView) {
            TruckieBody(text = stringResource(R.string.optimize_for_vehicle))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OptimizeGoalCheckbox(
                label = stringResource(R.string.optimize_fastest),
                checked = optimizeGoals.preferFastest,
                onCheckedChange = { checked ->
                    val next = optimizeGoals.copy(preferFastest = checked)
                    onGoalsChange(next)
                    next.asLegacyMode()?.let(onModeChange)
                },
            )
            OptimizeGoalCheckbox(
                label = stringResource(R.string.optimize_cost_effective),
                checked = optimizeGoals.preferCostEffective,
                onCheckedChange = { checked ->
                    val next = optimizeGoals.copy(preferCostEffective = checked)
                    onGoalsChange(next)
                    next.asLegacyMode()?.let(onModeChange)
                },
            )
        }
        if (cabView) {
            CabViewPrimaryButton(
                text = stringResource(R.string.run_optimize),
                onClick = onOptimize,
                amber = true,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TruckiePrimaryButton(
                text = stringResource(R.string.run_optimize),
                onClick = onOptimize,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (optimizeStatus != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TruckieBody(text = optimizeStatus)
        }
        // CabView: hide PathRouter order commentary line.
        if (optimizeOrderSummary != null && !cabView) {
            Spacer(modifier = Modifier.height(4.dp))
            TruckieBody(text = optimizeOrderSummary)
        }
    }
}

@Composable
private fun OptimizeGoalCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cabView = LocalCabViewEnabled.current
    val accent = if (cabView) {
        MaterialTheme.colorScheme.primary
    } else {
        TruckiePalette.Navy
    }
    val checkmark = if (cabView) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        TruckiePalette.OnPrimary
    }
    Row(
        modifier = Modifier
            .selectable(
                selected = checked,
                onClick = { onCheckedChange(!checked) },
                role = Role.Checkbox,
            )
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                uncheckedColor = accent,
                checkmarkColor = checkmark,
            ),
        )
        Text(text = label, color = MaterialTheme.colorScheme.onBackground)
    }
}

/** Mutually exclusive pick-up / drop-off on the add-stop cargo form. */
@Composable
private fun CargoActionRadio(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = if (LocalCabViewEnabled.current) {
        MaterialTheme.colorScheme.primary
    } else {
        TruckiePalette.Navy
    }
    Row(
        modifier = Modifier
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = accent,
                unselectedColor = accent,
            ),
        )
        Text(text = label, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun StopRow(
    title: String,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onView: (() -> Unit)? = null,
) {
    val cabView = LocalCabViewEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (onView != null) {
            TruckieTextButton(text = stringResource(R.string.view), onClick = onView)
        }
        TruckieTextButton(
            text = stringResource(if (cabView) R.string.move_up_cabview else R.string.move_up),
            onClick = onMoveUp,
        )
        TruckieTextButton(
            text = stringResource(if (cabView) R.string.move_down_cabview else R.string.move_down),
            onClick = onMoveDown,
        )
        TruckieTextButton(
            text = stringResource(if (cabView) R.string.delete_cabview else R.string.delete),
            onClick = onDelete,
        )
    }
}

data class AddStopFormState(
    val address: String = "",
    val cargoEnabled: Boolean = false,
    /** CabView: cargo dims start collapsed (Stitch add/edit stop). */
    val cargoExpanded: Boolean = false,
    val cargoAction: CargoAction = CargoAction.PICK_UP,
    val cargoDescription: String = "",
    val cargoHeightM: String = "",
    val cargoWidthM: String = "",
    val cargoLengthM: String = "",
    val cargoMassT: String = "",
    val pendingCargoLines: List<String> = emptyList(),
)

/**
 * Add-stop form. Address field is search-shaped for a future **verified autocomplete**
 * provider — [onAddressQueryChanged] is the hook; no geocoder ships in the nav-chrome PR.
 */
@Composable
fun AddStopScreen(
    state: AddStopFormState,
    onChange: (AddStopFormState) -> Unit,
    onAddAnotherCargo: () -> Unit,
    onSave: () -> Unit,
    onAddressQueryChanged: ((String) -> Unit)? = null,
) {
    val cabView = LocalCabViewEnabled.current
    TruckieField(
        value = state.address,
        onValueChange = { value ->
            onChange(state.copy(address = value))
            onAddressQueryChanged?.invoke(value)
        },
        label = stringResource(R.string.hint_address),
    )
    if (state.cargoEnabled) {
        val showCargoFields = !cabView || state.cargoExpanded
        Spacer(modifier = Modifier.height(16.dp))
        if (cabView) {
            TruckieTextButton(
                text = stringResource(
                    if (state.cargoExpanded) {
                        R.string.cargo_collapse_cabview
                    } else {
                        R.string.cargo_expand_cabview
                    },
                ),
                onClick = { onChange(state.copy(cargoExpanded = !state.cargoExpanded)) },
                modifier = Modifier.testTag("add_stop_cargo_toggle"),
            )
        } else {
            TruckieBody(text = stringResource(R.string.cargo_at_stop))
        }
        if (showCargoFields) {
            if (cabView) {
                Spacer(modifier = Modifier.height(8.dp))
                TruckieBody(text = stringResource(R.string.cargo_at_stop))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CargoActionRadio(
                    label = stringResource(R.string.pick_up),
                    selected = state.cargoAction == CargoAction.PICK_UP,
                    onClick = { onChange(state.copy(cargoAction = CargoAction.PICK_UP)) },
                )
                CargoActionRadio(
                    label = stringResource(R.string.drop_off),
                    selected = state.cargoAction == CargoAction.DROP_OFF,
                    onClick = { onChange(state.copy(cargoAction = CargoAction.DROP_OFF)) },
                )
            }
            TruckieField(
                state.cargoDescription,
                { onChange(state.copy(cargoDescription = it)) },
                stringResource(R.string.hint_cargo_description),
            )
            TruckieField(
                state.cargoHeightM,
                { onChange(state.copy(cargoHeightM = it)) },
                stringResource(R.string.hint_height_m),
                KeyboardType.Decimal,
            )
            TruckieField(
                state.cargoWidthM,
                { onChange(state.copy(cargoWidthM = it)) },
                stringResource(R.string.hint_width_m),
                KeyboardType.Decimal,
            )
            TruckieField(
                state.cargoLengthM,
                { onChange(state.copy(cargoLengthM = it)) },
                stringResource(R.string.hint_length_m),
                KeyboardType.Decimal,
            )
            TruckieField(
                state.cargoMassT,
                { onChange(state.copy(cargoMassT = it)) },
                stringResource(R.string.hint_mass_t),
                KeyboardType.Decimal,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TruckiePrimaryButton(
                text = stringResource(R.string.add_another_cargo),
                onClick = onAddAnotherCargo,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.pendingCargoLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                TruckieBody(text = state.pendingCargoLines.joinToString("\n"))
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    TruckiePrimaryButton(
        text = stringResource(R.string.save_stop),
        onClick = onSave,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun BlockedRouteScreen(
    reason: String,
    onEditStops: () -> Unit,
    onEditVehicle: () -> Unit,
) {
    if (LocalCabViewEnabled.current) {
        TruckieTitle(text = stringResource(R.string.blocked_route_title))
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        TruckieBody(text = reason)
        Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        CabViewPrimaryButton(
            text = stringResource(R.string.edit_stops),
            onClick = onEditStops,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        CabViewSecondaryButton(
            text = stringResource(R.string.edit_vehicle),
            onClick = onEditVehicle,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        TruckieBody(text = reason)
        Spacer(modifier = Modifier.height(24.dp))
        TruckiePrimaryButton(
            text = stringResource(R.string.edit_stops),
            onClick = onEditStops,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        TruckiePrimaryButton(
            text = stringResource(R.string.edit_vehicle),
            onClick = onEditVehicle,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
