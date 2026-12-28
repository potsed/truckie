package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/pack_download_terms.feature — Settings reopens the obligations list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LegalObligationsComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsShowsLegalObligationsEntryWhenFlagOn() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.PACK_DOWNLOAD_TERMS to true),
        )
        var opened = false
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showLicensesEntry = false,
                    onOpenLegalObligations = { opened = true },
                )
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG)
            .assertIsDisplayed()
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG).performClick()
        assertTrue(opened)
    }

    @Test
    fun settingsHidesLegalObligationsEntryWhenFlagOff() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.PACK_DOWNLOAD_TERMS to false),
        )
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showLicensesEntry = false,
                    onOpenLegalObligations = {},
                )
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG)
            .assertDoesNotExist()
    }
}
