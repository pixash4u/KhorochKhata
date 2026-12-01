package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "expenses",
  indices =
    [
      Index(value = ["yearMonth"]),
      Index(value = ["dateIso"]),
      Index(value = ["category"]),
      Index(value = ["itemName"]),
    ],
)
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amount: Double,
  val itemName: String = "",
  val category: String,
  val place: String,
  val note: String,
  val dateIso: String,
  val yearMonth: String,
  val isNeeded: Boolean,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val categoryEnum: ExpenseCategory
    get() = ExpenseCategory.fromKey(category)
}
