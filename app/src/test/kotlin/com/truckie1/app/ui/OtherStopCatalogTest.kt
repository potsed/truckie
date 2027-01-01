package com.truckie1.app.ui

import com.truckie1.trips.StopKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/stop_first_pullup.feature — Other options. */
class OtherStopCatalogTest {
    @Test
    fun otherOptionsAreExactlyTheNamedList() {
        assertEquals(
            listOf(
                StopKind.REFUEL,
                StopKind.BREAK,
                StopKind.VEHICLE_MAINTENANCE,
            ),
            OtherStopCatalog.options.map { it.kind },
        )
        assertEquals(3, OtherStopCatalog.options.size)
        assertFalse(OtherStopCatalog.options.any { it.kind.name == "REST_OR_SLEEP" })
        assertFalse(OtherStopCatalog.options.any { it.kind.name == "VEHICLE_WASH" })
        assertFalse(OtherStopCatalog.options.any { it.kind.name == "SERVICE_OR_REPAIR" })
    }

    @Test
    fun savedFuelStopIsShownAsRefuel() {
        assertTrue(OtherStopCatalog.isOther(StopKind.FUEL))
        assertEquals(RLabel.refuel, OtherStopCatalog.labelRes(StopKind.FUEL))
        assertFalse(OtherStopCatalog.isOther(StopKind.PICKUP_LOAD))
        assertTrue(OtherStopCatalog.isOther(StopKind.VEHICLE_MAINTENANCE))
        assertEquals(
            com.truckie1.app.R.string.stop_kind_vehicle_maintenance,
            OtherStopCatalog.labelRes(StopKind.VEHICLE_MAINTENANCE),
        )
    }

    private object RLabel {
        val refuel = com.truckie1.app.R.string.stop_kind_refuel
    }
}
