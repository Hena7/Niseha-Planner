package com.example.nisehaplanner.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.preferences.ReminderSchedule
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class ReminderType {
    CONFESSION,
    PRAYER
}

class ReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val typeName = inputData.getString(KEY_REMINDER_TYPE)
        val reminderType = runCatching {
            ReminderType.valueOf(typeName ?: ReminderType.CONFESSION.name)
        }.getOrDefault(ReminderType.CONFESSION)

        showDiscreetNotification(reminderType)
        return Result.success()
    }

    private fun showDiscreetNotification(type: ReminderType) {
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
                description = context.getString(R.string.reminder_discreet_title)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val (notificationId, titleRes, bodyRes) = when (type) {
            ReminderType.CONFESSION -> Triple(
                1001,
                R.string.reminder_discreet_title,
                R.string.reminder_discreet_body
            )
            ReminderType.PRAYER -> Triple(
                1002,
                R.string.prayer_reminder_notif_title,
                R.string.prayer_reminder_notif_body
            )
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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(titleRes))
            .setContentText(context.getString(bodyRes))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        private const val LEGACY_WORK_NAME = "niseha_weekly_reminder_work"
        private const val CONFESSION_WORK_NAME = "niseha_confession_reminder_work"
        private const val PRAYER_WORK_NAME = "niseha_prayer_reminder_work"
        private const val KEY_REMINDER_TYPE = "REMINDER_TYPE"

        private fun workNameFor(type: ReminderType): String = when (type) {
            ReminderType.CONFESSION -> CONFESSION_WORK_NAME
            ReminderType.PRAYER -> PRAYER_WORK_NAME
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

        fun scheduleReminder(
            context: Context,
            type: ReminderType,
            schedule: ReminderSchedule
        ) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(LEGACY_WORK_NAME)

            val workName = workNameFor(type)
            if (!schedule.enabled) {
                workManager.cancelUniqueWork(workName)
                return
            }

            val delayMillis = calculateInitialDelayMillis(
                dayOfWeek = schedule.dayOfWeek,
                hour = schedule.hour,
                minute = schedule.minute
            )
            val (interval, unit) = if (schedule.dayOfWeek == 0) {
                24L to TimeUnit.HOURS
            } else {
                7L to TimeUnit.DAYS
            }

            val reminderRequest = PeriodicWorkRequestBuilder<ReminderWorker>(interval, unit)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_REMINDER_TYPE to type.name))
                .build()

            workManager.enqueueUniquePeriodicWork(
                workName,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                reminderRequest
            )
        }

        fun cancelReminder(context: Context, type: ReminderType) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(LEGACY_WORK_NAME)
            workManager.cancelUniqueWork(workNameFor(type))
        }
    }
}
