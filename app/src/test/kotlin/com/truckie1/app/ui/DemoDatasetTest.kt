package com.truckie1.app.ui

import com.truckie1.trips.StopKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/demo_mode.feature — demo depot, stops, vehicle (ATNA-56 / ATNA-128).
 */
class DemoDatasetTest {

    @Test
    fun depotIsDhlBoroniaRoadNearAirport() {
        val depot = DemoDataset.depot
        assertTrue(depot.addressLabel.contains("DHL", ignoreCase = true))
        assertTrue(depot.addressLabel.contains("Boronia", ignoreCase = true))
        assertTrue(
            depot.addressLabel.contains("Brisbane Airport", ignoreCase = true) ||
                depot.addressLabel.contains("Airport", ignoreCase = true),
        )
        assertEquals(-27.419949, depot.latitude, 0.001)
        assertEquals(153.099544, depot.longitude, 0.001)
    }

    @Test
    fun sevenDanielStopsWithTwoPickupsAndTimeWindows() {
        // Daniel dogfood list — Stapylton (not Staypleton/Stapleton), Christensen,
        // Cat deliver-by-2pm, Brandl pickup-before-4pm, Tingal Wynnum.
        val stops = DemoDataset.stops
        assertEquals(DemoDataset.STOP_COUNT, stops.size)
        assertEquals(7, stops.size)
        assertEquals(2, stops.count { it.kind == StopKind.PICKUP_LOAD })
        assertEquals(5, stops.count { it.kind == StopKind.DROP_OFF_UNLOAD })
        assertEquals(1, stops.count { it.areaKind == DemoStopAreaKind.RESIDENTIAL })
        assertEquals(6, stops.count { it.areaKind == DemoStopAreaKind.INDUSTRIAL })

        assertTrue(stops.any { it.suburb.equals("Stapylton", ignoreCase = true) })
        assertTrue(stops.any { it.suburb.equals("Yatala", ignoreCase = true) })
        assertTrue(stops.any { it.suburb.equals("Luscombe", ignoreCase = true) })
        assertTrue(stops.any { it.suburb.contains("Eight Mile", ignoreCase = true) })
        assertTrue(stops.any { it.suburb.equals("Wynnum", ignoreCase = true) })
        assertFalse(stops.any { it.suburb.contains("Staypleton", ignoreCase = true) })
        assertFalse(stops.any { it.addressLabel.contains("Christenson", ignoreCase = true) })

        val cat = stops.first { it.id.contains("elderslie") }
        assertTrue(cat.addressLabel.contains("79 Elderslie", ignoreCase = true))
        assertTrue(cat.addressLabel.contains("2:00 pm") || cat.addressLabel.contains("2pm", ignoreCase = true))
        assertEquals("Cat · deliver by 2:00 pm", cat.timeWindowNote)

        val brandl = stops.first { it.id.contains("brandl") }
        assertEquals(StopKind.PICKUP_LOAD, brandl.kind)
        assertTrue(brandl.addressLabel.contains("61 Brandl", ignoreCase = true))
        assertTrue(brandl.addressLabel.contains("4:00 pm") || brandl.addressLabel.contains("4pm", ignoreCase = true))
        assertEquals("Pickup before 4:00 pm", brandl.timeWindowNote)

        val tingal = stops.first { it.id.contains("tingal") }
        assertTrue(tingal.addressLabel.contains("174 Tingal", ignoreCase = true))
        assertTrue(tingal.nearLowBridge)
        assertEquals(DemoStopAreaKind.RESIDENTIAL, tingal.areaKind)

        assertTrue(stops.any { it.addressLabel.contains("U2 21-23 Tonka", ignoreCase = true) })
        assertTrue(stops.any { it.addressLabel.contains("13 Christensen", ignoreCase = true) })
        assertTrue(stops.any { it.addressLabel.contains("119 Christensen", ignoreCase = true) })
        assertTrue(stops.any { it.addressLabel.contains("28 Quarry", ignoreCase = true) })
    }

    @Test
    fun atLeastOneStopIsNearVerifiedLowBridge() {
        val near = DemoDataset.stopsNearLowBridge()
        assertTrue(near.isNotEmpty())
        near.forEach { stop ->
            assertTrue(stop.nearLowBridge)
            assertTrue(
                DemoDataset.distanceToNearLowBridgeM(stop) <= DemoDataset.NEAR_LOW_BRIDGE_MAX_M,
            )
        }
        // 1.9 m Colina St underbridge conflicts with 3.5 m demo vehicle (+ buffer).
        assertEquals(1.9, DemoDataset.NEAR_LOW_BRIDGE_CLEARANCE_M, 0.001)
        assertTrue(DemoDataset.NEAR_LOW_BRIDGE_CLEARANCE_M < DemoDataset.vehicle.heightM)
        assertTrue(near.any { it.addressLabel.contains("Tingal", ignoreCase = true) })
        assertTrue(near.any { it.areaKind == DemoStopAreaKind.RESIDENTIAL })
    }

    @Test
    fun demoVehicleIsThreePointFiveMetresHigh() {
        val vehicle = DemoDataset.vehicle
        assertEquals(3.5, vehicle.heightM, 0.001)
        assertTrue(DemoDataset.isDemoVehicleRego(vehicle.rego))
        assertFalse(DemoDataset.isDemoVehicleRego("ABC123"))
        assertFalse(vehicle.nickname.contains("demo", ignoreCase = true))
        assertFalse(vehicle.rego.contains("demo", ignoreCase = true))
    }

    @Test
    fun buildRouteUsesDepotAsStartAndEndWithSevenStops() {
        val route = DemoDataset.buildRoute()
        assertEquals(DemoDataset.depot, route.start)
        assertEquals(DemoDataset.depot, route.end)
        assertTrue(route.isRoundTrip)
        assertEquals(7, route.stops.size)
        assertEquals(2, route.stops.count { it.kind == StopKind.PICKUP_LOAD })
        assertEquals(5, route.stops.count { it.kind == StopKind.DROP_OFF_UNLOAD })
    }

    @Test
    fun seedKeepsAirportDepotThenSouthernCluster() {
        // First stop is Stapylton industrial (not EMP mid-city as #1).
        val first = DemoDataset.stops.first()
        assertTrue(first.suburb.equals("Stapylton", ignoreCase = true))
        val empIndex = DemoDataset.stops.indexOfFirst {
            it.suburb.contains("Eight Mile", ignoreCase = true)
        }
        assertTrue(empIndex > 0)
    }

    @Test
    fun tripStopsIncludeCargoCoordsAndTimeWindowsForReadOnlyDogfood() {
        val trips = DemoDataset.buildTripStops()
        assertEquals(7, trips.size)
        assertTrue(trips.all { it.latitude != null && it.longitude != null })
        assertTrue(trips.count { it.cargo.any { c -> c.action.name == "PICK_UP" } } >= 2)
        assertTrue(trips.count { it.cargo.any { c -> c.action.name == "DROP_OFF" } } >= 2)
        assertEquals(2, DemoDataset.stopsWithTimeWindows().size)
        assertTrue(DemoDataset.supportsReadOnlyDogfood())
    }
}
