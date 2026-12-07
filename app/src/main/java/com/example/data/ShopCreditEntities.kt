package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ShopType(
  val key: String,
  val labelBn: String,
  val labelEn: String,
  val iconKey: String,
) {
  GROCERY("grocery", "মুদি", "Grocery", "shopping_cart"),
  PHARMACY("pharmacy", "ফার্মেসি", "Pharmacy", "medical_services"),
  VEGETABLE("vegetable", "সবজি", "Vegetables", "eco"),
  OTHER("other", "অন্যান্য", "Other", "storefront");

  fun displayName(isEnglish: Boolean): String = if (isEnglish) labelEn else labelBn

  companion object {
    fun fromKey(key: String?): ShopType =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: GROCERY
  }
}

@Entity(
  tableName = "shops",
  indices =
    [
      Index(value = ["isArchived"]),
      Index(value = ["dueDateIso"]),
    ],
)
data class ShopEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val type: String = ShopType.GROCERY.key,
  val phone: String = "",
  val creditLimit: Double? = null,
  val notes: String = "",
  val dueDateIso: String? = null,
  val photosJson: String = "",
  val isArchived: Boolean = false,
  val snoozedUntilDateIso: String? = null,
  val lastRemindedKey: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val shopTypeEnum: ShopType
    get() = ShopType.fromKey(type)

  val photos: List<ReceiptPhotoAttachment>
    get() = ReceiptPhotoAttachmentCodec.decodeList(photosJson)
}

@Entity(
  tableName = "credit_purchases",
  indices =
    [
      Index(value = ["shopId"]),
      Index(value = ["expenseId"], unique = true),
      Index(value = ["dateIso"]),
    ],
)
data class CreditPurchaseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val shopId: Long,
  val expenseId: Long,
  val dateIso: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "credit_purchase_items",
  indices =
    [
      Index(value = ["purchaseId"]),
      Index(value = ["itemName"]),
    ],
)
data class CreditPurchaseItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val purchaseId: Long,
  val itemName: String,
  val quantity: Double = 1.0,
  val unitPrice: Double = 0.0,
  val lineTotal: Double = 0.0,
)

@Entity(
  tableName = "shop_payments",
  indices =
    [
      Index(value = ["shopId"]),
      Index(value = ["walletId"]),
      Index(value = ["dateIso"]),
    ],
)
data class ShopPaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val shopId: Long,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val amount: Double,
  val dateIso: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)
