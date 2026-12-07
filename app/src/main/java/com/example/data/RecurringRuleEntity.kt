package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Calendar

enum class RecurringFrequency(val key: String) {
  DAILY("DAILY"),
  WEEKLY("WEEKLY"),
  MONTHLY("MONTHLY"),
  YEARLY("YEARLY");

  companion object {
    fun fromKey(key: String?): RecurringFrequency {
      val norm = key?.trim().orEmpty()
      return entries.firstOrNull { it.key.equals(norm, ignoreCase = true) || it.name.equals(norm, ignoreCase = true) }
        ?: MONTHLY
    }
  }
}

@Entity(
  tableName = "recurring_rules",
  indices =
    [
      Index(value = ["isPaused"]),
      Index(value = ["categoryId"]),
      Index(value = ["walletId"]),
    ],
)
data class RecurringRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val itemName: String,
  val amount: Double,
  val category: String,
  val categoryId: Long = 0L,
  val place: String = "",
  val isNeeded: Boolean = true,
  val frequency: String = RecurringFrequency.MONTHLY.key,
  val weekday: Int = Calendar.SUNDAY,
  val dayOfMonth: Int = 1,
  val monthOfYear: Int = 1,
  val startDateIso: String,
  val endDateIso: String? = null,
  val remindDaysBefore: Int = 1,
  val isPaused: Boolean = false,
  val lastProcessedDateIso: String? = null,
  val lastRemindedDueDateIso: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
) {
  val frequencyEnum: RecurringFrequency
    get() = RecurringFrequency.fromKey(frequency)
}
