package com.truckie1.app.trips

import kotlin.math.cos
import kotlin.math.floor

/**
 * Fixed lat/lon grid of about [TiledAddressPackCatalog.TILE_KM] kilometres.
 *
 * Longitude step uses mid-Australia latitude so east-west cells stay near 50 km.
 * Origin covers the AU mainland and Tasmania. Publisher uses the same constants.
 */
object AddressTileGrid {
    const val ORIGIN_LAT: Double = -44.0
    const val ORIGIN_LON: Double = 112.0
    const val KM_PER_DEG_LAT: Double = 111.32
    const val MID_LAT_DEG: Double = 27.0

    val latStepDeg: Double = TiledAddressPackCatalog.TILE_KM / KM_PER_DEG_LAT

    val lonStepDeg: Double =
        TiledAddressPackCatalog.TILE_KM /
            (KM_PER_DEG_LAT * cos(Math.toRadians(MID_LAT_DEG)))

    fun tileIdFor(lat: Double, lon: Double): String {
        val latIndex = index(lat, ORIGIN_LAT, latStepDeg)
        val lonIndex = index(lon, ORIGIN_LON, lonStepDeg)
        return "g50_${latIndex}_$lonIndex"
    }

    fun bboxFor(tileId: String): AddressTileBBox? {
        val parts = parseId(tileId) ?: return null
        val minLat = ORIGIN_LAT + parts.first * latStepDeg
        val minLon = ORIGIN_LON + parts.second * lonStepDeg
        return AddressTileBBox(
            minLat = minLat,
            minLon = minLon,
            maxLat = minLat + latStepDeg,
            maxLon = minLon + lonStepDeg,
        )
    }

    fun parseId(tileId: String): Pair<Int, Int>? {
        val trimmed = tileId.trim()
        if (!trimmed.startsWith("g50_")) return null
        val bits = trimmed.removePrefix("g50_").split('_')
        if (bits.size != 2) return null
        val latIndex = bits[0].toIntOrNull() ?: return null
        val lonIndex = bits[1].toIntOrNull() ?: return null
        return latIndex to lonIndex
    }

    private fun index(value: Double, origin: Double, step: Double): Int = floor((value - origin) / step).toInt()
}

data class AddressTileBBox(
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double,
)
