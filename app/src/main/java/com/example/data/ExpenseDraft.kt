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
  val itemName: String = "",
  val place: String = "",
  val note: String = "",
  val isNeeded: Boolean = true,
  val dateMode: DraftDateMode = DraftDateMode.TODAY,
  val dateIso: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun hasAnyUserData(): Boolean =
    amountText.isNotBlank() ||
      !categoryKey.isNullOrBlank() ||
      itemName.isNotBlank() ||
      place.isNotBlank() ||
      note.isNotBlank() ||
      !isNeeded ||
      dateMode != DraftDateMode.TODAY

  fun populatedFieldCount(): Int =
    listOf(
      amountText.isNotBlank(),
      !categoryKey.isNullOrBlank(),
      itemName.isNotBlank(),
      place.isNotBlank(),
      note.isNotBlank(),
      !isNeeded,
      dateMode != DraftDateMode.TODAY,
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
    return amountText == expAmountText &&
      categoryKey == expense.category &&
      itemName == expense.itemName &&
      place == expense.place &&
      note == expense.note &&
      isNeeded == expense.isNeeded &&
      resolvedDate == expense.dateIso
  }
}

object ExpenseDraftCodec {
  fun toJsonObject(draft: ExpenseDraft): JSONObject =
    JSONObject().apply {
      put("amountText", draft.amountText)
      put("categoryKey", draft.categoryKey ?: JSONObject.NULL)
      put("itemName", draft.itemName)
      put("place", draft.place)
      put("note", draft.note)
      put("isNeeded", draft.isNeeded)
      put("dateMode", draft.dateMode.key)
      put("dateIso", draft.dateIso)
      put("updatedAt", draft.updatedAt)
    }

  fun fromJsonObject(obj: JSONObject): ExpenseDraft {
    val rawCat =
      if (obj.isNull("categoryKey")) null
      else obj.optString("categoryKey", "").ifBlank { null }
    return ExpenseDraft(
      amountText = obj.optString("amountText", ""),
      categoryKey = rawCat,
      itemName = obj.optString("itemName", ""),
      place = obj.optString("place", ""),
      note = obj.optString("note", ""),
      isNeeded = obj.optBoolean("isNeeded", true),
      dateMode = DraftDateMode.fromKey(obj.optString("dateMode", DraftDateMode.TODAY.key)),
      dateIso = obj.optString("dateIso", ""),
      updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
    )
  }

  fun encode(draft: ExpenseDraft): String = toJsonObject(draft).toString()

  fun decode(raw: String?): ExpenseDraft? {
    if (raw.isNullOrBlank()) return null
    return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
  }
}
