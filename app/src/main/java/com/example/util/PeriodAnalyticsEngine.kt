package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.CategoryEntity
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.IncomeCategory
import com.example.data.IncomeEntity
import com.example.data.MonthlyBudgetEntity
import com.example.data.PeriodEntity
import com.example.data.SavingsGoalTransactionEntity
import com.example.data.SavingsTxType
import com.example.ui.theme.AppLanguage
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class SalaryCyclePaceResult(
  val daysRemaining: Int,
  val dailyAllowance: Double,
  val isWaitingForSalary: Boolean,
  val remainingOrOverspentAbs: Double,
  val isOverspent: Boolean,
  val formattedHint: String,
  val expectedSalaryDateIso: String? = null,
)

@Immutable
data class PeriodMetricsSummary(
  val period: PeriodEntity,
  val label: String,
  val spent: Double,
  val income: Double,
  val savings: Double,
  val savingsPercent: Int?,
  val neededSpent: Double,
  val unneededSpent: Double,
  val effectiveBudget: Double,
  val budgetRemaining: Double,
  val entryCount: Int,
  val savingsDeposited: Double = 0.0,
  val savingsWithdrawn: Double = 0.0,
  val netSavingsContribution: Double = 0.0,
  val creditSpent: Double = 0.0,
  val cashSpent: Double = 0.0,
)

@Immutable
data class CategoryDiffItem(
  val categoryId: Long,
  val categoryName: String,
  val iconKey: String,
  val colorHex: Long,
  val currentAmount: Double,
  val previousAmount: Double,
  val deltaAmount: Double,
  val deltaPercent: Int?,
)

@Immutable
data class PeriodComparisonResult(
  val current: PeriodMetricsSummary,
  val previous: PeriodMetricsSummary,
  val spentDelta: Double,
  val spentDeltaPercent: Int?,
  val incomeDelta: Double,
  val incomeDeltaPercent: Int?,
  val savingsDelta: Double,
  val savingsDeltaPercent: Int?,
  val categoryDiffs: List<CategoryDiffItem>,
  val biggestIncrease: CategoryDiffItem?,
  val biggestDecrease: CategoryDiffItem?,
)

@Immutable
data class YearlyPeriodBarPoint(
  val periodId: Long,
  val shortLabel: String,
  val fullLabel: String,
  val income: Double,
  val expense: Double,
  val savings: Double,
)

@Immutable
data class YearlyCategoryShareItem(
  val categoryId: Long,
  val categoryName: String,
  val iconKey: String,
  val colorHex: Long,
  val totalAmount: Double,
  val sharePercent: Float,
)

@Immutable
data class YearlyReportSummary(
  val periodsCount: Int = 0,
  val rangeLabel: String = "",
  val totalIncome: Double = 0.0,
  val totalExpense: Double = 0.0,
  val totalSavings: Double = 0.0,
  val avgIncomePerPeriod: Double = 0.0,
  val avgExpensePerPeriod: Double = 0.0,
  val avgSavingsPerPeriod: Double = 0.0,
  val periodPoints: List<YearlyPeriodBarPoint> = emptyList(),
  val topCategories: List<YearlyCategoryShareItem> = emptyList(),
)

enum class SearchPeriodFilter {
  CURRENT,
  PREVIOUS,
  ALL,
  CUSTOM,
}

enum class SearchEntryTypeFilter {
  ALL,
  EXPENSE,
  INCOME,
}

enum class SearchNecessityFilter {
  ALL,
  NEEDED,
  UNNEEDED,
}

enum class SearchSortOption {
  DATE_DESC,
  DATE_ASC,
  AMOUNT_DESC,
  AMOUNT_ASC,
}

@Immutable
data class SearchCriteria(
  val query: String = "",
  val periodFilter: SearchPeriodFilter = SearchPeriodFilter.ALL,
  val customStartIso: String? = null,
  val customEndIso: String? = null,
  val selectedCategoryIds: Set<Long> = emptySet(),
  val necessityFilter: SearchNecessityFilter = SearchNecessityFilter.ALL,
  val minAmount: Double? = null,
  val maxAmount: Double? = null,
  val entryTypeFilter: SearchEntryTypeFilter = SearchEntryTypeFilter.ALL,
  val sortOption: SearchSortOption = SearchSortOption.DATE_DESC,
)

@Immutable
data class SearchResultRow(
  val key: String,
  val isIncome: Boolean,
  val expense: ExpenseEntity? = null,
  val income: IncomeEntity? = null,
  val title: String,
  val categoryId: Long,
  val categoryName: String,
  val categoryIconKey: String,
  val categoryColorHex: Long,
  val subtitle: String,
  val amount: Double,
  val dateIso: String,
  val isNeeded: Boolean = false,
  val isCreditPurchase: Boolean = false,
)

@Immutable
data class SearchResultsSummary(
  val rows: List<SearchResultRow> = emptyList(),
  val totalSpent: Double = 0.0,
  val totalIncome: Double = 0.0,
  val netAmount: Double = 0.0,
  val matchCount: Int = 0,
)

object PeriodAnalyticsEngine {

  fun formatPeriodRangeLabel(
    startIso: String,
    endIso: String?,
    language: AppLanguage = AppLanguage.BENGALI,
    includeYear: Boolean = false,
  ): String {
    if (startIso.isBlank()) return ""
    val startYear = startIso.take(4)
    val endYear = endIso?.take(4)
    val showYear = includeYear || (!endYear.isNullOrBlank() && endYear != startYear)
    val startLabel =
      BengaliFormatters.formatDayMonthFull(
        startIso,
        includeYear = showYear,
        language = language,
      )
    val endLabel =
      if (endIso.isNullOrBlank()) {
        if (language == AppLanguage.ENGLISH) "Ongoing" else "চলমান"
      } else {
        BengaliFormatters.formatDayMonthFull(
          endIso,
          includeYear = showYear,
          language = language,
        )
      }
    return "$startLabel – $endLabel"
  }

  fun formatShortPeriodAxisLabel(
    period: PeriodEntity,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val startShort = BengaliFormatters.formatBengaliShortDate(period.startDate, language)
    return if (period.endDate.isNullOrBlank()) {
      startShort
    } else {
      startShort
    }
  }

  fun fallbackOpenPeriod(
    todayIso: String = BengaliFormatters.currentDateIso(),
    defaultBudget: Double = 0.0,
  ): PeriodEntity {
    val ym = BengaliFormatters.yearMonthFromDate(todayIso)
    return PeriodEntity(
      id = 0L,
      startDate = BengaliFormatters.startOfMonthIso(ym),
      endDate = null,
      budget = defaultBudget,
      carryOver = 0.0,
      closedAt = null,
    )
  }

  fun isDateInPeriod(dateIso: String, period: PeriodEntity): Boolean {
    if (dateIso.isBlank() || period.startDate.isBlank()) return false
    return dateIso >= period.startDate && (period.endDate == null || dateIso <= period.endDate)
  }

  fun findPeriodForDate(dateIso: String, periods: List<PeriodEntity>): PeriodEntity? {
    val sorted = periods.sortedByDescending { it.startDate }
    return sorted.firstOrNull { isDateInPeriod(dateIso, it) }
  }

  fun buildBackfillPeriodsForHistory(
    initialStartDate: String,
    initialBudget: Double,
    existingExpenses: List<ExpenseEntity>,
    existingIncomes: List<IncomeEntity>,
    legacyBudgets: List<MonthlyBudgetEntity>,
    fallbackDefaultBudget: Double?,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<PeriodEntity> {
    val closedPeriods = mutableListOf<PeriodEntity>()
    val olderDates =
      (existingExpenses.map { it.dateIso } + existingIncomes.map { it.dateIso })
        .filter { it.isNotBlank() && it < initialStartDate }
    val olderYearMonths =
      olderDates
        .map { BengaliFormatters.yearMonthFromDate(it) }
        .distinct()
        .sorted()

    if (olderYearMonths.isNotEmpty()) {
      val dayBeforeInitial = BengaliFormatters.shiftDaysIso(initialStartDate, -1)
      olderYearMonths.forEach { ym ->
        val monthStart = BengaliFormatters.startOfMonthIso(ym)
        val monthEnd = BengaliFormatters.endOfMonthIso(ym)
        val boundedEnd = if (monthEnd <= dayBeforeInitial) monthEnd else dayBeforeInitial
        if (monthStart <= boundedEnd) {
          val budgetForMonth =
            legacyBudgets.firstOrNull { it.yearMonth == ym }?.limitAmount
              ?: fallbackDefaultBudget?.takeIf { it > 0.0 }
              ?: initialBudget.takeIf { it > 0.0 }
              ?: 0.0
          closedPeriods.add(
            PeriodEntity(
              id = 0L,
              startDate = monthStart,
              endDate = boundedEnd,
              budget = budgetForMonth,
              carryOver = 0.0,
              closedAt = nowMillis,
            )
          )
        }
      }
    }

    val openPeriod =
      PeriodEntity(
        id = 0L,
        startDate = initialStartDate,
        endDate = null,
        budget = initialBudget.coerceAtLeast(0.0),
        carryOver = 0.0,
        closedAt = null,
      )
    return closedPeriods + openPeriod
  }

  fun expectedSalaryDateForPeriod(periodStartIso: String, expectedSalaryDay: Int?): String? {
    val day = expectedSalaryDay?.takeIf { it in 1..31 } ?: return null
    val startYm = BengaliFormatters.yearMonthFromDate(periodStartIso)
    val sameMonthCandidate = BengaliFormatters.clampDayInYearMonth(startYm, day)
    if (
      sameMonthCandidate > periodStartIso &&
        BengaliFormatters.daysBetweenDates(periodStartIso, sameMonthCandidate) >= 14
    ) {
      return sameMonthCandidate
    }
    val nextYm = BengaliFormatters.shiftYearMonth(startYm, 1)
    return BengaliFormatters.clampDayInYearMonth(nextYm, day)
  }

  fun computeSalaryCyclePace(
    effectiveBudget: Double,
    spent: Double,
    period: PeriodEntity,
    expectedSalaryDay: Int?,
    todayIso: String,
    language: AppLanguage,
    hideBalance: Boolean = false,
  ): SalaryCyclePaceResult {
    val remaining = effectiveBudget - spent
    val isOverspent = remaining < 0.0
    val absRemaining = abs(remaining)

    if (!period.isOpen) {
      val hint =
        if (effectiveBudget > 0.0) {
          if (language == AppLanguage.ENGLISH) {
            "Budget ${BengaliFormatters.formatTakaMasked(effectiveBudget, hideBalance, language = language)} · Closed"
          } else {
            "মাসের বাজেট ${BengaliFormatters.formatTakaMasked(effectiveBudget, hideBalance, language = language)} · সমাপ্ত"
          }
        } else {
          formatPeriodRangeLabel(period.startDate, period.endDate, language)
        }
      return SalaryCyclePaceResult(
        daysRemaining = 0,
        dailyAllowance = 0.0,
        isWaitingForSalary = false,
        remainingOrOverspentAbs = absRemaining,
        isOverspent = isOverspent,
        formattedHint = hint,
      )
    }

    val expectedDate = expectedSalaryDateForPeriod(period.startDate, expectedSalaryDay)
    if (expectedDate != null && todayIso >= expectedDate) {
      val hint =
        if (language == AppLanguage.ENGLISH) {
          if (!isOverspent) {
            "Waiting for salary · ${BengaliFormatters.formatTakaMasked(remaining, hideBalance, language = language)} left today"
          } else {
            "Waiting for salary · ${BengaliFormatters.formatTakaMasked(absRemaining, hideBalance, language = language)} over budget"
          }
        } else {
          if (!isOverspent) {
            "বেতনের অপেক্ষায় · আজ পর্যন্ত ${BengaliFormatters.formatTakaMasked(remaining, hideBalance, language = language)} বাকি"
          } else {
            "বেতনের অপেক্ষায় · বাজেটের ${BengaliFormatters.formatTakaMasked(absRemaining, hideBalance, language = language)} বেশি খরচ"
          }
        }
      return SalaryCyclePaceResult(
        daysRemaining = 0,
        dailyAllowance = 0.0,
        isWaitingForSalary = true,
        remainingOrOverspentAbs = absRemaining,
        isOverspent = isOverspent,
        formattedHint = hint,
        expectedSalaryDateIso = expectedDate,
      )
    }

    val targetEnd =
      expectedDate
        ?: run {
          val startYm = BengaliFormatters.yearMonthFromDate(period.startDate)
          if (period.startDate == BengaliFormatters.startOfMonthIso(startYm)) {
            BengaliFormatters.endOfMonthIso(startYm)
          } else {
            BengaliFormatters.shiftDaysIso(period.startDate, 29)
          }
        }

    val daysRemaining =
      if (todayIso <= targetEnd) {
        (BengaliFormatters.daysBetweenDates(todayIso, targetEnd) + 1).coerceAtLeast(1)
      } else {
        1
      }
    val safeRemaining = remaining.coerceAtLeast(0.0)
    val dailyAllowance = safeRemaining / daysRemaining.toDouble()

    val hint =
      if (effectiveBudget > 0.0) {
        val budgetStr =
          BengaliFormatters.formatTakaMasked(effectiveBudget, hideBalance, language = language)
        val dailyStr =
          BengaliFormatters.formatTakaMasked(dailyAllowance, hideBalance, language = language)
        val daysStr = BengaliFormatters.formatInt(daysRemaining, language)
        if (language == AppLanguage.ENGLISH) {
          "Budget $budgetStr · $dailyStr/day for $daysStr days"
        } else {
          "মাসের বাজেট $budgetStr · আর $daysStr দিনে দিনে $dailyStr করে চলবে"
        }
      } else {
        ""
      }

    return SalaryCyclePaceResult(
      daysRemaining = daysRemaining,
      dailyAllowance = dailyAllowance,
      isWaitingForSalary = false,
      remainingOrOverspentAbs = absRemaining,
      isOverspent = isOverspent,
      formattedHint = hint,
      expectedSalaryDateIso = expectedDate,
    )
  }

  fun buildSalaryReminderKey(period: PeriodEntity, expectedSalaryDateIso: String): String =
    "${period.id}:${period.startDate}:$expectedSalaryDateIso"

  fun isSalaryReminderDue(
    openPeriod: PeriodEntity?,
    expectedSalaryDay: Int?,
    todayIso: String,
    lastSentKey: String?,
  ): Pair<Boolean, String?> {
    if (openPeriod == null || !openPeriod.isOpen || expectedSalaryDay == null) {
      return false to null
    }
    val expectedDate = expectedSalaryDateForPeriod(openPeriod.startDate, expectedSalaryDay)
      ?: return false to null
    if (todayIso < expectedDate) {
      return false to null
    }
    val key = buildSalaryReminderKey(openPeriod, expectedDate)
    return (lastSentKey != key) to key
  }

  fun computePeriodMetrics(
    period: PeriodEntity,
    allExpenses: List<ExpenseEntity>,
    allIncomes: List<IncomeEntity>,
    language: AppLanguage,
    allSavingsTransactions: List<SavingsGoalTransactionEntity> = emptyList(),
  ): PeriodMetricsSummary {
    val expenses = allExpenses.filter { isDateInPeriod(it.dateIso, period) }
    val incomes = allIncomes.filter { isDateInPeriod(it.dateIso, period) }
    val savingsTxs = allSavingsTransactions.filter { isDateInPeriod(it.dateIso, period) }
    val spent = expenses.sumOf { it.amount }
    val creditSpent = expenses.filter { it.isCreditPurchase }.sumOf { it.amount }
    val cashSpent = (spent - creditSpent).coerceAtLeast(0.0)
    val income = incomes.sumOf { it.amount }
    val savings = income - spent
    val savingsPct =
      if (income > 0.0) ((savings / income) * 100.0).roundToInt() else null
    val neededSpent = expenses.filter { it.isNeeded }.sumOf { it.amount }
    val unneededSpent = expenses.filter { !it.isNeeded }.sumOf { it.amount }
    val effBudget = period.effectiveBudget
    val savDeposits =
      savingsTxs.filter { it.txType == SavingsTxType.DEPOSIT }.sumOf { it.amount }
    val savWithdrawals =
      savingsTxs.filter { it.txType == SavingsTxType.WITHDRAW }.sumOf { it.amount }
    return PeriodMetricsSummary(
      period = period,
      label = formatPeriodRangeLabel(period.startDate, period.endDate, language),
      spent = spent,
      income = income,
      savings = savings,
      savingsPercent = savingsPct,
      neededSpent = neededSpent,
      unneededSpent = unneededSpent,
      effectiveBudget = effBudget,
      budgetRemaining = effBudget - spent,
      entryCount = expenses.size + incomes.size,
      savingsDeposited = savDeposits,
      savingsWithdrawn = savWithdrawals,
      netSavingsContribution = (savDeposits - savWithdrawals).coerceAtLeast(0.0),
      creditSpent = creditSpent,
      cashSpent = cashSpent,
    )
  }

  fun computePeriodComparison(
    currentPeriod: PeriodEntity,
    previousPeriod: PeriodEntity?,
    allExpenses: List<ExpenseEntity>,
    allIncomes: List<IncomeEntity>,
    categories: List<CategoryEntity>,
    language: AppLanguage,
  ): PeriodComparisonResult? {
    if (previousPeriod == null) return null
    val currMetrics = computePeriodMetrics(currentPeriod, allExpenses, allIncomes, language)
    val prevMetrics = computePeriodMetrics(previousPeriod, allExpenses, allIncomes, language)

    val currExpenses = allExpenses.filter { isDateInPeriod(it.dateIso, currentPeriod) }
    val prevExpenses = allExpenses.filter { isDateInPeriod(it.dateIso, previousPeriod) }
    if (currExpenses.isEmpty() && prevExpenses.isEmpty() && currMetrics.income == 0.0 && prevMetrics.income == 0.0) {
      return null
    }

    val expCategories = categories.filter { !it.isIncome }
    val byCatCurr = currExpenses.groupBy { resolveExpenseCategoryId(it, expCategories) }
    val byCatPrev = prevExpenses.groupBy { resolveExpenseCategoryId(it, expCategories) }
    val allCatIds = (byCatCurr.keys + byCatPrev.keys).distinct()

    val categoryDiffs =
      allCatIds
        .map { catId ->
          val cat = expCategories.firstOrNull { it.id == catId }
          val cAmt = byCatCurr[catId]?.sumOf { it.amount } ?: 0.0
          val pAmt = byCatPrev[catId]?.sumOf { it.amount } ?: 0.0
          val delta = cAmt - pAmt
          val pct = percentDelta(cAmt, pAmt)
          val name =
            if (cat != null) {
              if (language == AppLanguage.ENGLISH) cat.nameEn.ifBlank { cat.name } else cat.name
            } else {
              if (language == AppLanguage.ENGLISH) "Other" else "অন্যান্য"
            }
          CategoryDiffItem(
            categoryId = catId,
            categoryName = name,
            iconKey = cat?.iconKey ?: "category",
            colorHex = cat?.colorHex ?: 0xFF5C768DL,
            currentAmount = cAmt,
            previousAmount = pAmt,
            deltaAmount = delta,
            deltaPercent = pct,
          )
        }
        .filter { it.currentAmount > 0.0 || it.previousAmount > 0.0 }
        .sortedByDescending { abs(it.deltaAmount) }

    val biggestIncrease = categoryDiffs.filter { it.deltaAmount > 0.0 }.maxByOrNull { it.deltaAmount }
    val biggestDecrease = categoryDiffs.filter { it.deltaAmount < 0.0 }.minByOrNull { it.deltaAmount }

    return PeriodComparisonResult(
      current = currMetrics,
      previous = prevMetrics,
      spentDelta = currMetrics.spent - prevMetrics.spent,
      spentDeltaPercent = percentDelta(currMetrics.spent, prevMetrics.spent),
      incomeDelta = currMetrics.income - prevMetrics.income,
      incomeDeltaPercent = percentDelta(currMetrics.income, prevMetrics.income),
      savingsDelta = currMetrics.savings - prevMetrics.savings,
      savingsDeltaPercent =
        if (prevMetrics.savings != 0.0) {
          (((currMetrics.savings - prevMetrics.savings) / abs(prevMetrics.savings)) * 100.0).roundToInt()
        } else null,
      categoryDiffs = categoryDiffs,
      biggestIncrease = biggestIncrease,
      biggestDecrease = biggestDecrease,
    )
  }

  fun generatePeriodInsights(
    currentPeriod: PeriodEntity,
    previousPeriod: PeriodEntity?,
    comparison: PeriodComparisonResult?,
    allExpenses: List<ExpenseEntity>,
    expectedSalaryDay: Int?,
    todayIso: String,
    language: AppLanguage,
    hideBalance: Boolean = false,
  ): List<String> {
    val currExpenses = allExpenses.filter { isDateInPeriod(it.dateIso, currentPeriod) }
    if (currExpenses.isEmpty()) return emptyList()

    val insights = mutableListOf<String>()
    val totalSpent = currExpenses.sumOf { it.amount }
    val unneededTotal = currExpenses.filter { !it.isNeeded }.sumOf { it.amount }

    // 1. Unneeded spending share
    if (totalSpent > 0.0 && unneededTotal > 0.0) {
      val unneededPct = ((unneededTotal / totalSpent) * 100.0).roundToInt().coerceIn(1, 100)
      val amtStr = BengaliFormatters.formatTakaMasked(unneededTotal, hideBalance, language = language)
      val pctStr = BengaliFormatters.formatInt(unneededPct, language)
      insights +=
        if (language == AppLanguage.ENGLISH) {
          "Unneeded expenses were $pctStr% ($amtStr) of spending."
        } else {
          "মোট খরচের $pctStr% ($amtStr) ছিল অপ্রয়োজনীয় খাতে।"
        }
    }

    // 2. Top rising category compared to previous period
    val topIncrease = comparison?.biggestIncrease
    if (topIncrease != null && topIncrease.deltaAmount > 0.0 && topIncrease.previousAmount > 0.0) {
      val pctStr =
        topIncrease.deltaPercent?.let { "${BengaliFormatters.formatInt(abs(it), language)}%" }
          ?: BengaliFormatters.formatTakaMasked(topIncrease.deltaAmount, hideBalance, language = language)
      insights +=
        if (language == AppLanguage.ENGLISH) {
          "${topIncrease.categoryName} rose by $pctStr vs previous period."
        } else {
          "আগের মাসের চেয়ে ${topIncrease.categoryName} খাতে খরচ বেড়েছে $pctStr।"
        }
    }

    // 3. Weekday with highest spending
    if (currExpenses.size >= 3) {
      val weekdayTotals = mutableMapOf<Int, Double>()
      currExpenses.forEach { exp ->
        val dow = weekdayFromIso(exp.dateIso)
        if (dow != null) {
          weekdayTotals[dow] = (weekdayTotals[dow] ?: 0.0) + exp.amount
        }
      }
      val peak = weekdayTotals.maxByOrNull { it.value }
      if (peak != null && peak.value > 0.0) {
        val dayName = BengaliFormatters.bengaliWeekdayName(peak.key, language)
        val amtStr = BengaliFormatters.formatTakaMasked(peak.value, hideBalance, language = language)
        insights +=
          if (language == AppLanguage.ENGLISH) {
            "Highest spending occurred on $dayName ($amtStr)."
          } else {
            "সবচেয়ে বেশি খরচ হয়েছে $dayName-এ ($amtStr)।"
          }
      }
    }

    // 4. Daily average
    val activeEndIso =
      currentPeriod.endDate ?: minOf(todayIso, currentPeriod.startDate).let {
        if (todayIso >= currentPeriod.startDate) todayIso else currentPeriod.startDate
      }
    val spanDays = (BengaliFormatters.daysBetweenDates(currentPeriod.startDate, activeEndIso) + 1).coerceAtLeast(1)
    if (totalSpent > 0.0) {
      val avg = totalSpent / spanDays.toDouble()
      val avgStr = BengaliFormatters.formatTakaMasked(avg, hideBalance, language = language)
      val daysStr = BengaliFormatters.formatInt(spanDays, language)
      insights +=
        if (language == AppLanguage.ENGLISH) {
          "Average daily spending over $daysStr days is $avgStr."
        } else {
          "গত $daysStr দিনে দৈনিক গড় খরচ $avgStr।"
        }
    }

    // 5. Top repeated item OR budget pace status
    val repeatedGroup =
      currExpenses
        .filter { it.itemName.isNotBlank() }
        .groupBy { it.itemName.trim().lowercase() }
        .filter { it.value.size >= 2 }
        .maxByOrNull { it.value.size }
    if (repeatedGroup != null) {
      val displayName = repeatedGroup.value.first().itemName.trim()
      val times = BengaliFormatters.formatInt(repeatedGroup.value.size, language)
      val groupSum =
        BengaliFormatters.formatTakaMasked(
          repeatedGroup.value.sumOf { it.amount },
          hideBalance,
          language = language,
        )
      insights +=
        if (language == AppLanguage.ENGLISH) {
          "\"$displayName\" appeared $times times ($groupSum total)."
        } else {
          "\"$displayName\" কেনা হয়েছে $times বার (মোট $groupSum)।"
        }
    } else if (currentPeriod.effectiveBudget > 0.0) {
      val pace =
        computeSalaryCyclePace(
          effectiveBudget = currentPeriod.effectiveBudget,
          spent = totalSpent,
          period = currentPeriod,
          expectedSalaryDay = expectedSalaryDay,
          todayIso = todayIso,
          language = language,
          hideBalance = hideBalance,
        )
      if (pace.isOverspent) {
        val overStr =
          BengaliFormatters.formatTakaMasked(
            pace.remainingOrOverspentAbs,
            hideBalance,
            language = language,
          )
        insights +=
          if (language == AppLanguage.ENGLISH) {
            "Current period is over budget by $overStr."
          } else {
            "এই মাসে বাজেটের চেয়ে $overStr বেশি খরচ হয়েছে।"
          }
      } else if (previousPeriod != null && insights.size < 5) {
        val pctSpent = ((totalSpent / currentPeriod.effectiveBudget) * 100.0).roundToInt()
        val pctStr = BengaliFormatters.formatInt(pctSpent, language)
        insights +=
          if (language == AppLanguage.ENGLISH) {
            "Used $pctStr% of this period's budget so far."
          } else {
            "এই মাসের বাজেটের $pctStr% ইতিমধ্যে ব্যবহৃত হয়েছে।"
          }
      }
    }

    return insights.take(5)
  }

  fun computeYearlySummary(
    periods: List<PeriodEntity>,
    allExpenses: List<ExpenseEntity>,
    allIncomes: List<IncomeEntity>,
    categories: List<CategoryEntity>,
    language: AppLanguage,
  ): YearlyReportSummary {
    if (periods.isEmpty()) return YearlyReportSummary()
    val recent12NewestFirst = periods.sortedByDescending { it.startDate }.take(12)
    val ordered = recent12NewestFirst.sortedBy { it.startDate }

    val points =
      ordered.map { period ->
        val expTotal = allExpenses.filter { isDateInPeriod(it.dateIso, period) }.sumOf { it.amount }
        val incTotal = allIncomes.filter { isDateInPeriod(it.dateIso, period) }.sumOf { it.amount }
        YearlyPeriodBarPoint(
          periodId = period.id,
          shortLabel = formatShortPeriodAxisLabel(period, language),
          fullLabel = formatPeriodRangeLabel(period.startDate, period.endDate, language, includeYear = true),
          income = incTotal,
          expense = expTotal,
          savings = incTotal - expTotal,
        )
      }

    val yearlyExpenses = allExpenses.filter { exp -> ordered.any { isDateInPeriod(exp.dateIso, it) } }
    val totalIncome = points.sumOf { it.income }
    val totalExpense = points.sumOf { it.expense }
    val totalSavings = totalIncome - totalExpense
    val count = ordered.size.coerceAtLeast(1)

    val expCats = categories.filter { !it.isIncome }
    val byCat = yearlyExpenses.groupBy { resolveExpenseCategoryId(it, expCats) }
    val topCategories =
      byCat
        .map { (catId, rows) ->
          val cat = expCats.firstOrNull { it.id == catId }
          val amt = rows.sumOf { it.amount }
          val share = if (totalExpense > 0.0) (amt / totalExpense).toFloat() else 0f
          val catName =
            if (cat != null) {
              if (language == AppLanguage.ENGLISH) cat.nameEn.ifBlank { cat.name } else cat.name
            } else {
              if (language == AppLanguage.ENGLISH) "Other" else "অন্যান্য"
            }
          YearlyCategoryShareItem(
            categoryId = catId,
            categoryName = catName,
            iconKey = cat?.iconKey ?: "category",
            colorHex = cat?.colorHex ?: 0xFF5C768DL,
            totalAmount = amt,
            sharePercent = share,
          )
        }
        .filter { it.totalAmount > 0.0 }
        .sortedByDescending { it.totalAmount }

    val rangeLabel =
      formatPeriodRangeLabel(
        startIso = ordered.first().startDate,
        endIso = ordered.last().endDate,
        language = language,
        includeYear = true,
      )

    return YearlyReportSummary(
      periodsCount = ordered.size,
      rangeLabel = rangeLabel,
      totalIncome = totalIncome,
      totalExpense = totalExpense,
      totalSavings = totalSavings,
      avgIncomePerPeriod = totalIncome / count.toDouble(),
      avgExpensePerPeriod = totalExpense / count.toDouble(),
      avgSavingsPerPeriod = totalSavings / count.toDouble(),
      periodPoints = points,
      topCategories = topCategories,
    )
  }

  fun executeLocalSearch(
    criteria: SearchCriteria,
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
    currentPeriod: PeriodEntity?,
    previousPeriod: PeriodEntity?,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    language: AppLanguage,
  ): SearchResultsSummary {
    val normQuery = criteria.query.trim().lowercase()
    val (startBound, endBound) =
      when (criteria.periodFilter) {
        SearchPeriodFilter.CURRENT -> currentPeriod?.startDate to currentPeriod?.endDate
        SearchPeriodFilter.PREVIOUS -> previousPeriod?.startDate to previousPeriod?.endDate
        SearchPeriodFilter.CUSTOM -> criteria.customStartIso to criteria.customEndIso
        SearchPeriodFilter.ALL -> null to null
      }

    fun inDateBounds(dateIso: String): Boolean {
      if (startBound != null && dateIso < startBound) return false
      if (endBound != null && dateIso > endBound) return false
      return true
    }

    val results = mutableListOf<SearchResultRow>()

    if (
      criteria.entryTypeFilter == SearchEntryTypeFilter.ALL ||
        criteria.entryTypeFilter == SearchEntryTypeFilter.EXPENSE
    ) {
      expenses.forEach { exp ->
        if (!inDateBounds(exp.dateIso)) return@forEach
        if (criteria.minAmount != null && exp.amount < criteria.minAmount) return@forEach
        if (criteria.maxAmount != null && exp.amount > criteria.maxAmount) return@forEach
        when (criteria.necessityFilter) {
          SearchNecessityFilter.NEEDED -> if (!exp.isNeeded) return@forEach
          SearchNecessityFilter.UNNEEDED -> if (exp.isNeeded) return@forEach
          SearchNecessityFilter.ALL -> Unit
        }
        val catId = resolveExpenseCategoryId(exp, expenseCategories)
        if (criteria.selectedCategoryIds.isNotEmpty() && catId !in criteria.selectedCategoryIds) {
          return@forEach
        }
        val cat = expenseCategories.firstOrNull { it.id == catId }
        val catName =
          if (cat != null) {
            if (language == AppLanguage.ENGLISH) cat.nameEn.ifBlank { cat.name } else cat.name
          } else {
            val builtIn = ExpenseCategory.fromKey(exp.category)
            if (language == AppLanguage.ENGLISH) builtIn.englishName else builtIn.bengaliName
          }
        val title = exp.itemName.trim().ifBlank { catName }
        if (normQuery.isNotEmpty()) {
          val haystack =
            "${exp.itemName} ${exp.place} ${exp.note} $catName ${cat?.nameEn.orEmpty()}".lowercase()
          if (!haystack.contains(normQuery)) return@forEach
        }
        val needLabel =
          if (language == AppLanguage.ENGLISH) {
            if (exp.isNeeded) "Necessary" else "Unnecessary"
          } else {
            if (exp.isNeeded) "প্রয়োজনীয়" else "অপ্রয়োজনীয়"
          }
        results.add(
          SearchResultRow(
            key = "exp_${exp.id}",
            isIncome = false,
            expense = exp,
            title = title,
            categoryId = catId,
            categoryName = catName,
            categoryIconKey = cat?.iconKey ?: ExpenseCategory.fromKey(exp.category).iconKey,
            categoryColorHex = cat?.colorHex ?: ExpenseCategory.fromKey(exp.category).colorHex,
            subtitle = "$catName · $needLabel",
            amount = exp.amount,
            dateIso = exp.dateIso,
            isNeeded = exp.isNeeded,
            isCreditPurchase = exp.isCreditPurchase,
          )
        )
      }
    }

    if (
      (criteria.entryTypeFilter == SearchEntryTypeFilter.ALL ||
        criteria.entryTypeFilter == SearchEntryTypeFilter.INCOME) &&
        criteria.necessityFilter == SearchNecessityFilter.ALL
    ) {
      incomes.forEach { inc ->
        if (!inDateBounds(inc.dateIso)) return@forEach
        if (criteria.minAmount != null && inc.amount < criteria.minAmount) return@forEach
        if (criteria.maxAmount != null && inc.amount > criteria.maxAmount) return@forEach
        val catId = resolveIncomeCategoryId(inc, incomeCategories)
        if (criteria.selectedCategoryIds.isNotEmpty() && catId !in criteria.selectedCategoryIds) {
          return@forEach
        }
        val cat = incomeCategories.firstOrNull { it.id == catId }
        val catName =
          if (cat != null) {
            if (language == AppLanguage.ENGLISH) cat.nameEn.ifBlank { cat.name } else cat.name
          } else {
            val builtIn = IncomeCategory.fromKey(inc.category)
            if (language == AppLanguage.ENGLISH) builtIn.englishName else builtIn.bengaliName
          }
        val title = inc.sourceName.trim().ifBlank { catName }
        if (normQuery.isNotEmpty()) {
          val haystack =
            "${inc.sourceName} ${inc.note} $catName ${cat?.nameEn.orEmpty()}".lowercase()
          if (!haystack.contains(normQuery)) return@forEach
        }
        val incomeTag = if (language == AppLanguage.ENGLISH) "Income" else "আয়"
        results.add(
          SearchResultRow(
            key = "inc_${inc.id}",
            isIncome = true,
            income = inc,
            title = title,
            categoryId = catId,
            categoryName = catName,
            categoryIconKey = cat?.iconKey ?: IncomeCategory.fromKey(inc.category).iconKey,
            categoryColorHex = cat?.colorHex ?: IncomeCategory.fromKey(inc.category).colorHex,
            subtitle = "$incomeTag · $catName",
            amount = inc.amount,
            dateIso = inc.dateIso,
            isNeeded = false,
          )
        )
      }
    }

    val sorted =
      when (criteria.sortOption) {
        SearchSortOption.DATE_DESC ->
          results.sortedWith(compareByDescending<SearchResultRow> { it.dateIso }.thenByDescending { it.amount })
        SearchSortOption.DATE_ASC ->
          results.sortedWith(compareBy<SearchResultRow> { it.dateIso }.thenByDescending { it.amount })
        SearchSortOption.AMOUNT_DESC ->
          results.sortedWith(compareByDescending<SearchResultRow> { it.amount }.thenByDescending { it.dateIso })
        SearchSortOption.AMOUNT_ASC ->
          results.sortedWith(compareBy<SearchResultRow> { it.amount }.thenByDescending { it.dateIso })
      }

    val totalSpent = sorted.filter { !it.isIncome }.sumOf { it.amount }
    val totalIncome = sorted.filter { it.isIncome }.sumOf { it.amount }

    return SearchResultsSummary(
      rows = sorted,
      totalSpent = totalSpent,
      totalIncome = totalIncome,
      netAmount = totalIncome - totalSpent,
      matchCount = sorted.size,
    )
  }

  private fun resolveExpenseCategoryId(
    exp: ExpenseEntity,
    categories: List<CategoryEntity>,
  ): Long {
    if (exp.categoryId > 0L && categories.any { it.id == exp.categoryId }) return exp.categoryId
    val match =
      categories.firstOrNull { it.legacyKey.equals(exp.category, ignoreCase = true) }
        ?: categories.firstOrNull { it.legacyKey == ExpenseCategory.OTHER.name }
    return match?.id ?: exp.categoryId
  }

  private fun resolveIncomeCategoryId(
    inc: IncomeEntity,
    incomeCategories: List<CategoryEntity>,
  ): Long {
    if (inc.categoryId > 0L && incomeCategories.any { it.id == inc.categoryId }) {
      return inc.categoryId
    }
    val match =
      incomeCategories.firstOrNull { it.legacyKey.equals(inc.category, ignoreCase = true) }
        ?: incomeCategories.firstOrNull { it.legacyKey == IncomeCategory.OTHER_INCOME.legacyKey }
    return match?.id ?: inc.categoryId
  }

  private fun percentDelta(current: Double, previous: Double): Int? {
    if (previous <= 0.0) return null
    return (((current - previous) / previous) * 100.0).roundToInt()
  }

  private fun weekdayFromIso(dateIso: String): Int? {
    val parts = dateIso.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = (parts[1].toIntOrNull() ?: return null) - 1
    val d = parts[2].toIntOrNull() ?: return null
    val cal = Calendar.getInstance()
    cal.set(y, m, d)
    return cal.get(Calendar.DAY_OF_WEEK)
  }
}
