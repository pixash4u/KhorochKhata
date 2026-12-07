package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "savings_goals",
  indices = [Index(value = ["isArchived"]), Index(value = ["isCompleted"])],
)
data class SavingsGoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val iconKey: String = "savings",
  val colorHex: Long = 0xFF0F5C4AL,
  val targetAmount: Double,
  val startingAmount: Double = 0.0,
  val targetDateIso: String? = null,
  val monthlyReminderEnabled: Boolean = false,
  val monthlyReminderDay: Int = 5,
  val lastRemindedMonth: String? = null,
  val isCompleted: Boolean = false,
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
