package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/nearest_address_pack_only.feature
 *
 * Border buffer = [NearestAddressPackCatalog.BORDER_BUFFER_KM] (250 km) so a
 * typical 250–500 km/day driver near a border gets both neighbouring packs.
 */
class NearestAddressPackSelectorTest {

    private val flagsOn = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to true,
        ),
    )

    private val flagsOff = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to false,
        ),
    )

    @Test
    fun interiorRockhamptonSelectsQldOnly() {
        // Rockhampton is well inside QLD (>250 km from NSW coverage).
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-23.3781, 150.5136),
            flags = flagsOn,
        )
        assertEquals(listOf("QLD"), selected)
    }

    @Test
    fun qldNswBorderSelectsBoth() {
        // Coolangatta / Tweed Heads — on the QLD/NSW border.
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-28.1694, 153.5350),
            flags = flagsOn,
        )
        assertEquals(setOf("QLD", "NSW"), selected.toSet())
        assertEquals(2, selected.size)
    }

    @Test
    fun vicSaBorderSelectsBoth() {
        // Near Serviceton / Bordertown corridor on the VIC/SA border.
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-36.3750, 140.9700),
            flags = flagsOn,
        )
        assertEquals(setOf("VIC", "SA"), selected.toSet())
        assertEquals(2, selected.size)
    }

    @Test
    fun nswActBorderSelectsBoth() {
        // Canberra CBD — ACT covered; NSW surrounds within 250 km.
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-35.2809, 149.1300),
            flags = flagsOn,
        )
        assertEquals(setOf("ACT", "NSW"), selected.toSet())
        assertEquals(2, selected.size)
    }

    @Test
    fun offshoreUsesNearestPackOnly() {
        // Tasman Sea east of Sydney — outside AU boxes; nearest is NSW.
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-33.87, 155.50),
            flags = flagsOn,
        )
        assertEquals(listOf("NSW"), selected)
    }

    @Test
    fun nullLocationFallsBackToBrisbaneDefaultQldAndNsw() {
        // Brisbane default is within 250 km of NSW — both packs selected.
        val selected = NearestAddressPackSelector.selectStates(
            location = null,
            flags = flagsOn,
        )
        assertEquals(setOf("QLD", "NSW"), selected.toSet())
        assertEquals(
            NearestAddressPackCatalog.DEFAULT_LOCATION,
            NearestAddressPackSelector.resolveLocation(null),
        )
    }

    @Test
    fun flagOffSelectsAllAuStates() {
        val selected = NearestAddressPackSelector.selectStates(
            location = GeoPoint(-27.4698, 153.0251),
            flags = flagsOff,
        )
        assertEquals(OwnedAddressPack.AU_STATES, selected)
    }

    @Test
    fun selectSpecsMatchesStatesAndBadgeTotals() {
        val specs = NearestAddressPackSelector.selectSpecs(
            location = GeoPoint(-28.1694, 153.5350),
            flags = flagsOn,
        )
        assertEquals(setOf("QLD", "NSW"), specs.map { it.state }.toSet())
        assertEquals(2, specs.size)
        val bytes = OwnedAddressPack.aggregateCompressedBytes(specs)
        assertTrue(bytes != null && bytes > 0L)
        assertEquals(
            OwnedAddressPack.expectedCompressedBytesFor("QLD")!! +
                OwnedAddressPack.expectedCompressedBytesFor("NSW")!!,
            bytes,
        )
    }

    @Test
    fun missingInstalledStateIsDetectedForPrompt() {
        val missing = NearestAddressPackSelector.missingStatesForAddresses(
            addressStates = listOf("WA", "qld", "WA"),
            installedStates = setOf("QLD"),
            flags = flagsOn,
        )
        assertEquals(listOf("WA"), missing)
    }

    @Test
    fun missingStatePromptSkippedWhenFlagOff() {
        val missing = NearestAddressPackSelector.missingStatesForAddresses(
            addressStates = listOf("WA"),
            installedStates = setOf("QLD"),
            flags = flagsOff,
        )
        assertTrue(missing.isEmpty())
    }
}
