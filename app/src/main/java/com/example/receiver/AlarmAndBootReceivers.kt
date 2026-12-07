package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.ExpenseRepository
import com.example.data.ReminderRepeat
import com.example.ui.theme.AppLanguage
import com.example.util.BengaliFormatters
import com.example.util.ReminderNotificationHelper
import com.example.util.TaskReminderScheduler
import com.example.worker.RecurringExecutionCoordinator
import com.example.worker.RecurringExpenseScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val itemId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, -1L)
    if (itemId <= 0L) return
    val isSnooze = intent.getBooleanExtra(TaskReminderScheduler.EXTRA_IS_SNOOZE, false)

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appCtx = context.applicationContext
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        val prefs = AppPreferencesRepository(appCtx)
        val lang = runCatching { prefs.appLanguage.first() }.getOrDefault(AppLanguage.BENGALI)

        val item = repo.getTodoItemById(itemId) ?: return@launch
        if (item.isDone || (!item.hasReminder && !isSnooze)) return@launch

        ReminderNotificationHelper.showReminderNotification(
          context = appCtx,
          item = item,
          language = lang,
        )

        if (!isSnooze) {
          val slotKey = item.reminderSlotKey
          if (item.repeatEnum != ReminderRepeat.NONE && !item.reminderDateIso.isNullOrBlank()) {
            val nextDate =
              ReminderNotificationHelper.nextOccurrenceDateIso(item.reminderDateIso, item.repeatEnum)
            val updated =
              if (nextDate != null) {
                item.copy(reminderDateIso = nextDate, lastTriggeredKey = slotKey)
              } else {
                item.copy(lastTriggeredKey = slotKey)
              }
            repo.saveTodoItem(updated)
            TaskReminderScheduler.scheduleTaskReminder(appCtx, updated)
          } else {
            repo.saveTodoItem(item.copy(lastTriggeredKey = slotKey))
          }
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }
}

class TaskReminderActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val itemId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, -1L)
    if (itemId <= 0L) return
    val appCtx = context.applicationContext

    ReminderNotificationHelper.cancelReminderNotification(appCtx, itemId)

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        when (action) {
          ACTION_MARK_DONE -> {
            TaskReminderScheduler.cancelSnoozedTaskReminder(appCtx, itemId)
            val item = repo.getTodoItemById(itemId) ?: return@launch
            if (item.repeatEnum == ReminderRepeat.NONE) {
              TaskReminderScheduler.cancelTaskReminder(appCtx, itemId)
              repo.saveTodoItem(item.copy(isDone = true))
            } else if (
              item.lastTriggeredKey != item.reminderSlotKey && !item.reminderDateIso.isNullOrBlank()
            ) {
              val nextDate =
                ReminderNotificationHelper.nextOccurrenceDateIso(
                  item.reminderDateIso,
                  item.repeatEnum,
                )
              if (nextDate != null) {
                val updated = item.copy(reminderDateIso = nextDate, lastTriggeredKey = null)
                repo.saveTodoItem(updated)
                TaskReminderScheduler.scheduleTaskReminder(appCtx, updated)
              }
            }
          }
          ACTION_SNOOZE_10M -> {
            val triggerAt = System.currentTimeMillis() + 10 * 60_000L
            TaskReminderScheduler.scheduleSnoozedTaskReminder(appCtx, itemId, triggerAt)
          }
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }

  companion object {
    const val ACTION_MARK_DONE = "com.example.action.TASK_REMINDER_MARK_DONE"
    const val ACTION_SNOOZE_10M = "com.example.action.TASK_REMINDER_SNOOZE_10M"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  }
}

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val valid =
      action == Intent.ACTION_BOOT_COMPLETED ||
        action == Intent.ACTION_MY_PACKAGE_REPLACED ||
        action == Intent.ACTION_DATE_CHANGED ||
        action == Intent.ACTION_TIME_CHANGED ||
        action == Intent.ACTION_TIMEZONE_CHANGED
    if (!valid) return

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appCtx = context.applicationContext
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        val prefs = AppPreferencesRepository(appCtx)
        val lang = runCatching { prefs.appLanguage.first() }.getOrDefault(AppLanguage.BENGALI)
        ReminderNotificationHelper.ensureChannel(appCtx, lang)

        val items = repo.getAllTodoItemsSnapshot()
        TaskReminderScheduler.rescheduleAllTaskReminders(appCtx, items)
        RecurringExpenseScheduler.ensureDailyScheduled(appCtx)
        RecurringExecutionCoordinator.processDueRulesAndReminders(appCtx)
      } finally {
        pendingResult?.finish()
      }
    }
  }
}

class RecurringExpenseActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ACTION_CANCEL_AUTO_EXPENSE) return
    val expenseId = intent.getLongExtra(EXTRA_EXPENSE_ID, -1L)
    if (expenseId <= 0L) return
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
    val appCtx = context.applicationContext

    if (notificationId > 0) {
      ReminderNotificationHelper.cancelNotificationById(appCtx, notificationId)
    }

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        repo.deleteExpenseById(expenseId)
      } finally {
        pendingResult?.finish()
      }
    }
  }

  companion object {
    const val ACTION_CANCEL_AUTO_EXPENSE = "com.example.action.RECURRING_CANCEL_AUTO_EXPENSE"
    const val EXTRA_EXPENSE_ID = "extra_recurring_expense_id"
    const val EXTRA_NOTIFICATION_ID = "extra_recurring_notification_id"
  }
}

class DebtReminderActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val debtId = intent.getLongExtra(EXTRA_DEBT_ID, -1L)
    if (debtId <= 0L) return
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
    val appCtx = context.applicationContext

    if (notificationId > 0) {
      ReminderNotificationHelper.cancelNotificationById(appCtx, notificationId)
    } else {
      ReminderNotificationHelper.cancelDebtReminderNotification(appCtx, debtId)
    }

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        val todayIso = ReminderNotificationHelper.currentDhakaDateAndTime().first
        when (action) {
          ACTION_MARK_DEBT_PAID -> {
            repo.markDebtSettledInFullTransaction(debtId = debtId, todayIso = todayIso)
          }
          ACTION_SNOOZE_DEBT_1D -> {
            val tomorrowIso = BengaliFormatters.shiftDaysIso(todayIso, 1)
            repo.snoozeDebtReminderTransaction(debtId = debtId, snoozeUntilIso = tomorrowIso)
          }
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }

  companion object {
    const val ACTION_MARK_DEBT_PAID = "com.example.action.DEBT_MARK_PAID"
    const val ACTION_SNOOZE_DEBT_1D = "com.example.action.DEBT_SNOOZE_1D"
    const val EXTRA_DEBT_ID = "extra_debt_id"
    const val EXTRA_NOTIFICATION_ID = "extra_debt_notification_id"
  }
}

class ShopReminderActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
    val shopId = intent.getLongExtra(EXTRA_SHOP_ID, -1L)
    val cycleKey = intent.getStringExtra(EXTRA_CYCLE_KEY).orEmpty()
    val appCtx = context.applicationContext

    if (notificationId > 0) {
      ReminderNotificationHelper.cancelNotificationById(appCtx, notificationId)
    } else if (shopId > 0L) {
      ReminderNotificationHelper.cancelShopReminderNotification(appCtx, shopId)
    } else {
      ReminderNotificationHelper.cancelSalaryShopReminderNotification(appCtx)
    }

    val pendingResult: PendingResult? = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = AppDatabase.getInstance(appCtx)
        val repo = ExpenseRepository(db)
        val prefs = AppPreferencesRepository(appCtx)
        val todayIso = ReminderNotificationHelper.currentDhakaDateAndTime().first
        when (action) {
          ACTION_MARK_SHOP_PAID -> {
            if (shopId > 0L) {
              val walletId = runCatching { prefs.lastUsedWalletId.first() }.getOrDefault(1L)
              repo.markShopPaidInFullOnReminder(
                shopId = shopId,
                fallbackWalletId = walletId,
                todayIso = todayIso,
              )
            }
          }
          ACTION_SNOOZE_SHOP_1D -> {
            if (shopId > 0L) {
              val tomorrowIso = BengaliFormatters.shiftDaysIso(todayIso, 1)
              repo.snoozeShopReminderTransaction(shopId = shopId, snoozeUntilIso = tomorrowIso)
            }
          }
          ACTION_SALARY_SHOPS_ACK -> {
            if (cycleKey.isNotBlank()) {
              prefs.markSalaryShopReminderAcknowledged(cycleKey)
            }
          }
          ACTION_SALARY_SHOPS_SNOOZE_1D -> {
            val tomorrowIso = BengaliFormatters.shiftDaysIso(todayIso, 1)
            prefs.snoozeSalaryShopReminder(tomorrowIso)
          }
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }

  companion object {
    const val ACTION_MARK_SHOP_PAID = "com.example.action.SHOP_MARK_PAID"
    const val ACTION_SNOOZE_SHOP_1D = "com.example.action.SHOP_SNOOZE_1D"
    const val ACTION_SALARY_SHOPS_ACK = "com.example.action.SALARY_SHOPS_ACK"
    const val ACTION_SALARY_SHOPS_SNOOZE_1D = "com.example.action.SALARY_SHOPS_SNOOZE_1D"
    const val EXTRA_SHOP_ID = "extra_shop_id"
    const val EXTRA_CYCLE_KEY = "extra_cycle_key"
    const val EXTRA_NOTIFICATION_ID = "extra_shop_notification_id"
  }
}
