package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SavingsTxType(val key: String) {
  DEPOSIT("DEPOSIT"),
  WITHDRAW("WITHDRAW");

  companion object {
    fun fromKey(key: String?): SavingsTxType =
      if (key.equals("WITHDRAW", ignoreCase = true)) WITHDRAW else DEPOSIT
  }
}

@Entity(
  tableName = "savings_goal_transactions",
  indices = [
    Index(value = ["goalId"]),
    Index(value = ["walletId"]),
    Index(value = ["dateIso"]),
  ],
)
data class SavingsGoalTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val goalId: Long,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val type: String = SavingsTxType.DEPOSIT.key,
  val amount: Double,
  val dateIso: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
) {
  val txType: SavingsTxType
    get() = SavingsTxType.fromKey(type)
}
