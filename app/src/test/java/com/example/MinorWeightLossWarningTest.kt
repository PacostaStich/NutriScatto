package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.model.DailyGoal
import com.example.model.GoalCalculator
import com.example.model.WeightGoal
import com.example.ui.screens.GoalsTabContent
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class MinorWeightLossWarningTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun requiresMinorWeightLossWarningEvaluatesAgeAndGoalBoundaries() {
        assertTrue(GoalCalculator.requiresMinorWeightLossWarning(14, WeightGoal.LOSE))
        assertTrue(GoalCalculator.requiresMinorWeightLossWarning(16, WeightGoal.LOSE))
        assertTrue(GoalCalculator.requiresMinorWeightLossWarning(17, WeightGoal.LOSE))
        assertTrue(GoalCalculator.requiresMinorWeightLossWarning(12, WeightGoal.LOSE))

        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(18, WeightGoal.LOSE))
        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(30, WeightGoal.LOSE))
        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(0, WeightGoal.LOSE))
        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(null, WeightGoal.LOSE))

        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(16, WeightGoal.MAINTAIN))
        assertFalse(GoalCalculator.requiresMinorWeightLossWarning(16, WeightGoal.GAIN))
    }

    @Test
    fun inlineBannerShowsOnlyForMinorsSelectingWeightLoss() {
        composeRule.setContent {
            NutriScattoTheme {
                GoalsTabContent(
                    currentGoal = DailyGoal(ageYears = 25, weightGoal = WeightGoal.MAINTAIN),
                    topInset = 0.dp,
                    bottomInset = 0.dp,
                    onSaveGoal = {}
                )
            }
        }

        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertDoesNotExist()

        composeRule.onNodeWithTag("age_input").performTextClearance()
        composeRule.onNodeWithTag("age_input").performTextInput("16")
        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertDoesNotExist()

        composeRule.onNodeWithTag("weight_goal_lose").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("weight_goal_maintain").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertDoesNotExist()

        composeRule.onNodeWithTag("weight_goal_lose").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("age_input").performTextClearance()
        composeRule.onNodeWithTag("age_input").performTextInput("18")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertDoesNotExist()
    }

    @Test
    fun savingAsMinorWithWeightLossShowsDialogAndAllowsSwitchingToMaintainOrConfirming() {
        var savedGoal: DailyGoal? = null

        composeRule.setContent {
            NutriScattoTheme {
                GoalsTabContent(
                    currentGoal = DailyGoal(ageYears = 16, weightGoal = WeightGoal.LOSE),
                    topInset = 0.dp,
                    bottomInset = 0.dp,
                    onSaveGoal = { savedGoal = it }
                )
            }
        }

        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertIsDisplayed()

        // Scroll LazyColumn to save button and click it
        composeRule.onNode(
            androidx.compose.ui.test.hasScrollAction()
        ).performScrollToNode(hasTestTag("save_goals_button"))
        composeRule.onNodeWithTag("save_goals_button").performClick()
        composeRule.waitForIdle()

        // Dialog intercepts save
        assertNull(savedGoal)
        composeRule.onNodeWithTag("minor_weight_loss_warning_dialog").assertIsDisplayed()

        // Confirm saving anyway
        composeRule.onNodeWithTag("minor_warning_confirm_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(WeightGoal.LOSE, savedGoal?.weightGoal)
        assertEquals(16, savedGoal?.ageYears)
        composeRule.onNodeWithTag("minor_weight_loss_warning_dialog").assertDoesNotExist()
    }

    @Test
    fun dialogSwitchToMaintainUpdatesGoalWithoutSavingImmediately() {
        var savedGoal: DailyGoal? = null

        composeRule.setContent {
            NutriScattoTheme {
                GoalsTabContent(
                    currentGoal = DailyGoal(ageYears = 15, weightGoal = WeightGoal.LOSE),
                    topInset = 0.dp,
                    bottomInset = 0.dp,
                    onSaveGoal = { savedGoal = it }
                )
            }
        }

        composeRule.onNode(
            androidx.compose.ui.test.hasScrollAction()
        ).performScrollToNode(hasTestTag("save_goals_button"))
        composeRule.onNodeWithTag("save_goals_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("minor_warning_switch_maintain_button").performClick()
        composeRule.waitForIdle()

        assertNull(savedGoal)
        composeRule.onNodeWithTag("minor_weight_loss_warning_dialog").assertDoesNotExist()

        // Now tapping save should save directly with MAINTAIN and no dialog
        composeRule.onNodeWithTag("save_goals_button").performClick()
        composeRule.waitForIdle()

        assertEquals(WeightGoal.MAINTAIN, savedGoal?.weightGoal)
        composeRule.onNodeWithTag("minor_weight_loss_warning_dialog").assertDoesNotExist()
    }

    @Test
    fun savingAsAdultWithWeightLossSavesDirectlyWithoutDialog() {
        var savedGoal: DailyGoal? = null

        composeRule.setContent {
            NutriScattoTheme {
                GoalsTabContent(
                    currentGoal = DailyGoal(ageYears = 18, weightGoal = WeightGoal.LOSE),
                    topInset = 0.dp,
                    bottomInset = 0.dp,
                    onSaveGoal = { savedGoal = it }
                )
            }
        }

        composeRule.onNodeWithTag("minor_weight_loss_warning_banner").assertDoesNotExist()

        composeRule.onNode(
            androidx.compose.ui.test.hasScrollAction()
        ).performScrollToNode(hasTestTag("save_goals_button"))
        composeRule.onNodeWithTag("save_goals_button").performClick()
        composeRule.waitForIdle()

        assertEquals(WeightGoal.LOSE, savedGoal?.weightGoal)
        assertEquals(18, savedGoal?.ageYears)
        composeRule.onNodeWithTag("minor_weight_loss_warning_dialog").assertDoesNotExist()
    }
}
