package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {
  @Query("SELECT * FROM shopping_items ORDER BY isBought ASC, createdAt DESC")
  fun observeAllShoppingItems(): Flow<List<ShoppingItemEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShoppingItem(item: ShoppingItemEntity): Long

  @Update suspend fun updateShoppingItem(item: ShoppingItemEntity)

  @Delete suspend fun deleteShoppingItem(item: ShoppingItemEntity)

  @Query("DELETE FROM shopping_items WHERE isBought = 1")
  suspend fun deleteBoughtItems()

  @Query("SELECT * FROM shopping_items ORDER BY isBought ASC, createdAt DESC")
  suspend fun getAllShoppingItemsSnapshot(): List<ShoppingItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllShoppingItems(items: List<ShoppingItemEntity>)

  @Query("UPDATE shopping_items SET category = :newKey WHERE category = :oldKey")
  suspend fun reassignCategory(oldKey: String, newKey: String)

  @Query(
    "UPDATE shopping_items SET categoryId = :newCategoryId, category = :newKey WHERE categoryId = :oldCategoryId OR (:oldKey != '' AND category = :oldKey)"
  )
  suspend fun reassignCategoryById(
    oldCategoryId: Long,
    oldKey: String,
    newCategoryId: Long,
    newKey: String,
  )

  @Query("DELETE FROM shopping_items")
  suspend fun clearAllShoppingItems()
}
