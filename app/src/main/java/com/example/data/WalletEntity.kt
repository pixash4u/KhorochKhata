package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class WalletType(
  val key: String,
  val bnLabel: String,
  val enLabel: String,
  val defaultIconKey: String,
) {
  CASH("CASH", "নগদ", "Cash", "payments"),
  MOBILE_BANKING("MOBILE_BANKING", "মোবাইল ব্যাংকিং", "Mobile Banking", "smartphone"),
  BANK("BANK", "ব্যাংক", "Bank", "bank"),
  OTHER("OTHER", "অন্যান্য", "Other", "wallet");

  fun label(isEnglish: Boolean): String = if (isEnglish) enLabel else bnLabel

  companion object {
    fun fromKey(key: String?): WalletType =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: CASH
  }
}

@Entity(
  tableName = "wallets",
  indices = [Index(value = ["sortOrder"]), Index(value = ["isArchived"])],
)
data class WalletEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val iconKey: String = "wallet",
  val colorHex: Long = 0xFF0F5C4AL,
  val type: String = WalletType.CASH.key,
  val openingBalance: Double = 0.0,
  val sortOrder: Int = 0,
  val isArchived: Boolean = false,
  val isDefault: Boolean = false,
  val lowBalanceAlertEnabled: Boolean = false,
  val lowBalanceThreshold: Double? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val walletType: WalletType
    get() = WalletType.fromKey(type)

  companion object {
    const val DEFAULT_WALLET_ID = 1L

    fun defaultCashWallet(): WalletEntity =
      WalletEntity(
        id = DEFAULT_WALLET_ID,
        name = "নগদ",
        iconKey = "payments",
        colorHex = 0xFF0F5C4AL,
        type = WalletType.CASH.key,
        openingBalance = 0.0,
        sortOrder = 0,
        isArchived = false,
        isDefault = true,
        lowBalanceAlertEnabled = false,
        lowBalanceThreshold = null,
      )
  }
}
