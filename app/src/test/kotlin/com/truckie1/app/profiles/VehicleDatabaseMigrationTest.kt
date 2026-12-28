package com.truckie1.app.profiles

import android.app.Application
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.truckie1.app.ui.RoomRoutePersistCatalog
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Gherkin: features/room_route_persist.feature — Migration 1→2 keeps vehicles.
 * ATNA-131: Migration 2→3 adds optional electronic toll tag boolean.
 * ATNA-132: Migration 3→4 replaces boolean with electronicTollTagSerial.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class VehicleDatabaseMigrationTest {

    @Test
    fun catalogRejectsDestructiveOnlyAndMainThreadAllow() {
        assertFalse(RoomRoutePersistCatalog.destructiveMigrationIsSoleStory)
        assertFalse(RoomRoutePersistCatalog.productionAllowsMainThreadQueries)
        assertTrue(RoomRoutePersistCatalog.exportSchemaEnabled)
        assertEquals(7, VehicleDatabase.VERSION)
    }

    @Test
    fun migration1to4KeepsVehiclesAndAddsRouteTablesAndTollTagSerial() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "truckie-migrate-1-4.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `vehicles` (
                            `rego` TEXT NOT NULL,
                            `nickname` TEXT NOT NULL,
                            `vehicleType` TEXT NOT NULL,
                            `make` TEXT NOT NULL,
                            `model` TEXT NOT NULL,
                            `year` INTEGER NOT NULL,
                            `heightM` REAL NOT NULL,
                            `widthM` REAL NOT NULL,
                            `lengthM` REAL NOT NULL,
                            `massT` REAL NOT NULL,
                            `tareT` REAL NOT NULL,
                            `gvmT` REAL NOT NULL,
                            `gcmT` REAL NOT NULL,
                            `axleCount` INTEGER NOT NULL,
                            `networkClass` TEXT,
                            `notes` TEXT,
                            PRIMARY KEY(`rego`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `active_vehicle` (
                            `id` INTEGER NOT NULL,
                            `rego` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO `vehicles` (
                            rego, nickname, vehicleType, make, model, year,
                            heightM, widthM, lengthM, massT, tareT, gvmT, gcmT,
                            axleCount, networkClass, notes
                        ) VALUES (
                            'ABC123', 'Blue', 'Rigid', 'Volvo', 'FM', 2019,
                            3.0, 2.5, 12.5, 22.5, 8.5, 26.0, 42.5,
                            3, 'GML', NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        "INSERT INTO `active_vehicle` (id, rego) VALUES (1, 'ABC123')",
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, VehicleDatabase::class.java, dbName)
            .addMigrations(
                VehicleDatabase.MIGRATION_1_2,
                VehicleDatabase.MIGRATION_2_3,
                VehicleDatabase.MIGRATION_3_4,
                VehicleDatabase.MIGRATION_4_5,
                VehicleDatabase.MIGRATION_5_6,
                VehicleDatabase.MIGRATION_6_7,
            )
            .build()

        try {
            val vehicles = RoomVehicleProfileRepository(roomDb.vehicleDao())
            assertEquals("ABC123", vehicles.activeRego)
            assertEquals("Volvo", vehicles.findByRego("ABC123")!!.make)
            assertNull(vehicles.findByRego("ABC123")!!.electronicTollTagSerial)
            assertFalse(vehicles.findByRego("ABC123")!!.hasLinkedElectronicTollTag)

            val tour = RoomActiveTour(roomDb.activeTourDao())
            tour.createRoute(
                name = "After migrate",
                dateChoice = RouteDateChoice.TODAY,
                today = LocalDate.of(2026, 11, 28),
                start = RouteEndpoint("Start", -27.4, 153.0),
                end = RouteEndpoint("End", -27.5, 153.1),
                vehicleRego = "ABC123",
            )
            assertEquals("After migrate", tour.activeRoute()!!.name)
            assertEquals("ABC123", tour.activeRoute()!!.vehicleRego)

            val hydrated = RoomActiveTour(roomDb.activeTourDao())
            assertEquals("After migrate", hydrated.activeRoute()!!.name)
            assertEquals("ABC123", hydrated.activeRoute()!!.vehicleRego)
            assertEquals("ABC123", vehicles.activeRego)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration4to5AddsVehicleRegoKeepingExistingRoutes() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "truckie-migrate-4-5.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `vehicles` (
                            `rego` TEXT NOT NULL,
                            `nickname` TEXT NOT NULL,
                            `vehicleType` TEXT NOT NULL,
                            `make` TEXT NOT NULL,
                            `model` TEXT NOT NULL,
                            `year` INTEGER NOT NULL,
                            `heightM` REAL NOT NULL,
                            `widthM` REAL NOT NULL,
                            `lengthM` REAL NOT NULL,
                            `massT` REAL NOT NULL,
                            `tareT` REAL NOT NULL,
                            `gvmT` REAL NOT NULL,
                            `gcmT` REAL NOT NULL,
                            `axleCount` INTEGER NOT NULL,
                            `networkClass` TEXT,
                            `notes` TEXT,
                            `electronicTollTagSerial` TEXT,
                            PRIMARY KEY(`rego`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `active_vehicle` (
                            `id` INTEGER NOT NULL,
                            `rego` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    createRouteTablesV2(db)
                    db.execSQL(
                        """
                        INSERT INTO `routes` (
                            id, name, dateEpochDay, status,
                            startAddress, startLatitude, startLongitude,
                            endAddress, endLatitude, endLongitude
                        ) VALUES (
                            'route-v4', 'Pre-v5 job', 20400, 'ACTIVE',
                            'Start', -27.4, 153.0,
                            'End', -27.5, 153.1
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        "INSERT INTO `active_tour_meta` (id, activeRouteId, lastOptimizeMode) VALUES (1, 'route-v4', NULL)",
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, VehicleDatabase::class.java, dbName)
            .addMigrations(VehicleDatabase.MIGRATION_4_5, VehicleDatabase.MIGRATION_5_6, VehicleDatabase.MIGRATION_6_7)
            .build()

        try {
            val tour = RoomActiveTour(roomDb.activeTourDao())
            val route = tour.activeRoute()
            assertEquals("route-v4", route!!.id)
            assertEquals("Pre-v5 job", route.name)
            assertNull(route.vehicleRego)

            val cursor = roomDb.openHelper.readableDatabase.query("PRAGMA table_info(`routes`)")
            val columns = mutableListOf<String>()
            cursor.use {
                val nameIdx = it.getColumnIndex("name")
                while (it.moveToNext()) {
                    columns += it.getString(nameIdx)
                }
            }
            assertTrue(columns.contains("vehicleRego"))
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration5to6KeepsSavedVehicleMassAndAddsDefinitionColumns() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "truckie-migrate-5-6.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `vehicles` (
                            `rego` TEXT NOT NULL,
                            `nickname` TEXT NOT NULL,
                            `vehicleType` TEXT NOT NULL,
                            `make` TEXT NOT NULL,
                            `model` TEXT NOT NULL,
                            `year` INTEGER NOT NULL,
                            `heightM` REAL NOT NULL,
                            `widthM` REAL NOT NULL,
                            `lengthM` REAL NOT NULL,
                            `massT` REAL NOT NULL,
                            `tareT` REAL NOT NULL,
                            `gvmT` REAL NOT NULL,
                            `gcmT` REAL NOT NULL,
                            `axleCount` INTEGER NOT NULL,
                            `networkClass` TEXT,
                            `notes` TEXT,
                            `electronicTollTagSerial` TEXT,
                            PRIMARY KEY(`rego`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `active_vehicle` (
                            `id` INTEGER NOT NULL,
                            `rego` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    createRouteTablesV2(db)
                    db.execSQL("ALTER TABLE `routes` ADD COLUMN `vehicleRego` TEXT")
                    db.execSQL(
                        """
                        INSERT INTO `vehicles` (
                            rego, nickname, vehicleType, make, model, year,
                            heightM, widthM, lengthM, massT, tareT, gvmT, gcmT,
                            axleCount, networkClass, notes, electronicTollTagSerial
                        ) VALUES (
                            'ABC123', 'Blue rigid', 'Rigid', 'Volvo', 'FM', 2019,
                            3.0, 2.5, 12.5, 22.5, 8.5, 26.0, 42.5,
                            3, 'GML', NULL, NULL
                        )
                        """.trimIndent(),
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, VehicleDatabase::class.java, dbName)
            .addMigrations(VehicleDatabase.MIGRATION_5_6, VehicleDatabase.MIGRATION_6_7)
            .build()

        try {
            val vehicles = RoomVehicleProfileRepository(roomDb.vehicleDao())
            val vehicle = vehicles.findByRego("ABC123")!!
            assertEquals(22.5, vehicle.massT, 0.0)
            assertEquals(8.5, vehicle.tareT, 0.0)
            assertEquals(26.0, vehicle.gvmT, 0.0)
            assertEquals(42.5, vehicle.gcmT, 0.0)
            assertEquals(3.0, vehicle.heightM, 0.0)
            assertEquals(3.0, vehicle.unladenHeightM, 0.0)
            assertNull(vehicle.kerbWeightT)
            assertNull(vehicle.sundriesAllowanceT)
            assertNull(vehicle.fluids.fuelCapacityL)
            assertEquals(8.5, vehicle.routingBaselineT, 0.0)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration3to4ReplacesBooleanWithNullSerial() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "truckie-migrate-3-4.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `vehicles` (
                            `rego` TEXT NOT NULL,
                            `nickname` TEXT NOT NULL,
                            `vehicleType` TEXT NOT NULL,
                            `make` TEXT NOT NULL,
                            `model` TEXT NOT NULL,
                            `year` INTEGER NOT NULL,
                            `heightM` REAL NOT NULL,
                            `widthM` REAL NOT NULL,
                            `lengthM` REAL NOT NULL,
                            `massT` REAL NOT NULL,
                            `tareT` REAL NOT NULL,
                            `gvmT` REAL NOT NULL,
                            `gcmT` REAL NOT NULL,
                            `axleCount` INTEGER NOT NULL,
                            `networkClass` TEXT,
                            `notes` TEXT,
                            `hasElectronicTollTag` INTEGER NOT NULL,
                            PRIMARY KEY(`rego`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `active_vehicle` (
                            `id` INTEGER NOT NULL,
                            `rego` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    createRouteTablesV2(db)
                    db.execSQL(
                        """
                        INSERT INTO `vehicles` (
                            rego, nickname, vehicleType, make, model, year,
                            heightM, widthM, lengthM, massT, tareT, gvmT, gcmT,
                            axleCount, networkClass, notes, hasElectronicTollTag
                        ) VALUES (
                            'TAG001', 'Tagged', 'Rigid', 'Volvo', 'FM', 2021,
                            3.1, 2.5, 12.0, 21.0, 8.0, 26.0, 42.0,
                            3, 'GML', NULL, 1
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        "INSERT INTO `active_vehicle` (id, rego) VALUES (1, 'TAG001')",
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, VehicleDatabase::class.java, dbName)
            .addMigrations(
                VehicleDatabase.MIGRATION_3_4,
                VehicleDatabase.MIGRATION_4_5,
                VehicleDatabase.MIGRATION_5_6,
                VehicleDatabase.MIGRATION_6_7,
            )
            .build()

        try {
            val vehicles = RoomVehicleProfileRepository(roomDb.vehicleDao())
            val vehicle = vehicles.findByRego("TAG001")!!
            assertEquals("Volvo", vehicle.make)
            assertNull(vehicle.electronicTollTagSerial)
            assertFalse(vehicle.hasLinkedElectronicTollTag)

            val cursor = roomDb.openHelper.readableDatabase.query("PRAGMA table_info(`vehicles`)")
            val columns = mutableListOf<String>()
            cursor.use {
                val nameIdx = it.getColumnIndex("name")
                while (it.moveToNext()) {
                    columns += it.getString(nameIdx)
                }
            }
            assertTrue(columns.contains("electronicTollTagSerial"))
            assertFalse(columns.contains("hasElectronicTollTag"))
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    private fun createRouteTablesV2(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `routes` (
                `id` TEXT NOT NULL,
                `name` TEXT,
                `dateEpochDay` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `startAddress` TEXT,
                `startLatitude` REAL,
                `startLongitude` REAL,
                `endAddress` TEXT,
                `endLatitude` REAL,
                `endLongitude` REAL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `route_stops` (
                `id` TEXT NOT NULL,
                `routeId` TEXT NOT NULL,
                `addressLabel` TEXT NOT NULL,
                `latitude` REAL,
                `longitude` REAL,
                `kind` TEXT NOT NULL,
                `stopOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`routeId`) REFERENCES `routes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_route_stops_routeId` ON `route_stops` (`routeId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `route_cargo` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `stopId` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `heightM` REAL NOT NULL,
                `widthM` REAL NOT NULL,
                `lengthM` REAL NOT NULL,
                `massT` REAL NOT NULL,
                `action` TEXT NOT NULL,
                `cargoOrder` INTEGER NOT NULL,
                FOREIGN KEY(`stopId`) REFERENCES `route_stops`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_route_cargo_stopId` ON `route_cargo` (`stopId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `active_tour_meta` (
                `id` INTEGER NOT NULL,
                `activeRouteId` TEXT,
                `lastOptimizeMode` TEXT,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}
