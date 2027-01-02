package com.truckie1.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.work.testing.WorkManagerTestInitHelper
import com.truckie1.app.TruckieApp
import com.truckie1.app.settings.SharedThemeAppearanceStore
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.flags.FlagKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Multi-page Settings inside the real [TruckieRootApp]. Gherkin: features/settings_pages.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w390dp-h844dp-hdpi", application = TruckieApp::class)
class SettingsPagesRootNavTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = RuntimeEnvironment.getApplication() as TruckieApp

    private fun show(cabView: Boolean) {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        app.featureFlags.setEnabled(FlagKeys.MAP_HOME, false)
        app.featureFlags.setEnabled(FlagKeys.VALHALLA_LIVE, false)
        CabViewCatalog.setEnabled(app.featureFlags, cabView)
        var route by mutableStateOf(TruckieRoutes.HOME)
        rule.setContent {
            TruckieTheme(cabViewEnabled = cabView) {
                TruckieRootApp(app = app, activity = rule.activity, startRoute = route)
            }
        }
        rule.waitForIdle()
        route = TruckieRoutes.SETTINGS
        rule.waitForIdle()
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun up() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    private fun assertTitle(title: String) {
        rule.onAllNodesWithText(title).onFirst().assertExists()
    }

    @Test
    fun navigatesSavesAndReturnsInCabView() {
        assertTrue(SettingsPagesCatalog.isEnabled(app.featureFlags))
        show(cabView = true)
        rule.onNodeWithTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).assertExists()

        tap(SettingsPage.ADVANCED.linkTag)
        assertTitle("Advanced")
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
        up()

        tap(SettingsPage.LEGAL.linkTag)
        tap(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG)
        rule.onNodeWithTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG).assertExists()
        systemBack()
        rule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG).assertExists()
    }

    @Test
    fun productionLookKeepsRequiredDisclaimer() {
        show(cabView = false)
        rule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).assertTextContains("not a permit", substring = true)
        tap(SettingsPage.TRIP.linkTag)
        rule.onNodeWithTag("settings_clearance_buffer").assertExists()
        up()
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertExists()
    }

    @Test
    fun flagOffRestoresOnePage() {
        app.featureFlags.setEnabled(FlagKeys.SETTINGS_PAGES, false)
        show(cabView = true)
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).assertDoesNotExist()
        rule.onNodeWithTag("settings_clearance_buffer").assertExists()
    }
}
