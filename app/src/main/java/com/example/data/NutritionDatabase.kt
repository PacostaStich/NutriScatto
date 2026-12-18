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
    val weightGoal: String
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
    val thumbnailPath: String?
)

@Dao
interface NutritionDao {

    @Query("SELECT * FROM daily_goals WHERE id = 1 LIMIT 1")
    fun observeDailyGoal(): Flow<DailyGoalEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyGoal(entity: DailyGoalEntity)

    @Query("SELECT * FROM food_log_entries WHERE dateKey = :dateKey ORDER BY timestampMs DESC")
    fun observeEntriesForDate(dateKey: String): Flow<List<FoodLogEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FoodLogEntryEntity): Long

    @Query("UPDATE food_log_entries SET servingLabel = :servingLabel, portionMultiplier = :portionMultiplier, caloriesKcal = :caloriesKcal, proteinGrams = :proteinGrams, carbsGrams = :carbsGrams, fatGrams = :fatGrams WHERE id = :id")
    suspend fun updateEntryPortion(
        id: Long,
        servingLabel: String,
        portionMultiplier: Double,
        caloriesKcal: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double
    )

    @Query("SELECT thumbnailPath FROM food_log_entries WHERE id = :id LIMIT 1")
    suspend fun getThumbnailPathById(id: Long): String?

    @Query("DELETE FROM food_log_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)
}

@Database(
    entities = [DailyGoalEntity::class, FoodLogEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NutriScattoDatabase : RoomDatabase() {
    abstract fun nutritionDao(): NutritionDao

    companion object {
        @Volatile
        private var INSTANCE: NutriScattoDatabase? = null

        fun getInstance(context: Context): NutriScattoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NutriScattoDatabase::class.java,
                    "nutriscatto_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
