package com.truckie1.app.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/generic_vehicle_information.feature */
class GenericVehicleFluidTest {
    private fun entry(
        id: String,
        make: String,
        model: String,
        variants: List<String> = emptyList(),
        fuel: String = "50",
    ) = ManufacturerFluidEntry(
        id = id,
        make = make,
        model = model,
        variant = id,
        years = setOf(2024),
        source = FluidSource("Manual", "https://example.com/manual", "1", "2024"),
        fluids = mapOf("fuelCapacityL" to fuel),
        matching = FluidMatching(aliases = listOf(model), variantAliases = variants),
    )

    private val dataset = ManufacturerFluidDataset(
        listOf(
            entry("base", "Maker A", "Van"),
            entry("variant", "Maker A", "Van", listOf("Long"), "70"),
            entry("other", "Maker B", "Cargo", listOf("Crew"), "90"),
        ),
    )

    private fun ids(
        make: String,
        model: String,
        generic: Boolean = true,
        year: String = "2024",
    ) = dataset.candidates(FluidLookupQuery(make, model, year, matchModelDetails = generic)).map { it.id }

    @Test
    fun matchesModelDetailsAcrossManufacturers() {
        assertEquals(listOf("variant"), ids("Maker A", "Van MY24 Long"))
        assertEquals(listOf("variant"), ids("Maker A", "MY24 Van Long"))
        assertEquals(listOf("variant"), ids("Maker A", "Maker A MY 2024.5 Van Long"))
        assertEquals(listOf("other"), ids("Maker B", "MY24 Cargo Crew"))
        assertEquals(listOf("base", "variant"), ids("Maker A", "Van MY24"))
    }

    @Test
    fun keepsManufacturerYearAndWholeWordBoundaries() {
        assertTrue(ids("Maker B", "Van MY24 Long").isEmpty())
        assertTrue(ids("Maker A", "Van MY24 Long", year = "2020").isEmpty())
        assertTrue(ids("Maker A", "MY24 Vanguard").isEmpty())
        assertEquals(listOf("base", "variant"), ids("Maker A", "Van MY24 Longer"))
    }

    @Test
    fun disabledFlagKeepsPreviousMatching() {
        assertEquals(listOf("base", "variant"), ids("Maker A", "Van MY24 Long", generic = false))
        assertTrue(ids("Maker A", "MY24 Van Long", generic = false).isEmpty())
        assertEquals(listOf("variant"), ids("Maker A", "Van Long", generic = false))
    }
}
