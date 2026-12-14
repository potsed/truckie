package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.truckie1.trips.Route
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: map_first_home / route_sheet_polish —
 * drawer header drops stop-count title; keeps vehicle pill + stops.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MapHomeSheetHeaderComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sheetOmitsSummaryTitleButShowsVehiclePillAndStops() {
        val route = Route(
            id = "r-header",
            name = "Morning run",
            dateEpochDay = 20_000,
            status = RouteStatus.ACTIVE,
            stops = listOf(
                RouteStop(
                    id = "s1",
                    addressLabel = "1 Queen St, Brisbane",
                    kind = StopKind.PICKUP_LOAD,
                    order = 0,
                ),
            ),
        )
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Box(modifier = Modifier.size(390.dp, 780.dp)) {
                    MapHomeScreen(
                        state = MapHomeUiState(
                            route = route,
                            sheetValue = RouteSheetValue.Half,
                            summaryStrip = "1 stop · Morning run",
                        ),
                        onSheetValueChange = {},
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        vehicleProfilePillLabel = "4.3m  42.5t",
                        cabViewEnabled = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag("route_summary_strip").assertDoesNotExist()
        composeRule.onNodeWithText("1 stop · Morning run").assertDoesNotExist()
        composeRule.onNodeWithTag("vehicle_profile_pill").assertIsDisplayed()
        // Stops body unchanged — node is composed (may need scroll on short peek/half).
        composeRule.onNodeWithTag("stop_row_s1").assertExists()
    }
}
