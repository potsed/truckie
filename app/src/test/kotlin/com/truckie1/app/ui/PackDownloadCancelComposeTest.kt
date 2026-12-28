package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.PackDownloadCancelSession
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/cancel_pack_downloads.feature — one Cancel control.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackDownloadCancelComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
        PackUpdateDownloadActivity.resetForTests()
    }

    @Test
    fun runningAddressDownloadShowsCancelAndKeepsPill() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.CANCEL_PACK_DOWNLOADS to true,
            ),
        )
        val progress = AddressPackImportProgress()
        progress.begin(totalStates = 8, bytesTotal = 310L * 1024L * 1024L)

        composeRule.setContent {
            TruckieTheme {
                DataPackDownloadPill(
                    progress = progress,
                    featureFlags = flags,
                )
                PackDownloadCancelControl(
                    addressProgress = progress,
                    featureFlags = flags,
                    onCancel = {},
                )
            }
        }

        composeRule.onNodeWithTag(DataPackDownloadPillCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(PackDownloadCancelCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(PackDownloadCancelCatalog.CANCEL_LABEL).assertIsDisplayed()
    }

    @Test
    fun tappingCancelInvokesCallback() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.CANCEL_PACK_DOWNLOADS to true,
            ),
        )
        val progress = AddressPackImportProgress()
        progress.begin(totalStates = 2)
        var cancelled = false

        composeRule.setContent {
            TruckieTheme {
                PackDownloadCancelControl(
                    addressProgress = progress,
                    featureFlags = flags,
                    onCancel = { cancelled = true },
                )
            }
        }

        composeRule.onNodeWithTag(PackDownloadCancelCatalog.TEST_TAG).performClick()
        assertTrue(cancelled)
    }

    @Test
    fun flagOffHidesCancelWhileRunning() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.CANCEL_PACK_DOWNLOADS to false,
            ),
        )
        val progress = AddressPackImportProgress()
        progress.begin(totalStates = 2)

        composeRule.setContent {
            TruckieTheme {
                PackDownloadCancelControl(
                    addressProgress = progress,
                    featureFlags = flags,
                    onCancel = {},
                )
            }
        }

        composeRule.onNodeWithTag(PackDownloadCancelCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun failedDownloadHidesCancel() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.CANCEL_PACK_DOWNLOADS to true,
            ),
        )
        val progress = AddressPackImportProgress()
        progress.begin(totalStates = 2)
        progress.markFailed(failedState = "QLD", completedStates = 0, totalStates = 2)

        composeRule.setContent {
            TruckieTheme {
                PackDownloadCancelControl(
                    addressProgress = progress,
                    featureFlags = flags,
                    onCancel = {},
                )
            }
        }

        composeRule.onNodeWithTag(PackDownloadCancelCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun bridgeOrTollDownloadShowsCancelWithoutAddressPill() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.CANCEL_PACK_DOWNLOADS to true,
            ),
        )
        val progress = AddressPackImportProgress()
        PackUpdateDownloadActivity.begin()

        composeRule.setContent {
            TruckieTheme {
                DataPackDownloadPill(
                    progress = progress,
                    featureFlags = flags,
                )
                PackDownloadCancelControl(
                    addressProgress = progress,
                    featureFlags = flags,
                    onCancel = {},
                )
            }
        }

        composeRule.onNodeWithTag(DataPackDownloadPillCatalog.TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(PackDownloadCancelCatalog.TEST_TAG).assertIsDisplayed()
    }
}
