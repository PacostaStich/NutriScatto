package com.example.model

import com.example.util.DateUtils
import kotlin.math.roundToInt

enum class DailyGoalStatus {
    COMPLETED,
    EXCEEDED,
    IN_PROGRESS,
    PARTIAL,
    NO_DATA,
    FUTURE
}

data class DayLogAggregate(
    val dateKey: String,
    val totalCalories: Int,
    val entryCount: Int
)

data class WeeklyDayState(
    val dateKey: String,
    val dayIndexFromMonday: Int,
    val dayOfMonth: Int,
    val caloriesKcal: Int,
    val caloriesTarget: Int,
    val entryCount: Int,
    val waterGlasses: Int,
    val waterTarget: Int,
    val status: DailyGoalStatus,
    val isToday: Boolean,
    val isSelected: Boolean
) {
    val progressFraction: Float
        get() = (caloriesKcal.toFloat() / caloriesTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val hydrationGoalMet: Boolean
        get() = waterGlasses >= waterTarget.coerceAtLeast(1)

    val isClickable: Boolean
        get() = status != DailyGoalStatus.FUTURE
}

data class WeeklyCalendarState(
    val weekStartKey: String,
    val weekEndKey: String,
    val isCurrentWeek: Boolean,
    val isPreviousWeek: Boolean,
    val days: List<WeeklyDayState>,
    val completedDaysCount: Int,
    val trackedDaysCount: Int,
    val averageTrackedCalories: Int?
) {
    val canGoNextWeek: Boolean
        get() = !isCurrentWeek
}

object WeeklyCalendarEvaluator {
    const val MIN_COMPLETION_RATIO = 0.85
    const val MAX_COMPLETION_RATIO = 1.05

    fun evaluateDayStatus(
        dateKey: String,
        todayKey: String,
        caloriesKcal: Int,
        entryCount: Int,
        caloriesTarget: Int
    ): DailyGoalStatus {
        if (dateKey > todayKey) return DailyGoalStatus.FUTURE
        if (entryCount <= 0 && caloriesKcal <= 0) return DailyGoalStatus.NO_DATA

        val safeTarget = caloriesTarget.coerceAtLeast(1)
        val ratio = caloriesKcal.toDouble() / safeTarget.toDouble()

        return when {
            ratio > MAX_COMPLETION_RATIO -> DailyGoalStatus.EXCEEDED
            ratio >= MIN_COMPLETION_RATIO -> DailyGoalStatus.COMPLETED
            dateKey == todayKey -> DailyGoalStatus.IN_PROGRESS
            else -> DailyGoalStatus.PARTIAL
        }
    }

    fun buildWeekState(
        weekStartKey: String,
        selectedDateKey: String,
        todayKey: String,
        goal: DailyGoal,
        aggregatesByDate: Map<String, DayLogAggregate>,
        hydrationByDate: Map<String, Int>
    ): WeeklyCalendarState {
        val currentWeekStart = DateUtils.weekStartDateKey(todayKey)
        val previousWeekStart = DateUtils.shiftWeekStartKey(currentWeekStart, -1)
        val weekKeys = DateUtils.weekDateKeys(weekStartKey)
        val safeTarget = goal.caloriesTarget.coerceAtLeast(1)
        val safeWaterTarget = goal.waterGlassesTarget.coerceAtLeast(1)

        val days = weekKeys.mapIndexed { index, dateKey ->
            val aggregate = aggregatesByDate[dateKey]
            val calories = aggregate?.totalCalories ?: 0
            val entryCount = aggregate?.entryCount ?: 0
            val waterGlasses = hydrationByDate[dateKey] ?: 0
            val status = evaluateDayStatus(
                dateKey = dateKey,
                todayKey = todayKey,
                caloriesKcal = calories,
                entryCount = entryCount,
                caloriesTarget = safeTarget
            )
            WeeklyDayState(
                dateKey = dateKey,
                dayIndexFromMonday = index,
                dayOfMonth = DateUtils.dayOfMonthNumber(dateKey),
                caloriesKcal = calories,
                caloriesTarget = safeTarget,
                entryCount = entryCount,
                waterGlasses = waterGlasses,
                waterTarget = safeWaterTarget,
                status = status,
                isToday = dateKey == todayKey,
                isSelected = dateKey == selectedDateKey
            )
        }

        val completedDaysCount = days.count { it.status == DailyGoalStatus.COMPLETED }
        val trackedDays = days.filter {
            it.status != DailyGoalStatus.FUTURE && (it.entryCount > 0 || it.caloriesKcal > 0)
        }
        val averageTrackedCalories = if (trackedDays.isNotEmpty()) {
            trackedDays.map { it.caloriesKcal }.average().roundToInt()
        } else {
            null
        }

        return WeeklyCalendarState(
            weekStartKey = weekStartKey,
            weekEndKey = weekKeys.last(),
            isCurrentWeek = weekStartKey == currentWeekStart,
            isPreviousWeek = weekStartKey == previousWeekStart,
            days = days,
            completedDaysCount = completedDaysCount,
            trackedDaysCount = trackedDays.size,
            averageTrackedCalories = averageTrackedCalories
        )
    }
}
