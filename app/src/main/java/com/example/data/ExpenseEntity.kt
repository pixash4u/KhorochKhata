package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

data class ReceiptPhotoAttachment(
  val photoPath: String,
  val thumbPath: String,
  val fileName: String,
)

object ReceiptPhotoAttachmentCodec {
  fun encodeList(items: List<ReceiptPhotoAttachment>): String {
    if (items.isEmpty()) return ""
    val arr = JSONArray()
    items.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("photoPath", item.photoPath)
          put("thumbPath", item.thumbPath)
          put("fileName", item.fileName)
        }
      )
    }
    return arr.toString()
  }

  fun decodeList(raw: String?): List<ReceiptPhotoAttachment> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val photoPath = obj.optString("photoPath", "").trim()
            val fileName = obj.optString("fileName", "").trim()
            val thumbPath = obj.optString("thumbPath", "").trim().ifBlank { photoPath }
            if (photoPath.isNotBlank() || fileName.isNotBlank()) {
              add(
                ReceiptPhotoAttachment(
                  photoPath = photoPath,
                  thumbPath = thumbPath,
                  fileName = fileName.ifBlank { java.io.File(photoPath).name },
                )
              )
            }
          }
        }
      }
      .getOrDefault(emptyList())
  }
}

@Entity(
  tableName = "expenses",
  indices =
    [
      Index(value = ["yearMonth"]),
      Index(value = ["dateIso"]),
      Index(value = ["category"]),
      Index(value = ["categoryId"]),
      Index(value = ["itemName"]),
      Index(value = ["recurringRuleId"]),
      Index(value = ["importBatchId"]),
      Index(value = ["walletId"]),
      Index(value = ["isCreditPurchase"]),
    ],
)
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amount: Double,
  val itemName: String = "",
  val category: String,
  val categoryId: Long = 0L,
  val place: String,
  val note: String,
  val dateIso: String,
  val yearMonth: String,
  val isNeeded: Boolean,
  val createdAt: Long = System.currentTimeMillis(),
  val isAutoCreated: Boolean = false,
  val recurringRuleId: Long? = null,
  val recurringDueDateIso: String? = null,
  val receiptPhotosJson: String = "",
  val importBatchId: String? = null,
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val isCreditPurchase: Boolean = false,
) {
  val categoryEnum: ExpenseCategory
    get() = ExpenseCategory.fromKey(category)

  val receiptPhotos: List<ReceiptPhotoAttachment>
    get() = ReceiptPhotoAttachmentCodec.decodeList(receiptPhotosJson)
}

