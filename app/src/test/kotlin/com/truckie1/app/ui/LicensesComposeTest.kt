package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/licenses_page.feature — Settings entry + Licenses UI (ATNA-116 / ATNA-197).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LicensesComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsShowsLicensesEntryWhenFlagOn() {
        val flags = LocalFeatureFlags()
        LicensesCatalog.setEnabled(flags, true)
        var opened = false

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showLicensesEntry = LicensesCatalog.shouldShow(flags),
                    onOpenLicenses = { opened = true },
                )
            }
        }

        composeRule.onNodeWithTag(LicensesCatalog.SETTINGS_ENTRY_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(LicensesCatalog.SETTINGS_ENTRY_TAG).performClick()
        assertTrue(opened)
    }

    @Test
    fun settingsHidesLicensesEntryWhenFlagOff() {
        val flags = LocalFeatureFlags()
        LicensesCatalog.setEnabled(flags, false)

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showLicensesEntry = LicensesCatalog.shouldShow(flags),
                    onOpenLicenses = {},
                )
            }
        }

        composeRule.onNodeWithTag(LicensesCatalog.SETTINGS_ENTRY_TAG).assertDoesNotExist()
    }

    @Test
    fun licensesPageRendersInventoryEntriesWithoutNotesOrIntro() {
        val inventory = LicenseInventory(
            version = 1,
            entries = listOf(
                LicenseEntry(
                    id = "maplibre-android",
                    name = "MapLibre Native Android",
                    license = "BSD-2-Clause",
                    copyright = "Copyright (c) 2021 MapLibre contributors",
                    url = "https://github.com/maplibre/maplibre-native",
                    notes = "SHOULD NOT RENDER — purpose commentary",
                    attributionRequired = false,
                ),
                LicenseEntry(
                    id = "openfreemap-osm",
                    name = "OpenFreeMap / OpenStreetMap",
                    license = "ODbL",
                    copyright = "© OpenStreetMap contributors",
                    url = "https://www.openstreetmap.org/copyright",
                    notes = "Basemap tiles; attribution required",
                    attributionRequired = true,
                ),
            ),
        )

        composeRule.setContent {
            TruckieTheme {
                LicensesScreen(inventory = inventory)
            }
        }

        composeRule.onNodeWithTag(LicensesCatalog.PAGE_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag("license_entry_maplibre-android").assertIsDisplayed()
        composeRule.onNodeWithTag("license_entry_openfreemap-osm").assertIsDisplayed()
        composeRule.onNodeWithText("MapLibre Native Android", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Licence: BSD-2-Clause", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Licence: ODbL", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("© OpenStreetMap contributors", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Copyright (c) 2021 MapLibre contributors", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("https://github.com/maplibre/maplibre-native", substring = true)
            .assertIsDisplayed()

        // ATNA-197: no intro commentary and no per-entry notes / purpose text.
        composeRule.onNodeWithText("Truckie uses open-source", substring = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("SHOULD NOT RENDER", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Basemap tiles", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("purpose commentary", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Inventory source", substring = true).assertDoesNotExist()
    }

    @Test
    fun licensesPageShowsOfficialPackSourceAttribution() {
        val inventory = LicenseInventory.loadFromAssets(
            org.robolectric.RuntimeEnvironment.getApplication(),
        )
        composeRule.setContent {
            TruckieTheme {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    LicensesScreen(inventory = inventory)
                }
            }
        }

        composeRule.onNodeWithText(
            "Incorporates or developed using G-NAF © Geoscape Australia licensed by the " +
                "Commonwealth of Australia under the Open Geo-coded National Address File " +
                "(G-NAF) End User Licence Agreement.",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "© State of Queensland (Transport and Main Roads), 2025",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("© Brisbane City Council 2021", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "but we do not guarantee accuracy",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Copyright of all materials presented on Queensland Rail websites",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "© State of New South Wales (Transport for NSW)",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Transport for NSW and the NSW Government accept no liability",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Unverified", substring = true).assertDoesNotExist()
    }

    @Test
    fun stubNoteNoLongerClaimsLicensesAreLaterOnly() {
        val flags = LocalFeatureFlags()
        LicensesCatalog.setEnabled(flags, true)

        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showLicensesEntry = true,
                    onOpenLicenses = {},
                )
            }
        }

        composeRule.onNodeWithText(
            "licenses land in later milestones",
            substring = true,
            ignoreCase = true,
        ).assertDoesNotExist()
    }
}
