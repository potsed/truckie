package com.truckie1.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.truckie1.app.trips.NearestAddressPackCatalog
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.FeatureFlags

/**
 * Settings list of AU G-NAF state packs: Installed or Download.
 */
object AddressPackSettingsCatalog {
    const val TEST_TAG: String = "settings_address_packs"
    const val SECTION_TITLE: String = NearestAddressPackCatalog.SETTINGS_SECTION_TITLE
    const val DOWNLOAD_LABEL: String = NearestAddressPackCatalog.DOWNLOAD_LABEL
    const val INSTALLED_LABEL: String = NearestAddressPackCatalog.INSTALLED_LABEL

    fun shouldShow(flags: FeatureFlags?): Boolean {
        if (flags == null) return false
        if (com.truckie1.app.trips.TiledAddressPackCatalog.isEnabled(flags)) return false
        return NearestAddressPackCatalog.shouldOfferOnDemandPacks(flags)
    }

    fun rowTestTag(state: String): String = "settings_address_pack_${state.trim().uppercase()}"

    fun downloadTestTag(state: String): String = "${rowTestTag(state)}_download"
}

@Composable
fun AddressPackSettingsSection(
    installedStates: Set<String>,
    onDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val installed = installedStates.map { it.trim().uppercase() }.toSet()
    SettingsGroup(
        items = OwnedAddressPack.AU_STATES.toList(),
        modifier = modifier.testTag(AddressPackSettingsCatalog.TEST_TAG),
    ) { state ->
        val tag = AddressPackSettingsCatalog.rowTestTag(state)
        if (state in installed) {
            SettingsValueRow(label = state, value = AddressPackSettingsCatalog.INSTALLED_LABEL, tag = tag)
        } else {
            SettingsActionRow(
                label = state,
                action = AddressPackSettingsCatalog.DOWNLOAD_LABEL,
                onClick = { onDownload(state) },
                modifier = Modifier.testTag(tag),
                actionTag = AddressPackSettingsCatalog.downloadTestTag(state),
            )
        }
    }
}

@Composable
fun MissingAddressPackPromptRow(
    state: String,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = com.truckie1.app.trips.MissingAddressPackPrompt.messageFor(state),
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag(com.truckie1.app.trips.MissingAddressPackPrompt.TEST_TAG),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onDownload,
            modifier = Modifier.testTag(
                com.truckie1.app.trips.MissingAddressPackPrompt.ACTION_TEST_TAG,
            ),
        ) {
            Text(text = com.truckie1.app.trips.MissingAddressPackPrompt.ACTION_LABEL)
        }
    }
}
