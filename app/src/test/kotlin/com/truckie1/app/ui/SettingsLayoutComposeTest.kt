package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.truckie1.routing.TollPreference
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Gherkin: features/settings_layout.feature */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h800dp-hdpi")
class SettingsLayoutComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(cabView: Boolean = false) {
        val fixture = SettingsScreenFixture(cabView = cabView)
        composeRule.setContent {
            TruckieTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                    ) {
                        SettingsScreen(
                            bufferM = 0.3,
                            featureFlags = fixture.flags,
                            showDisclaimer = if (cabView) false else true,
                            showLicensesEntry = true,
                            onOpenLicenses = {},
                            onOpenLegalObligations = {},
                            showDemoModeSwitch = true,
                            onDemoModeChanged = {},
                            showNavigationAppPicker = true,
                            navigationAppStore = fixture.navigation,
                            navigationAppQuery = fixture.navigationQuery,
                            showTollPreferences = true,
                            tollPreferenceStore = fixture.tolls,
                            tollRoadPack = fixture.tollPack,
                            selectedVehicle = fixture.vehicle,
                            themeAppearanceStore = fixture.appearance,
                            installedAddressPackStates = setOf("QLD"),
                            onDownloadAddressPackState = {},
                            packUpdateScheduleStore = fixture.schedule,
                            routingGeometryStatus = "Live Valhalla",
                            dailyDefaultStopsStore = fixture.defaults,
                            dailyDefaultStopsAutocomplete = fixture.autocomplete,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun snap(name: String) {
        val dir = System.getenv("DAILY_DEFAULT_STOPS_SCREENSHOTS")
            ?: System.getProperty("DAILY_DEFAULT_STOPS_SCREENSHOTS")
            ?: return
        composeRule.onRoot().captureRoboImage("$dir/$name.png")
    }

    private fun assertFullSettings(cabView: Boolean) {
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).assertExists()
        composeRule.onNodeWithTag("settings_clearance_buffer").performScrollTo().assertExists()
        composeRule.onNodeWithTag(TollsCatalog.SETTINGS_SECTION_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.LIST_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithTag(AddressPackSettingsCatalog.TEST_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithTag(PackUpdateScheduleSettingsCatalog.TEST_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithTag("settings_nav_app_label").performScrollTo().assertExists()
        composeRule.onNodeWithTag("settings_appearance_section").performScrollTo().assertExists()
        composeRule.onNodeWithTag("settings_demo_mode_row").performScrollTo().assertExists()
        composeRule.onNodeWithTag(LicensesCatalog.SETTINGS_ENTRY_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG).performScrollTo().assertExists()
        if (cabView) {
            composeRule.onNodeWithTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).performScrollTo().assertExists()
            composeRule.onNodeWithText("not a permit", substring = true).assertDoesNotExist()
        } else {
            composeRule.onAllNodesWithText("not a permit", substring = true).assertCountEquals(1)
            composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo().assertExists()
        }
    }

    @Test
    fun settingsOmitsCommentaryAndKeepsOneDisclaimer() {
        show()
        composeRule.onNodeWithText("Offline maps land in a later milestone.").assertDoesNotExist()
        composeRule.onNodeWithText("Applied on in-app Valhalla", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Use sample vehicles", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Third-party libraries", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Route geometry").assertDoesNotExist()
        composeRule.onNodeWithText("Live Valhalla").assertDoesNotExist()
        assertFullSettings(cabView = false)
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).performScrollTo()
        snap("10-settings-layout")
        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.ALLOW_SOME)).performScrollTo()
        snap("10-settings-layout-tolls")
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo()
        snap("10-settings-layout-scrolled")
    }

    @Test
    fun cabViewSettingsKeepsOneShortLegalLine() {
        show(cabView = true)
        assertFullSettings(cabView = true)
        composeRule.onAllNodesWithText("Always watch for low bridges", substring = true).assertCountEquals(1)
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).performScrollTo()
        snap("11-settings-cabview")
        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.ALLOW_SOME)).performScrollTo()
        snap("11-settings-cabview-tolls")
        composeRule.onNodeWithTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).performScrollTo()
        snap("11-settings-cabview-scrolled")
    }
}
