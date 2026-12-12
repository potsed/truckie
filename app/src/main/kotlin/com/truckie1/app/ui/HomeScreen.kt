package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.truckie1.app.R

data class HomeUiState(
    val activeVehicle: String?,
    val clearanceLine: String?,
    val tripSummary: String?,
    val autoStatus: String,
    val showPlanTrip: Boolean,
    val showVehicleProfiles: Boolean,
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    onPlanTrip: () -> Unit,
    onVehicleProfiles: () -> Unit,
    onSettings: () -> Unit,
) {
    val cabView = LocalCabViewEnabled.current
    if (cabView) {
        CabViewListHome(
            state = state,
            onPlanTrip = onPlanTrip,
            onVehicleProfiles = onVehicleProfiles,
            onSettings = onSettings,
        )
        return
    }
    if (state.activeVehicle != null) {
        TruckieBody(text = state.activeVehicle)
        if (state.clearanceLine != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TruckieBody(text = state.clearanceLine)
        }
    }
    if (state.tripSummary != null) {
        Spacer(modifier = Modifier.height(8.dp))
        TruckieBody(text = state.tripSummary)
    }
    Spacer(modifier = Modifier.height(24.dp))
    if (state.showPlanTrip) {
        TruckiePrimaryButton(
            text = stringResource(R.string.plan_trip),
            onClick = onPlanTrip,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    if (state.showVehicleProfiles) {
        TruckiePrimaryButton(
            text = stringResource(R.string.vehicle_profiles),
            onClick = onVehicleProfiles,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    TruckiePrimaryButton(
        text = stringResource(R.string.settings),
        onClick = onSettings,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(16.dp))
    TruckieBody(text = state.autoStatus)
}

/** CabView list-home fallback when `ff_map_home` is off — brand-first, no Auto status. */
@Composable
private fun CabViewListHome(
    state: HomeUiState,
    onPlanTrip: () -> Unit,
    onVehicleProfiles: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("cabview_list_home_brand"),
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.md))
        if (state.activeVehicle != null) {
            Text(
                text = state.activeVehicle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("cabview_list_home_vehicle"),
            )
            if (state.clearanceLine != null) {
                Spacer(modifier = Modifier.height(CabViewSpacing.xs))
                Text(
                    text = state.clearanceLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.tripSummary != null) {
            Spacer(modifier = Modifier.height(CabViewSpacing.sm))
            Text(
                text = state.tripSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("cabview_list_home_trip"),
            )
        }
        Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        if (state.showPlanTrip) {
            CabViewPrimaryButton(
                text = stringResource(R.string.plan_trip),
                onClick = onPlanTrip,
                amber = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        }
        if (state.showVehicleProfiles) {
            CabViewSecondaryButton(
                text = stringResource(R.string.vehicle_profiles),
                onClick = onVehicleProfiles,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        }
        CabViewSecondaryButton(
            text = stringResource(R.string.settings),
            onClick = onSettings,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
