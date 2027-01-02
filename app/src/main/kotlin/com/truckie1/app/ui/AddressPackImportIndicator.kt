package com.truckie1.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.LocalFeatureFlags

@Composable
fun rememberAddressPackImportSnapshot(
    progress: AddressPackImportProgress?,
): AddressPackImportSnapshot {
    var snapshot by remember(progress) {
        mutableStateOf(progress?.snapshot ?: AddressPackImportSnapshot.idle())
    }
    DisposableEffect(progress) {
        if (progress == null) {
            snapshot = AddressPackImportSnapshot.idle()
            onDispose { }
        } else {
            snapshot = progress.snapshot
            val remove = progress.addListener { snapshot = progress.snapshot }
            onDispose { remove() }
        }
    }
    return snapshot
}

@Composable
fun AddressPackImportIndicator(
    snapshot: AddressPackImportSnapshot,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    featureFlags: LocalFeatureFlags? = null,
) {
    if (!AddressPackImportCatalog.shouldShow(featureFlags, snapshot)) return

    val error = snapshot.showsRetry()
    SettingsTheme {
        SettingsGroup(modifier = modifier.testTag(AddressPackImportCatalog.TEST_TAG)) {
            SettingsBlock(gap = CabViewSpacing.gutter) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SettingsDimens.rowGap),
                ) {
                    SettingsLabel(
                        text = snapshot.progressLabel(),
                        color = if (error) settingsColors().error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).testTag(AddressPackImportCatalog.LABEL_TEST_TAG),
                    )
                    if (error) {
                        SettingsButton(
                            label = stringResource(R.string.address_pack_import_retry),
                            onClick = onRetry,
                            modifier = Modifier.testTag(AddressPackImportCatalog.RETRY_TEST_TAG),
                        )
                    }
                }
                SettingsProgress(
                    fraction = snapshot.fraction,
                    modifier = Modifier.testTag(AddressPackImportCatalog.BAR_TEST_TAG),
                    failed = error,
                )
            }
        }
    }
}
