package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.packs.PackUpdateFrequency
import com.truckie1.app.packs.PackUpdateScheduleIntervals
import com.truckie1.app.packs.PackUpdateScheduleStore
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PackUpdateScheduleSettingsCatalog {
    const val TEST_TAG: String = "pack_update_schedule_section"
    const val FREQUENCY_TEST_TAG: String = "pack_update_frequency"
    const val UNMETERED_TEST_TAG: String = "pack_update_unmetered"
    const val LAST_CHECKED_TEST_TAG: String = "pack_update_last_checked"
    const val NEXT_CHECK_TEST_TAG: String = "pack_update_next_check"

    fun labelFor(frequency: PackUpdateFrequency): Int = when (frequency) {
        PackUpdateFrequency.DAILY -> R.string.settings_pack_update_daily
        PackUpdateFrequency.WEEKLY -> R.string.settings_pack_update_weekly
        PackUpdateFrequency.MONTHLY -> R.string.settings_pack_update_monthly
    }

    fun formatEpoch(
        epochMs: Long?,
        zoneId: String = "Australia/Brisbane",
    ): String {
        if (epochMs == null) return "—"
        val format =
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
        format.timeZone = TimeZone.getTimeZone(zoneId)
        return format.format(Date(epochMs))
    }
}

@Composable
fun PackUpdateScheduleSettingsSection(
    store: PackUpdateScheduleStore,
    onScheduleChanged: () -> Unit,
) {
    var frequency by remember { mutableStateOf(store.frequency()) }
    var unmeteredOnly by remember { mutableStateOf(store.unmeteredOnly()) }
    val lastChecked = store.lastCheckedAtMs()
    val nextCheck =
        lastChecked?.let {
            PackUpdateScheduleIntervals.nextCheckAtMs(it, frequency)
        }

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .testTag(PackUpdateScheduleSettingsCatalog.TEST_TAG),
    ) {
        Text(
            text = stringResource(R.string.settings_pack_update_section),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        Text(
            text = stringResource(R.string.settings_pack_update_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        PackUpdateFrequency.OPTIONS.forEach { option ->
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = frequency == option,
                        onClick = {
                            frequency = option
                            store.setFrequency(option)
                            onScheduleChanged()
                        },
                        role = Role.RadioButton,
                    ).testTag("${PackUpdateScheduleSettingsCatalog.FREQUENCY_TEST_TAG}_${option.name}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = frequency == option,
                    onClick = null,
                )
                Text(
                    text = stringResource(PackUpdateScheduleSettingsCatalog.labelFor(option)),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .testTag(PackUpdateScheduleSettingsCatalog.UNMETERED_TEST_TAG),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_pack_update_unmetered),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = unmeteredOnly,
                onCheckedChange = { enabled ->
                    unmeteredOnly = enabled
                    store.setUnmeteredOnly(enabled)
                    onScheduleChanged()
                },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text =
            stringResource(
                R.string.settings_pack_update_last_checked,
                PackUpdateScheduleSettingsCatalog.formatEpoch(lastChecked),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(PackUpdateScheduleSettingsCatalog.LAST_CHECKED_TEST_TAG),
        )
        Text(
            text =
            stringResource(
                R.string.settings_pack_update_next_check,
                PackUpdateScheduleSettingsCatalog.formatEpoch(nextCheck),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(PackUpdateScheduleSettingsCatalog.NEXT_CHECK_TEST_TAG),
        )
    }
}
