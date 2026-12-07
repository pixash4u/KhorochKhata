package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DebtType(val key: String) {
  LENT("LENT"),
  BORROWED("BORROWED");

  companion object {
    fun fromKey(key: String?): DebtType =
      if (key.equals("BORROWED", ignoreCase = true)) BORROWED else LENT
  }
}

@Entity(
  tableName = "debts",
  indices = [
    Index(value = ["type"]),
    Index(value = ["personName"]),
    Index(value = ["walletId"]),
    Index(value = ["dueDateIso"]),
    Index(value = ["isSettled"]),
  ],
)
data class DebtEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val type: String = DebtType.LENT.key,
  val personName: String,
  val amount: Double,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val dateIso: String,
  val dueDateIso: String? = null,
  val note: String = "",
  val photosJson: String = "",
  val isSettled: Boolean = false,
  val snoozedUntilDateIso: String? = null,
  val lastRemindedKey: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val debtType: DebtType
    get() = DebtType.fromKey(type)

  val photos: List<ReceiptPhotoAttachment>
    get() = ReceiptPhotoAttachmentCodec.decodeList(photosJson)
}
