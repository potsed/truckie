package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
 * Compact Settings list of AU G-NAF state packs — Installed or Download.
 * No redesign; CabView-safe labels only.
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
}

@Composable
fun AddressPackSettingsSection(
    installedStates: Set<String>,
    onDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val installed = installedStates.map { it.trim().uppercase() }.toSet()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(AddressPackSettingsCatalog.TEST_TAG),
    ) {
        Text(
            text = AddressPackSettingsCatalog.SECTION_TITLE,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        OwnedAddressPack.AU_STATES.forEach { state ->
            val isInstalled = state in installed
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = CabViewSpacing.xs)
                    .testTag(AddressPackSettingsCatalog.rowTestTag(state)),
            ) {
                Text(
                    text = state,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                if (isInstalled) {
                    Text(
                        text = AddressPackSettingsCatalog.INSTALLED_LABEL,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    TextButton(onClick = { onDownload(state) }) {
                        Text(text = AddressPackSettingsCatalog.DOWNLOAD_LABEL)
                    }
                }
            }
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
