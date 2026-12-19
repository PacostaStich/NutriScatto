package com.example.model

import kotlin.math.roundToInt

enum class BiologicalSex {
    FEMALE,
    MALE;

    companion object {
        fun fromName(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class ActivityLevel(val factor: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725);

    companion object {
        fun fromName(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class WeightGoal(val calorieDelta: Int, val proteinPerKg: Double, val fatShare: Double) {
    LOSE(-400, 1.8, 0.27),
    MAINTAIN(0, 1.5, 0.28),
    GAIN(300, 1.8, 0.26);

    companion object {
        fun fromName(raw: String?): WeightGoal =
            entries.firstOrNull { it.name == raw } ?: MAINTAIN
    }
}

const val WATER_GLASS_ML = 250
const val DEFAULT_WATER_GLASSES_TARGET = 8
const val MIN_WATER_GLASSES_TARGET = 1
const val MAX_WATER_GLASSES_TARGET = 20
const val MAX_DAILY_WATER_GLASSES = 30

enum class HydrationReminderInterval(val minutes: Int) {
    THIRTY_MIN(30),
    ONE_HOUR(60),
    TWO_HOURS(120),
    THREE_HOURS(180),
    FOUR_HOURS(240);

    companion object {
        fun fromMinutes(minutes: Int): HydrationReminderInterval =
            entries.firstOrNull { it.minutes == minutes } ?: TWO_HOURS
    }
}

data class DailyGoal(
    val caloriesTarget: Int = 2000,
    val proteinTargetGrams: Int = 125,
    val carbsTargetGrams: Int = 225,
    val fatTargetGrams: Int = 67,
    val waterGlassesTarget: Int = DEFAULT_WATER_GLASSES_TARGET,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderIntervalMinutes: Int = HydrationReminderInterval.TWO_HOURS.minutes,
    val isCustomized: Boolean = false,
    val sex: BiologicalSex = BiologicalSex.FEMALE,
    val ageYears: Int = 30,
    val weightKg: Double = 68.0,
    val heightCm: Int = 170,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val weightGoal: WeightGoal = WeightGoal.MAINTAIN
)

data class CalculatedGoalTargets(
    val caloriesTarget: Int,
    val proteinTargetGrams: Int,
    val carbsTargetGrams: Int,
    val fatTargetGrams: Int,
    val waterGlassesTarget: Int
)

object GoalCalculator {
    /**
     * Mifflin-St Jeor equation for daily energy, balanced macro & hydration targets.
     */
    fun calculate(
        sex: BiologicalSex,
        ageYears: Int,
        weightKg: Double,
        heightCm: Int,
        activityLevel: ActivityLevel,
        weightGoal: WeightGoal
    ): CalculatedGoalTargets {
        val baseBmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
        val bmr = if (sex == BiologicalSex.MALE) baseBmr + 5.0 else baseBmr - 161.0
        val tdee = bmr * activityLevel.factor
        val minSafeKcal = if (sex == BiologicalSex.MALE) 1400 else 1200
        val targetKcal = (tdee + weightGoal.calorieDelta)
            .roundToInt()
            .coerceIn(minSafeKcal, 5500)

        val proteinGrams = (weightKg * weightGoal.proteinPerKg)
            .roundToInt()
            .coerceIn(50, (targetKcal * 0.38 / 4.0).roundToInt())
        val fatGrams = ((targetKcal * weightGoal.fatShare) / 9.0)
            .roundToInt()
            .coerceIn(30, (targetKcal * 0.40 / 9.0).roundToInt())
        val remainingKcal = (targetKcal - proteinGrams * 4 - fatGrams * 9).coerceAtLeast(120)
        val carbsGrams = (remainingKcal / 4.0).roundToInt()

        val activityWaterBonusMl = when (activityLevel) {
            ActivityLevel.SEDENTARY -> 0.0
            ActivityLevel.LIGHT -> 200.0
            ActivityLevel.MODERATE -> 450.0
            ActivityLevel.ACTIVE -> 700.0
        }
        val suggestedMl = weightKg * 33.0 + activityWaterBonusMl
        val waterGlasses = (suggestedMl / WATER_GLASS_ML.toDouble())
            .roundToInt()
            .coerceIn(6, 14)

        return CalculatedGoalTargets(
            caloriesTarget = targetKcal,
            proteinTargetGrams = proteinGrams,
            carbsTargetGrams = carbsGrams,
            fatTargetGrams = fatGrams,
            waterGlassesTarget = waterGlasses
        )
    }
}

data class DailyTotals(
    val caloriesKcal: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0
)

data class FoodLogEntry(
    val id: Long,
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
    val nutriGrade: NutriGrade,
    val thumbnailPath: String?
)

enum class GoalAlertLevel {
    SAFE,
    APPROACHING,
    WILL_EXCEED,
    ALREADY_REACHED
}

data class GoalImpactAssessment(
    val alertLevel: GoalAlertLevel,
    val currentCalories: Int,
    val addedCalories: Int,
    val projectedCalories: Int,
    val targetCalories: Int,
    val exceededMacroNames: List<String>
) {
    val overByCalories: Int
        get() = (projectedCalories - targetCalories).coerceAtLeast(0)

    val remainingAfterCalories: Int
        get() = (targetCalories - projectedCalories).coerceAtLeast(0)
}

object GoalImpactEvaluator {
    private const val APPROACHING_THRESHOLD = 0.85

    fun evaluate(
        todayTotals: DailyTotals,
        addedNutrition: NutritionValues,
        goal: DailyGoal
    ): GoalImpactAssessment {
        val targetKcal = goal.caloriesTarget.coerceAtLeast(1)
        val currentKcal = todayTotals.caloriesKcal.coerceAtLeast(0)
        val addedKcal = addedNutrition.caloriesKcal.coerceAtLeast(0)
        val projectedKcal = currentKcal + addedKcal

        val projectedProtein = todayTotals.proteinGrams + addedNutrition.proteinGrams
        val projectedCarbs = todayTotals.carbsGrams + addedNutrition.carbsGrams
        val projectedFat = todayTotals.fatGrams + addedNutrition.fatGrams

        val exceededMacros = buildList {
            if (goal.proteinTargetGrams > 0 && projectedProtein > goal.proteinTargetGrams) {
                add("Proteine")
            }
            if (goal.carbsTargetGrams > 0 && projectedCarbs > goal.carbsTargetGrams) {
                add("Carboidrati")
            }
            if (goal.fatTargetGrams > 0 && projectedFat > goal.fatTargetGrams) {
                add("Grassi")
            }
        }

        val alertLevel = when {
            currentKcal >= targetKcal -> GoalAlertLevel.ALREADY_REACHED
            projectedKcal > targetKcal || exceededMacros.isNotEmpty() -> GoalAlertLevel.WILL_EXCEED
            projectedKcal.toDouble() / targetKcal.toDouble() >= APPROACHING_THRESHOLD -> GoalAlertLevel.APPROACHING
            else -> GoalAlertLevel.SAFE
        }

        return GoalImpactAssessment(
            alertLevel = alertLevel,
            currentCalories = currentKcal,
            addedCalories = addedKcal,
            projectedCalories = projectedKcal,
            targetCalories = targetKcal,
            exceededMacroNames = exceededMacros
        )
    }
}
