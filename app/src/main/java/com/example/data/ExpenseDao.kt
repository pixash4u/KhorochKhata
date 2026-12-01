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

  @Query("DELETE FROM expenses")
  suspend fun clearAllExpenses()
}
