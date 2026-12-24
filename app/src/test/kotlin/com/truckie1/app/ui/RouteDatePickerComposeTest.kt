package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Gherkin: features/route_date_picker.feature — Pick a date opens a picker.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RouteDatePickerComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pickADateOpensDatePickerDialog() {
        setCreateRouteForm()
        composeRule.onNodeWithTag("date_custom_card").performScrollTo().performClick()
        composeRule.onNodeWithTag(RouteDatePickerCatalog.DIALOG_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun confirmingPickerUsesChosenDayNotTodayPlusSeven() {
        var created: CreateRouteInput? = null
        setCreateRouteForm(onCreateRoute = { created = it })
        val today = LocalDate.now()
        composeRule.onNodeWithTag("date_custom_card").performScrollTo().performClick()
        composeRule.onNodeWithTag(RouteDatePickerCatalog.DIALOG_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(RouteDatePickerCatalog.CONFIRM_TEST_TAG).performClick()
        composeRule.waitForIdle()

        val formatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
        composeRule.onNodeWithTag("date_custom_card")
            .assertTextContains(today.format(formatter), substring = true)

        composeRule.onNodeWithTag("confirm_route_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val input = requireNotNull(created)
        assertEquals(today, input.customDate)
        assertNotEquals(today.plusDays(7), input.customDate)
    }

    @Test
    fun dismissingPickerKeepsTodayAndDoesNotApplyPlusSeven() {
        var created: CreateRouteInput? = null
        setCreateRouteForm(onCreateRoute = { created = it })
        composeRule.onNodeWithTag("date_custom_card").performScrollTo().performClick()
        composeRule.onNodeWithTag(RouteDatePickerCatalog.DISMISS_TEST_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("date_today_card").assertIsSelected()
        composeRule.onNodeWithTag("confirm_route_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val input = requireNotNull(created)
        assertEquals(null, input.customDate)
    }

    private fun setCreateRouteForm(
        onCreateRoute: (CreateRouteInput) -> Unit = {},
    ) {
        composeRule.setContent {
            TruckieTheme {
                Box(modifier = Modifier.size(420.dp, 1800.dp)) {
                    RouteSheetBody(
                        route = null,
                        sheetValue = RouteSheetValue.Half,
                        onCreateRoute = onCreateRoute,
                        onAddStop = { _, _, _ -> },
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}
