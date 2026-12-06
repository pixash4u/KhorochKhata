package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class RecurringExpenseWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    return runCatching {
        RecurringExecutionCoordinator.processDueRulesAndReminders(applicationContext)
        Result.success()
      }
      .getOrElse { Result.retry() }
  }
}

object RecurringExpenseScheduler {
  private const val UNIQUE_DAILY_WORK_NAME = "khorochkhata_recurring_daily_work"

  fun ensureDailyScheduled(context: Context) {
    runCatching {
      val request =
        PeriodicWorkRequestBuilder<RecurringExpenseWorker>(24, TimeUnit.HOURS)
          .build()
      WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        UNIQUE_DAILY_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
