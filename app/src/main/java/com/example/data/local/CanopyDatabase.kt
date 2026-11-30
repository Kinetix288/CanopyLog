package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CareHealthLogEntity
import com.example.data.model.CuringBatchEntity
import com.example.data.model.EnvironmentLogEntity
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.FeedingLogEntity
import com.example.data.model.GrowExpenseEntity
import com.example.data.model.GrowReminderEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.HarvestRecordEntity
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PhDosingLogEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PhaseTransitionEntity
import com.example.data.model.PlantEntity
import com.example.data.model.PlantPhotoEntity
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateConditioningBatchEntity
import com.example.data.model.SubstrateProfileEntity

@Database(
    entities = [
        GrowTentEntity::class,
        PlantEntity::class,
        PhaseTransitionEntity::class,
        FeedingLogEntity::class,
        EnvironmentLogEntity::class,
        CareHealthLogEntity::class,
        PlantPhotoEntity::class,
        HarvestRecordEntity::class,
        GrowReminderEntity::class,
        NutrientRecipeEntity::class,
        PhaseTargetOverrideEntity::class,
        CuringBatchEntity::class,
        GrowExpenseEntity::class,
        FeedRecipeEntity::class,
        FeedRecipeStepEntity::class,
        ReservoirEntity::class,
        PhDosingLogEntity::class,
        SubstrateProfileEntity::class,
        SubstrateConditioningBatchEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(GrowConverters::class)
abstract class CanopyDatabase : RoomDatabase() {
    abstract fun growDao(): GrowDao

    companion object {
        @Volatile
        private var INSTANCE: CanopyDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS environment_logs_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plantId INTEGER,
                        tentId INTEGER,
                        loggedAt INTEGER NOT NULL,
                        tempCelsius REAL NOT NULL,
                        humidityPct REAL NOT NULL,
                        vpdKpa REAL NOT NULL,
                        co2Ppm INTEGER,
                        lightSchedule TEXT NOT NULL,
                        lightDistanceCm REAL,
                        ppfd INTEGER,
                        dli REAL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(plantId) REFERENCES plants(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO environment_logs_new (
                        id, plantId, tentId, loggedAt, tempCelsius, humidityPct, vpdKpa,
                        co2Ppm, lightSchedule, lightDistanceCm, ppfd, dli, notes
                    )
                    SELECT id, plantId, tentId, loggedAt, tempCelsius, humidityPct, vpdKpa,
                           co2Ppm, lightSchedule, lightDistanceCm, ppfd, dli, notes
                    FROM environment_logs
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE environment_logs")
                db.execSQL("ALTER TABLE environment_logs_new RENAME TO environment_logs")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_environment_logs_plantId ON environment_logs(plantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_environment_logs_loggedAt ON environment_logs(loggedAt)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS curing_batches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plantId INTEGER,
                        label TEXT NOT NULL,
                        strainName TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        burpIntervalHours INTEGER NOT NULL,
                        lastBurpedAt INTEGER NOT NULL,
                        burpCount INTEGER NOT NULL,
                        currentHumidityPct REAL,
                        targetMinHumidityPct REAL NOT NULL,
                        targetMaxHumidityPct REAL NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(plantId) REFERENCES plants(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_curing_batches_plantId ON curing_batches(plantId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS grow_expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plantId INTEGER,
                        tentId INTEGER,
                        category TEXT NOT NULL,
                        amount REAL NOT NULL,
                        description TEXT NOT NULL,
                        incurredAt INTEGER NOT NULL,
                        FOREIGN KEY(plantId) REFERENCES plants(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(tentId) REFERENCES grow_tents(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grow_expenses_plantId ON grow_expenses(plantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grow_expenses_tentId ON grow_expenses(tentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grow_expenses_incurredAt ON grow_expenses(incurredAt)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive column additions on existing tables
                db.execSQL("ALTER TABLE grow_tents ADD COLUMN substrateProfileId INTEGER")
                db.execSQL("ALTER TABLE plants ADD COLUMN substrateProfileId INTEGER")
                db.execSQL("ALTER TABLE feeding_logs ADD COLUMN reservoirId INTEGER")
                db.execSQL("ALTER TABLE curing_batches ADD COLUMN openTimerEndAt INTEGER")
                db.execSQL("ALTER TABLE grow_expenses ADD COLUMN isCapitalEquipment INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE grow_expenses ADD COLUMN amortizeGrows INTEGER NOT NULL DEFAULT 1")

                // Feed Recipes & Ordered Steps
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS feed_recipes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        stageTag TEXT NOT NULL,
                        unitMode TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS feed_recipe_steps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recipeId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        productName TEXT NOT NULL,
                        dosePerUnit REAL NOT NULL,
                        mixNote TEXT NOT NULL,
                        FOREIGN KEY(recipeId) REFERENCES feed_recipes(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_feed_recipe_steps_recipeId ON feed_recipe_steps(recipeId)")

                // Active Reservoirs (AutoPot / Bottom-Feed)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reservoirs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tentId INTEGER,
                        label TEXT NOT NULL,
                        capacityLiters REAL NOT NULL,
                        waterSource TEXT NOT NULL,
                        activeRecipeId INTEGER,
                        filledAt INTEGER NOT NULL,
                        initialPh REAL,
                        initialEc REAL,
                        lastCheckedPh REAL,
                        lastCheckedAt INTEGER,
                        flushIntervalDays INTEGER NOT NULL,
                        lastFlushedAt INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(tentId) REFERENCES grow_tents(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(activeRecipeId) REFERENCES feed_recipes(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reservoirs_tentId ON reservoirs(tentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reservoirs_activeRecipeId ON reservoirs(activeRecipeId)")

                // pH Dosing History & Estimator Logs
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ph_dosing_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        waterSource TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        stockLabel TEXT NOT NULL,
                        volumeLiters REAL NOT NULL,
                        startPh REAL NOT NULL,
                        endPh REAL NOT NULL,
                        doseMl REAL NOT NULL,
                        loggedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ph_dosing_logs_waterSource ON ph_dosing_logs(waterSource)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ph_dosing_logs_loggedAt ON ph_dosing_logs(loggedAt)")

                // Substrate Profiles & Conditioning Batches
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS substrate_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        mediumType TEXT NOT NULL,
                        componentsJson TEXT NOT NULL,
                        amendmentsJson TEXT NOT NULL,
                        targetPhMin REAL NOT NULL,
                        targetPhMax REAL NOT NULL,
                        ecGuidance TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS substrate_conditioning_batches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        profileId INTEGER,
                        label TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        targetReadyAt INTEGER NOT NULL,
                        amendmentNotes TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(profileId) REFERENCES substrate_profiles(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_substrate_conditioning_batches_profileId ON substrate_conditioning_batches(profileId)")
            }
        }

        fun getInstance(context: Context): CanopyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CanopyDatabase::class.java,
                    "canopylog.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
