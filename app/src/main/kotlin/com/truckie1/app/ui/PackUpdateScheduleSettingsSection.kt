package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.packs.PackUpdateFrequency
import com.truckie1.app.packs.PackUpdateScheduleIntervals
import com.truckie1.app.packs.PackUpdateScheduleStore

@Composable
fun PackUpdateScheduleSettingsSection(
    store: PackUpdateScheduleStore,
    onScheduleChanged: () -> Unit,
) {
    var frequency by remember { mutableStateOf(store.frequency()) }
    var unmeteredOnly by remember { mutableStateOf(store.unmeteredOnly()) }
    val lastChecked = store.lastCheckedAtMs()

    SettingsStack(modifier = Modifier.testTag(PackUpdateScheduleSettingsCatalog.TEST_TAG)) {
        SettingsChoiceGroup(
            options = PackUpdateFrequency.OPTIONS,
            selected = frequency,
            label = { stringResource(PackUpdateScheduleSettingsCatalog.labelFor(it)) },
            tag = { "${PackUpdateScheduleSettingsCatalog.FREQUENCY_TEST_TAG}_${it.name}" },
            onSelect = { option ->
                frequency = option
                store.setFrequency(option)
                onScheduleChanged()
            },
        )
        SettingsGroup {
            SettingsSwitchRow(
                label = stringResource(R.string.settings_pack_update_unmetered),
                checked = unmeteredOnly,
                tag = PackUpdateScheduleSettingsCatalog.UNMETERED_TEST_TAG,
                onChange = { enabled ->
                    unmeteredOnly = enabled
                    store.setUnmeteredOnly(enabled)
                    onScheduleChanged()
                },
            )
        }
        if (lastChecked != null) {
            val nextCheck = PackUpdateScheduleIntervals.nextCheckAtMs(lastChecked, frequency)
            SettingsGroup(
                rows =
                listOf(
                    {
                        SettingsValueRow(
                            label = stringResource(R.string.settings_pack_update_last_checked_label),
                            value = PackUpdateScheduleSettingsCatalog.formatEpoch(lastChecked),
                            tag = PackUpdateScheduleSettingsCatalog.LAST_CHECKED_TEST_TAG,
                        )
                    },
                    {
                        SettingsValueRow(
                            label = stringResource(R.string.settings_pack_update_next_check_label),
                            value = PackUpdateScheduleSettingsCatalog.formatEpoch(nextCheck),
                            tag = PackUpdateScheduleSettingsCatalog.NEXT_CHECK_TEST_TAG,
                        )
                    },
                ),
            )
        }
    }
}
