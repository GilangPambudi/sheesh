package dev.pambudi.sheesh.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.pambudi.sheesh.data.PrayerRepository
import dev.pambudi.sheesh.data.SheeshPrefs
import dev.pambudi.sheesh.notification.PrayerNotificationScheduler
import java.util.concurrent.TimeUnit

class MonthlySyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = PrayerRepository(SheeshPrefs(applicationContext))
        val syncResult = repository.syncCurrentMonth(force = false)
        if (syncResult.isSuccess) {
            PrayerWidgetProvider.refreshAllWidgets(applicationContext)
            PrayerNotificationScheduler.reschedule(applicationContext)
            return Result.success()
        }
        return if (runAttemptCount >= MAX_RETRIES) Result.failure() else Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "sheesh_monthly_sync_periodic"
        private const val IMMEDIATE_WORK_NAME = "sheesh_monthly_sync_now"
        private const val MAX_RETRIES = 4

        fun ensurePeriodicScheduled(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequestBuilder<MonthlySyncWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun enqueueOneTimeIfNeeded(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<MonthlySyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }

        fun cancelAll(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            wm.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        }
    }
}
