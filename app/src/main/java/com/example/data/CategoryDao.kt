package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  fun observeAllCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllCategoriesSnapshot(): List<CategoryEntity>

  @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
  suspend fun getCategoryById(id: Long): CategoryEntity?

  @Query("SELECT * FROM categories WHERE legacyKey = :legacyKey LIMIT 1")
  suspend fun getCategoryByLegacyKey(legacyKey: String): CategoryEntity?

  @Query(
    "SELECT * FROM categories WHERE LOWER(name) = LOWER(:name) OR LOWER(nameEn) = LOWER(:name) LIMIT 1"
  )
  suspend fun getCategoryByName(name: String): CategoryEntity?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories")
  suspend fun getMaxSortOrder(): Int

  @Query("SELECT COUNT(*) FROM categories")
  suspend fun getCategoryCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategory(category: CategoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllCategories(categories: List<CategoryEntity>)

  @Update suspend fun updateCategory(category: CategoryEntity)

  @Query("UPDATE categories SET isHidden = :isHidden WHERE id = :id")
  suspend fun setCategoryHidden(id: Long, isHidden: Boolean)

  @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
  suspend fun updateSortOrder(id: Long, sortOrder: Int)

  @Query("UPDATE categories SET monthlyBudget = :monthlyBudget WHERE id = :id")
  suspend fun updateCategoryBudget(id: Long, monthlyBudget: Double?)

  @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
  suspend fun deleteCustomCategoryById(id: Long)

  @Query("DELETE FROM categories")
  suspend fun clearAllCategories()
}
