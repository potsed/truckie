package com.truckie1.app.profiles

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.truckie1.profiles.VehicleModel

/**
 * On-device Room database for vehicles + active tour routes/stops (ATNA-89).
 *
 * Version 2 adds route persistence. Version 3 adds boolean electronic toll tag
 * (ATNA-131). Version 4 replaces that boolean with optional e-TAG serial
 * [electronicTollTagSerial] (ATNA-132). Version 5 adds [RouteEntity.vehicleRego]
 * for Routes list (ATNA-161). Version 6 adds optional vehicle definition
 * columns and keeps existing massT, tareT, gvmT, and gcmT values.
 * Version 7 combines legacy myCode values into Model and removes that column.
 * Migrations are the primary upgrade path;
 * destructive fallback is **not** the sole migration story.
 * Production builder does **not** [allowMainThreadQueries] — DAOs are suspend.
 *
 * Schema JSON is exported under `app/schemas/` (`exportSchema = true`).
 */
@Database(
    entities = [
        VehicleEntity::class,
        ActiveVehicleEntity::class,
        RouteEntity::class,
        RouteStopEntity::class,
        RouteCargoEntity::class,
        ActiveTourMetaEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class VehicleDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun activeTourDao(): ActiveTourDao

    companion object {
        /** On-device Room file — excluded from cloud backup (ATNA-96 / PlayBackupPolicy). */
        const val DATABASE_NAME: String = "truckie_vehicles.db"

        /** Schema version with legacy model codes combined into Model. */
        const val VERSION: Int = 7

        /**
         * Vehicles-only v1 → v2 with routes / stops / cargo / active_tour_meta.
         * Existing vehicle rows are preserved.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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

        /**
         * v2 → v3: optional electronic toll tag boolean on vehicles (ATNA-131).
         * Existing rows default to no tag (video-matching extras may apply).
         * Superseded by [MIGRATION_3_4] serial column.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `vehicles` ADD COLUMN `hasElectronicTollTag` INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /**
         * v3 → v4: replace boolean hasElectronicTollTag with optional serial
         * [electronicTollTagSerial] (ATNA-132). Prior true/false cannot invent a
         * serial — migrated rows get NULL (video-matching until the driver
         * enters a serial in Vehicles).
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vehicles_new` (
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
                    INSERT INTO `vehicles_new` (
                        rego, nickname, vehicleType, make, model, year,
                        heightM, widthM, lengthM, massT, tareT, gvmT, gcmT,
                        axleCount, networkClass, notes, electronicTollTagSerial
                    )
                    SELECT
                        rego, nickname, vehicleType, make, model, year,
                        heightM, widthM, lengthM, massT, tareT, gvmT, gcmT,
                        axleCount, networkClass, notes, NULL
                    FROM `vehicles`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `vehicles`")
                db.execSQL("ALTER TABLE `vehicles_new` RENAME TO `vehicles`")
            }
        }

        /**
         * v4 → v5: optional vehicleRego on routes for Routes list (ATNA-161).
         * Existing rows stay NULL until the driver creates or opens a route.
         */
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `routes` ADD COLUMN `vehicleRego` TEXT")
            }
        }

        /**
         * v5 → v6: optional vehicle definition columns. Existing massT, tareT,
         * gvmT, gcmT, and heightM values stay. Pack files are not touched.
         */
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `unladenHeightM` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `presetId` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `myCode` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vin` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `bodyType` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `roofAccessoryOffsetM` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `wheelbaseM` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `rearOverhangM` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `gcmEnteredT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `brakedTowingT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `maxTowballT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `maxSingleAxleLoadT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `kerbWeightT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `tareEnteredT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `sundriesAllowanceT` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `fuelCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `fuelSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `adBlueCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `adBlueSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `washerCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `washerSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `brakeFluidCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `brakeFluidSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `hydraulicFluidCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `hydraulicFluidSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `powerSteeringCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `powerSteeringSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `engineOilCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `engineOilSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `coolantCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `coolantSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `transmissionOilCapacityL` REAL")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `transmissionOilSpec` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `networkScheme` TEXT")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `isHazmat` INTEGER")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `hardwareUnitId` TEXT")
            }
        }

        /**
         * v6 → v7: combine legacy model codes into Model. Rebuilding the table
         * supports Android versions whose SQLite cannot drop a column directly.
         * Room runs this migration in a transaction.
         */
        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val updates = mutableListOf<Pair<String, String>>()
                db.query("SELECT `rego`, `model`, `myCode` FROM `vehicles` WHERE `myCode` IS NOT NULL").use { cursor ->
                    while (cursor.moveToNext()) {
                        val model = cursor.getString(1)
                        val combined = VehicleModel.combine(model, cursor.getString(2))
                        if (combined != model) updates += cursor.getString(0) to combined
                    }
                }
                updates.forEach { (rego, model) ->
                    db.execSQL("UPDATE `vehicles` SET `model` = ? WHERE `rego` = ?", arrayOf(model, rego))
                }
                db.execSQL(
                    """
                    CREATE TABLE `vehicles_new` (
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
                        `unladenHeightM` REAL,
                        `presetId` TEXT,
                        `vin` TEXT,
                        `bodyType` TEXT,
                        `roofAccessoryOffsetM` REAL,
                        `wheelbaseM` REAL,
                        `rearOverhangM` REAL,
                        `gcmEnteredT` REAL,
                        `brakedTowingT` REAL,
                        `maxTowballT` REAL,
                        `maxSingleAxleLoadT` REAL,
                        `kerbWeightT` REAL,
                        `tareEnteredT` REAL,
                        `sundriesAllowanceT` REAL,
                        `fuelCapacityL` REAL,
                        `fuelSpec` TEXT,
                        `adBlueCapacityL` REAL,
                        `adBlueSpec` TEXT,
                        `washerCapacityL` REAL,
                        `washerSpec` TEXT,
                        `brakeFluidCapacityL` REAL,
                        `brakeFluidSpec` TEXT,
                        `hydraulicFluidCapacityL` REAL,
                        `hydraulicFluidSpec` TEXT,
                        `powerSteeringCapacityL` REAL,
                        `powerSteeringSpec` TEXT,
                        `engineOilCapacityL` REAL,
                        `engineOilSpec` TEXT,
                        `coolantCapacityL` REAL,
                        `coolantSpec` TEXT,
                        `transmissionOilCapacityL` REAL,
                        `transmissionOilSpec` TEXT,
                        `networkScheme` TEXT,
                        `isHazmat` INTEGER,
                        `hardwareUnitId` TEXT,
                        PRIMARY KEY(`rego`)
                    )
                    """.trimIndent(),
                )
                val columns = mutableListOf<String>()
                db.query("PRAGMA table_info(`vehicles_new`)").use { cursor ->
                    val name = cursor.getColumnIndexOrThrow("name")
                    while (cursor.moveToNext()) columns += "`${cursor.getString(name)}`"
                }
                val columnList = columns.joinToString(", ")
                db.execSQL("INSERT INTO `vehicles_new` ($columnList) SELECT $columnList FROM `vehicles`")
                db.execSQL("DROP TABLE `vehicles`")
                db.execSQL("ALTER TABLE `vehicles_new` RENAME TO `vehicles`")
            }
        }

        fun build(
            context: Context,
            name: String = DATABASE_NAME,
        ): VehicleDatabase = Room.databaseBuilder(
            context.applicationContext,
            VehicleDatabase::class.java,
            name,
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
            )
            .build()

        /**
         * In-memory DB for JVM / instrumented tests. Still no main-thread allow —
         * repositories hop to IO via suspend DAOs.
         */
        fun inMemory(context: Context): VehicleDatabase = Room.inMemoryDatabaseBuilder(
            context.applicationContext,
            VehicleDatabase::class.java,
        )
            .build()
    }
}
