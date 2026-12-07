package com.example.worker

import android.content.Context
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.CategoryCatalog
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.WalletEntity
import com.example.ui.theme.AppLanguage
import com.example.util.BengaliFormatters
import com.example.util.MoneyManagerEngine
import com.example.util.PeriodAnalyticsEngine
import com.example.util.RecurringScheduleEngine
import com.example.util.ReminderNotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class RecurringRunSummary(
  val createdExpenseIds: List<Long> = emptyList(),
  val remindedRuleIds: List<Long> = emptyList(),
)

object RecurringExecutionCoordinator {
  private val runMutex = Mutex()

  suspend fun processDueRulesAndReminders(
    context: Context,
    todayIso: String = ReminderNotificationHelper.currentDhakaDateAndTime().first,
    databaseOverride: AppDatabase? = null,
  ): RecurringRunSummary =
    runMutex.withLock {
      val appCtx = context.applicationContext
      val db = databaseOverride ?: AppDatabase.getInstance(appCtx)
      val repo = ExpenseRepository(db)
      val prefs = AppPreferencesRepository(appCtx)

      repo.ensureCategoriesSeeded()
      val language = runCatching { prefs.appLanguage.first() }.getOrDefault(AppLanguage.BENGALI)
      val alertsEnabled =
        runCatching { prefs.categoryBudgetAlertsEnabled.first() }.getOrDefault(true)
      val categoryEntities = repo.getAllCategoriesSnapshot()
      val categoryItems = categoryEntities.map { CategoryCatalog.fromEntity(it) }
      val rules = repo.getAllRecurringRulesSnapshot()

      val createdIds = mutableListOf<Long>()
      val remindedIds = mutableListOf<Long>()
      val affectedCategoryMonths = linkedSetOf<Pair<Long, String>>()

      for (rule in rules) {
        if (rule.isPaused) continue
        var workingRule = rule

        // Check pre-due reminder first so same-day (0 days) reminders can fire once cleanly
        val reminderDueIso = RecurringScheduleEngine.upcomingReminderDueDate(workingRule, todayIso)
        if (reminderDueIso != null) {
          ReminderNotificationHelper.showRecurringUpcomingNotification(
            context = appCtx,
            rule = workingRule,
            dueDateIso = reminderDueIso,
            language = language,
          )
          workingRule = workingRule.copy(lastRemindedDueDateIso = reminderDueIso)
          repo.saveRecurringRule(workingRule)
          remindedIds.add(workingRule.id)
        }

        val dueDates = RecurringScheduleEngine.dueDatesUpTo(workingRule, todayIso)
        if (dueDates.isNotEmpty()) {
          var latestSavedExpense: ExpenseEntity? = null
          for (dueIso in dueDates) {
            val alreadyExists = repo.existsForRecurringDue(workingRule.id, dueIso)
            if (!alreadyExists) {
              val ym = BengaliFormatters.yearMonthFromDate(dueIso)
              val newExpense =
                ExpenseEntity(
                  amount = workingRule.amount,
                  itemName = workingRule.itemName,
                  category = workingRule.category,
                  categoryId = workingRule.categoryId,
                  place = workingRule.place,
                  note = "",
                  dateIso = dueIso,
                  yearMonth = ym,
                  isNeeded = workingRule.isNeeded,
                  createdAt = System.currentTimeMillis(),
                  isAutoCreated = true,
                  recurringRuleId = workingRule.id,
                  recurringDueDateIso = dueIso,
                  walletId = workingRule.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID,
                )
              val newId = repo.saveExpense(newExpense)
              val saved = repo.getExpenseById(newId) ?: newExpense.copy(id = newId)
              createdIds.add(newId)
              latestSavedExpense = saved
              affectedCategoryMonths.add(saved.categoryId to ym)
            }
          }
          workingRule = workingRule.copy(lastProcessedDateIso = dueDates.last())
          repo.saveRecurringRule(workingRule)

          if (latestSavedExpense != null) {
            ReminderNotificationHelper.showRecurringCreatedNotification(
              context = appCtx,
              expense = latestSavedExpense,
              language = language,
            )
          }
        }
      }

      val allPeriods = repo.getAllPeriodsSnapshot()

      if (alertsEnabled && affectedCategoryMonths.isNotEmpty()) {
        val allExpenses = repo.getAllExpensesSnapshot()
        for ((catId, ym) in affectedCategoryMonths) {
          val catItem = categoryItems.firstOrNull { !it.isIncome && it.id == catId } ?: continue
          val budget = catItem.monthlyBudget ?: continue
          if (budget <= 0.0) continue

          val matchingPeriod =
            if (allPeriods.isNotEmpty()) {
              allPeriods.firstOrNull { it.isOpen }
            } else null

          val (spent, alertScopeKey, periodLabel) =
            if (matchingPeriod != null) {
              val periodSpent =
                allExpenses
                  .filter {
                    PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, matchingPeriod) &&
                      (it.categoryId == catId ||
                        (it.categoryId <= 0L && it.category.equals(catItem.key, ignoreCase = true)))
                  }
                  .sumOf { it.amount }
              val pLabel =
                PeriodAnalyticsEngine.formatPeriodRangeLabel(
                  matchingPeriod.startDate,
                  matchingPeriod.endDate,
                  language,
                )
              Triple(periodSpent, "period_${matchingPeriod.id}", pLabel)
            } else {
              val monthSpent =
                allExpenses
                  .filter {
                    it.yearMonth == ym &&
                      (it.categoryId == catId ||
                        (it.categoryId <= 0L && it.category.equals(catItem.key, ignoreCase = true)))
                  }
                  .sumOf { it.amount }
              Triple(monthSpent, ym, "")
            }

          val ratio = spent / budget
          if (ratio >= 1.0) {
            val alertKey = "$alertScopeKey|$catId|100"
            if (prefs.markCategoryBudgetAlertTriggered(alertKey)) {
              ReminderNotificationHelper.showCategoryBudgetAlertNotification(
                context = appCtx,
                categoryName = catItem.label(language),
                spent = spent,
                budget = budget,
                thresholdPercent = 100,
                yearMonth = ym,
                categoryId = catId,
                language = language,
                periodLabel = periodLabel,
              )
            }
          } else if (ratio >= 0.80) {
            val alertKey = "$alertScopeKey|$catId|80"
            if (prefs.markCategoryBudgetAlertTriggered(alertKey)) {
              ReminderNotificationHelper.showCategoryBudgetAlertNotification(
                context = appCtx,
                categoryName = catItem.label(language),
                spent = spent,
                budget = budget,
                thresholdPercent = 80,
                yearMonth = ym,
                categoryId = catId,
                language = language,
                periodLabel = periodLabel,
              )
            }
          }
        }
      }

      // Salary day close-period reminder (sent once per open period & expected salary date)
      val openPeriod = allPeriods.firstOrNull { it.isOpen }
      val expectedSalaryDay = runCatching { prefs.expectedSalaryDay.first() }.getOrNull()
      val lastRemindedKey = runCatching { prefs.lastSalaryReminderPeriodKey.first() }.getOrNull()
      val (salaryDue, reminderKey) =
        PeriodAnalyticsEngine.isSalaryReminderDue(
          openPeriod = openPeriod,
          expectedSalaryDay = expectedSalaryDay,
          todayIso = todayIso,
          lastSentKey = lastRemindedKey,
        )
      if (salaryDue && openPeriod != null && reminderKey != null) {
        ReminderNotificationHelper.showSalaryDayClosePeriodNotification(
          context = appCtx,
          openPeriod = openPeriod,
          language = language,
        )
        prefs.markSalaryReminderSent(reminderKey)
      }

      evaluateAmarTakaNotificationsLocked(
        appCtx = appCtx,
        repo = repo,
        prefs = prefs,
        todayIso = todayIso,
        language = language,
      )

      RecurringRunSummary(createdExpenseIds = createdIds, remindedRuleIds = remindedIds)
    }

  suspend fun evaluateAmarTakaNotifications(
    context: Context,
    todayIso: String = ReminderNotificationHelper.currentDhakaDateAndTime().first,
    databaseOverride: AppDatabase? = null,
  ) {
    val appCtx = context.applicationContext
    val db = databaseOverride ?: AppDatabase.getInstance(appCtx)
    val repo = ExpenseRepository(db)
    val prefs = AppPreferencesRepository(appCtx)
    val language = runCatching { prefs.appLanguage.first() }.getOrDefault(AppLanguage.BENGALI)
    evaluateAmarTakaNotificationsLocked(
      appCtx = appCtx,
      repo = repo,
      prefs = prefs,
      todayIso = todayIso,
      language = language,
    )
  }

  private suspend fun evaluateAmarTakaNotificationsLocked(
    appCtx: Context,
    repo: ExpenseRepository,
    prefs: AppPreferencesRepository,
    todayIso: String,
    language: AppLanguage,
  ) {
    repo.ensureDefaultWalletSeeded()
    val wallets = repo.getAllWalletsSnapshot()
    val expenses = repo.getAllExpensesSnapshot()
    val incomes = repo.getAllIncomesSnapshot()
    val transfers = repo.getAllWalletTransfersSnapshot()
    val goals = repo.getAllSavingsGoalsSnapshot()
    val savingsTxs = repo.getAllSavingsGoalTransactionsSnapshot()
    val debts = repo.getAllDebtsSnapshot()
    val debtPayments = repo.getAllDebtPaymentsSnapshot()
    val shops = repo.getAllShopsSnapshot()
    val creditPurchases = repo.getAllCreditPurchasesSnapshot()
    val creditItems = repo.getAllCreditPurchaseItemsSnapshot()
    val shopPayments = repo.getAllShopPaymentsSnapshot()

    // 1. Wallet low-balance alerts (with recovery clear so future drops alert again)
    val walletOverview =
      MoneyManagerEngine.computeWalletOverview(
        wallets = wallets,
        expenses = expenses,
        incomes = incomes,
        transfers = transfers,
        savingsTransactions = savingsTxs,
        debts = debts,
        debtPayments = debtPayments,
        shopPayments = shopPayments,
      )
    val triggeredWalletKeys =
      runCatching { prefs.triggeredWalletLowBalanceAlerts.first() }.getOrDefault(emptySet())
    MoneyManagerEngine.findWalletsRecoveredAboveThreshold(
      summaries = walletOverview.allSummaries,
      alreadyTriggeredKeys = triggeredWalletKeys,
    ).forEach { recoveredKey ->
      prefs.clearWalletLowBalanceAlertKey(recoveredKey)
    }
    val updatedTriggeredKeys =
      runCatching { prefs.triggeredWalletLowBalanceAlerts.first() }.getOrDefault(emptySet())
    MoneyManagerEngine.findDueWalletLowBalanceAlerts(
      summaries = walletOverview.allSummaries,
      alreadyTriggeredKeys = updatedTriggeredKeys,
    ).forEach { lowSummary ->
      if (prefs.markWalletLowBalanceAlertTriggered(lowSummary.wallet.id)) {
        ReminderNotificationHelper.showWalletLowBalanceNotification(
          context = appCtx,
          wallet = lowSummary.wallet,
          currentBalance = lowSummary.balance,
          language = language,
        )
      }
    }

    // 2. Savings goal monthly deposit reminders
    val goalSummaries =
      MoneyManagerEngine.computeSavingsGoalSummaries(
        goals = goals,
        transactions = savingsTxs,
        todayIso = todayIso,
        language = language,
      ).associateBy { it.goal.id }
    val currentYm = BengaliFormatters.yearMonthFromDate(todayIso)
    MoneyManagerEngine.findDueSavingsGoalReminders(goals = goals, todayIso = todayIso).forEach { goal ->
      val saved = goalSummaries[goal.id]?.savedAmount ?: goal.startingAmount
      ReminderNotificationHelper.showSavingsGoalReminderNotification(
        context = appCtx,
        goal = goal,
        savedAmount = saved,
        language = language,
      )
      repo.markSavingsGoalReminded(goal.id, currentYm)
    }

    // 3. Debt due-today / 1-day-before reminders
    MoneyManagerEngine.findDueDebtReminders(
      debts = debts,
      payments = debtPayments,
      todayIso = todayIso,
    ).forEach { due ->
      ReminderNotificationHelper.showDebtDueNotification(
        context = appCtx,
        debt = due.debt,
        remainingAmount = due.remainingAmount,
        isDueTodayOrOverdue = due.isDueTodayOrOverdue,
        language = language,
      )
      repo.markDebtReminded(due.debt.id, due.reminderKey)
    }

    // 4. Shop credit limit alerts (80%/100% + recovery clear), due-date & salary-day reminders
    val openPeriod = repo.getOpenPeriodSnapshot()
    val shopOverview =
      MoneyManagerEngine.computeShopOverview(
        shops = shops,
        creditPurchases = creditPurchases,
        creditItems = creditItems,
        shopPayments = shopPayments,
        expenses = expenses,
        wallets = wallets,
        currentPeriod = openPeriod,
        todayIso = todayIso,
        language = language,
      )
    val triggeredShopKeys =
      runCatching { prefs.triggeredShopLimitAlerts.first() }.getOrDefault(emptySet())
    MoneyManagerEngine.findShopsRecoveredBelowLimit(
      summaries = shopOverview.allSummaries,
      alreadyTriggeredKeys = triggeredShopKeys,
    ).forEach { recoveredKey ->
      prefs.clearShopLimitAlertKey(recoveredKey)
    }
    val updatedShopTriggeredKeys =
      runCatching { prefs.triggeredShopLimitAlerts.first() }.getOrDefault(emptySet())
    MoneyManagerEngine.findDueShopLimitAlerts(
      summaries = shopOverview.allSummaries,
      alreadyTriggeredKeys = updatedShopTriggeredKeys,
    ).forEach { alert ->
      if (prefs.markShopLimitAlertTriggered(alert.alertKey)) {
        ReminderNotificationHelper.showShopLimitAlertNotification(
          context = appCtx,
          shop = alert.shop,
          owedAmount = alert.owedAmount,
          limitAmount = alert.limitAmount,
          thresholdPercent = alert.thresholdPercent,
          language = language,
        )
      }
    }

    MoneyManagerEngine.findDueShopPaymentReminders(
      summaries = shopOverview.allSummaries,
      todayIso = todayIso,
    ).forEach { due ->
      ReminderNotificationHelper.showShopDueNotification(
        context = appCtx,
        shop = due.shop,
        owedAmount = due.owedAmount,
        isDueTodayOrOverdue = due.isDueTodayOrOverdue,
        language = language,
      )
      repo.markShopReminded(due.shop.id, due.reminderKey)
    }

    val expectedSalaryDay = runCatching { prefs.expectedSalaryDay.first() }.getOrNull()
    val salaryShopAckKey = runCatching { prefs.salaryShopReminderAckKey.first() }.getOrNull()
    val salaryShopSnoozeIso = runCatching { prefs.salaryShopReminderSnoozeIso.first() }.getOrNull()
    val (afterSalaryDue, cycleKey) =
      MoneyManagerEngine.isAfterSalaryShopReminderDue(
        openPeriod = openPeriod,
        expectedSalaryDay = expectedSalaryDay,
        todayIso = todayIso,
        totalOwed = shopOverview.totalOwed,
        lastAcknowledgedKey = salaryShopAckKey,
        snoozedUntilIso = salaryShopSnoozeIso,
      )
    if (afterSalaryDue && cycleKey != null && shopOverview.totalOwed > 0.01) {
      ReminderNotificationHelper.showAfterSalaryShopPayNotification(
        context = appCtx,
        totalOwed = shopOverview.totalOwed,
        cycleKey = cycleKey,
        language = language,
      )
    }
  }
}
