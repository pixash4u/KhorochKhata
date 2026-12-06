package com.example.data

import androidx.room.withTransaction
import com.example.util.BengaliFormatters
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val database: AppDatabase) {
  private val expenseDao = database.expenseDao()
  private val shoppingDao = database.shoppingDao()
  private val budgetDao = database.budgetDao()
  private val todoDao = database.todoDao()
  private val categoryDao = database.categoryDao()
  private val incomeDao = database.incomeDao()
  private val recurringRuleDao = database.recurringRuleDao()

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
    val normalized = expense.copy(categoryId = resolvedId, category = resolvedKey)
    return if (normalized.id == 0L) {
      expenseDao.insertExpense(normalized)
    } else {
      expenseDao.updateExpense(normalized)
      normalized.id
    }
  }

  suspend fun deleteExpense(expense: ExpenseEntity) {
    expenseDao.deleteExpense(expense)
  }

  suspend fun deleteExpenseById(id: Long) {
    expenseDao.deleteExpenseById(id)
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
    val normalized = income.copy(categoryId = resolvedId, category = resolvedKey)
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

  // ==================== Recurring Rules ====================

  fun observeAllRecurringRules(): Flow<List<RecurringRuleEntity>> =
    recurringRuleDao.observeAllRules()

  suspend fun getAllRecurringRulesSnapshot(): List<RecurringRuleEntity> =
    recurringRuleDao.getAllRulesSnapshot()

  suspend fun getRecurringRuleById(id: Long): RecurringRuleEntity? =
    recurringRuleDao.getRuleById(id)

  suspend fun saveRecurringRule(rule: RecurringRuleEntity): Long {
    val (resolvedId, resolvedKey) = resolveCategoryForEntity(rule.categoryId, rule.category)
    val normalized = rule.copy(categoryId = resolvedId, category = resolvedKey)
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

  suspend fun exportBackupJson(
    todayIso: String,
    profile: BackupProfileData? = null,
    customCategories: List<CustomCategoryConfig> = emptyList(),
    expenseDraft: ExpenseDraft? = null,
    expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
    incomeDraft: IncomeDraft? = null,
    incomeEditDrafts: Map<Long, IncomeDraft> = emptyMap(),
  ): String {
    ensureCategoriesSeeded()
    return database.withTransaction {
      val expenses = expenseDao.getAllExpensesSnapshot()
      val shoppingItems = shoppingDao.getAllShoppingItemsSnapshot()
      val budgets = budgetDao.getAllBudgetsSnapshot()
      val todoItems = todoDao.getAllTodosSnapshot()
      val categories = categoryDao.getAllCategoriesSnapshot()
      val incomes = incomeDao.getAllIncomesSnapshot()
      val recurringRules = recurringRuleDao.getAllRulesSnapshot()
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
        expenseDao.insertAllExpenses(payload.expenses)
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
        incomeDao.insertAllIncomes(payload.incomes)
      }
      if (payload.recurringRules.isNotEmpty()) {
        recurringRuleDao.insertAllRules(payload.recurringRules)
      }
      backfillCategoryIdsLocked()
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
