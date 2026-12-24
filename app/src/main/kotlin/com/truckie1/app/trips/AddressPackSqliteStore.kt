package com.truckie1.app.trips

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.JsonReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger

/**
 * Derived on-device index for **full** G-NAF state packs (ATNA-146).
 *
 * JSON Release assets remain the wire SoT; this SQLite file is a local search
 * index built by streaming import so multi-million-row packs never sit as one
 * in-memory [AddressPack] list (phones OOM on NSW/VIC/QLD merges).
 *
 * One G-NAF path only — same rows, same ids.
 */
class AddressPackSqliteStore(
    context: Context,
    dbName: String = DB_NAME,
    private val ftsEnabled: Boolean = AddressPackFtsCatalog.DEFAULT_ENABLED,
) : AddressPackSqliteSuggest {
    internal val db: SQLiteDatabase =
        context.applicationContext.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
    internal var ftsReady: Boolean = false

    /** Test/harness: [ensureSearchIndexes] invocations (ATNA-173 deferred-index proof). */
    private val searchIndexEnsureCount = AtomicInteger(0)

    /** Test/harness: [dropSearchIndexes] invocations. */
    private val searchIndexDropCount = AtomicInteger(0)

    init {
        // Project Butter: WAL so chunk commits / long imports do not block suggest().
        if (AddressPackImportPerfCatalog.usesWriteAheadLogging && !db.isWriteAheadLoggingEnabled) {
            db.enableWriteAheadLogging()
        }
        if (AddressPackImportPerfCatalog.pragmaSynchronousNormal) {
            db.execSQL("PRAGMA synchronous=NORMAL")
        }
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS state_meta (
              state TEXT PRIMARY KEY NOT NULL,
              version TEXT NOT NULL,
              record_count INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS import_checkpoint (
              state TEXT PRIMARY KEY NOT NULL,
              version TEXT NOT NULL,
              rows_committed INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS addresses (
              id TEXT PRIMARY KEY NOT NULL,
              state TEXT NOT NULL,
              formatted TEXT NOT NULL,
              number TEXT NOT NULL,
              street TEXT NOT NULL,
              locality TEXT NOT NULL,
              postcode TEXT NOT NULL,
              unit TEXT,
              lat REAL NOT NULL,
              lon REAL NOT NULL,
              precision TEXT NOT NULL,
              search TEXT NOT NULL
            )
            """.trimIndent(),
        )
        ensureTileSchema()
        // Indexes are ensured after each completed state import — never in the
        // constructor. Opening on the UI thread (pre-ANR MapHome remember) must
        // not CREATE INDEX / FTS backfill multi-million-row tables.
        // Gherkin: features/maphome_sqlite_anr.feature
        if (ftsEnabled) {
            ftsReady = ensureFtsVirtualTable()
        }
    }

    /** True when FTS5 virtual table is available for suggest(). */
    fun isFtsEnabled(): Boolean = ftsEnabled && ftsReady

    /** Test/harness: rows currently in addresses_fts (0 before lazy backfill). */
    internal fun ftsRowCountForTest(): Int {
        if (!ftsReady) return 0
        return db.rawQuery("SELECT COUNT(*) FROM addresses_fts", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    /**
     * Upgrade / empty-FTS catch-up. Safe to call from import worker or suggest
     * (IO) — never from Application / Compose construction.
     */
    fun ensureFtsBackfillIfNeeded() {
        if (!ftsReady) return
        backfillFtsIfEmpty()
    }

    override fun importedStates(): Set<String> {
        val out = linkedSetOf<String>()
        db.rawQuery("SELECT state FROM state_meta", null).use { c ->
            while (c.moveToNext()) out += c.getString(0)
        }
        return out
    }

    /** State packs or tiled packs — search coverage is G-NAF either way. */
    override fun hasImportedCoverage(): Boolean = importedStates().isNotEmpty() || importedTileIds().isNotEmpty()

    fun hasFullCoverage(): Boolean = importedStates().containsAll(OwnedAddressPack.AU_STATES)

    fun stateVersion(state: String): String? {
        db
            .rawQuery(
                "SELECT version FROM state_meta WHERE state = ? LIMIT 1",
                arrayOf(state.uppercase()),
            ).use { c ->
                return if (c.moveToFirst()) c.getString(0) else null
            }
    }

    /**
     * Replace / resume one state's rows from a G-NAF pack JSON envelope (streamed).
     *
     * Commits every [commitEveryRows] so a killed process resumes from the last
     * checkpoint (skip already-imported rows) without corrupt partial journals.
     * Completed states write [state_meta] and clear the checkpoint — searchable
     * immediately. [maxRowsThisPass] caps new rows this call (tests / cooperative cancel).
     *
     * Project Butter FTS: address rows insert without per-row FTS writes. Pending
     * FTS rows flush in bulk at each checkpoint and on state finish so import
     * stays fast and finished / checkpointed rows stay searchable.
     */
    fun importStateJson(
        state: String,
        version: String,
        json: ByteArray,
    ): Int = importStateJson(state, version, ByteArrayInputStream(json))

    fun importStateJson(
        state: String,
        version: String,
        input: InputStream,
        commitEveryRows: Int = COMMIT_EVERY_ROWS,
        maxRowsThisPass: Int = Int.MAX_VALUE,
        /**
         * Invoked after each durable checkpoint (and once at completion) so the
         * badge can show row progress. May throw to abort (import heartbeat stall).
         */
        onCheckpoint: ((rowsCommitted: Int) -> Unit)? = null,
    ): Int {
        val stateU = state.trim().uppercase()
        val commitEvery = commitEveryRows.coerceAtLeast(BATCH)
        val existing = importCheckpoint(stateU)
        val resumeFrom =
            if (
                existing != null &&
                existing.version == version &&
                existing.rowsCommitted > 0
            ) {
                existing.rowsCommitted
            } else {
                0
            }
        if (AddressPackImportPerfCatalog.deferSearchIndexesDuringImport) {
            dropSearchIndexes()
        }
        if (resumeFrom == 0) {
            db.beginTransaction()
            try {
                deleteFtsForState(stateU)
                db.execSQL("DELETE FROM addresses WHERE state = ?", arrayOf(stateU))
                db.execSQL("DELETE FROM state_meta WHERE state = ?", arrayOf(stateU))
                db.execSQL("DELETE FROM import_checkpoint WHERE state = ?", arrayOf(stateU))
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } else if (ftsReady) {
            // Crash may have committed addresses without flushing FTS — catch up once.
            reconcileFtsForState(stateU)
        }

        var totalForState = resumeFrom
        var importedThisPass = 0
        var skipped = 0
        var sinceCommit = 0
        var lastHeartbeatAt = System.currentTimeMillis()
        var finishedState = false
        val pendingFts = if (ftsReady) ArrayList<Pair<String, String>>(commitEvery) else null
        db.beginTransaction()
        try {
            JsonReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "addresses" -> {
                            reader.beginArray()
                            val batch = ArrayList<Array<Any?>>(BATCH)
                            while (reader.hasNext()) {
                                val row = readAddressObject(reader) ?: continue
                                if (!row.state.equals(stateU, ignoreCase = true)) continue
                                if (skipped < resumeFrom) {
                                    skipped += 1
                                    continue
                                }
                                if (importedThisPass >= maxRowsThisPass) {
                                    // Flush batch then stop — checkpoint already or below.
                                    break
                                }
                                batch += row.toBindArgs()
                                if (batch.size >= BATCH) {
                                    insertBatch(batch, pendingFts)
                                    totalForState += batch.size
                                    importedThisPass += batch.size
                                    sinceCommit += batch.size
                                    batch.clear()
                                    if (sinceCommit >= commitEvery) {
                                        flushPendingFts(pendingFts)
                                        writeCheckpoint(stateU, version, totalForState)
                                        db.setTransactionSuccessful()
                                        db.endTransaction()
                                        db.beginTransaction()
                                        sinceCommit = 0
                                        lastHeartbeatAt = System.currentTimeMillis()
                                        onCheckpoint?.invoke(totalForState)
                                    } else {
                                        AddressPackDownloadPolicy.checkImportHeartbeat(
                                            lastHeartbeatAtMs = lastHeartbeatAt,
                                            nowMs = System.currentTimeMillis(),
                                        )
                                    }
                                }
                            }
                            if (batch.isNotEmpty() && importedThisPass < maxRowsThisPass) {
                                val room = maxRowsThisPass - importedThisPass
                                val toWrite = batch.take(room)
                                insertBatch(toWrite, pendingFts)
                                totalForState += toWrite.size
                                importedThisPass += toWrite.size
                                sinceCommit += toWrite.size
                            }
                            // Drain remaining JSON if we hit maxRowsThisPass early.
                            while (reader.hasNext()) {
                                reader.skipValue()
                            }
                            reader.endArray()
                        }

                        else -> {
                            reader.skipValue()
                        }
                    }
                }
                reader.endObject()
            }
            // Finished when we did not hit the cooperative pass cap.
            val capped =
                maxRowsThisPass != Int.MAX_VALUE && importedThisPass >= maxRowsThisPass
            // Bulk FTS flush (no per-row writes during insertBatch).
            flushPendingFts(pendingFts)
            if (!capped) {
                db.execSQL(
                    "INSERT OR REPLACE INTO state_meta(state, version, record_count) VALUES(?,?,?)",
                    arrayOf<Any?>(stateU, version, totalForState),
                )
                db.execSQL("DELETE FROM import_checkpoint WHERE state = ?", arrayOf(stateU))
                onCheckpoint?.invoke(totalForState)
            } else if (importedThisPass > 0) {
                writeCheckpoint(stateU, version, totalForState)
                onCheckpoint?.invoke(totalForState)
            }
            db.setTransactionSuccessful()
            finishedState = !capped
        } finally {
            db.endTransaction()
        }
        if (finishedState && AddressPackImportPerfCatalog.deferSearchIndexesDuringImport) {
            ensureSearchIndexes()
        }
        return totalForState
    }

    fun dropSearchIndexes() {
        searchIndexDropCount.incrementAndGet()
        db.execSQL("DROP INDEX IF EXISTS idx_addresses_search")
        db.execSQL("DROP INDEX IF EXISTS idx_addresses_state_locality")
    }

    fun ensureSearchIndexes() {
        searchIndexEnsureCount.incrementAndGet()
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_addresses_search ON addresses(search)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_addresses_state_locality ON addresses(state, locality)",
        )
    }

    /** Test/harness: how many times [ensureSearchIndexes] ran on this store. */
    internal fun searchIndexEnsureCountForTest(): Int = searchIndexEnsureCount.get()

    /** Test/harness: how many times [dropSearchIndexes] ran on this store. */
    internal fun searchIndexDropCountForTest(): Int = searchIndexDropCount.get()

    fun hasSearchIndexes(): Boolean {
        db
            .rawQuery(
                "SELECT name FROM sqlite_master WHERE type='index' AND name='idx_addresses_search'",
                null,
            ).use { c ->
                return c.moveToFirst()
            }
    }

    fun importCheckpoint(state: String): AddressPackImportCheckpoint? {
        db
            .rawQuery(
                "SELECT state, version, rows_committed FROM import_checkpoint WHERE state = ? LIMIT 1",
                arrayOf(state.trim().uppercase()),
            ).use { c ->
                if (!c.moveToFirst()) return null
                return AddressPackImportCheckpoint(
                    state = c.getString(0),
                    version = c.getString(1),
                    rowsCommitted = c.getInt(2),
                )
            }
    }

    fun allCheckpoints(): Map<String, AddressPackImportCheckpoint> {
        val out = linkedMapOf<String, AddressPackImportCheckpoint>()
        db
            .rawQuery(
                "SELECT state, version, rows_committed FROM import_checkpoint",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val state = c.getString(0)
                    out[state] =
                        AddressPackImportCheckpoint(
                            state = state,
                            version = c.getString(1),
                            rowsCommitted = c.getInt(2),
                        )
                }
            }
        return out
    }

    fun completedVersions(): Map<String, String> {
        val out = linkedMapOf<String, String>()
        db.rawQuery("SELECT state, version FROM state_meta", null).use { c ->
            while (c.moveToNext()) {
                out[c.getString(0)] = c.getString(1)
            }
        }
        return out
    }

    fun rawAddressCount(state: String): Int {
        db
            .rawQuery(
                "SELECT COUNT(*) FROM addresses WHERE state = ?",
                arrayOf(state.trim().uppercase()),
            ).use { c ->
                return if (c.moveToFirst()) c.getInt(0) else 0
            }
    }

    private fun writeCheckpoint(
        state: String,
        version: String,
        rows: Int,
    ) {
        db.execSQL(
            "INSERT OR REPLACE INTO import_checkpoint(state, version, rows_committed) VALUES(?,?,?)",
            arrayOf<Any?>(state, version, rows),
        )
    }

    override fun suggest(
        query: String,
        limit: Int,
    ): List<AddressSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val premise = AddressPremiseParser.parse(trimmed)
        val tokens = AddressStreetTokens.queryTokens(trimmed)
        if (tokens.isEmpty()) return emptyList()

        // Lazy FTS upgrade backfill (constructor must stay cheap for main-open safety).
        if (isFtsEnabled()) {
            ensureFtsBackfillIfNeeded()
        }

        val ftsMatch = if (isFtsEnabled()) buildFtsMatchQuery(tokens) else null
        val sql: String
        val args: Array<String>
        if (ftsMatch != null) {
            // Project Butter: FTS5 MATCH keeps multi-state suggest inside budget.
            sql =
                buildString {
                    append(
                        """
                        SELECT a.id, a.formatted, a.lat, a.lon, a.precision, a.number, a.street, a.locality, a.unit
                        FROM addresses_fts f
                        JOIN addresses a ON a.id = f.address_id
                        WHERE addresses_fts MATCH ?
                        """.trimIndent(),
                    )
                    premise.locality?.let { append(" AND a.locality LIKE ?") }
                    premise.houseNumber?.let { append(" AND a.number = ?") }
                    append(" LIMIT ${limit.coerceIn(1, 40)}")
                }
            args =
                buildList {
                    add(ftsMatch)
                    premise.locality?.let { add("%${it.trim()}%") }
                    premise.houseNumber?.let { add(it.trim()) }
                }.toTypedArray()
        } else {
            // Legacy AND of per-token LIKE — one joined pattern missed unordered / abbr matches.
            sql =
                buildString {
                    append(
                        """
                        SELECT id, formatted, lat, lon, precision, number, street, locality, unit
                        FROM addresses
                        WHERE 1=1
                        """.trimIndent(),
                    )
                    tokens.forEach { _ -> append(" AND search LIKE ?") }
                    premise.locality?.let { append(" AND locality LIKE ?") }
                    premise.houseNumber?.let { append(" AND number = ?") }
                    append(" LIMIT ${limit.coerceIn(1, 40)}")
                }
            args =
                buildList {
                    tokens.forEach { add("%$it%") }
                    premise.locality?.let { add("%${it.trim()}%") }
                    premise.houseNumber?.let { add(it.trim()) }
                }.toTypedArray()
        }

        val scored = ArrayList<Pair<Int, AddressSuggestion>>()
        db.rawQuery(sql, args).use { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val formattedIdx = c.getColumnIndexOrThrow("formatted")
            val latIdx = c.getColumnIndexOrThrow("lat")
            val lonIdx = c.getColumnIndexOrThrow("lon")
            val precisionIdx = c.getColumnIndexOrThrow("precision")
            val numberIdx = c.getColumnIndexOrThrow("number")
            val streetIdx = c.getColumnIndexOrThrow("street")
            val localityIdx = c.getColumnIndexOrThrow("locality")
            val unitIdx = c.getColumnIndexOrThrow("unit")
            while (c.moveToNext()) {
                val suggestion =
                    AddressSuggestion(
                        label = c.getString(formattedIdx),
                        placeId = c.getString(idIdx),
                        latitude = c.getDouble(latIdx),
                        longitude = c.getDouble(lonIdx),
                        precision =
                        when (c.getString(precisionIdx).lowercase()) {
                            "unit" -> AddressPrecision.UNIT
                            "building" -> AddressPrecision.BUILDING
                            "street" -> AddressPrecision.STREET
                            else -> AddressPrecision.HOUSE
                        },
                        source = AddressPackIndex.SOURCE_ID,
                    )
                var score = 10
                val street = c.getString(streetIdx)
                val locality = c.getString(localityIdx).lowercase()
                val number = c.getString(numberIdx)
                val unit = c.getString(unitIdx)
                premise.streetName?.let { sn ->
                    if (AddressStreetTokens.streetMatches(street, sn)) score += 15
                }
                premise.locality?.let { loc ->
                    val locL = loc.lowercase()
                    if (locality == locL || locality.startsWith(locL) || locality.contains(locL)) {
                        score += 20
                    }
                }
                val house = premise.houseNumber
                if (house != null && !number.equals(house, ignoreCase = true)) {
                    continue
                }
                if (house != null) score += 40
                premise.unit?.let { u ->
                    val want = unitDigits(u)
                    val have = unitDigits(unit.orEmpty())
                    when {
                        want.isNotEmpty() && want == have -> score += 50
                        !unit.isNullOrBlank() && want.isNotEmpty() -> continue
                    }
                }
                scored += score to suggestion
            }
        }
        return scored.sortedByDescending { it.first }.take(limit).map { it.second }
    }

    fun isWriteAheadLoggingEnabled(): Boolean = db.isWriteAheadLoggingEnabled

    fun close() {
        db.close()
    }

    /**
     * Insert address rows only. FTS rows are buffered into [pendingFts] and flushed
     * in bulk at checkpoints / finish — never per-row DELETE+INSERT during import.
     */
    private fun insertBatch(
        batch: List<Array<Any?>>,
        pendingFts: MutableList<Pair<String, String>>?,
    ) {
        val sql =
            """
            INSERT OR REPLACE INTO addresses(
              id, state, formatted, number, street, locality, postcode, unit, lat, lon, precision, search
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        db.compileStatement(sql).use { stmt ->
            for (args in batch) {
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
                stmt.executeInsert()
                if (pendingFts != null) {
                    pendingFts += (args[0] as String) to (args[11] as String)
                }
            }
        }
    }

    private fun flushPendingFts(pendingFts: MutableList<Pair<String, String>>?) {
        if (pendingFts == null || pendingFts.isEmpty() || !ftsReady) return
        db
            .compileStatement(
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

    /** One-pass FTS rebuild for a single state (finish / resume catch-up). */
    private fun rebuildFtsForState(stateU: String) {
        if (!ftsReady) return
        deleteFtsForState(stateU)
        db.execSQL(
            "INSERT INTO addresses_fts(address_id, search) SELECT id, search FROM addresses WHERE state = ?",
            arrayOf(stateU),
        )
    }

    private fun reconcileFtsForState(stateU: String) {
        if (!ftsReady) return
        val addressCount = rawAddressCount(stateU)
        val ftsCount =
            db
                .rawQuery(
                    """
                    SELECT COUNT(*) FROM addresses_fts WHERE address_id IN (
                      SELECT id FROM addresses WHERE state = ?
                    )
                    """.trimIndent(),
                    arrayOf(stateU),
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        if (addressCount > 0 && ftsCount < addressCount) {
            rebuildFtsForState(stateU)
        }
    }

    /**
     * Create the FTS virtual table only. Full-table INSERT SELECT backfill is
     * deferred to [ensureFtsBackfillIfNeeded] so UI-thread opens cannot ANR.
     */
    private fun ensureFtsVirtualTable(): Boolean {
        // Prefer FTS5; fall back to FTS4 when the host SQLite build lacks FTS5
        // (some Robolectric / older Android SQLite configurations).
        return runCatching {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS addresses_fts USING fts5(
                  search,
                  address_id UNINDEXED,
                  tokenize = 'unicode61'
                )
                """.trimIndent(),
            )
            true
        }.recoverCatching {
            // Robolectric / some host SQLite builds ship FTS4 only.
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS addresses_fts USING fts4(
                  search,
                  address_id,
                  notindexed=address_id
                )
                """.trimIndent(),
            )
            true
        }.getOrDefault(false)
    }

    private fun backfillFtsIfEmpty() {
        if (!ftsReady) return
        runCatching {
            val addressCount =
                db.rawQuery("SELECT COUNT(*) FROM addresses", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
            if (addressCount <= 0) return
            val ftsCount =
                db.rawQuery("SELECT COUNT(*) FROM addresses_fts", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
            if (ftsCount == 0) {
                db.execSQL(
                    "INSERT INTO addresses_fts(address_id, search) SELECT id, search FROM addresses",
                )
            } else if (ftsCount < addressCount) {
                // Tile import can leave addresses whose FTS rows were never written.
                db.execSQL(
                    """
                    INSERT INTO addresses_fts(address_id, search)
                    SELECT id, search FROM addresses
                    WHERE id NOT IN (SELECT address_id FROM addresses_fts)
                    """.trimIndent(),
                )
            }
        }
    }

    private fun ensureTileSchema() {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tile_meta (
              tile_id TEXT PRIMARY KEY NOT NULL,
              version TEXT NOT NULL,
              record_count INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        val hasTileId =
            db.rawQuery("PRAGMA table_info(addresses)", null).use { c ->
                var found = false
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0 && c.getString(nameIdx) == "tile_id") {
                        found = true
                        break
                    }
                }
                found
            }
        if (!hasTileId) {
            db.execSQL("ALTER TABLE addresses ADD COLUMN tile_id TEXT")
        }
    }

    private fun deleteFtsForState(stateU: String) {
        if (!ftsReady) return
        db.execSQL(
            """
            DELETE FROM addresses_fts WHERE address_id IN (
              SELECT id FROM addresses WHERE state = ?
            )
            """.trimIndent(),
            arrayOf(stateU),
        )
    }

    /**
     * FTS5 prefix AND query from street tokens. Returns null when no safe tokens.
     */
    internal fun buildFtsMatchQuery(tokens: List<String>): String? {
        val parts =
            tokens
                .flatMap { token ->
                    // Split on punctuation so "1-31" → 31 (not a glued "131" that FTS never indexed).
                    token
                        .lowercase()
                        .split(Regex("[^a-z0-9]+"))
                        .filter { it.length >= 2 }
                        .map { "$it*" }
                }.distinct()
        if (parts.isEmpty()) return null
        // Space-separated terms = AND in both FTS4 (standard) and FTS5.
        // Explicit "AND" is a literal token under FTS4 standard query syntax
        // (Robolectric) and yields zero hits.
        return parts.joinToString(" ")
    }

    private data class Row(
        val id: String,
        val state: String,
        val formatted: String,
        val number: String,
        val street: String,
        val locality: String,
        val postcode: String,
        val unit: String?,
        val lat: Double,
        val lon: Double,
        val precision: String,
    ) {
        fun toBindArgs(): Array<Any?> {
            val aliases = AddressStreetTokens.searchAliases(street)
            val search =
                listOfNotNull(
                    unit,
                    number,
                    street,
                    aliases.takeIf { it.isNotBlank() },
                    locality,
                    state,
                    postcode,
                    formatted,
                ).joinToString(" ").lowercase()
            return arrayOf(
                id,
                state,
                formatted,
                number,
                street,
                locality,
                postcode,
                unit,
                lat,
                lon,
                precision,
                search,
            )
        }
    }

    private fun readAddressObject(reader: JsonReader): Row? {
        var id = ""
        var state = ""
        var formatted = ""
        var number = ""
        var street = ""
        var locality = ""
        var postcode = ""
        var unit: String? = null
        var lat = Double.NaN
        var lon = Double.NaN
        var precision = "house"
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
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
        reader.endObject()
        if (id.isBlank() || street.isBlank() || locality.isBlank() || state.isBlank()) return null
        if (lat.isNaN() || lon.isNaN()) return null
        return Row(
            id = id,
            state = state.uppercase(),
            formatted =
            formatted.ifBlank {
                listOfNotNull(unit?.let { "U$it" }, number, street, locality, state, postcode)
                    .joinToString(" ")
            },
            number = number,
            street = street,
            locality = locality,
            postcode = postcode,
            unit = unit,
            lat = lat,
            lon = lon,
            precision = precision,
        )
    }

    private fun unitDigits(raw: String): String = Regex("""(?i)(?:unit\s*|u)?(\d+[A-Za-z]?)""")
        .find(raw)
        ?.groupValues
        ?.get(1)
        .orEmpty()

    companion object {
        const val DB_NAME: String = "gnaf_address_packs.db"
        const val BATCH: Int = 500

        /** Durable commit interval for kill/resume (rows) + badge heartbeats. */
        const val COMMIT_EVERY_ROWS: Int = 5_000

        /** Above this inflated JSON size, prefer SQLite import over in-memory merge. */
        const val IN_MEMORY_MERGE_LIMIT_BYTES: Int = 2 * 1024 * 1024

        fun open(
            context: Context,
            ftsEnabled: Boolean = AddressPackFtsCatalog.DEFAULT_ENABLED,
        ): AddressPackSqliteStore = AddressPackSqliteStore(
            context = context,
            ftsEnabled = ftsEnabled,
        )
    }
}

/** Write raw (already inflated) state JSON beside the AU cache for inspection. */
fun writeStateSliceBytes(
    cacheDir: File,
    state: String,
    jsonUtf8: ByteArray,
) {
    val stateDir = File(cacheDir, CachedAddressPackRepository.STATES_DIR_NAME)
    if (!stateDir.exists()) stateDir.mkdirs()
    File(stateDir, "${state.lowercase()}.json").writeBytes(jsonUtf8)
}
