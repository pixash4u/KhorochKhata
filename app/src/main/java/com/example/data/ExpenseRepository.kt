package com.example.data

import androidx.room.withTransaction
import com.example.util.BengaliFormatters
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val database: AppDatabase) {
  private val expenseDao = database.expenseDao()
  private val shoppingDao = database.shoppingDao()
  private val budgetDao = database.budgetDao()
  private val todoDao = database.todoDao()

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

  suspend fun saveExpense(expense: ExpenseEntity): Long {
    return if (expense.id == 0L) {
      expenseDao.insertExpense(expense)
    } else {
      expenseDao.updateExpense(expense)
      expense.id
    }
  }

  suspend fun deleteExpense(expense: ExpenseEntity) {
    expenseDao.deleteExpense(expense)
  }

  suspend fun saveShoppingItem(item: ShoppingItemEntity) {
    if (item.id == 0L) {
      shoppingDao.insertShoppingItem(item)
    } else {
      shoppingDao.updateShoppingItem(item)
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
        val expense =
          ExpenseEntity(
            amount = item.estimatedPrice,
            itemName = item.name,
            category = item.category,
            place = item.place.ifBlank { "বাজার" },
            note = "",
            dateIso = todayIso,
            yearMonth = BengaliFormatters.yearMonthFromDate(todayIso),
            isNeeded = true,
            createdAt = System.currentTimeMillis(),
          )
        val newExpenseId = expenseDao.insertExpense(expense)
        shoppingDao.updateShoppingItem(
          item.copy(isBought = true, linkedExpenseId = newExpenseId)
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

  fun observeAllTodoItems(): Flow<List<TodoItemEntity>> =
    todoDao.observeAllTodos()

  suspend fun getAllTodoItemsSnapshot(): List<TodoItemEntity> =
    todoDao.getAllTodosSnapshot()

  suspend fun getTodoItemById(id: Long): TodoItemEntity? =
    todoDao.getTodoById(id)

  suspend fun saveTodoItem(item: TodoItemEntity): Long {
    return if (item.id == 0L) {
      todoDao.insertTodo(item)
    } else {
      todoDao.updateTodo(item)
      item.id
    }
  }

  suspend fun restoreTodoItem(item: TodoItemEntity): Long =
    todoDao.insertTodo(item)

  suspend fun deleteTodoItem(item: TodoItemEntity) {
    todoDao.deleteTodo(item)
  }

  suspend fun deleteTodoItemById(id: Long) {
    todoDao.deleteTodoById(id)
  }

  // ==================== Categories, Backup & Purge ====================

  suspend fun reassignDeletedCategoryToOther(deletedKey: String) {
    database.withTransaction {
      expenseDao.reassignCategory(deletedKey, ExpenseCategory.OTHER.name)
      shoppingDao.reassignCategory(deletedKey, ExpenseCategory.OTHER.name)
    }
  }

  suspend fun exportBackupJson(
    todayIso: String,
    profile: BackupProfileData? = null,
    customCategories: List<CustomCategoryConfig> = emptyList(),
    expenseDraft: ExpenseDraft? = null,
    expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
  ): String {
    return database.withTransaction {
      val expenses = expenseDao.getAllExpensesSnapshot()
      val shoppingItems = shoppingDao.getAllShoppingItemsSnapshot()
      val budgets = budgetDao.getAllBudgetsSnapshot()
      val todoItems = todoDao.getAllTodosSnapshot()
      BackupJsonCodec.encode(
        exportedDateIso = todayIso,
        expenses = expenses,
        shoppingItems = shoppingItems,
        monthlyBudgets = budgets,
        todoItems = todoItems,
        profile = profile,
        customCategories = customCategories,
        expenseDraft = expenseDraft,
        expenseEditDrafts = expenseEditDrafts,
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
    }
  }

  suspend fun replaceAllDataFromBackup(payload: BackupPayload) {
    database.withTransaction {
      expenseDao.clearAllExpenses()
      shoppingDao.clearAllShoppingItems()
      budgetDao.clearAllBudgets()
      todoDao.clearAllTodos()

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
