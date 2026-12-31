package com.truckie1.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressAutocompleteFactory
import com.truckie1.app.trips.GeoPoint
import com.truckie1.app.trips.RouteStartEndCatalog
import com.truckie1.app.trips.VerifiedRouteEndpointBuilder
import com.truckie1.flags.FlagKeys

/** Secondary route management, opened from the map menu. */
@Composable
internal fun StopFirstRoutesActions(
    app: TruckieApp,
    onOpened: () -> Unit,
    onOpenTrip: (() -> Unit)?,
) {
    val context = LocalContext.current
    var creating by remember { mutableStateOf(false) }
    val demo = DemoModeCatalog.isEnabled(app.featureFlags)

    fun openHome() {
        app.routeNavigateSession.clear()
        app.mapRoutePolylineSession.clear()
        onOpened()
    }

    if (!demo) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = {
                    val dayId = com.truckie1.trips.DayTripCatalog.idFor(java.time.LocalDate.now().toEpochDay())
                    if (!app.routeSession.openRoute(dayId)) {
                        app.routeSession.replaceActive(null)
                    }
                    openHome()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("routes_new_stops"),
            ) {
                Text(stringResource(R.string.stop_first_new_stops))
            }
            OutlinedButton(
                onClick = { creating = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("routes_create"),
            ) {
                Text(stringResource(R.string.stop_first_create_route))
            }
        }
    }
    if (onOpenTrip != null && app.featureFlags.isEnabled(FlagKeys.MULTI_STOP) &&
        app.routeSession.activeRoute() != null
    ) {
        TextButton(
            onClick = onOpenTrip,
            modifier = Modifier.fillMaxWidth().testTag("routes_stop_order"),
        ) {
            Text(stringResource(R.string.stop_first_trip_order))
        }
    }
    Spacer(modifier = Modifier.height(12.dp))

    if (creating) {
        StopFirstCreateRouteDialog(
            app = app,
            onDismiss = { creating = false },
            onCreated = {
                creating = false
                openHome()
            },
        )
    }
}

@Composable
private fun StopFirstCreateRouteDialog(
    app: TruckieApp,
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                val autocomplete = remember(app, app.featureFlags) {
                    AddressAutocompleteFactory.create(context, app.featureFlags)
                }
                val gnafAutocomplete = remember(autocomplete) {
                    com.truckie1.app.trips.GnafOnlyAddressAutocomplete(autocomplete)
                }
                StopFirstCreateRouteForm(
                    onCreateRoute = { input ->
                        if (createManagedRoute(app, input)) onCreated()
                    },
                    autocomplete = gnafAutocomplete,
                    requireStartEnd = RouteStartEndCatalog.requiresEndpointsOnCreate(app.featureFlags),
                    existingRouteCountOnDate = { date ->
                        app.routeSession.countRoutesOnDate(date.toEpochDay())
                    },
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(stringResource(R.string.stop_first_cancel))
                }
            }
        }
    }
}

private fun createManagedRoute(app: TruckieApp, input: CreateRouteInput): Boolean {
    if (DemoModeCatalog.isEnabled(app.featureFlags)) return false
    val requireEndpoints = RouteStartEndCatalog.requiresEndpointsOnCreate(app.featureFlags)
    val start = (VerifiedRouteEndpointBuilder.build(input.start) as? VerifiedRouteEndpointBuilder.Result.Ok)?.endpoint
    val end = (VerifiedRouteEndpointBuilder.build(input.end) as? VerifiedRouteEndpointBuilder.Result.Ok)?.endpoint
    if (requireEndpoints && (start == null || end == null)) return false
    app.routeSession.createRoute(
        name = input.name,
        dateChoice = input.dateChoice,
        customDate = input.customDate,
        start = start,
        end = end,
        vehicleRego = app.vehicleProfiles.activeRego,
    )
    app.requestTilesForRoute(listOfNotNull(start, end).map { GeoPoint(it.latitude, it.longitude) })
    return true
}
