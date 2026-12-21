package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val id: Int = 1,
    val caloriesTarget: Int,
    val proteinTargetGrams: Int,
    val carbsTargetGrams: Int,
    val fatTargetGrams: Int,
    val isCustomized: Boolean,
    val sex: String,
    val ageYears: Int,
    val weightKg: Double,
    val heightCm: Int,
    val activityLevel: String,
    val weightGoal: String,
    val waterGlassesTarget: Int = 8,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderIntervalMinutes: Int = 180
)

@Entity(tableName = "food_log_entries")
data class FoodLogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val timestampMs: Long,
    val foodName: String,
    val category: String,
    val servingLabel: String,
    val portionMultiplier: Double,
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val healthScore: Int,
    val nutriGrade: String,
    val thumbnailPath: String?,
    val servingWeightOrVolume: Int? = null,
    val servingUnit: String? = null
)

@Entity(tableName = "daily_hydration")
data class DailyHydrationEntity(
    @PrimaryKey val dateKey: String,
    val glassesCount: Int,
    val updatedAtMs: Long
)

data class DailyCaloriesAggregateRow(
    val dateKey: String,
    val totalCalories: Int,
    val entryCount: Int
)

@Dao
interface NutritionDao {

    @Query("SELECT * FROM daily_goals WHERE id = 1 LIMIT 1")
    fun observeDailyGoal(): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals WHERE id = 1 LIMIT 1")
    suspend fun getDailyGoalOnce(): DailyGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyGoal(entity: DailyGoalEntity)

    @Query("SELECT * FROM food_log_entries WHERE dateKey = :dateKey ORDER BY timestampMs DESC")
    fun observeEntriesForDate(dateKey: String): Flow<List<FoodLogEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FoodLogEntryEntity): Long

    @Query(
        """
        UPDATE food_log_entries
        SET servingLabel = :servingLabel,
            portionMultiplier = :portionMultiplier,
            servingWeightOrVolume = :servingWeightOrVolume,
            servingUnit = :servingUnit,
            caloriesKcal = :caloriesKcal,
            proteinGrams = :proteinGrams,
            carbsGrams = :carbsGrams,
            fatGrams = :fatGrams
        WHERE id = :id
        """
    )
    suspend fun updateEntryValues(
        id: Long,
        servingLabel: String,
        portionMultiplier: Double,
        servingWeightOrVolume: Int?,
        servingUnit: String?,
        caloriesKcal: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double
    )

    @Query("SELECT thumbnailPath FROM food_log_entries WHERE id = :id LIMIT 1")
    suspend fun getThumbnailPathById(id: Long): String?

    @Query("DELETE FROM food_log_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("SELECT * FROM daily_hydration WHERE dateKey = :dateKey LIMIT 1")
    fun observeHydrationForDate(dateKey: String): Flow<DailyHydrationEntity?>

    @Query("SELECT * FROM daily_hydration WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getHydrationForDateOnce(dateKey: String): DailyHydrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHydration(entity: DailyHydrationEntity)

    @Query(
        """
        SELECT dateKey,
               COALESCE(SUM(caloriesKcal), 0) AS totalCalories,
               COUNT(*) AS entryCount
        FROM food_log_entries
        WHERE dateKey BETWEEN :startDateKey AND :endDateKey
        GROUP BY dateKey
        """
    )
    fun observeDailyAggregatesInRange(
        startDateKey: String,
        endDateKey: String
    ): Flow<List<DailyCaloriesAggregateRow>>

    @Query("SELECT * FROM daily_hydration WHERE dateKey BETWEEN :startDateKey AND :endDateKey")
    fun observeHydrationInRange(
        startDateKey: String,
        endDateKey: String
    ): Flow<List<DailyHydrationEntity>>
}

@Database(
    entities = [
        DailyGoalEntity::class,
        FoodLogEntryEntity::class,
        DailyHydrationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NutriScattoDatabase : RoomDatabase() {
    abstract fun nutritionDao(): NutritionDao

    companion object {
        @Volatile
        private var INSTANCE: NutriScattoDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN waterGlassesTarget INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN hydrationReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN hydrationReminderIntervalMinutes INTEGER NOT NULL DEFAULT 120")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_hydration` (
                        `dateKey` TEXT NOT NULL,
                        `glassesCount` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_log_entries ADD COLUMN servingWeightOrVolume INTEGER")
                db.execSQL("ALTER TABLE food_log_entries ADD COLUMN servingUnit TEXT")
            }
        }

        fun getInstance(context: Context): NutriScattoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NutriScattoDatabase::class.java,
                    "nutriscatto_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
