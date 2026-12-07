package com.example.data

import com.example.util.BengaliFormatters
import org.json.JSONArray
import org.json.JSONObject

enum class DraftDateMode(val key: String) {
  TODAY("today"),
  YESTERDAY("yesterday"),
  CUSTOM("custom");

  companion object {
    fun fromKey(key: String?): DraftDateMode =
      entries.firstOrNull { it.key == key } ?: TODAY
  }
}

data class CreditPurchaseItemDraft(
  val itemName: String = "",
  val quantityText: String = "1",
  val unitPriceText: String = "",
) {
  fun parsedQuantity(): Double? =
    BengaliFormatters.parseAmountInput(quantityText)?.takeIf { it > 0.0 }

  fun parsedUnitPrice(): Double? =
    BengaliFormatters.parseAmountInput(unitPriceText)?.takeIf { it >= 0.0 }

  fun computedLineTotal(): Double? {
    val q = parsedQuantity() ?: return null
    val p = parsedUnitPrice() ?: return null
    return (q * p).takeIf { it > 0.0 }
  }

  fun hasAnyText(): Boolean =
    itemName.isNotBlank() || unitPriceText.isNotBlank() || (quantityText.isNotBlank() && quantityText != "1")
}

data class ExpenseDraft(
  val amountText: String = "",
  val categoryKey: String? = null,
  val categoryId: Long? = null,
  val itemName: String = "",
  val place: String = "",
  val note: String = "",
  val isNeeded: Boolean = true,
  val dateMode: DraftDateMode = DraftDateMode.TODAY,
  val dateIso: String = "",
  val receiptPhotos: List<ReceiptPhotoAttachment> = emptyList(),
  val walletId: Long? = null,
  val isCreditPurchase: Boolean = false,
  val creditShopId: Long? = null,
  val creditItems: List<CreditPurchaseItemDraft> = emptyList(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun hasAnyUserData(): Boolean =
    amountText.isNotBlank() ||
      !categoryKey.isNullOrBlank() ||
      (categoryId != null && categoryId > 0L) ||
      itemName.isNotBlank() ||
      place.isNotBlank() ||
      note.isNotBlank() ||
      !isNeeded ||
      dateMode != DraftDateMode.TODAY ||
      receiptPhotos.isNotEmpty() ||
      (walletId != null && walletId > 0L) ||
      isCreditPurchase ||
      (creditShopId != null && creditShopId > 0L) ||
      creditItems.any { it.hasAnyText() }

  fun populatedFieldCount(): Int =
    listOf(
      amountText.isNotBlank(),
      !categoryKey.isNullOrBlank() || (categoryId != null && categoryId > 0L),
      itemName.isNotBlank(),
      place.isNotBlank(),
      note.isNotBlank(),
      !isNeeded,
      dateMode != DraftDateMode.TODAY,
      receiptPhotos.isNotEmpty(),
      isCreditPurchase,
      creditItems.any { it.hasAnyText() },
    ).count { it }

  fun resolvedDateIso(todayIso: String = BengaliFormatters.currentDateIso()): String {
    return when (dateMode) {
      DraftDateMode.TODAY -> todayIso
      DraftDateMode.YESTERDAY,
      DraftDateMode.CUSTOM -> dateIso.takeIf { it.length == 10 } ?: todayIso
    }
  }

  fun matchesExpense(expense: ExpenseEntity): Boolean {
    val expAmountText =
      if (expense.amount % 1.0 == 0.0) expense.amount.toLong().toString()
      else expense.amount.toString()
    val resolvedDate = resolvedDateIso()
    val sameCat =
      (categoryId != null && categoryId > 0L && expense.categoryId == categoryId) ||
        categoryKey == expense.category
    val sameWallet = walletId == null || walletId == expense.walletId
    return amountText == expAmountText &&
      sameCat &&
      sameWallet &&
      isCreditPurchase == expense.isCreditPurchase &&
      itemName == expense.itemName &&
      place == expense.place &&
      note == expense.note &&
      isNeeded == expense.isNeeded &&
      resolvedDate == expense.dateIso &&
      ReceiptPhotoAttachmentCodec.encodeList(receiptPhotos) == expense.receiptPhotosJson
  }
}

object ExpenseDraftCodec {
  fun toJsonObject(draft: ExpenseDraft): JSONObject =
    JSONObject().apply {
      put("amountText", draft.amountText)
      put("categoryKey", draft.categoryKey ?: JSONObject.NULL)
      put("categoryId", draft.categoryId ?: JSONObject.NULL)
      put("itemName", draft.itemName)
      put("place", draft.place)
      put("note", draft.note)
      put("isNeeded", draft.isNeeded)
      put("dateMode", draft.dateMode.key)
      put("dateIso", draft.dateIso)
      if (draft.receiptPhotos.isNotEmpty()) {
        put("receiptPhotosJson", ReceiptPhotoAttachmentCodec.encodeList(draft.receiptPhotos))
      }
      if (draft.walletId != null && draft.walletId > 0L) {
        put("walletId", draft.walletId)
      }
      if (draft.isCreditPurchase) {
        put("isCreditPurchase", true)
      }
      if (draft.creditShopId != null && draft.creditShopId > 0L) {
        put("creditShopId", draft.creditShopId)
      }
      if (draft.creditItems.isNotEmpty()) {
        val arr = JSONArray()
        draft.creditItems.forEach { line ->
          arr.put(
            JSONObject().apply {
              put("itemName", line.itemName)
              put("quantityText", line.quantityText)
              put("unitPriceText", line.unitPriceText)
            }
          )
        }
        put("creditItems", arr)
      }
      put("updatedAt", draft.updatedAt)
    }

  fun fromJsonObject(obj: JSONObject): ExpenseDraft {
    val rawCat =
      if (obj.isNull("categoryKey")) null
      else obj.optString("categoryKey", "").ifBlank { null }
    val rawCatId =
      if (obj.isNull("categoryId")) null
      else obj.optLong("categoryId", 0L).takeIf { it > 0L }
    val photos =
      ReceiptPhotoAttachmentCodec.decodeList(obj.optString("receiptPhotosJson", ""))
    val rawWalletId =
      if (obj.isNull("walletId")) null
      else obj.optLong("walletId", 0L).takeIf { it > 0L }
    val rawCreditShopId =
      if (obj.isNull("creditShopId")) null
      else obj.optLong("creditShopId", 0L).takeIf { it > 0L }
    val creditItemsArr = obj.optJSONArray("creditItems")
    val creditItems =
      if (creditItemsArr != null) {
        buildList {
          for (i in 0 until creditItemsArr.length()) {
            val itemObj = creditItemsArr.optJSONObject(i) ?: continue
            add(
              CreditPurchaseItemDraft(
                itemName = itemObj.optString("itemName", ""),
                quantityText = itemObj.optString("quantityText", "1"),
                unitPriceText = itemObj.optString("unitPriceText", ""),
              )
            )
          }
        }
      } else {
        emptyList()
      }
    return ExpenseDraft(
      amountText = obj.optString("amountText", ""),
      categoryKey = rawCat,
      categoryId = rawCatId,
      itemName = obj.optString("itemName", ""),
      place = obj.optString("place", ""),
      note = obj.optString("note", ""),
      isNeeded = obj.optBoolean("isNeeded", true),
      dateMode = DraftDateMode.fromKey(obj.optString("dateMode", DraftDateMode.TODAY.key)),
      dateIso = obj.optString("dateIso", ""),
      receiptPhotos = photos,
      walletId = rawWalletId,
      isCreditPurchase = obj.optBoolean("isCreditPurchase", false),
      creditShopId = rawCreditShopId,
      creditItems = creditItems,
      updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
    )
  }

  fun encode(draft: ExpenseDraft): String = toJsonObject(draft).toString()

  fun decode(raw: String?): ExpenseDraft? {
    if (raw.isNullOrBlank()) return null
    return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
  }
}

data class IncomeDraft(
  val amountText: String = "",
  val categoryKey: String? = null,
  val categoryId: Long? = null,
  val sourceName: String = "",
  val note: String = "",
  val dateMode: DraftDateMode = DraftDateMode.TODAY,
  val dateIso: String = "",
  val walletId: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun hasAnyUserData(): Boolean =
    amountText.isNotBlank() ||
      !categoryKey.isNullOrBlank() ||
      (categoryId != null && categoryId > 0L) ||
      sourceName.isNotBlank() ||
      note.isNotBlank() ||
      dateMode != DraftDateMode.TODAY ||
      (walletId != null && walletId > 0L)

  fun populatedFieldCount(): Int =
    listOf(
      amountText.isNotBlank(),
      !categoryKey.isNullOrBlank() || (categoryId != null && categoryId > 0L),
      sourceName.isNotBlank(),
      note.isNotBlank(),
      dateMode != DraftDateMode.TODAY,
    ).count { it }

  fun resolvedDateIso(todayIso: String = BengaliFormatters.currentDateIso()): String {
    return when (dateMode) {
      DraftDateMode.TODAY -> todayIso
      DraftDateMode.YESTERDAY,
      DraftDateMode.CUSTOM -> dateIso.takeIf { it.length == 10 } ?: todayIso
    }
  }

  fun matchesIncome(income: IncomeEntity): Boolean {
    val incAmountText =
      if (income.amount % 1.0 == 0.0) income.amount.toLong().toString()
      else income.amount.toString()
    val resolvedDate = resolvedDateIso()
    val sameCat =
      (categoryId != null && categoryId > 0L && income.categoryId == categoryId) ||
        categoryKey == income.category
    val sameWallet = walletId == null || walletId == income.walletId
    return amountText == incAmountText &&
      sameCat &&
      sameWallet &&
      sourceName == income.sourceName &&
      note == income.note &&
      resolvedDate == income.dateIso
  }
}

object IncomeDraftCodec {
  fun toJsonObject(draft: IncomeDraft): JSONObject =
    JSONObject().apply {
      put("amountText", draft.amountText)
      put("categoryKey", draft.categoryKey ?: JSONObject.NULL)
      put("categoryId", draft.categoryId ?: JSONObject.NULL)
      put("sourceName", draft.sourceName)
      put("note", draft.note)
      put("dateMode", draft.dateMode.key)
      put("dateIso", draft.dateIso)
      if (draft.walletId != null && draft.walletId > 0L) {
        put("walletId", draft.walletId)
      }
      put("updatedAt", draft.updatedAt)
    }

  fun fromJsonObject(obj: JSONObject): IncomeDraft {
    val rawCat =
      if (obj.isNull("categoryKey")) null
      else obj.optString("categoryKey", "").ifBlank { null }
    val rawCatId =
      if (obj.isNull("categoryId")) null
      else obj.optLong("categoryId", 0L).takeIf { it > 0L }
    val rawWalletId =
      if (obj.isNull("walletId")) null
      else obj.optLong("walletId", 0L).takeIf { it > 0L }
    return IncomeDraft(
      amountText = obj.optString("amountText", ""),
      categoryKey = rawCat,
      categoryId = rawCatId,
      sourceName = obj.optString("sourceName", ""),
      note = obj.optString("note", ""),
      dateMode = DraftDateMode.fromKey(obj.optString("dateMode", DraftDateMode.TODAY.key)),
      dateIso = obj.optString("dateIso", ""),
      walletId = rawWalletId,
      updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
    )
  }

  fun encode(draft: IncomeDraft): String = toJsonObject(draft).toString()

  fun decode(raw: String?): IncomeDraft? {
    if (raw.isNullOrBlank()) return null
    return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
  }
}
