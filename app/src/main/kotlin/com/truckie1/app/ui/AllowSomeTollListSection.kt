package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R

/**
 * Allow some toll rows: name, vehicle price, distance.
 * Gherkin: features/allow_some_toll_list.feature
 */
@Composable
fun AllowSomeTollListSection(
    rows: List<AllowSomeTollListCatalog.Row>,
    modifier: Modifier = Modifier,
    selection: TollRoadSelectionUi? = null,
) {
    if (rows.isEmpty()) return
    SettingsTheme {
        SettingsStack(modifier = modifier.testTag(AllowSomeTollListCatalog.LIST_TAG)) {
            if (selection == null) {
                SettingsGroup(items = rows) { row -> TollPointBlock(row, row.name) }
            } else {
                rows.groupBy { it.roadId }.forEach { (roadId, roadRows) ->
                    SelectableTollRoad(
                        roadRows = roadRows,
                        allowed = roadId !in selection.disallowedRoads,
                        onChange = { selection.onRoadAllowedChange(roadId, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableTollRoad(
    roadRows: List<AllowSomeTollListCatalog.Row>,
    allowed: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val road = roadRows.first()
    // A null entry is the road's checkbox row.
    SettingsGroup(items = listOf<AllowSomeTollListCatalog.Row?>(null) + roadRows) { row ->
        if (row == null) {
            SettingsCheckboxRow(
                label = road.roadName,
                checked = allowed,
                tag = AllowSomeTollListCatalog.selectionTestTag(road.roadId),
                onChange = onChange,
            )
        } else {
            TollPointBlock(row, row.tollPointName.takeUnless { it.equals(row.roadName, ignoreCase = true) })
        }
    }
}

@Composable
private fun TollPointBlock(
    row: AllowSomeTollListCatalog.Row,
    name: String?,
) {
    SettingsBlock(
        modifier = Modifier.testTag(AllowSomeTollListCatalog.rowTestTag(row.roadId, row.tollPointId)),
        gap = CabViewSpacing.xs,
    ) {
        if (name != null) SettingsLabel(name)
        SettingsKeyValue(stringResource(R.string.settings_toll_price), row.priceLabel)
        SettingsKeyValue(stringResource(R.string.settings_toll_detour), row.distanceLabel)
    }
}
