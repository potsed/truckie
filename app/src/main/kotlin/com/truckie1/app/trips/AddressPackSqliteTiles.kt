package com.truckie1.app.trips

import android.database.sqlite.SQLiteStatement
import android.util.JsonReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

private const val ID_COL: Int = 0
private const val SEARCH_COL: Int = 11

/**
 * Per-tile SQLite upsert for [AddressPackSqliteStore].
 *
 * Kept off the store class so whole-state import APIs stay within detekt
 * function budgets. Same `addresses` table and ids as state packs.
 */

fun AddressPackSqliteStore.importedTileIds(): Set<String> {
    val out = linkedSetOf<String>()
    db.rawQuery("SELECT tile_id FROM tile_meta", null).use { c ->
        while (c.moveToNext()) out += c.getString(0)
    }
    return out
}

fun AddressPackSqliteStore.completedTileVersions(): Map<String, String> {
    val out = linkedMapOf<String, String>()
    db.rawQuery("SELECT tile_id, version FROM tile_meta", null).use { c ->
        while (c.moveToNext()) {
            out[c.getString(0)] = c.getString(1)
        }
    }
    return out
}

fun AddressPackSqliteStore.tileVersion(tileId: String): String? {
    db.rawQuery(
        "SELECT version FROM tile_meta WHERE tile_id = ? LIMIT 1",
        arrayOf(tileId.trim()),
    ).use { c ->
        return if (c.moveToFirst()) c.getString(0) else null
    }
}

/**
 * Replace one tile's rows. Other tiles stay searchable (WAL).
 * Does not touch state_meta so flag-off state imports stay independent.
 */
fun AddressPackSqliteStore.importTileJson(
    tileId: String,
    version: String,
    json: ByteArray,
): Int = importTileJson(tileId, version, ByteArrayInputStream(json))

fun AddressPackSqliteStore.importTileJson(
    tileId: String,
    version: String,
    input: InputStream,
    commitEveryRows: Int = AddressPackSqliteStore.COMMIT_EVERY_ROWS,
    onCheckpoint: ((rowsCommitted: Int) -> Unit)? = null,
): Int {
    val id = tileId.trim()
    val commitEvery = commitEveryRows.coerceAtLeast(AddressPackSqliteStore.BATCH)
    if (AddressPackImportPerfCatalog.deferSearchIndexesDuringImport) {
        dropSearchIndexes()
    }
    clearTileRows(id)
    val total = streamTileAddresses(id, input, commitEvery, onCheckpoint)
    db.execSQL(
        "INSERT OR REPLACE INTO tile_meta(tile_id, version, record_count) VALUES(?,?,?)",
        arrayOf<Any?>(id, version, total),
    )
    onCheckpoint?.invoke(total)
    if (AddressPackImportPerfCatalog.deferSearchIndexesDuringImport) {
        ensureSearchIndexes()
    }
    return total
}

private fun AddressPackSqliteStore.clearTileRows(tileId: String) {
    db.beginTransaction()
    try {
        deleteFtsRowsForTile(tileId)
        db.execSQL("DELETE FROM addresses WHERE tile_id = ?", arrayOf(tileId))
        db.execSQL("DELETE FROM tile_meta WHERE tile_id = ?", arrayOf(tileId))
        db.setTransactionSuccessful()
    } finally {
        db.endTransaction()
    }
}

private fun AddressPackSqliteStore.streamTileAddresses(
    tileId: String,
    input: InputStream,
    commitEvery: Int,
    onCheckpoint: ((rowsCommitted: Int) -> Unit)?,
): Int {
    var total = 0
    val pendingFts = if (ftsReady) ArrayList<Pair<String, String>>(commitEvery) else null
    db.beginTransaction()
    try {
        JsonReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "addresses") {
                    total = ingestAddressArray(
                        reader = reader,
                        tileId = tileId,
                        pendingFts = pendingFts,
                        commitEvery = commitEvery,
                        onCheckpoint = onCheckpoint,
                    )
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }
        flushTileFts(pendingFts)
        db.setTransactionSuccessful()
    } finally {
        db.endTransaction()
    }
    return total
}

private fun AddressPackSqliteStore.ingestAddressArray(
    reader: JsonReader,
    tileId: String,
    pendingFts: MutableList<Pair<String, String>>?,
    commitEvery: Int,
    onCheckpoint: ((rowsCommitted: Int) -> Unit)?,
): Int {
    reader.beginArray()
    val batch = ArrayList<Array<Any?>>(AddressPackSqliteStore.BATCH)
    var total = 0
    var sinceCommit = 0
    while (reader.hasNext()) {
        val row = readTileAddress(reader)
        if (row != null) {
            batch += row + tileId
            if (batch.size >= AddressPackSqliteStore.BATCH) {
                insertTileBatch(batch, pendingFts)
                total += batch.size
                sinceCommit += batch.size
                batch.clear()
                if (sinceCommit >= commitEvery) {
                    flushTileFts(pendingFts)
                    db.setTransactionSuccessful()
                    db.endTransaction()
                    db.beginTransaction()
                    sinceCommit = 0
                    onCheckpoint?.invoke(total)
                }
            }
        }
    }
    if (batch.isNotEmpty()) {
        insertTileBatch(batch, pendingFts)
        total += batch.size
    }
    reader.endArray()
    return total
}

private fun AddressPackSqliteStore.insertTileBatch(
    batch: List<Array<Any?>>,
    pendingFts: MutableList<Pair<String, String>>?,
) {
    val sql =
        """
        INSERT OR REPLACE INTO addresses(
          id, state, formatted, number, street, locality, postcode, unit, lat, lon, precision, search, tile_id
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
    db.compileStatement(sql).use { stmt ->
        for (args in batch) {
            bindTileArgs(stmt, args)
            stmt.executeInsert()
            if (pendingFts != null) {
                pendingFts += (args[ID_COL] as String) to (args[SEARCH_COL] as String)
            }
        }
    }
}

private fun bindTileArgs(stmt: SQLiteStatement, args: Array<Any?>) {
    stmt.clearBindings()
    args.forEachIndexed { i, v ->
        val idx = i + 1
        when (v) {
            null -> stmt.bindNull(idx)
            is String -> stmt.bindString(idx, v)
            is Double -> stmt.bindDouble(idx, v)
            is Number -> stmt.bindDouble(idx, v.toDouble())
            else -> stmt.bindString(idx, v.toString())
        }
    }
}

private fun AddressPackSqliteStore.deleteFtsRowsForTile(tileId: String) {
    if (!ftsReady) return
    db.execSQL(
        """
        DELETE FROM addresses_fts WHERE address_id IN (
          SELECT id FROM addresses WHERE tile_id = ?
        )
        """.trimIndent(),
        arrayOf(tileId),
    )
}

private fun AddressPackSqliteStore.flushTileFts(pendingFts: MutableList<Pair<String, String>>?) {
    if (pendingFts == null || pendingFts.isEmpty() || !ftsReady) return
    db.compileStatement(
        "INSERT INTO addresses_fts(address_id, search) VALUES(?, ?)",
    ).use { stmt ->
        for ((id, search) in pendingFts) {
            stmt.clearBindings()
            stmt.bindString(1, id)
            stmt.bindString(2, search)
            stmt.executeInsert()
        }
    }
    pendingFts.clear()
}

private fun readTileAddress(reader: JsonReader): Array<Any?>? {
    val fields = TileAddressFields()
    reader.beginObject()
    while (reader.hasNext()) {
        fields.read(reader.nextName(), reader)
    }
    reader.endObject()
    return fields.toBindArgs()
}

private class TileAddressFields {
    var id: String = ""
    var state: String = ""
    var formatted: String = ""
    var number: String = ""
    var street: String = ""
    var locality: String = ""
    var postcode: String = ""
    var unit: String? = null
    var lat: Double = Double.NaN
    var lon: Double = Double.NaN
    var precision: String = "house"

    fun read(name: String, reader: JsonReader) {
        when (name) {
            "id" -> id = reader.nextString()
            "state" -> state = reader.nextString()
            "formatted" -> formatted = reader.nextString()
            "number" -> number = reader.nextString()
            "street" -> street = reader.nextString()
            "locality" -> locality = reader.nextString()
            "postcode" -> postcode = reader.nextString()
            "unit" -> unit = reader.nextString()
            "lat" -> lat = reader.nextDouble()
            "lon" -> lon = reader.nextDouble()
            "precision" -> precision = reader.nextString()
            else -> reader.skipValue()
        }
    }

    fun toBindArgs(): Array<Any?>? {
        if (id.isBlank() || street.isBlank() || locality.isBlank() || state.isBlank()) return null
        if (lat.isNaN() || lon.isNaN()) return null
        val stateU = state.uppercase()
        val label = formatted.ifBlank {
            listOfNotNull(unit?.let { "U$it" }, number, street, locality, stateU, postcode)
                .joinToString(" ")
        }
        return arrayOf(
            id,
            stateU,
            label,
            number,
            street,
            locality,
            postcode,
            unit,
            lat,
            lon,
            precision,
            searchText(stateU, label),
        )
    }

    private fun searchText(stateU: String, label: String): String {
        val aliases = AddressStreetTokens.searchAliases(street)
        return listOfNotNull(
            unit,
            number,
            street,
            aliases.takeIf { it.isNotBlank() },
            locality,
            stateU,
            postcode,
            label,
        ).joinToString(" ").lowercase()
    }
}
