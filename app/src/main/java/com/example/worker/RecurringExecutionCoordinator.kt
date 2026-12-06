package com.example.worker

import android.content.Context
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.CategoryCatalog
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.ui.theme.AppLanguage
import com.example.util.BengaliFormatters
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

      RecurringRunSummary(createdExpenseIds = createdIds, remindedRuleIds = remindedIds)
    }
}
