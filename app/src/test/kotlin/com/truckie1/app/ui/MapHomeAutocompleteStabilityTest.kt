package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — map-home autocomplete must not be keyed on uiTick,
 * and must not open shared G-NAF SQLite during composition (ANR).
 * (Regression guard via source contract; Compose wiring in MapHomeRoute.)
 *
 * Gherkin: features/startup_defer.feature, features/maphome_sqlite_anr.feature
 */
class MapHomeAutocompleteStabilityTest {

    @Test
    fun mapHomeRouteDoesNotKeyAutocompleteRememberOnUiTick() {
        val text = mapHomeRouteSource()
        assertTrue(text.contains("AddressAutocompleteFactory.create"))
        assertFalse(
            "remember(app, uiTick) reopened SQLite on every location bump",
            text.contains("remember(app, uiTick)"),
        )
        assertTrue(text.contains("remember(app, app.featureFlags)"))
    }

    @Test
    fun mapHomeRouteDoesNotOpenSharedSqliteDuringComposition() {
        val text = mapHomeRouteSource()
        assertFalse(
            "MapHomeRoute remember{} must not call sharedAddressPackSqlite() — " +
                "openOrCreateDatabase + FTS backfill on main caused ANR " +
                "(blank grey + Truckie isn't responding)",
            text.contains("sharedAddressPackSqlite()"),
        )
        assertTrue(
            "Factory still builds deferred autocomplete; shared store resolves on focus/IO",
            text.contains("AddressAutocompleteFactory.create"),
        )
    }

    private fun mapHomeRouteSource(): String {
        val source = java.io.File(
            "src/main/kotlin/com/truckie1/app/ui/MapHomeRoute.kt",
        ).takeIf { it.isFile }
            ?: java.io.File(
                "../app/src/main/kotlin/com/truckie1/app/ui/MapHomeRoute.kt",
            )
        return source.readText()
    }
}
