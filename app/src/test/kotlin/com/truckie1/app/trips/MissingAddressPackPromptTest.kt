package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/nearest_address_pack_only.feature — missing pack prompt.
 */
class MissingAddressPackPromptTest {

    private val flagsOn = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to true,
        ),
    )

    @Test
    fun coveringStateForPerthIsWa() {
        assertEquals(
            "WA",
            MissingAddressPackPrompt.coveringStateFor(-31.9523, 115.8613),
        )
    }

    @Test
    fun missingStateWhenWaSuggestionAndOnlyQldInstalled() {
        val suggestion = AddressSuggestion(
            label = "1 St Georges Terrace Perth WA 6000",
            placeId = "GAWA1",
            latitude = -31.9550,
            longitude = 115.8580,
            precision = AddressPrecision.HOUSE,
            source = "gnaf",
        )
        val missing = MissingAddressPackPrompt.missingStateForSuggestion(
            suggestion = suggestion,
            installedStates = setOf("QLD"),
            flags = flagsOn,
        )
        assertEquals("WA", missing)
        assertTrue(
            MissingAddressPackPrompt.messageFor("WA")
                .contains("WA"),
        )
    }

    @Test
    fun noPromptWhenPackAlreadyInstalled() {
        val suggestion = AddressSuggestion(
            label = "10 Queen Street Brisbane City QLD 4000",
            placeId = "GAQLD1",
            latitude = -27.4700,
            longitude = 153.0230,
            precision = AddressPrecision.HOUSE,
            source = "gnaf",
        )
        assertNull(
            MissingAddressPackPrompt.missingStateForSuggestion(
                suggestion = suggestion,
                installedStates = setOf("QLD"),
                flags = flagsOn,
            ),
        )
    }

    @Test
    fun noPromptWhenFlagOff() {
        val flagsOff = LocalFeatureFlags(
            mapOf(
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.NEAREST_ADDRESS_PACK_ONLY to false,
            ),
        )
        val suggestion = AddressSuggestion(
            label = "1 St Georges Terrace Perth WA 6000",
            latitude = -31.9550,
            longitude = 115.8580,
        )
        assertNull(
            MissingAddressPackPrompt.missingStateForSuggestion(
                suggestion = suggestion,
                installedStates = setOf("QLD"),
                flags = flagsOff,
            ),
        )
    }
}
