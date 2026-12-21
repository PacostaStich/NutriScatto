package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {

    private const val KEY_PATTERN = "yyyy-MM-dd"

    fun todayDateKey(): String {
        val formatter = SimpleDateFormat(KEY_PATTERN, Locale.US)
        return formatter.format(Calendar.getInstance().time)
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val parser = SimpleDateFormat(KEY_PATTERN, Locale.US)
        val parsed = parser.parse(dateKey) ?: return todayDateKey()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return parser.format(cal.time)
    }

    fun isToday(dateKey: String): Boolean = dateKey == todayDateKey()

    fun isYesterday(dateKey: String): Boolean = dateKey == shiftDateKey(todayDateKey(), -1)

    fun formatShortItalianDate(dateKey: String): String {
        val parser = SimpleDateFormat(KEY_PATTERN, Locale.US)
        val parsed = parser.parse(dateKey) ?: return dateKey
        val display = SimpleDateFormat("d MMM", Locale.ITALIAN)
        return display.format(parsed).trimEnd('.')
    }

    fun weekStartDateKey(dateKey: String): String {
        val parser = SimpleDateFormat(KEY_PATTERN, Locale.US)
        val parsed = parser.parse(dateKey) ?: return todayDateKey()
        val cal = Calendar.getInstance().apply {
            time = parsed
            val dow = get(Calendar.DAY_OF_WEEK)
            val deltaToMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
            add(Calendar.DAY_OF_YEAR, deltaToMonday)
        }
        return parser.format(cal.time)
    }

    fun weekDateKeys(weekStartDateKey: String): List<String> =
        (0..6).map { offset -> shiftDateKey(weekStartDateKey, offset) }

    fun shiftWeekStartKey(weekStartDateKey: String, deltaWeeks: Int): String =
        shiftDateKey(weekStartDateKey, deltaWeeks * 7)

    fun dayOfMonthNumber(dateKey: String): Int {
        val parser = SimpleDateFormat(KEY_PATTERN, Locale.US)
        val parsed = parser.parse(dateKey) ?: return 1
        val cal = Calendar.getInstance().apply { time = parsed }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun shortItalianWeekdayLabel(dayIndexFromMonday: Int): String = when (dayIndexFromMonday) {
        0 -> "Lun"
        1 -> "Mar"
        2 -> "Mer"
        3 -> "Gio"
        4 -> "Ven"
        5 -> "Sab"
        6 -> "Dom"
        else -> ""
    }

    fun formatWeekRangeItalian(
        weekStartDateKey: String,
        referenceTodayKey: String = todayDateKey()
    ): String {
        val parser = SimpleDateFormat(KEY_PATTERN, Locale.US)
        val startDate = parser.parse(weekStartDateKey) ?: return weekStartDateKey
        val endDate = parser.parse(shiftDateKey(weekStartDateKey, 6)) ?: startDate
        val refDate = parser.parse(referenceTodayKey) ?: startDate

        val startCal = Calendar.getInstance().apply { time = startDate }
        val endCal = Calendar.getInstance().apply { time = endDate }
        val refCal = Calendar.getInstance().apply { time = refDate }

        val monthFormatter = SimpleDateFormat("MMM", Locale.ITALIAN)
        val startDay = startCal.get(Calendar.DAY_OF_MONTH)
        val endDay = endCal.get(Calendar.DAY_OF_MONTH)
        val startMonth = monthFormatter.format(startDate).trimEnd('.')
        val endMonth = monthFormatter.format(endDate).trimEnd('.')
        val startYear = startCal.get(Calendar.YEAR)
        val endYear = endCal.get(Calendar.YEAR)
        val refYear = refCal.get(Calendar.YEAR)

        return when {
            startYear != endYear -> {
                if (endYear != refYear || startYear != refYear) {
                    "$startDay $startMonth $startYear – $endDay $endMonth $endYear"
                } else {
                    "$startDay $startMonth – $endDay $endMonth"
                }
            }
            startMonth == endMonth -> {
                if (endYear != refYear) {
                    "$startDay–$endDay $endMonth $endYear"
                } else {
                    "$startDay–$endDay $endMonth"
                }
            }
            else -> {
                if (endYear != refYear) {
                    "$startDay $startMonth – $endDay $endMonth $endYear"
                } else {
                    "$startDay $startMonth – $endDay $endMonth"
                }
            }
        }
    }
}
