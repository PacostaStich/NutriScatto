package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.DiaryEntryEditDraft
import com.example.model.FoodLogEntry
import com.example.model.WeeklyCalendarState
import com.example.ui.components.DailyGoalDashboardCard
import com.example.ui.components.EditDiaryMealSheet
import com.example.ui.components.FoodLogEntryCard
import com.example.ui.components.HydrationCounterCard
import com.example.ui.components.WeeklyCalendarCard
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.rememberReducedMotion
import com.example.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun DiaryTabContent(
    dailyGoal: DailyGoal,
    weeklyCalendarState: WeeklyCalendarState,
    selectedDateKey: String,
    selectedDateTotals: DailyTotals,
    waterGlasses: Int,
    diaryEntries: List<FoodLogEntry>,
    topInset: Dp,
    bottomInset: Dp,
    onEditGoalClick: () -> Unit,
    onAddWaterGlass: () -> Unit,
    onRemoveWaterGlass: () -> Unit,
    onSelectDate: (String) -> Unit,
    onPrevWeekClick: () -> Unit,
    onNextWeekClick: () -> Unit,
    onJumpToTodayClick: () -> Unit,
    onWriteMealClick: () -> Unit,
    onUpdateDiaryEntry: (FoodLogEntry, DiaryEntryEditDraft) -> Unit,
    onRemoveDiaryEntry: (Long) -> Unit,
    onCopyDiaryEntryToToday: (FoodLogEntry) -> Unit
) {
    val semantic = LocalNutriSemanticColors.current
    val reducedMotion = rememberReducedMotion()
    val isToday = DateUtils.isToday(selectedDateKey)
    val dayLabel = when {
        isToday -> stringResource(R.string.day_today)
        DateUtils.isYesterday(selectedDateKey) -> stringResource(R.string.day_yesterday)
        else -> DateUtils.formatShortItalianDate(selectedDateKey)
    }

    val listState = rememberLazyListState()
    var editingEntry by remember { mutableStateOf<FoodLogEntry?>(null) }
    var copiedMealName by remember { mutableStateOf<String?>(null) }
    var copiedMealEventId by remember { mutableIntStateOf(0) }

    LaunchedEffect(copiedMealEventId) {
        if (copiedMealEventId > 0) {
            delay(2500L)
            copiedMealName = null
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScrollEdgeFade(
                    listState = listState,
                    topFadeHeight = 36.dp,
                    bottomFadeHeight = 20.dp,
                    topInsetPadding = topInset,
                    bottomInsetPadding = 0.dp
                ),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topInset + 16.dp,
                bottom = bottomInset + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "diary_tab_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.diary_tab_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            item(key = "weekly_calendar") {
                WeeklyCalendarCard(
                    state = weeklyCalendarState,
                    onSelectDate = onSelectDate,
                    onPrevWeekClick = onPrevWeekClick,
                    onNextWeekClick = onNextWeekClick,
                    onJumpToTodayClick = onJumpToTodayClick
                )
            }

            item(key = "daily_goal_dashboard") {
                DailyGoalDashboardCard(
                    goal = dailyGoal,
                    totals = selectedDateTotals,
                    isToday = isToday,
                    onEditGoalClick = onEditGoalClick,
                    selectedDayLabel = dayLabel
                )
            }

            item(key = "diary_hydration") {
                HydrationCounterCard(
                    glassesCount = waterGlasses,
                    targetGlasses = dailyGoal.waterGlassesTarget,
                    reminderEnabled = dailyGoal.hydrationReminderEnabled,
                    reminderIntervalMinutes = dailyGoal.hydrationReminderIntervalMinutes,
                    onDecrement = onRemoveWaterGlass,
                    onIncrement = onAddWaterGlass,
                    onOpenSettings = onEditGoalClick
                )
            }

            item(key = "meals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.diary_meals_section_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (diaryEntries.isNotEmpty()) {
                            Text(
                                text = if (diaryEntries.size == 1) {
                                    stringResource(R.string.diary_single_entry)
                                } else {
                                    stringResource(R.string.diary_entries_count, diaryEntries.size)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onWriteMealClick,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("diary_write_meal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = stringResource(R.string.cd_write_meal_icon),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_write_meal_diary),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (diaryEntries.isNotEmpty()) {
                items(diaryEntries, key = { "diary_${it.id}" }) { entry ->
                    FoodLogEntryCard(
                        entry = entry,
                        onEdit = { editingEntry = entry },
                        onDelete = { onRemoveDiaryEntry(entry.id) },
                        onCopyToToday = if (!isToday) {
                            {
                                onCopyDiaryEntryToToday(entry)
                                copiedMealName = entry.foodName
                                copiedMealEventId += 1
                            }
                        } else {
                            null
                        }
                    )
                }
            } else {
                item(key = "diary_empty") {
                    EmptyDiaryCard()
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        AnimatedVisibility(
            visible = copiedMealName != null,
            enter = if (reducedMotion) EnterTransition.None else fadeIn() + slideInVertically { it / 2 },
            exit = if (reducedMotion) ExitTransition.None else fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 8.dp)
                .widthIn(max = 560.dp)
        ) {
            val mealName = copiedMealName.orEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_copied_banner"),
                shape = RoundedCornerShape(16.dp),
                color = semantic.positiveSurface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = semantic.gradeA,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.diary_copied_to_today_confirmation,
                            mealName
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.onPositiveSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    editingEntry?.let { entry ->
        EditDiaryMealSheet(
            entry = entry,
            onSave = { draft ->
                onUpdateDiaryEntry(entry, draft)
                editingEntry = null
            },
            onDismiss = { editingEntry = null }
        )
    }
}

@Composable
private fun EmptyDiaryCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.diary_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.diary_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
