package com.truckie1.app.trips

import org.json.JSONObject

data class AddressTileSpec(
    val tileId: String,
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double,
    val version: String,
    val url: String,
    val bytes: Long?,
    val sha256: String,
    val recordCount: Int,
)

data class AddressTileCatalog(
    val version: String,
    val tileScheme: String,
    val tileKm: Double,
    val licence: String,
    val gnafRelease: String,
    val tiles: List<AddressTileSpec>,
) {
    fun tile(tileId: String): AddressTileSpec? = tiles.firstOrNull { it.tileId == tileId.trim() }
}

object AddressTileCatalogJson {
    fun parse(text: String): AddressTileCatalog {
        val root = JSONObject(text)
        val tilesJson = root.getJSONArray("tiles")
        val tiles = ArrayList<AddressTileSpec>(tilesJson.length())
        for (i in 0 until tilesJson.length()) {
            val row = tilesJson.getJSONObject(i)
            tiles += AddressTileSpec(
                tileId = row.getString("tileId"),
                minLat = row.getDouble("minLat"),
                minLon = row.getDouble("minLon"),
                maxLat = row.getDouble("maxLat"),
                maxLon = row.getDouble("maxLon"),
                version = row.optString("version").ifBlank { root.optString("version") },
                url = row.getString("url"),
                bytes = if (row.has("bytes") && !row.isNull("bytes")) row.getLong("bytes") else null,
                sha256 = row.optString("sha256"),
                recordCount = row.optInt("recordCount"),
            )
        }
        return AddressTileCatalog(
            version = root.getString("version"),
            tileScheme = root.optString("tileScheme", TiledAddressPackCatalog.TILE_SCHEME),
            tileKm = root.optDouble("tileKm", TiledAddressPackCatalog.TILE_KM),
            licence = root.optString("licence"),
            gnafRelease = root.optString("gnafRelease"),
            tiles = tiles,
        )
    }
}
