package com.truckie1.app.ui

import com.truckie1.app.routing.RoutingBridgePackMapper
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.BridgePassageConstraint
import com.truckie1.routing.BridgePassagePolicy
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.ClearanceBuffer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gherkin: features/m1_logan_river_overpass_passage.feature — ATNA-129.
 *
 * Two 3.6 m underpass corridors (Loganholme north / Beenleigh south) at the
 * midpoints of Daniel’s outer-edge coordinates — not on the M1 river decks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class M1LoganRiverOverpassPassageTest {

    private val context get() = RuntimeEnvironment.getApplication()

    /** Former false-positive centroids on the M1 river spans (must not remain). */
    private val oldRiverDeck = listOf(
        LatLngPoint(-27.695782, 153.195055),
        LatLngPoint(-27.697073, 153.195313),
    )

    private fun visibilityFlags(): LocalFeatureFlags = LocalFeatureFlags(
        mapOf(
            FlagKeys.BRIDGE_MARKERS to true,
            FlagKeys.TMR_STRUCTURE_CLEARANCES to true,
            FlagKeys.QUEENSLAND_RAIL_CLEARANCES to true,
            FlagKeys.BCC_ROAD_HEIGHT_RESTRICTIONS to true,
            FlagKeys.W5_8_LOW_ONLY to true,
            FlagKeys.BRIDGE_PASSAGE to true,
            FlagKeys.VEHICLE_HEIGHT_BRIDGE_FILTER to true,
        ),
    )

    private fun underPassages(pack: List<BridgePoint>): List<BridgePoint> =
        pack.filter { LoganholmePacificHwyUnderPasses.isUnderPassage(it) }

    @Test
    fun twoCorridorsAtOuterEdgeMidpointsWith36m() {
        val pack = BridgeMarkersCatalog.loadFromAssets(context)
        val under = underPassages(pack)
        assertEquals(2, under.size)

        val north = under.single { it.id == LoganholmePacificHwyUnderPasses.NORTH_BANK_ID }
        val south = under.single { it.id == LoganholmePacificHwyUnderPasses.SOUTH_BANK_ID }

        assertEquals(3.6, north.clearanceHeightM!!, 0.001)
        assertEquals(3.6, south.clearanceHeightM!!, 0.001)
        assertEquals(BridgePassage.UNDER, north.passage)
        assertEquals(BridgePassage.UNDER, south.passage)

        assertEquals(
            LoganholmePacificHwyUnderPasses.NORTH_BANK_LAT,
            north.latitude,
            1e-6,
        )
        assertEquals(
            LoganholmePacificHwyUnderPasses.NORTH_BANK_LNG,
            north.longitude,
            1e-6,
        )
        assertEquals(
            LoganholmePacificHwyUnderPasses.SOUTH_BANK_LAT,
            south.latitude,
            1e-6,
        )
        assertEquals(
            LoganholmePacificHwyUnderPasses.SOUTH_BANK_LNG,
            south.longitude,
            1e-6,
        )

        // Midpoints must lie between Daniel's outer edges.
        assertTrue(north.longitude > LoganholmePacificHwyUnderPasses.NORTH_WEST_EDGE_LNG)
        assertTrue(north.longitude < LoganholmePacificHwyUnderPasses.NORTH_EAST_EDGE_LNG)
        assertTrue(south.longitude > LoganholmePacificHwyUnderPasses.SOUTH_WEST_EDGE_LNG)
        assertTrue(south.longitude < LoganholmePacificHwyUnderPasses.SOUTH_EAST_EDGE_LNG)

        for (bridge in under) {
            assertTrue(
                oldRiverDeck.none { old ->
                    haversineM(
                        bridge.latitude,
                        bridge.longitude,
                        old.latitude,
                        old.longitude,
                    ) < 40.0
                },
            )
        }
    }

    @Test
    fun tallVehicleSeesCorridorMarkersNotRiverDeck() {
        val pack = BridgeMarkersCatalog.loadFromAssets(context)
        val visible = BridgeVisibilityPipeline.filter(
            BridgeVisibilityPipeline.Input(
                bridges = pack,
                flags = visibilityFlags(),
                vehicleHeightM = 3.5,
                bufferM = ClearanceBuffer.DEFAULT_M,
            ),
        )
        assertEquals(2, visible.count { LoganholmePacificHwyUnderPasses.isUnderPassage(it) })
        assertTrue(
            visible.none { bridge ->
                (bridge.id == "qld-tmr-14" || bridge.id == "qld-tmr-15") &&
                    oldRiverDeck.any { old ->
                        haversineM(
                            bridge.latitude,
                            bridge.longitude,
                            old.latitude,
                            old.longitude,
                        ) < 40.0
                    }
            },
        )
    }

    @Test
    fun m1DeckNotBlockedUnderpassCorridorsAre() {
        val pack = BridgeMarkersCatalog.loadFromAssets(context)
        val routing = RoutingBridgePackMapper.bridgesForComposer(
            packBridges = underPassages(pack),
            bridgePassageEnabled = true,
        )
        val m1Deck = listOf(
            LatLngPoint(-27.695158, 153.194761),
            LatLngPoint(-27.696533, 153.195368),
            LatLngPoint(-27.698193, 153.196101),
        )
        assertFalse(
            "M1 overpass deck must remain traversable",
            BridgePassageConstraint.pathConflictsWithUnderBridges(
                points = m1Deck,
                bridges = routing,
                vehicleHeightM = 3.5,
                bufferM = ClearanceBuffer.DEFAULT_M,
            ),
        )
        val underPaths = listOf(
            LatLngPoint(
                LoganholmePacificHwyUnderPasses.NORTH_BANK_LAT,
                LoganholmePacificHwyUnderPasses.NORTH_BANK_LNG,
            ),
            LatLngPoint(
                LoganholmePacificHwyUnderPasses.SOUTH_BANK_LAT,
                LoganholmePacificHwyUnderPasses.SOUTH_BANK_LNG,
            ),
        )
        assertTrue(
            BridgePassageConstraint.pathConflictsWithUnderBridges(
                points = underPaths,
                bridges = routing,
                vehicleHeightM = 3.5,
                bufferM = ClearanceBuffer.DEFAULT_M,
            ),
        )
        val uncleared = BridgePassagePolicy.unclearedUnderBridges(
            bridges = routing,
            vehicleHeightM = 3.5,
            bufferM = ClearanceBuffer.DEFAULT_M,
        )
        assertEquals(2, uncleared.size)
    }

    @Test
    fun realUnderBridgesElsewhereStillRestrict() {
        val pack = BridgeMarkersCatalog.loadFromAssets(context)
        val qr = pack.first { it.id.startsWith("qld-qr-") && it.passage == BridgePassage.UNDER }
        assertTrue(BridgePassageFilter.restrictsUnderPassage(qr))
        val underpass = pack.first {
            it.id.startsWith("qld-tmr-") &&
                it.name.contains("Underpass", ignoreCase = true) &&
                it.passage == BridgePassage.UNDER &&
                !LoganholmePacificHwyUnderPasses.isUnderPassage(it)
        }
        assertTrue(BridgePassageFilter.restrictsUnderPassage(underpass))
    }

    private fun haversineM(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
