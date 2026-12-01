package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ui.theme.AppLanguage

enum class ReminderRepeat(val key: String, val rrule: String?) {
  NONE("none", null),
  DAILY("daily", "RRULE:FREQ=DAILY"),
  WEEKLY("weekly", "RRULE:FREQ=WEEKLY"),
  MONTHLY("monthly", "RRULE:FREQ=MONTHLY");

  fun label(language: AppLanguage): String =
    when (this) {
      NONE -> if (language == AppLanguage.ENGLISH) "Does not repeat" else "একবার"
      DAILY -> if (language == AppLanguage.ENGLISH) "Daily" else "প্রতিদিন"
      WEEKLY -> if (language == AppLanguage.ENGLISH) "Weekly" else "প্রতি সপ্তাহে"
      MONTHLY -> if (language == AppLanguage.ENGLISH) "Monthly" else "প্রতি মাসে"
    }

  companion object {
    fun fromKey(raw: String?): ReminderRepeat =
      entries.firstOrNull {
        it.key.equals(raw?.trim(), ignoreCase = true) ||
          it.name.equals(raw?.trim(), ignoreCase = true)
      } ?: NONE
  }
}

@Entity(
  tableName = "todo_items",
  indices = [
    Index(value = ["isDone"]),
    Index(value = ["reminderDateIso"]),
  ],
)
data class TodoItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val note: String = "",
  val isDone: Boolean = false,
  val createdDateIso: String,
  val createdAt: Long = System.currentTimeMillis(),
  val reminderDateIso: String? = null,
  val reminderTime: String? = null,
  val repeatRule: String = ReminderRepeat.NONE.name,
  val calendarEventId: String? = null,
  val lastTriggeredKey: String? = null,
) {
  val repeatEnum: ReminderRepeat
    get() = ReminderRepeat.fromKey(repeatRule)

  val hasReminder: Boolean
    get() = !reminderDateIso.isNullOrBlank() && !reminderTime.isNullOrBlank()

  val reminderSlotKey: String?
    get() =
      if (!reminderDateIso.isNullOrBlank() && !reminderTime.isNullOrBlank()) {
        "${reminderDateIso}T${reminderTime}"
      } else {
        null
      }
}
