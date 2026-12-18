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
        return display.format(parsed)
    }
}
