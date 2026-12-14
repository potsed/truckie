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
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Drawer header shows route name only next to the vehicle pill
 * (not endpoints / stop-count fluff from the old summary strip).
 * Gherkin: map_first_home / route_sheet_polish.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MapHomeSheetHeaderComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sheetHeadingShowsRouteNameOnlyWithVehiclePill() {
        val route = Route(
            id = "r-header",
            name = "14 Dec 2026 - Route A",
            dateEpochDay = 20_000,
            status = RouteStatus.ACTIVE,
            start = RouteEndpoint(
                addressLabel = "1-31 Elsie Street Kallangur QLD 4503",
                latitude = -27.25,
                longitude = 152.95,
            ),
            end = RouteEndpoint(
                addressLabel = "1-31 Elsie Street Kallangur QLD 4503",
                latitude = -27.25,
                longitude = 152.95,
            ),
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
                            summaryStrip = "14 Dec 2026 - Route A",
                        ),
                        onSheetValueChange = {},
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        vehicleProfilePillLabel = "2.0m  1t",
                        cabViewEnabled = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag("route_summary_strip")
            .assertIsDisplayed()
        composeRule.onNodeWithText("14 Dec 2026 - Route A").assertIsDisplayed()
        composeRule.onNodeWithText("round trip", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("0 stops", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Elsie Street", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("vehicle_profile_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("stop_row_s1").assertExists()
    }
}
