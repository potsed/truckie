package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.TollPreference
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/allow_some_toll_list.feature — Settings Allow some list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AllowSomeTollListComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fixturePack(): TollRoadPack {
        val json = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"),
        ) { "tiny toll fixture missing" }.bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

    private fun hcvVehicle() = Vehicle(
        rego = "ABC123",
        nickname = "Rigid HCV",
        vehicleType = "Rigid",
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = 12.0,
        gcmT = 18.0,
        axleCount = 2,
    )

    @Test
    fun allowSomeShowsTollRowsWithPriceAndDistance() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        )
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = true,
                    tollPreferenceStore = InMemoryTollPreferenceStore(),
                    tollRoadPack = fixturePack(),
                    selectedVehicle = hcvVehicle(),
                )
            }
        }

        composeRule.onNodeWithTag(AllowSomeTollListCatalog.LIST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.rowTestTag("fix-gateway", "murarrie"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("$20.74").assertIsDisplayed()
        composeRule.onAllNodesWithText(AllowSomeTollListCatalog.UNAVAILABLE)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun avoidAllHidesAllowSomeTollList() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        )
        val store = InMemoryTollPreferenceStore()
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = true,
                    tollPreferenceStore = store,
                    tollRoadPack = fixturePack(),
                    selectedVehicle = hcvVehicle(),
                )
            }
        }

        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL)).performClick()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.LIST_TAG).assertDoesNotExist()
    }
}
