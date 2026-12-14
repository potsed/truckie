package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — map-home autocomplete must not be keyed on uiTick.
 * (Regression guard via source contract; Compose wiring in MapHomeRoute.)
 */
class MapHomeAutocompleteStabilityTest {

    @Test
    fun mapHomeRouteDoesNotKeyAutocompleteRememberOnUiTick() {
        val source = java.io.File(
            "src/main/kotlin/com/truckie1/app/ui/MapHomeRoute.kt",
        ).takeIf { it.isFile }
            ?: java.io.File(
                "../app/src/main/kotlin/com/truckie1/app/ui/MapHomeRoute.kt",
            )
        val text = source.readText()
        assertTrue(text.contains("AddressAutocompleteFactory.create"))
        assertFalse(
            "remember(app, uiTick) reopened SQLite on every location bump",
            text.contains("remember(app, uiTick)"),
        )
        assertTrue(text.contains("remember(app, app.featureFlags)"))
    }
}
