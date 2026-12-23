package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.NewsRepository
import java.util.concurrent.TimeUnit

private const val TAG = "NewsCheckWorker"
private const val UNIQUE_WORK_NAME = "nitipath_news_pib_check"

class NewsCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NotificationPrefs.isAnyAlertEnabled(applicationContext)) {
            return Result.success()
        }
        if (!NewsNotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        return try {
            val (articles, isLive) = NewsRepository().fetchCurrentAffairs()
            if (isLive) {
                val sent = NewsNotificationHelper.notifyNewImportantArticles(applicationContext, articles)
                Log.d(TAG, "Background RSS check complete: $sent notification(s) posted")
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Background RSS check failed, will retry: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        fun schedulePeriodicChecks(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<NewsCheckWorker>(
                repeatInterval = 3,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setInitialDelay(30, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancelChecks(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
