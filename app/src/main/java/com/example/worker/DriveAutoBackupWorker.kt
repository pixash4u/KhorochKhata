package com.example.worker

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
import androidx.work.workDataOf
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.AutoBackupFrequency
import com.example.data.BackupProfileData
import com.example.data.DriveUnauthorizedException
import com.example.data.ExpenseRepository
import com.example.data.GoogleDriveBackupManager
import com.example.ui.theme.AppLanguage
import com.example.util.AvatarStorageHelper
import com.example.util.BengaliFormatters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class DriveAutoBackupWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = AppPreferencesRepository(applicationContext)
    val email = prefs.googleAccountEmail.first()
    val frequency = prefs.autoBackupFrequency.first()
    val isOneTime = inputData.getBoolean(KEY_IS_ONE_TIME, false)

    if (email.isNullOrBlank()) return Result.success()
    if (!isOneTime && frequency == AutoBackupFrequency.OFF) return Result.success()

    val lang = prefs.appLanguage.first()
    val driveManager = GoogleDriveBackupManager(applicationContext)
    val database = AppDatabase.getInstance(applicationContext)
    val repository = ExpenseRepository(database)

    val tokenResult = driveManager.tryGetSilentAccessToken()
    val accessToken =
      tokenResult.getOrElse { err ->
        prefs.setLastAutoBackupError(silentFailureMessage(lang))
        return if (err is DriveUnauthorizedException) Result.failure() else Result.retry()
      }

    val userProfile = prefs.userProfile.first()
    val profileData =
      BackupProfileData(
        name = userProfile.name,
        defaultMonthlyBudget = userProfile.defaultMonthlyBudget,
        googleAccountEmail = email,
        googlePhotoUrl = userProfile.googlePhotoUrl,
        localPhotoBase64 = AvatarStorageHelper.encodeAvatarToBase64(userProfile.localAvatarPath),
      )

    val todayIso = BengaliFormatters.currentDateIso()
    val json =
      repository.exportBackupJson(
        todayIso = todayIso,
        profile = profileData,
        customCategories = prefs.customCategories.first(),
        expenseDraft = prefs.expenseDraft.first(),
        expenseEditDrafts = prefs.expenseEditDrafts.first(),
        incomeDraft = prefs.incomeDraft.first(),
        incomeEditDrafts = prefs.incomeEditDrafts.first(),
        hasCompletedPeriodSetup = prefs.hasCompletedPeriodSetup.first(),
        expectedSalaryDay = prefs.expectedSalaryDay.first(),
        startWithBalanceHidden = prefs.startWithBalanceHidden.first(),
      )

    val includePhotos = prefs.backupIncludePhotos.first()
    if (includePhotos) {
      val expenses = repository.getAllExpensesSnapshot()
      val photoSyncResult = driveManager.syncReceiptPhotosToDrive(accessToken, expenses)
      if (photoSyncResult.isFailure) {
        val err = photoSyncResult.exceptionOrNull()!!
        prefs.setLastAutoBackupError(silentFailureMessage(lang))
        return if (err is DriveUnauthorizedException) Result.failure() else Result.retry()
      }
    }

    val uploadResult = driveManager.uploadBackupToAppDataFolder(accessToken, json)
    return if (uploadResult.isSuccess) {
      prefs.setLastBackupSuccess(System.currentTimeMillis(), todayIso)
      Result.success()
    } else {
      val err = uploadResult.exceptionOrNull()!!
      prefs.setLastAutoBackupError(silentFailureMessage(lang))
      if (err is DriveUnauthorizedException) Result.failure() else Result.retry()
    }
  }

  private fun silentFailureMessage(lang: AppLanguage): String =
    if (lang == AppLanguage.ENGLISH) "Backup failed, check internet"
    else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"

  companion object {
    const val KEY_IS_ONE_TIME = "is_one_time"
  }
}

object DriveAutoBackupScheduler {
  const val UNIQUE_PERIODIC_WORK_NAME = "khorochkhata_drive_auto_backup_periodic"
  const val UNIQUE_ONE_TIME_WORK_NAME = "khorochkhata_drive_auto_backup_once"

  private fun networkAndBatteryConstraints(): Constraints =
    Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .setRequiresBatteryNotLow(true)
      .build()

  fun syncPeriodicSchedule(context: Context, frequency: AutoBackupFrequency) {
    runCatching {
      val wm = WorkManager.getInstance(context.applicationContext)
      val days = frequency.intervalDays
      if (days == null || days <= 0) {
        wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        return
      }
      val request =
        PeriodicWorkRequestBuilder<DriveAutoBackupWorker>(days.toLong(), TimeUnit.DAYS)
          .setConstraints(networkAndBatteryConstraints())
          .build()
      wm.enqueueUniquePeriodicWork(
        UNIQUE_PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }

  fun enqueueOneTimeAfterSignIn(context: Context) {
    runCatching {
      val wm = WorkManager.getInstance(context.applicationContext)
      val request =
        OneTimeWorkRequestBuilder<DriveAutoBackupWorker>()
          .setInputData(workDataOf(DriveAutoBackupWorker.KEY_IS_ONE_TIME to true))
          .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
          .build()
      wm.enqueueUniqueWork(
        UNIQUE_ONE_TIME_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }
  }

  fun cancelAll(context: Context) {
    runCatching {
      val wm = WorkManager.getInstance(context.applicationContext)
      wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
      wm.cancelUniqueWork(UNIQUE_ONE_TIME_WORK_NAME)
    }
  }
}
