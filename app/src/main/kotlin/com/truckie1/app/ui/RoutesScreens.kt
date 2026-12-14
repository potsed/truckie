package com.truckie1.app.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.trips.RouteListRow
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Routes list (`ff_view_cancel_routes`, ATNA-161).
 *
 * Gherkin: features/view_cancel_routes.feature
 */
@Composable
fun ColumnScope.RoutesListScreen(
    rows: List<RouteListRow>,
    onOpen: (RouteListRow) -> Unit,
    onCancelOrDelete: (RouteListRow) -> Unit,
    allowCancelOrDelete: Boolean = true,
) {
    val cabView = LocalCabViewEnabled.current
    var pending by remember { mutableStateOf<RouteListRow?>(null) }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    }

    if (rows.isEmpty()) {
        TruckieBody(
            text = stringResource(
                if (cabView) R.string.no_routes_yet_cabview else R.string.no_routes_yet,
            ),
            modifier = Modifier.testTag("routes_empty"),
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .testTag("routes_list"),
        ) {
            items(rows, key = { it.id }) { row ->
                RouteListItem(
                    row = row,
                    dateLabel = row.date.format(dateFormatter),
                    cabView = cabView,
                    allowCancelOrDelete = allowCancelOrDelete,
                    onOpen = { onOpen(row) },
                    onCancelOrDelete = { pending = row },
                )
            }
        }
    }

    val confirmRow = pending
    if (confirmRow != null) {
        val isActive = confirmRow.isActive
        AlertDialog(
            onDismissRequest = { pending = null },
            title = {
                Text(
                    text = stringResource(
                        if (isActive) R.string.cancel_route_title else R.string.delete_route_title,
                    ),
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (isActive) {
                            R.string.cancel_route_confirm
                        } else {
                            R.string.delete_route_confirm
                        },
                        confirmRow.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        onCancelOrDelete(confirmRow)
                    },
                    modifier = Modifier.testTag("routes_confirm_destructive"),
                ) {
                    Text(
                        text = stringResource(
                            if (isActive) R.string.cancel_route_action else R.string.delete_route_action,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pending = null },
                    modifier = Modifier.testTag("routes_confirm_dismiss"),
                ) {
                    Text(text = stringResource(R.string.routes_confirm_keep))
                }
            },
        )
    }
}

@Composable
private fun RouteListItem(
    row: RouteListRow,
    dateLabel: String,
    cabView: Boolean,
    allowCancelOrDelete: Boolean,
    onOpen: () -> Unit,
    onCancelOrDelete: () -> Unit,
) {
    val startEnd = when {
        row.startLabel.isNotBlank() && row.endLabel.isNotBlank() ->
            "${row.startLabel} → ${row.endLabel}"
        row.startLabel.isNotBlank() -> row.startLabel
        row.endLabel.isNotBlank() -> row.endLabel
        else -> stringResource(R.string.route_endpoints_missing)
    }
    val stopsLabel = stringResource(R.string.route_stops_count, row.stopsCount)
    val vehicle = row.vehicleLabel.ifBlank { stringResource(R.string.route_vehicle_unknown) }
    val actionLabel = stringResource(
        if (row.isActive) R.string.cancel_route_action else R.string.delete_route_action,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = if (cabView) CabViewSpacing.sm else 8.dp)
            .testTag("route_row_${row.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = startEnd,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stopsLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = vehicle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (allowCancelOrDelete) {
            TruckieTextButton(
                text = actionLabel,
                onClick = onCancelOrDelete,
            )
        }
    }
}
