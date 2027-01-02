package com.truckie1.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.truckie1.app.R

/** One row inside a [SettingsGroup]. */
typealias SettingsGroupRow = @Composable () -> Unit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(
    title: String,
    onBack: (() -> Unit)?,
) {
    SettingsTheme {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                }
            },
            colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
            windowInsets = TopAppBarDefaults.windowInsets,
        )
    }
}

/** Scrolling frame shared by every Settings page. */
@Composable
fun SettingsPageBody(content: @Composable ColumnScope.() -> Unit) {
    SettingsTheme {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CabViewSpacing.margin,
                    top = CabViewSpacing.margin,
                    end = CabViewSpacing.margin,
                    bottom = SettingsDimens.pageEnd,
                ),
            content = content,
        )
    }
}

/** Vertical stack of groups. */
@Composable
fun SettingsStack(
    modifier: Modifier = Modifier,
    gap: Dp = SettingsDimens.groupGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
fun SettingsHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
        modifier
            .padding(start = CabViewSpacing.md, end = CabViewSpacing.md, bottom = CabViewSpacing.sm)
            .semantics { heading() },
    )
}

/** Optional heading above a stack of content. */
@Composable
fun SettingsSection(
    title: String?,
    modifier: Modifier = Modifier,
    gap: Dp = SettingsDimens.groupGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) SettingsHeading(title)
        SettingsStack(gap = gap, content = content)
    }
}

/** Card holding rows separated by dividers. */
@Composable
fun SettingsGroup(
    rows: List<SettingsGroupRow>,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) return
    val colors = settingsColors()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CabViewShapes.card,
        colors =
        CardDefaults.cardColors(
            containerColor = colors.card,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(SettingsDimens.border, colors.line),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(thickness = SettingsDimens.border, color = colors.line)
            row()
        }
    }
}

/** Card holding one row per item. */
@Composable
fun <T> SettingsGroup(
    items: List<T>,
    modifier: Modifier = Modifier,
    row: @Composable (T) -> Unit,
) {
    SettingsGroup(rows = items.map { item -> @Composable { row(item) } }, modifier = modifier)
}

/** Card holding a single row. */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    row: SettingsGroupRow,
) {
    SettingsGroup(rows = listOf(row), modifier = modifier)
}

/** Padded free-form content inside a [SettingsGroup]. */
@Composable
fun SettingsBlock(
    modifier: Modifier = Modifier,
    gap: Dp = CabViewSpacing.sm,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingsStack(modifier = modifier.padding(CabViewSpacing.md), gap = gap, content = content)
}

/** Short text below the groups, used for the required disclaimer. */
@Composable
fun SettingsNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(horizontal = CabViewSpacing.md),
    )
}
