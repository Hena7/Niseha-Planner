package com.example.nisehaplanner.worker

import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.nisehaplanner.MainActivity
import com.example.nisehaplanner.NisehaPlannerApplication
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.update.AppUpdateManager
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = context.applicationContext as? NisehaPlannerApplication ?: return Result.success()
        val remote = runCatching { AppUpdateManager.fetchLatestUpdate() }.getOrNull()
            ?: return Result.retry()

        val (installedCode, _) = AppUpdateManager.getInstalledVersion(context)
        if (!AppUpdateManager.isUpdateAvailable(remote, installedCode)) {
            return Result.success()
        }

        val lastNotifiedCode = app.userPreferencesRepository.getLastNotifiedUpdateVersionCode()
        if (remote.versionCode <= lastNotifiedCode) {
            return Result.success()
        }

        app.userPreferencesRepository.setLastNotifiedUpdateVersionCode(remote.versionCode)

        val message = remote.releaseNotesAm.ifBlank {
            context.getString(R.string.update_notification_default_body, remote.versionName)
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AppUpdateManager.EXTRA_TRIGGER_UPDATE_CHECK, true)
        }

        AppNotificationHelper.showNotification(
            context = context,
            channelId = "niseha_planner_updates",
            channelName = context.getString(R.string.update_channel_name),
            channelDescription = context.getString(R.string.update_channel_desc),
            notificationId = 2001,
            title = context.getString(R.string.update_notification_title, remote.versionName),
            message = message,
            launchIntent = tapIntent
        )
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "niseha_periodic_update_check"

        fun schedulePeriodicCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
