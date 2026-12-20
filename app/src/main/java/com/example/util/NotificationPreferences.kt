package com.example.util

import android.content.Context

object NotificationPreferences {
    private const val PREFS_NAME = "nutriscatto_prefs"
    private const val KEY_NOTIFICATION_ONBOARDING_SHOWN = "notification_onboarding_shown"
    private const val KEY_MORNING_REMINDER_ENABLED = "morning_reminder_enabled"
    private const val KEY_LAST_MORNING_NOTIFICATION_DATE = "last_morning_notification_date"
    private const val KEY_LAST_HYDRATION_NOTIFICATION_TIME_MS = "last_hydration_notification_time_ms"
    private const val KEY_HYDRATION_SCHEDULE_VERSION = "hydration_schedule_version"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasShownNotificationOnboarding(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_ONBOARDING_SHOWN, false)

    fun setNotificationOnboardingShown(context: Context, shown: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_ONBOARDING_SHOWN, shown).apply()
    }

    fun isMorningReminderEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MORNING_REMINDER_ENABLED, false)

    fun setMorningReminderEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_MORNING_REMINDER_ENABLED, enabled).apply()
    }

    fun getLastMorningNotificationDate(context: Context): String? =
        prefs(context).getString(KEY_LAST_MORNING_NOTIFICATION_DATE, null)

    fun setLastMorningNotificationDate(context: Context, dateKey: String) {
        prefs(context).edit().putString(KEY_LAST_MORNING_NOTIFICATION_DATE, dateKey).apply()
    }

    fun getLastHydrationNotificationTimeMs(context: Context): Long =
        prefs(context).getLong(KEY_LAST_HYDRATION_NOTIFICATION_TIME_MS, 0L)

    fun setLastHydrationNotificationTimeMs(context: Context, timestampMs: Long) {
        prefs(context).edit().putLong(KEY_LAST_HYDRATION_NOTIFICATION_TIME_MS, timestampMs).apply()
    }

    fun getHydrationScheduleVersion(context: Context): Int =
        prefs(context).getInt(KEY_HYDRATION_SCHEDULE_VERSION, 0)

    fun setHydrationScheduleVersion(context: Context, version: Int) {
        prefs(context).edit().putInt(KEY_HYDRATION_SCHEDULE_VERSION, version).apply()
    }
}
