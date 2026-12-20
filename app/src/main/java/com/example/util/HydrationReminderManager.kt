package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.NutriScattoDatabase
import com.example.model.DEFAULT_WATER_GLASSES_TARGET
import com.example.model.HydrationReminderInterval
import java.util.Calendar
import java.util.concurrent.TimeUnit

object HydrationReminderManager {
    const val CHANNEL_ID = "nutriscatto_hydration_reminders"
    private const val UNIQUE_WORK_NAME = "nutriscatto_hydration_reminder_work"
    private const val NOTIFICATION_ID = 4021
    const val MIN_INTERVAL_MINUTES = 120
    const val DEFAULT_INTERVAL_MINUTES = 180
    const val FLEX_INTERVAL_MINUTES = 15L
    const val COOLDOWN_TOLERANCE_MINUTES = 10L
    const val SCHEDULE_VERSION = 2

    fun normalizeIntervalMinutes(intervalMinutes: Int): Int =
        HydrationReminderInterval.fromMinutes(intervalMinutes).minutes

    fun shouldSendReminder(nowMs: Long, lastSentMs: Long, intervalMinutes: Int): Boolean {
        if (lastSentMs <= 0L || nowMs < lastSentMs) {
            return true
        }
        val minGapMinutes = (normalizeIntervalMinutes(intervalMinutes).toLong() - COOLDOWN_TOLERANCE_MINUTES)
            .coerceAtLeast(MIN_INTERVAL_MINUTES.toLong() - COOLDOWN_TOLERANCE_MINUTES)
        return (nowMs - lastSentMs) >= minGapMinutes * 60_000L
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.hydration_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.hydration_notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        NotificationPreferences.setHydrationScheduleVersion(appContext, SCHEDULE_VERSION)
        if (!enabled || !hasNotificationPermission(appContext)) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        ensureNotificationChannel(appContext)
        val safeMinutes = normalizeIntervalMinutes(intervalMinutes).toLong()
        val request = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            safeMinutes,
            TimeUnit.MINUTES,
            FLEX_INTERVAL_MINUTES,
            TimeUnit.MINUTES
        )
            .setInitialDelay(safeMinutes, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request
        )
    }

    fun ensureMigratedSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
        val appContext = context.applicationContext
        if (NotificationPreferences.getHydrationScheduleVersion(appContext) < SCHEDULE_VERSION) {
            syncSchedule(appContext, enabled, intervalMinutes)
        }
    }

    internal fun showReminderNotification(
        context: Context,
        currentGlasses: Int,
        targetGlasses: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = context.getString(
            R.string.hydration_notification_body,
            currentGlasses,
            targetGlasses
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop_notification)
            .setContentTitle(context.getString(R.string.hydration_notification_title))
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

class HydrationReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!HydrationReminderManager.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        // Respect quiet night hours (23:00 - 06:59)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour >= 23 || hour < 7) {
            return Result.success()
        }

        val dao = NutriScattoDatabase.getInstance(applicationContext).nutritionDao()
        val goal = dao.getDailyGoalOnce()
        if (goal != null && !goal.hydrationReminderEnabled) {
            return Result.success()
        }

        val intervalMinutes = HydrationReminderManager.normalizeIntervalMinutes(
            goal?.hydrationReminderIntervalMinutes ?: HydrationReminderManager.DEFAULT_INTERVAL_MINUTES
        )
        val nowMs = System.currentTimeMillis()
        val lastSentMs = NotificationPreferences.getLastHydrationNotificationTimeMs(applicationContext)
        if (!HydrationReminderManager.shouldSendReminder(nowMs, lastSentMs, intervalMinutes)) {
            return Result.success()
        }

        val targetGlasses = (goal?.waterGlassesTarget ?: DEFAULT_WATER_GLASSES_TARGET).coerceAtLeast(1)
        val todayKey = DateUtils.todayDateKey()
        val currentGlasses = dao.getHydrationForDateOnce(todayKey)?.glassesCount ?: 0

        if (currentGlasses < targetGlasses) {
            HydrationReminderManager.showReminderNotification(
                context = applicationContext,
                currentGlasses = currentGlasses,
                targetGlasses = targetGlasses
            )
            NotificationPreferences.setLastHydrationNotificationTimeMs(applicationContext, nowMs)
        }
        return Result.success()
    }
}
