package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {
  @Query("SELECT * FROM savings_goals ORDER BY isArchived ASC, isCompleted ASC, createdAt DESC")
  fun observeAllGoals(): Flow<List<SavingsGoalEntity>>

  @Query("SELECT * FROM savings_goals ORDER BY isArchived ASC, isCompleted ASC, createdAt DESC")
  suspend fun getAllGoalsSnapshot(): List<SavingsGoalEntity>

  @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
  suspend fun getGoalById(id: Long): SavingsGoalEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGoal(goal: SavingsGoalEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllGoals(goals: List<SavingsGoalEntity>)

  @Update
  suspend fun updateGoal(goal: SavingsGoalEntity)

  @Query("DELETE FROM savings_goals WHERE id = :goalId")
  suspend fun deleteGoalById(goalId: Long)

  @Query("DELETE FROM savings_goals")
  suspend fun deleteAllGoals()

  @Query("SELECT * FROM savings_goal_transactions ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllTransactions(): Flow<List<SavingsGoalTransactionEntity>>

  @Query("SELECT * FROM savings_goal_transactions ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllTransactionsSnapshot(): List<SavingsGoalTransactionEntity>

  @Query("SELECT * FROM savings_goal_transactions WHERE goalId = :goalId ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getTransactionsForGoalSnapshot(goalId: Long): List<SavingsGoalTransactionEntity>

  @Query("SELECT * FROM savings_goal_transactions WHERE id = :id LIMIT 1")
  suspend fun getTransactionById(id: Long): SavingsGoalTransactionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(tx: SavingsGoalTransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllTransactions(txs: List<SavingsGoalTransactionEntity>)

  @Update
  suspend fun updateTransaction(tx: SavingsGoalTransactionEntity)

  @Query("DELETE FROM savings_goal_transactions WHERE id = :txId")
  suspend fun deleteTransactionById(txId: Long)

  @Query("DELETE FROM savings_goal_transactions WHERE goalId = :goalId")
  suspend fun deleteTransactionsForGoal(goalId: Long)

  @Query("DELETE FROM savings_goal_transactions")
  suspend fun deleteAllTransactions()
}
