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

        // Home tab: capture actions visible, no daily goal dashboard
        composeRule.onNodeWithTag("take_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_gallery_button").assertIsDisplayed()
        composeRule.onNodeWithTag("write_meal_button").assertIsDisplayed()
        composeRule.onNodeWithText("Obiettivo di oggi").assertDoesNotExist()

        // Switch to Diary tab: daily goal dashboard is shown here
        composeRule.onNodeWithTag("nav_tab_diary").performClick()
        composeRule.onNodeWithText("Obiettivo di oggi").assertIsDisplayed()
    }
}
