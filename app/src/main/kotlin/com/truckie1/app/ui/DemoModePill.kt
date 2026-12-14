package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.truckie1.flags.FeatureFlags

/**
 * Floating **DEMO MODE** pill — the only product surface that labels demo
 * (ATNA-75). Sheet content / vehicle / route copy stay neutral.
 *
 * Gherkin: features/demo_mode.feature
 */
object DemoModePillCatalog {
    const val LABEL: String = "DEMO MODE"
    const val TEST_TAG: String = "demo_mode_pill"

    fun shouldShow(flags: FeatureFlags): Boolean = DemoModeCatalog.isEnabled(flags)
}

@Composable
fun DemoModePill(
    modifier: Modifier = Modifier,
) {
    StatusPill(
        label = DemoModePillCatalog.LABEL,
        testTag = DemoModePillCatalog.TEST_TAG,
        modifier = modifier,
    )
}
