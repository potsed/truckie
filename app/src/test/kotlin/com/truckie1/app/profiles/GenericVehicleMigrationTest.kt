package com.truckie1.app.profiles

import android.app.Application
import android.content.ContentValues
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Gherkin: features/generic_vehicle_information.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class GenericVehicleMigrationTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val dbName = "truckie-generic-vehicles.db"

    private data class SavedModel(
        val rego: String,
        val make: String,
        val model: String,
        val code: String?,
        val expected: String,
    )

    private val saved = listOf(
        SavedModel("A1", "Ford", "Transit Custom", "MY24", "Transit Custom MY24"),
        SavedModel("A2", "Ford", "Transit Custom (my24)", "MY24", "Transit Custom (my24)"),
        SavedModel("A3", "Toyota", "HiAce", "Commuter", "HiAce Commuter"),
        SavedModel("A4", "Custom make", "Custom model", null, "Custom model"),
        SavedModel("A5", "Isuzu", "NPR 55-155", "  ", "NPR 55-155"),
    )

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun combinesLegacyCodesAndPreservesAllOtherSavedData() {
        createVersion6()
        val before = snapshotVersion6()

        val room = VehicleDatabase.build(context, dbName)
        try {
            val db = room.openHelper.writableDatabase
            val after = rows(db, "SELECT * FROM vehicles ORDER BY rego")
            assertEquals(saved.size, after.size)
            saved.forEachIndexed { index, item ->
                assertEquals(item.expected, after[index]["model"])
                assertFalse(after[index].containsKey("myCode"))
                assertEquals(
                    before[index].filterKeys { it != "model" && it != "myCode" },
                    after[index].filterKeys { it != "model" },
                )
            }

            val repository = RoomVehicleProfileRepository(room.vehicleDao())
            assertEquals("A1", repository.activeRego)
            assertEquals(listOf("route-1"), rows(db, "SELECT id FROM routes").map { it["id"] })

            val vehicle = repository.findByRego("A1")!!
            repository.save(vehicle.copy(nickname = "Edited"))
            assertEquals("Transit Custom MY24", repository.findByRego("A1")!!.model)
        } finally {
            room.close()
        }

        val reopened = VehicleDatabase.build(context, dbName)
        try {
            val repository = RoomVehicleProfileRepository(reopened.vehicleDao())
            assertEquals("Transit Custom MY24", repository.findByRego("A1")!!.model)
            assertEquals("Edited", repository.findByRego("A1")!!.nickname)
        } finally {
            reopened.close()
        }
    }

    private fun createVersion6() {
        val relative = "schemas/com.truckie1.app.profiles.VehicleDatabase/6.json"
        val file = listOf(File(relative), File("app", relative)).first { it.exists() }
        val schema = JSONObject(file.readText()).getJSONObject("database")
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val table = entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                        val indices = entity.optJSONArray("indices")
                        if (indices != null) {
                            for (j in 0 until indices.length()) {
                                db.execSQL(
                                    indices.getJSONObject(j).getString("createSql")
                                        .replace("\${TABLE_NAME}", table),
                                )
                            }
                        }
                    }
                    val setup = schema.getJSONArray("setupQueries")
                    for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                    db.execSQL(
                        "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, ?)",
                        arrayOf(schema.getString("identityHash")),
                    )
                    saved.forEach { insertVehicle(db, it) }
                    db.execSQL("INSERT INTO active_vehicle (id, rego) VALUES (1, 'A1')")
                    db.execSQL(
                        """
                        INSERT INTO routes (id, name, dateEpochDay, status, vehicleRego)
                        VALUES ('route-1', 'Route', 20400, 'ACTIVE', 'A1')
                        """.trimIndent(),
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()
    }

    private fun insertVehicle(db: SupportSQLiteDatabase, item: SavedModel) {
        val values = ContentValues().apply {
            put("rego", item.rego)
            put("nickname", "Vehicle ${item.rego}")
            put("vehicleType", "Van")
            put("make", item.make)
            put("model", item.model)
            put("year", 2024)
            put("heightM", 2.1)
            put("widthM", 2.0)
            put("lengthM", 5.5)
            put("massT", 2.4)
            put("tareT", 2.1)
            put("gvmT", 3.3)
            put("gcmT", 4.5)
            put("axleCount", 2)
            put("electronicTollTagSerial", "TAG-${item.rego}")
            put("presetId", "preset")
            put("myCode", item.code)
            put("vin", "12345678901234567")
            put("kerbWeightT", 2.2)
            put("fuelCapacityL", 68.0)
            put("coolantSpec", "Saved specification")
            put("notes", "Saved notes")
            put("isHazmat", 0)
        }
        db.insert("vehicles", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun snapshotVersion6(): List<Map<String, String?>> {
        val db = android.database.sqlite.SQLiteDatabase.openDatabase(
            context.getDatabasePath(dbName).path,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY,
        )
        return db.use {
            it.rawQuery("SELECT * FROM vehicles ORDER BY rego", null).use(::read)
        }
    }

    private fun rows(db: SupportSQLiteDatabase, sql: String): List<Map<String, String?>> = db.query(sql).use(::read)

    private fun read(cursor: Cursor): List<Map<String, String?>> {
        val result = mutableListOf<Map<String, String?>>()
        while (cursor.moveToNext()) {
            result += (0 until cursor.columnCount).associate { index ->
                cursor.getColumnName(index) to if (cursor.isNull(index)) null else cursor.getString(index)
            }
        }
        return result
    }
}
