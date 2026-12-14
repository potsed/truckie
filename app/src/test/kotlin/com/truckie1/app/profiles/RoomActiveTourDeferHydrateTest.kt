package com.truckie1.app.profiles

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Gherkin: features/startup_defer.feature — Room hydrate off Application ctor path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class RoomActiveTourDeferHydrateTest {
    private lateinit var db: VehicleDatabase
    private val today = LocalDate.of(2026, 12, 14)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = VehicleDatabase.inMemory(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun constructionLeavesHydratedFalse() {
        val tour = RoomActiveTour(db.activeTourDao())
        assertFalse(tour.isHydrated)
    }

    @Test
    fun firstReadHydratesAndRestoresPersistedTour() {
        val seed = RoomActiveTour(db.activeTourDao())
        seed.createRoute(
            name = "Deferred",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            start = RouteEndpoint("A", -27.0, 153.0),
            end = RouteEndpoint("B", -27.1, 153.1),
        )
        val routeId = seed.activeRoute()!!.id

        val next = RoomActiveTour(db.activeTourDao())
        assertFalse(next.isHydrated)
        val restored = next.activeRoute()
        assertTrue(next.isHydrated)
        assertEquals(routeId, restored!!.id)
        assertEquals("Deferred", restored.name)
    }

    @Test
    fun listRoutesHydratesLibraryWithoutCtorLoad() {
        val seed = RoomActiveTour(db.activeTourDao())
        seed.createRoute(
            name = "Library",
            dateChoice = RouteDateChoice.TODAY,
            today = today,
            start = RouteEndpoint("A", -27.0, 153.0),
            end = RouteEndpoint("B", -27.1, 153.1),
        )

        val next = RoomActiveTour(db.activeTourDao())
        assertFalse(next.isHydrated)
        assertEquals(1, next.listRoutes().size)
        assertTrue(next.isHydrated)
        assertEquals("Library", next.listRoutes().single().name)
    }
}
