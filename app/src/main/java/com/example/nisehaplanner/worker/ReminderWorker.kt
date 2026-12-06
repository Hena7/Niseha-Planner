package com.example.nisehaplanner.worker

import android.app.NotificationManager
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.nisehaplanner.NisehaPlannerApplication
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.preferences.CustomReminder
import com.example.nisehaplanner.data.preferences.localizedContextFor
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

        val app = context.applicationContext as? NisehaPlannerApplication
        val language = runCatching {
            app?.userPreferencesRepository?.getAppLanguageSnapshot()
        }.getOrNull() ?: AppLanguage.AMHARIC
        val localizedContext = context.localizedContextFor(language)

        val liveReminder = runCatching {
            app?.userPreferencesRepository
                ?.getCustomRemindersSnapshot()
                ?.firstOrNull { it.id == reminderId }
        }.getOrNull()

        if (liveReminder != null && !liveReminder.enabled) {
            return Result.success()
        }

        val resolvedTitle = (liveReminder?.name ?: inputTitle)
            .ifBlank { localizedContext.getString(R.string.default_reminder_name) }
        val resolvedMessage = (liveReminder?.message ?: inputMessage)
            .ifBlank { localizedContext.getString(R.string.default_reminder_message) }

        AppNotificationHelper.showNotification(
            context = context,
            channelId = "niseha_planner_reminders",
            channelName = localizedContext.getString(R.string.reminder_settings),
            channelDescription = localizedContext.getString(R.string.default_reminder_name),
            notificationId = 1000 + reminderId,
            title = resolvedTitle,
            message = resolvedMessage
        )
        return Result.success()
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
