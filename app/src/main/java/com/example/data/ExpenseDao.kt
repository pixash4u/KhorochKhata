package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
  @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllExpenses(): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE yearMonth = :yearMonth ORDER BY dateIso DESC, createdAt DESC")
  fun observeExpensesByMonth(yearMonth: String): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE dateIso = :dateIso ORDER BY createdAt DESC")
  fun observeExpensesByDate(dateIso: String): Flow<List<ExpenseEntity>>

  @Query(
    "SELECT DISTINCT place FROM expenses WHERE TRIM(place) != '' ORDER BY createdAt DESC LIMIT 12"
  )
  fun observeRecentPlaces(): Flow<List<String>>

  @Query(
    "SELECT DISTINCT itemName FROM expenses WHERE TRIM(itemName) != '' ORDER BY createdAt DESC LIMIT 40"
  )
  fun observeRecentItemNames(): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExpense(expense: ExpenseEntity): Long

  @Update suspend fun updateExpense(expense: ExpenseEntity)

  @Delete suspend fun deleteExpense(expense: ExpenseEntity)

  @Query("DELETE FROM expenses WHERE id = :id")
  suspend fun deleteExpenseById(id: Long)

  @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllExpensesSnapshot(): List<ExpenseEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllExpenses(expenses: List<ExpenseEntity>)

  @Query("UPDATE expenses SET category = :newKey WHERE category = :oldKey")
  suspend fun reassignCategory(oldKey: String, newKey: String)

  @Query(
    "UPDATE expenses SET categoryId = :newCategoryId, category = :newKey WHERE categoryId = :oldCategoryId OR (:oldKey != '' AND category = :oldKey)"
  )
  suspend fun reassignCategoryById(
    oldCategoryId: Long,
    oldKey: String,
    newCategoryId: Long,
    newKey: String,
  )

  @Query(
    "SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId OR (:legacyKey != '' AND category = :legacyKey)"
  )
  suspend fun countExpensesForCategory(categoryId: Long, legacyKey: String): Int

  @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
  suspend fun getExpenseById(id: Long): ExpenseEntity?

  @Query(
    "SELECT EXISTS(SELECT 1 FROM expenses WHERE recurringRuleId = :ruleId AND recurringDueDateIso = :dueDateIso)"
  )
  suspend fun existsForRecurringDue(ruleId: Long, dueDateIso: String): Boolean

  @Query("DELETE FROM expenses WHERE recurringRuleId = :ruleId AND isAutoCreated = 1")
  suspend fun deleteAutoCreatedByRuleId(ruleId: Long)

  @Query("DELETE FROM expenses")
  suspend fun clearAllExpenses()
}
