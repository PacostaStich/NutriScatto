package com.example.data

import android.content.Context
import com.example.model.ActivityLevel
import com.example.model.BiologicalSex
import com.example.model.DailyGoal
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.NutriGrade
import com.example.model.WeightGoal
import com.example.util.DateUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class NutritionLogRepository(
    private val context: Context,
    private val dao: NutritionDao
) {

    val dailyGoalFlow: Flow<DailyGoal> = dao.observeDailyGoal().map { entity ->
        if (entity == null) {
            DailyGoal()
        } else {
            DailyGoal(
                caloriesTarget = entity.caloriesTarget,
                proteinTargetGrams = entity.proteinTargetGrams,
                carbsTargetGrams = entity.carbsTargetGrams,
                fatTargetGrams = entity.fatTargetGrams,
                isCustomized = entity.isCustomized,
                sex = BiologicalSex.fromName(entity.sex),
                ageYears = entity.ageYears,
                weightKg = entity.weightKg,
                heightCm = entity.heightCm,
                activityLevel = ActivityLevel.fromName(entity.activityLevel),
                weightGoal = WeightGoal.fromName(entity.weightGoal)
            )
        }
    }

    fun observeEntriesForDate(dateKey: String): Flow<List<FoodLogEntry>> =
        dao.observeEntriesForDate(dateKey).map { entities ->
            entities.map { entity ->
                FoodLogEntry(
                    id = entity.id,
                    dateKey = entity.dateKey,
                    timestampMs = entity.timestampMs,
                    foodName = entity.foodName,
                    category = entity.category,
                    servingLabel = entity.servingLabel,
                    portionMultiplier = entity.portionMultiplier,
                    caloriesKcal = entity.caloriesKcal,
                    proteinGrams = entity.proteinGrams,
                    carbsGrams = entity.carbsGrams,
                    fatGrams = entity.fatGrams,
                    healthScore = entity.healthScore,
                    nutriGrade = NutriGrade.fromString(entity.nutriGrade),
                    thumbnailPath = entity.thumbnailPath
                )
            }
        }

    suspend fun saveDailyGoal(goal: DailyGoal) {
        dao.upsertDailyGoal(
            DailyGoalEntity(
                id = 1,
                caloriesTarget = goal.caloriesTarget,
                proteinTargetGrams = goal.proteinTargetGrams,
                carbsTargetGrams = goal.carbsTargetGrams,
                fatTargetGrams = goal.fatTargetGrams,
                isCustomized = true,
                sex = goal.sex.name,
                ageYears = goal.ageYears,
                weightKg = goal.weightKg,
                heightCm = goal.heightCm,
                activityLevel = goal.activityLevel.name,
                weightGoal = goal.weightGoal.name
            )
        )
    }

    suspend fun addFoodToTodayLog(
        result: FoodAnalysisResult,
        portionMultiplier: Double
    ): Long {
        val scaled = result.nutrition.scaled(portionMultiplier)
        val scaledWeight = (result.servingWeightOrVolume * portionMultiplier).roundToInt().coerceAtLeast(1)
        val servingLabel = if (portionMultiplier == 1.0) {
            result.servingDescription
        } else {
            "~$scaledWeight ${result.servingUnit} (${formatMultiplierLabel(portionMultiplier)})"
        }
        val thumbPath = ImageUtils.saveLogThumbnail(context, result.photo)

        return dao.insertEntry(
            FoodLogEntryEntity(
                dateKey = DateUtils.todayDateKey(),
                timestampMs = System.currentTimeMillis(),
                foodName = result.foodName,
                category = result.category,
                servingLabel = servingLabel,
                portionMultiplier = portionMultiplier,
                caloriesKcal = scaled.caloriesKcal,
                proteinGrams = scaled.proteinGrams,
                carbsGrams = scaled.carbsGrams,
                fatGrams = scaled.fatGrams,
                healthScore = result.healthScore,
                nutriGrade = result.nutriGrade.letter,
                thumbnailPath = thumbPath
            )
        )
    }

    suspend fun updateLoggedPortion(
        entryId: Long,
        result: FoodAnalysisResult,
        portionMultiplier: Double
    ) {
        val scaled = result.nutrition.scaled(portionMultiplier)
        val scaledWeight = (result.servingWeightOrVolume * portionMultiplier).roundToInt().coerceAtLeast(1)
        val servingLabel = if (portionMultiplier == 1.0) {
            result.servingDescription
        } else {
            "~$scaledWeight ${result.servingUnit} (${formatMultiplierLabel(portionMultiplier)})"
        }
        dao.updateEntryPortion(
            id = entryId,
            servingLabel = servingLabel,
            portionMultiplier = portionMultiplier,
            caloriesKcal = scaled.caloriesKcal,
            proteinGrams = scaled.proteinGrams,
            carbsGrams = scaled.carbsGrams,
            fatGrams = scaled.fatGrams
        )
    }

    suspend fun removeEntry(entryId: Long) {
        val thumbPath = dao.getThumbnailPathById(entryId)
        dao.deleteEntryById(entryId)
        ImageUtils.deleteThumbnail(thumbPath)
    }

    private fun formatMultiplierLabel(value: Double): String =
        if (value % 1.0 == 0.0) "${value.toInt()}x" else "${value}x"
}
