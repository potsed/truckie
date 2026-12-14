package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/route_sheet_snap_settle.feature —
 * swipe settle lands on an anchor (not stuck between peek/half/full).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RouteSheetSnapSettleComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun swipeUpFromPeekSettlesOntoHalfOrFullAnchor() {
        var settled = RouteSheetValue.Peek
        composeRule.setContent {
            TruckieTheme {
                Box(modifier = Modifier.size(390.dp, 780.dp)) {
                    MapHomeScreen(
                        state = MapHomeUiState(
                            route = null,
                            sheetValue = RouteSheetValue.Peek,
                            summaryStrip = "No route",
                        ),
                        onSheetValueChange = { settled = it },
                        onCreateRoute = {},
                        onAddStop = { _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeRule.onNodeWithTag("route_drag_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("route_drag_sheet").performTouchInput {
            swipeUp(startY = bottom * 0.85f, endY = top + height * 0.25f)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()

        assert(settled == RouteSheetValue.Half || settled == RouteSheetValue.Full) {
            "expected settle to Half or Full after swipe up, got $settled"
        }
        composeRule
            .onNodeWithContentDescription("Route drag sheet $settled")
            .assertIsDisplayed()
    }
}
