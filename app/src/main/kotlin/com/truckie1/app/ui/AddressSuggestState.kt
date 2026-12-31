package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.truckie1.app.TruckieApp
import com.truckie1.app.routing.AsyncRoutingIoCatalog
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

/**
 * Async Nominatim / autocomplete suggestions for Compose (ATNA-88).
 *
 * Never calls [AddressAutocomplete.suggest] from `remember` — uses
 * [LaunchedEffect] + debounce so live HTTP stays off the composition thread.
 *
 * Gherkin: features/hide_address_suggestions_after_selection.feature
 */
object AddressSuggestState {
    const val FLAG_KEY: String = FlagKeys.HIDE_ADDRESS_SUGGESTIONS_AFTER_SELECTION
    const val DEFAULT_ENABLED: Boolean = true

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    /**
     * Returns suggestions for [query]. Editing a field clears its [selected]
     * address, which resumes lookup when the dismissal flag is enabled.
     */
    @Composable
    fun rememberSuggestions(
        query: String,
        autocomplete: AddressAutocomplete,
        debounceMs: Long = AsyncRoutingIoCatalog.SUGGEST_DEBOUNCE_MS,
        selected: AddressSuggestion? = null,
    ): List<AddressSuggestion> {
        val app = LocalContext.current.applicationContext as? TruckieApp
        val hideAfterSelection = app?.featureFlags?.isEnabled(FLAG_KEY) ?: DEFAULT_ENABLED
        val hidden = hideAfterSelection && (selected != null || query.isBlank())
        var suggestions by remember { mutableStateOf<List<AddressSuggestion>>(emptyList()) }
        LaunchedEffect(query, autocomplete, debounceMs, hidden) {
            val trimmed = query.trim()
            if (hidden || trimmed.isEmpty()) {
                suggestions = emptyList()
                return@LaunchedEffect
            }
            delay(debounceMs)
            val result = autocomplete.suggest(trimmed)
            if (hideAfterSelection) {
                ensureActive()
            }
            suggestions = result
        }
        return if (hidden) emptyList() else suggestions
    }
}
