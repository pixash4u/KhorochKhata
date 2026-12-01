package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monthly_budgets")
data class MonthlyBudgetEntity(
  @PrimaryKey val yearMonth: String,
  val limitAmount: Double,
  val updatedAt: Long = System.currentTimeMillis(),
)
