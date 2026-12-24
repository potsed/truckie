package com.truckie1.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * CabView-aligned Allow some toll rows: name, vehicle price, distance.
 * Gherkin: features/allow_some_toll_list.feature
 */
@Composable
fun AllowSomeTollListSection(
    rows: List<AllowSomeTollListCatalog.Row>,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) return
    val rowHeight = if (LocalCabViewEnabled.current) CabViewSpacing.listRowMin else 48.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(AllowSomeTollListCatalog.LIST_TAG),
    ) {
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        rows.forEach { row ->
            AllowSomeTollRow(row = row, rowHeight = rowHeight)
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
