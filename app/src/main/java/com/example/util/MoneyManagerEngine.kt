package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.CreditPurchaseEntity
import com.example.data.CreditPurchaseItemEntity
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.ExpenseEntity
import com.example.data.IncomeEntity
import com.example.data.PeriodEntity
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsGoalTransactionEntity
import com.example.data.SavingsTxType
import com.example.data.ShopEntity
import com.example.data.ShopPaymentEntity
import com.example.data.WalletEntity
import com.example.data.WalletTransferEntity
import com.example.ui.theme.AppLanguage
import kotlin.math.abs
import kotlin.math.max

@Immutable
data class WalletBalanceSummary(
  val wallet: WalletEntity,
  val balance: Double,
  val periodIncome: Double = 0.0,
  val periodExpense: Double = 0.0,
  val periodTransfersIn: Double = 0.0,
  val periodTransfersOut: Double = 0.0,
  val entryCount: Int = 0,
)

@Immutable
data class WalletOverviewSummary(
  val allSummaries: List<WalletBalanceSummary> = emptyList(),
  val activeSummaries: List<WalletBalanceSummary> = emptyList(),
  val archivedSummaries: List<WalletBalanceSummary> = emptyList(),
  val totalBalance: Double = 0.0,
)

enum class WalletLedgerEntryType {
  EXPENSE,
  INCOME,
  TRANSFER_OUT,
  TRANSFER_IN,
  SAVINGS_DEPOSIT,
  SAVINGS_WITHDRAW,
  DEBT_LENT,
  DEBT_BORROWED,
  DEBT_REPAY_RECEIVED,
  DEBT_REPAY_PAID,
  SHOP_PAYMENT,
}

@Immutable
data class WalletLedgerItem(
  val key: String,
  val dateIso: String,
  val createdAt: Long,
  val type: WalletLedgerEntryType,
  val title: String,
  val subtitle: String,
  val amount: Double,
  val isPositiveFlow: Boolean,
  val iconKey: String,
  val colorHex: Long,
  val expense: ExpenseEntity? = null,
  val income: IncomeEntity? = null,
  val transfer: WalletTransferEntity? = null,
  val savingsTx: SavingsGoalTransactionEntity? = null,
  val debt: DebtEntity? = null,
  val debtPayment: DebtPaymentEntity? = null,
  val shopPayment: ShopPaymentEntity? = null,
)

@Immutable
data class SavingsGoalSummary(
  val goal: SavingsGoalEntity,
  val totalDeposited: Double,
  val totalWithdrawn: Double,
  val savedAmount: Double,
  val remainingAmount: Double,
  val progressRatio: Float,
  val isAchieved: Boolean,
  val daysRemaining: Int? = null,
  val dailySuggestedAmount: Double? = null,
  val monthlySuggestedAmount: Double? = null,
  val paceHint: String = "",
  val transactions: List<SavingsGoalTransactionEntity> = emptyList(),
)

enum class DebtFilter {
  ALL,
  DUE,
  SETTLED,
}

@Immutable
data class DebtItemSummary(
  val debt: DebtEntity,
  val paidAmount: Double,
  val remainingAmount: Double,
  val progressRatio: Float,
  val payments: List<DebtPaymentEntity> = emptyList(),
)

@Immutable
data class PersonDebtGroup(
  val normalizedKey: String,
  val personName: String,
  val netAmount: Double,
  val totalLentRemaining: Double,
  val totalBorrowedRemaining: Double,
  val totalOriginalLent: Double,
  val totalOriginalBorrowed: Double,
  val hasUnsettled: Boolean,
  val nearestDueDateIso: String? = null,
  val items: List<DebtItemSummary> = emptyList(),
)

@Immutable
data class DebtOverviewSummary(
  val totalToReceive: Double = 0.0,
  val totalToPay: Double = 0.0,
  val netPosition: Double = 0.0,
  val activeCount: Int = 0,
  val settledCount: Int = 0,
  val personGroups: List<PersonDebtGroup> = emptyList(),
  val distinctPersonNames: List<String> = emptyList(),
)

@Immutable
data class DueDebtReminder(
  val debt: DebtEntity,
  val remainingAmount: Double,
  val reminderKey: String,
  val isDueTodayOrOverdue: Boolean,
)

enum class ShopLimitStatus {
  NONE,
  SAFE,
  WARNING_80,
  EXCEEDED,
}

@Immutable
data class CreditPurchaseDetail(
  val purchase: CreditPurchaseEntity,
  val expense: ExpenseEntity,
  val items: List<CreditPurchaseItemEntity> = emptyList(),
)

enum class ShopTimelineType {
  PURCHASE,
  PAYMENT,
}

@Immutable
data class ShopTimelineItem(
  val key: String,
  val type: ShopTimelineType,
  val dateIso: String,
  val createdAt: Long,
  val title: String,
  val subtitle: String,
  val amount: Double,
  val runningBalance: Double,
  val purchaseDetail: CreditPurchaseDetail? = null,
  val payment: ShopPaymentEntity? = null,
)

@Immutable
data class ShopSummary(
  val shop: ShopEntity,
  val totalPurchased: Double,
  val totalPurchasedThisPeriod: Double,
  val totalPaid: Double,
  val owedAmount: Double,
  val creditPurchaseCount: Int,
  val limitProgressRatio: Float,
  val limitStatus: ShopLimitStatus,
  val purchases: List<CreditPurchaseDetail> = emptyList(),
  val payments: List<ShopPaymentEntity> = emptyList(),
  val timeline: List<ShopTimelineItem> = emptyList(),
)

@Immutable
data class ShopOverviewSummary(
  val allSummaries: List<ShopSummary> = emptyList(),
  val activeSummaries: List<ShopSummary> = emptyList(),
  val archivedSummaries: List<ShopSummary> = emptyList(),
  val totalOwed: Double = 0.0,
  val dueTodayOrOverdueCount: Int = 0,
  val exceededLimitCount: Int = 0,
  val shopNameByExpenseId: Map<Long, String> = emptyMap(),
  val allItemNameSuggestions: List<String> = emptyList(),
)

@Immutable
data class DueShopLimitAlert(
  val shop: ShopEntity,
  val owedAmount: Double,
  val limitAmount: Double,
  val thresholdPercent: Int,
  val alertKey: String,
)

@Immutable
data class DueShopPaymentReminder(
  val shop: ShopEntity,
  val owedAmount: Double,
  val reminderKey: String,
  val isDueTodayOrOverdue: Boolean,
)

object MoneyManagerEngine {

  private fun resolveWalletId(rawId: Long, knownWalletIds: Set<Long>): Long {
    if (rawId > 0L && rawId in knownWalletIds) return rawId
    return if (WalletEntity.DEFAULT_WALLET_ID in knownWalletIds) {
      WalletEntity.DEFAULT_WALLET_ID
    } else {
      knownWalletIds.firstOrNull() ?: WalletEntity.DEFAULT_WALLET_ID
    }
  }

  /**
   * Computes live wallet balance:
   * openingBalance + income(w) - expenses(w) - savingsDeposits(w) + savingsWithdrawals(w)
   * + transfersIn(w) - transfersOut(w) - debtLent(w) + debtBorrowed(w)
   * + debtRepaymentsReceived(w) - debtRepaymentsPaid(w).
   *
   * Note: Transfer fees saved as linked expenses in "চার্জ/ফি" are already included in expenses(w),
   * so transfer.fee is NOT subtracted again here.
   */
  fun computeWalletOverview(
    wallets: List<WalletEntity>,
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
    transfers: List<WalletTransferEntity>,
    savingsTransactions: List<SavingsGoalTransactionEntity>,
    debts: List<DebtEntity>,
    debtPayments: List<DebtPaymentEntity>,
    currentPeriod: PeriodEntity? = null,
    shopPayments: List<ShopPaymentEntity> = emptyList(),
  ): WalletOverviewSummary {
    if (wallets.isEmpty()) return WalletOverviewSummary()
    val knownIds = wallets.map { it.id }.toSet()

    val balanceByWallet = mutableMapOf<Long, Double>()
    val periodIncomeByWallet = mutableMapOf<Long, Double>()
    val periodExpenseByWallet = mutableMapOf<Long, Double>()
    val periodTransferInByWallet = mutableMapOf<Long, Double>()
    val periodTransferOutByWallet = mutableMapOf<Long, Double>()
    val entryCountByWallet = mutableMapOf<Long, Int>()

    wallets.forEach { w ->
      balanceByWallet[w.id] = w.openingBalance
    }

    fun addDelta(walletId: Long, delta: Double) {
      val resolved = resolveWalletId(walletId, knownIds)
      balanceByWallet[resolved] = (balanceByWallet[resolved] ?: 0.0) + delta
      entryCountByWallet[resolved] = (entryCountByWallet[resolved] ?: 0) + 1
    }

    incomes.forEach { inc ->
      val wId = resolveWalletId(inc.walletId, knownIds)
      addDelta(wId, inc.amount)
      if (currentPeriod != null && PeriodAnalyticsEngine.isDateInPeriod(inc.dateIso, currentPeriod)) {
        periodIncomeByWallet[wId] = (periodIncomeByWallet[wId] ?: 0.0) + inc.amount
      }
    }

    expenses.forEach { exp ->
      // Credit purchases are paid later at the shop and NEVER deduct any wallet balance
      if (exp.isCreditPurchase) return@forEach
      val wId = resolveWalletId(exp.walletId, knownIds)
      addDelta(wId, -exp.amount)
      if (currentPeriod != null && PeriodAnalyticsEngine.isDateInPeriod(exp.dateIso, currentPeriod)) {
        periodExpenseByWallet[wId] = (periodExpenseByWallet[wId] ?: 0.0) + exp.amount
      }
    }

    savingsTransactions.forEach { tx ->
      val wId = resolveWalletId(tx.walletId, knownIds)
      val delta =
        when (tx.txType) {
          SavingsTxType.DEPOSIT -> -tx.amount
          SavingsTxType.WITHDRAW -> tx.amount
        }
      addDelta(wId, delta)
    }

    transfers.forEach { tr ->
      val fromId = resolveWalletId(tr.fromWalletId, knownIds)
      val toId = resolveWalletId(tr.toWalletId, knownIds)
      addDelta(fromId, -tr.amount)
      addDelta(toId, tr.amount)
      if (currentPeriod != null && PeriodAnalyticsEngine.isDateInPeriod(tr.dateIso, currentPeriod)) {
        periodTransferOutByWallet[fromId] = (periodTransferOutByWallet[fromId] ?: 0.0) + tr.amount
        periodTransferInByWallet[toId] = (periodTransferInByWallet[toId] ?: 0.0) + tr.amount
      }
    }

    val debtTypeById = debts.associate { it.id to it.debtType }
    debts.forEach { debt ->
      val wId = resolveWalletId(debt.walletId, knownIds)
      val delta =
        when (debt.debtType) {
          DebtType.LENT -> -debt.amount
          DebtType.BORROWED -> debt.amount
        }
      addDelta(wId, delta)
    }

    debtPayments.forEach { payment ->
      val parentType = debtTypeById[payment.debtId] ?: return@forEach
      val wId = resolveWalletId(payment.walletId, knownIds)
      val delta =
        when (parentType) {
          DebtType.LENT -> payment.amount
          DebtType.BORROWED -> -payment.amount
        }
      addDelta(wId, delta)
    }

    shopPayments.forEach { sp ->
      val wId = resolveWalletId(sp.walletId, knownIds)
      addDelta(wId, -sp.amount)
    }

    val sortedWallets =
      wallets.sortedWith(compareBy<WalletEntity> { it.isArchived }.thenBy { it.sortOrder }.thenBy { it.id })
    val summaries =
      sortedWallets.map { w ->
        WalletBalanceSummary(
          wallet = w,
          balance = balanceByWallet[w.id] ?: w.openingBalance,
          periodIncome = periodIncomeByWallet[w.id] ?: 0.0,
          periodExpense = periodExpenseByWallet[w.id] ?: 0.0,
          periodTransfersIn = periodTransferInByWallet[w.id] ?: 0.0,
          periodTransfersOut = periodTransferOutByWallet[w.id] ?: 0.0,
          entryCount = entryCountByWallet[w.id] ?: 0,
        )
      }
    val active = summaries.filter { !it.wallet.isArchived }
    val archived = summaries.filter { it.wallet.isArchived }
    val totalBalance = active.sumOf { it.balance }
    return WalletOverviewSummary(
      allSummaries = summaries,
      activeSummaries = active,
      archivedSummaries = archived,
      totalBalance = totalBalance,
    )
  }

  fun buildWalletLedger(
    walletId: Long,
    wallets: List<WalletEntity>,
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
    transfers: List<WalletTransferEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    savingsTransactions: List<SavingsGoalTransactionEntity>,
    debts: List<DebtEntity>,
    debtPayments: List<DebtPaymentEntity>,
    language: AppLanguage,
    shops: List<ShopEntity> = emptyList(),
    shopPayments: List<ShopPaymentEntity> = emptyList(),
  ): List<WalletLedgerItem> {
    val isEn = language == AppLanguage.ENGLISH
    val knownIds = wallets.map { it.id }.toSet()
    val walletNames = wallets.associate { it.id to it.name }
    val goalNames = savingsGoals.associate { it.id to it.name }
    val debtMap = debts.associateBy { it.id }
    val shopNames = shops.associate { it.id to it.name }

    val items = mutableListOf<WalletLedgerItem>()

    expenses.forEach { exp ->
      if (exp.isCreditPurchase) return@forEach
      if (resolveWalletId(exp.walletId, knownIds) != walletId) return@forEach
      val title = exp.itemName.trim().ifBlank { exp.place.trim().ifBlank { if (isEn) "Expense" else "খরচ" } }
      val sub =
        buildString {
          append(if (isEn) "Expense" else "খরচ")
          if (exp.place.isNotBlank()) append(" · ${exp.place}")
        }
      items.add(
        WalletLedgerItem(
          key = "exp_${exp.id}",
          dateIso = exp.dateIso,
          createdAt = exp.createdAt,
          type = WalletLedgerEntryType.EXPENSE,
          title = title,
          subtitle = sub,
          amount = exp.amount,
          isPositiveFlow = false,
          iconKey = "payments",
          colorHex = 0xFFB3261EL,
          expense = exp,
        )
      )
    }

    incomes.forEach { inc ->
      if (resolveWalletId(inc.walletId, knownIds) != walletId) return@forEach
      val title = inc.sourceName.trim().ifBlank { if (isEn) "Income" else "আয়" }
      val sub =
        buildString {
          append(if (isEn) "Income" else "আয়")
          if (inc.note.isNotBlank()) append(" · ${inc.note}")
        }
      items.add(
        WalletLedgerItem(
          key = "inc_${inc.id}",
          dateIso = inc.dateIso,
          createdAt = inc.createdAt,
          type = WalletLedgerEntryType.INCOME,
          title = title,
          subtitle = sub,
          amount = inc.amount,
          isPositiveFlow = true,
          iconKey = "money_bag",
          colorHex = 0xFF0F5C4AL,
          income = inc,
        )
      )
    }

    transfers.forEach { tr ->
      val fromId = resolveWalletId(tr.fromWalletId, knownIds)
      val toId = resolveWalletId(tr.toWalletId, knownIds)
      if (fromId == walletId) {
        val destName = walletNames[toId] ?: if (isEn) "Wallet" else "ওয়ালেট"
        val title = if (isEn) "Transfer to $destName" else "$destName-এ ট্রান্সফার"
        val sub = tr.note.ifBlank { if (isEn) "Wallet transfer" else "ওয়ালেট ট্রান্সফার" }
        items.add(
          WalletLedgerItem(
            key = "tr_out_${tr.id}",
            dateIso = tr.dateIso,
            createdAt = tr.createdAt,
            type = WalletLedgerEntryType.TRANSFER_OUT,
            title = title,
            subtitle = sub,
            amount = tr.amount,
            isPositiveFlow = false,
            iconKey = "send_money",
            colorHex = 0xFF1D4ED8L,
            transfer = tr,
          )
        )
      }
      if (toId == walletId) {
        val srcName = walletNames[fromId] ?: if (isEn) "Wallet" else "ওয়ালেট"
        val title = if (isEn) "Transfer from $srcName" else "$srcName থেকে ট্রান্সফার"
        val sub = tr.note.ifBlank { if (isEn) "Wallet transfer" else "ওয়ালেট ট্রান্সফার" }
        items.add(
          WalletLedgerItem(
            key = "tr_in_${tr.id}",
            dateIso = tr.dateIso,
            createdAt = tr.createdAt,
            type = WalletLedgerEntryType.TRANSFER_IN,
            title = title,
            subtitle = sub,
            amount = tr.amount,
            isPositiveFlow = true,
            iconKey = "currency",
            colorHex = 0xFF0F5C4AL,
            transfer = tr,
          )
        )
      }
    }

    savingsTransactions.forEach { tx ->
      if (resolveWalletId(tx.walletId, knownIds) != walletId) return@forEach
      val goalName = goalNames[tx.goalId] ?: if (isEn) "Savings Goal" else "সঞ্চয় লক্ষ্য"
      val isDeposit = tx.txType == SavingsTxType.DEPOSIT
      val title =
        if (isDeposit) {
          if (isEn) "Saved to $goalName" else "$goalName-এ জমা"
        } else {
          if (isEn) "Withdrawn from $goalName" else "$goalName থেকে তোলা"
        }
      val sub = tx.note.ifBlank { if (isEn) "Savings goal" else "সঞ্চয় লক্ষ্য" }
      items.add(
        WalletLedgerItem(
          key = "sav_${tx.id}",
          dateIso = tx.dateIso,
          createdAt = tx.createdAt,
          type = if (isDeposit) WalletLedgerEntryType.SAVINGS_DEPOSIT else WalletLedgerEntryType.SAVINGS_WITHDRAW,
          title = title,
          subtitle = sub,
          amount = tx.amount,
          isPositiveFlow = !isDeposit,
          iconKey = "savings",
          colorHex = 0xFF0E7490L,
          savingsTx = tx,
        )
      )
    }

    debts.forEach { debt ->
      if (resolveWalletId(debt.walletId, knownIds) != walletId) return@forEach
      val isLent = debt.debtType == DebtType.LENT
      val title =
        if (isLent) {
          if (isEn) "Lent to ${debt.personName}" else "${debt.personName}-কে ধার"
        } else {
          if (isEn) "Borrowed from ${debt.personName}" else "${debt.personName} থেকে ধার"
        }
      val sub = debt.note.ifBlank { if (isEn) "Debt ledger" else "ধার-দেনা" }
      items.add(
        WalletLedgerItem(
          key = "debt_${debt.id}",
          dateIso = debt.dateIso,
          createdAt = debt.createdAt,
          type = if (isLent) WalletLedgerEntryType.DEBT_LENT else WalletLedgerEntryType.DEBT_BORROWED,
          title = title,
          subtitle = sub,
          amount = debt.amount,
          isPositiveFlow = !isLent,
          iconKey = "handshake",
          colorHex = 0xFF9A3412L,
          debt = debt,
        )
      )
    }

    debtPayments.forEach { pay ->
      if (resolveWalletId(pay.walletId, knownIds) != walletId) return@forEach
      val parent = debtMap[pay.debtId] ?: return@forEach
      val isLent = parent.debtType == DebtType.LENT
      val title =
        if (isLent) {
          if (isEn) "Repaid by ${parent.personName}" else "${parent.personName} ফেরত দিয়েছেন"
        } else {
          if (isEn) "Repaid to ${parent.personName}" else "${parent.personName}-কে ফেরত"
        }
      val sub = pay.note.ifBlank { if (isEn) "Debt repayment" else "ধার পরিশোধ" }
      items.add(
        WalletLedgerItem(
          key = "dpay_${pay.id}",
          dateIso = pay.dateIso,
          createdAt = pay.createdAt,
          type = if (isLent) WalletLedgerEntryType.DEBT_REPAY_RECEIVED else WalletLedgerEntryType.DEBT_REPAY_PAID,
          title = title,
          subtitle = sub,
          amount = pay.amount,
          isPositiveFlow = isLent,
          iconKey = "handshake",
          colorHex = if (isLent) 0xFF0F5C4AL else 0xFFB3261EL,
          debt = parent,
          debtPayment = pay,
        )
      )
    }

    shopPayments.forEach { sp ->
      if (resolveWalletId(sp.walletId, knownIds) != walletId) return@forEach
      val shopName = shopNames[sp.shopId] ?: if (isEn) "Shop" else "দোকান"
      val title = if (isEn) "Shop Payment: $shopName" else "দোকান পরিশোধ: $shopName"
      val sub = sp.note.ifBlank { if (isEn) "Shop credit payment" else "দোকানের বাকি শোধ" }
      items.add(
        WalletLedgerItem(
          key = "spay_${sp.id}",
          dateIso = sp.dateIso,
          createdAt = sp.createdAt,
          type = WalletLedgerEntryType.SHOP_PAYMENT,
          title = title,
          subtitle = sub,
          amount = sp.amount,
          isPositiveFlow = false,
          iconKey = "storefront",
          colorHex = 0xFFB3261EL,
          shopPayment = sp,
        )
      )
    }

    return items.sortedWith(compareByDescending<WalletLedgerItem> { it.dateIso }.thenByDescending { it.createdAt })
  }

  fun computeSavingsGoalSummaries(
    goals: List<SavingsGoalEntity>,
    transactions: List<SavingsGoalTransactionEntity>,
    todayIso: String,
    language: AppLanguage,
    hideBalance: Boolean = false,
  ): List<SavingsGoalSummary> {
    val txByGoal = transactions.groupBy { it.goalId }
    return goals.map { goal ->
      val goalTxs =
        (txByGoal[goal.id] ?: emptyList()).sortedWith(
          compareByDescending<SavingsGoalTransactionEntity> { it.dateIso }.thenByDescending { it.createdAt }
        )
      val deposits = goalTxs.filter { it.txType == SavingsTxType.DEPOSIT }.sumOf { it.amount }
      val withdrawals = goalTxs.filter { it.txType == SavingsTxType.WITHDRAW }.sumOf { it.amount }
      val saved = (goal.startingAmount + deposits - withdrawals).coerceAtLeast(0.0)
      val remaining = (goal.targetAmount - saved).coerceAtLeast(0.0)
      val progress =
        if (goal.targetAmount > 0.0) (saved / goal.targetAmount).toFloat().coerceIn(0f, 1f)
        else 0f
      val isAchieved = goal.isCompleted || (goal.targetAmount > 0.0 && saved >= goal.targetAmount - 0.001)

      var daysLeft: Int? = null
      var dailySuggested: Double? = null
      var monthlySuggested: Double? = null
      var paceHint = ""

      val targetIso = goal.targetDateIso?.takeIf { it.isNotBlank() }
      if (targetIso != null && !isAchieved && remaining > 0.001) {
        val diff = BengaliFormatters.daysBetweenDates(todayIso, targetIso)
        if (diff >= 0) {
          val spanDays = (diff + 1).coerceAtLeast(1)
          daysLeft = spanDays
          val daily = remaining / spanDays.toDouble()
          val months = max(1.0, spanDays / 30.0)
          val monthly = remaining / months
          dailySuggested = daily
          monthlySuggested = monthly
          val dailyStr = BengaliFormatters.formatTakaMasked(daily, hideBalance, language = language)
          val monthlyStr = BengaliFormatters.formatTakaMasked(monthly, hideBalance, language = language)
          paceHint =
            if (language == AppLanguage.ENGLISH) {
              if (spanDays > 30) "Save $dailyStr/day · $monthlyStr/month to hit target"
              else "Save $dailyStr/day to hit target"
            } else {
              if (spanDays > 30) "দিনে $dailyStr / মাসে $monthlyStr জমালে লক্ষ্য পূরণ হবে"
              else "দিনে $dailyStr জমালে লক্ষ্য পূরণ হবে"
            }
        } else {
          daysLeft = 0
          val remStr = BengaliFormatters.formatTakaMasked(remaining, hideBalance, language = language)
          paceHint =
            if (language == AppLanguage.ENGLISH) {
              "Target date passed · $remStr remaining"
            } else {
              "লক্ষ্য তারিখ পেরিয়ে গেছে · বাকি $remStr"
            }
        }
      }

      SavingsGoalSummary(
        goal = goal,
        totalDeposited = deposits,
        totalWithdrawn = withdrawals,
        savedAmount = saved,
        remainingAmount = remaining,
        progressRatio = progress,
        isAchieved = isAchieved,
        daysRemaining = daysLeft,
        dailySuggestedAmount = dailySuggested,
        monthlySuggestedAmount = monthlySuggested,
        paceHint = paceHint,
        transactions = goalTxs,
      )
    }
  }

  fun computeDebtOverview(
    debts: List<DebtEntity>,
    payments: List<DebtPaymentEntity>,
    filter: DebtFilter = DebtFilter.ALL,
    searchQuery: String = "",
  ): DebtOverviewSummary {
    val paymentsByDebt = payments.groupBy { it.debtId }
    val allItems =
      debts.map { debt ->
        val debtPayments =
          (paymentsByDebt[debt.id] ?: emptyList()).sortedWith(
            compareByDescending<DebtPaymentEntity> { it.dateIso }.thenByDescending { it.createdAt }
          )
        val paid = debtPayments.sumOf { it.amount }
        val remaining = if (debt.isSettled) 0.0 else (debt.amount - paid).coerceAtLeast(0.0)
        val ratio =
          if (debt.isSettled) 1f
          else if (debt.amount > 0.0) (paid / debt.amount).toFloat().coerceIn(0f, 1f)
          else 0f
        DebtItemSummary(
          debt = debt,
          paidAmount = paid,
          remainingAmount = remaining,
          progressRatio = ratio,
          payments = debtPayments,
        )
      }

    val totalToReceive =
      allItems
        .filter { !it.debt.isSettled && it.debt.debtType == DebtType.LENT }
        .sumOf { it.remainingAmount }
    val totalToPay =
      allItems
        .filter { !it.debt.isSettled && it.debt.debtType == DebtType.BORROWED }
        .sumOf { it.remainingAmount }
    val activeCount = allItems.count { !it.debt.isSettled }
    val settledCount = allItems.count { it.debt.isSettled }

    val distinctNames =
      debts
        .map { it.personName.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sorted()

    val normQuery = searchQuery.trim().lowercase()
    val groups =
      allItems
        .groupBy { it.debt.personName.trim().lowercase().ifBlank { "অন্যান্য" } }
        .mapNotNull { (normKey, personItems) ->
          val displayName = personItems.firstOrNull()?.debt?.personName?.trim().orEmpty().ifBlank { "অন্যান্য" }
          if (normQuery.isNotEmpty() && !displayName.lowercase().contains(normQuery)) {
            return@mapNotNull null
          }
          val lentRem =
            personItems
              .filter { !it.debt.isSettled && it.debt.debtType == DebtType.LENT }
              .sumOf { it.remainingAmount }
          val borrowedRem =
            personItems
              .filter { !it.debt.isSettled && it.debt.debtType == DebtType.BORROWED }
              .sumOf { it.remainingAmount }
          val hasUnsettled = personItems.any { !it.debt.isSettled }

          when (filter) {
            DebtFilter.DUE -> if (!hasUnsettled) return@mapNotNull null
            DebtFilter.SETTLED -> if (hasUnsettled) return@mapNotNull null
            DebtFilter.ALL -> Unit
          }

          val nearestDue =
            personItems
              .filter { !it.debt.isSettled && !it.debt.dueDateIso.isNullOrBlank() }
              .mapNotNull { it.debt.dueDateIso }
              .minOrNull()

          PersonDebtGroup(
            normalizedKey = normKey,
            personName = displayName,
            netAmount = lentRem - borrowedRem,
            totalLentRemaining = lentRem,
            totalBorrowedRemaining = borrowedRem,
            totalOriginalLent =
              personItems.filter { it.debt.debtType == DebtType.LENT }.sumOf { it.debt.amount },
            totalOriginalBorrowed =
              personItems.filter { it.debt.debtType == DebtType.BORROWED }.sumOf { it.debt.amount },
            hasUnsettled = hasUnsettled,
            nearestDueDateIso = nearestDue,
            items =
              personItems.sortedWith(
                compareBy<DebtItemSummary> { it.debt.isSettled }
                  .thenByDescending { it.debt.dateIso }
                  .thenByDescending { it.debt.createdAt }
              ),
          )
        }
        .sortedWith(
          compareByDescending<PersonDebtGroup> { it.hasUnsettled }
            .thenByDescending { abs(it.netAmount) }
            .thenBy { it.personName.lowercase() }
        )

    return DebtOverviewSummary(
      totalToReceive = totalToReceive,
      totalToPay = totalToPay,
      netPosition = totalToReceive - totalToPay,
      activeCount = activeCount,
      settledCount = settledCount,
      personGroups = groups,
      distinctPersonNames = distinctNames,
    )
  }

  fun formatPersonDebtShareText(
    group: PersonDebtGroup,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val sb = StringBuilder()
    if (language == AppLanguage.ENGLISH) {
      sb.appendLine("Debt Summary: ${group.personName}")
      sb.appendLine("----------------------------")
      group.items.forEach { item ->
        val kind = if (item.debt.debtType == DebtType.LENT) "Lent" else "Borrowed"
        val status = if (item.debt.isSettled) "Settled" else "Remaining ${BengaliFormatters.formatTaka(item.remainingAmount, language = language)}"
        sb.appendLine(
          "• ${BengaliFormatters.formatBengaliShortDate(item.debt.dateIso, language)} | $kind ${BengaliFormatters.formatTaka(item.debt.amount, language = language)} ($status)"
        )
        if (item.debt.note.isNotBlank()) {
          sb.appendLine("  Note: ${item.debt.note}")
        }
      }
      sb.appendLine("----------------------------")
      val netAbs = BengaliFormatters.formatTaka(abs(group.netAmount), language = language)
      when {
        group.netAmount > 0.001 -> sb.appendLine("Net receivable: $netAbs")
        group.netAmount < -0.001 -> sb.appendLine("Net payable: $netAbs")
        else -> sb.appendLine("All settled (৳ 0)")
      }
    } else {
      sb.appendLine("ধার-দেনার হিসাব: ${group.personName}")
      sb.appendLine("----------------------------")
      group.items.forEach { item ->
        val kind = if (item.debt.debtType == DebtType.LENT) "আমি দিয়েছি" else "আমি নিয়েছি"
        val status =
          if (item.debt.isSettled) {
            "পরিশোধিত"
          } else {
            "বাকি ${BengaliFormatters.formatTaka(item.remainingAmount, language = language)}"
          }
        sb.appendLine(
          "• ${BengaliFormatters.formatBengaliShortDate(item.debt.dateIso, language)} | $kind ${BengaliFormatters.formatTaka(item.debt.amount, language = language)} ($status)"
        )
        if (item.debt.note.isNotBlank()) {
          sb.appendLine("  নোট: ${item.debt.note}")
        }
      }
      sb.appendLine("----------------------------")
      val netAbs = BengaliFormatters.formatTaka(abs(group.netAmount), language = language)
      when {
        group.netAmount > 0.001 -> sb.appendLine("মোট পাব: $netAbs")
        group.netAmount < -0.001 -> sb.appendLine("মোট দিতে হবে: $netAbs")
        else -> sb.appendLine("সব হিসাব নিষ্পত্তি হয়েছে (৳ ০)")
      }
    }
    return sb.toString().trim()
  }

  fun findDueWalletLowBalanceAlerts(
    summaries: List<WalletBalanceSummary>,
    alreadyTriggeredKeys: Set<String>,
  ): List<WalletBalanceSummary> {
    return summaries.filter { item ->
      val w = item.wallet
      val threshold = w.lowBalanceThreshold
      val key = "wallet_low_${w.id}"
      !w.isArchived &&
        w.lowBalanceAlertEnabled &&
        threshold != null &&
        threshold > 0.0 &&
        item.balance <= threshold &&
        key !in alreadyTriggeredKeys
    }
  }

  fun findWalletsRecoveredAboveThreshold(
    summaries: List<WalletBalanceSummary>,
    alreadyTriggeredKeys: Set<String>,
  ): List<String> {
    return summaries.mapNotNull { item ->
      val w = item.wallet
      val threshold = w.lowBalanceThreshold
      val key = "wallet_low_${w.id}"
      if (key in alreadyTriggeredKeys && (threshold == null || item.balance > threshold)) {
        key
      } else null
    }
  }

  fun findDueSavingsGoalReminders(
    goals: List<SavingsGoalEntity>,
    todayIso: String,
  ): List<SavingsGoalEntity> {
    val currentYm = BengaliFormatters.yearMonthFromDate(todayIso)
    return goals.filter { goal ->
      if (goal.isArchived || goal.isCompleted || !goal.monthlyReminderEnabled) return@filter false
      if (goal.lastRemindedMonth == currentYm) return@filter false
      val scheduledIso = BengaliFormatters.clampDayInYearMonth(currentYm, goal.monthlyReminderDay)
      todayIso >= scheduledIso
    }
  }

  fun findDueDebtReminders(
    debts: List<DebtEntity>,
    payments: List<DebtPaymentEntity>,
    todayIso: String,
  ): List<DueDebtReminder> {
    val paidByDebt = payments.groupBy { it.debtId }.mapValues { (_, list) -> list.sumOf { it.amount } }
    return debts.mapNotNull { debt ->
      if (debt.isSettled) return@mapNotNull null
      val dueIso = debt.dueDateIso?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
      val remaining = (debt.amount - (paidByDebt[debt.id] ?: 0.0)).coerceAtLeast(0.0)
      if (remaining <= 0.001) return@mapNotNull null
      val snoozedUntil = debt.snoozedUntilDateIso?.takeIf { it.isNotBlank() }
      if (snoozedUntil != null && todayIso < snoozedUntil) return@mapNotNull null

      val preDueIso = BengaliFormatters.shiftDaysIso(dueIso, -1)
      val (reminderKey, isDueTodayOrOverdue) =
        when {
          snoozedUntil != null && todayIso >= snoozedUntil -> "$dueIso:snooze:$snoozedUntil" to (todayIso >= dueIso)
          todayIso >= dueIso -> "$dueIso:due" to true
          todayIso == preDueIso -> "$dueIso:pre" to false
          else -> return@mapNotNull null
        }

      if (debt.lastRemindedKey == reminderKey) return@mapNotNull null
      DueDebtReminder(
        debt = debt,
        remainingAmount = remaining,
        reminderKey = reminderKey,
        isDueTodayOrOverdue = isDueTodayOrOverdue,
      )
    }
  }

  // ==================== Shop Credit Ledger (দোকান বাকি খাতা) ====================

  fun computeShopOverview(
    shops: List<ShopEntity>,
    creditPurchases: List<CreditPurchaseEntity>,
    creditItems: List<CreditPurchaseItemEntity>,
    shopPayments: List<ShopPaymentEntity>,
    expenses: List<ExpenseEntity>,
    wallets: List<WalletEntity> = emptyList(),
    currentPeriod: PeriodEntity? = null,
    todayIso: String = BengaliFormatters.currentDateIso(),
    searchQuery: String = "",
    language: AppLanguage = AppLanguage.BENGALI,
  ): ShopOverviewSummary {
    val isEn = language == AppLanguage.ENGLISH
    val expenseById = expenses.associateBy { it.id }
    val itemsByPurchaseId = creditItems.groupBy { it.purchaseId }
    val purchasesByShopId = creditPurchases.groupBy { it.shopId }
    val paymentsByShopId = shopPayments.groupBy { it.shopId }
    val walletNames = wallets.associate { it.id to it.name }
    val shopNameMap = shops.associate { it.id to it.name }

    val shopNameByExpenseId = buildMap {
      creditPurchases.forEach { cp ->
        val name = shopNameMap[cp.shopId]
        if (!name.isNullOrBlank()) {
          put(cp.expenseId, name)
        }
      }
    }

    val allSummaries =
      shops.map { shop ->
        val details =
          (purchasesByShopId[shop.id] ?: emptyList())
            .mapNotNull { cp ->
              val exp = expenseById[cp.expenseId] ?: return@mapNotNull null
              CreditPurchaseDetail(
                purchase = cp,
                expense = exp,
                items = (itemsByPurchaseId[cp.id] ?: emptyList()).sortedBy { it.id },
              )
            }
            .sortedWith(
              compareByDescending<CreditPurchaseDetail> { it.expense.dateIso }
                .thenByDescending { it.expense.createdAt }
            )

        val payments =
          (paymentsByShopId[shop.id] ?: emptyList()).sortedWith(
            compareByDescending<ShopPaymentEntity> { it.dateIso }
              .thenByDescending { it.createdAt }
          )

        val totalPurchased = details.sumOf { it.expense.amount }
        val totalPurchasedThisPeriod =
          if (currentPeriod != null) {
            details
              .filter { PeriodAnalyticsEngine.isDateInPeriod(it.expense.dateIso, currentPeriod) }
              .sumOf { it.expense.amount }
          } else {
            totalPurchased
          }
        val totalPaid = payments.sumOf { it.amount }
        val owed = (totalPurchased - totalPaid).coerceAtLeast(0.0)

        val limit = shop.creditLimit?.takeIf { it > 0.0 }
        val ratio =
          if (limit != null) (owed / limit).toFloat().coerceAtLeast(0f) else 0f
        val limitStatus =
          when {
            limit == null -> ShopLimitStatus.NONE
            ratio > 1.0f + 0.0001f -> ShopLimitStatus.EXCEEDED
            ratio >= 0.80f -> ShopLimitStatus.WARNING_80
            else -> ShopLimitStatus.SAFE
          }

        // Build chronological timeline oldest -> newest to calculate runningBalance, then reverse
        val rawChrono =
          buildList {
            details.forEach { det ->
              val itemTitle =
                det.expense.itemName.trim().ifBlank {
                  if (det.items.isNotEmpty()) {
                    det.items.joinToString(", ") { it.itemName.trim() }.ifBlank {
                      if (isEn) "Credit Purchase" else "বাকিতে কেনা"
                    }
                  } else {
                    if (isEn) "Credit Purchase" else "বাকিতে কেনা"
                  }
                }
              val itemSub =
                if (det.items.isNotEmpty()) {
                  det.items.joinToString(" · ") { line ->
                    val qStr =
                      if (line.quantity % 1.0 == 0.0) BengaliFormatters.formatInt(line.quantity.toInt(), language)
                      else BengaliFormatters.formatDigits(line.quantity.toString(), language)
                    "${line.itemName} ($qStr)"
                  }
                } else {
                  det.expense.note.ifBlank { if (isEn) "Credit purchase" else "বাকি খাতা" }
                }
              add(
                ShopTimelineItem(
                  key = "cp_${det.purchase.id}",
                  type = ShopTimelineType.PURCHASE,
                  dateIso = det.expense.dateIso,
                  createdAt = det.expense.createdAt,
                  title = itemTitle,
                  subtitle = itemSub,
                  amount = det.expense.amount,
                  runningBalance = 0.0,
                  purchaseDetail = det,
                )
              )
            }
            payments.forEach { pay ->
              val wName = walletNames[pay.walletId] ?: if (isEn) "Wallet" else "ওয়ালেট"
              val sub =
                buildString {
                  append(wName)
                  if (pay.note.isNotBlank()) append(" · ${pay.note}")
                }
              add(
                ShopTimelineItem(
                  key = "sp_${pay.id}",
                  type = ShopTimelineType.PAYMENT,
                  dateIso = pay.dateIso,
                  createdAt = pay.createdAt,
                  title = if (isEn) "Payment Made" else "বাকি পরিশোধ",
                  subtitle = sub,
                  amount = pay.amount,
                  runningBalance = 0.0,
                  payment = pay,
                )
              )
            }
          }.sortedWith(
            compareBy<ShopTimelineItem> { it.dateIso }
              .thenBy { it.createdAt }
              .thenBy { it.key }
          )

        var running = 0.0
        val withRunning =
          rawChrono.map { entry ->
            running +=
              if (entry.type == ShopTimelineType.PURCHASE) entry.amount else -entry.amount
            entry.copy(runningBalance = running.coerceAtLeast(0.0))
          }.reversed()

        ShopSummary(
          shop = shop,
          totalPurchased = totalPurchased,
          totalPurchasedThisPeriod = totalPurchasedThisPeriod,
          totalPaid = totalPaid,
          owedAmount = owed,
          creditPurchaseCount = details.size,
          limitProgressRatio = ratio,
          limitStatus = limitStatus,
          purchases = details,
          payments = payments,
          timeline = withRunning,
        )
      }

    val normQuery = searchQuery.trim().lowercase()
    val filteredBySearch =
      if (normQuery.isEmpty()) {
        allSummaries
      } else {
        allSummaries.filter { s ->
          s.shop.name.lowercase().contains(normQuery) ||
            s.shop.phone.lowercase().contains(normQuery) ||
            s.shop.notes.lowercase().contains(normQuery) ||
            s.shop.shopTypeEnum.labelBn.lowercase().contains(normQuery) ||
            s.shop.shopTypeEnum.labelEn.lowercase().contains(normQuery)
        }
      }

    val activeSorted =
      filteredBySearch
        .filter { !it.shop.isArchived }
        .sortedWith(
          compareByDescending<ShopSummary> { it.owedAmount }
            .thenBy { it.shop.name.lowercase() }
        )
    val archivedSorted =
      filteredBySearch
        .filter { it.shop.isArchived }
        .sortedWith(
          compareByDescending<ShopSummary> { it.owedAmount }
            .thenBy { it.shop.name.lowercase() }
        )

    val allActiveUnfiltered = allSummaries.filter { !it.shop.isArchived }
    val totalOwed = allActiveUnfiltered.sumOf { it.owedAmount }
    val dueCount =
      allActiveUnfiltered.count { s ->
        s.owedAmount > 0.001 && !s.shop.dueDateIso.isNullOrBlank() && s.shop.dueDateIso <= todayIso
      }
    val exceededCount =
      allActiveUnfiltered.count { it.limitStatus == ShopLimitStatus.EXCEEDED }

    val itemSuggestions =
      creditItems
        .map { it.itemName.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sorted()

    return ShopOverviewSummary(
      allSummaries = allSummaries,
      activeSummaries = activeSorted,
      archivedSummaries = archivedSorted,
      totalOwed = totalOwed,
      dueTodayOrOverdueCount = dueCount,
      exceededLimitCount = exceededCount,
      shopNameByExpenseId = shopNameByExpenseId,
      allItemNameSuggestions = itemSuggestions,
    )
  }

  fun findDueShopLimitAlerts(
    summaries: List<ShopSummary>,
    alreadyTriggeredKeys: Set<String>,
  ): List<DueShopLimitAlert> {
    val alerts = mutableListOf<DueShopLimitAlert>()
    summaries.forEach { summary ->
      if (summary.shop.isArchived) return@forEach
      val limit = summary.shop.creditLimit?.takeIf { it > 0.0 } ?: return@forEach
      val ratio = summary.owedAmount / limit
      if (ratio >= 1.0) {
        val key100 = "shop_lim_${summary.shop.id}_100"
        if (key100 !in alreadyTriggeredKeys) {
          alerts.add(
            DueShopLimitAlert(
              shop = summary.shop,
              owedAmount = summary.owedAmount,
              limitAmount = limit,
              thresholdPercent = 100,
              alertKey = key100,
            )
          )
        }
      } else if (ratio >= 0.80) {
        val key80 = "shop_lim_${summary.shop.id}_80"
        if (key80 !in alreadyTriggeredKeys) {
          alerts.add(
            DueShopLimitAlert(
              shop = summary.shop,
              owedAmount = summary.owedAmount,
              limitAmount = limit,
              thresholdPercent = 80,
              alertKey = key80,
            )
          )
        }
      }
    }
    return alerts
  }

  fun findShopsRecoveredBelowLimit(
    summaries: List<ShopSummary>,
    alreadyTriggeredKeys: Set<String>,
  ): List<String> {
    val toClear = mutableListOf<String>()
    summaries.forEach { summary ->
      val limit = summary.shop.creditLimit?.takeIf { it > 0.0 }
      val ratio = if (limit != null) summary.owedAmount / limit else 0.0
      val key80 = "shop_lim_${summary.shop.id}_80"
      val key100 = "shop_lim_${summary.shop.id}_100"
      if (key100 in alreadyTriggeredKeys && (limit == null || ratio < 1.0)) {
        toClear.add(key100)
      }
      if (key80 in alreadyTriggeredKeys && (limit == null || ratio < 0.80)) {
        toClear.add(key80)
      }
    }
    return toClear
  }

  fun findDueShopPaymentReminders(
    summaries: List<ShopSummary>,
    todayIso: String,
  ): List<DueShopPaymentReminder> {
    return summaries.mapNotNull { summary ->
      val shop = summary.shop
      if (shop.isArchived || summary.owedAmount <= 0.001) return@mapNotNull null
      val dueIso = shop.dueDateIso?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
      val snoozedUntil = shop.snoozedUntilDateIso?.takeIf { it.isNotBlank() }
      if (snoozedUntil != null && todayIso < snoozedUntil) return@mapNotNull null

      val preDueIso = BengaliFormatters.shiftDaysIso(dueIso, -1)
      val (reminderKey, isDueTodayOrOverdue) =
        when {
          snoozedUntil != null && todayIso >= snoozedUntil ->
            "$dueIso:snooze:$snoozedUntil" to (todayIso >= dueIso)
          todayIso >= dueIso -> "$dueIso:due" to true
          todayIso == preDueIso -> "$dueIso:pre" to false
          else -> return@mapNotNull null
        }

      if (shop.lastRemindedKey == reminderKey) return@mapNotNull null
      DueShopPaymentReminder(
        shop = shop,
        owedAmount = summary.owedAmount,
        reminderKey = reminderKey,
        isDueTodayOrOverdue = isDueTodayOrOverdue,
      )
    }
  }

  fun buildAfterSalaryShopCycleKey(
    openPeriod: PeriodEntity?,
    expectedSalaryDay: Int?,
    todayIso: String,
  ): Pair<Boolean, String?> {
    if (openPeriod == null || !openPeriod.isOpen || expectedSalaryDay == null) {
      return false to null
    }
    val expectedSalaryIso =
      PeriodAnalyticsEngine.expectedSalaryDateForPeriod(openPeriod.startDate, expectedSalaryDay)
        ?: return false to null
    val afterSalaryIso = BengaliFormatters.shiftDaysIso(expectedSalaryIso, 1)
    if (todayIso < afterSalaryIso) return false to null
    val cycleKey = "${openPeriod.id}:${openPeriod.startDate}:$afterSalaryIso"
    return true to cycleKey
  }

  fun isAfterSalaryShopReminderDue(
    openPeriod: PeriodEntity?,
    expectedSalaryDay: Int?,
    todayIso: String,
    totalOwed: Double,
    lastAcknowledgedKey: String?,
    snoozedUntilIso: String?,
  ): Pair<Boolean, String?> {
    if (totalOwed <= 0.001) return false to null
    val (afterSalaryReached, cycleKey) =
      buildAfterSalaryShopCycleKey(openPeriod, expectedSalaryDay, todayIso)
    if (!afterSalaryReached || cycleKey == null) return false to null
    if (lastAcknowledgedKey == cycleKey) return false to null
    if (!snoozedUntilIso.isNullOrBlank() && todayIso < snoozedUntilIso) {
      return false to null
    }
    return true to cycleKey
  }

  fun formatShopStatementShareText(
    summary: ShopSummary,
    periodLabel: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val sb = StringBuilder()
    val shop = summary.shop
    if (language == AppLanguage.ENGLISH) {
      sb.appendLine("Shop Credit Statement: ${shop.name}")
      if (periodLabel.isNotBlank()) sb.appendLine("Period: $periodLabel")
      if (shop.phone.isNotBlank()) sb.appendLine("Phone: ${shop.phone}")
      sb.appendLine("----------------------------")
      if (summary.purchases.isNotEmpty()) {
        sb.appendLine("Credit Purchases:")
        summary.purchases.forEach { det ->
          val dateStr = BengaliFormatters.formatBengaliShortDate(det.expense.dateIso, language)
          val amtStr = BengaliFormatters.formatTaka(det.expense.amount, language = language)
          val title = det.expense.itemName.ifBlank { "Purchase" }
          sb.appendLine("• $dateStr | $title — $amtStr")
          det.items.forEach { line ->
            val qtyStr =
              if (line.quantity % 1.0 == 0.0) line.quantity.toInt().toString()
              else line.quantity.toString()
            val priceStr = BengaliFormatters.formatTaka(line.unitPrice, language = language)
            val totalStr = BengaliFormatters.formatTaka(line.lineTotal, language = language)
            sb.appendLine("   - ${line.itemName}: $qtyStr × $priceStr = $totalStr")
          }
        }
      }
      if (summary.payments.isNotEmpty()) {
        sb.appendLine("Payments:")
        summary.payments.forEach { pay ->
          val dateStr = BengaliFormatters.formatBengaliShortDate(pay.dateIso, language)
          val amtStr = BengaliFormatters.formatTaka(pay.amount, language = language)
          val notePart = if (pay.note.isNotBlank()) " (${pay.note})" else ""
          sb.appendLine("• $dateStr | Paid $amtStr$notePart")
        }
      }
      sb.appendLine("----------------------------")
      sb.appendLine("Total Purchased: ${BengaliFormatters.formatTaka(summary.totalPurchased, language = language)}")
      sb.appendLine("Total Paid: ${BengaliFormatters.formatTaka(summary.totalPaid, language = language)}")
      sb.appendLine("Total Owed: ${BengaliFormatters.formatTaka(summary.owedAmount, language = language)}")
    } else {
      sb.appendLine("দোকান বাকি হিসাব: ${shop.name}")
      if (periodLabel.isNotBlank()) sb.appendLine("সময়কাল: $periodLabel")
      if (shop.phone.isNotBlank()) sb.appendLine("ফোন: ${shop.phone}")
      sb.appendLine("----------------------------")
      if (summary.purchases.isNotEmpty()) {
        sb.appendLine("বাকিতে কেনাকাটা:")
        summary.purchases.forEach { det ->
          val dateStr = BengaliFormatters.formatBengaliShortDate(det.expense.dateIso, language)
          val amtStr = BengaliFormatters.formatTaka(det.expense.amount, language = language)
          val title = det.expense.itemName.ifBlank { "বাকিতে কেনা" }
          sb.appendLine("• $dateStr | $title — $amtStr")
          det.items.forEach { line ->
            val qtyStr =
              if (line.quantity % 1.0 == 0.0) BengaliFormatters.formatInt(line.quantity.toInt(), language)
              else BengaliFormatters.formatDigits(line.quantity.toString(), language)
            val priceStr = BengaliFormatters.formatTaka(line.unitPrice, language = language)
            val totalStr = BengaliFormatters.formatTaka(line.lineTotal, language = language)
            sb.appendLine("   - ${line.itemName}: $qtyStr × $priceStr = $totalStr")
          }
        }
      }
      if (summary.payments.isNotEmpty()) {
        sb.appendLine("পরিশোধের হিসাব:")
        summary.payments.forEach { pay ->
          val dateStr = BengaliFormatters.formatBengaliShortDate(pay.dateIso, language)
          val amtStr = BengaliFormatters.formatTaka(pay.amount, language = language)
          val notePart = if (pay.note.isNotBlank()) " (${pay.note})" else ""
          sb.appendLine("• $dateStr | পরিশোধ $amtStr$notePart")
        }
      }
      sb.appendLine("----------------------------")
      sb.appendLine("মোট কেনা: ${BengaliFormatters.formatTaka(summary.totalPurchased, language = language)}")
      sb.appendLine("মোট পরিশোধ: ${BengaliFormatters.formatTaka(summary.totalPaid, language = language)}")
      sb.appendLine("মোট বাকি: ${BengaliFormatters.formatTaka(summary.owedAmount, language = language)}")
    }
    return sb.toString().trim()
  }
}
