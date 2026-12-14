package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.truckie1.trips.RouteListRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Gherkin: features/view_cancel_routes.feature — Routes list Compose surface.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ViewCancelRoutesComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listShowsNameDateStartEndStopsAndVehicle() {
        val row = RouteListRow(
            id = "r1",
            name = "Airport run",
            date = LocalDate.of(2026, 12, 14),
            startLabel = "28 Quarry Road, Stapylton QLD 4207",
            endLabel = "174 Tingal Road, Wynnum QLD 4178",
            stopsCount = 2,
            vehicleLabel = "TRK001 · Demo",
            isActive = true,
        )
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    RoutesListScreen(
                        rows = listOf(row),
                        onOpen = {},
                        onCancelOrDelete = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("routes_list").assertIsDisplayed()
        composeRule.onNodeWithText("Airport run").assertIsDisplayed()
        composeRule.onNodeWithText("14 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithText("28 Quarry Road, Stapylton QLD 4207 → 174 Tingal Road, Wynnum QLD 4178")
            .assertIsDisplayed()
        composeRule.onNodeWithText("2 stops").assertIsDisplayed()
        composeRule.onNodeWithText("TRK001 · Demo").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun emptyStateLoadsWithoutCommentary() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    RoutesListScreen(
                        rows = emptyList(),
                        onOpen = {},
                        onCancelOrDelete = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("routes_empty").assertIsDisplayed()
        composeRule.onNodeWithText("No Routes yet").assertIsDisplayed()
    }

    @Test
    fun cancelShowsConfirmThenInvokesCallback() {
        var cancelled = false
        val row = RouteListRow(
            id = "r1",
            name = "Morning run",
            date = LocalDate.of(2026, 12, 14),
            startLabel = "A",
            endLabel = "B",
            stopsCount = 0,
            vehicleLabel = "ABC123",
            isActive = true,
        )
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    RoutesListScreen(
                        rows = listOf(row),
                        onOpen = {},
                        onCancelOrDelete = { cancelled = true },
                    )
                }
            }
        }
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Cancel \"Morning run\"?").assertIsDisplayed()
        composeRule.onNodeWithTag("routes_confirm_destructive").performClick()
        assertTrue(cancelled)
    }

    @Test
    fun openInvokesCallbackOnRowTap() {
        var openedId: String? = null
        val row = RouteListRow(
            id = "open-me",
            name = "Depot run",
            date = LocalDate.of(2026, 12, 14),
            startLabel = "Start",
            endLabel = "End",
            stopsCount = 1,
            vehicleLabel = "ABC123",
            isActive = false,
        )
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    RoutesListScreen(
                        rows = listOf(row),
                        onOpen = { openedId = it.id },
                        onCancelOrDelete = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("route_row_open-me").performClick()
        assertEquals("open-me", openedId)
    }
}
