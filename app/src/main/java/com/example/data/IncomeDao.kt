package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IncomeDao {
  @Query("SELECT * FROM income ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllIncomes(): Flow<List<IncomeEntity>>

  @Query("SELECT * FROM income WHERE yearMonth = :yearMonth ORDER BY dateIso DESC, createdAt DESC")
  fun observeIncomesByMonth(yearMonth: String): Flow<List<IncomeEntity>>

  @Query("SELECT * FROM income ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllIncomesSnapshot(): List<IncomeEntity>

  @Query("SELECT * FROM income WHERE id = :id LIMIT 1")
  suspend fun getIncomeById(id: Long): IncomeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertIncome(income: IncomeEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllIncomes(incomes: List<IncomeEntity>)

  @Update suspend fun updateIncome(income: IncomeEntity)

  @Delete suspend fun deleteIncome(income: IncomeEntity)

  @Query("DELETE FROM income WHERE id = :id")
  suspend fun deleteIncomeById(id: Long)

  @Query(
    "UPDATE income SET categoryId = :newCategoryId, category = :newKey WHERE categoryId = :oldCategoryId OR (:oldKey != '' AND category = :oldKey)"
  )
  suspend fun reassignCategoryById(
    oldCategoryId: Long,
    oldKey: String,
    newCategoryId: Long,
    newKey: String,
  )

  @Query(
    "SELECT COUNT(*) FROM income WHERE categoryId = :categoryId OR (:legacyKey != '' AND category = :legacyKey)"
  )
  suspend fun countIncomesForCategory(categoryId: Long, legacyKey: String): Int

  @Query(
    """
    SELECT * FROM income
    WHERE dateIso >= :startDate AND (:endDate IS NULL OR dateIso <= :endDate)
    ORDER BY dateIso DESC, createdAt DESC
    """
  )
  fun observeIncomesInDateRange(startDate: String, endDate: String?): Flow<List<IncomeEntity>>

  @Query(
    """
    SELECT * FROM income
    WHERE dateIso >= :startDate AND (:endDate IS NULL OR dateIso <= :endDate)
    ORDER BY dateIso DESC, createdAt DESC
    """
  )
  suspend fun getIncomesInDateRangeSnapshot(
    startDate: String,
    endDate: String?,
  ): List<IncomeEntity>

  @Query(
    """
    SELECT COUNT(*) FROM income
    WHERE dateIso >= :startDate AND (:endDate IS NULL OR dateIso <= :endDate)
    """
  )
  suspend fun countIncomesInDateRange(startDate: String, endDate: String?): Int

  @Query(
    """
    SELECT * FROM income
    WHERE (:startDate IS NULL OR dateIso >= :startDate)
      AND (:endDate IS NULL OR dateIso <= :endDate)
      AND (:minAmount IS NULL OR amount >= :minAmount)
      AND (:maxAmount IS NULL OR amount <= :maxAmount)
    ORDER BY dateIso DESC, createdAt DESC
    """
  )
  suspend fun queryIncomesForSearch(
    startDate: String?,
    endDate: String?,
    minAmount: Double?,
    maxAmount: Double?,
  ): List<IncomeEntity>

  @Query("DELETE FROM income WHERE importBatchId = :batchId")
  suspend fun deleteIncomesByImportBatch(batchId: String): Int

  @Query("DELETE FROM income")
  suspend fun clearAllIncomes()
}
