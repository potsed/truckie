package com.truckie1.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.truckie1.app.settings.DailyDefaultPlace
import com.truckie1.app.settings.DailyDefaultStops
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.routing.TollPreference
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Walks every Settings page and saves a screenshot of each.
 * Runs only when SETTINGS_PAGES_SCREENSHOTS names an output folder. See docs/settings-layout.md.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w390dp-h844dp-xhdpi")
class SettingsPagesScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val dir: String? = System.getenv("SETTINGS_PAGES_SCREENSHOTS")
    private val depot = DailyDefaultPlace("1A Boronia Road, Brisbane Airport QLD 4008", -27.39, 153.11)
    private val yard = DailyDefaultPlace("28 Quarry Road, Stapylton QLD 4207", -27.73, 153.23)

    private fun host(
        cabView: Boolean = true,
        dark: Boolean = false,
        separate: Boolean = false,
    ): SettingsPagesHost {
        assumeTrue(dir != null)
        val host = SettingsPagesHost(cabView = cabView)
        host.dark = dark
        host.inventory = LicenseInventory.loadFromAssets(RuntimeEnvironment.getApplication())
        host.fixture.tolls.setMode(TollPreference.ALLOW_SOME)
        host.fixture.tolls.setRoadAllowed("fix-tunnel", false)
        host.fixture.appearance.setMode(if (dark) ThemeAppearanceMode.DARK else ThemeAppearanceMode.SYSTEM)
        host.fixture.defaults.save(DailyDefaultStops(!separate, depot, if (separate) yard else depot))
        host.snapshot =
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Failed,
                completedStates = 1,
                totalStates = 2,
                failedState = "NSW",
            )
        rule.setContent { host.Content() }
        return host
    }

    private fun snap(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$dir/$name.png")
    }

    private fun open(
        tag: String,
        name: String,
    ) {
        rule.onNodeWithTag(tag).performClick()
        snap(name)
    }

    private fun open(
        page: SettingsPage,
        name: String,
    ) = open(page.linkTag, name)

    private fun back(host: SettingsPagesHost) {
        rule.runOnUiThread { host.nav.popBackStack() }
        rule.waitForIdle()
    }

    @Test
    fun everyPage() {
        val host = host()
        snap("01-settings-root")
        open(SettingsPage.TRIP, "02-trip-settings")
        open(SettingsPage.DEFAULT_STOPS, "03-default-start-end")
        back(host)
        open(SettingsPage.TOLLS, "05-toll-roads")
        open(SettingsPage.ALLOWED_TOLLS, "06-allowed-toll-roads")
        back(host)
        back(host)
        open(SettingsPage.NAVIGATION_APP, "07-navigation-handoff")
        back(host)
        back(host)
        open(SettingsPage.PACKS, "08-packs")
        open(SettingsPage.ADDRESS_PACKS, "09-address-packs")
        back(host)
        open(SettingsPage.PACK_UPDATES, "10-pack-update-checks")
        back(host)
        host.fixture.schedule.setLastCheckedAtMs(1_798_761_600_000L)
        open(SettingsPage.PACK_UPDATES, "11-pack-update-checks-with-times")
        back(host)
        back(host)
        open(SettingsPage.ADVANCED, "12-advanced")
        back(host)
        open(SettingsPage.LEGAL, "13-legal")
        open(LicensesCatalog.SETTINGS_ENTRY_TAG, "14-licenses")
        back(host)
        open(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG, "15-legal-obligations")
    }

    @Test
    fun separatePlaces() {
        host(separate = true)
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).performClick()
        open(SettingsPage.DEFAULT_STOPS, "04-default-start-end-separate")
    }

    @Test
    fun darkPages() {
        val host = host(dark = true)
        snap("16-settings-root-dark")
        open(SettingsPage.ADVANCED, "17-advanced-dark")
        back(host)
        rule.onNodeWithTag(SettingsPage.TRIP.linkTag).performClick()
        rule.onNodeWithTag(SettingsPage.TOLLS.linkTag).performClick()
        open(SettingsPage.ALLOWED_TOLLS, "18-allowed-toll-roads-dark")
    }

    @Test
    fun productionLook() {
        val host = host(cabView = false)
        snap("19-settings-root-cabview-off")
        open(SettingsPage.ADVANCED, "20-advanced-cabview-off")
        back(host)
    }
}
