package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — nearest-first G-NAF state import order.
 */
class AddressPackImportOrderTest {

    @Test
    fun defaultOrderIsCatalogWhenNoHint() {
        assertEquals(
            OwnedAddressPack.AU_STATES,
            AddressPackImportOrder.orderStates(),
        )
    }

    @Test
    fun perthLocationImportsWaFirst() {
        // Perth WA
        val ordered = AddressPackImportOrder.orderStates(
            location = GeoPoint(-31.95, 115.86),
        )
        assertEquals("WA", ordered.first())
        assertEquals(OwnedAddressPack.AU_STATES.size, ordered.size)
        assertEquals(OwnedAddressPack.AU_STATES.toSet(), ordered.toSet())
    }

    @Test
    fun melbourneLocationImportsVicFirst() {
        val ordered = AddressPackImportOrder.orderStates(
            location = GeoPoint(-37.81, 144.96),
        )
        assertEquals("VIC", ordered.first())
    }

    @Test
    fun brisbaneLocationImportsQldFirst() {
        val ordered = AddressPackImportOrder.orderStates(
            location = GeoPoint(-27.47, 153.03),
        )
        assertEquals("QLD", ordered.first())
    }

    @Test
    fun registrationStateUsedWhenNoLocation() {
        val ordered = AddressPackImportOrder.orderStates(
            location = null,
            registrationState = "wa",
        )
        assertEquals("WA", ordered.first())
        // Remaining ordered by distance from Perth (WA capital).
        assertTrue(ordered.indexOf("SA") < ordered.indexOf("TAS"))
    }

    @Test
    fun locationOverridesRegistrationState() {
        val ordered = AddressPackImportOrder.orderStates(
            location = GeoPoint(-37.81, 144.96), // Melbourne
            registrationState = "WA",
        )
        assertEquals("VIC", ordered.first())
    }

    @Test
    fun orderSpecsFollowsStateOrder() {
        val specs = OwnedAddressPack.statePackSpecs()
        val ordered = AddressPackImportOrder.orderSpecs(
            specs = specs,
            location = GeoPoint(-31.95, 115.86),
        )
        assertEquals("WA", ordered.first().state)
        assertEquals(specs.size, ordered.size)
    }
}
