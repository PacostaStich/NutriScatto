package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

object MorningReminderManager {
    const val CHANNEL_ID = "nutriscatto_morning_reminders"
    private const val UNIQUE_WORK_NAME = "nutriscatto_morning_reminder_work"
    private const val NOTIFICATION_ID = 4022
    const val WEEKDAY_HOUR = 7
    const val WEEKEND_HOUR = 9

    fun targetHourForDay(dayOfWeek: Int): Int =
        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            WEEKEND_HOUR
        } else {
            WEEKDAY_HOUR
        }

    fun computeNextTriggerMillis(now: Calendar, afterToday: Boolean = false): Long {
        val candidate = (now.clone() as Calendar).apply {
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (afterToday) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
            candidate.set(Calendar.HOUR_OF_DAY, targetHourForDay(candidate.get(Calendar.DAY_OF_WEEK)))
        } else {
            candidate.set(Calendar.HOUR_OF_DAY, targetHourForDay(candidate.get(Calendar.DAY_OF_WEEK)))
            if (candidate.timeInMillis <= now.timeInMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
                candidate.set(Calendar.HOUR_OF_DAY, targetHourForDay(candidate.get(Calendar.DAY_OF_WEEK)))
            }
        }

        return candidate.timeInMillis
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.morning_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.morning_notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncSchedule(
        context: Context,
        afterToday: Boolean = false,
        replaceExisting: Boolean = true
    ) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        if (!NotificationPreferences.isMorningReminderEnabled(appContext) ||
            !HydrationReminderManager.hasNotificationPermission(appContext)
        ) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        ensureNotificationChannel(appContext)
        val now = Calendar.getInstance()
        val alreadySentToday =
            NotificationPreferences.getLastMorningNotificationDate(appContext) == DateUtils.todayDateKey()
        val nextTrigger = computeNextTriggerMillis(
            now = now,
            afterToday = afterToday || alreadySentToday
        )
        val delayMs = (nextTrigger - now.timeInMillis).coerceAtLeast(0L)

        val request = OneTimeWorkRequestBuilder<MorningReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun ensureScheduled(context: Context) {
        syncSchedule(context = context, afterToday = false, replaceExisting = false)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    internal fun showReminderNotification(context: Context) {
        if (!HydrationReminderManager.hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = context.getString(R.string.morning_notification_body)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_morning_reminder_notification)
            .setContentTitle(context.getString(R.string.morning_notification_title))
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}

class MorningReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!NotificationPreferences.isMorningReminderEnabled(applicationContext) ||
            !HydrationReminderManager.hasNotificationPermission(applicationContext)
        ) {
            return Result.success()
        }

        val todayKey = DateUtils.todayDateKey()
        if (NotificationPreferences.getLastMorningNotificationDate(applicationContext) != todayKey) {
            MorningReminderManager.showReminderNotification(applicationContext)
            NotificationPreferences.setLastMorningNotificationDate(applicationContext, todayKey)
        }

        MorningReminderManager.syncSchedule(
            context = applicationContext,
            afterToday = true,
            replaceExisting = true
        )
        return Result.success()
    }
}
