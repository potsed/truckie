package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/pack_download_terms.feature — map home shows one acknowledgment.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackDownloadTermsNoticeComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mapHomeShowsOneAcknowledgmentAndCanOpenObligations() {
        var dismissed = false
        var openedObligations = false
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Box(modifier = Modifier.size(390.dp, 780.dp)) {
                    MapHomeScreen(
                        state = MapHomeUiState(route = null),
                        onSheetValueChange = {},
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        packDownloadTermsBody = PackDownloadTermsNoticeCatalog.ACKNOWLEDGMENT_BODY,
                        onDismissPackDownloadTermsNotice = { dismissed = true },
                        onOpenLegalObligations = { openedObligations = true },
                        cabViewEnabled = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(PackDownloadTermsNoticeCatalog.PERSONAL_USE, substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("VicRoads", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_TEST_TAG).performClick()
        assertTrue(openedObligations)
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.DISMISS_TEST_TAG).performClick()
        assertTrue(dismissed)
    }

    @Test
    fun mapHomeHidesNoticeWhenNoPendingBody() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Box(modifier = Modifier.size(390.dp, 780.dp)) {
                    MapHomeScreen(
                        state = MapHomeUiState(route = null),
                        onSheetValueChange = {},
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        packDownloadTermsBody = null,
                        cabViewEnabled = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun legalObligationsScreenShowsTheFullList() {
        composeRule.setContent {
            TruckieTheme {
                SettingsPageBody { LegalObligationsScreen() }
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG)
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("VicRoads", substring = true).onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("G-NAF", substring = true).onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Linkt", substring = true).onFirst().performScrollTo().assertIsDisplayed()
    }
}
