package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodDao {
  @Query("SELECT * FROM periods ORDER BY startDate DESC, id DESC")
  fun observeAllPeriods(): Flow<List<PeriodEntity>>

  @Query("SELECT * FROM periods WHERE endDate IS NULL ORDER BY id DESC LIMIT 1")
  fun observeOpenPeriod(): Flow<PeriodEntity?>

  @Query("SELECT * FROM periods ORDER BY startDate DESC, id DESC")
  suspend fun getAllPeriodsSnapshot(): List<PeriodEntity>

  @Query("SELECT * FROM periods WHERE endDate IS NULL ORDER BY id DESC LIMIT 1")
  suspend fun getOpenPeriodSnapshot(): PeriodEntity?

  @Query("SELECT * FROM periods WHERE id = :id LIMIT 1")
  suspend fun getPeriodById(id: Long): PeriodEntity?

  @Query("SELECT * FROM periods WHERE endDate IS NOT NULL ORDER BY endDate DESC, id DESC LIMIT 1")
  suspend fun getMostRecentClosedPeriod(): PeriodEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPeriod(period: PeriodEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllPeriods(periods: List<PeriodEntity>)

  @Update suspend fun updatePeriod(period: PeriodEntity)

  @Query("DELETE FROM periods WHERE id = :id")
  suspend fun deletePeriodById(id: Long)

  @Query("DELETE FROM periods")
  suspend fun clearAllPeriods()
}
