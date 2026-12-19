package com.example

import com.example.util.MorningReminderManager
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class MorningReminderScheduleTest {

    private fun calendarOf(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        hourOfDay: Int,
        minute: Int,
        second: Int = 0
    ): Calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, dayOfMonth)
        set(Calendar.HOUR_OF_DAY, hourOfDay)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, second)
        set(Calendar.MILLISECOND, 0)
    }

    private fun assertCalendarEquals(expected: Calendar, actualMillis: Long) {
        val actual = Calendar.getInstance().apply { timeInMillis = actualMillis }
        assertEquals("year", expected.get(Calendar.YEAR), actual.get(Calendar.YEAR))
        assertEquals("month", expected.get(Calendar.MONTH), actual.get(Calendar.MONTH))
        assertEquals("day", expected.get(Calendar.DAY_OF_MONTH), actual.get(Calendar.DAY_OF_MONTH))
        assertEquals("hour", expected.get(Calendar.HOUR_OF_DAY), actual.get(Calendar.HOUR_OF_DAY))
        assertEquals("minute", expected.get(Calendar.MINUTE), actual.get(Calendar.MINUTE))
        assertEquals("second", expected.get(Calendar.SECOND), actual.get(Calendar.SECOND))
        assertEquals("millis", 0, actual.get(Calendar.MILLISECOND))
    }

    @Test
    fun `weekday before 7 schedules same day at 7`() {
        // Wednesday 2026-12-16 06:15
        val now = calendarOf(2026, Calendar.DECEMBER, 16, 6, 15)
        val expected = calendarOf(2026, Calendar.DECEMBER, 16, 7, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `weekday at 7 schedules next weekday at 7`() {
        // Wednesday 2026-12-16 07:00
        val now = calendarOf(2026, Calendar.DECEMBER, 16, 7, 0)
        val expected = calendarOf(2026, Calendar.DECEMBER, 17, 7, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `friday after 7 schedules saturday at 9`() {
        // Friday 2026-12-18 07:30
        val now = calendarOf(2026, Calendar.DECEMBER, 18, 7, 30)
        val expected = calendarOf(2026, Calendar.DECEMBER, 19, 9, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `saturday before 9 schedules saturday at 9`() {
        // Saturday 2026-12-19 08:00
        val now = calendarOf(2026, Calendar.DECEMBER, 19, 8, 0)
        val expected = calendarOf(2026, Calendar.DECEMBER, 19, 9, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `saturday after 9 schedules sunday at 9`() {
        // Saturday 2026-12-19 09:05
        val now = calendarOf(2026, Calendar.DECEMBER, 19, 9, 5)
        val expected = calendarOf(2026, Calendar.DECEMBER, 20, 9, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `sunday after 9 schedules monday at 7`() {
        // Sunday 2026-12-20 10:00
        val now = calendarOf(2026, Calendar.DECEMBER, 20, 10, 0)
        val expected = calendarOf(2026, Calendar.DECEMBER, 21, 7, 0)
        assertCalendarEquals(expected, MorningReminderManager.computeNextTriggerMillis(now))
    }

    @Test
    fun `afterToday on friday early morning schedules saturday at 9`() {
        // Friday 2026-12-18 06:59
        val now = calendarOf(2026, Calendar.DECEMBER, 18, 6, 59)
        val expected = calendarOf(2026, Calendar.DECEMBER, 19, 9, 0)
        assertCalendarEquals(
            expected,
            MorningReminderManager.computeNextTriggerMillis(now, afterToday = true)
        )
    }

    @Test
    fun `afterToday on sunday early morning schedules monday at 7`() {
        // Sunday 2026-12-20 08:59
        val now = calendarOf(2026, Calendar.DECEMBER, 20, 8, 59)
        val expected = calendarOf(2026, Calendar.DECEMBER, 21, 7, 0)
        assertCalendarEquals(
            expected,
            MorningReminderManager.computeNextTriggerMillis(now, afterToday = true)
        )
    }
}
