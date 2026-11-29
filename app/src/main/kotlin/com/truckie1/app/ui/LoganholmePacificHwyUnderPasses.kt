package com.truckie1.app.ui

/**
 * Logan River M1 / Red Bridge under-passages (ATNA-129).
 *
 * Hard rule: markers / Valhalla excludes attach to the **under-road**, never the
 * M1 overpass deck or the river-crossing centroids.
 *
 * Daniel’s outer-edge coordinates (Australia/Brisbane 2026-11-29) bound two
 * underpass corridors — outermost bridge edges on each bank. Spans are close
 * enough to treat as **one underpass per bank**; pack markers sit at each
 * corridor midpoint. Clearance **3.6 m**.
 *
 * Media: `media/logan-river-m1-underpasses.png` (project store).
 * Gherkin: features/m1_logan_river_overpass_passage.feature
 */
object LoganholmePacificHwyUnderPasses {
    /** North-bank underpass (Loganholme) — TMR structure 15. */
    const val NORTH_BANK_ID: String = "qld-tmr-15"
    /** South-bank underpass (Beenleigh) — TMR structure 14. */
    const val SOUTH_BANK_ID: String = "qld-tmr-14"

    /** @deprecated Use [NORTH_BANK_ID]. */
    const val M1_NORTH_ID: String = NORTH_BANK_ID
    /** @deprecated Use [SOUTH_BANK_ID]. */
    const val M1_SOUTH_ID: String = SOUTH_BANK_ID
    /** @deprecated Red Bridge is inside the north-bank corridor. */
    const val RED_BRIDGE_ID: String = "qld-logan-red-bridge-pacific-hwy"

    const val CLEARANCE_HEIGHT_M: Double = 3.6
    const val ROAD_UNDER_NORTH: String = "Pacific Highway"
    const val ROAD_UNDER_SOUTH: String = "Beenleigh parklands / service road"
    const val ROAD_OVER: String = "Pacific Motorway (M1) / The Red Bridge"

    // --- Outer edges of the outermost bridges (Daniel) ---

    const val NORTH_WEST_EDGE_LAT: Double = -27.695432
    const val NORTH_WEST_EDGE_LNG: Double = 153.194093
    const val NORTH_EAST_EDGE_LAT: Double = -27.695385
    const val NORTH_EAST_EDGE_LNG: Double = 153.195309

    const val SOUTH_WEST_EDGE_LAT: Double = -27.697968
    const val SOUTH_WEST_EDGE_LNG: Double = 153.195576
    const val SOUTH_EAST_EDGE_LAT: Double = -27.697902
    const val SOUTH_EAST_EDGE_LNG: Double = 153.196433

    // --- One underpass per bank = midpoint of outer edges ---

    const val NORTH_BANK_LAT: Double =
        (NORTH_WEST_EDGE_LAT + NORTH_EAST_EDGE_LAT) / 2.0
    const val NORTH_BANK_LNG: Double =
        (NORTH_WEST_EDGE_LNG + NORTH_EAST_EDGE_LNG) / 2.0

    const val SOUTH_BANK_LAT: Double =
        (SOUTH_WEST_EDGE_LAT + SOUTH_EAST_EDGE_LAT) / 2.0
    const val SOUTH_BANK_LNG: Double =
        (SOUTH_WEST_EDGE_LNG + SOUTH_EAST_EDGE_LNG) / 2.0

    /** Alias used by proximity assertions. */
    const val PACIFIC_HWY_UNDER_LAT: Double = NORTH_BANK_LAT
    const val PACIFIC_HWY_UNDER_LNG: Double = NORTH_BANK_LNG

    val IDS: Set<String> = setOf(NORTH_BANK_ID, SOUTH_BANK_ID)

    fun isUnderPassage(bridge: BridgePoint): Boolean = bridge.id in IDS
}
