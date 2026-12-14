package com.truckie1.app.trips

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/startup_defer.feature — pack/index load waits for focus.
 */
class DeferredAddressAutocompleteTest {

    @Test
    fun constructionDoesNotInvokeLoader() {
        var loads = 0
        val deferred = DeferredAddressAutocomplete {
            loads++
            NoOpAddressAutocomplete
        }
        assertFalse(deferred.isLoaded)
        assertEquals(0, loads)
    }

    @Test
    fun warmOnAddressFocusLoadsOnce() {
        var loads = 0
        val deferred = DeferredAddressAutocomplete {
            loads++
            NoOpAddressAutocomplete
        }
        deferred.warmOnAddressFocus()
        deferred.warmOnAddressFocus()
        assertTrue(deferred.isLoaded)
        assertEquals(1, loads)
    }

    @Test
    fun firstSuggestLoadsThenDelegates() = runBlocking {
        var loads = 0
        val inner = AddressAutocomplete { query ->
            listOf(
                AddressSuggestion(
                    label = query,
                    latitude = -27.0,
                    longitude = 153.0,
                ),
            )
        }
        val deferred = DeferredAddressAutocomplete {
            loads++
            inner
        }
        val result = deferred.suggest("Brisbane")
        assertEquals(1, loads)
        assertEquals("Brisbane", result.single().label)
        deferred.suggest("Again")
        assertEquals(1, loads)
    }
}
