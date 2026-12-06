package com.example.data

import com.example.util.BengaliFormatters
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
      receiptPhotos.isNotEmpty()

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
    return amountText == expAmountText &&
      sameCat &&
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
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun hasAnyUserData(): Boolean =
    amountText.isNotBlank() ||
      !categoryKey.isNullOrBlank() ||
      (categoryId != null && categoryId > 0L) ||
      sourceName.isNotBlank() ||
      note.isNotBlank() ||
      dateMode != DraftDateMode.TODAY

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
    return amountText == incAmountText &&
      sameCat &&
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
      put("updatedAt", draft.updatedAt)
    }

  fun fromJsonObject(obj: JSONObject): IncomeDraft {
    val rawCat =
      if (obj.isNull("categoryKey")) null
      else obj.optString("categoryKey", "").ifBlank { null }
    val rawCatId =
      if (obj.isNull("categoryId")) null
      else obj.optLong("categoryId", 0L).takeIf { it > 0L }
    return IncomeDraft(
      amountText = obj.optString("amountText", ""),
      categoryKey = rawCat,
      categoryId = rawCatId,
      sourceName = obj.optString("sourceName", ""),
      note = obj.optString("note", ""),
      dateMode = DraftDateMode.fromKey(obj.optString("dateMode", DraftDateMode.TODAY.key)),
      dateIso = obj.optString("dateIso", ""),
      updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
    )
  }

  fun encode(draft: IncomeDraft): String = toJsonObject(draft).toString()

  fun decode(raw: String?): IncomeDraft? {
    if (raw.isNullOrBlank()) return null
    return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
  }
}
