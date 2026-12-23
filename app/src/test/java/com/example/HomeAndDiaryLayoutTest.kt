package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.FoodAnalysisResult
import com.example.model.FoodLogEntry
import com.example.model.NutriGrade
import com.example.model.NutritionValues
import com.example.model.WeeklyCalendarState
import com.example.ui.screens.NutriTab
import com.example.ui.screens.ScannerHomeScreen
import com.example.ui.theme.NutriScattoTheme
import com.example.util.DateUtils
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeAndDiaryLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w411dp-h1600dp")
    fun homeShowsOnlyCaptureActionsAndDiaryShowsDailyGoal() {
        val todayKey = DateUtils.todayDateKey()

        composeRule.setContent {
            NutriScattoTheme(darkTheme = false) {
                var selectedTab by remember { mutableStateOf(NutriTab.HOME) }

                ScannerHomeScreen(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    dailyGoal = DailyGoal(),
                    weeklyCalendarState = WeeklyCalendarState(
                        weekStartKey = todayKey,
                        weekEndKey = todayKey,
                        isCurrentWeek = true,
                        isPreviousWeek = false,
                        days = emptyList(),
                        completedDaysCount = 0,
                        trackedDaysCount = 0,
                        averageTrackedCalories = null
                    ),
                    selectedDateKey = todayKey,
                    selectedDateTotals = DailyTotals(),
                    selectedDateWaterGlasses = 0,
                    diaryEntries = emptyList(),
                    recentScans = emptyList(),
                    bannerMessage = null,
                    onTakePhotoClick = {},
                    onPickGalleryClick = {},
                    onWriteMealClick = {},
                    onWriteDiaryMealClick = {},
                    onSaveGoal = {},
                    onAddWaterGlass = {},
                    onRemoveWaterGlass = {},
                    onSelectDate = {},
                    onPrevWeekClick = {},
                    onNextWeekClick = {},
                    onJumpToTodayClick = {},
                    onUpdateDiaryEntry = { _, _ -> },
                    onRemoveDiaryEntry = {},
                    onOpenRecentScan = {},
                    onRemoveRecentScan = {},
                    onDismissBanner = {}
                )
            }
        }

        // Home tab: capture actions visible, no hero banner, empty recent scans card shown, no daily goal dashboard
        composeRule.onNodeWithTag("take_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_gallery_button").assertIsDisplayed()
        composeRule.onNodeWithTag("write_meal_button").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_scans_empty_card").assertIsDisplayed()
        composeRule.onNodeWithText("Scopri cosa c'è nel tuo piatto o bicchiere").assertDoesNotExist()
        composeRule.onNodeWithText("Obiettivo di oggi").assertDoesNotExist()

        // Switch to Diary tab: daily goal dashboard is shown here without duplicate hydration strip
        composeRule.onNodeWithTag("nav_tab_diary").performClick()
        composeRule.onNodeWithText("Obiettivo di oggi").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hydration_strip").assertDoesNotExist()
        composeRule.onNodeWithTag("diary_hydration_card").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h1600dp")
    fun pastDayDiaryEntryShowsCopyToTodayButtonAndConfirmation() {
        val yesterdayKey = DateUtils.shiftDateKey(DateUtils.todayDateKey(), -1)
        val pastEntry = FoodLogEntry(
            id = 42L,
            dateKey = yesterdayKey,
            timestampMs = 1L,
            foodName = "Riso con salmone",
            category = "Primi piatti",
            servingLabel = "1 piatto (280 g)",
            portionMultiplier = 1.0,
            caloriesKcal = 510,
            proteinGrams = 32.0,
            carbsGrams = 54.0,
            fatGrams = 16.0,
            healthScore = 84,
            nutriGrade = NutriGrade.A,
            thumbnailPath = null
        )
        var copiedEntry: FoodLogEntry? = null

        composeRule.setContent {
            NutriScattoTheme(darkTheme = false) {
                ScannerHomeScreen(
                    selectedTab = NutriTab.DIARY,
                    onSelectTab = {},
                    dailyGoal = DailyGoal(),
                    weeklyCalendarState = WeeklyCalendarState(
                        weekStartKey = yesterdayKey,
                        weekEndKey = DateUtils.todayDateKey(),
                        isCurrentWeek = true,
                        isPreviousWeek = false,
                        days = emptyList(),
                        completedDaysCount = 0,
                        trackedDaysCount = 1,
                        averageTrackedCalories = 510
                    ),
                    selectedDateKey = yesterdayKey,
                    selectedDateTotals = DailyTotals(510, 32.0, 54.0, 16.0),
                    selectedDateWaterGlasses = 0,
                    diaryEntries = listOf(pastEntry),
                    recentScans = emptyList(),
                    bannerMessage = null,
                    onTakePhotoClick = {},
                    onPickGalleryClick = {},
                    onWriteMealClick = {},
                    onWriteDiaryMealClick = {},
                    onSaveGoal = {},
                    onAddWaterGlass = {},
                    onRemoveWaterGlass = {},
                    onSelectDate = {},
                    onPrevWeekClick = {},
                    onNextWeekClick = {},
                    onJumpToTodayClick = {},
                    onUpdateDiaryEntry = { _, _ -> },
                    onRemoveDiaryEntry = {},
                    onCopyDiaryEntryToToday = { copiedEntry = it },
                    onOpenRecentScan = {},
                    onRemoveRecentScan = {},
                    onDismissBanner = {}
                )
            }
        }

        composeRule.onNodeWithTag("copy_diary_entry_42").assertIsDisplayed()
        composeRule.onNodeWithTag("copy_diary_entry_42").performClick()
        org.junit.Assert.assertEquals(pastEntry, copiedEntry)
        composeRule.onNodeWithTag("diary_copied_banner").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h1600dp")
    fun recentScansAndDiaryCardsShowOnlyCaloriesAndCalendarIsDecluttered() {
        val todayKey = DateUtils.todayDateKey()
        val sampleScan = FoodAnalysisResult(
            id = "scan-1",
            timestampMs = 1L,
            photo = null,
            foodName = "Pasta al pomodoro",
            category = "Primi piatti",
            servingDescription = "1 piatto",
            servingWeightOrVolume = 250,
            servingUnit = "g",
            nutrition = NutritionValues(
                caloriesKcal = 420,
                proteinGrams = 14.0,
                carbsGrams = 72.0,
                fatGrams = 8.0,
                sugarsGrams = 6.0,
                saturatedFatGrams = 1.5,
                fiberGrams = 4.0,
                sodiumMg = 380,
                cholesterolMg = 0
            ),
            healthScore = 76,
            nutriGrade = NutriGrade.B,
            healthVerdict = "Consumo moderato",
            healthSummary = "Pasto equilibrato",
            pros = emptyList(),
            cons = emptyList(),
            keyMicronutrients = emptyList(),
            ingredients = emptyList(),
            allergens = emptyList(),
            nutritionAdvice = "",
            healthierAlternative = "",
            confidenceLevel = "Alta"
        )
        val sampleEntry = FoodLogEntry(
            id = 1L,
            dateKey = todayKey,
            timestampMs = 1L,
            foodName = "Insalata con pollo",
            category = "Secondi",
            servingLabel = "1 porzione (300 g)",
            portionMultiplier = 1.0,
            caloriesKcal = 550,
            proteinGrams = 38.0,
            carbsGrams = 12.0,
            fatGrams = 22.0,
            healthScore = 88,
            nutriGrade = NutriGrade.A,
            thumbnailPath = null
        )

        composeRule.setContent {
            NutriScattoTheme(darkTheme = false) {
                var selectedTab by remember { mutableStateOf(NutriTab.HOME) }

                ScannerHomeScreen(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    dailyGoal = DailyGoal(),
                    weeklyCalendarState = WeeklyCalendarState(
                        weekStartKey = todayKey,
                        weekEndKey = todayKey,
                        isCurrentWeek = true,
                        isPreviousWeek = false,
                        days = emptyList(),
                        completedDaysCount = 2,
                        trackedDaysCount = 3,
                        averageTrackedCalories = 1850
                    ),
                    selectedDateKey = todayKey,
                    selectedDateTotals = DailyTotals(),
                    selectedDateWaterGlasses = 0,
                    diaryEntries = listOf(sampleEntry),
                    recentScans = listOf(sampleScan),
                    bannerMessage = null,
                    onTakePhotoClick = {},
                    onPickGalleryClick = {},
                    onWriteMealClick = {},
                    onWriteDiaryMealClick = {},
                    onSaveGoal = {},
                    onAddWaterGlass = {},
                    onRemoveWaterGlass = {},
                    onSelectDate = {},
                    onPrevWeekClick = {},
                    onNextWeekClick = {},
                    onJumpToTodayClick = {},
                    onUpdateDiaryEntry = { _, _ -> },
                    onRemoveDiaryEntry = {},
                    onOpenRecentScan = {},
                    onRemoveRecentScan = {},
                    onDismissBanner = {}
                )
            }
        }

        // Home: recent scan shows food name + kcal, no verdict
        composeRule.onNodeWithText("Pasta al pomodoro").assertIsDisplayed()
        composeRule.onNodeWithText("420 kcal").assertIsDisplayed()
        composeRule.onNodeWithText("Consumo moderato", substring = true).assertDoesNotExist()

        // Diary: calendar has no summary row and no legend
        composeRule.onNodeWithTag("nav_tab_diary").performClick()
        composeRule.onNodeWithText("2/7 obiettivi").assertDoesNotExist()
        composeRule.onNodeWithText("Media 1850 kcal").assertDoesNotExist()
        composeRule.onNodeWithText("Centrato").assertDoesNotExist()
        composeRule.onNodeWithText("Parziale").assertDoesNotExist()
        composeRule.onNodeWithText("Oltre target").assertDoesNotExist()
        composeRule.onNodeWithText("Acqua ok").assertDoesNotExist()

        // Diary: meal card shows food name + kcal only, no serving label, no macros, no edit button
        composeRule.onNodeWithText("Insalata con pollo").assertIsDisplayed()
        composeRule.onNodeWithText("550 kcal").assertIsDisplayed()
        composeRule.onNodeWithText("1 porzione (300 g)", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("P 38g", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("edit_diary_entry_1").assertDoesNotExist()
        composeRule.onNodeWithTag("copy_diary_entry_1").assertDoesNotExist()
        composeRule.onNodeWithTag("delete_diary_entry_1").assertIsDisplayed()
    }
}
