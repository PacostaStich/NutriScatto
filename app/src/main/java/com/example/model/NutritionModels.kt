package com.example.model

import android.graphics.Bitmap
import kotlin.math.roundToInt

enum class NutriGrade(val letter: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D"),
    E("E");

    companion object {
        fun fromString(raw: String): NutriGrade =
            entries.firstOrNull { it.letter.equals(raw.trim(), ignoreCase = true) } ?: C
    }
}

data class NutritionValues(
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val sugarsGrams: Double,
    val saturatedFatGrams: Double,
    val fiberGrams: Double,
    val sodiumMg: Int,
    val cholesterolMg: Int
) {
    fun scaled(multiplier: Double): NutritionValues = NutritionValues(
        caloriesKcal = (caloriesKcal * multiplier).roundToInt(),
        proteinGrams = (proteinGrams * multiplier * 10.0).roundToInt() / 10.0,
        carbsGrams = (carbsGrams * multiplier * 10.0).roundToInt() / 10.0,
        fatGrams = (fatGrams * multiplier * 10.0).roundToInt() / 10.0,
        sugarsGrams = (sugarsGrams * multiplier * 10.0).roundToInt() / 10.0,
        saturatedFatGrams = (saturatedFatGrams * multiplier * 10.0).roundToInt() / 10.0,
        fiberGrams = (fiberGrams * multiplier * 10.0).roundToInt() / 10.0,
        sodiumMg = (sodiumMg * multiplier).roundToInt(),
        cholesterolMg = (cholesterolMg * multiplier).roundToInt()
    )

    val dailyCaloriePercent: Int
        get() = ((caloriesKcal / 2000.0) * 100.0).roundToInt().coerceAtLeast(0)
}

data class FoodAnalysisResult(
    val id: String,
    val timestampMs: Long,
    val photo: Bitmap,
    val foodName: String,
    val category: String,
    val servingDescription: String,
    val servingWeightOrVolume: Int,
    val servingUnit: String,
    val nutrition: NutritionValues,
    val healthScore: Int,
    val nutriGrade: NutriGrade,
    val healthVerdict: String,
    val healthSummary: String,
    val pros: List<String>,
    val cons: List<String>,
    val keyMicronutrients: List<String>,
    val ingredients: List<String>,
    val allergens: List<String>,
    val nutritionAdvice: String,
    val healthierAlternative: String,
    val confidenceLevel: String
)

sealed interface FoodAnalysisOutcome {
    data class ValidFood(val result: FoodAnalysisResult) : FoodAnalysisOutcome
    data class NotFoodOrDrink(val explanation: String) : FoodAnalysisOutcome
}

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object GoalSettings : ScannerUiState
    data class Analyzing(val previewBitmap: Bitmap) : ScannerUiState
    data class Success(
        val result: FoodAnalysisResult,
        val portionMultiplier: Double = 1.0,
        val loggedEntryId: Long? = null,
        val loggedMultiplier: Double? = null
    ) : ScannerUiState
    data class NotFood(
        val previewBitmap: Bitmap,
        val explanation: String
    ) : ScannerUiState
    data class Error(
        val previewBitmap: Bitmap?,
        val message: String
    ) : ScannerUiState
}
