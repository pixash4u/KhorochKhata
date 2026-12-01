package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
  @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth LIMIT 1")
  fun observeBudgetForMonth(yearMonth: String): Flow<MonthlyBudgetEntity?>

  @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth DESC")
  fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBudget(budget: MonthlyBudgetEntity)

  @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth DESC")
  suspend fun getAllBudgetsSnapshot(): List<MonthlyBudgetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllBudgets(budgets: List<MonthlyBudgetEntity>)

  @Query("DELETE FROM monthly_budgets")
  suspend fun clearAllBudgets()
}
