package com.chetanbisariya.hydrapulse.reminder

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import com.chetanbisariya.hydrapulse.widget.HydrationGlanceWidget
import java.util.concurrent.TimeUnit

class DailyRolloverWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as HydraPulseApplication
        app.container.hydrationRepository.syncTodaySnapshot()
        val settings = app.container.hydrationRepository.getReminderSettings()
        if (settings.enabled) {
            app.container.reminderScheduler.scheduleNext(settings)
        }
        HydrationGlanceWidget().updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "hydrapulse_daily_rollover"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyRolloverWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
