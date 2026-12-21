package com.example

import com.example.model.DailyGoal
import com.example.model.DailyGoalStatus
import com.example.model.DayLogAggregate
import com.example.model.WeeklyCalendarEvaluator
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyCalendarTest {

    @Test
    fun weekStartDateKey_returnsMondayForMondayWednesdaySunday() {
        assertEquals("2026-12-21", DateUtils.weekStartDateKey("2026-12-21")) // Mon
        assertEquals("2026-12-21", DateUtils.weekStartDateKey("2026-12-23")) // Wed
        assertEquals("2026-12-21", DateUtils.weekStartDateKey("2026-12-27")) // Sun
    }

    @Test
    fun weekStartDateKey_handlesMonthAndYearBoundaries() {
        assertEquals("2025-12-29", DateUtils.weekStartDateKey("2026-01-01")) // Thu across year boundary
        assertEquals("2026-11-30", DateUtils.weekStartDateKey("2026-12-03")) // Thu across month boundary
    }

    @Test
    fun weekDateKeys_andShiftWeekStartKey_produceSevenConsecutiveDays() {
        val keys = DateUtils.weekDateKeys("2026-12-21")
        assertEquals(7, keys.size)
        assertEquals("2026-12-21", keys.first())
        assertEquals("2026-12-27", keys.last())
        assertEquals("2026-12-14", DateUtils.shiftWeekStartKey("2026-12-21", -1))
        assertEquals("2026-12-28", DateUtils.shiftWeekStartKey("2026-12-21", 1))
    }

    @Test
    fun formatWeekRangeItalian_formatsSameMonthCrossMonthAndDifferentYear() {
        assertEquals(
            "21–27 dic",
            DateUtils.formatWeekRangeItalian("2026-12-21", referenceTodayKey = "2026-12-21")
        )
        assertEquals(
            "30 nov – 6 dic",
            DateUtils.formatWeekRangeItalian("2026-11-30", referenceTodayKey = "2026-12-21")
        )
        assertEquals(
            "29 dic 2025 – 4 gen 2026",
            DateUtils.formatWeekRangeItalian("2025-12-29", referenceTodayKey = "2026-12-21")
        )
        assertEquals(
            "15–21 dic 2025",
            DateUtils.formatWeekRangeItalian("2025-12-15", referenceTodayKey = "2026-12-21")
        )
    }

    @Test
    fun evaluateDayStatus_coversAllSixStates() {
        val today = "2026-12-23"
        val target = 2000

        assertEquals(
            DailyGoalStatus.FUTURE,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-24", today, 2000, 3, target)
        )
        assertEquals(
            DailyGoalStatus.NO_DATA,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-22", today, 0, 0, target)
        )
        assertEquals(
            DailyGoalStatus.COMPLETED,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-21", today, 1700, 3, target) // 85%
        )
        assertEquals(
            DailyGoalStatus.COMPLETED,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-21", today, 2000, 3, target) // 100%
        )
        assertEquals(
            DailyGoalStatus.COMPLETED,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-21", today, 2100, 3, target) // 105%
        )
        assertEquals(
            DailyGoalStatus.EXCEEDED,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-21", today, 2101, 3, target) // >105%
        )
        assertEquals(
            DailyGoalStatus.IN_PROGRESS,
            WeeklyCalendarEvaluator.evaluateDayStatus(today, today, 900, 2, target)
        )
        assertEquals(
            DailyGoalStatus.PARTIAL,
            WeeklyCalendarEvaluator.evaluateDayStatus("2026-12-22", today, 900, 2, target)
        )
    }

    @Test
    fun buildWeekState_computesSummaryHydrationAndFlags() {
        val goal = DailyGoal(caloriesTarget = 2000, waterGlassesTarget = 8)
        val aggregates = mapOf(
            "2026-12-21" to DayLogAggregate("2026-12-21", totalCalories = 1900, entryCount = 3), // COMPLETED
            "2026-12-22" to DayLogAggregate("2026-12-22", totalCalories = 2300, entryCount = 4), // EXCEEDED
            "2026-12-23" to DayLogAggregate("2026-12-23", totalCalories = 800, entryCount = 1)   // IN_PROGRESS
        )
        val hydration = mapOf(
            "2026-12-21" to 8,
            "2026-12-22" to 5
        )

        val state = WeeklyCalendarEvaluator.buildWeekState(
            weekStartKey = "2026-12-21",
            selectedDateKey = "2026-12-23",
            todayKey = "2026-12-23",
            goal = goal,
            aggregatesByDate = aggregates,
            hydrationByDate = hydration
        )

        assertTrue(state.isCurrentWeek)
        assertFalse(state.isPreviousWeek)
        assertFalse(state.canGoNextWeek)
        assertEquals("2026-12-21", state.weekStartKey)
        assertEquals("2026-12-27", state.weekEndKey)
        assertEquals(1, state.completedDaysCount)
        assertEquals(3, state.trackedDaysCount)
        assertEquals(1667, state.averageTrackedCalories) // (1900 + 2300 + 800) / 3 = 1666.67

        assertTrue(state.days[0].hydrationGoalMet)
        assertFalse(state.days[1].hydrationGoalMet)
        assertEquals(DailyGoalStatus.COMPLETED, state.days[0].status)
        assertEquals(DailyGoalStatus.EXCEEDED, state.days[1].status)
        assertEquals(DailyGoalStatus.IN_PROGRESS, state.days[2].status)
        assertTrue(state.days[2].isToday)
        assertTrue(state.days[2].isSelected)
        assertEquals(DailyGoalStatus.FUTURE, state.days[3].status)
        assertFalse(state.days[3].isClickable)
    }

    @Test
    fun buildWeekState_previousWeekAndMondayReset() {
        val goal = DailyGoal(caloriesTarget = 2000, waterGlassesTarget = 8)
        val prevAggregates = mapOf(
            "2026-12-14" to DayLogAggregate("2026-12-14", totalCalories = 2000, entryCount = 3),
            "2026-12-20" to DayLogAggregate("2026-12-20", totalCalories = 1850, entryCount = 3)
        )

        val prevWeek = WeeklyCalendarEvaluator.buildWeekState(
            weekStartKey = "2026-12-14",
            selectedDateKey = "2026-12-20",
            todayKey = "2026-12-21",
            goal = goal,
            aggregatesByDate = prevAggregates,
            hydrationByDate = emptyMap()
        )
        assertFalse(prevWeek.isCurrentWeek)
        assertTrue(prevWeek.isPreviousWeek)
        assertTrue(prevWeek.canGoNextWeek)
        assertEquals(2, prevWeek.completedDaysCount)

        // Monday rollover: new week starts at 0/7 without losing previous week data
        val newWeek = WeeklyCalendarEvaluator.buildWeekState(
            weekStartKey = "2026-12-21",
            selectedDateKey = "2026-12-21",
            todayKey = "2026-12-21",
            goal = goal,
            aggregatesByDate = prevAggregates,
            hydrationByDate = emptyMap()
        )
        assertTrue(newWeek.isCurrentWeek)
        assertEquals(0, newWeek.completedDaysCount)
        assertEquals(0, newWeek.trackedDaysCount)
        assertNull(newWeek.averageTrackedCalories)
        assertEquals(DailyGoalStatus.NO_DATA, newWeek.days[0].status)
    }
}
