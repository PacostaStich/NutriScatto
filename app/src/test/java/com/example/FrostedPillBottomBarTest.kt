package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.ui.components.NutriFrostedPillBottomBar
import com.example.ui.screens.NutriTab
import com.example.ui.theme.NutriScattoTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FrostedPillBottomBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tabsDisplayLabelsAndSwitchSelection() {
        val selectedHistory = mutableListOf<NutriTab>()

        composeRule.setContent {
            NutriScattoTheme(darkTheme = false) {
                var selectedTab by remember { mutableStateOf(NutriTab.HOME) }
                val hazeState = remember { HazeState() }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .hazeSource(hazeState)
                    )
                    NutriFrostedPillBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = {
                            selectedHistory.add(it)
                            selectedTab = it
                        },
                        hazeState = hazeState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_diary").assertIsDisplayed().assertIsNotSelected()
        composeRule.onNodeWithTag("nav_tab_goals").assertIsDisplayed().assertIsNotSelected()

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Diario").assertIsDisplayed()
        composeRule.onNodeWithText("Obiettivi").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_diary").performClick()
        composeRule.onNodeWithTag("nav_tab_diary").assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_home").assertIsNotSelected()

        composeRule.onNodeWithTag("nav_tab_goals").performClick()
        composeRule.onNodeWithTag("nav_tab_goals").assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_diary").assertIsNotSelected()

        assertEquals(listOf(NutriTab.DIARY, NutriTab.GOALS), selectedHistory)
    }

    @Test
    fun rendersInDarkThemeWithHazeSource() {
        composeRule.setContent {
            NutriScattoTheme(darkTheme = true) {
                val hazeState = remember { HazeState() }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .hazeSource(hazeState)
                    )
                    NutriFrostedPillBottomBar(
                        selectedTab = NutriTab.DIARY,
                        onSelectTab = {},
                        hazeState = hazeState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("nav_tab_diary").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed().assertIsNotSelected()
        composeRule.onNodeWithTag("nav_tab_goals").assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun draggingFromActiveTabSwitchesOnlyOnRelease() {
        val selectedHistory = mutableListOf<NutriTab>()

        composeRule.setContent {
            NutriScattoTheme(darkTheme = false) {
                var selectedTab by remember { mutableStateOf(NutriTab.HOME) }
                val hazeState = remember { HazeState() }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .hazeSource(hazeState)
                    )
                    NutriFrostedPillBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = {
                            selectedHistory.add(it)
                            selectedTab = it
                        },
                        hazeState = hazeState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Start dragging on active HOME tab (left sixth) across DIARY to GOALS (right sixth)
        composeRule.onNodeWithTag("nav_pill_track").performTouchInput {
            down(Offset(width * 0.16f, centerY))
            moveTo(Offset(width * 0.50f, centerY))
            moveTo(Offset(width * 0.84f, centerY))
        }
        composeRule.waitForIdle()

        // While finger is still down, selected tab must NOT have changed yet
        assertEquals(emptyList<NutriTab>(), selectedHistory)
        composeRule.onNodeWithTag("nav_tab_home").assertIsSelected()

        // Release finger -> switches directly to GOALS
        composeRule.onNodeWithTag("nav_pill_track").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        assertEquals(listOf(NutriTab.GOALS), selectedHistory)
        composeRule.onNodeWithTag("nav_tab_goals").assertIsSelected()
    }
}
