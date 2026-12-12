package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * CabView Driver placeholder (licence / demerits / daily checks later).
 * Gherkin: features/cabview_redesign.feature — Phase 3.
 */
object DriverCatalog {
    const val ROUTE: String = TruckieRoutes.DRIVER
    const val PAGE_TEST_TAG: String = "driver_page"
    const val CHECKS_TEST_TAG: String = "driver_checks_entry"
    const val NOTES_TEST_TAG: String = "driver_notes_entry"

    fun shouldShow(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.CABVIEW_REDESIGN)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.CABVIEW_REDESIGN, enabled)
    }
}

@Composable
fun DriverScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DriverCatalog.PAGE_TEST_TAG),
    ) {
        Text(
            text = stringResource(R.string.driver_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        Text(
            text = stringResource(R.string.driver_placeholder_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        DriverEntryCard(
            title = stringResource(R.string.driver_checks_entry),
            testTag = DriverCatalog.CHECKS_TEST_TAG,
        )
        Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        DriverEntryCard(
            title = stringResource(R.string.driver_notes_entry),
            testTag = DriverCatalog.NOTES_TEST_TAG,
        )
    }
}

@Composable
private fun DriverEntryCard(
    title: String,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = CabViewShapes.control,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(CabViewSpacing.md),
        )
    }
}
