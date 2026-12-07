package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "debt_payments",
  indices = [
    Index(value = ["debtId"]),
    Index(value = ["walletId"]),
    Index(value = ["dateIso"]),
  ],
)
data class DebtPaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val debtId: Long,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val amount: Double,
  val dateIso: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)
