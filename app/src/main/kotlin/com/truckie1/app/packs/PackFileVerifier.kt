package com.truckie1.app.packs

import com.truckie1.app.trips.AddressPack
import com.truckie1.app.trips.AddressPackJson
import com.truckie1.app.ui.BridgeMarkersCatalog
import com.truckie1.app.ui.BridgePoint
import com.truckie1.app.ui.TollRoadPack
import com.truckie1.app.ui.TollRoadPackJson
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Header / schema checks before promoting a staged pack (ATNA-187).
 *
 * Ideas from the Vela datapack review — Truckie-owned implementation only.
 * Gherkin: features/pack_atomic_install.feature
 */
object PackFileVerifier {
    /** SQLite database file magic (16 bytes including trailing NUL). */
    val SQLITE_HEADER_BYTES: ByteArray =
        "SQLite format 3\u0000".toByteArray(Charsets.UTF_8)

    fun verifySqliteHeader(file: File): Result<Unit> {
        if (!file.isFile || file.length() < SQLITE_HEADER_BYTES.size) {
            return Result.failure(IllegalStateException("SQLite pack missing or too small"))
        }
        val header = ByteArray(SQLITE_HEADER_BYTES.size)
        file.inputStream().use { input ->
            val read = input.read(header)
            if (read != SQLITE_HEADER_BYTES.size) {
                return Result.failure(IllegalStateException("SQLite header short read"))
            }
        }
        if (!header.contentEquals(SQLITE_HEADER_BYTES)) {
            return Result.failure(IllegalStateException("SQLite format 3 header missing"))
        }
        return Result.success(Unit)
    }

    fun verifyAddressPackJson(json: String): Result<AddressPack> = runCatching {
        val pack = AddressPackJson.parse(json)
        require(pack.manifest.version.isNotBlank()) { "address pack version required" }
        require(pack.manifest.schemaVersion >= 1) { "address pack schemaVersion must be >= 1" }
        pack
    }

    /**
     * Published G-NAF tiles omit generatedAt; stream-import does not need it.
     * Keep state-pack [verifyAddressPackJson] requiring that field.
     * Gherkin: features/tiled_address_pack_import.feature
     */
    fun verifyAddressTileJson(json: String): Result<Unit> = runCatching {
        val root = JSONObject(json)
        val manifest = root.getJSONObject("manifest")
        val version = manifest.optString("version").trim()
        require(version.isNotEmpty()) { "tile version required" }
        val schemaVersion = manifest.optInt("schemaVersion", 0)
        require(schemaVersion >= 1) { "tile schemaVersion must be >= 1" }
        require(root.opt("addresses") is JSONArray) { "tile addresses array required" }
    }

    fun verifyBridgePackJson(json: String): Result<List<BridgePoint>> = runCatching {
        val bridges = BridgeMarkersCatalog.parseJson(json)
        require(bridges.isNotEmpty()) { "bridge pack must contain at least one row" }
        bridges
    }

    fun verifyTollPackJson(json: String): Result<TollRoadPack> = runCatching {
        val pack = TollRoadPackJson.parse(json)
        require(pack.manifest.version.isNotBlank()) { "toll pack version required" }
        require(pack.manifest.pack.isNotBlank()) { "toll pack id required" }
        pack
    }

    fun verifyCacheManifest(json: String): Result<JSONObject> = runCatching {
        val obj = JSONObject(json)
        val version = obj.optString("version").trim()
        require(version.isNotEmpty()) { "cache manifest version required" }
        obj
    }
}
