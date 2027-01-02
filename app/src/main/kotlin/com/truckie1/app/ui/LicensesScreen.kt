package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R

/**
 * Renders [LicenseInventory] from the asset SoT (ATNA-116 / ATNA-197).
 *
 * Each entry shows only licence-required fields: name, attribution/copyright,
 * licence name, and licence link. No intro or purpose commentary.
 */
@Composable
fun LicensesScreen(inventory: LicenseInventory) {
    SettingsTheme {
        SettingsStack(modifier = Modifier.testTag(LicensesCatalog.PAGE_TEST_TAG)) {
            SettingsGroup(items = inventory.entries) { entry ->
                SettingsDocument(
                    title = entry.name,
                    paragraphs =
                    listOfNotNull(
                        entry.copyright?.takeIf { it.isNotBlank() },
                        stringResource(R.string.licenses_license_line, entry.license),
                        entry.url?.takeIf { it.isNotBlank() },
                    ),
                    titleModifier = Modifier.testTag("license_entry_${entry.id}"),
                )
            }
        }
    }
}
