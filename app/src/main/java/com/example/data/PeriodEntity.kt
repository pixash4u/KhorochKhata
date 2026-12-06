package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "periods",
  indices =
    [
      Index(value = ["startDate"]),
      Index(value = ["endDate"]),
    ],
)
data class PeriodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val startDate: String,
  val endDate: String? = null,
  val budget: Double,
  val carryOver: Double = 0.0,
  val closedAt: Long? = null,
) {
  val isOpen: Boolean
    get() = endDate == null

  val effectiveBudget: Double
    get() = (budget + carryOver).coerceAtLeast(0.0)
}
