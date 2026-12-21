package com.example

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.MealPortionAdjustment
import com.example.model.NutriGrade
import com.example.model.NutritionValues
import com.example.model.ServingWeightParser
import com.example.ui.components.EditDiaryMealSheetContent
import com.example.ui.components.MealAdjustmentCard
import com.example.ui.theme.NutriScattoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MealAdjustmentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleResult(
        weight: Int = 200,
        unit: String = "g",
        calories: Int = 400,
        protein: Double = 20.0,
        carbs: Double = 50.0,
        fat: Double = 12.0
    ): FoodAnalysisResult = FoodAnalysisResult(
        id = "sample-1",
        timestampMs = 1_700_000_000_000L,
        photo = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888),
        foodName = "Pasta al pomodoro",
        category = "Primo piatto",
        servingDescription = "1 piatto ($weight $unit)",
        servingWeightOrVolume = weight,
        servingUnit = unit,
        nutrition = NutritionValues(
            caloriesKcal = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatGrams = fat,
            sugarsGrams = 6.0,
            saturatedFatGrams = 2.0,
            fiberGrams = 4.0,
            sodiumMg = 380,
            cholesterolMg = 0
        ),
        healthScore = 78,
        nutriGrade = NutriGrade.B,
        healthVerdict = "Buona scelta",
        healthSummary = "Bilanciata",
        pros = listOf("Fibre"),
        cons = emptyList(),
        keyMicronutrients = listOf("Potassio"),
        ingredients = listOf("Pasta", "Pomodoro"),
        allergens = listOf("Glutine"),
        nutritionAdvice = "Aggiungi verdure",
        healthierAlternative = "Pasta integrale",
        confidenceLevel = "Alta"
    )

    @Test
    fun presetMultipliersUpdateWeightCaloriesAndLabel() {
        val result = sampleResult(weight = 200, calories = 400)
        val initial = MealPortionAdjustment.fromResult(result)
        assertEquals(1.0, initial.activePresetMultiplier(result))
        assertFalse(initial.isCustomized(result))

        val half = initial.withPresetMultiplier(result, 0.5)
        assertEquals(100, half.weightOrVolume)
        assertEquals(200, half.caloriesKcal)
        assertEquals(0.5, half.activePresetMultiplier(result))
        assertTrue(half.isCustomized(result))
        assertEquals("~100 g (0.5x)", half.formatServingLabel(result))
    }

    @Test
    fun changingWeightScalesWithoutRoundingDrift() {
        val result = sampleResult(weight = 200, calories = 400, protein = 20.0)
        var adj = MealPortionAdjustment.fromResult(result)
        repeat(5) {
            adj = adj.withWeight(result, adj.weightOrVolume + 10)
        }
        assertEquals(250, adj.weightOrVolume)
        assertEquals(500, adj.caloriesKcal)
        assertEquals(25.0, adj.effectiveNutrition(result).proteinGrams, 0.001)
    }

    @Test
    fun changingCaloriesKeepsWeightAndScalesMacrosThenPreservesDensity() {
        val result = sampleResult(weight = 200, calories = 400, protein = 20.0, carbs = 50.0, fat = 12.0)
        val customCalories = MealPortionAdjustment.fromResult(result).withCalories(result, 600)
        assertEquals(200, customCalories.weightOrVolume)
        assertEquals(600, customCalories.caloriesKcal)
        assertNull(customCalories.activePresetMultiplier(result))
        assertEquals("200 g", customCalories.formatServingLabel(result))

        val nutrition = customCalories.effectiveNutrition(result)
        assertEquals(600, nutrition.caloriesKcal)
        assertEquals(30.0, nutrition.proteinGrams, 0.001)
        assertEquals(75.0, nutrition.carbsGrams, 0.001)
        assertEquals(18.0, nutrition.fatGrams, 0.001)

        // Changing weight after calories preserves the adjusted calorie density (3 kcal/g)
        val resized = customCalories.withWeight(result, 100)
        assertEquals(100, resized.weightOrVolume)
        assertEquals(300, resized.caloriesKcal)
        assertEquals(15.0, resized.effectiveNutrition(result).proteinGrams, 0.001)
    }

    @Test
    fun zeroCalorieBaseDoesNotProduceNaN() {
        val water = sampleResult(weight = 250, unit = "ml", calories = 0, protein = 0.0, carbs = 0.0, fat = 0.0)
        val adjusted = MealPortionAdjustment.fromResult(water)
            .withCalories(water, 50)
            .withWeight(water, 500)
        val nutrition = adjusted.effectiveNutrition(water)
        assertEquals(500, adjusted.weightOrVolume)
        assertEquals(100, nutrition.caloriesKcal)
        assertTrue(adjusted.calorieDensityFactor.isFinite())
    }

    @Test
    fun servingWeightParserHandlesLegacyAndModernLabels() {
        assertEquals(250 to "g", ServingWeightParser.parse("~250 g (1.5x)"))
        assertEquals(330 to "ml", ServingWeightParser.parse("1 lattina (330ml)"))
        assertEquals(180 to "g", ServingWeightParser.parse("180 gr"))
        assertEquals(120 to "g", ServingWeightParser.parse("120 grammi di pane"))
        assertNull(ServingWeightParser.parse("1 porzione"))
        assertNull(ServingWeightParser.parse("0 g"))
    }

    @Test
    fun diaryEntryEditDraftHandlesLegacyAndStoredWeights() {
        val storedEntry = FoodLogEntry(
            id = 1L,
            dateKey = "2026-12-21",
            timestampMs = 1L,
            foodName = "Pollo",
            category = "Secondo",
            servingLabel = "150 g",
            portionMultiplier = 1.0,
            caloriesKcal = 300,
            proteinGrams = 30.0,
            carbsGrams = 0.0,
            fatGrams = 10.0,
            healthScore = 85,
            nutriGrade = NutriGrade.A,
            thumbnailPath = null,
            servingWeightOrVolume = 150,
            servingUnit = "g"
        )
        val draft = DiaryEntryEditDraft.fromEntry(storedEntry).withWeight(300)
        assertEquals(600, draft.caloriesKcal)
        assertEquals(60.0, draft.proteinGrams, 0.001)
        assertEquals("300 g", draft.resolvedServingLabel(storedEntry.servingLabel))
        assertEquals(2.0, draft.resolvedPortionMultiplier(storedEntry.portionMultiplier), 0.001)

        val legacyWithoutWeight = storedEntry.copy(
            servingLabel = "1 porzione",
            servingWeightOrVolume = null,
            servingUnit = null
        )
        val legacyDraft = DiaryEntryEditDraft.fromEntry(legacyWithoutWeight)
        assertNull(legacyDraft.weightOrVolume)
        val calEdited = legacyDraft.withCalories(150)
        assertEquals(150, calEdited.caloriesKcal)
        assertEquals(15.0, calEdited.proteinGrams, 0.001)
        assertEquals("1 porzione", calEdited.resolvedServingLabel("1 porzione"))
    }

    @Test
    fun mealAdjustmentCardSupportsSteppersTypingAndReset() {
        val result = sampleResult(weight = 200, calories = 400)

        composeRule.setContent {
            NutriScattoTheme {
                var adjustment by remember { mutableStateOf(MealPortionAdjustment.fromResult(result)) }
                MealAdjustmentCard(
                    result = result,
                    adjustment = adjustment,
                    onPresetMultiplierSelect = { adjustment = adjustment.withPresetMultiplier(result, it) },
                    onWeightChange = { adjustment = adjustment.withWeight(result, it) },
                    onCaloriesChange = { adjustment = adjustment.withCalories(result, it) },
                    onReset = { adjustment = MealPortionAdjustment.fromResult(result) }
                )
            }
        }

        composeRule.onNodeWithTag("reset_meal_adjustment_button").assertDoesNotExist()

        composeRule.onNodeWithTag("meal_weight_increase").performClick()
        composeRule.onNodeWithTag("meal_weight_input").assertTextContains("210")
        composeRule.onNodeWithTag("meal_calories_input").assertTextContains("420")
        composeRule.onNodeWithTag("reset_meal_adjustment_button").assertIsDisplayed()

        composeRule.onNodeWithTag("meal_calories_input").performTextClearance()
        composeRule.onNodeWithTag("meal_calories_input").performTextInput("500")
        composeRule.onNodeWithTag("meal_weight_input").assertTextContains("210")
        composeRule.onNodeWithTag("meal_calories_input").assertTextContains("500")

        composeRule.onNodeWithTag("reset_meal_adjustment_button").performClick()
        composeRule.onNodeWithTag("meal_weight_input").assertTextContains("200")
        composeRule.onNodeWithTag("meal_calories_input").assertTextContains("400")
        composeRule.onNodeWithTag("reset_meal_adjustment_button").assertDoesNotExist()
    }

    @Test
    fun editDiaryMealSheetUpdatesMacrosAndCallsSave() {
        val entry = FoodLogEntry(
            id = 42L,
            dateKey = "2026-12-21",
            timestampMs = 1L,
            foodName = "Riso basmati",
            category = "Primo",
            servingLabel = "100 g",
            portionMultiplier = 1.0,
            caloriesKcal = 200,
            proteinGrams = 10.0,
            carbsGrams = 40.0,
            fatGrams = 2.0,
            healthScore = 80,
            nutriGrade = NutriGrade.B,
            thumbnailPath = null,
            servingWeightOrVolume = 100,
            servingUnit = "g"
        )
        var savedDraft: DiaryEntryEditDraft? = null

        composeRule.setContent {
            NutriScattoTheme {
                EditDiaryMealSheetContent(
                    entry = entry,
                    onSave = { savedDraft = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("sheet_meal_weight_input").performTextClearance()
        composeRule.onNodeWithTag("sheet_meal_weight_input").performTextInput("200")
        composeRule.onNodeWithTag("sheet_meal_calories_input").assertTextContains("400")

        composeRule.onNodeWithTag("save_diary_meal_edit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(200, savedDraft?.weightOrVolume)
        assertEquals(400, savedDraft?.caloriesKcal)
        assertEquals(20.0, savedDraft?.proteinGrams ?: 0.0, 0.001)
        assertEquals(80.0, savedDraft?.carbsGrams ?: 0.0, 0.001)
    }
}
