package com.example.data

import androidx.room.withTransaction
import com.example.util.BengaliFormatters
import com.example.util.PeriodAnalyticsEngine
import kotlinx.coroutines.flow.Flow

sealed class UndoClosePeriodResult {
  data object Success : UndoClosePeriodResult()

  data class NeedsMergeConfirmation(
    val entriesInOpenPeriod: Int,
    val closedPeriodStart: String,
    val openPeriodStart: String,
  ) : UndoClosePeriodResult()

  data object NoClosedPeriodFound : UndoClosePeriodResult()
}

data class CsvImportExecutionResult(
  val expensesInserted: Int,
  val incomesInserted: Int,
  val categoriesCreated: Int,
  val periodsBackfilled: Int,
  val batchId: String,
)

data class CsvPendingCategoryCreate(
  val name: String,
  val isIncome: Boolean,
)

class ExpenseRepository(private val database: AppDatabase) {
  private val expenseDao = database.expenseDao()
  private val shoppingDao = database.shoppingDao()
  private val budgetDao = database.budgetDao()
  private val todoDao = database.todoDao()
  private val categoryDao = database.categoryDao()
  private val incomeDao = database.incomeDao()
  private val recurringRuleDao = database.recurringRuleDao()
  private val periodDao = database.periodDao()
  private val walletDao = database.walletDao()
  private val walletTransferDao = database.walletTransferDao()
  private val savingsGoalDao = database.savingsGoalDao()
  private val debtDao = database.debtDao()
  private val shopCreditDao = database.shopCreditDao()

  fun observeExpensesByMonth(yearMonth: String): Flow<List<ExpenseEntity>> =
    expenseDao.observeExpensesByMonth(yearMonth)

  fun observeExpensesByDate(dateIso: String): Flow<List<ExpenseEntity>> =
    expenseDao.observeExpensesByDate(dateIso)

  fun observeRecentPlaces(): Flow<List<String>> = expenseDao.observeRecentPlaces()

  fun observeRecentItemNames(): Flow<List<String>> = expenseDao.observeRecentItemNames()

  fun observeAllShoppingItems(): Flow<List<ShoppingItemEntity>> =
    shoppingDao.observeAllShoppingItems()

  fun observeBudgetForMonth(yearMonth: String): Flow<MonthlyBudgetEntity?> =
    budgetDao.observeBudgetForMonth(yearMonth)

  fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

  suspend fun getAllCategoriesSnapshot(): List<CategoryEntity> =
    categoryDao.getAllCategoriesSnapshot()

  suspend fun ensureCategoriesSeeded() {
    database.withTransaction {
      val existing = categoryDao.getAllCategoriesSnapshot()
      val existingKeys = existing.map { it.legacyKey }.toSet()
      val missingDefaults =
        CategoryCatalog.allDefaultEntities().filter { it.legacyKey !in existingKeys }
      if (missingDefaults.isNotEmpty()) {
        val baseExpenseSort =
          (existing.filter { !it.isIncome }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val baseIncomeSort =
          (existing.filter { it.isIncome }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val toInsert =
          if (existing.isEmpty()) {
            missingDefaults
          } else {
            var expOffset = 0
            var incOffset = 0
            missingDefaults.map { entity ->
              val nextSort =
                if (entity.isIncome) baseIncomeSort + incOffset++ else baseExpenseSort + expOffset++
              entity.copy(id = 0L, sortOrder = nextSort)
            }
          }
        categoryDao.insertAllCategories(toInsert)
      }
    }
  }

  suspend fun syncLegacyCustomCategories(configs: List<CustomCategoryConfig>) {
    if (configs.isEmpty()) return
    ensureCategoriesSeeded()
    database.withTransaction {
      var nextSort = categoryDao.getMaxSortOrder() + 1
      configs.forEach { cfg ->
        val existing = categoryDao.getCategoryByLegacyKey(cfg.key)
        if (existing != null) {
          val defaultMatch = ExpenseCategory.findDefaultMatchOrNull(cfg.key)
          val alreadyCustomized =
            existing.isDefault &&
              defaultMatch != null &&
              (existing.name != defaultMatch.bengaliName ||
                existing.iconKey != defaultMatch.iconKey ||
                existing.colorHex != defaultMatch.colorHex)
          if (!existing.isDefault && existing.name == "কাস্টম") {
            categoryDao.updateCategory(
              existing.copy(
                name = cfg.nameBn.ifBlank { existing.name },
                nameEn = cfg.nameEn.ifBlank { cfg.nameBn },
                iconKey = cfg.iconKey.ifBlank { existing.iconKey },
                colorHex = cfg.colorHex,
                placeLabel = cfg.placeLabel,
                namePlaceholder = cfg.namePlaceholder,
              )
            )
          } else if (existing.isDefault && !alreadyCustomized && cfg.nameBn.isNotBlank()) {
            categoryDao.updateCategory(
              existing.copy(
                name = cfg.nameBn,
                nameEn = cfg.nameEn.ifBlank { existing.nameEn },
                iconKey = cfg.iconKey.ifBlank { existing.iconKey },
                colorHex = cfg.colorHex,
                placeLabel = cfg.placeLabel,
                namePlaceholder = cfg.namePlaceholder,
              )
            )
          }
        } else {
          categoryDao.insertCategory(
            CategoryEntity(
              id = 0L,
              name = cfg.nameBn.trim().ifBlank { "কাস্টম" },
              nameEn = cfg.nameEn.trim().ifBlank { cfg.nameBn.trim() },
              iconKey = cfg.iconKey.ifBlank { "category" },
              colorHex = cfg.colorHex,
              sortOrder = nextSort++,
              isDefault = false,
              isHidden = false,
              legacyKey = cfg.key,
              namePlaceholder = cfg.namePlaceholder.trim(),
              placeLabel = cfg.placeLabel.trim(),
            )
          )
        }
      }
      backfillCategoryIdsLocked()
    }
  }

  private suspend fun backfillCategoryIdsLocked() {
    val categories = categoryDao.getAllCategoriesSnapshot()
    if (categories.isEmpty()) return
    val fallbackCat =
      categories.firstOrNull { it.legacyKey == ExpenseCategory.OTHER.name } ?: categories.last()

    fun findMatch(rawKey: String): CategoryEntity {
      val norm = rawKey.trim()
      if (norm.isNotEmpty()) {
        categories.firstOrNull { it.legacyKey.equals(norm, ignoreCase = true) }?.let { return it }
        categories.firstOrNull {
          it.name.equals(norm, ignoreCase = true) || it.nameEn.equals(norm, ignoreCase = true)
        }?.let { return it }
        val builtIn = ExpenseCategory.findDefaultMatchOrNull(norm)
        if (builtIn != null) {
          categories.firstOrNull { it.legacyKey == builtIn.name }?.let { return it }
        }
      }
      return fallbackCat
    }

    expenseDao.getAllExpensesSnapshot().forEach { exp ->
      if (exp.categoryId <= 0L || categories.none { it.id == exp.categoryId }) {
        val resolved = findMatch(exp.category)
        expenseDao.updateExpense(
          exp.copy(
            categoryId = resolved.id,
            category = resolved.legacyKey.ifBlank { exp.category },
          )
        )
      }
    }

    shoppingDao.getAllShoppingItemsSnapshot().forEach { item ->
      if (item.categoryId <= 0L || categories.none { it.id == item.categoryId }) {
        val resolved = findMatch(item.category)
        shoppingDao.updateShoppingItem(
          item.copy(
            categoryId = resolved.id,
            category = resolved.legacyKey.ifBlank { item.category },
          )
        )
      }
    }

    val incomeCategories = categories.filter { it.isIncome }
    if (incomeCategories.isNotEmpty()) {
      val fallbackInc =
        incomeCategories.firstOrNull { it.legacyKey == IncomeCategory.OTHER_INCOME.legacyKey }
          ?: incomeCategories.last()
      fun findIncomeMatch(rawKey: String): CategoryEntity {
        val norm = rawKey.trim()
        if (norm.isNotEmpty()) {
          incomeCategories.firstOrNull { it.legacyKey.equals(norm, ignoreCase = true) }?.let { return it }
          incomeCategories.firstOrNull {
            it.name.equals(norm, ignoreCase = true) || it.nameEn.equals(norm, ignoreCase = true)
          }?.let { return it }
          val builtIn = IncomeCategory.findDefaultMatchOrNull(norm)
          if (builtIn != null) {
            incomeCategories.firstOrNull { it.legacyKey == builtIn.legacyKey }?.let { return it }
          }
        }
        return fallbackInc
      }
      incomeDao.getAllIncomesSnapshot().forEach { inc ->
        if (inc.categoryId <= 0L || incomeCategories.none { it.id == inc.categoryId }) {
          val resolved = findIncomeMatch(inc.category)
          incomeDao.updateIncome(
            inc.copy(
              categoryId = resolved.id,
              category = resolved.legacyKey.ifBlank { inc.category },
            )
          )
        }
      }
    }

    recurringRuleDao.getAllRulesSnapshot().forEach { rule ->
      if (rule.categoryId <= 0L || categories.none { it.id == rule.categoryId }) {
        val resolved = findMatch(rule.category)
        recurringRuleDao.updateRule(
          rule.copy(
            categoryId = resolved.id,
            category = resolved.legacyKey.ifBlank { rule.category },
          )
        )
      }
    }
  }

  suspend fun saveCategory(
    editingId: Long? = null,
    legacyKeyHint: String? = null,
    nameBn: String,
    nameEn: String = "",
    iconKey: String,
    colorHex: Long,
    placeLabel: String = "",
    namePlaceholder: String = "",
    isIncome: Boolean = false,
    monthlyBudget: Double? = null,
  ): CategoryEntity {
    ensureCategoriesSeeded()
    return database.withTransaction {
      val trimmedBn = nameBn.trim()
      val trimmedEn = nameEn.trim().ifBlank { trimmedBn }
      val target =
        when {
          editingId != null && editingId > 0L -> categoryDao.getCategoryById(editingId)
          !legacyKeyHint.isNullOrBlank() -> categoryDao.getCategoryByLegacyKey(legacyKeyHint)
          else -> null
        }

      if (target != null) {
        val updated =
          target.copy(
            name = trimmedBn.ifBlank { target.name },
            nameEn = trimmedEn.ifBlank { target.nameEn },
            iconKey = iconKey.ifBlank { target.iconKey },
            colorHex = colorHex,
            placeLabel = placeLabel.trim(),
            namePlaceholder = namePlaceholder.trim(),
            monthlyBudget =
              if (target.isIncome) null else (monthlyBudget?.takeIf { it > 0.0 } ?: target.monthlyBudget),
          )
        categoryDao.updateCategory(updated)
        updated
      } else {
        val newKey = legacyKeyHint?.takeIf { it.isNotBlank() } ?: CategoryCatalog.newCustomKey()
        val sortOrder = categoryDao.getMaxSortOrder() + 1
        val created =
          CategoryEntity(
            id = 0L,
            name = trimmedBn.ifBlank { "নতুন ক্যাটাগরি" },
            nameEn = trimmedEn,
            iconKey = iconKey.ifBlank { if (isIncome) "money_bag" else "category" },
            colorHex = colorHex,
            sortOrder = sortOrder,
            isDefault = false,
            isHidden = false,
            legacyKey = newKey,
            namePlaceholder = namePlaceholder.trim(),
            placeLabel = placeLabel.trim(),
            isIncome = isIncome,
            monthlyBudget = if (isIncome) null else monthlyBudget?.takeIf { it > 0.0 },
          )
        val newId = categoryDao.insertCategory(created)
        created.copy(id = newId)
      }
    }
  }

  suspend fun updateCategoryBudget(categoryId: Long, monthlyBudget: Double?) {
    categoryDao.updateCategoryBudget(categoryId, monthlyBudget?.takeIf { it > 0.0 })
  }

  suspend fun setCategoryHidden(categoryId: Long, hidden: Boolean) {
    categoryDao.setCategoryHidden(categoryId, hidden)
  }

  suspend fun updateCategoryOrders(orderedIds: List<Long>) {
    database.withTransaction {
      orderedIds.forEachIndexed { index, id -> categoryDao.updateSortOrder(id, index) }
    }
  }

  suspend fun countExpensesForCategory(categoryId: Long): Int {
    val entity = categoryDao.getCategoryById(categoryId) ?: return 0
    return if (entity.isIncome) {
      incomeDao.countIncomesForCategory(entity.id, entity.legacyKey)
    } else {
      expenseDao.countExpensesForCategory(entity.id, entity.legacyKey)
    }
  }

  suspend fun deleteCategoryAndReassign(
    categoryId: Long,
    targetCategoryId: Long?,
  ): Boolean {
    ensureCategoriesSeeded()
    return database.withTransaction {
      val toDelete = categoryDao.getCategoryById(categoryId) ?: return@withTransaction false
      if (toDelete.isDefault) return@withTransaction false

      val pool = categoryDao.getAllCategoriesSnapshot().filter { it.isIncome == toDelete.isIncome }
      val fallbackKey =
        if (toDelete.isIncome) IncomeCategory.OTHER_INCOME.legacyKey else ExpenseCategory.OTHER.name
      val target =
        pool.firstOrNull { it.id == targetCategoryId && it.id != categoryId }
          ?: pool.firstOrNull { it.legacyKey == fallbackKey && it.id != categoryId }
          ?: pool.firstOrNull { it.id != categoryId }
          ?: return@withTransaction false

      val newKey = target.legacyKey.ifBlank { "cat_${target.id}" }
      if (toDelete.isIncome) {
        incomeDao.reassignCategoryById(
          oldCategoryId = toDelete.id,
          oldKey = toDelete.legacyKey,
          newCategoryId = target.id,
          newKey = newKey,
        )
      } else {
        expenseDao.reassignCategoryById(
          oldCategoryId = toDelete.id,
          oldKey = toDelete.legacyKey,
          newCategoryId = target.id,
          newKey = newKey,
        )
        shoppingDao.reassignCategoryById(
          oldCategoryId = toDelete.id,
          oldKey = toDelete.legacyKey,
          newCategoryId = target.id,
          newKey = newKey,
        )
        recurringRuleDao.reassignCategoryById(
          oldCategoryId = toDelete.id,
          oldKey = toDelete.legacyKey,
          newCategoryId = target.id,
          newKey = newKey,
        )
      }
      categoryDao.deleteCustomCategoryById(toDelete.id)
      true
    }
  }

  suspend fun resetBuiltInCategory(categoryId: Long) {
    database.withTransaction {
      val existing = categoryDao.getCategoryById(categoryId) ?: return@withTransaction
      if (!existing.isDefault) return@withTransaction
      if (existing.isIncome) {
        val builtIn =
          IncomeCategory.findDefaultMatchOrNull(existing.legacyKey) ?: return@withTransaction
        categoryDao.updateCategory(
          existing.copy(
            name = builtIn.bengaliName,
            nameEn = builtIn.englishName,
            iconKey = builtIn.iconKey,
            colorHex = builtIn.colorHex,
            namePlaceholder = "",
            placeLabel = "",
          )
        )
      } else {
        val builtIn =
          ExpenseCategory.findDefaultMatchOrNull(existing.legacyKey) ?: return@withTransaction
        categoryDao.updateCategory(
          existing.copy(
            name = builtIn.bengaliName,
            nameEn = builtIn.englishName,
            iconKey = builtIn.iconKey,
            colorHex = builtIn.colorHex,
            namePlaceholder = "",
            placeLabel = "",
          )
        )
      }
    }
  }

  private suspend fun resolveCategoryForEntity(
    categoryId: Long,
    categoryKey: String,
  ): Pair<Long, String> {
    if (categoryDao.getCategoryCount() == 0) {
      ensureCategoriesSeeded()
    }
    if (categoryId > 0L) {
      val byId = categoryDao.getCategoryById(categoryId)
      if (byId != null) {
        return byId.id to (byId.legacyKey.ifBlank { "cat_${byId.id}" })
      }
    }
    val normKey = categoryKey.trim()
    if (normKey.isNotEmpty()) {
      categoryDao.getCategoryByLegacyKey(normKey)?.let {
        return it.id to (it.legacyKey.ifBlank { "cat_${it.id}" })
      }
      categoryDao.getCategoryByName(normKey)?.let {
        return it.id to (it.legacyKey.ifBlank { "cat_${it.id}" })
      }
      val builtIn = ExpenseCategory.findDefaultMatchOrNull(normKey)
      if (builtIn != null) {
        categoryDao.getCategoryByLegacyKey(builtIn.name)?.let {
          return it.id to it.legacyKey
        }
      }
    }
    val fallback =
      categoryDao.getCategoryByLegacyKey(ExpenseCategory.OTHER.name)
        ?: categoryDao.getAllCategoriesSnapshot().firstOrNull()
    return if (fallback != null) {
      fallback.id to (fallback.legacyKey.ifBlank { "cat_${fallback.id}" })
    } else {
      categoryId to normKey.ifBlank { ExpenseCategory.OTHER.name }
    }
  }

  suspend fun getExpenseById(id: Long): ExpenseEntity? = expenseDao.getExpenseById(id)

  suspend fun existsForRecurringDue(ruleId: Long, dueDateIso: String): Boolean =
    expenseDao.existsForRecurringDue(ruleId, dueDateIso)

  suspend fun saveExpense(expense: ExpenseEntity): Long {
    val (resolvedId, resolvedKey) = resolveCategoryForEntity(expense.categoryId, expense.category)
    val resolvedWalletId =
      expense.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val normalized =
      expense.copy(
        categoryId = resolvedId,
        category = resolvedKey,
        walletId = resolvedWalletId,
      )
    return database.withTransaction {
      val expId =
        if (normalized.id == 0L) {
          expenseDao.insertExpense(normalized)
        } else {
          expenseDao.updateExpense(normalized)
          normalized.id
        }
      if (!normalized.isCreditPurchase) {
        val existingLink = shopCreditDao.getCreditPurchaseByExpenseId(expId)
        if (existingLink != null) {
          shopCreditDao.deleteItemsByPurchaseId(existingLink.id)
          shopCreditDao.deleteCreditPurchaseByExpenseId(expId)
        }
      }
      expId
    }
  }

  suspend fun saveCreditExpenseTransaction(
    expense: ExpenseEntity,
    shopId: Long,
    items: List<CreditPurchaseItemEntity>,
  ): Long {
    require(shopId > 0L) { "দোকান নির্বাচন করুন" }
    val (resolvedId, resolvedKey) = resolveCategoryForEntity(expense.categoryId, expense.category)
    val normalized =
      expense.copy(
        categoryId = resolvedId,
        category = resolvedKey,
        walletId = expense.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID,
        isCreditPurchase = true,
      )
    return database.withTransaction {
      val expId =
        if (normalized.id == 0L) {
          expenseDao.insertExpense(normalized)
        } else {
          expenseDao.updateExpense(normalized)
          normalized.id
        }
      val existingLink = shopCreditDao.getCreditPurchaseByExpenseId(expId)
      val purchaseId =
        if (existingLink != null) {
          shopCreditDao.updateCreditPurchase(
            existingLink.copy(shopId = shopId, dateIso = normalized.dateIso)
          )
          shopCreditDao.deleteItemsByPurchaseId(existingLink.id)
          existingLink.id
        } else {
          shopCreditDao.insertCreditPurchase(
            CreditPurchaseEntity(
              shopId = shopId,
              expenseId = expId,
              dateIso = normalized.dateIso,
              createdAt = normalized.createdAt,
            )
          )
        }
      val cleanItems =
        items
          .filter { it.itemName.isNotBlank() }
          .map { line ->
            val q = line.quantity.takeIf { it > 0.0 } ?: 1.0
            val p = line.unitPrice.coerceAtLeast(0.0)
            val total = if (line.lineTotal > 0.0) line.lineTotal else q * p
            line.copy(
              id = 0L,
              purchaseId = purchaseId,
              itemName = line.itemName.trim(),
              quantity = q,
              unitPrice = p,
              lineTotal = total,
            )
          }
      if (cleanItems.isNotEmpty()) {
        shopCreditDao.insertCreditPurchaseItems(cleanItems)
      }
      expId
    }
  }

  suspend fun deleteExpense(expense: ExpenseEntity) {
    database.withTransaction {
      val link = shopCreditDao.getCreditPurchaseByExpenseId(expense.id)
      if (link != null) {
        shopCreditDao.deleteItemsByPurchaseId(link.id)
        shopCreditDao.deleteCreditPurchaseByExpenseId(expense.id)
      }
      expenseDao.deleteExpense(expense)
    }
  }

  suspend fun deleteExpenseById(id: Long) {
    database.withTransaction {
      val link = shopCreditDao.getCreditPurchaseByExpenseId(id)
      if (link != null) {
        shopCreditDao.deleteItemsByPurchaseId(link.id)
        shopCreditDao.deleteCreditPurchaseByExpenseId(id)
      }
      expenseDao.deleteExpenseById(id)
    }
  }

  // ==================== Income ====================

  fun observeAllIncomes(): Flow<List<IncomeEntity>> = incomeDao.observeAllIncomes()

  fun observeIncomesByMonth(yearMonth: String): Flow<List<IncomeEntity>> =
    incomeDao.observeIncomesByMonth(yearMonth)

  suspend fun getAllIncomesSnapshot(): List<IncomeEntity> = incomeDao.getAllIncomesSnapshot()

  private suspend fun resolveIncomeCategoryForEntity(
    categoryId: Long,
    categoryKey: String,
  ): Pair<Long, String> {
    if (categoryDao.getCategoryCount() == 0) {
      ensureCategoriesSeeded()
    }
    val allIncomeCats = categoryDao.getAllCategoriesSnapshot().filter { it.isIncome }
    if (categoryId > 0L) {
      allIncomeCats.firstOrNull { it.id == categoryId }?.let {
        return it.id to (it.legacyKey.ifBlank { "cat_${it.id}" })
      }
    }
    val normKey = categoryKey.trim()
    if (normKey.isNotEmpty()) {
      allIncomeCats.firstOrNull { it.legacyKey.equals(normKey, ignoreCase = true) }?.let {
        return it.id to (it.legacyKey.ifBlank { "cat_${it.id}" })
      }
      allIncomeCats.firstOrNull {
        it.name.equals(normKey, ignoreCase = true) || it.nameEn.equals(normKey, ignoreCase = true)
      }?.let {
        return it.id to (it.legacyKey.ifBlank { "cat_${it.id}" })
      }
      val builtIn = IncomeCategory.findDefaultMatchOrNull(normKey)
      if (builtIn != null) {
        allIncomeCats.firstOrNull { it.legacyKey == builtIn.legacyKey }?.let {
          return it.id to it.legacyKey
        }
      }
    }
    val fallback =
      allIncomeCats.firstOrNull { it.legacyKey == IncomeCategory.OTHER_INCOME.legacyKey }
        ?: allIncomeCats.firstOrNull()
    return if (fallback != null) {
      fallback.id to (fallback.legacyKey.ifBlank { "cat_${fallback.id}" })
    } else {
      categoryId to normKey.ifBlank { IncomeCategory.OTHER_INCOME.legacyKey }
    }
  }

  suspend fun saveIncome(income: IncomeEntity): Long {
    val (resolvedId, resolvedKey) =
      resolveIncomeCategoryForEntity(income.categoryId, income.category)
    val resolvedWalletId =
      income.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val normalized =
      income.copy(
        categoryId = resolvedId,
        category = resolvedKey,
        walletId = resolvedWalletId,
      )
    return if (normalized.id == 0L) {
      incomeDao.insertIncome(normalized)
    } else {
      incomeDao.updateIncome(normalized)
      normalized.id
    }
  }

  suspend fun deleteIncome(income: IncomeEntity) {
    incomeDao.deleteIncome(income)
  }

  // ==================== Salary-Cycle Periods ====================

  fun observeAllPeriods(): Flow<List<PeriodEntity>> = periodDao.observeAllPeriods()

  fun observeOpenPeriod(): Flow<PeriodEntity?> = periodDao.observeOpenPeriod()

  suspend fun getAllPeriodsSnapshot(): List<PeriodEntity> = periodDao.getAllPeriodsSnapshot()

  suspend fun getOpenPeriodSnapshot(): PeriodEntity? = periodDao.getOpenPeriodSnapshot()

  suspend fun getPeriodById(id: Long): PeriodEntity? = periodDao.getPeriodById(id)

  suspend fun completeInitialPeriodSetupTransaction(
    initialStartDate: String,
    initialBudget: Double,
    fallbackDefaultBudget: Double?,
  ): PeriodEntity {
    return database.withTransaction {
      val existingPeriods = periodDao.getAllPeriodsSnapshot()
      if (existingPeriods.isNotEmpty()) {
        val open = existingPeriods.firstOrNull { it.isOpen }
        if (open != null) return@withTransaction open
      }
      val existingExpenses = expenseDao.getAllExpensesSnapshot()
      val existingIncomes = incomeDao.getAllIncomesSnapshot()
      val legacyBudgets = budgetDao.getAllBudgetsSnapshot()
      val periodsToCreate =
        PeriodAnalyticsEngine.buildBackfillPeriodsForHistory(
          initialStartDate = initialStartDate,
          initialBudget = initialBudget,
          existingExpenses = existingExpenses,
          existingIncomes = existingIncomes,
          legacyBudgets = legacyBudgets,
          fallbackDefaultBudget = fallbackDefaultBudget,
        )
      periodDao.clearAllPeriods()
      periodDao.insertAllPeriods(periodsToCreate)
      periodDao.getOpenPeriodSnapshot() ?: periodsToCreate.last()
    }
  }

  suspend fun closeCurrentPeriodTransaction(
    closingDateIso: String,
    nextPeriodBudget: Double,
    carryOverRemaining: Boolean,
    defaultFallbackBudget: Double = 0.0,
  ): PeriodEntity? {
    return database.withTransaction {
      val open =
        periodDao.getOpenPeriodSnapshot()
          ?: PeriodEntity(
            id = 0L,
            startDate =
              BengaliFormatters.startOfMonthIso(
                BengaliFormatters.yearMonthFromDate(closingDateIso)
              ),
            endDate = null,
            budget = defaultFallbackBudget.coerceAtLeast(0.0),
            carryOver = 0.0,
            closedAt = null,
          ).let { fallback ->
            val newId = periodDao.insertPeriod(fallback)
            fallback.copy(id = newId)
          }

      if (closingDateIso < open.startDate) {
        return@withTransaction null
      }

      val carryOverAmount =
        if (carryOverRemaining) {
          val spentInOpen =
            expenseDao
              .getExpensesInDateRangeSnapshot(open.startDate, closingDateIso)
              .sumOf { it.amount }
          (open.effectiveBudget - spentInOpen).coerceAtLeast(0.0)
        } else {
          0.0
        }

      val nowMillis = System.currentTimeMillis()
      periodDao.updatePeriod(
        open.copy(
          endDate = closingDateIso,
          closedAt = nowMillis,
        )
      )
      val nextStart = BengaliFormatters.shiftDaysIso(closingDateIso, 1)
      val nextPeriod =
        PeriodEntity(
          id = 0L,
          startDate = nextStart,
          endDate = null,
          budget = nextPeriodBudget.coerceAtLeast(0.0),
          carryOver = carryOverAmount,
          closedAt = null,
        )
      val nextId = periodDao.insertPeriod(nextPeriod)
      nextPeriod.copy(id = nextId)
    }
  }

  suspend fun undoLastClosedPeriodTransaction(
    mergeIfCurrentHasEntries: Boolean = false,
  ): UndoClosePeriodResult {
    return database.withTransaction {
      val currentOpen = periodDao.getOpenPeriodSnapshot()
      val lastClosed =
        periodDao.getMostRecentClosedPeriod() ?: return@withTransaction UndoClosePeriodResult.NoClosedPeriodFound

      if (currentOpen != null) {
        val entriesInOpen =
          expenseDao.countExpensesInDateRange(currentOpen.startDate, null) +
            incomeDao.countIncomesInDateRange(currentOpen.startDate, null)
        if (entriesInOpen > 0 && !mergeIfCurrentHasEntries) {
          return@withTransaction UndoClosePeriodResult.NeedsMergeConfirmation(
            entriesInOpenPeriod = entriesInOpen,
            closedPeriodStart = lastClosed.startDate,
            openPeriodStart = currentOpen.startDate,
          )
        }
        periodDao.deletePeriodById(currentOpen.id)
      }

      periodDao.updatePeriod(
        lastClosed.copy(
          endDate = null,
          closedAt = null,
        )
      )
      UndoClosePeriodResult.Success
    }
  }

  suspend fun updatePeriodBoundariesTransaction(
    periodId: Long,
    newStartDate: String?,
    newEndDate: String?,
  ): Boolean {
    return database.withTransaction {
      val allAsc = periodDao.getAllPeriodsSnapshot().sortedBy { it.startDate }
      val idx = allAsc.indexOfFirst { it.id == periodId }
      if (idx < 0) return@withTransaction false

      val target = allAsc[idx]
      val prev = allAsc.getOrNull(idx - 1)
      val next = allAsc.getOrNull(idx + 1)

      val resolvedStart = newStartDate?.trim()?.takeIf { it.isNotBlank() } ?: target.startDate
      val resolvedEnd =
        if (target.isOpen) null
        else newEndDate?.trim()?.takeIf { it.isNotBlank() } ?: target.endDate

      if (resolvedEnd != null && resolvedStart > resolvedEnd) return@withTransaction false

      if (prev != null) {
        val prevNewEnd = BengaliFormatters.shiftDaysIso(resolvedStart, -1)
        if (prev.startDate > prevNewEnd) return@withTransaction false
        periodDao.updatePeriod(prev.copy(endDate = prevNewEnd))
      }

      if (next != null && resolvedEnd != null) {
        val nextNewStart = BengaliFormatters.shiftDaysIso(resolvedEnd, 1)
        if (next.endDate != null && nextNewStart > next.endDate) return@withTransaction false
        periodDao.updatePeriod(next.copy(startDate = nextNewStart))
      }

      periodDao.updatePeriod(
        target.copy(
          startDate = resolvedStart,
          endDate = resolvedEnd,
        )
      )
      true
    }
  }

  suspend fun updatePeriodBudgetTransaction(periodId: Long, budget: Double) {
    database.withTransaction {
      val period = periodDao.getPeriodById(periodId) ?: return@withTransaction
      periodDao.updatePeriod(period.copy(budget = budget.coerceAtLeast(0.0)))
    }
  }

  suspend fun queryExpensesForSearch(
    startDate: String?,
    endDate: String?,
    minAmount: Double?,
    maxAmount: Double?,
    isNeeded: Boolean?,
  ): List<ExpenseEntity> =
    expenseDao.queryExpensesForSearch(startDate, endDate, minAmount, maxAmount, isNeeded)

  suspend fun queryIncomesForSearch(
    startDate: String?,
    endDate: String?,
    minAmount: Double?,
    maxAmount: Double?,
  ): List<IncomeEntity> = incomeDao.queryIncomesForSearch(startDate, endDate, minAmount, maxAmount)

  // ==================== Recurring Rules ====================

  fun observeAllRecurringRules(): Flow<List<RecurringRuleEntity>> =
    recurringRuleDao.observeAllRules()

  suspend fun getAllRecurringRulesSnapshot(): List<RecurringRuleEntity> =
    recurringRuleDao.getAllRulesSnapshot()

  suspend fun getRecurringRuleById(id: Long): RecurringRuleEntity? =
    recurringRuleDao.getRuleById(id)

  suspend fun saveRecurringRule(rule: RecurringRuleEntity): Long {
    val (resolvedId, resolvedKey) = resolveCategoryForEntity(rule.categoryId, rule.category)
    val resolvedWalletId =
      rule.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val normalized =
      rule.copy(
        categoryId = resolvedId,
        category = resolvedKey,
        walletId = resolvedWalletId,
      )
    return if (normalized.id == 0L) {
      recurringRuleDao.insertRule(normalized)
    } else {
      recurringRuleDao.updateRule(normalized)
      normalized.id
    }
  }

  suspend fun setRecurringRulePaused(ruleId: Long, isPaused: Boolean) {
    recurringRuleDao.setRulePaused(ruleId, isPaused)
  }

  suspend fun deleteRecurringRule(ruleId: Long, deletePastAutoCreatedEntries: Boolean) {
    database.withTransaction {
      if (deletePastAutoCreatedEntries) {
        expenseDao.deleteAutoCreatedByRuleId(ruleId)
      }
      recurringRuleDao.deleteRuleById(ruleId)
    }
  }

  suspend fun saveShoppingItem(item: ShoppingItemEntity) {
    val (resolvedId, resolvedKey) = resolveCategoryForEntity(item.categoryId, item.category)
    val normalized = item.copy(categoryId = resolvedId, category = resolvedKey)
    if (normalized.id == 0L) {
      shoppingDao.insertShoppingItem(normalized)
    } else {
      shoppingDao.updateShoppingItem(normalized)
    }
  }

  suspend fun deleteShoppingItem(item: ShoppingItemEntity) {
    shoppingDao.deleteShoppingItem(item)
  }

  suspend fun deleteBoughtShoppingItems() {
    shoppingDao.deleteBoughtItems()
  }

  suspend fun toggleShoppingItemBought(item: ShoppingItemEntity, todayIso: String): Boolean {
    return database.withTransaction {
      if (!item.isBought) {
        val (resolvedId, resolvedKey) = resolveCategoryForEntity(item.categoryId, item.category)
        val expense =
          ExpenseEntity(
            amount = item.estimatedPrice,
            itemName = item.name,
            category = resolvedKey,
            categoryId = resolvedId,
            place = item.place.ifBlank { "বাজার" },
            note = "",
            dateIso = todayIso,
            yearMonth = BengaliFormatters.yearMonthFromDate(todayIso),
            isNeeded = true,
            createdAt = System.currentTimeMillis(),
          )
        val newExpenseId = expenseDao.insertExpense(expense)
        shoppingDao.updateShoppingItem(
          item.copy(
            categoryId = resolvedId,
            category = resolvedKey,
            isBought = true,
            linkedExpenseId = newExpenseId,
          )
        )
        true
      } else {
        item.linkedExpenseId?.let { expenseId -> expenseDao.deleteExpenseById(expenseId) }
        shoppingDao.updateShoppingItem(item.copy(isBought = false, linkedExpenseId = null))
        false
      }
    }
  }

  fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()

  fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>> = budgetDao.observeAllBudgets()

  fun observeAllTodoItems(): Flow<List<TodoItemEntity>> = todoDao.observeAllTodos()

  suspend fun getAllTodoItemsSnapshot(): List<TodoItemEntity> = todoDao.getAllTodosSnapshot()

  suspend fun getTodoItemById(id: Long): TodoItemEntity? = todoDao.getTodoById(id)

  suspend fun saveTodoItem(item: TodoItemEntity): Long {
    return if (item.id == 0L) {
      todoDao.insertTodo(item)
    } else {
      todoDao.updateTodo(item)
      item.id
    }
  }

  suspend fun restoreTodoItem(item: TodoItemEntity): Long = todoDao.insertTodo(item)

  suspend fun deleteTodoItem(item: TodoItemEntity) {
    todoDao.deleteTodo(item)
  }

  suspend fun deleteTodoItemById(id: Long) {
    todoDao.deleteTodoById(id)
  }

  // ==================== Categories, Backup & Purge ====================

  suspend fun reassignDeletedCategoryToOther(deletedKey: String) {
    ensureCategoriesSeeded()
    database.withTransaction {
      val other = categoryDao.getCategoryByLegacyKey(ExpenseCategory.OTHER.name)
      val target = categoryDao.getCategoryByLegacyKey(deletedKey)
      if (target != null && !target.isDefault) {
        deleteCategoryAndReassign(target.id, other?.id)
      } else {
        val otherId = other?.id ?: 0L
        expenseDao.reassignCategoryById(
          oldCategoryId = target?.id ?: -1L,
          oldKey = deletedKey,
          newCategoryId = otherId,
          newKey = ExpenseCategory.OTHER.name,
        )
        shoppingDao.reassignCategoryById(
          oldCategoryId = target?.id ?: -1L,
          oldKey = deletedKey,
          newCategoryId = otherId,
          newKey = ExpenseCategory.OTHER.name,
        )
      }
    }
  }

  // ==================== Amar Taka: Wallets, Transfers, Savings Goals & Debts ====================

  fun observeAllWallets(): Flow<List<WalletEntity>> = walletDao.observeAllWallets()

  suspend fun getAllWalletsSnapshot(): List<WalletEntity> = walletDao.getAllWalletsSnapshot()

  suspend fun ensureDefaultWalletSeeded() {
    database.withTransaction {
      if (walletDao.getAllWalletsSnapshot().isEmpty()) {
        walletDao.insertWallet(WalletEntity.defaultCashWallet())
      }
    }
  }

  suspend fun saveWallet(wallet: WalletEntity): Long {
    ensureDefaultWalletSeeded()
    return database.withTransaction {
      val trimmedName = wallet.name.trim().ifBlank { "ওয়ালেট" }
      if (wallet.id == 0L) {
        val nextSort = walletDao.getMaxSortOrder() + 1
        walletDao.insertWallet(
          wallet.copy(
            name = trimmedName,
            sortOrder = nextSort,
            isDefault = false,
          )
        )
      } else {
        val existing = walletDao.getWalletById(wallet.id)
        walletDao.updateWallet(
          wallet.copy(
            name = trimmedName,
            isDefault = existing?.isDefault ?: wallet.isDefault,
          )
        )
        wallet.id
      }
    }
  }

  suspend fun setWalletArchived(walletId: Long, archived: Boolean): Boolean {
    ensureDefaultWalletSeeded()
    return database.withTransaction {
      val all = walletDao.getAllWalletsSnapshot()
      if (archived) {
        val remainingActive = all.count { !it.isArchived && it.id != walletId }
        if (remainingActive <= 0) return@withTransaction false
      }
      walletDao.setArchived(walletId, archived)
      true
    }
  }

  suspend fun reorderWallets(orderedIds: List<Long>) {
    database.withTransaction {
      orderedIds.forEachIndexed { index, id -> walletDao.updateSortOrder(id, index) }
    }
  }

  fun observeAllWalletTransfers(): Flow<List<WalletTransferEntity>> =
    walletTransferDao.observeAllTransfers()

  suspend fun getAllWalletTransfersSnapshot(): List<WalletTransferEntity> =
    walletTransferDao.getAllTransfersSnapshot()

  private suspend fun ensureTransferFeeCategoryLocked(): CategoryEntity {
    val existing = categoryDao.getAllCategoriesSnapshot()
    existing
      .firstOrNull { !it.isIncome && (it.legacyKey == "TRANSFER_FEE" || it.name == "চার্জ/ফি") }
      ?.let { return it }
    val nextSort = categoryDao.getMaxSortOrder() + 1
    val entity =
      CategoryEntity(
        id = 0L,
        name = "চার্জ/ফি",
        nameEn = "Transfer Fee",
        iconKey = "percent",
        colorHex = 0xFFD97706L,
        sortOrder = nextSort,
        isDefault = false,
        isHidden = false,
        legacyKey = "TRANSFER_FEE",
        namePlaceholder = "",
        placeLabel = "",
        isIncome = false,
        monthlyBudget = null,
      )
    val newId = categoryDao.insertCategory(entity)
    return entity.copy(id = newId)
  }

  suspend fun saveWalletTransferTransaction(
    editingId: Long = 0L,
    fromWalletId: Long,
    toWalletId: Long,
    amount: Double,
    fee: Double,
    dateIso: String,
    note: String = "",
  ): Long {
    require(fromWalletId != toWalletId && amount > 0.0) { "অবৈধ ওয়ালেট ট্রান্সফার তথ্য" }
    ensureCategoriesSeeded()
    ensureDefaultWalletSeeded()
    return database.withTransaction {
      val existing = if (editingId > 0L) walletTransferDao.getTransferById(editingId) else null
      val fromWalletName = walletDao.getWalletById(fromWalletId)?.name ?: "ওয়ালেট"
      val toWalletName = walletDao.getWalletById(toWalletId)?.name ?: "ওয়ালেট"
      val nowMillis = existing?.createdAt ?: System.currentTimeMillis()
      val cleanFee = fee.coerceAtLeast(0.0)
      val cleanNote = note.trim()

      val resolvedFeeExpenseId: Long? =
        if (cleanFee > 0.0) {
          val feeCategory = ensureTransferFeeCategoryLocked()
          val feeExpense =
            ExpenseEntity(
              id = existing?.feeExpenseId ?: 0L,
              amount = cleanFee,
              itemName = "চার্জ/ফি ($fromWalletName → $toWalletName)",
              category = feeCategory.legacyKey.ifBlank { "TRANSFER_FEE" },
              categoryId = feeCategory.id,
              place = fromWalletName,
              note = cleanNote,
              dateIso = dateIso,
              yearMonth = BengaliFormatters.yearMonthFromDate(dateIso),
              isNeeded = true,
              createdAt = nowMillis,
              walletId = fromWalletId,
            )
          if (feeExpense.id == 0L) {
            expenseDao.insertExpense(feeExpense)
          } else {
            expenseDao.updateExpense(feeExpense)
            feeExpense.id
          }
        } else {
          existing?.feeExpenseId?.let { expenseDao.deleteExpenseById(it) }
          null
        }

      val transfer =
        WalletTransferEntity(
          id = existing?.id ?: 0L,
          fromWalletId = fromWalletId,
          toWalletId = toWalletId,
          amount = amount,
          fee = cleanFee,
          feeExpenseId = resolvedFeeExpenseId,
          dateIso = dateIso,
          note = cleanNote,
          createdAt = nowMillis,
        )
      if (transfer.id == 0L) {
        walletTransferDao.insertTransfer(transfer)
      } else {
        walletTransferDao.updateTransfer(transfer)
        transfer.id
      }
    }
  }

  suspend fun deleteWalletTransferTransaction(transferId: Long) {
    database.withTransaction {
      val existing = walletTransferDao.getTransferById(transferId) ?: return@withTransaction
      existing.feeExpenseId?.let { expenseDao.deleteExpenseById(it) }
      walletTransferDao.deleteTransferById(transferId)
    }
  }

  fun observeAllSavingsGoals(): Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAllGoals()

  suspend fun getAllSavingsGoalsSnapshot(): List<SavingsGoalEntity> =
    savingsGoalDao.getAllGoalsSnapshot()

  fun observeAllSavingsGoalTransactions(): Flow<List<SavingsGoalTransactionEntity>> =
    savingsGoalDao.observeAllTransactions()

  suspend fun getAllSavingsGoalTransactionsSnapshot(): List<SavingsGoalTransactionEntity> =
    savingsGoalDao.getAllTransactionsSnapshot()

  suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Long {
    return database.withTransaction {
      val clean = goal.copy(name = goal.name.trim().ifBlank { "সঞ্চয় লক্ষ্য" })
      if (clean.id == 0L) {
        savingsGoalDao.insertGoal(clean)
      } else {
        savingsGoalDao.updateGoal(clean)
        clean.id
      }
    }
  }

  suspend fun setSavingsGoalCompleted(goalId: Long, completed: Boolean) {
    database.withTransaction {
      val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
      savingsGoalDao.updateGoal(goal.copy(isCompleted = completed))
    }
  }

  suspend fun setSavingsGoalArchived(goalId: Long, archived: Boolean) {
    database.withTransaction {
      val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
      savingsGoalDao.updateGoal(goal.copy(isArchived = archived))
    }
  }

  suspend fun markSavingsGoalReminded(goalId: Long, yearMonth: String) {
    database.withTransaction {
      val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
      savingsGoalDao.updateGoal(goal.copy(lastRemindedMonth = yearMonth))
    }
  }

  suspend fun deleteSavingsGoalTransaction(goalId: Long) {
    database.withTransaction {
      savingsGoalDao.deleteTransactionsForGoal(goalId)
      savingsGoalDao.deleteGoalById(goalId)
    }
  }

  suspend fun saveSavingsTransaction(tx: SavingsGoalTransactionEntity): Long {
    val resolvedWallet = tx.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val clean = tx.copy(walletId = resolvedWallet, note = tx.note.trim())
    return database.withTransaction {
      if (clean.id == 0L) {
        savingsGoalDao.insertTransaction(clean)
      } else {
        savingsGoalDao.updateTransaction(clean)
        clean.id
      }
    }
  }

  suspend fun deleteSavingsTransaction(txId: Long) {
    database.withTransaction { savingsGoalDao.deleteTransactionById(txId) }
  }

  fun observeAllDebts(): Flow<List<DebtEntity>> = debtDao.observeAllDebts()

  suspend fun getAllDebtsSnapshot(): List<DebtEntity> = debtDao.getAllDebtsSnapshot()

  fun observeAllDebtPayments(): Flow<List<DebtPaymentEntity>> = debtDao.observeAllPayments()

  suspend fun getAllDebtPaymentsSnapshot(): List<DebtPaymentEntity> =
    debtDao.getAllPaymentsSnapshot()

  suspend fun saveDebt(debt: DebtEntity): Long {
    val resolvedWallet = debt.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    return database.withTransaction {
      val clean =
        debt.copy(
          personName = debt.personName.trim().ifBlank { "অন্যান্য" },
          walletId = resolvedWallet,
          note = debt.note.trim(),
        )
      if (clean.id == 0L) {
        debtDao.insertDebt(clean)
      } else {
        val paid = debtDao.getPaymentsForDebtSnapshot(clean.id).sumOf { it.amount }
        val settled = clean.amount > 0.0 && paid >= clean.amount - 0.001
        debtDao.updateDebt(clean.copy(isSettled = settled))
        clean.id
      }
    }
  }

  suspend fun deleteDebtTransaction(debtId: Long): List<ReceiptPhotoAttachment> {
    return database.withTransaction {
      val existing = debtDao.getDebtById(debtId)
      val photos = existing?.photos ?: emptyList()
      debtDao.deletePaymentsForDebt(debtId)
      debtDao.deleteDebtById(debtId)
      photos
    }
  }

  suspend fun saveDebtPaymentTransaction(payment: DebtPaymentEntity): Long {
    val resolvedWallet = payment.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val clean = payment.copy(walletId = resolvedWallet, note = payment.note.trim())
    return database.withTransaction {
      val savedId =
        if (clean.id == 0L) {
          debtDao.insertPayment(clean)
        } else {
          debtDao.updatePayment(clean)
          clean.id
        }
      recalculateDebtSettledLocked(clean.debtId)
      savedId
    }
  }

  suspend fun deleteDebtPaymentTransaction(paymentId: Long) {
    database.withTransaction {
      val existing = debtDao.getPaymentById(paymentId) ?: return@withTransaction
      debtDao.deletePaymentById(paymentId)
      recalculateDebtSettledLocked(existing.debtId)
    }
  }

  suspend fun markDebtSettledInFullTransaction(
    debtId: Long,
    fallbackWalletId: Long = WalletEntity.DEFAULT_WALLET_ID,
    todayIso: String = BengaliFormatters.currentDateIso(),
    note: String = "সম্পূর্ণ পরিশোধ",
  ): Boolean {
    return database.withTransaction {
      val debt = debtDao.getDebtById(debtId) ?: return@withTransaction false
      val paid = debtDao.getPaymentsForDebtSnapshot(debtId).sumOf { it.amount }
      val remaining = (debt.amount - paid).coerceAtLeast(0.0)
      if (remaining > 0.001) {
        val walletId =
          debt.walletId.takeIf { it > 0L }
            ?: fallbackWalletId.takeIf { it > 0L }
            ?: WalletEntity.DEFAULT_WALLET_ID
        debtDao.insertPayment(
          DebtPaymentEntity(
            debtId = debtId,
            walletId = walletId,
            amount = remaining,
            dateIso = todayIso,
            note = note,
          )
        )
      }
      debtDao.updateDebt(debt.copy(isSettled = true, snoozedUntilDateIso = null))
      true
    }
  }

  suspend fun snoozeDebtReminderTransaction(debtId: Long, snoozeUntilIso: String) {
    database.withTransaction {
      val debt = debtDao.getDebtById(debtId) ?: return@withTransaction
      debtDao.updateDebt(debt.copy(snoozedUntilDateIso = snoozeUntilIso))
    }
  }

  suspend fun markDebtReminded(debtId: Long, reminderKey: String) {
    database.withTransaction {
      val debt = debtDao.getDebtById(debtId) ?: return@withTransaction
      debtDao.updateDebt(debt.copy(lastRemindedKey = reminderKey))
    }
  }

  private suspend fun recalculateDebtSettledLocked(debtId: Long) {
    val debt = debtDao.getDebtById(debtId) ?: return
    val paid = debtDao.getPaymentsForDebtSnapshot(debtId).sumOf { it.amount }
    val settled = debt.amount > 0.0 && paid >= debt.amount - 0.001
    debtDao.updateDebt(debt.copy(isSettled = settled))
  }

  // ==================== Shop Credit Ledger (দোকান বাকি খাতা) ====================

  fun observeAllShops(): Flow<List<ShopEntity>> = shopCreditDao.observeAllShops()

  suspend fun getAllShopsSnapshot(): List<ShopEntity> = shopCreditDao.getAllShopsSnapshot()

  suspend fun getShopById(shopId: Long): ShopEntity? = shopCreditDao.getShopById(shopId)

  fun observeAllCreditPurchases(): Flow<List<CreditPurchaseEntity>> =
    shopCreditDao.observeAllCreditPurchases()

  suspend fun getAllCreditPurchasesSnapshot(): List<CreditPurchaseEntity> =
    shopCreditDao.getAllCreditPurchasesSnapshot()

  fun observeAllCreditPurchaseItems(): Flow<List<CreditPurchaseItemEntity>> =
    shopCreditDao.observeAllCreditPurchaseItems()

  suspend fun getAllCreditPurchaseItemsSnapshot(): List<CreditPurchaseItemEntity> =
    shopCreditDao.getAllCreditPurchaseItemsSnapshot()

  fun observeAllShopPayments(): Flow<List<ShopPaymentEntity>> =
    shopCreditDao.observeAllShopPayments()

  suspend fun getAllShopPaymentsSnapshot(): List<ShopPaymentEntity> =
    shopCreditDao.getAllShopPaymentsSnapshot()

  suspend fun getCreditPurchaseForExpenseSnapshot(
    expenseId: Long,
  ): Pair<CreditPurchaseEntity, List<CreditPurchaseItemEntity>>? {
    val purchase = shopCreditDao.getCreditPurchaseByExpenseId(expenseId) ?: return null
    val items = shopCreditDao.getItemsForPurchaseSnapshot(purchase.id)
    return purchase to items
  }

  suspend fun saveShop(shop: ShopEntity): Long {
    return database.withTransaction {
      val clean =
        shop.copy(
          name = shop.name.trim().ifBlank { "দোকান" },
          phone = shop.phone.trim(),
          notes = shop.notes.trim(),
          creditLimit = shop.creditLimit?.takeIf { it > 0.0 },
          dueDateIso = shop.dueDateIso?.trim()?.ifBlank { null },
        )
      if (clean.id == 0L) {
        shopCreditDao.insertShop(clean)
      } else {
        shopCreditDao.updateShop(clean)
        clean.id
      }
    }
  }

  suspend fun setShopArchived(shopId: Long, archived: Boolean) {
    shopCreditDao.setShopArchived(shopId, archived)
  }

  suspend fun deleteShopTransaction(shopId: Long): List<ReceiptPhotoAttachment> {
    return database.withTransaction {
      val shop = shopCreditDao.getShopById(shopId)
      val photos = shop?.photos ?: emptyList()
      val linkedExpenseIds =
        shopCreditDao.getCreditPurchasesForShopSnapshot(shopId).map { it.expenseId }
      shopCreditDao.deleteItemsByShopId(shopId)
      shopCreditDao.deleteCreditPurchasesByShopId(shopId)
      shopCreditDao.deleteShopPaymentsByShopId(shopId)
      linkedExpenseIds.forEach { expenseDao.deleteExpenseById(it) }
      shopCreditDao.deleteShopById(shopId)
      photos
    }
  }

  private suspend fun computeShopMaxPayableLocked(
    shopId: Long,
    excludePaymentId: Long = 0L,
  ): Double {
    val purchases = shopCreditDao.getCreditPurchasesForShopSnapshot(shopId)
    val totalPurchased =
      purchases.sumOf { cp -> expenseDao.getExpenseById(cp.expenseId)?.amount ?: 0.0 }
    val otherPaid =
      shopCreditDao.getPaymentsForShopSnapshot(shopId)
        .filter { it.id != excludePaymentId }
        .sumOf { it.amount }
    return (totalPurchased - otherPaid).coerceAtLeast(0.0)
  }

  suspend fun saveShopPaymentTransaction(payment: ShopPaymentEntity): Long {
    require(payment.amount > 0.0) { "পরিশোধের পরিমাণ শূন্যের বেশি হতে হবে" }
    val resolvedWallet = payment.walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val clean = payment.copy(walletId = resolvedWallet, note = payment.note.trim())
    return database.withTransaction {
      val maxPayable = computeShopMaxPayableLocked(clean.shopId, excludePaymentId = clean.id)
      if (clean.amount > maxPayable + 0.001) {
        throw IllegalArgumentException(
          "বাকির চেয়ে বেশি পরিশোধ করা যাবে না (সর্বোচ্চ ${BengaliFormatters.formatTaka(maxPayable)})"
        )
      }
      val savedId =
        if (clean.id == 0L) {
          shopCreditDao.insertShopPayment(clean)
        } else {
          shopCreditDao.updateShopPayment(clean)
          clean.id
        }
      val newOwed = (maxPayable - clean.amount).coerceAtLeast(0.0)
      if (newOwed <= 0.001) {
        shopCreditDao.updateShopSnooze(clean.shopId, null)
      }
      savedId
    }
  }

  suspend fun deleteShopPaymentTransaction(paymentId: Long) {
    database.withTransaction {
      shopCreditDao.deleteShopPaymentById(paymentId)
    }
  }

  suspend fun payMultipleShopsBatchTransaction(
    items: List<Triple<Long, Long, Double>>, // (shopId, walletId, amount)
    dateIso: String,
    note: String = "",
  ): Int {
    val valid = items.filter { it.third > 0.0 }
    if (valid.isEmpty()) return 0
    return database.withTransaction {
      var inserted = 0
      valid.forEach { (shopId, walletId, amount) ->
        val maxPayable = computeShopMaxPayableLocked(shopId)
        if (amount > maxPayable + 0.001) {
          val shopName = shopCreditDao.getShopById(shopId)?.name ?: "দোকান"
          throw IllegalArgumentException(
            "$shopName: বাকির চেয়ে বেশি (${BengaliFormatters.formatTaka(maxPayable)}) শোধ করা যাবে না"
          )
        }
        val resolvedWallet = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
        shopCreditDao.insertShopPayment(
          ShopPaymentEntity(
            shopId = shopId,
            walletId = resolvedWallet,
            amount = amount,
            dateIso = dateIso,
            note = note.trim(),
          )
        )
        if (maxPayable - amount <= 0.001) {
          shopCreditDao.updateShopSnooze(shopId, null)
        }
        inserted++
      }
      inserted
    }
  }

  suspend fun markShopPaidInFullOnReminder(
    shopId: Long,
    fallbackWalletId: Long = WalletEntity.DEFAULT_WALLET_ID,
    todayIso: String = BengaliFormatters.currentDateIso(),
    note: String = "বাকি পরিশোধ",
  ): Boolean {
    return database.withTransaction {
      val shop = shopCreditDao.getShopById(shopId) ?: return@withTransaction false
      val owed = computeShopMaxPayableLocked(shopId)
      if (owed > 0.001) {
        val walletId = fallbackWalletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
        shopCreditDao.insertShopPayment(
          ShopPaymentEntity(
            shopId = shopId,
            walletId = walletId,
            amount = owed,
            dateIso = todayIso,
            note = note,
          )
        )
      }
      shopCreditDao.updateShop(shop.copy(snoozedUntilDateIso = null))
      true
    }
  }

  suspend fun snoozeShopReminderTransaction(shopId: Long, snoozeUntilIso: String) {
    database.withTransaction {
      shopCreditDao.updateShopSnooze(shopId, snoozeUntilIso)
    }
  }

  suspend fun markShopReminded(shopId: Long, reminderKey: String) {
    database.withTransaction {
      shopCreditDao.updateShopLastRemindedKey(shopId, reminderKey)
    }
  }

  suspend fun exportBackupJson(
    todayIso: String,
    profile: BackupProfileData? = null,
    customCategories: List<CustomCategoryConfig> = emptyList(),
    expenseDraft: ExpenseDraft? = null,
    expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
    incomeDraft: IncomeDraft? = null,
    incomeEditDrafts: Map<Long, IncomeDraft> = emptyMap(),
    hasCompletedPeriodSetup: Boolean? = null,
    expectedSalaryDay: Int? = null,
    startWithBalanceHidden: Boolean? = null,
    lastUsedWalletId: Long? = null,
  ): String {
    ensureCategoriesSeeded()
    ensureDefaultWalletSeeded()
    return database.withTransaction {
      val expenses = expenseDao.getAllExpensesSnapshot()
      val shoppingItems = shoppingDao.getAllShoppingItemsSnapshot()
      val budgets = budgetDao.getAllBudgetsSnapshot()
      val todoItems = todoDao.getAllTodosSnapshot()
      val categories = categoryDao.getAllCategoriesSnapshot()
      val incomes = incomeDao.getAllIncomesSnapshot()
      val recurringRules = recurringRuleDao.getAllRulesSnapshot()
      val periods = periodDao.getAllPeriodsSnapshot()
      val wallets = walletDao.getAllWalletsSnapshot()
      val walletTransfers = walletTransferDao.getAllTransfersSnapshot()
      val savingsGoals = savingsGoalDao.getAllGoalsSnapshot()
      val savingsGoalTransactions = savingsGoalDao.getAllTransactionsSnapshot()
      val debts = debtDao.getAllDebtsSnapshot()
      val debtPayments = debtDao.getAllPaymentsSnapshot()
      val shops = shopCreditDao.getAllShopsSnapshot()
      val creditPurchases = shopCreditDao.getAllCreditPurchasesSnapshot()
      val creditPurchaseItems = shopCreditDao.getAllCreditPurchaseItemsSnapshot()
      val shopPayments = shopCreditDao.getAllShopPaymentsSnapshot()
      BackupJsonCodec.encode(
        exportedDateIso = todayIso,
        expenses = expenses,
        shoppingItems = shoppingItems,
        monthlyBudgets = budgets,
        todoItems = todoItems,
        profile = profile,
        customCategories = customCategories,
        categories = categories,
        expenseDraft = expenseDraft,
        expenseEditDrafts = expenseEditDrafts,
        incomes = incomes,
        recurringRules = recurringRules,
        incomeDraft = incomeDraft,
        incomeEditDrafts = incomeEditDrafts,
        periods = periods,
        hasCompletedPeriodSetup = hasCompletedPeriodSetup,
        expectedSalaryDay = expectedSalaryDay,
        startWithBalanceHidden = startWithBalanceHidden,
        wallets = wallets,
        walletTransfers = walletTransfers,
        savingsGoals = savingsGoals,
        savingsGoalTransactions = savingsGoalTransactions,
        debts = debts,
        debtPayments = debtPayments,
        lastUsedWalletId = lastUsedWalletId,
        shops = shops,
        creditPurchases = creditPurchases,
        creditPurchaseItems = creditPurchaseItems,
        shopPayments = shopPayments,
      )
    }
  }

  suspend fun getAllExpensesSnapshot(): List<ExpenseEntity> = expenseDao.getAllExpensesSnapshot()

  suspend fun getAllShoppingItemsSnapshot(): List<ShoppingItemEntity> =
    shoppingDao.getAllShoppingItemsSnapshot()

  suspend fun getAllBudgetsSnapshot(): List<MonthlyBudgetEntity> =
    budgetDao.getAllBudgetsSnapshot()

  suspend fun clearAllUserData() {
    database.withTransaction {
      expenseDao.clearAllExpenses()
      shoppingDao.clearAllShoppingItems()
      budgetDao.clearAllBudgets()
      todoDao.clearAllTodos()
      incomeDao.clearAllIncomes()
      recurringRuleDao.clearAllRules()
      periodDao.clearAllPeriods()
      walletTransferDao.deleteAllTransfers()
      savingsGoalDao.deleteAllTransactions()
      savingsGoalDao.deleteAllGoals()
      debtDao.deleteAllPayments()
      debtDao.deleteAllDebts()
      shopCreditDao.deleteAllCreditPurchaseItems()
      shopCreditDao.deleteAllCreditPurchases()
      shopCreditDao.deleteAllShopPayments()
      shopCreditDao.deleteAllShops()
      walletDao.deleteAllWallets()
      walletDao.insertWallet(WalletEntity.defaultCashWallet())
    }
  }

  suspend fun replaceAllDataFromBackup(payload: BackupPayload) {
    database.withTransaction {
      expenseDao.clearAllExpenses()
      shoppingDao.clearAllShoppingItems()
      budgetDao.clearAllBudgets()
      todoDao.clearAllTodos()
      incomeDao.clearAllIncomes()
      recurringRuleDao.clearAllRules()
      periodDao.clearAllPeriods()
      walletTransferDao.deleteAllTransfers()
      savingsGoalDao.deleteAllTransactions()
      savingsGoalDao.deleteAllGoals()
      debtDao.deleteAllPayments()
      debtDao.deleteAllDebts()
      shopCreditDao.deleteAllCreditPurchaseItems()
      shopCreditDao.deleteAllCreditPurchases()
      shopCreditDao.deleteAllShopPayments()
      shopCreditDao.deleteAllShops()
      walletDao.deleteAllWallets()

      if (payload.wallets.isNotEmpty()) {
        walletDao.insertAllWallets(payload.wallets)
      } else {
        walletDao.insertWallet(WalletEntity.defaultCashWallet())
      }

      if (payload.categories.isNotEmpty()) {
        categoryDao.clearAllCategories()
        val existingKeys = payload.categories.map { it.legacyKey }.toSet()
        val missingDefaults =
          CategoryCatalog.allDefaultEntities().filter { it.legacyKey !in existingKeys }
        val maxExpenseSort =
          payload.categories.filter { !it.isIncome }.maxOfOrNull { it.sortOrder } ?: -1
        val maxIncomeSort =
          payload.categories.filter { it.isIncome }.maxOfOrNull { it.sortOrder } ?: -1
        var expOffset = 0
        var incOffset = 0
        val merged =
          payload.categories +
            missingDefaults.map { def ->
              val nextSort =
                if (def.isIncome) maxIncomeSort + 1 + incOffset++
                else maxExpenseSort + 1 + expOffset++
              def.copy(id = 0L, sortOrder = nextSort)
            }
        categoryDao.insertAllCategories(merged)
      } else {
        categoryDao.clearAllCategories()
        categoryDao.insertAllCategories(CategoryCatalog.allDefaultEntities())
        if (payload.customCategories.isNotEmpty()) {
          var nextSort = categoryDao.getMaxSortOrder() + 1
          payload.customCategories.forEach { cfg ->
            val existing = categoryDao.getCategoryByLegacyKey(cfg.key)
            if (existing != null) {
              categoryDao.updateCategory(
                existing.copy(
                  name = cfg.nameBn.ifBlank { existing.name },
                  nameEn = cfg.nameEn.ifBlank { existing.nameEn },
                  iconKey = cfg.iconKey.ifBlank { existing.iconKey },
                  colorHex = cfg.colorHex,
                  placeLabel = cfg.placeLabel,
                  namePlaceholder = cfg.namePlaceholder,
                )
              )
            } else {
              categoryDao.insertCategory(
                CategoryEntity(
                  id = 0L,
                  name = cfg.nameBn,
                  nameEn = cfg.nameEn.ifBlank { cfg.nameBn },
                  iconKey = cfg.iconKey.ifBlank { "category" },
                  colorHex = cfg.colorHex,
                  sortOrder = nextSort++,
                  isDefault = false,
                  isHidden = false,
                  legacyKey = cfg.key,
                  namePlaceholder = cfg.namePlaceholder,
                  placeLabel = cfg.placeLabel,
                )
              )
            }
          }
        }
      }

      if (payload.expenses.isNotEmpty()) {
        expenseDao.insertAllExpenses(
          payload.expenses.map { exp ->
            if (exp.walletId > 0L) exp else exp.copy(walletId = WalletEntity.DEFAULT_WALLET_ID)
          }
        )
      }
      if (payload.shoppingItems.isNotEmpty()) {
        shoppingDao.insertAllShoppingItems(payload.shoppingItems)
      }
      if (payload.monthlyBudgets.isNotEmpty()) {
        budgetDao.insertAllBudgets(payload.monthlyBudgets)
      }
      if (payload.todoItems.isNotEmpty()) {
        todoDao.insertAllTodos(payload.todoItems)
      }
      if (payload.incomes.isNotEmpty()) {
        incomeDao.insertAllIncomes(
          payload.incomes.map { inc ->
            if (inc.walletId > 0L) inc else inc.copy(walletId = WalletEntity.DEFAULT_WALLET_ID)
          }
        )
      }
      if (payload.recurringRules.isNotEmpty()) {
        recurringRuleDao.insertAllRules(
          payload.recurringRules.map { rule ->
            if (rule.walletId > 0L) rule else rule.copy(walletId = WalletEntity.DEFAULT_WALLET_ID)
          }
        )
      }
      if (payload.walletTransfers.isNotEmpty()) {
        walletTransferDao.insertAllTransfers(payload.walletTransfers)
      }
      if (payload.savingsGoals.isNotEmpty()) {
        savingsGoalDao.insertAllGoals(payload.savingsGoals)
      }
      if (payload.savingsGoalTransactions.isNotEmpty()) {
        savingsGoalDao.insertAllTransactions(payload.savingsGoalTransactions)
      }
      if (payload.debts.isNotEmpty()) {
        debtDao.insertAllDebts(payload.debts)
      }
      if (payload.debtPayments.isNotEmpty()) {
        debtDao.insertAllPayments(payload.debtPayments)
      }
      if (payload.shops.isNotEmpty()) {
        shopCreditDao.insertShops(payload.shops)
      }
      if (payload.creditPurchases.isNotEmpty()) {
        shopCreditDao.insertCreditPurchases(payload.creditPurchases)
      }
      if (payload.creditPurchaseItems.isNotEmpty()) {
        shopCreditDao.insertCreditPurchaseItems(payload.creditPurchaseItems)
      }
      if (payload.shopPayments.isNotEmpty()) {
        shopCreditDao.insertShopPayments(payload.shopPayments)
      }
      if (payload.periods.isNotEmpty()) {
        // Guarantee at most one open period on restore
        val openOnes = payload.periods.filter { it.isOpen }.sortedByDescending { it.startDate }
        val normalized =
          if (openOnes.size <= 1) payload.periods
          else {
            val keepOpen = openOnes.first()
            payload.periods.map { p ->
              if (p.isOpen && p != keepOpen) {
                p.copy(endDate = BengaliFormatters.shiftDaysIso(keepOpen.startDate, -1))
              } else p
            }
          }
        periodDao.insertAllPeriods(normalized)
      } else if (payload.expenses.isNotEmpty() || payload.incomes.isNotEmpty() || payload.monthlyBudgets.isNotEmpty()) {
        // Legacy backup reconstruction: group past months cleanly and open current month
        val currentMonthStart = BengaliFormatters.startOfMonthIso(BengaliFormatters.currentYearMonth())
        val fallbackBudget = payload.profile?.defaultMonthlyBudget ?: 0.0
        val currentBudget =
          payload.monthlyBudgets
            .firstOrNull { it.yearMonth == BengaliFormatters.currentYearMonth() }
            ?.limitAmount ?: fallbackBudget
        val rebuilt =
          PeriodAnalyticsEngine.buildBackfillPeriodsForHistory(
            initialStartDate = currentMonthStart,
            initialBudget = currentBudget,
            existingExpenses = payload.expenses,
            existingIncomes = payload.incomes,
            legacyBudgets = payload.monthlyBudgets,
            fallbackDefaultBudget = fallbackBudget,
          )
        periodDao.insertAllPeriods(rebuilt)
      }
      backfillCategoryIdsLocked()
    }
  }

  suspend fun replaceAllDataSafely(payload: BackupPayload) {
    val snapshot =
      database.withTransaction {
        BackupPayload(
          exportedDateIso = BengaliFormatters.currentDateIso(),
          expenses = expenseDao.getAllExpensesSnapshot(),
          shoppingItems = shoppingDao.getAllShoppingItemsSnapshot(),
          monthlyBudgets = budgetDao.getAllBudgetsSnapshot(),
          todoItems = todoDao.getAllTodosSnapshot(),
          categories = categoryDao.getAllCategoriesSnapshot(),
          incomes = incomeDao.getAllIncomesSnapshot(),
          recurringRules = recurringRuleDao.getAllRulesSnapshot(),
          periods = periodDao.getAllPeriodsSnapshot(),
          wallets = walletDao.getAllWalletsSnapshot(),
          walletTransfers = walletTransferDao.getAllTransfersSnapshot(),
          savingsGoals = savingsGoalDao.getAllGoalsSnapshot(),
          savingsGoalTransactions = savingsGoalDao.getAllTransactionsSnapshot(),
          debts = debtDao.getAllDebtsSnapshot(),
          debtPayments = debtDao.getAllPaymentsSnapshot(),
          shops = shopCreditDao.getAllShopsSnapshot(),
          creditPurchases = shopCreditDao.getAllCreditPurchasesSnapshot(),
          creditPurchaseItems = shopCreditDao.getAllCreditPurchaseItemsSnapshot(),
          shopPayments = shopCreditDao.getAllShopPaymentsSnapshot(),
        )
      }
    try {
      replaceAllDataFromBackup(payload)
    } catch (t: Throwable) {
      runCatching { replaceAllDataFromBackup(snapshot) }
      throw t
    }
  }

  suspend fun importCsvBatchTransaction(
    batchId: String,
    expensesToInsert: List<ExpenseEntity>,
    incomesToInsert: List<IncomeEntity>,
    newCategories: List<CsvPendingCategoryCreate>,
    defaultFallbackBudget: Double = 0.0,
  ): CsvImportExecutionResult {
    ensureCategoriesSeeded()
    return database.withTransaction {
      var nextSort = categoryDao.getMaxSortOrder() + 1
      var createdCatCount = 0
      val createdExpCatIds = mutableMapOf<String, Pair<Long, String>>()
      val createdIncCatIds = mutableMapOf<String, Pair<Long, String>>()

      val existingCats = categoryDao.getAllCategoriesSnapshot()
      newCategories.forEach { req ->
        val trimmed = req.name.trim()
        if (trimmed.isBlank()) return@forEach
        val norm = trimmed.lowercase()
        val already =
          existingCats.firstOrNull {
            it.isIncome == req.isIncome &&
              (it.name.equals(trimmed, ignoreCase = true) ||
                it.nameEn.equals(trimmed, ignoreCase = true) ||
                it.legacyKey.equals(trimmed, ignoreCase = true))
          }
        if (already != null) {
          val resolvedKey = already.legacyKey.ifBlank { "cat_${already.id}" }
          if (req.isIncome) createdIncCatIds[norm] = already.id to resolvedKey
          else createdExpCatIds[norm] = already.id to resolvedKey
        } else {
          val key = CategoryCatalog.newCustomKey()
          val entity =
            CategoryEntity(
              id = 0L,
              name = trimmed,
              nameEn = trimmed,
              iconKey = if (req.isIncome) "money_bag" else "category",
              colorHex = if (req.isIncome) 0xFF0F5C4AL else 0xFF5C768DL,
              sortOrder = nextSort++,
              isDefault = false,
              isHidden = false,
              legacyKey = key,
              namePlaceholder = "",
              placeLabel = "",
              isIncome = req.isIncome,
            )
          val newId = categoryDao.insertCategory(entity)
          createdCatCount++
          if (req.isIncome) createdIncCatIds[norm] = newId to key
          else createdExpCatIds[norm] = newId to key
        }
      }

      val normalizedExpenses =
        expensesToInsert.map { exp ->
          val createdPair = createdExpCatIds[exp.category.trim().lowercase()]
          val (resolvedId, resolvedKey) =
            createdPair ?: resolveCategoryForEntity(exp.categoryId, exp.category)
          exp.copy(
            id = 0L,
            categoryId = resolvedId,
            category = resolvedKey,
            yearMonth =
              exp.yearMonth.ifBlank { BengaliFormatters.yearMonthFromDate(exp.dateIso) },
            importBatchId = batchId,
          )
        }
      if (normalizedExpenses.isNotEmpty()) {
        expenseDao.insertAllExpenses(normalizedExpenses)
      }

      val normalizedIncomes =
        incomesToInsert.map { inc ->
          val createdPair = createdIncCatIds[inc.category.trim().lowercase()]
          val (resolvedId, resolvedKey) =
            createdPair ?: resolveIncomeCategoryForEntity(inc.categoryId, inc.category)
          inc.copy(
            id = 0L,
            categoryId = resolvedId,
            category = resolvedKey,
            yearMonth =
              inc.yearMonth.ifBlank { BengaliFormatters.yearMonthFromDate(inc.dateIso) },
            importBatchId = batchId,
          )
        }
      if (normalizedIncomes.isNotEmpty()) {
        incomeDao.insertAllIncomes(normalizedIncomes)
      }

      // Align historical salary-cycle periods for any imported dates preceding existing periods
      val existingPeriods = periodDao.getAllPeriodsSnapshot().sortedBy { it.startDate }
      var backfilledPeriods = 0
      if (existingPeriods.isNotEmpty()) {
        val earliestStart = existingPeriods.first().startDate
        val importedDatesBeforeEarliest =
          (normalizedExpenses.map { it.dateIso } + normalizedIncomes.map { it.dateIso })
            .filter { it.isNotBlank() && it < earliestStart }
        if (importedDatesBeforeEarliest.isNotEmpty()) {
          val dayBeforeEarliest = BengaliFormatters.shiftDaysIso(earliestStart, -1)
          val olderMonths =
            importedDatesBeforeEarliest
              .map { BengaliFormatters.yearMonthFromDate(it) }
              .distinct()
              .sorted()
          val legacyBudgets = budgetDao.getAllBudgetsSnapshot()
          val fallbackBudget =
            defaultFallbackBudget.takeIf { it > 0.0 }
              ?: existingPeriods.last().budget.takeIf { it > 0.0 }
              ?: 0.0
          val nowMillis = System.currentTimeMillis()
          val toCreate =
            olderMonths.mapNotNull { ym ->
              val mStart = BengaliFormatters.startOfMonthIso(ym)
              val mEnd = BengaliFormatters.endOfMonthIso(ym)
              val boundedEnd = if (mEnd <= dayBeforeEarliest) mEnd else dayBeforeEarliest
              if (mStart <= boundedEnd) {
                val monthBudget =
                  legacyBudgets.firstOrNull { it.yearMonth == ym }?.limitAmount ?: fallbackBudget
                PeriodEntity(
                  id = 0L,
                  startDate = mStart,
                  endDate = boundedEnd,
                  budget = monthBudget,
                  carryOver = 0.0,
                  closedAt = nowMillis,
                )
              } else null
            }
          if (toCreate.isNotEmpty()) {
            periodDao.insertAllPeriods(toCreate)
            backfilledPeriods = toCreate.size
          }
        }
      }

      CsvImportExecutionResult(
        expensesInserted = normalizedExpenses.size,
        incomesInserted = normalizedIncomes.size,
        categoriesCreated = createdCatCount,
        periodsBackfilled = backfilledPeriods,
        batchId = batchId,
      )
    }
  }

  suspend fun undoCsvImportBatchTransaction(batchId: String): Int {
    if (batchId.isBlank()) return 0
    return database.withTransaction {
      val expDeleted = expenseDao.deleteExpensesByImportBatch(batchId)
      val incDeleted = incomeDao.deleteIncomesByImportBatch(batchId)
      expDeleted + incDeleted
    }
  }

  suspend fun setMonthlyBudget(yearMonth: String, limitAmount: Double) {
    budgetDao.upsertBudget(
      MonthlyBudgetEntity(
        yearMonth = yearMonth,
        limitAmount = limitAmount,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }
}
