package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/individual_toll_selection.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h800dp")
class IndividualTollSelectionComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val store = InMemoryTollPreferenceStore()

    private fun show(enabled: Boolean = true) {
        val json = checkNotNull(javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"))
            .bufferedReader().use { it.readText() }
        val pack = TollRoadPackJson.parse(json)
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
                FlagKeys.INDIVIDUAL_TOLL_SELECTION to enabled,
            ),
        )
        composeRule.setContent {
            TruckieTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SettingsScreen(
                        bufferM = 0.3,
                        featureFlags = flags,
                        showTollPreferences = true,
                        tollPreferenceStore = store,
                        tollRoadPack = pack,
                    )
                }
            }
        }
    }

    private fun road(id: String) = composeRule.onNodeWithTag(AllowSomeTollListCatalog.selectionTestTag(id))

    private fun mode(mode: TollPreference) {
        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(mode)).performScrollTo().performClick()
    }

    @Test
    fun driverCanDisallowAndAllowEachRoad() {
        show()
        road("fix-gateway").performScrollTo().assertIsOn().performClick()
        road("fix-gateway").assertIsOff()
        road("fix-tunnel").assertIsOn()
        assertEquals(setOf("fix-gateway"), store.disallowedRoads())

        mode(TollPreference.AVOID_ALL)
        road("fix-gateway").assertDoesNotExist()
        mode(TollPreference.ALLOW_ALL)
        road("fix-gateway").assertDoesNotExist()
        mode(TollPreference.ALLOW_SOME)
        road("fix-gateway").performScrollTo().assertIsOff().performClick()
        road("fix-gateway").assertIsOn()
        assertEquals(emptySet<String>(), store.disallowedRoads())
    }

    @Test
    fun disabledFlagKeepsExistingListWithoutCheckboxes() {
        store.setRoadAllowed("fix-gateway", false)
        show(enabled = false)

        road("fix-gateway").assertDoesNotExist()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.rowTestTag("fix-gateway", "murarrie"))
            .assertExists()
        assertEquals(setOf("fix-gateway"), store.disallowedRoads())
    }
}
