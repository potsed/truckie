package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.truckie1.app.settings.InMemoryDailyDefaultStopsStore
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.RouteNavigateSession
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.StubPathRouter
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.DayTripCatalog
import com.truckie1.trips.StopKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Gherkin: features/daily_start_end.feature */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h800dp-hdpi")
class DailyStartEndComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tour = ActiveTourSession()
    private val depot = AddressSuggestion("DHL Boronia Road, Brisbane Airport QLD 4008", "d", -27.39, 153.12, source = "gnaf")
    private val pickup = AddressSuggestion("28 Quarry Road, Stapylton QLD 4207", "1", -27.73, 153.25, source = "gnaf")
    private val dropOff = AddressSuggestion("79 Elderslie Road, Yatala QLD 4207", "2", -27.76, 153.23, source = "gnaf")
    private val yard = AddressSuggestion("13 Christensen Road, Stapylton QLD 4207", "3", -27.74, 153.24, source = "gnaf")
    private val fuel = AddressSuggestion("1 Pacific Highway, Yatala QLD 4207", "5", -27.75, 153.22, source = "gnaf")
    private val unverified = AddressSuggestion("Unverified address", "4", -27.70, 153.20, source = "nominatim")
    private val flags = LocalFeatureFlags(
        mapOf(
            FlagKeys.STOP_FIRST_PULLUP to true,
            FlagKeys.DAILY_START_END to true,
            FlagKeys.MAP_HOME to true,
            FlagKeys.STOP_CRUD to true,
            FlagKeys.NAVIGATE to true,
            FlagKeys.SETTINGS_DISCLAIMER to true,
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.47, 153.02)
    private val defaults = InMemoryDailyDefaultStopsStore()
    private val planner = StopFirstPlanner(tour, flags, { location }, defaults = defaults)
    private val autocomplete = AddressAutocomplete { listOf(depot, pickup, dropOff, yard, fuel, unverified) }

    private fun showTrip(dailyEnabled: Boolean = true, fullHome: Boolean = false) {
        flags.setEnabled(FlagKeys.DAILY_START_END, dailyEnabled)
        planner.applyDefaults()
        composeRule.setContent {
            var tick by remember { mutableIntStateOf(0) }
            @Suppress("UNUSED_EXPRESSION")
            tick
            fun changed(ok: Boolean): Boolean {
                tick += 1
                return ok
            }
            val state = StopFirstSheetState(
                start = planner.start,
                end = planner.end,
                roundTrip = planner.roundTrip,
                canUseCurrentLocation = false,
                showDailyEndpoints = false,
                actions = StopFirstSheetActions(
                    onAddStop = { suggestion, kind -> changed(planner.addStop(suggestion, kind)) },
                    onSetStart = { changed(planner.setStart(it)) },
                    onSetEnd = { changed(planner.setEnd(it)) },
                    onUseCurrentLocation = { changed(planner.useCurrentLocation()) },
                    onRoundTrip = { changed(planner.setRoundTrip(it)) },
                ),
                stopActions = StopFirstListActions(
                    enabled = true,
                    onDelete = { stop ->
                        tour.removeStop(stop.id)
                        tick += 1
                    },
                ),
            )
            TruckieTheme(darkTheme = false) {
                CompositionLocalProvider(LocalStopFirstSheet provides state) {
                    if (fullHome) {
                        DailyStartEndHomePreview(tick)
                    } else {
                        DailyStartEndSheetPreview(state)
                    }
                }
            }
        }
        settle()
    }

    private fun showSettings(dailyEnabled: Boolean = true) {
        flags.setEnabled(FlagKeys.DAILY_START_END, dailyEnabled)
        val fixture = SettingsScreenFixture(defaults = defaults, autocomplete = autocomplete)
        fixture.flags.setEnabled(FlagKeys.DAILY_START_END, dailyEnabled)
        composeRule.setContent {
            var tick by remember { mutableIntStateOf(0) }
            @Suppress("UNUSED_EXPRESSION")
            tick
            TruckieTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                    ) {
                        SettingsScreen(
                            bufferM = 0.3,
                            featureFlags = fixture.flags,
                            showDisclaimer = true,
                            showLicensesEntry = true,
                            onOpenLicenses = {},
                            onOpenLegalObligations = {},
                            showDemoModeSwitch = true,
                            onDemoModeChanged = {},
                            showNavigationAppPicker = true,
                            navigationAppStore = fixture.navigation,
                            navigationAppQuery = fixture.navigationQuery,
                            showTollPreferences = true,
                            tollPreferenceStore = fixture.tolls,
                            tollRoadPack = fixture.tollPack,
                            selectedVehicle = fixture.vehicle,
                            themeAppearanceStore = fixture.appearance,
                            installedAddressPackStates = setOf("QLD"),
                            onDownloadAddressPackState = {},
                            packUpdateScheduleStore = fixture.schedule,
                            dailyDefaultStopsStore = defaults,
                            dailyDefaultStopsAutocomplete = autocomplete,
                            onDailyDefaultStopsChanged = {
                                planner.applyDefaults()
                                tick += 1
                            },
                        )
                    }
                }
            }
        }
        settle()
    }

    @androidx.compose.runtime.Composable
    private fun DailyStartEndHomePreview(tick: Int) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        val controller = remember {
            MapHomeController(
                routeSession = tour,
                navigateSession = RouteNavigateSession(
                    composerProvider = { MultiStopTourComposer(StubPathRouter()) },
                ),
                polylineSession = MapRoutePolylineSession(),
                flags = flags,
                bridgeLoader = { emptyList() },
                activeVehicleHeightM = { null },
                clearanceBufferM = { 0.3 },
            )
        }
        MapHomeScreen(
            state = MapHomeUiState(
                route = tour.activeRoute(),
                sheetValue = RouteSheetValue.Full,
                summaryStrip = when (val count = tour.activeRoute()?.stops?.size ?: 0) {
                    0 -> "Add stop"
                    1 -> "1 stop"
                    else -> "$count stops"
                },
            ),
            onSheetValueChange = {},
            onCreateRoute = {},
            onAddStop = { _, _, _ -> },
            autocomplete = autocomplete,
            requireVerifiedAddress = true,
            requireStartEnd = true,
            showNavigateAction = true,
            stopCrudEnabled = true,
            featureFlags = flags,
        )
    }

    @androidx.compose.runtime.Composable
    private fun DailyStartEndSheetPreview(state: StopFirstSheetState) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                StopFirstSheet(
                    state = state,
                    route = tour.activeRoute(),
                    autocomplete = autocomplete,
                    onNavigateRoute = {},
                )
            }
        }
    }

    private fun settle() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1000)
        composeRule.waitForIdle()
    }

    private fun search(tag: String, text: String = "Road") {
        composeRule.onNodeWithTag(tag).performScrollTo().performTextReplacement(text)
        settle()
    }

    private fun select(index: Int = 0) {
        composeRule.onAllNodesWithTag("address_suggestion")[index].performScrollTo().performClick()
        settle()
    }

    private fun chooseKind(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        settle()
    }

    private fun labels(kind: StopKind) = tour.activeRoute()?.stops?.filter { it.kind == kind }?.map { it.addressLabel }.orEmpty()

    private fun snap(name: String) {
        val dir = System.getenv("DAILY_DEFAULT_STOPS_SCREENSHOTS")
            ?: System.getProperty("DAILY_DEFAULT_STOPS_SCREENSHOTS")
            ?: return
        composeRule.onRoot().captureRoboImage("$dir/$name.png")
    }

    @Test
    fun dailyPullUpOffersOnlyWorkStops() {
        showTrip()
        composeRule.onNodeWithTag("kind_start").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_end").assertDoesNotExist()
        composeRule.onNodeWithTag("route_round_trip_row").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_pickup_load").assertExists()
        composeRule.onNodeWithTag("kind_drop_off_unload").assertExists()
        composeRule.onNodeWithTag(OtherStopCatalog.OTHER_TAG).assertExists()
        composeRule.onNodeWithText("Other").assertExists()
        composeRule.onNodeWithText("Fuel").assertDoesNotExist()
        composeRule.onNodeWithTag(OtherStopCatalog.OTHER_TAG).performClick()
        settle()
        composeRule.onNodeWithText("Refuel").assertExists()
        composeRule.onNodeWithText("Break").assertExists()
        composeRule.onNodeWithText("Vehicle Maintenance").assertExists()
        composeRule.onNodeWithText("Rest or sleep").assertDoesNotExist()
        composeRule.onNodeWithText("Vehicle wash").assertDoesNotExist()
        composeRule.onNodeWithText("Service or repair").assertDoesNotExist()
        composeRule.onNodeWithText("Meal").assertDoesNotExist()
        composeRule.onNodeWithText("Toilets").assertDoesNotExist()
        snap("12-other-options")
        composeRule.onNodeWithTag("kind_pickup_load").performClick()
        settle()
        composeRule.onNodeWithText("Current location").assertDoesNotExist()
        composeRule.onNodeWithTag("create_route_title").assertDoesNotExist()
        snap("01-pullup-no-default")
    }

    @Test
    fun noDefaultLeavesOnlyAddedWorkStops() {
        showTrip()
        chooseKind("kind_pickup_load")
        search("add_find_stops_field")
        select(1)
        val day = requireNotNull(tour.activeRoute())
        assertTrue(DayTripCatalog.isDayTrip(day))
        assertEquals(listOf(pickup.label), labels(StopKind.PICKUP_LOAD))
        assertTrue(labels(StopKind.START).isEmpty())
        assertTrue(labels(StopKind.END).isEmpty())
        assertNull(day.start)
        assertTrue(tour.listRoutes().isEmpty())
    }

    @Test
    fun settingsSamePlaceAddsStartAndEndStops() {
        showSettings()
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).assertExists()
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SAME_PLACE_TAG).assertExists()
        snap("02-settings-same-place")
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo()
        snap("02-settings-same-place-scrolled")
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.PLACE_FIELD_TAG).performScrollTo()

        search(DailyDefaultStopsCatalog.PLACE_FIELD_TAG, "Boronia")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(1)
        composeRule.onNodeWithText(depot.label).assertExists()
        composeRule.onNodeWithText(pickup.label).assertDoesNotExist()
        composeRule.onNodeWithText("Unverified address").assertDoesNotExist()
        snap("03-settings-suggestions")

        select(0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        composeRule.onNodeWithText(depot.label).assertExists()
        assertEquals(depot.label, defaults.current().start?.label)
        assertEquals(depot.label, defaults.current().end?.label)
        val day = requireNotNull(tour.activeRoute())
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertNull(day.start)
        assertTrue(tour.listRoutes().isEmpty())
        snap("04-settings-same-place-selected")
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo()
        snap("04-settings-same-place-selected-scrolled")
    }

    @Test
    fun settingsSeparateStartAndEndPlaces() {
        showSettings()
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SAME_PLACE_TAG).performScrollTo().performClick()
        settle()
        snap("05-settings-separate")
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo()
        snap("05-settings-separate-scrolled")
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.START_FIELD_TAG).performScrollTo()
        search(DailyDefaultStopsCatalog.START_FIELD_TAG, "Boronia")
        select(0)
        search(DailyDefaultStopsCatalog.END_FIELD_TAG, "Christensen")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(1)
        composeRule.onNodeWithText(pickup.label).assertDoesNotExist()
        select(0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        assertEquals(depot.label, defaults.current().start?.label)
        assertEquals(yard.label, defaults.current().end?.label)
        assertFalse(defaults.current().samePlace)
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(yard.label), labels(StopKind.END))
        snap("06-settings-separate-selected")
        composeRule.onNodeWithTag(SettingsDisclaimerCatalog.TEST_TAG).performScrollTo()
        snap("06-settings-separate-selected-scrolled")
    }

    @Test
    fun defaultPlaceAppearsOnTheTripAndWorkStopsLeaveItUnchanged() {
        DailyDefaultStopsCatalog.saveSamePlace(defaults, depot)
        showTrip()
        composeRule.onAllNodesWithText(depot.label).assertCountEquals(2)
        snap("07-pullup-round-trip-stops")
        chooseKind("kind_pickup_load")
        search("add_find_stops_field")
        select(1)
        chooseKind("kind_drop_off_unload")
        search("add_find_stops_field", "Elderslie")
        select(0)
        chooseKind(OtherStopCatalog.OTHER_TAG)
        chooseKind("kind_other_refuel")
        search("add_find_stops_field", "Pacific")
        select(0)
        val day = requireNotNull(tour.activeRoute())
        assertEquals(
            listOf(StopKind.START, StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.REFUEL, StopKind.END),
            day.stops.map { it.kind },
        )
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertEquals(depot.label, defaults.current().start?.label)
        assertNull(day.start)
        assertTrue(tour.listRoutes().isEmpty())
        val refuel = day.stops.single { it.kind == StopKind.REFUEL }
        composeRule.onNodeWithTag("stop_kind_label_${refuel.id}", useUnmergedTree = true)
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithTag("stop_row_${refuel.id}").assertTextContains("Refuel")
        composeRule.onNodeWithText("Fuel").assertDoesNotExist()
        composeRule.onNodeWithText("Rest or sleep").assertDoesNotExist()
        composeRule.onNodeWithText("Meal").assertDoesNotExist()
        composeRule.onNodeWithText("Toilets").assertDoesNotExist()
        composeRule.onNodeWithText("Vehicle wash").assertDoesNotExist()
        composeRule.onNodeWithText("Service or repair").assertDoesNotExist()
        snap("08-work-stops-keep-defaults")
    }

    @Test
    fun homeMapShowsWorkStopsWithoutStartEndButtons() {
        DailyDefaultStopsCatalog.saveSamePlace(defaults, depot)
        showTrip(fullHome = true)
        composeRule.onNodeWithTag("kind_start").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_end").assertDoesNotExist()
        composeRule.onNodeWithTag("route_round_trip_row").assertDoesNotExist()
        composeRule.onNodeWithTag("add_find_stops_field").assertExists()
        snap("09-home-map")
    }

    @Test
    fun disabledDailyFlagHidesSettingsDefault() {
        showSettings(dailyEnabled = false)
        composeRule.onNodeWithTag(DailyDefaultStopsCatalog.SECTION_TAG).assertDoesNotExist()
    }

    @Test
    fun disabledDailyFlagLeavesTripWithoutStartOrEnd() {
        showTrip(dailyEnabled = false)
        composeRule.onNodeWithTag("kind_start").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_pickup_load").assertExists()
        search("add_find_stops_field")
        select(1)
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertNull(tour.activeRoute()?.start)
    }
}
