package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "wallet_transfers",
  indices = [
    Index(value = ["fromWalletId"]),
    Index(value = ["toWalletId"]),
    Index(value = ["dateIso"]),
  ],
)
data class WalletTransferEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val fromWalletId: Long,
  val toWalletId: Long,
  val amount: Double,
  val fee: Double = 0.0,
  val feeExpenseId: Long? = null,
  val dateIso: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)
