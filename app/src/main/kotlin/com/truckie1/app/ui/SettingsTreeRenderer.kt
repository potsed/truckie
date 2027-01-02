package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** Draws the items of one page, grouping neighbouring rows into cards. */
@Composable
fun SettingsPageContent(
    items: List<SettingsItem>,
    onOpen: (SettingsPage) -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    SettingsTheme {
        SettingsStack {
            SettingsItems(items, onOpen)
            footer?.invoke()
        }
    }
}

/** Draws the whole tree on one page. Used when `ff_settings_pages` is off. */
@Composable
fun SettingsFlatContent(
    items: List<SettingsItem>,
    footer: (@Composable () -> Unit)? = null,
) {
    SettingsTheme {
        SettingsStack {
            SettingsItems(items, onOpen = null)
            footer?.invoke()
        }
    }
}

@Composable
private fun SettingsItems(
    items: List<SettingsItem>,
    onOpen: ((SettingsPage) -> Unit)?,
) {
    settingsRuns(items, flat = onOpen == null).forEach { run ->
        val first = run.first()
        when {
            first is SettingsItem.Block -> first.content()
            first is SettingsItem.Page && onOpen == null -> SettingsFlatPage(first)
            else -> SettingsGroup(rows = run.map { item -> settingsRowFor(item, onOpen) })
        }
    }
}

@Composable
private fun SettingsFlatPage(item: SettingsItem.Page) {
    val isGroup = item.page.icon != null
    SettingsSection(title = if (isGroup) null else stringResource(item.page.titleRes)) {
        SettingsItems(item.items, onOpen = null)
    }
}

private fun settingsRowFor(
    item: SettingsItem,
    onOpen: ((SettingsPage) -> Unit)?,
): SettingsGroupRow = when (item) {
    is SettingsItem.Row -> item.content

    is SettingsItem.Page -> {
        @Composable {
            SettingsNavRow(
                label = stringResource(item.page.titleRes),
                tag = item.page.linkTag,
                onClick = { onOpen?.invoke(item.page) },
                value = item.summary,
                icon = item.page.icon,
            )
        }
    }

    is SettingsItem.Block -> item.content
}

/** Splits items into runs that share a card. */
internal fun settingsRuns(
    items: List<SettingsItem>,
    flat: Boolean,
): List<List<SettingsItem>> {
    val runs = mutableListOf<MutableList<SettingsItem>>()
    var open: MutableList<SettingsItem>? = null
    items.forEach { item ->
        val joinsCard = item is SettingsItem.Row || (item is SettingsItem.Page && !flat)
        if (!joinsCard) {
            open = null
            runs.add(mutableListOf(item))
        } else {
            val run = open ?: mutableListOf<SettingsItem>().also { runs.add(it) }
            run.add(item)
            open = run
        }
    }
    return runs
}
