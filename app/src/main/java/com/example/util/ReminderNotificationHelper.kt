package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.ExpenseEntity
import com.example.data.PeriodEntity
import com.example.data.RecurringRuleEntity
import com.example.data.ReminderRepeat
import com.example.data.SavingsGoalEntity
import com.example.data.ShopEntity
import com.example.data.TodoItemEntity
import com.example.data.WalletEntity
import com.example.receiver.DebtReminderActionReceiver
import com.example.receiver.RecurringExpenseActionReceiver
import com.example.receiver.ShopReminderActionReceiver
import com.example.receiver.TaskReminderActionReceiver
import com.example.ui.theme.AppLanguage
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class DueRemindersSnapshot(
  val overdueItems: List<TodoItemEntity>,
  val todayUpcomingItems: List<TodoItemEntity>,
  val newlyDueToAlert: List<TodoItemEntity>,
)

data class NotificationChannelHealth(
  val channelId: String,
  val importance: Int,
  val isEnabled: Boolean,
  val isMuted: Boolean,
)

data class NotificationHealthStatus(
  val hasPostNotificationPermission: Boolean,
  val areAppNotificationsEnabled: Boolean,
  val channels: List<NotificationChannelHealth>,
) {
  val isAppNotificationsBlocked: Boolean
    get() = !hasPostNotificationPermission || !areAppNotificationsEnabled

  val firstMutedAlertChannelId: String?
    get() = channels.firstOrNull { !it.isEnabled || it.isMuted }?.channelId

  val anyAlertChannelMutedOrBlocked: Boolean
    get() = firstMutedAlertChannelId != null
}

object ReminderNotificationHelper {
  const val CHANNEL_REMINDERS_ID = "reminders"
  const val CHANNEL_ID = CHANNEL_REMINDERS_ID

  val OLD_CHANNEL_IDS =
    listOf(
      "khorochkhata_reminders",
      "khorochkhata_screen_time_monitor",
      "khorochkhata_screen_time_alerts",
      "limit_alerts",
      "daily_reports",
      "monitor_service",
    )

  val REMINDER_VIBRATION_PATTERN = longArrayOf(0L, 400L, 200L, 400L)

  const val DHAKA_TZ_ID = "Asia/Dhaka"

  fun ensureChannel(context: Context, language: AppLanguage) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

      // Delete obsolete legacy & removed screen time notification channels
      OLD_CHANNEL_IDS.forEach { oldId ->
        runCatching { manager.deleteNotificationChannel(oldId) }
      }

      val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val notificationAudioAttrs =
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()

      val reminderChannel =
        NotificationChannel(
          CHANNEL_REMINDERS_ID,
          if (language == AppLanguage.ENGLISH) "Task Reminders" else "কাজের রিমাইন্ডার",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description =
            if (language == AppLanguage.ENGLISH) {
              "Scheduled reminder notifications for to-do tasks"
            } else {
              "টু-ডু কাজের নির্ধারিত রিমাইন্ডার নোটিফিকেশন"
            }
          setSound(defaultSoundUri, notificationAudioAttrs)
          enableVibration(true)
          vibrationPattern = REMINDER_VIBRATION_PATTERN
          enableLights(true)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          setShowBadge(true)
          setBypassDnd(false)
        }
      manager.createNotificationChannel(reminderChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun areNotificationsEnabled(context: Context): Boolean {
    return hasNotificationPermission(context) &&
      NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
  }

  fun inspectNotificationHealth(
    context: Context,
    language: AppLanguage,
  ): NotificationHealthStatus {
    ensureChannel(context, language)
    val hasPostPerm = hasNotificationPermission(context)
    val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()

    val channelIds = listOf(CHANNEL_REMINDERS_ID)

    val channelList =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        channelIds.map { id ->
          val ch = manager?.getNotificationChannel(id)
          val importance = ch?.importance ?: NotificationManager.IMPORTANCE_NONE
          val enabled = importance != NotificationManager.IMPORTANCE_NONE
          val muted =
            !enabled ||
              importance < NotificationManager.IMPORTANCE_DEFAULT ||
              ch?.sound == null
          NotificationChannelHealth(
            channelId = id,
            importance = importance,
            isEnabled = enabled,
            isMuted = muted,
          )
        }
      } else {
        channelIds.map { id ->
          NotificationChannelHealth(
            channelId = id,
            importance = NotificationManagerCompat.IMPORTANCE_HIGH,
            isEnabled = appEnabled,
            isMuted = !appEnabled,
          )
        }
      }

    return NotificationHealthStatus(
      hasPostNotificationPermission = hasPostPerm,
      areAppNotificationsEnabled = appEnabled,
      channels = channelList,
    )
  }

  fun openAppNotificationSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val fallback =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }.onFailure { runCatching { context.startActivity(fallback) } }
  }

  fun openChannelNotificationSettings(context: Context, channelId: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent =
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
          putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(intent) }
        .onFailure { openAppNotificationSettings(context) }
    } else {
      openAppNotificationSettings(context)
    }
  }

  fun notificationIdForTask(taskId: Long): Int = 10_000 + (abs(taskId) % 50_000L).toInt()

  fun notificationIdForRecurringCreated(expenseId: Long): Int =
    110_000 + (abs(expenseId) % 40_000L).toInt()

  fun notificationIdForRecurringUpcoming(ruleId: Long): Int =
    160_000 + (abs(ruleId) % 40_000L).toInt()

  fun notificationIdForCategoryBudget(categoryId: Long, thresholdPercent: Int): Int =
    210_000 + (abs(categoryId) % 10_000L).toInt() * 2 + if (thresholdPercent >= 100) 1 else 0

  fun cancelNotificationById(context: Context, notificationId: Int) {
    if (notificationId <= 0) return
    runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
  }

  fun cancelReminderNotification(context: Context, taskId: Long) {
    if (taskId <= 0L) return
    runCatching {
      NotificationManagerCompat.from(context).cancel(notificationIdForTask(taskId))
    }
  }

  fun sendTestNotification(
    context: Context,
    language: AppLanguage,
  ): Boolean {
    if (!areNotificationsEnabled(context)) return false
    ensureChannel(context, language)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "settings")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        99_001,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val title =
      if (language == AppLanguage.ENGLISH) "Test Notification • KhorochKhata"
      else "টেস্ট নোটিফিকেশন • খরচখাতা"
    val body =
      if (language == AppLanguage.ENGLISH) "Sound and vibration are working properly!"
      else "শব্দ এবং ভাইব্রেশন ঠিকভাবে কাজ করছে!"

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(99_001, notification)
      true
    }.getOrDefault(false)
  }

  fun showReminderNotification(
    context: Context,
    item: TodoItemEntity,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForTask(item.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "tasks")
        putExtra(MainActivity.EXTRA_OPEN_TASK_ID, item.id)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        20_000 + (abs(item.id) % 20_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val markDoneIntent =
      Intent(context, TaskReminderActionReceiver::class.java).apply {
        action = TaskReminderActionReceiver.ACTION_MARK_DONE
        putExtra(TaskReminderScheduler.EXTRA_TASK_ID, item.id)
        putExtra(TaskReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val markDonePendingIntent =
      PendingIntent.getBroadcast(
        context,
        40_000 + (abs(item.id) % 20_000L).toInt(),
        markDoneIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, TaskReminderActionReceiver::class.java).apply {
        action = TaskReminderActionReceiver.ACTION_SNOOZE_10M
        putExtra(TaskReminderScheduler.EXTRA_TASK_ID, item.id)
        putExtra(TaskReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val snoozePendingIntent =
      PendingIntent.getBroadcast(
        context,
        60_000 + (abs(item.id) % 20_000L).toInt(),
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val defaultLabel = if (language == AppLanguage.ENGLISH) "To-do reminder" else "কাজের রিমাইন্ডার"
    val timeLabel = item.reminderTime?.let { formatTimeLabel(it, language) }.orEmpty()
    val body = buildString {
      if (item.note.isNotBlank()) {
        append(item.note.trim())
      } else {
        append(defaultLabel)
      }
      if (timeLabel.isNotBlank()) {
        append(" • ").append(timeLabel)
      }
    }

    val markDoneLabel = if (language == AppLanguage.ENGLISH) "Mark done" else "সম্পন্ন"
    val snoozeLabel = if (language == AppLanguage.ENGLISH) "Snooze 10 min" else "১০ মিনিট পরে"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(item.title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .addAction(0, markDoneLabel, markDonePendingIntent)
        .addAction(0, snoozeLabel, snoozePendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showRecurringUpcomingNotification(
    context: Context,
    rule: RecurringRuleEntity,
    dueDateIso: String,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForRecurringUpcoming(rule.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "recurring")
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        170_000 + (abs(rule.id) % 20_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val amountLabel = BengaliFormatters.formatTaka(rule.amount, language = language)
    val dateLabel = BengaliFormatters.formatBengaliShortDate(dueDateIso, language)
    val title =
      if (language == AppLanguage.ENGLISH) "Upcoming Recurring Expense"
      else "আসন্ন পুনরাবৃত্ত খরচ"
    val body =
      if (language == AppLanguage.ENGLISH) {
        "${rule.itemName} ($amountLabel) due on $dateLabel"
      } else {
        "${rule.itemName} ($amountLabel) • তারিখ: $dateLabel"
      }
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showRecurringCreatedNotification(
    context: Context,
    expense: ExpenseEntity,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForRecurringCreated(expense.id)
    val editIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "home")
        putExtra(MainActivity.EXTRA_OPEN_EDIT_EXPENSE_ID, expense.id)
      }
    val editPendingIntent =
      PendingIntent.getActivity(
        context,
        120_000 + (abs(expense.id) % 20_000L).toInt(),
        editIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val cancelIntent =
      Intent(context, RecurringExpenseActionReceiver::class.java).apply {
        action = RecurringExpenseActionReceiver.ACTION_CANCEL_AUTO_EXPENSE
        putExtra(RecurringExpenseActionReceiver.EXTRA_EXPENSE_ID, expense.id)
        putExtra(RecurringExpenseActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val cancelPendingIntent =
      PendingIntent.getBroadcast(
        context,
        140_000 + (abs(expense.id) % 20_000L).toInt(),
        cancelIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val amountLabel = BengaliFormatters.formatTaka(expense.amount, language = language)
    val title =
      if (language == AppLanguage.ENGLISH) "Recurring expense added"
      else "স্বয়ংক্রিয় খরচ যোগ হয়েছে"
    val body = "${expense.itemName} • $amountLabel"
    val editLabel = if (language == AppLanguage.ENGLISH) "Edit" else "সম্পাদনা"
    val cancelLabel = if (language == AppLanguage.ENGLISH) "Cancel" else "বাতিল"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(editPendingIntent)
        .addAction(0, editLabel, editPendingIntent)
        .addAction(0, cancelLabel, cancelPendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun notificationIdForSalaryCloseReminder(periodId: Long): Int =
    260_000 + (abs(periodId) % 10_000L).toInt()

  fun showCategoryBudgetAlertNotification(
    context: Context,
    categoryName: String,
    spent: Double,
    budget: Double,
    thresholdPercent: Int,
    yearMonth: String,
    categoryId: Long,
    language: AppLanguage,
    periodLabel: String = "",
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForCategoryBudget(categoryId, thresholdPercent)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "report")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        230_000 + (abs(categoryId) % 20_000L).toInt() + thresholdPercent,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val spentStr = BengaliFormatters.formatTaka(spent, language = language)
    val budgetStr = BengaliFormatters.formatTaka(budget, language = language)
    val displayPeriod =
      periodLabel.ifBlank { BengaliFormatters.formatBengaliMonthYear(yearMonth, language) }
    val is100 = thresholdPercent >= 100
    val title =
      if (language == AppLanguage.ENGLISH) {
        if (is100) "$categoryName budget reached 100%" else "$categoryName budget reached 80%"
      } else {
        if (is100) "$categoryName ক্যাটাগরির বাজেট ১০০% পূর্ণ"
        else "$categoryName ক্যাটাগরির বাজেট ৮০% ছাড়িয়েছে"
      }
    val body =
      if (language == AppLanguage.ENGLISH) {
        "Spent $spentStr of $budgetStr ($displayPeriod)"
      } else {
        "$budgetStr এর মধ্যে $spentStr খরচ হয়েছে ($displayPeriod)"
      }
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showSalaryDayClosePeriodNotification(
    context: Context,
    openPeriod: PeriodEntity,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForSalaryCloseReminder(openPeriod.id)
    val closeIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "report")
        putExtra(MainActivity.EXTRA_OPEN_CLOSE_PERIOD_SHEET, true)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        270_000 + (abs(openPeriod.id) % 10_000L).toInt(),
        closeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val title =
      if (language == AppLanguage.ENGLISH) "Did you get your salary today?"
      else "আজ কি বেতন পেলেন? মাস শেষ করুন"
    val rangeText =
      PeriodAnalyticsEngine.formatPeriodRangeLabel(
        startIso = openPeriod.startDate,
        endIso = openPeriod.endDate,
        language = language,
      )
    val body =
      if (language == AppLanguage.ENGLISH) "Close period: $rangeText"
      else "চলমান মাস: $rangeText"
    val actionLabel =
      if (language == AppLanguage.ENGLISH) "Close Month" else "মাস শেষ করুন"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .addAction(0, actionLabel, pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun notificationIdForWalletLowBalance(walletId: Long): Int =
    280_000 + (abs(walletId) % 10_000L).toInt()

  fun notificationIdForSavingsGoalReminder(goalId: Long): Int =
    300_000 + (abs(goalId) % 10_000L).toInt()

  fun notificationIdForDebtReminder(debtId: Long): Int =
    320_000 + (abs(debtId) % 15_000L).toInt()

  fun cancelDebtReminderNotification(context: Context, debtId: Long) {
    if (debtId <= 0L) return
    cancelNotificationById(context, notificationIdForDebtReminder(debtId))
  }

  fun notificationIdForShopLimit(shopId: Long, thresholdPercent: Int): Int =
    400_000 + (abs(shopId) % 10_000L).toInt() * 2 + if (thresholdPercent >= 100) 1 else 0

  fun notificationIdForShopReminder(shopId: Long): Int =
    430_000 + (abs(shopId) % 15_000L).toInt()

  fun notificationIdForSalaryShopReminder(): Int = 460_001

  fun cancelShopReminderNotification(context: Context, shopId: Long) {
    if (shopId <= 0L) return
    cancelNotificationById(context, notificationIdForShopReminder(shopId))
  }

  fun cancelSalaryShopReminderNotification(context: Context) {
    cancelNotificationById(context, notificationIdForSalaryShopReminder())
  }

  fun showWalletLowBalanceNotification(
    context: Context,
    wallet: WalletEntity,
    currentBalance: Double,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForWalletLowBalance(wallet.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "wallets")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        290_000 + (abs(wallet.id) % 10_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val balStr = BengaliFormatters.formatTaka(currentBalance, language = language)
    val thrStr = BengaliFormatters.formatTaka(wallet.lowBalanceThreshold ?: 0.0, language = language)
    val title =
      if (language == AppLanguage.ENGLISH) "${wallet.name} balance is low"
      else "${wallet.name} ব্যালেন্স কমে গেছে"
    val body =
      if (language == AppLanguage.ENGLISH) "Balance: $balStr (limit $thrStr)"
      else "বর্তমান ব্যালেন্স $balStr (সীমা $thrStr)"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showSavingsGoalReminderNotification(
    context: Context,
    goal: SavingsGoalEntity,
    savedAmount: Double,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForSavingsGoalReminder(goal.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "savings_goals")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        310_000 + (abs(goal.id) % 10_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val savedStr = BengaliFormatters.formatTaka(savedAmount, language = language)
    val targetStr = BengaliFormatters.formatTaka(goal.targetAmount, language = language)
    val title =
      if (language == AppLanguage.ENGLISH) "Savings Reminder: ${goal.name}"
      else "সঞ্চয়ের রিমাইন্ডার: ${goal.name}"
    val body =
      if (language == AppLanguage.ENGLISH) "Time for this month's deposit · $savedStr / $targetStr"
      else "এই মাসের টাকা জমানোর সময় হয়েছে · $savedStr / $targetStr"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showDebtDueNotification(
    context: Context,
    debt: DebtEntity,
    remainingAmount: Double,
    isDueTodayOrOverdue: Boolean,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForDebtReminder(debt.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "debts")
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        340_000 + (abs(debt.id) % 15_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val markPaidIntent =
      Intent(context, DebtReminderActionReceiver::class.java).apply {
        action = DebtReminderActionReceiver.ACTION_MARK_DEBT_PAID
        putExtra(DebtReminderActionReceiver.EXTRA_DEBT_ID, debt.id)
        putExtra(DebtReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val markPaidPendingIntent =
      PendingIntent.getBroadcast(
        context,
        360_000 + (abs(debt.id) % 15_000L).toInt(),
        markPaidIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, DebtReminderActionReceiver::class.java).apply {
        action = DebtReminderActionReceiver.ACTION_SNOOZE_DEBT_1D
        putExtra(DebtReminderActionReceiver.EXTRA_DEBT_ID, debt.id)
        putExtra(DebtReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val snoozePendingIntent =
      PendingIntent.getBroadcast(
        context,
        380_000 + (abs(debt.id) % 15_000L).toInt(),
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val remStr = BengaliFormatters.formatTaka(remainingAmount, language = language)
    val isLent = debt.debtType == DebtType.LENT
    val dueLabel =
      debt.dueDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, language) }.orEmpty()
    val title =
      if (language == AppLanguage.ENGLISH) {
        val kind = if (isLent) "Receive from ${debt.personName}" else "Pay ${debt.personName}"
        if (isDueTodayOrOverdue) "Debt Due: $kind" else "Tomorrow Due: $kind"
      } else {
        val kind =
          if (isLent) "${debt.personName} থেকে পাবেন"
          else "${debt.personName}-কে দিতে হবে"
        if (isDueTodayOrOverdue) "ধারের তারিখ হয়েছে: $kind" else "আগামীকাল তারিখ: $kind"
      }
    val body =
      if (language == AppLanguage.ENGLISH) {
        "Remaining $remStr" + if (dueLabel.isNotBlank()) " · Due $dueLabel" else ""
      } else {
        "বাকি $remStr" + if (dueLabel.isNotBlank()) " · তারিখ $dueLabel" else ""
      }
    val paidBtn = if (language == AppLanguage.ENGLISH) "Mark Paid" else "পরিশোধ হয়েছে"
    val snoozeBtn = if (language == AppLanguage.ENGLISH) "1 day later" else "১ দিন পরে"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .addAction(0, paidBtn, markPaidPendingIntent)
        .addAction(0, snoozeBtn, snoozePendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showShopLimitAlertNotification(
    context: Context,
    shop: ShopEntity,
    owedAmount: Double,
    limitAmount: Double,
    thresholdPercent: Int,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForShopLimit(shop.id, thresholdPercent)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "shops")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        420_000 + (abs(shop.id) % 10_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val owedStr = BengaliFormatters.formatTaka(owedAmount, language = language)
    val limitStr = BengaliFormatters.formatTaka(limitAmount, language = language)
    val title =
      if (language == AppLanguage.ENGLISH) {
        if (thresholdPercent >= 100) "${shop.name}: Credit limit exceeded!"
        else "${shop.name}: 80% credit limit reached"
      } else {
        if (thresholdPercent >= 100) "${shop.name}: বাকির সীমা ছাড়িয়ে গেছে!"
        else "${shop.name}: বাকির সীমার ৮০% পূর্ণ হয়েছে"
      }
    val body =
      if (language == AppLanguage.ENGLISH) "Owed $owedStr / Limit $limitStr"
      else "বাকি $owedStr / সীমা $limitStr"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showShopDueNotification(
    context: Context,
    shop: ShopEntity,
    owedAmount: Double,
    isDueTodayOrOverdue: Boolean,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForShopReminder(shop.id)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "shops")
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        445_000 + (abs(shop.id) % 10_000L).toInt(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val markPaidIntent =
      Intent(context, ShopReminderActionReceiver::class.java).apply {
        action = ShopReminderActionReceiver.ACTION_MARK_SHOP_PAID
        putExtra(ShopReminderActionReceiver.EXTRA_SHOP_ID, shop.id)
        putExtra(ShopReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val markPaidPendingIntent =
      PendingIntent.getBroadcast(
        context,
        465_000 + (abs(shop.id) % 10_000L).toInt(),
        markPaidIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, ShopReminderActionReceiver::class.java).apply {
        action = ShopReminderActionReceiver.ACTION_SNOOZE_SHOP_1D
        putExtra(ShopReminderActionReceiver.EXTRA_SHOP_ID, shop.id)
        putExtra(ShopReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val snoozePendingIntent =
      PendingIntent.getBroadcast(
        context,
        475_000 + (abs(shop.id) % 10_000L).toInt(),
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val owedStr = BengaliFormatters.formatTaka(owedAmount, language = language)
    val dueLabel =
      shop.dueDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, language) }.orEmpty()
    val title =
      if (language == AppLanguage.ENGLISH) {
        if (isDueTodayOrOverdue) "Shop Payment Due: ${shop.name}"
        else "Tomorrow Due: ${shop.name}"
      } else {
        if (isDueTodayOrOverdue) "দোকানের বাকি শোধের তারিখ: ${shop.name}"
        else "আগামীকাল দোকানের বাকি শোধ: ${shop.name}"
      }
    val body =
      if (language == AppLanguage.ENGLISH) {
        "Owed $owedStr" + if (dueLabel.isNotBlank()) " · Due $dueLabel" else ""
      } else {
        "বাকি $owedStr" + if (dueLabel.isNotBlank()) " · তারিখ $dueLabel" else ""
      }
    val paidBtn = if (language == AppLanguage.ENGLISH) "Paid" else "শোধ করেছি"
    val snoozeBtn = if (language == AppLanguage.ENGLISH) "Remind later" else "পরে মনে করাও"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .addAction(0, paidBtn, markPaidPendingIntent)
        .addAction(0, snoozeBtn, snoozePendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun showAfterSalaryShopPayNotification(
    context: Context,
    totalOwed: Double,
    cycleKey: String,
    language: AppLanguage,
  ) {
    if (!areNotificationsEnabled(context)) return
    ensureChannel(context, language)

    val notifId = notificationIdForSalaryShopReminder()
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "pay_shops")
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        485_001,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val ackIntent =
      Intent(context, ShopReminderActionReceiver::class.java).apply {
        action = ShopReminderActionReceiver.ACTION_SALARY_SHOPS_ACK
        putExtra(ShopReminderActionReceiver.EXTRA_CYCLE_KEY, cycleKey)
        putExtra(ShopReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val ackPendingIntent =
      PendingIntent.getBroadcast(
        context,
        485_002,
        ackIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, ShopReminderActionReceiver::class.java).apply {
        action = ShopReminderActionReceiver.ACTION_SALARY_SHOPS_SNOOZE_1D
        putExtra(ShopReminderActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
      }
    val snoozePendingIntent =
      PendingIntent.getBroadcast(
        context,
        485_003,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val owedStr = BengaliFormatters.formatTaka(totalOwed, language = language)
    val title =
      if (language == AppLanguage.ENGLISH) "Got salary? Pay off shop credit"
      else "বেতন পেয়েছেন? দোকানের বাকি শোধ করুন"
    val body =
      if (language == AppLanguage.ENGLISH) "Total shop credit owed: $owedStr"
      else "দোকানগুলোতে মোট বাকি $owedStr"
    val paidBtn = if (language == AppLanguage.ENGLISH) "Done" else "শোধ করেছি"
    val snoozeBtn = if (language == AppLanguage.ENGLISH) "Remind later" else "পরে মনে করাও"
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setSound(defaultSoundUri)
        .setVibrate(REMINDER_VIBRATION_PATTERN)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .addAction(0, paidBtn, ackPendingIntent)
        .addAction(0, snoozeBtn, snoozePendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  fun currentDhakaDateAndTime(): Pair<String, String> {
    val tz = TimeZone.getTimeZone(DHAKA_TZ_ID)
    val cal = Calendar.getInstance(tz, Locale.US)
    val dateIso =
      String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    val timeHm =
      String.format(
        Locale.US,
        "%02d:%02d",
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
      )
    return dateIso to timeHm
  }

  fun classifyReminders(
    items: List<TodoItemEntity>,
    currentDateIso: String,
    currentTimeHm: String,
  ): DueRemindersSnapshot {
    val overdue = mutableListOf<TodoItemEntity>()
    val todayUpcoming = mutableListOf<TodoItemEntity>()
    val dueNow = mutableListOf<TodoItemEntity>()

    items
      .asSequence()
      .filter { !it.isDone && it.hasReminder }
      .forEach { item ->
        val dateIso = item.reminderDateIso ?: return@forEach
        val timeHm = item.reminderTime ?: return@forEach
        val slotKey = "${dateIso}T${timeHm}"

        when {
          dateIso < currentDateIso -> {
            overdue.add(item)
          }
          dateIso == currentDateIso && timeHm <= currentTimeHm -> {
            overdue.add(item)
            if (item.lastTriggeredKey != slotKey) {
              dueNow.add(item)
            }
          }
          dateIso == currentDateIso && timeHm > currentTimeHm -> {
            todayUpcoming.add(item)
          }
        }
      }

    return DueRemindersSnapshot(
      overdueItems =
        overdue.sortedWith(
          compareBy<TodoItemEntity> { it.reminderDateIso }.thenBy { it.reminderTime }
        ),
      todayUpcomingItems = todayUpcoming.sortedBy { it.reminderTime },
      newlyDueToAlert = dueNow,
    )
  }

  fun nextOccurrenceDateIso(dateIso: String, repeat: ReminderRepeat): String? {
    val parts = dateIso.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val tz = TimeZone.getTimeZone(DHAKA_TZ_ID)
    val cal =
      Calendar.getInstance(tz, Locale.US).apply {
        set(y, m, d)
      }
    when (repeat) {
      ReminderRepeat.NONE -> return null
      ReminderRepeat.DAILY -> cal.add(Calendar.DAY_OF_MONTH, 1)
      ReminderRepeat.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, 7)
      ReminderRepeat.MONTHLY -> cal.add(Calendar.MONTH, 1)
    }
    return String.format(
      Locale.US,
      "%04d-%02d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun formatTimeLabel(timeHm: String, language: AppLanguage): String {
    val parts = timeHm.split(":")
    val hour24 = parts.getOrNull(0)?.toIntOrNull() ?: return timeHm
    val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val minStr = min.toString().padStart(2, '0')
    val isPm = hour24 >= 12
    val hour12 =
      when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
    return if (language == AppLanguage.ENGLISH) {
      val suffix = if (isPm) "PM" else "AM"
      "$hour12:$minStr $suffix"
    } else {
      val period =
        when (hour24) {
          in 5..11 -> "সকাল"
          in 12..15 -> "দুপুর"
          in 16..17 -> "বিকেল"
          in 18..19 -> "সন্ধ্যা"
          else -> "রাত"
        }
      "$period ${BengaliFormatters.toBengaliInt(hour12)}:${BengaliFormatters.toBengaliDigits(minStr)}"
    }
  }
}
