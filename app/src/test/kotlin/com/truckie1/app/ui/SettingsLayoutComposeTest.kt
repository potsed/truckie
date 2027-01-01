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
import com.truckie1.app.settings.InMemoryDailyDefaultStopsStore
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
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
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.STOP_FIRST_PULLUP to true,
                FlagKeys.DAILY_START_END to true,
                FlagKeys.SETTINGS_DISCLAIMER to true,
                FlagKeys.CABVIEW_REDESIGN to cabView,
            ),
        )
        composeRule.setContent {
            TruckieTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                    ) {
                        SettingsScreen(
                            bufferM = 0.3,
                            featureFlags = flags,
                            showDisclaimer = if (cabView) false else true,
                            showLicensesEntry = true,
                            onOpenLicenses = {},
                            showDemoModeSwitch = true,
                            onDemoModeChanged = {},
                            routingGeometryStatus = "Live Valhalla",
                            dailyDefaultStopsStore = InMemoryDailyDefaultStopsStore(),
                            dailyDefaultStopsAutocomplete = AddressAutocomplete { emptyList() },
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

    @Test
    fun settingsOmitsCommentaryAndKeepsOneDisclaimer() {
        show()
        composeRule.onNodeWithText("Offline maps land in a later milestone.").assertDoesNotExist()
        composeRule.onNodeWithText("Applied on in-app Valhalla", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Use sample vehicles", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Third-party libraries", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Route geometry").assertDoesNotExist()
        composeRule.onNodeWithText("Live Valhalla").assertDoesNotExist()
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).assertExists()
        composeRule.onAllNodesWithText("not a permit", substring = true).assertCountEquals(1)
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo().assertExists()
        snap("10-settings-layout")
    }

    @Test
    fun cabViewSettingsKeepsOneShortLegalLine() {
        show(cabView = true)
        composeRule.onNodeWithText("not a permit", substring = true).assertDoesNotExist()
        composeRule.onAllNodesWithText("Always watch for low bridges", substring = true).assertCountEquals(1)
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).assertExists()
        snap("11-settings-cabview")
    }
}
