package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/pack_download_terms.feature — map home shows the download notice.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackDownloadTermsNoticeComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mapHomeShowsPendingBridgeDownloadNoticeAndDismisses() {
        var dismissed = false
        val body = PackDownloadTermsNoticeCatalog.bodyFor(PackDownloadKind.BRIDGE)
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Box(modifier = Modifier.size(390.dp, 780.dp)) {
                    MapHomeScreen(
                        state = MapHomeUiState(route = null),
                        onSheetValueChange = {},
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        packDownloadTermsBody = body,
                        onDismissPackDownloadTermsNotice = { dismissed = true },
                        cabViewEnabled = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag(PackDownloadTermsNoticeCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(PackDownloadTermsNoticeCatalog.PERSONAL_USE, substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("VicRoads", substring = true).assertIsDisplayed()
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
}
