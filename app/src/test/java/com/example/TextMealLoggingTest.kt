package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ai.FoodNutritionAnalyzer
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.FoodAnalysisOutcome
import com.example.model.FoodAnalysisResult
import com.example.model.MealPortionAdjustment
import com.example.model.NutriGrade
import com.example.model.NutritionValues
import com.example.model.TextMealInput
import com.example.model.TextMealPortionSize
import com.example.model.TextMealQuantityUnit
import com.example.ui.components.TextMealInputSheetContent
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.FeedbackErrorScreen
import com.example.ui.theme.NutriScattoTheme
import com.example.util.DateUtils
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
class TextMealLoggingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun textMealInputFormatsQuantitiesAndBuildsTargetedPrompts() {
        val blank = TextMealInput(description = "   ")
        assertFalse(blank.isValid)

        val exactGrams = TextMealInput(
            description = "Pasta al pesto con parmigiano",
            exactAmount = 120,
            unit = TextMealQuantityUnit.GRAMS
        )
        assertTrue(exactGrams.isValid)
        assertEquals("120 g", exactGrams.formatQuantityLabel())
        assertEquals("Pasta al pesto con parmigiano · 120 g", exactGrams.formatSummaryLabel())
        val gramsPrompt = exactGrams.buildPromptText()
        assertTrue(gramsPrompt.contains("servingWeightOrVolume = 120"))
        assertTrue(gramsPrompt.contains("servingUnit = \"g\""))

        val singleServing = TextMealInput(
            description = "Cornetto alla crema",
            exactAmount = 1,
            unit = TextMealQuantityUnit.SERVINGS
        )
        assertEquals("1 porzione", singleServing.formatQuantityLabel())
        assertTrue(singleServing.buildPromptText().contains("1 porzione/pezzo"))

        val portionOnly = TextMealInput(
            description = "Insalata mista con tonno",
            portionSize = TextMealPortionSize.LARGE
        )
        assertEquals("Porzione grande", portionOnly.formatQuantityLabel())
        assertTrue(portionOnly.buildPromptText().contains("porzione grande"))
    }

    @Test
    fun analyzerParsesTextValidFoodAndNotFoodResponses() {
        val analyzer = FoodNutritionAnalyzer()
        val textInput = TextMealInput(
            description = "Riso basmati con pollo e zucchine",
            exactAmount = 320,
            unit = TextMealQuantityUnit.GRAMS
        )
        val validJson = """
            {
              "isFoodOrDrink": true,
              "foodName": "Riso basmati con pollo e zucchine",
              "category": "Piatto unico",
              "servingDescription": "320 g",
              "servingWeightOrVolume": 320,
              "servingUnit": "g",
              "caloriesKcal": 480,
              "proteinGrams": 38.0,
              "carbsGrams": 58.0,
              "fatGrams": 9.5,
              "sugarsGrams": 3.0,
              "saturatedFatGrams": 1.8,
              "fiberGrams": 4.2,
              "sodiumMg": 420,
              "cholesterolMg": 75,
              "healthScore": 88,
              "nutriGrade": "A",
              "healthVerdict": "Scelta eccellente",
              "healthSummary": "Piatto completo e ben bilanciato.",
              "pros": ["Ricco di proteine magre", "Buon equilibrio di macro"],
              "cons": [],
              "keyMicronutrients": ["Potassio", "Vitamina B6"],
              "ingredients": ["Riso basmati", "Petto di pollo", "Zucchine"],
              "allergens": [],
              "nutritionAdvice": "Aggiungi un filo di olio extravergine a crudo.",
              "healthierAlternative": "Ottimo abbinamento con verdure di stagione.",
              "confidenceLevel": "Alta"
            }
        """.trimIndent()

        val outcome = analyzer.parseResponse(validJson, bitmap = null, textInput = textInput)
        assertTrue(outcome is FoodAnalysisOutcome.ValidFood)
        val result = (outcome as FoodAnalysisOutcome.ValidFood).result
        assertNull(result.photo)
        assertTrue(result.isTextAnalysis)
        assertEquals("Riso basmati con pollo e zucchine · 320 g", result.inputDescription)
        assertEquals(320, result.servingWeightOrVolume)
        assertEquals(480, result.nutrition.caloriesKcal)

        val notFoodJson = """
            {
              "isFoodOrDrink": false,
              "notFoodReason": ""
            }
        """.trimIndent()
        val notFoodOutcome = analyzer.parseResponse(notFoodJson, bitmap = null, textInput = textInput)
        assertTrue(notFoodOutcome is FoodAnalysisOutcome.NotFoodOrDrink)
        val reason = (notFoodOutcome as FoodAnalysisOutcome.NotFoodOrDrink).explanation
        assertTrue(reason.contains("descrizione", ignoreCase = true))
    }

    @Test
    fun textMealSheetValidatesAndSwitchesBetweenPortionAndExactAmount() {
        var submitted: TextMealInput? = null

        composeRule.setContent {
            NutriScattoTheme {
                TextMealInputSheetContent(
                    targetDayLabel = "Ieri",
                    onAnalyze = { submitted = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("text_meal_target_day_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("analyze_text_meal_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("text_meal_description_input")
            .performTextInput("Pasta al ragù")
        composeRule.onNodeWithTag("analyze_text_meal_button").assertIsEnabled()

        // Selecting a portion chip first, then typing exact grams should clear portionSize
        composeRule.onNodeWithTag("portion_size_medium").performClick()
        composeRule.onNodeWithTag("text_meal_amount_input").performTextInput("150")
        composeRule.onNodeWithTag("unit_chip_grams").performClick()

        composeRule.onNodeWithTag("analyze_text_meal_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Pasta al ragù", submitted?.trimmedDescription)
        assertEquals(150, submitted?.exactAmount)
        assertEquals(TextMealQuantityUnit.GRAMS, submitted?.unit)
        assertNull(submitted?.portionSize)
    }

    @Test
    fun analysisResultScreenRendersTextHeaderAndContextualDayLabel() {
        val yesterdayKey = DateUtils.shiftDateKey(DateUtils.todayDateKey(), -1)
        val result = FoodAnalysisResult(
            id = "text-1",
            timestampMs = 1_700_000_000_000L,
            photo = null,
            inputDescription = "Cappuccino e cornetto alla crema · Porzione media",
            foodName = "Cappuccino e cornetto alla crema",
            category = "Dolce",
            servingDescription = "1 tazza + 1 cornetto (~230 g)",
            servingWeightOrVolume = 230,
            servingUnit = "g",
            nutrition = NutritionValues(
                caloriesKcal = 390,
                proteinGrams = 9.5,
                carbsGrams = 48.0,
                fatGrams = 17.5,
                sugarsGrams = 22.0,
                saturatedFatGrams = 8.0,
                fiberGrams = 2.0,
                sodiumMg = 240,
                cholesterolMg = 65
            ),
            healthScore = 44,
            nutriGrade = NutriGrade.D,
            healthVerdict = "Consumo occasionale",
            healthSummary = "Colazione golosa ricca di zuccheri e grassi saturi.",
            pros = listOf("Fonte di calcio dal latte"),
            cons = listOf("Elevato contenuto di zuccheri"),
            keyMicronutrients = listOf("Calcio"),
            ingredients = listOf("Latte", "Caffè", "Pasta sfoglia", "Crema pasticcera"),
            allergens = listOf("Glutine", "Lattosio", "Uova"),
            nutritionAdvice = "Bilancia il pranzo con proteine magre e verdure.",
            healthierAlternative = "Yogurt greco con frutta fresca e cereali integrali.",
            confidenceLevel = "Alta"
        )

        composeRule.setContent {
            NutriScattoTheme {
                AnalysisResultScreen(
                    result = result,
                    adjustment = MealPortionAdjustment.fromResult(result),
                    targetDateKey = yesterdayKey,
                    loggedEntryId = null,
                    loggedSnapshot = null,
                    dailyGoal = DailyGoal(),
                    targetDayTotals = DailyTotals(caloriesKcal = 800),
                    onPresetMultiplierSelect = {},
                    onWeightChange = {},
                    onCaloriesChange = {},
                    onResetAdjustment = {},
                    onAddToDiaryClick = {},
                    onRemoveFromDiaryClick = {},
                    onLeaveOutClick = {},
                    onBackClick = {},
                    onTakePhotoClick = {},
                    onPickGalleryClick = {},
                    onWriteMealClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("text_food_header_card").assertIsDisplayed()
        composeRule.onNodeWithText("Da descrizione").assertIsDisplayed()
        composeRule.onNodeWithTag("add_to_diary_button").assertTextContains("Ieri", substring = true)
    }

    @Test
    fun feedbackErrorScreenAllowsEditingPreviousTextMeal() {
        var editClicked = false
        val input = TextMealInput(description = "Un cacciavite", portionSize = TextMealPortionSize.SMALL)

        composeRule.setContent {
            NutriScattoTheme {
                FeedbackErrorScreen(
                    previewBitmap = null,
                    textInput = input,
                    isNotFood = true,
                    message = "Non è un alimento.",
                    canRetry = false,
                    onRetryClick = {},
                    onEditTextClick = { editClicked = true },
                    onTakePhotoClick = {},
                    onPickGalleryClick = {},
                    onWriteMealClick = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("edit_text_meal_button").performScrollTo().performClick()
        assertTrue(editClicked)
    }
}
