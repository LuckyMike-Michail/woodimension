package com.woodimension.app.data.care

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.woodimension.app.WoodimensionApplication
import java.util.concurrent.TimeUnit

/** Checks once a day whether any piece is due its care reminder. WorkManager keeps this across restarts and app updates. */
class CareReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as WoodimensionApplication).container
        return runCatching { container.careReminders.checkDue() }.fold(onSuccess = { Result.success() }, onFailure = { Result.retry() })
    }

    companion object {
        private const val UNIQUE_NAME = "care_reminders"

        /** Safe to call on every start: an existing schedule is kept. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CareReminderWorker>(1, TimeUnit.DAYS).build(),
            )
        }
    }
}
