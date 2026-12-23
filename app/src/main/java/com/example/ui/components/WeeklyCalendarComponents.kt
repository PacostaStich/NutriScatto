package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyGoalStatus
import com.example.model.WeeklyCalendarState
import com.example.model.WeeklyDayState
import com.example.ui.theme.LocalNutriSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Composable
fun WeeklyCalendarCard(
    state: WeeklyCalendarState,
    onSelectDate: (String) -> Unit,
    onPrevWeekClick: () -> Unit,
    onNextWeekClick: () -> Unit,
    onJumpToTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rangeLabel = DateUtils.formatWeekRangeItalian(state.weekStartKey)
    val titleText = when {
        state.isCurrentWeek -> stringResource(R.string.weekly_current_week)
        state.isPreviousWeek -> stringResource(R.string.weekly_previous_week)
        else -> rangeLabel
    }
    val showRangeSubtitle = state.isCurrentWeek || state.isPreviousWeek

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_calendar_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showRangeSubtitle) {
                        Text(
                            text = rangeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!state.isCurrentWeek) {
                        Surface(
                            onClick = onJumpToTodayClick,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("weekly_jump_today_button")
                        ) {
                            Text(
                                text = stringResource(R.string.day_today),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onPrevWeekClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("weekly_prev_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_week),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onNextWeekClick,
                                enabled = state.canGoNextWeek,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("weekly_next_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_week),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7-day strip (Lun..Dom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.days.forEach { day ->
                    WeeklyDayCell(
                        day = day,
                        onClick = { onSelectDate(day.dateKey) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDayCell(
    day: WeeklyDayState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNutriSemanticColors.current
    val weekdayLabel = DateUtils.shortItalianWeekdayLabel(day.dayIndexFromMonday)
    val cellShape = RoundedCornerShape(14.dp)
    val cellBackground = if (day.isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    val cellBorder = if (day.isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    val contentAlpha = if (day.status == DailyGoalStatus.FUTURE) 0.42f else 1f
    val progressPercent = (day.progressFraction * 100f).roundToInt().coerceIn(0, 100)
    val statusDescription = when (day.status) {
        DailyGoalStatus.COMPLETED -> stringResource(R.string.weekly_status_completed)
        DailyGoalStatus.EXCEEDED -> stringResource(R.string.weekly_status_exceeded)
        DailyGoalStatus.IN_PROGRESS -> stringResource(R.string.weekly_status_in_progress, progressPercent)
        DailyGoalStatus.PARTIAL -> stringResource(R.string.weekly_status_partial, progressPercent)
        DailyGoalStatus.NO_DATA -> stringResource(R.string.weekly_status_no_data)
        DailyGoalStatus.FUTURE -> stringResource(R.string.weekly_status_future)
    }
    val dateDescription = DateUtils.formatShortItalianDate(day.dateKey)
    val waterDescription = if (day.hydrationGoalMet) {
        ", ${stringResource(R.string.weekly_status_water_met)}"
    } else {
        ""
    }
    val cellContentDescription = "$weekdayLabel $dateDescription, $statusDescription$waterDescription"

    Box(
        modifier = modifier
            .clip(cellShape)
            .background(cellBackground, cellShape)
            .then(
                if (cellBorder != null) {
                    Modifier.border(cellBorder, cellShape)
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = cellContentDescription
            }
            .clickable(enabled = day.isClickable, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp)
            .testTag("weekly_day_${day.dateKey}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = weekdayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (day.isToday || day.isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )

            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (day.isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )

            DayStatusIndicator(
                status = day.status,
                progressFraction = day.progressFraction
            )

            if (day.hydrationGoalMet) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(semantic.water)
                )
            } else {
                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun DayStatusIndicator(
    status: DailyGoalStatus,
    progressFraction: Float
) {
    val semantic = LocalNutriSemanticColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val errorContainerColor = MaterialTheme.colorScheme.errorContainer

    Box(
        modifier = Modifier.size(28.dp),
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            DailyGoalStatus.COMPLETED -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(semantic.gradeA),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = semantic.onGradeA,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DailyGoalStatus.EXCEEDED -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(errorContainerColor)
                        .border(1.5.dp, errorColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PriorityHigh,
                        contentDescription = null,
                        tint = errorColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            DailyGoalStatus.IN_PROGRESS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (progressFraction > 0f) {
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progressFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            DailyGoalStatus.PARTIAL -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (progressFraction > 0f) {
                        drawArc(
                            color = semantic.gradeC,
                            startAngle = -90f,
                            sweepAngle = 360f * progressFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            DailyGoalStatus.NO_DATA,
            DailyGoalStatus.FUTURE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 2.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }
    }
}
