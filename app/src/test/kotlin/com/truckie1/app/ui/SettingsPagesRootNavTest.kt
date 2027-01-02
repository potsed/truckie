package com.truckie1.app.ui

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.testing.WorkManagerTestInitHelper
import com.truckie1.app.TruckieApp
import com.truckie1.app.settings.SharedThemeAppearanceStore
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.flags.FlagKeys
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Multi-page Settings inside the real [TruckieRootApp], opened from the map home.
 * MapLibre falls back to its placeholder under Robolectric.
 * Gherkin: features/settings_pages.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-mdpi", application = TruckieApp::class)
class SettingsPagesRootNavTest {
    // Queue effects like the main looper does; running them inline starts before NavHost has a graph.
    @OptIn(ExperimentalCoroutinesApi::class)
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(effectContext = StandardTestDispatcher())

    private val app get() = RuntimeEnvironment.getApplication() as TruckieApp

    private fun show(cabView: Boolean = true) {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        app.featureFlags.setEnabled(FlagKeys.MAP_HOME, true)
        app.featureFlags.setEnabled(FlagKeys.VALHALLA_LIVE, false)
        CabViewCatalog.setEnabled(app.featureFlags, cabView)
        app.themeAppearanceStore.setMode(ThemeAppearanceMode.LIGHT)
        rule.runOnUiThread {
            rule.activity.setTruckieContent { TruckieRootApp(app = app, activity = rule.activity) }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("map_home_root").assertExists()
    }

    private fun openSettings() {
        rule.onNodeWithTag("map_home_menu").performClick()
        rule.onNode(hasText("Settings") and hasAnyAncestor(isPopup())).performClick()
        rule.waitForIdle()
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        // The queued dispatcher needs the transition to run out.
        rule.mainClock.advanceTimeBy(TRANSITION_MS)
        rule.waitForIdle()
    }

    private fun up() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    private fun applyInsets() {
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAV))
                .setVisible(WindowInsetsCompat.Type.systemBars(), true)
                .build()
        rule.runOnUiThread {
            val content = rule.activity.findViewById<ViewGroup>(android.R.id.content)
            ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), insets)
        }
        rule.waitForIdle()
    }

    private fun top(tag: String): Float = rule
        .onNodeWithTag(tag)
        .getBoundsInRoot()
        .top.value

    private fun darkStatusIcons(): Boolean {
        val window = rule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    @Suppress("DEPRECATION")
    private fun statusColor(): Int = rule.activity.window.statusBarColor

    private fun assertOnMap() {
        rule.onNodeWithTag("map_home_root").assertExists()
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertDoesNotExist()
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun mapHomeRoundTripKeepsInsetsAndRestoresStatusBar() {
        show()
        applyInsets()
        val menuTop = top("map_home_menu")
        assertEquals(STATUS + 12f, menuTop, 1f)
        assertFalse(darkStatusIcons())
        val mapColor = statusColor()
        assertEquals(CabViewPalette.Navy.toArgb(), mapColor)

        openSettings()
        applyInsets()
        assertTrue(darkStatusIcons())
        assertEquals(CabViewPalette.Surface.toArgb(), statusColor())
        // Status bar + 64 dp top bar + 16 dp page margin, applied once.
        assertEquals(STATUS + 80f, top(SettingsPage.TRIP.linkTag), 1f)

        tap(SettingsPage.TRIP.linkTag)
        rule.onNodeWithTag("settings_clearance_buffer").assertTextContains("0.15 m")
        assertEquals(STATUS + 80f, top(SettingsPage.DEFAULT_STOPS.linkTag), 1f)
        assertTrue(darkStatusIcons())

        systemBack()
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertExists()
        assertTrue(darkStatusIcons())

        systemBack()
        applyInsets()
        assertOnMap()
        assertEquals(menuTop, top("map_home_menu"), 1f)
        assertFalse(darkStatusIcons())
        assertEquals(mapColor, statusColor())
    }

    @Test
    fun backArrowReturnsFromLegalObligationsToMap() {
        show()
        openSettings()
        tap(SettingsPage.LEGAL.linkTag)
        tap(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG)
        rule.onNodeWithTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG).assertExists()
        up()
        rule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG).assertExists()
        up()
        up()
        assertOnMap()
        assertFalse(darkStatusIcons())
    }

    @Test
    fun navigatesSavesAndReturnsInCabView() {
        assertTrue(SettingsPagesCatalog.isEnabled(app.featureFlags))
        show()
        openSettings()
        rule.onNodeWithTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).assertExists()

        tap(SettingsPage.ADVANCED.linkTag)
        rule.onAllNodesWithText("Advanced").onFirst().assertExists()
        tap("settings_appearance_dark")
        assertEquals(ThemeAppearanceMode.DARK, SharedThemeAppearanceStore(app).mode())
        systemBack()
        tap(SettingsPage.ADVANCED.linkTag)
        rule.onNodeWithTag("settings_appearance_dark").assertIsSelected()
        up()

        tap(SettingsPage.PACKS.linkTag)
        tap(SettingsPage.PACK_UPDATES.linkTag)
        tap("${PackUpdateScheduleSettingsCatalog.FREQUENCY_TEST_TAG}_DAILY")
        systemBack()
        rule.onNodeWithTag(SettingsPage.PACK_UPDATES.linkTag).assertTextContains("Daily")
    }

    @Test
    fun productionLookKeepsRequiredDisclaimer() {
        show(cabView = false)
        openSettings()
        rule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).assertTextContains("not a permit", substring = true)
        tap(SettingsPage.TRIP.linkTag)
        rule.onNodeWithTag("settings_clearance_buffer").assertExists()
        up()
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertExists()
    }

    @Test
    fun flagOffRestoresOnePage() {
        app.featureFlags.setEnabled(FlagKeys.SETTINGS_PAGES, false)
        show()
        openSettings()
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertDoesNotExist()
        rule.onNodeWithTag("settings_clearance_buffer").assertExists()
        assertFalse(darkStatusIcons())
    }

    private companion object {
        const val STATUS = 40
        const val NAV = 24
        const val TRANSITION_MS = 2_000L
    }
}
