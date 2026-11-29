package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/toll_preferences.feature — Settings toll radios (ATNA-7).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TollsComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsShowsTollSectionWhenFlagOn() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, true)
        val store = InMemoryTollPreferenceStore()

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = TollsCatalog.shouldShow(flags),
                    tollPreferenceStore = store,
                )
            }
        }

        composeRule.onNodeWithTag(TollsCatalog.SETTINGS_SECTION_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.ALLOW_SOME))
            .assertIsSelected()
    }

    @Test
    fun settingsHidesTollSectionWhenFlagOff() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, false)

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = TollsCatalog.shouldShow(flags),
                    tollPreferenceStore = InMemoryTollPreferenceStore(),
                )
            }
        }

        composeRule.onNodeWithTag(TollsCatalog.SETTINGS_SECTION_TAG).assertDoesNotExist()
    }

    @Test
    fun selectingAvoidAllPersistsMode() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, true)
        val store = InMemoryTollPreferenceStore()

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = true,
                    tollPreferenceStore = store,
                )
            }
        }

        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL))
            .performClick()
        assertEquals(TollPreference.AVOID_ALL, store.mode())
        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL))
            .assertIsSelected()
    }
}
