package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringRuleDao {
  @Query("SELECT * FROM recurring_rules ORDER BY isPaused ASC, createdAt DESC")
  fun observeAllRules(): Flow<List<RecurringRuleEntity>>

  @Query("SELECT * FROM recurring_rules ORDER BY createdAt DESC")
  suspend fun getAllRulesSnapshot(): List<RecurringRuleEntity>

  @Query("SELECT * FROM recurring_rules WHERE id = :id LIMIT 1")
  suspend fun getRuleById(id: Long): RecurringRuleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRule(rule: RecurringRuleEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllRules(rules: List<RecurringRuleEntity>)

  @Update suspend fun updateRule(rule: RecurringRuleEntity)

  @Delete suspend fun deleteRule(rule: RecurringRuleEntity)

  @Query("DELETE FROM recurring_rules WHERE id = :id")
  suspend fun deleteRuleById(id: Long)

  @Query("UPDATE recurring_rules SET isPaused = :isPaused WHERE id = :id")
  suspend fun setRulePaused(id: Long, isPaused: Boolean)

  @Query(
    "UPDATE recurring_rules SET categoryId = :newCategoryId, category = :newKey WHERE categoryId = :oldCategoryId OR (:oldKey != '' AND category = :oldKey)"
  )
  suspend fun reassignCategoryById(
    oldCategoryId: Long,
    oldKey: String,
    newCategoryId: Long,
    newKey: String,
  )

  @Query("DELETE FROM recurring_rules")
  suspend fun clearAllRules()
}
