package com.example.model

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.roundToInt

const val MIN_MEAL_WEIGHT = 1
const val MAX_MEAL_WEIGHT = 5000
const val MIN_MEAL_CALORIES = 0
const val MAX_MEAL_CALORIES = 10000
const val MEAL_WEIGHT_STEP = 10
const val MEAL_CALORIES_STEP = 25
val DEFAULT_PORTION_MULTIPLIERS = listOf(0.5, 1.0, 1.5, 2.0)

enum class TextMealPortionSize(val label: String, val promptDescriptor: String) {
    SMALL("Piccola", "porzione piccola"),
    MEDIUM("Media", "porzione media / standard"),
    LARGE("Grande", "porzione grande / abbondante")
}

enum class TextMealQuantityUnit(val shortLabel: String, val promptUnit: String) {
    GRAMS("g", "g"),
    MILLILITERS("ml", "ml"),
    SERVINGS("porzioni", "porzioni/pezzi")
}

data class TextMealInput(
    val description: String,
    val portionSize: TextMealPortionSize? = null,
    val exactAmount: Int? = null,
    val unit: TextMealQuantityUnit = TextMealQuantityUnit.GRAMS
) {
    val trimmedDescription: String
        get() = description.trim()

    val isValid: Boolean
        get() = trimmedDescription.isNotEmpty()

    val normalizedAmount: Int?
        get() = exactAmount?.takeIf { it >= MIN_MEAL_WEIGHT }?.coerceAtMost(MAX_MEAL_WEIGHT)

    fun formatQuantityLabel(): String? {
        val amount = normalizedAmount
        if (amount != null) {
            return when (unit) {
                TextMealQuantityUnit.GRAMS -> "$amount g"
                TextMealQuantityUnit.MILLILITERS -> "$amount ml"
                TextMealQuantityUnit.SERVINGS -> if (amount == 1) "1 porzione" else "$amount porzioni"
            }
        }
        return portionSize?.let { "Porzione ${it.label.lowercase()}" }
    }

    fun formatSummaryLabel(): String {
        val quantity = formatQuantityLabel()
        return if (quantity != null) "$trimmedDescription · $quantity" else trimmedDescription
    }

    fun buildPromptText(): String = buildString {
        append("Analizza questo alimento, pasto o bevanda descritto dall'utente e stima porzione, calorie, valori nutrizionali e indice di salubrità.\n")
        append("Descrizione dell'utente: \"")
        append(trimmedDescription)
        append("\"\n")
        val amount = normalizedAmount
        when {
            amount != null && (unit == TextMealQuantityUnit.GRAMS || unit == TextMealQuantityUnit.MILLILITERS) -> {
                append("Quantità esatta indicata dall'utente: ")
                append(amount)
                append(" ")
                append(unit.promptUnit)
                append(". Usa ESATTAMENTE servingWeightOrVolume = ")
                append(amount)
                append(" e servingUnit = \"")
                append(unit.promptUnit)
                append("\" e calcola calorie e tutti i nutrienti per questa esatta quantità.")
            }
            amount != null && unit == TextMealQuantityUnit.SERVINGS -> {
                append("Quantità indicata dall'utente: ")
                append(if (amount == 1) "1 porzione/pezzo" else "$amount porzioni/pezzi")
                append(". Stima il peso totale realistico in g o volume in ml corrispondente e calcola calorie e nutrienti per questa quantità.")
            }
            portionSize != null -> {
                append("Dimensione della porzione indicata dall'utente: ")
                append(portionSize.promptDescriptor)
                append(". Stima un peso in g o volume in ml realistico coerente con questa taglia.")
            }
            else -> {
                append("Se la descrizione include già pesi, volumi o quantità specifiche (es. '120g', '2 fette', '330ml'), rispettali fedelmente; altrimenti stima una porzione media standard realistica.")
            }
        }
    }
}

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
    val photo: Bitmap? = null,
    val inputDescription: String? = null,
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
) {
    val isTextAnalysis: Boolean
        get() = photo == null
}

sealed interface FoodAnalysisOutcome {
    data class ValidFood(val result: FoodAnalysisResult) : FoodAnalysisOutcome
    data class NotFoodOrDrink(val explanation: String) : FoodAnalysisOutcome
}

data class MealPortionAdjustment(
    val weightOrVolume: Int,
    val caloriesKcal: Int,
    val calorieDensityFactor: Double = 1.0
) {
    fun withPresetMultiplier(result: FoodAnalysisResult, multiplier: Double): MealPortionAdjustment {
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        val baseCalories = result.nutrition.caloriesKcal.coerceAtLeast(MIN_MEAL_CALORIES)
        val nextWeight = (baseWeight * multiplier).roundToInt().coerceIn(MIN_MEAL_WEIGHT, MAX_MEAL_WEIGHT)
        val nextCalories = (baseCalories * multiplier).roundToInt().coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES)
        return MealPortionAdjustment(
            weightOrVolume = nextWeight,
            caloriesKcal = nextCalories,
            calorieDensityFactor = 1.0
        )
    }

    fun withWeight(result: FoodAnalysisResult, newWeight: Int): MealPortionAdjustment {
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        val baseCalories = result.nutrition.caloriesKcal.coerceAtLeast(MIN_MEAL_CALORIES)
        val clampedWeight = newWeight.coerceIn(MIN_MEAL_WEIGHT, MAX_MEAL_WEIGHT)
        val weightRatio = clampedWeight.toDouble() / baseWeight.toDouble()
        val nextCalories = if (baseCalories > 0) {
            (baseCalories * weightRatio * calorieDensityFactor).roundToInt()
                .coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES)
        } else {
            val prevWeight = weightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
            (caloriesKcal * (clampedWeight.toDouble() / prevWeight.toDouble())).roundToInt()
                .coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES)
        }
        return copy(
            weightOrVolume = clampedWeight,
            caloriesKcal = nextCalories
        )
    }

    fun withCalories(result: FoodAnalysisResult, newCalories: Int): MealPortionAdjustment {
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        val baseCalories = result.nutrition.caloriesKcal.coerceAtLeast(MIN_MEAL_CALORIES)
        val clampedCalories = newCalories.coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES)
        val weightScaledBaseCalories = baseCalories * (weightOrVolume.toDouble() / baseWeight.toDouble())
        val nextDensity = if (weightScaledBaseCalories > 0.0) {
            clampedCalories.toDouble() / weightScaledBaseCalories
        } else {
            1.0
        }
        return copy(
            caloriesKcal = clampedCalories,
            calorieDensityFactor = nextDensity
        )
    }

    fun effectivePortionMultiplier(result: FoodAnalysisResult): Double {
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        return weightOrVolume.toDouble() / baseWeight.toDouble()
    }

    fun effectiveNutrition(result: FoodAnalysisResult): NutritionValues {
        val rawFactor = effectivePortionMultiplier(result) * calorieDensityFactor
        val safeFactor = if (rawFactor.isFinite() && rawFactor >= 0.0) rawFactor else 1.0
        return result.nutrition.scaled(safeFactor).copy(caloriesKcal = caloriesKcal)
    }

    fun activePresetMultiplier(
        result: FoodAnalysisResult,
        presets: List<Double> = DEFAULT_PORTION_MULTIPLIERS
    ): Double? {
        if (abs(calorieDensityFactor - 1.0) >= 0.001) return null
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        val baseCalories = result.nutrition.caloriesKcal.coerceAtLeast(MIN_MEAL_CALORIES)
        return presets.firstOrNull { preset ->
            val expectedWeight = (baseWeight * preset).roundToInt().coerceIn(MIN_MEAL_WEIGHT, MAX_MEAL_WEIGHT)
            val expectedCalories = (baseCalories * preset).roundToInt().coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES)
            weightOrVolume == expectedWeight && caloriesKcal == expectedCalories
        }
    }

    fun isCustomized(result: FoodAnalysisResult): Boolean {
        val baseWeight = result.servingWeightOrVolume.coerceAtLeast(MIN_MEAL_WEIGHT)
        val baseCalories = result.nutrition.caloriesKcal.coerceAtLeast(MIN_MEAL_CALORIES)
        return weightOrVolume != baseWeight || caloriesKcal != baseCalories
    }

    fun formatServingLabel(result: FoodAnalysisResult): String {
        val unit = result.servingUnit.ifBlank { "g" }
        if (!isCustomized(result)) {
            return result.servingDescription
        }
        val preset = activePresetMultiplier(result)
        return if (preset != null) {
            "~$weightOrVolume $unit (${formatPortionMultiplierLabel(preset)})"
        } else {
            "$weightOrVolume $unit"
        }
    }

    companion object {
        fun fromResult(result: FoodAnalysisResult): MealPortionAdjustment = MealPortionAdjustment(
            weightOrVolume = result.servingWeightOrVolume.coerceIn(MIN_MEAL_WEIGHT, MAX_MEAL_WEIGHT),
            caloriesKcal = result.nutrition.caloriesKcal.coerceIn(MIN_MEAL_CALORIES, MAX_MEAL_CALORIES),
            calorieDensityFactor = 1.0
        )

        fun formatPortionMultiplierLabel(value: Double): String =
            if (value % 1.0 == 0.0) "${value.toInt()}x" else "${value}x"
    }
}

data class LoggedMealSnapshot(
    val weightOrVolume: Int,
    val caloriesKcal: Int,
    val nutrition: NutritionValues
)

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data class Analyzing(
        val previewBitmap: Bitmap? = null,
        val textInput: TextMealInput? = null
    ) : ScannerUiState
    data class Success(
        val result: FoodAnalysisResult,
        val adjustment: MealPortionAdjustment = MealPortionAdjustment.fromResult(result),
        val targetDateKey: String = "",
        val loggedEntryId: Long? = null,
        val loggedSnapshot: LoggedMealSnapshot? = null
    ) : ScannerUiState
    data class NotFood(
        val previewBitmap: Bitmap? = null,
        val textInput: TextMealInput? = null,
        val explanation: String
    ) : ScannerUiState
    data class Error(
        val previewBitmap: Bitmap? = null,
        val textInput: TextMealInput? = null,
        val message: String
    ) : ScannerUiState
}
