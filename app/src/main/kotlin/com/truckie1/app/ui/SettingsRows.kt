package com.truckie1.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign

/** Base row for every Settings control: label left, value below, control right. */
@Composable
fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SettingsDimens.rowGap),
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = SettingsDimens.rowMinHeight)
            .padding(
                horizontal = SettingsDimens.rowPaddingHorizontal,
                vertical = SettingsDimens.rowPaddingVertical,
            ),
    ) {
        if (icon != null) SettingsIconTile(icon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SettingsDimens.valueGap),
        ) {
            SettingsLabel(label)
            if (!value.isNullOrEmpty()) SettingsValue(value)
        }
        trailing?.invoke()
    }
}

@Composable
fun SettingsLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = color, modifier = modifier)
}

@Composable
fun SettingsValue(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun SettingsIconTile(icon: ImageVector) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .size(SettingsDimens.iconTile)
            .background(CabViewPalette.Navy, CabViewShapes.control),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = CabViewPalette.Amber)
    }
}

/** Read-only row. */
@Composable
fun SettingsValueRow(
    label: String,
    value: String?,
    tag: String,
) {
    SettingsRow(
        label = label,
        value = value,
        modifier = Modifier.semantics(mergeDescendants = true) {}.testTag(tag),
    )
}

@Composable
fun SettingsNavRow(
    label: String,
    tag: String,
    onClick: () -> Unit,
    value: String? = null,
    icon: ImageVector? = null,
) {
    SettingsRow(
        label = label,
        value = value,
        icon = icon,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).testTag(tag),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SettingsRadioRow(
    label: String,
    selected: Boolean,
    tag: String,
    onSelect: () -> Unit,
) {
    SettingsRow(
        label = label,
        modifier =
        Modifier
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .testTag(tag),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors =
            RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = settingsColors().outline,
            ),
        )
    }
}

/** Card of radio rows for one choice from [options]. */
@Composable
fun <T> SettingsChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(
        rows =
        options.map { option ->
            @Composable {
                SettingsRadioRow(
                    label = label(option),
                    selected = option == selected,
                    tag = tag(option),
                    onSelect = { onSelect(option) },
                )
            }
        },
        modifier = modifier.selectableGroup(),
    )
}

@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
    value: String? = null,
) {
    val colors = settingsColors()
    SettingsRow(
        label = label,
        value = value,
        modifier =
        Modifier
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .testTag(tag),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors =
            SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedTrackColor = colors.track,
                uncheckedThumbColor = colors.outline,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Composable
fun SettingsCheckboxRow(
    label: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
    value: String? = null,
) {
    SettingsRow(
        label = label,
        value = value,
        modifier =
        Modifier
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .testTag(tag),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors =
            CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedColor = settingsColors().outline,
            ),
        )
    }
}

/** Label on the left and a short value on the right, inside a [SettingsBlock]. */
@Composable
fun SettingsKeyValue(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(SettingsDimens.rowGap)) {
        SettingsValue(label, modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}
