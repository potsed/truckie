package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/pack_download_badge.feature — floating badge leaf.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class DataPackDownloadPillComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hiddenWhenIdleEvenIfFlagOn() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        val progress = AddressPackImportProgress()

        composeRule.setContent {
            TruckieTheme {
                DataPackDownloadPill(
                    progress = progress,
                    featureFlags = flags,
                )
            }
        }

        composeRule.onNodeWithTag(DataPackDownloadPillCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun runningShowsTitlePacksAndMb() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        val progress = AddressPackImportProgress()
        progress.begin(
            totalStates = 8,
            bytesTotal = 310L * 1024L * 1024L,
        )
        progress.stateCompleted(completedStates = 3, totalStates = 8, currentState = "QLD")
        progress.bytesProgress(130L * 1024L * 1024L)

        composeRule.setContent {
            TruckieTheme {
                DataPackDownloadPill(
                    progress = progress,
                    featureFlags = flags,
                )
            }
        }

        composeRule.onNodeWithTag(DataPackDownloadPillCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Downloading Data Packs", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("3 of 8 Packs", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("42% of 310 MB", substring = true).assertIsDisplayed()
    }

    @Test
    fun routeSheetBodyDoesNotHostImportIndicator() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 2,
            totalStates = 8,
            currentState = "NSW",
        )

        composeRule.setContent {
            TruckieTheme {
                RouteSheetBody(
                    route = null,
                    sheetValue = RouteSheetValue.Half,
                    onCreateRoute = {},
                    onAddStop = { _, _, _ -> },
                )
            }
        }

        // Drawer must not host pack import progress (badge owns that chrome).
        assertTrue(AddressPackImportCatalog.shouldShow(flags, snap))
        composeRule.onNodeWithTag(AddressPackImportCatalog.TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag("route_sheet_body").assertIsDisplayed()
    }

    @Test
    fun settingsStillShowsDetailedIndicator() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        CabViewCatalog.setEnabled(flags, true)
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 1,
            totalStates = 8,
            currentState = "ACT",
        )

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    addressPackImportSnapshot = snap,
                    onRetryAddressPackImport = {},
                )
            }
        }

        composeRule.onNodeWithTag(AddressPackImportCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("ACT · 1/8").assertIsDisplayed()
    }
}
