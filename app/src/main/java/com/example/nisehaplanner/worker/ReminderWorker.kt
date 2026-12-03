package com.example.nisehaplanner.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.nisehaplanner.MainActivity
import com.example.nisehaplanner.NisehaPlannerApplication
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.preferences.CustomReminder
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class ReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getInt(KEY_REMINDER_ID, 1)
        val inputTitle = inputData.getString(KEY_REMINDER_TITLE).orEmpty()
        val inputMessage = inputData.getString(KEY_REMINDER_MESSAGE).orEmpty()

        val liveReminder = runCatching {
            val app = context.applicationContext as? NisehaPlannerApplication
            app?.userPreferencesRepository
                ?.getCustomRemindersSnapshot()
                ?.firstOrNull { it.id == reminderId }
        }.getOrNull()

        if (liveReminder != null && !liveReminder.enabled) {
            return Result.success()
        }

        val resolvedTitle = (liveReminder?.name ?: inputTitle)
            .ifBlank { context.getString(R.string.default_reminder_name) }
        val resolvedMessage = (liveReminder?.message ?: inputMessage)
            .ifBlank { context.getString(R.string.default_reminder_message) }

        showCustomNotification(
            notificationId = 1000 + reminderId,
            title = resolvedTitle,
            message = resolvedMessage
        )
        return Result.success()
    }

    private fun showCustomNotification(
        notificationId: Int,
        title: String,
        message: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val channelId = "niseha_planner_reminders"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.reminder_settings),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.default_reminder_name)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val largeIconBitmap = runCatching {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_confession_banner, options)
        }.getOrNull()

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .apply {
                if (largeIconBitmap != null) {
                    setLargeIcon(largeIconBitmap)
                }
            }
            .setColor(0xFF1B3A5C.toInt())
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        private const val LEGACY_WEEKLY_WORK_NAME = "niseha_weekly_reminder_work"
        private const val LEGACY_CONFESSION_WORK_NAME = "niseha_confession_reminder_work"
        private const val LEGACY_PRAYER_WORK_NAME = "niseha_prayer_reminder_work"
        private const val LEGACY_PRAYER_NOTIFICATION_ID = 1002

        private const val KEY_REMINDER_ID = "REMINDER_ID"
        private const val KEY_REMINDER_TITLE = "REMINDER_TITLE"
        private const val KEY_REMINDER_MESSAGE = "REMINDER_MESSAGE"

        private fun workNameFor(reminderId: Int): String = "niseha_custom_reminder_$reminderId"

        private fun cancelLegacyWork(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(LEGACY_WEEKLY_WORK_NAME)
            workManager.cancelUniqueWork(LEGACY_CONFESSION_WORK_NAME)
            workManager.cancelUniqueWork(LEGACY_PRAYER_WORK_NAME)
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(LEGACY_PRAYER_NOTIFICATION_ID)
        }

        /**
         * Calculates initial delay in milliseconds until the next occurrence of [dayOfWeek]
         * (`0` = daily, `1..7` = `Calendar.SUNDAY..Calendar.SATURDAY`) at [hour]:[minute].
         */
        fun calculateInitialDelayMillis(
            dayOfWeek: Int,
            hour: Int,
            minute: Int,
            nowMillis: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)

            val now = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
            }
            val target = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, safeHour)
                set(Calendar.MINUTE, safeMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (dayOfWeek == 0) {
                if (target.timeInMillis <= nowMillis) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
            } else {
                val targetDay = dayOfWeek.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
                val currentDay = now.get(Calendar.DAY_OF_WEEK)
                val daysUntil = (targetDay - currentDay + 7) % 7
                target.add(Calendar.DAY_OF_YEAR, daysUntil)
                if (target.timeInMillis <= nowMillis) {
                    target.add(Calendar.DAY_OF_YEAR, 7)
                }
            }

            return (target.timeInMillis - nowMillis).coerceAtLeast(0L)
        }

        fun scheduleReminder(context: Context, reminder: CustomReminder) {
            cancelLegacyWork(context)
            val workManager = WorkManager.getInstance(context)
            val workName = workNameFor(reminder.id)

            if (!reminder.enabled) {
                workManager.cancelUniqueWork(workName)
                return
            }

            val delayMillis = calculateInitialDelayMillis(
                dayOfWeek = reminder.dayOfWeek,
                hour = reminder.hour,
                minute = reminder.minute
            )
            val (interval, unit) = if (reminder.dayOfWeek == 0) {
                24L to TimeUnit.HOURS
            } else {
                7L to TimeUnit.DAYS
            }

            val reminderRequest = PeriodicWorkRequestBuilder<ReminderWorker>(interval, unit)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_REMINDER_ID to reminder.id,
                        KEY_REMINDER_TITLE to reminder.name,
                        KEY_REMINDER_MESSAGE to reminder.message
                    )
                )
                .build()

            workManager.enqueueUniquePeriodicWork(
                workName,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                reminderRequest
            )
        }

        fun cancelReminder(context: Context, reminderId: Int) {
            cancelLegacyWork(context)
            WorkManager.getInstance(context).cancelUniqueWork(workNameFor(reminderId))
        }
    }
}
