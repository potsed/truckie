package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.truckie1.app.R

/**
 * Renders [LicenseInventory] from the asset SoT (ATNA-116 / ATNA-197).
 *
 * Each entry shows only licence-required fields: name, attribution/copyright,
 * licence name, and licence link. No intro or purpose commentary.
 */
@Composable
fun LicensesScreen(inventory: LicenseInventory) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(LicensesCatalog.PAGE_TEST_TAG),
    ) {
        inventory.entries.forEach { entry ->
            LicenseEntryBlock(entry = entry)
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LicenseEntryBlock(entry: LicenseEntry) {
    val body = MaterialTheme.typography.bodyMedium
    val onBg = MaterialTheme.colorScheme.onBackground

    Text(
        text = entry.name,
        style = MaterialTheme.typography.titleMedium,
        color = onBg,
        modifier = Modifier.testTag("license_entry_${entry.id}"),
    )
    val copyright = entry.copyright
    if (!copyright.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = copyright,
            style = body,
            color = onBg,
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.licenses_license_line, entry.license),
        style = body,
        color = onBg,
    )
    val url = entry.url
    if (!url.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = url,
            style = body,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
