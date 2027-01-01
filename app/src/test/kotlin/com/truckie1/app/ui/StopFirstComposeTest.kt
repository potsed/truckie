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
import com.truckie1.trips.Route
import com.truckie1.trips.StopKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Gherkin: features/stop_first_pullup.feature */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h800dp-hdpi")
class StopFirstComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tour = ActiveTourSession()
    private val pickup = AddressSuggestion("28 Quarry Road, Stapylton QLD 4207", "1", -27.73, 153.25, source = "gnaf")
    private val dropOff = AddressSuggestion("79 Elderslie Road, Yatala QLD 4207", "2", -27.76, 153.23, source = "gnaf")
    private val depot = AddressSuggestion("13 Christensen Road, Stapylton QLD 4207", "3", -27.74, 153.24, source = "gnaf")
    private val fuel = AddressSuggestion("1 Pacific Highway, Yatala QLD 4207", "5", -27.75, 153.22, source = "gnaf")
    private val unverified = AddressSuggestion("Unverified address", "4", -27.70, 153.20, source = "nominatim")
    private val flags = LocalFeatureFlags(
        mapOf(
            FlagKeys.STOP_FIRST_PULLUP to true,
            FlagKeys.DAILY_START_END to false,
            FlagKeys.MAP_HOME to true,
            FlagKeys.STOP_CRUD to true,
            FlagKeys.NAVIGATE to true,
        ),
    )
    private var location: LatLngPoint? = LatLngPoint(-27.47, 153.02)
    private val planner = StopFirstPlanner(tour, flags, { location })

    private fun show(enabled: Boolean = true, fullHome: Boolean = false) {
        flags.setEnabled(FlagKeys.STOP_FIRST_PULLUP, enabled)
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
                canUseCurrentLocation = planner.canUseCurrentLocation,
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
            val autocomplete = AddressAutocomplete { listOf(pickup, dropOff, depot, fuel, unverified) }
            TruckieTheme(darkTheme = false) {
                CompositionLocalProvider(LocalStopFirstSheet provides if (enabled) state else null) {
                    if (fullHome) {
                        StopFirstHomePreview(enabled, autocomplete, tick)
                    } else {
                        StopFirstSheetPreview(state, autocomplete)
                    }
                }
            }
        }
        settle()
    }

    @androidx.compose.runtime.Composable
    private fun StopFirstHomePreview(
        enabled: Boolean,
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
                summaryStrip = homeSummary(enabled, controller),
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
    private fun StopFirstSheetPreview(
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

    private fun homeSummary(enabled: Boolean, controller: MapHomeController): String {
        if (!enabled) return controller.summaryStrip()
        val count = tour.activeRoute()?.stops?.size ?: 0
        return when (count) {
            0 -> "Add stop"
            1 -> "1 stop"
            else -> "$count stops"
        }
    }

    private fun settle() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1000)
        composeRule.waitForIdle()
    }

    private fun search(field: String, text: String = "Road") {
        composeRule.onNodeWithTag(field).performScrollTo().performTextReplacement(text)
        settle()
    }

    private fun select(tag: String, index: Int = 0) {
        composeRule.onAllNodesWithTag(tag)[index].performScrollTo().performClick()
        settle()
    }

    private fun assertWorkChoices() {
        composeRule.onNodeWithTag("kind_pickup_load").assertExists()
        composeRule.onNodeWithTag("kind_drop_off_unload").assertExists()
        composeRule.onNodeWithTag(OtherStopCatalog.OTHER_TAG).assertExists()
        composeRule.onNodeWithText("Other").assertExists()
        composeRule.onNodeWithText("Fuel").assertDoesNotExist()
    }

    private fun openOtherOptions() {
        composeRule.onNodeWithTag(OtherStopCatalog.OTHER_TAG).performClick()
        settle()
        composeRule.onNodeWithTag("kind_other_options").assertExists()
        OtherStopCatalog.options.forEach { option ->
            composeRule.onNodeWithTag(option.tag).assertExists()
        }
        composeRule.onNodeWithText("Refuel").assertExists()
        composeRule.onNodeWithText("Break").assertExists()
        composeRule.onNodeWithText("Vehicle Maintenance").assertExists()
        assertRemovedOtherLabels()
    }

    private fun assertRemovedOtherLabels() {
        composeRule.onNodeWithText("Rest or sleep").assertDoesNotExist()
        composeRule.onNodeWithText("Meal").assertDoesNotExist()
        composeRule.onNodeWithText("Toilets").assertDoesNotExist()
        composeRule.onNodeWithText("Vehicle wash").assertDoesNotExist()
        composeRule.onNodeWithText("Service or repair").assertDoesNotExist()
    }

    private fun assertSavedRefuel(day: Route) {
        val refuel = day.stops.single { it.kind == StopKind.REFUEL }
        composeRule.onNodeWithTag("stop_kind_label_${refuel.id}", useUnmergedTree = true)
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithTag("stop_row_${refuel.id}").assertTextContains("Refuel")
        composeRule.onNodeWithText("Fuel").assertDoesNotExist()
        assertRemovedOtherLabels()
    }

    private fun snap(name: String) {
        val dir = System.getenv("STOP_FIRST_SCREENSHOTS")
            ?: System.getProperty("STOP_FIRST_SCREENSHOTS")
            ?: return
        composeRule.onRoot().captureRoboImage("$dir/$name.png")
    }

    @Test
    fun driverAddsDailyStopsAndSuggestionsDisappear() {
        show()
        composeRule.onNodeWithTag("create_route_title").assertDoesNotExist()
        composeRule.onNodeWithTag("route_round_trip_row").assertDoesNotExist()
        composeRule.onNodeWithTag("route_start_summary").assertDoesNotExist()
        assertWorkChoices()
        openOtherOptions()
        snap("12-other-options")
        composeRule.onNodeWithTag("kind_pickup_load").performClick()
        settle()
        snap("01-empty")

        search("add_find_stops_field")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(3)
        composeRule.onNodeWithText(fuel.label).assertDoesNotExist()
        composeRule.onNodeWithText("Unverified address").assertDoesNotExist()
        assertNull(tour.activeRoute())
        snap("02-address-suggestions")

        select("address_suggestion", 0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        composeRule.onNodeWithTag("kind_drop_off_unload").performScrollTo().performClick()
        search("add_find_stops_field", "Elderslie")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(1)
        select("address_suggestion", 0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        composeRule.onNodeWithTag(OtherStopCatalog.OTHER_TAG).performScrollTo().performClick()
        settle()
        composeRule.onNodeWithTag("kind_other_refuel").performScrollTo().performClick()
        settle()
        search("add_find_stops_field", "Pacific")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(1)
        select("address_suggestion", 0)
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)

        val day = requireNotNull(tour.activeRoute())
        assertTrue(DayTripCatalog.isDayTrip(day))
        assertTrue(tour.listRoutes().isEmpty())
        assertEquals(listOf(pickup.label, dropOff.label, fuel.label), day.stops.map { it.addressLabel })
        assertEquals(
            listOf(StopKind.PICKUP_LOAD, StopKind.DROP_OFF_UNLOAD, StopKind.REFUEL),
            day.stops.map { it.kind },
        )
        assertSavedRefuel(day)
        snap("03-pickup-drop-off-and-fuel")

        composeRule.onNodeWithTag("stop_delete_${day.stops.first().id}").performScrollTo().performClick()
        settle()
        assertEquals(listOf(dropOff.label, fuel.label), tour.activeRoute()?.stops?.map { it.addressLabel })
    }

    @Test
    fun creatingARouteLeavesDailyStopsOffTheNewRoute() {
        show()
        search("add_find_stops_field")
        select("address_suggestion")
        val dayId = requireNotNull(tour.activeRoute()?.id)

        val created = tour.createRoute(
            name = "Regular",
            dateChoice = com.truckie1.trips.RouteDateChoice.TODAY,
            start = com.truckie1.trips.RouteEndpoint("Depot", -27.3, 153.0),
            end = com.truckie1.trips.RouteEndpoint("Yard", -27.7, 153.0),
        )
        assertTrue(created.stops.isEmpty())
        assertEquals(listOf(pickup.label), tour.routeById(dayId)?.stops?.map { it.addressLabel })
        assertEquals(1, tour.listRoutes().size)
        assertTrue(planner.startNewStops())
        composeRule.onNodeWithTag("add_find_stops_field").performClick()
        settle()
        composeRule.onNodeWithText(pickup.label).assertExists()
        composeRule.onNodeWithTag("route_round_trip_row").assertDoesNotExist()
        snap("04-daily-stops-after-creating-route")
    }

    @Test
    fun missingLocationStillSavesDailyStops() {
        location = null
        show()
        search("add_find_stops_field")
        select("address_suggestion")
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertTrue(tour.listRoutes().isEmpty())
        assertNull(tour.activeRoute()?.start)
        composeRule.onNodeWithTag("route_start_field").assertDoesNotExist()
        snap("05-location-unavailable")
    }

    @Test
    fun homeMapShowsStopFirstPullUp() {
        show(fullHome = true)
        composeRule.onNodeWithTag("add_find_stops_field").assertExists()
        composeRule.onNodeWithTag("create_route_title").assertDoesNotExist()
        search("add_find_stops_field")
        select("address_suggestion")
        composeRule.onAllNodesWithTag("address_suggestion").assertCountEquals(0)
        assertEquals(1, tour.activeRoute()?.stops?.size)
        assertTrue(tour.listRoutes().isEmpty())
        snap("06-home-map")
    }

    @Test
    fun disabledFlagShowsPreviousCreateRouteForm() {
        show(enabled = false, fullHome = true)
        composeRule.onNodeWithTag("create_route_title").assertExists()
        composeRule.onNodeWithTag("add_find_stops_field").assertDoesNotExist()
    }
}
