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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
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
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.47, 153.02)
    private val planner = StopFirstPlanner(tour, flags, { location })

    private fun show(dailyEnabled: Boolean = true, fullHome: Boolean = false) {
        flags.setEnabled(FlagKeys.DAILY_START_END, dailyEnabled)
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
                showDailyEndpoints = DailyStartEndCatalog.isEnabled(flags),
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
            val autocomplete = AddressAutocomplete { listOf(depot, pickup, dropOff, yard, fuel, unverified) }
            TruckieTheme(darkTheme = false) {
                CompositionLocalProvider(LocalStopFirstSheet provides state) {
                    if (fullHome) {
                        DailyStartEndHomePreview(autocomplete, tick)
                    } else {
                        DailyStartEndSheetPreview(state, autocomplete)
                    }
                }
            }
        }
        settle()
    }

    @androidx.compose.runtime.Composable
    private fun DailyStartEndHomePreview(
        autocomplete: AddressAutocomplete,
        tick: Int,
    ) {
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
    private fun DailyStartEndSheetPreview(
        state: StopFirstSheetState,
        autocomplete: AddressAutocomplete,
    ) {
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

    private fun search(text: String = "Road") {
        composeRule.onNodeWithTag("add_find_stops_field").performScrollTo().performTextReplacement(text)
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
        val dir = System.getenv("DAILY_START_END_SCREENSHOTS")
            ?: System.getProperty("DAILY_START_END_SCREENSHOTS")
            ?: return
        composeRule.onRoot().captureRoboImage("$dir/$name.png")
    }

    @Test
    fun dailyPullUpAsksForChosenStartAndEndStops() {
        show()
        composeRule.onNodeWithTag("kind_start").assertExists()
        composeRule.onNodeWithTag("kind_end").assertExists()
        composeRule.onNodeWithTag("kind_pickup_load").assertExists()
        composeRule.onNodeWithTag("kind_drop_off_unload").assertExists()
        composeRule.onNodeWithTag("kind_fuel").assertExists()
        composeRule.onNodeWithTag("route_round_trip_row").assertExists()
        composeRule.onNodeWithTag("route_start_field").assertDoesNotExist()
        composeRule.onNodeWithText("Current location").assertDoesNotExist()
        composeRule.onNodeWithTag("create_route_title").assertDoesNotExist()
        assertTrue(labels(StopKind.START).isEmpty())
        snap("01-empty-start-end")
    }

    @Test
    fun driverChoosesVerifiedStartStopAndSuggestionsDisappear() {
        show()
        chooseKind("kind_start")
        search("Boronia")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(5)
        composeRule.onNodeWithText("Unverified address").assertDoesNotExist()
        snap("02-start-suggestions")

        select(0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        composeRule.onNodeWithText(depot.label).assertExists()
        val day = requireNotNull(tour.activeRoute())
        assertTrue(DayTripCatalog.isDayTrip(day))
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertNull(day.start)
        assertNull(day.end)
        assertTrue(tour.listRoutes().isEmpty())
        snap("03-start-selected")
    }

    @Test
    fun roundTripUsesStartStopAndDriverCanPickADifferentEnd() {
        show()
        chooseKind("kind_start")
        search("Boronia")
        select()
        composeRule.onNodeWithTag("route_round_trip_row").performScrollTo().performClick()
        settle()
        val roundTrip = requireNotNull(tour.activeRoute())
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertTrue(planner.roundTrip)
        assertNull(roundTrip.start)
        snap("04-round-trip")

        composeRule.onNodeWithTag("route_round_trip_row").performScrollTo().performClick()
        settle()
        chooseKind("kind_end")
        search("Christensen")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(5)
        snap("05-end-suggestions")
        select(3)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        assertEquals(listOf(yard.label), labels(StopKind.END))
        assertFalse(planner.roundTrip)
        assertTrue(tour.listRoutes().isEmpty())
        snap("06-different-end")
    }

    @Test
    fun pickupDropOffAndFuelStayAvailableAndDoNotChangeStartOrEnd() {
        show()
        chooseKind("kind_start")
        search("Boronia")
        select()
        composeRule.onNodeWithTag("route_round_trip_row").performScrollTo().performClick()
        settle()
        chooseKind("kind_pickup_load")
        search()
        select(1)
        chooseKind("kind_drop_off_unload")
        search("Elderslie")
        select(2)
        chooseKind("kind_fuel")
        search("Pacific")
        select(4)
        val day = requireNotNull(tour.activeRoute())
        assertEquals(
            listOf(StopKind.START, StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.FUEL, StopKind.END),
            day.stops.map { it.kind },
        )
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(depot.label), labels(StopKind.END))
        assertNull(day.start)
        assertTrue(tour.listRoutes().isEmpty())
        snap("07-stops-with-round-trip")
    }

    @Test
    fun missingLocationStillLetsTheDriverChooseStartStop() {
        location = null
        show()
        chooseKind("kind_start")
        search("Boronia")
        select()
        chooseKind("kind_pickup_load")
        search()
        select(1)
        assertEquals(listOf(depot.label), labels(StopKind.START))
        assertEquals(listOf(pickup.label), labels(StopKind.PICKUP_LOAD))
        assertTrue(tour.listRoutes().isEmpty())
        snap("08-location-unavailable")
    }

    @Test
    fun homeMapShowsDailyStartAndEndStops() {
        show(fullHome = true)
        composeRule.onNodeWithTag("kind_start").assertExists()
        composeRule.onNodeWithTag("kind_end").assertExists()
        composeRule.onNodeWithTag("add_find_stops_field").assertExists()
        composeRule.onNodeWithTag("create_route_title").assertDoesNotExist()
        snap("09-home-map")
    }

    @Test
    fun disabledDailyFlagHidesStartEndAndRoundTrip() {
        show(dailyEnabled = false)
        composeRule.onNodeWithTag("kind_start").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_end").assertDoesNotExist()
        composeRule.onNodeWithTag("route_round_trip_row").assertDoesNotExist()
        composeRule.onNodeWithTag("kind_pickup_load").assertExists()
        search()
        select(1)
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertNull(tour.activeRoute()?.start)
    }
}
