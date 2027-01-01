package com.truckie1.app.ui

import com.truckie1.app.packs.InMemoryPackUpdateScheduleStore
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.settings.InMemoryDailyDefaultStopsStore
import com.truckie1.app.settings.InMemoryNavigationAppStore
import com.truckie1.app.settings.InMemoryThemeAppearanceStore
import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle

/** Full Settings inputs used by layout and daily-default screenshot tests. */
class SettingsScreenFixture(
    cabView: Boolean = false,
    val defaults: DailyDefaultStopsRepository = InMemoryDailyDefaultStopsStore(),
    val autocomplete: AddressAutocomplete = AddressAutocomplete { emptyList() },
) {
    val flags = LocalFeatureFlags(
        mapOf(
            FlagKeys.STOP_FIRST_PULLUP to true,
            FlagKeys.DAILY_START_END to true,
            FlagKeys.SETTINGS_DISCLAIMER to true,
            FlagKeys.LICENSES_PAGE to true,
            FlagKeys.PACK_DOWNLOAD_TERMS to true,
            FlagKeys.TOLLS to true,
            FlagKeys.AU_TOLL_ROADS_PACK to true,
            FlagKeys.INDIVIDUAL_TOLL_SELECTION to true,
            FlagKeys.PACK_UPDATE_SCHEDULE to true,
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to true,
            FlagKeys.TILED_ADDRESS_PACKS to false,
            FlagKeys.NAVIGATE to true,
            FlagKeys.CABVIEW_REDESIGN to cabView,
        ),
    )
    val tolls = InMemoryTollPreferenceStore()
    val schedule = InMemoryPackUpdateScheduleStore()
    val appearance = InMemoryThemeAppearanceStore()
    val navigation = InMemoryNavigationAppStore()
    val navigationQuery = InstalledNavigationAppQuery { emptyList() }
    val tollPack = loadTollFixture()
    val vehicle = Vehicle(
        rego = "ABC123",
        nickname = "Rigid HCV",
        vehicleType = "Rigid",
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = 12.0,
        gcmT = 18.0,
        axleCount = 2,
    )

    val cabView: Boolean = cabView

    private fun loadTollFixture(): TollRoadPack {
        val json = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"),
        ) { "tiny toll fixture missing" }.bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }
}
