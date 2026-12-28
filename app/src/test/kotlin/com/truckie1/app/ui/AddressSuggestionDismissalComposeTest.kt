package com.truckie1.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.trips.Route
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.StopKind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Gherkin: features/hide_address_suggestions_after_selection.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressSuggestionDismissalComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val first = AddressSuggestion("1 Queen Street, Brisbane", "1", -27.47, 153.02)
    private val second = AddressSuggestion("3 Queen Street, Brisbane", "2", -27.48, 153.03)
    private val queries = mutableListOf<String>()
    private var lookup: suspend (String) -> List<AddressSuggestion> = { listOf(first, second) }
    private val autocomplete = AddressAutocomplete { query ->
        queries += query
        lookup(query)
    }
    private val route = Route(
        id = "r1",
        name = "Sunday",
        dateEpochDay = 20_000,
        status = RouteStatus.ACTIVE,
        stops = emptyList(),
    )
    private var created: CreateRouteInput? = null
    private var added: AddressSuggestion? = null
    private var form by mutableStateOf(EditStopFormState())

    private fun setFlag(enabled: Boolean) {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        app.featureFlags.setEnabled(FLAG, enabled)
    }

    private fun showRoute(activeRoute: Route? = null) {
        composeRule.setContent {
            TruckieTheme {
                Box(modifier = Modifier.size(420.dp, 2200.dp)) {
                    RouteSheetBody(
                        route = activeRoute,
                        sheetValue = RouteSheetValue.Half,
                        onCreateRoute = { created = it },
                        onAddStop = { _, _, suggestion -> added = suggestion },
                        autocomplete = autocomplete,
                        requireVerifiedAddress = true,
                        requireStartEnd = true,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }

    private fun showEditor(creating: Boolean = false, passFlags: Boolean = false) {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        composeRule.setContent {
            TruckieTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    EditStopScreen(
                        state = form,
                        onChange = { form = it },
                        onSave = {},
                        autocomplete = autocomplete,
                        requireVerifiedAddress = true,
                        creating = creating,
                        featureFlags = if (passFlags) app.featureFlags else null,
                    )
                }
            }
        }
    }

    private fun settle() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1000)
        composeRule.waitForIdle()
    }

    private fun edit(field: String, text: String) {
        composeRule.onNodeWithTag(field).performScrollTo().performTextReplacement(text)
        settle()
    }

    private fun assertSuggestions(tag: String, count: Int) {
        composeRule.onAllNodesWithTag(tag).assertCountEquals(count)
    }

    private fun select(tag: String, index: Int = 0) {
        composeRule.onAllNodesWithTag(tag)[index].performScrollTo().performClick()
        settle()
    }

    private fun verifyEndpoint(field: String, suggestions: String) {
        showRoute()
        edit(field, "Queen")
        assertSuggestions(suggestions, 2)
        select(suggestions)
        assertSuggestions(suggestions, 0)
        composeRule.onNodeWithTag(field).assertTextContains(first.label)
        composeRule.onNodeWithTag("${field}_selected").assertTextContains(first.label)

        edit(field, "3 Queen")
        assertSuggestions(suggestions, 2)
        composeRule.onNodeWithTag("${field}_selected").assertDoesNotExist()
        composeRule.onNodeWithTag("confirm_route_button").assertIsNotEnabled()

        select(suggestions, 1)
        assertSuggestions(suggestions, 0)
        composeRule.onNodeWithTag(field).assertTextContains(second.label)
    }

    @Test
    fun startFieldHidesSuggestionsAndShowsThemAfterEditing() {
        verifyEndpoint("route_start_field", "route_start_suggestion")
        edit("route_end_field", "Queen")
        assertSuggestions("route_start_suggestion", 0)
        select("route_end_suggestion")
        composeRule.onNodeWithTag("confirm_route_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals(second, created?.start)
        assertEquals(first, created?.end)
    }

    @Test
    fun endFieldHidesSuggestionsAndShowsThemAfterEditing() {
        verifyEndpoint("route_end_field", "route_end_suggestion")
        edit("route_start_field", "Queen")
        assertSuggestions("route_end_suggestion", 0)
        select("route_start_suggestion")
        composeRule.onNodeWithTag("confirm_route_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals(first, created?.start)
        assertEquals(second, created?.end)
    }

    @Test
    fun selectingExactTypedAddressHidesSuggestions() {
        showRoute()
        edit("route_start_field", first.label)
        select("route_start_suggestion")
        assertSuggestions("route_start_suggestion", 0)
        composeRule.onNodeWithTag("route_start_field").assertTextContains(first.label)

        composeRule.onNodeWithTag("route_start_field").performTextClearance()
        settle()
        assertSuggestions("route_start_suggestion", 0)
        edit("route_start_field", "Queen")
        assertSuggestions("route_start_suggestion", 2)
    }

    @Test
    fun roundTripKeepsCopiedAddressHidden() {
        showRoute()
        edit("route_end_field", "Queen")
        edit("route_start_field", "Queen")
        select("route_start_suggestion")
        composeRule.onNodeWithTag("route_round_trip_checkbox").performScrollTo().performClick()
        settle()
        composeRule.onNodeWithTag("route_round_trip_checkbox").performScrollTo().performClick()
        settle()
        assertSuggestions("route_end_suggestion", 0)
        composeRule.onNodeWithTag("route_end_field").assertTextContains(first.label)
        edit("route_end_field", "Queen")
        assertSuggestions("route_end_suggestion", 2)
    }

    private fun verifyEditor(creating: Boolean) {
        showEditor(creating = creating, passFlags = creating)
        edit("edit_stop_address", "Queen")
        assertSuggestions("edit_address_suggestion", 2)
        select("edit_address_suggestion")
        assertSuggestions("edit_address_suggestion", 0)
        assertEquals(first, form.selectedSuggestion)
        composeRule.onNodeWithTag("edit_stop_address").assertTextContains(first.label)
        composeRule.onNodeWithTag("edit_stop_save").assertIsEnabled()
        composeRule.onNodeWithTag("edit_verified_address_hint").assertDoesNotExist()

        composeRule.onNodeWithTag("edit_kind_drop_off_unload").performClick()
        settle()
        assertEquals(StopKind.DROP_OFF_UNLOAD, form.kind)
        assertEquals(first, form.selectedSuggestion)
        assertSuggestions("edit_address_suggestion", 0)

        edit("edit_stop_address", "3 Queen")
        assertSuggestions("edit_address_suggestion", 2)
        assertNull(form.selectedSuggestion)
        composeRule.onNodeWithTag("edit_stop_save").assertIsNotEnabled()
        select("edit_address_suggestion", 1)
        assertSuggestions("edit_address_suggestion", 0)
        assertEquals(second, form.selectedSuggestion)
    }

    @Test
    fun addStopEditorHidesSuggestionsAndShowsThemAfterEditing() = verifyEditor(creating = true)

    @Test
    fun editStopEditorHidesSuggestionsAndShowsThemAfterEditing() = verifyEditor(creating = false)

    @Test
    fun existingVerifiedStopStartsWithHiddenSuggestions() {
        form = EditStopFormState(address = first.label, selectedSuggestion = first)
        showEditor(passFlags = true)
        settle()
        assertSuggestions("edit_address_suggestion", 0)
        assertTrue(queries.isEmpty())
        composeRule.onNodeWithTag("edit_stop_save").assertIsEnabled()
        edit("edit_stop_address", "Queen")
        assertSuggestions("edit_address_suggestion", 2)
    }

    @Test
    fun homeAddStopHidesSuggestionsAndRetainsAddedAddress() {
        showRoute(route)
        edit("add_find_stops_field", "Queen")
        assertSuggestions("address_suggestion", 2)
        select("address_suggestion")
        assertEquals(first, added)
        assertSuggestions("address_suggestion", 0)
        edit("add_find_stops_field", "3 Queen")
        assertSuggestions("address_suggestion", 2)
        select("address_suggestion", 1)
        assertEquals(second, added)
        assertSuggestions("address_suggestion", 0)
    }

    @Test
    fun lateLookupCannotRestoreSuggestions() {
        val gate = CompletableDeferred<Unit>()
        lookup = { query ->
            if (query == "Queen S") {
                withContext(NonCancellable) { gate.await() }
            }
            listOf(first, second)
        }
        showRoute()
        try {
            edit("route_start_field", "Queen")
            edit("route_start_field", "Queen S")
            assertTrue(queries.contains("Queen S"))
            select("route_start_suggestion")
            assertSuggestions("route_start_suggestion", 0)
            gate.complete(Unit)
            settle()
            assertSuggestions("route_start_suggestion", 0)
            composeRule.onNodeWithTag("route_start_field").assertTextContains(first.label)
            edit("route_start_field", "Queen")
            assertSuggestions("route_start_suggestion", 2)
        } finally {
            gate.complete(Unit)
        }
    }

    @Test
    fun disabledFlagKeepsEndpointSuggestionsVisible() {
        setFlag(false)
        showRoute()
        edit("route_start_field", "Queen")
        select("route_start_suggestion")
        assertSuggestions("route_start_suggestion", 2)
        composeRule.onNodeWithTag("route_start_field_selected").assertTextContains(first.label)
    }

    @Test
    fun disabledFlagKeepsEditorSuggestionsVisible() {
        setFlag(false)
        showEditor(passFlags = true)
        edit("edit_stop_address", "Queen")
        select("edit_address_suggestion")
        assertSuggestions("edit_address_suggestion", 2)
        assertEquals(first, form.selectedSuggestion)
    }

    @Test
    fun dismissalIsEnabledByDefault() {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        assertTrue(app.featureFlags.isEnabled(FLAG))
    }

    private companion object {
        const val FLAG = "ff_hide_address_suggestions_after_selection"
    }
}
