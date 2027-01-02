package com.truckie1.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.truckie1.app.packs.PackUpdateFrequency
import com.truckie1.app.settings.DailyDefaultPlace
import com.truckie1.app.settings.DailyDefaultStops
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/settings_pages.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w390dp-h844dp-hdpi")
class SettingsPagesComposeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var host = SettingsPagesHost()
    private val fixture get() = host.fixture

    private fun show() {
        rule.setContent { host.Content() }
        rule.waitForIdle()
    }

    private fun node(tag: String) = rule.onNodeWithTag(tag)

    private fun link(page: SettingsPage) = node(page.linkTag)

    private fun tap(tag: String) {
        node(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun open(vararg pages: SettingsPage) = pages.forEach { tap(it.linkTag) }

    private fun back() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun assertOn(page: SettingsPage) {
        assertEquals(page, SettingsPagesCatalog.pageFor(host.nav.currentBackStackEntry))
    }

    @Test
    fun flagDefaultsOnAndRespectsOverride() {
        val flags = LocalFeatureFlags()
        SettingsPagesCatalog.seedDefault(flags)
        assertTrue(SettingsPagesCatalog.isEnabled(flags))
        val off = LocalFeatureFlags(mapOf(FlagKeys.SETTINGS_PAGES to false))
        SettingsPagesCatalog.seedDefault(off)
        assertFalse(SettingsPagesCatalog.isEnabled(off))
        assertFalse(SettingsPagesCatalog.isEnabled(null))
    }

    @Test
    fun subPagesShowUpAndChrome() {
        assertTrue(SettingsPagesCatalog.usesSettingsChrome(fixture.flags, SettingsPagesCatalog.ROUTE_PATTERN))
        assertFalse(SettingsPagesCatalog.usesSettingsChrome(fixture.flags, TruckieRoutes.HOME))
        assertTrue(NavChromeCatalog.canNavigateUp(SettingsPagesCatalog.ROUTE))
        assertEquals(SettingsPage.ROOT, SettingsPage.fromId("unknown"))
    }

    @Test
    fun flagOffKeepsOnePage() {
        host = SettingsPagesHost(enabled = false)
        show()
        link(SettingsPage.TRIP).assertDoesNotExist()
        node(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL)).assertExists()
        node(DemoModeCatalog.SETTINGS_TEST_TAG).assertExists()
    }

    @Test
    fun rootListsOnlyTheFourGroups() {
        show()
        listOf(SettingsPage.TRIP, SettingsPage.PACKS, SettingsPage.ADVANCED, SettingsPage.LEGAL)
            .forEach { link(it).assertExists() }
        node("settings_clearance_buffer").assertDoesNotExist()
        node(DemoModeCatalog.SETTINGS_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun tripSettingsShowsValuesAndReadOnlyBuffer() {
        val depot = DailyDefaultPlace("1A Boronia Road", -27.4, 153.1)
        fixture.defaults.save(DailyDefaultStops(samePlace = true, start = depot, end = depot))
        fixture.tolls.setMode(TollPreference.AVOID_ALL)
        show()
        open(SettingsPage.TRIP)
        link(SettingsPage.DEFAULT_STOPS).assertTextContains("1A Boronia Road")
        node("settings_clearance_buffer").assertTextContains("0.30 m").assertHasNoClickAction()
        link(SettingsPage.TOLLS).assertTextContains("Avoid all")
        link(SettingsPage.NAVIGATION_APP).assertTextContains("Truckie")
    }

    @Test
    fun defaultStopsSaveAndClear() {
        val depot = DailyDefaultPlace("1A Boronia Road", -27.4, 153.1)
        fixture.defaults.save(DailyDefaultStops(samePlace = true, start = depot, end = depot))
        show()
        open(SettingsPage.TRIP, SettingsPage.DEFAULT_STOPS)
        node(DailyDefaultStopsCatalog.SAME_PLACE_TAG).assertIsOn()
        tap(DailyDefaultStopsCatalog.SAME_PLACE_TAG)
        assertFalse(fixture.defaults.current().samePlace)
        node(DailyDefaultStopsCatalog.END_FIELD_TAG).assertExists()
        tap(DailyDefaultStopsCatalog.CLEAR_TAG)
        assertFalse(fixture.defaults.current().isSet)
    }

    @Test
    fun tollChoicesSaveAndBackReturnsOnePage() {
        fixture.tolls.setMode(TollPreference.AVOID_ALL)
        show()
        open(SettingsPage.TRIP, SettingsPage.TOLLS)
        link(SettingsPage.ALLOWED_TOLLS).assertDoesNotExist()
        tap(TollsCatalog.modeTestTag(TollPreference.ALLOW_SOME))
        assertEquals(TollPreference.ALLOW_SOME, fixture.tolls.mode())
        open(SettingsPage.ALLOWED_TOLLS)
        tap(AllowSomeTollListCatalog.selectionTestTag("fix-gateway"))
        assertEquals(setOf("fix-gateway"), fixture.tolls.disallowedRoads())

        systemBack()
        assertOn(SettingsPage.TOLLS)
        node(TollsCatalog.modeTestTag(TollPreference.ALLOW_SOME)).assertIsSelected()
        back()
        assertOn(SettingsPage.TRIP)
        link(SettingsPage.TOLLS).assertTextContains("Allow some")
        back()
        assertOn(SettingsPage.ROOT)
    }

    @Test
    fun navigationAppSaves() {
        show()
        open(SettingsPage.TRIP, SettingsPage.NAVIGATION_APP)
        tap("settings_nav_app_${SettingsPagesHost.MAPS}")
        assertEquals(SettingsPagesHost.MAPS, fixture.navigation.packageName())
        back()
        link(SettingsPage.NAVIGATION_APP).assertTextContains("Google Maps")
    }

    @Test
    fun packScheduleSavesAndHidesEmptyTimes() {
        show()
        open(SettingsPage.PACKS)
        link(SettingsPage.PACK_UPDATES).assertTextContains("Monthly")
        open(SettingsPage.PACK_UPDATES)
        node(PackUpdateScheduleSettingsCatalog.LAST_CHECKED_TEST_TAG).assertDoesNotExist()
        node(PackUpdateScheduleSettingsCatalog.NEXT_CHECK_TEST_TAG).assertDoesNotExist()
        tap("${PackUpdateScheduleSettingsCatalog.FREQUENCY_TEST_TAG}_WEEKLY")
        tap(PackUpdateScheduleSettingsCatalog.UNMETERED_TEST_TAG)
        assertEquals(PackUpdateFrequency.WEEKLY, fixture.schedule.frequency())
        assertFalse(fixture.schedule.unmeteredOnly())
        assertEquals(2, host.scheduleChanges)
        back()
        link(SettingsPage.PACK_UPDATES).assertTextContains("Weekly")

        fixture.schedule.setLastCheckedAtMs(1_800_000_000_000L)
        open(SettingsPage.PACK_UPDATES)
        node(PackUpdateScheduleSettingsCatalog.LAST_CHECKED_TEST_TAG).assertExists()
        node(PackUpdateScheduleSettingsCatalog.NEXT_CHECK_TEST_TAG).assertExists()
    }

    @Test
    fun addressPacksKeepRetryAndDownload() {
        host.snapshot =
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Failed,
                completedStates = 2,
                totalStates = 8,
                failedState = "NSW",
            )
        show()
        open(SettingsPage.PACKS)
        link(SettingsPage.ADDRESS_PACKS).assertTextContains("NSW · 2/8")
        open(SettingsPage.ADDRESS_PACKS)
        tap(AddressPackImportCatalog.RETRY_TEST_TAG)
        assertEquals(1, host.retries)
        rule.onNodeWithText("Installed").performScrollTo().assertExists()
        rule.onAllNodesWithTag(AddressPackSettingsCatalog.rowTestTag("ACT")).assertCountEquals(1)
        tap("${AddressPackSettingsCatalog.rowTestTag("ACT")}_download")
        assertEquals(listOf("ACT"), host.downloads)
    }

    @Test
    fun advancedKeepsAppearanceDemoAndVersion() {
        show()
        open(SettingsPage.ADVANCED)
        tap("settings_appearance_dark")
        assertEquals(ThemeAppearanceMode.DARK, fixture.appearance.mode())
        node(DemoModeCatalog.SETTINGS_TEST_TAG).assertIsOff()
        tap(DemoModeCatalog.SETTINGS_TEST_TAG)
        assertEquals(true, host.demo)
        node("settings_app_version").assertTextContains("1.2.3")
    }

    @Test
    fun legalOpensExistingPagesAndReturns() {
        show()
        open(SettingsPage.LEGAL)
        tap(LicensesCatalog.SETTINGS_ENTRY_TAG)
        node(LicensesCatalog.PAGE_TEST_TAG).assertExists()
        systemBack()
        assertOn(SettingsPage.LEGAL)
        tap(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG)
        node(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG).assertExists()
        back()
        assertOn(SettingsPage.LEGAL)
    }

    @Test
    fun existingFlagsHideRowsAndEmptyGroups() {
        listOf(
            FlagKeys.TOLLS,
            FlagKeys.LICENSES_PAGE,
            FlagKeys.PACK_DOWNLOAD_TERMS,
            FlagKeys.PACK_UPDATE_SCHEDULE,
        ).forEach { fixture.flags.setEnabled(it, false) }
        fixture.flags.setEnabled(FlagKeys.TILED_ADDRESS_PACKS, true)
        show()
        link(SettingsPage.LEGAL).assertDoesNotExist()
        link(SettingsPage.PACKS).assertDoesNotExist()
        open(SettingsPage.TRIP)
        link(SettingsPage.TOLLS).assertDoesNotExist()
    }

    @Test
    fun cabViewDisclaimerIsShownOnceOnRoot() {
        show()
        rule.onAllNodesWithTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).assertCountEquals(1)
        node(SettingsDisclaimerCatalog.TEST_TAG).assertDoesNotExist()
        open(SettingsPage.LEGAL)
        node(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun requiredSafetyDisclaimerIsKeptOnceWithoutCabView() {
        host = SettingsPagesHost(cabView = false)
        show()
        rule.onAllNodesWithTag(SettingsDisclaimerCatalog.TEST_TAG).assertCountEquals(1)
        rule.onNodeWithText("not a permit", substring = true).assertExists()
        open(SettingsPage.ADVANCED)
        node(SettingsDisclaimerCatalog.TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun likeControlsShareOneRowHeight() {
        show()
        link(SettingsPage.PACKS).assertHeightIsEqualTo(64.dp)
        open(SettingsPage.PACKS, SettingsPage.PACK_UPDATES)
        node("${PackUpdateScheduleSettingsCatalog.FREQUENCY_TEST_TAG}_DAILY").assertHeightIsEqualTo(64.dp)
        node(PackUpdateScheduleSettingsCatalog.UNMETERED_TEST_TAG).assertHeightIsEqualTo(64.dp)
        back()
        back()
        open(SettingsPage.TRIP, SettingsPage.TOLLS)
        node(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL)).assertHeightIsEqualTo(64.dp)
        back()
        back()
        open(SettingsPage.ADVANCED)
        node(DemoModeCatalog.SETTINGS_TEST_TAG).assertHeightIsEqualTo(64.dp)
    }
}
