package com.example.data

import android.content.Context
import com.example.model.ActivityLevel
import com.example.model.BiologicalSex
import com.example.model.DailyGoal
import com.example.model.DayLogAggregate
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.HydrationReminderInterval
import com.example.model.MAX_DAILY_WATER_GLASSES
import com.example.model.MAX_WATER_GLASSES_TARGET
import com.example.model.MIN_WATER_GLASSES_TARGET
import com.example.model.MealPortionAdjustment
import com.example.model.NutriGrade
import com.example.model.WeightGoal
import com.example.util.DateUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NutritionLogRepository(
    private val context: Context,
    private val dao: NutritionDao
) {

    val dailyGoalFlow: Flow<DailyGoal> = dao.observeDailyGoal().map { entity ->
        entity.toDailyGoal()
    }

    suspend fun getDailyGoalOnce(): DailyGoal = dao.getDailyGoalOnce().toDailyGoal()

    private fun DailyGoalEntity?.toDailyGoal(): DailyGoal {
        val entity = this ?: return DailyGoal()
        return DailyGoal(
            caloriesTarget = entity.caloriesTarget,
            proteinTargetGrams = entity.proteinTargetGrams,
            carbsTargetGrams = entity.carbsTargetGrams,
            fatTargetGrams = entity.fatTargetGrams,
            waterGlassesTarget = entity.waterGlassesTarget.coerceIn(
                MIN_WATER_GLASSES_TARGET,
                MAX_WATER_GLASSES_TARGET
            ),
            hydrationReminderEnabled = entity.hydrationReminderEnabled,
            hydrationReminderIntervalMinutes = HydrationReminderInterval
                .fromMinutes(entity.hydrationReminderIntervalMinutes)
                .minutes,
            isCustomized = entity.isCustomized,
            sex = BiologicalSex.fromName(entity.sex),
            ageYears = entity.ageYears,
            weightKg = entity.weightKg,
            heightCm = entity.heightCm,
            activityLevel = ActivityLevel.fromName(entity.activityLevel),
            weightGoal = WeightGoal.fromName(entity.weightGoal)
        )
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
                    thumbnailPath = entity.thumbnailPath,
                    servingWeightOrVolume = entity.servingWeightOrVolume,
                    servingUnit = entity.servingUnit
                )
            }
        }

    fun observeWaterGlassesForDate(dateKey: String): Flow<Int> =
        dao.observeHydrationForDate(dateKey).map { entity ->
            (entity?.glassesCount ?: 0).coerceIn(0, MAX_DAILY_WATER_GLASSES)
        }

    fun observeDailyAggregatesInRange(
        startDateKey: String,
        endDateKey: String
    ): Flow<Map<String, DayLogAggregate>> =
        dao.observeDailyAggregatesInRange(startDateKey, endDateKey).map { rows ->
            rows.associate { row ->
                row.dateKey to DayLogAggregate(
                    dateKey = row.dateKey,
                    totalCalories = row.totalCalories,
                    entryCount = row.entryCount
                )
            }
        }

    fun observeHydrationInRange(
        startDateKey: String,
        endDateKey: String
    ): Flow<Map<String, Int>> =
        dao.observeHydrationInRange(startDateKey, endDateKey).map { entities ->
            entities.associate { entity ->
                entity.dateKey to entity.glassesCount.coerceIn(0, MAX_DAILY_WATER_GLASSES)
            }
        }

    suspend fun adjustWaterGlasses(dateKey: String, delta: Int) {
        val current = dao.getHydrationForDateOnce(dateKey)?.glassesCount ?: 0
        val updated = (current + delta).coerceIn(0, MAX_DAILY_WATER_GLASSES)
        dao.upsertHydration(
            DailyHydrationEntity(
                dateKey = dateKey,
                glassesCount = updated,
                updatedAtMs = System.currentTimeMillis()
            )
        )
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
                weightGoal = goal.weightGoal.name,
                waterGlassesTarget = goal.waterGlassesTarget.coerceIn(
                    MIN_WATER_GLASSES_TARGET,
                    MAX_WATER_GLASSES_TARGET
                ),
                hydrationReminderEnabled = goal.hydrationReminderEnabled,
                hydrationReminderIntervalMinutes = HydrationReminderInterval
                    .fromMinutes(goal.hydrationReminderIntervalMinutes)
                    .minutes
            )
        )
    }

    suspend fun addFoodToLog(
        result: FoodAnalysisResult,
        adjustment: MealPortionAdjustment,
        dateKey: String = DateUtils.todayDateKey()
    ): Long {
        val scaled = adjustment.effectiveNutrition(result)
        val unit = result.servingUnit.ifBlank { "g" }
        val servingLabel = adjustment.formatServingLabel(result)
        val thumbPath = result.photo?.let { ImageUtils.saveLogThumbnail(context, it) }

        return dao.insertEntry(
            FoodLogEntryEntity(
                dateKey = dateKey,
                timestampMs = System.currentTimeMillis(),
                foodName = result.foodName,
                category = result.category,
                servingLabel = servingLabel,
                portionMultiplier = adjustment.effectivePortionMultiplier(result),
                caloriesKcal = scaled.caloriesKcal,
                proteinGrams = scaled.proteinGrams,
                carbsGrams = scaled.carbsGrams,
                fatGrams = scaled.fatGrams,
                healthScore = result.healthScore,
                nutriGrade = result.nutriGrade.letter,
                thumbnailPath = thumbPath,
                servingWeightOrVolume = adjustment.weightOrVolume,
                servingUnit = unit
            )
        )
    }

    suspend fun updateLoggedMeal(
        entryId: Long,
        result: FoodAnalysisResult,
        adjustment: MealPortionAdjustment
    ) {
        val scaled = adjustment.effectiveNutrition(result)
        val unit = result.servingUnit.ifBlank { "g" }
        val servingLabel = adjustment.formatServingLabel(result)
        dao.updateEntryValues(
            id = entryId,
            servingLabel = servingLabel,
            portionMultiplier = adjustment.effectivePortionMultiplier(result),
            servingWeightOrVolume = adjustment.weightOrVolume,
            servingUnit = unit,
            caloriesKcal = scaled.caloriesKcal,
            proteinGrams = scaled.proteinGrams,
            carbsGrams = scaled.carbsGrams,
            fatGrams = scaled.fatGrams
        )
    }

    suspend fun updateDiaryEntry(
        entry: FoodLogEntry,
        draft: DiaryEntryEditDraft
    ) {
        val servingLabel = draft.resolvedServingLabel(entry.servingLabel)
        val portionMultiplier = draft.resolvedPortionMultiplier(entry.portionMultiplier)
        val resolvedUnit = if (draft.weightOrVolume != null) draft.unit else entry.servingUnit
        dao.updateEntryValues(
            id = entry.id,
            servingLabel = servingLabel,
            portionMultiplier = portionMultiplier,
            servingWeightOrVolume = draft.weightOrVolume,
            servingUnit = resolvedUnit,
            caloriesKcal = draft.caloriesKcal,
            proteinGrams = draft.proteinGrams,
            carbsGrams = draft.carbsGrams,
            fatGrams = draft.fatGrams
        )
    }

    suspend fun copyEntryToDate(
        entry: FoodLogEntry,
        targetDateKey: String = DateUtils.todayDateKey()
    ): Long {
        val copiedThumbPath = ImageUtils.copyThumbnail(context, entry.thumbnailPath)
        return dao.insertEntry(
            FoodLogEntryEntity(
                dateKey = targetDateKey,
                timestampMs = System.currentTimeMillis(),
                foodName = entry.foodName,
                category = entry.category,
                servingLabel = entry.servingLabel,
                portionMultiplier = entry.portionMultiplier,
                caloriesKcal = entry.caloriesKcal,
                proteinGrams = entry.proteinGrams,
                carbsGrams = entry.carbsGrams,
                fatGrams = entry.fatGrams,
                healthScore = entry.healthScore,
                nutriGrade = entry.nutriGrade.letter,
                thumbnailPath = copiedThumbPath,
                servingWeightOrVolume = entry.servingWeightOrVolume,
                servingUnit = entry.servingUnit
            )
        )
    }

    suspend fun removeEntry(entryId: Long) {
        val thumbPath = dao.getThumbnailPathById(entryId)
        dao.deleteEntryById(entryId)
        ImageUtils.deleteThumbnail(thumbPath)
    }
}
