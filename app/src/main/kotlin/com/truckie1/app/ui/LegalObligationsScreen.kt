package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Full list of the driver's pack download legal obligations.
 *
 * Gherkin: features/pack_download_terms.feature
 */
@Composable
fun LegalObligationsScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG),
    ) {
        Text(
            text = PackDownloadTermsNoticeCatalog.OBLIGATIONS_BODY,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
