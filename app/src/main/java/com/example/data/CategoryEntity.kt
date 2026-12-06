package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "categories",
  indices =
    [
      Index(value = ["sortOrder"]),
      Index(value = ["legacyKey"]),
    ],
)
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val nameEn: String = "",
  val iconKey: String,
  val colorHex: Long,
  val sortOrder: Int,
  val isDefault: Boolean,
  val isHidden: Boolean = false,
  val legacyKey: String = "",
  val namePlaceholder: String = "",
  val placeLabel: String = "",
  val isIncome: Boolean = false,
  val monthlyBudget: Double? = null,
)
