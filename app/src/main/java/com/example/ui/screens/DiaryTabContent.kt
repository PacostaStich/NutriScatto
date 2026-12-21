package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyGoal
import com.example.model.DailyTotals
import com.example.model.FoodLogEntry
import com.example.model.WeeklyCalendarState
import com.example.ui.components.DailyGoalDashboardCard
import com.example.ui.components.FoodLogEntryCard
import com.example.ui.components.HydrationCounterCard
import com.example.ui.components.WeeklyCalendarCard
import com.example.ui.components.verticalScrollEdgeFade
import com.example.util.DateUtils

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
    onRemoveDiaryEntry: (Long) -> Unit
) {
    val isToday = DateUtils.isToday(selectedDateKey)
    val dayLabel = when {
        isToday -> stringResource(R.string.day_today)
        DateUtils.isYesterday(selectedDateKey) -> stringResource(R.string.day_yesterday)
        else -> DateUtils.formatShortItalianDate(selectedDateKey)
    }

    val listState = rememberLazyListState()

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
                    bottomFadeHeight = 44.dp,
                    topInsetPadding = topInset,
                    bottomInsetPadding = bottomInset
                ),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topInset + 16.dp,
                bottom = bottomInset + 20.dp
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
                    waterGlasses = waterGlasses,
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
            }

            if (diaryEntries.isNotEmpty()) {
                items(diaryEntries, key = { "diary_${it.id}" }) { entry ->
                    FoodLogEntryCard(
                        entry = entry,
                        onDelete = { onRemoveDiaryEntry(entry.id) }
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
