package com.truckie1.app.ui

import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.InMemoryVehicleProfileRepository
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import com.truckie1.trips.TripStop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Gherkin: features/stop_crud.feature — demo blocks structural CRUD;
 * Optimise same-id reorder still allowed.
 */
class StopCrudDemoIsolationTest {

    private fun demoSource(): DualModeAppDataSource {
        val flags = LocalFeatureFlags()
        DemoModeCatalog.setEnabled(flags, true)
        StopCrudCatalog.setEnabled(flags, true)
        return DualModeAppDataSource(
            real = RealAppDataSource(vehicles = InMemoryVehicleProfileRepository()),
            demo = DemoAppDataSource.create(today = LocalDate.of(2026, 11, 29)),
            flags = flags,
        )
    }

    @Test
    fun demoBlocksAddEditDeleteButAllowsSameIdReorder() {
        val data = demoSource()
        val before = data.routes.activeRoute()!!.stops
        assertEquals(7, before.size)
        val firstId = before.first().id
        val snapshot = before.map { it.copy() }

        data.routes.addStop(
            RouteStop(
                id = "inject",
                addressLabel = "Should not stick",
                kind = StopKind.PICKUP_LOAD,
            ),
        )
        data.routes.updateStop(
            before.first().copy(addressLabel = "Mutated"),
        )
        data.routes.removeStop(firstId)

        val afterMutations = data.routes.activeRoute()!!.stops
        assertEquals(snapshot.map { it.id }, afterMutations.map { it.id })
        assertEquals(snapshot.map { it.addressLabel }, afterMutations.map { it.addressLabel })

        val reversed = data.trips.stops().asReversed()
        data.trips.replaceStops(reversed)
        assertEquals(reversed.map { it.id }, data.trips.stops().map { it.id })
        assertEquals(7, data.trips.stops().size)
        assertTrue(data.trips.stops().all { stop -> snapshot.any { it.id == stop.id } })
    }
}
