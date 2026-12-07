package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "income",
  indices =
    [
      Index(value = ["yearMonth"]),
      Index(value = ["dateIso"]),
      Index(value = ["categoryId"]),
      Index(value = ["importBatchId"]),
      Index(value = ["walletId"]),
    ],
)
data class IncomeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amount: Double,
  val sourceName: String = "",
  val category: String,
  val categoryId: Long = 0L,
  val note: String = "",
  val dateIso: String,
  val yearMonth: String,
  val createdAt: Long = System.currentTimeMillis(),
  val importBatchId: String? = null,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
) {
  val categoryEnum: IncomeCategory
    get() = IncomeCategory.fromKey(category)
}
