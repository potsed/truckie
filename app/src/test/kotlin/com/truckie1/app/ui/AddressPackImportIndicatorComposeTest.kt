package com.truckie1.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/owned_au_address_pack.feature — CabView pack import indicator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackImportIndicatorComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hiddenWhenIdle() {
        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)
        assertTrue(OwnedAddressPack.isEnabled(flags))

        composeRule.setContent {
            TruckieTheme {
                AddressPackImportIndicator(
                    snapshot = AddressPackImportSnapshot.idle(),
                    onRetry = {},
                    featureFlags = flags,
                )
            }
        }

        composeRule.onNodeWithTag(AddressPackImportCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun runningShowsPerStateLabel() {
        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 3,
            totalStates = 8,
            currentState = "QLD",
        )

        composeRule.setContent {
            TruckieTheme {
                AddressPackImportIndicator(
                    snapshot = snap,
                    onRetry = {},
                    featureFlags = flags,
                )
            }
        }

        composeRule.onNodeWithTag(AddressPackImportCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(AddressPackImportCatalog.LABEL_TEST_TAG)
            .assertIsDisplayed()
        composeRule.onNodeWithText("QLD · 3/8").assertIsDisplayed()
        composeRule.onNodeWithTag(AddressPackImportCatalog.RETRY_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun failedShowsRetryAndInvokesCallback() {
        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)
        var retries = 0
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Failed,
            completedStates = 2,
            totalStates = 8,
            failedState = "NSW",
        )

        composeRule.setContent {
            TruckieTheme {
                AddressPackImportIndicator(
                    snapshot = snap,
                    onRetry = { retries += 1 },
                    featureFlags = flags,
                )
            }
        }

        composeRule.onNodeWithText("NSW · 2/8").assertIsDisplayed()
        composeRule.onNodeWithTag(AddressPackImportCatalog.RETRY_TEST_TAG)
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, retries)
    }

    @Test
    fun settingsShowsIndicatorWhenRunning() {
        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)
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
