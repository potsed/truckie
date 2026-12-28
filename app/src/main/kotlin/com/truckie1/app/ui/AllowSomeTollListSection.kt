package com.truckie1.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.truckie1.app.R

/** Selection state and callback for the per-road Allow some checkboxes. */
data class TollRoadSelectionUi(
    val disallowedRoads: Set<String>,
    val onRoadAllowedChange: (roadId: String, allowed: Boolean) -> Unit,
)

/**
 * CabView-aligned Allow some toll rows: name, vehicle price, distance.
 * Gherkin: features/allow_some_toll_list.feature
 */
@Composable
fun AllowSomeTollListSection(
    rows: List<AllowSomeTollListCatalog.Row>,
    modifier: Modifier = Modifier,
    selection: TollRoadSelectionUi? = null,
) {
    if (rows.isEmpty()) return
    val rowHeight = if (LocalCabViewEnabled.current) CabViewSpacing.listRowMin else 48.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(AllowSomeTollListCatalog.LIST_TAG),
    ) {
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        if (selection == null) {
            rows.forEach { row ->
                AllowSomeTollRow(row = row, rowHeight = rowHeight)
            }
        } else {
            Text(
                text = stringResource(R.string.settings_toll_road_selection_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = CabViewSpacing.sm),
            )
            rows.groupBy { it.roadId }.forEach { (roadId, roadRows) ->
                SelectableTollRoad(
                    roadRows = roadRows,
                    allowed = roadId !in selection.disallowedRoads,
                    rowHeight = rowHeight,
                    onChange = { selection.onRoadAllowedChange(roadId, it) },
                )
            }
        }
    }
}

@Composable
private fun SelectableTollRoad(
    roadRows: List<AllowSomeTollListCatalog.Row>,
    allowed: Boolean,
    rowHeight: Dp,
    onChange: (Boolean) -> Unit,
) {
    val road = roadRows.first()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowHeight)
                .toggleable(
                    value = allowed,
                    role = Role.Checkbox,
                    onValueChange = onChange,
                )
                .testTag(AllowSomeTollListCatalog.selectionTestTag(road.roadId)),
        ) {
            Checkbox(checked = allowed, onCheckedChange = null, modifier = Modifier.width(CabViewSpacing.minTouch))
            Text(
                text = road.roadName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = CabViewSpacing.sm),
            )
        }
        roadRows.forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = CabViewSpacing.minTouch + CabViewSpacing.sm, bottom = CabViewSpacing.sm)
                    .testTag(AllowSomeTollListCatalog.rowTestTag(row.roadId, row.tollPointId)),
            ) {
                if (!row.tollPointName.equals(road.roadName, ignoreCase = true)) {
                    Text(
                        text = row.tollPointName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CabViewSpacing.sm),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = row.priceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = row.distanceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AllowSomeTollRow(
    row: AllowSomeTollListCatalog.Row,
    rowHeight: androidx.compose.ui.unit.Dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CabViewSpacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .testTag(AllowSomeTollListCatalog.rowTestTag(row.roadId, row.tollPointId)),
    ) {
        Text(
            text = row.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = row.priceLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.End,
            modifier = Modifier.width(
                CabViewSpacing.xl * AllowSomeTollListCatalog.VALUE_COLUMN_WIDTH_MULTIPLIER,
            ),
        )
        Text(
            text = row.distanceLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(
                CabViewSpacing.xl * AllowSomeTollListCatalog.VALUE_COLUMN_WIDTH_MULTIPLIER,
            ),
        )
    }
}
