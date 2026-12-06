package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val estimatedPrice: Double,
  val category: String = ExpenseCategory.GROCERIES.name,
  val categoryId: Long = 0L,
  val place: String = "",
  val isBought: Boolean = false,
  val linkedExpenseId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val categoryEnum: ExpenseCategory
    get() = ExpenseCategory.fromKey(category)
}
