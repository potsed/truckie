package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(AddressPackImportCatalog.TEST_TAG),
    ) {
        LinearProgressIndicator(
            progress = { snapshot.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(CabViewSpacing.xs)
                .testTag(AddressPackImportCatalog.BAR_TEST_TAG),
            color = if (error) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CabViewSpacing.xs),
        ) {
            Text(
                text = snapshot.progressLabel(),
                style = MaterialTheme.typography.labelLarge,
                color = if (error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag(AddressPackImportCatalog.LABEL_TEST_TAG),
            )
            if (snapshot.showsRetry()) {
                Spacer(modifier = Modifier.width(CabViewSpacing.sm))
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag(AddressPackImportCatalog.RETRY_TEST_TAG),
                ) {
                    Text(text = stringResource(R.string.address_pack_import_retry))
                }
            }
        }
    }
}
