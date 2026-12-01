package com.example.data

import com.example.util.BengaliFormatters
import org.json.JSONArray
import org.json.JSONObject

data class BackupProfileData(
  val name: String = "",
  val defaultMonthlyBudget: Double? = null,
  val googleAccountEmail: String? = null,
  val googlePhotoUrl: String? = null,
  val localPhotoBase64: String? = null,
)

data class BackupPayload(
  val exportedDateIso: String,
  val expenses: List<ExpenseEntity>,
  val shoppingItems: List<ShoppingItemEntity>,
  val monthlyBudgets: List<MonthlyBudgetEntity>,
  val todoItems: List<TodoItemEntity> = emptyList(),
  val profile: BackupProfileData? = null,
  val customCategories: List<CustomCategoryConfig> = emptyList(),
  val expenseDraft: ExpenseDraft? = null,
  val expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
)

object BackupJsonCodec {

  fun encode(
    exportedDateIso: String,
    expenses: List<ExpenseEntity>,
    shoppingItems: List<ShoppingItemEntity>,
    monthlyBudgets: List<MonthlyBudgetEntity>,
    todoItems: List<TodoItemEntity> = emptyList(),
    profile: BackupProfileData? = null,
    customCategories: List<CustomCategoryConfig> = emptyList(),
    expenseDraft: ExpenseDraft? = null,
    expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
  ): String {
    val root = JSONObject()
    root.put("app", "khorochkhata")
    root.put("version", 6)
    root.put("exportedDateIso", exportedDateIso)
    root.put("exportedAtMillis", System.currentTimeMillis())

    val expensesArray = JSONArray()
    expenses.forEach { e ->
      expensesArray.put(
        JSONObject().apply {
          put("id", e.id)
          put("amount", e.amount)
          put("itemName", e.itemName)
          put("category", e.category)
          put("place", e.place)
          put("note", e.note)
          put("dateIso", e.dateIso)
          put("yearMonth", e.yearMonth)
          put("isNeeded", e.isNeeded)
          put("createdAt", e.createdAt)
        }
      )
    }
    root.put("expenses", expensesArray)

    val shoppingArray = JSONArray()
    shoppingItems.forEach { s ->
      shoppingArray.put(
        JSONObject().apply {
          put("id", s.id)
          put("name", s.name)
          put("estimatedPrice", s.estimatedPrice)
          put("category", s.category)
          put("place", s.place)
          put("isBought", s.isBought)
          if (s.linkedExpenseId != null) {
            put("linkedExpenseId", s.linkedExpenseId)
          } else {
            put("linkedExpenseId", JSONObject.NULL)
          }
          put("createdAt", s.createdAt)
        }
      )
    }
    root.put("shoppingItems", shoppingArray)

    val budgetsArray = JSONArray()
    monthlyBudgets.forEach { b ->
      budgetsArray.put(
        JSONObject().apply {
          put("yearMonth", b.yearMonth)
          put("limitAmount", b.limitAmount)
          put("updatedAt", b.updatedAt)
        }
      )
    }
    root.put("monthlyBudgets", budgetsArray)

    val todoArray = JSONArray()
    todoItems.forEach { t ->
      todoArray.put(
        JSONObject().apply {
          put("id", t.id)
          put("title", t.title)
          put("note", t.note)
          put("isDone", t.isDone)
          put("createdDateIso", t.createdDateIso)
          put("createdAt", t.createdAt)
          put("reminderDateIso", t.reminderDateIso ?: JSONObject.NULL)
          put("reminderTime", t.reminderTime ?: JSONObject.NULL)
          put("repeatRule", t.repeatRule)
          put("calendarEventId", t.calendarEventId ?: JSONObject.NULL)
          put("lastTriggeredKey", t.lastTriggeredKey ?: JSONObject.NULL)
        }
      )
    }
    root.put("todoItems", todoArray)

    if (profile != null) {
      root.put(
        "profile",
        JSONObject().apply {
          put("name", profile.name)
          if (profile.defaultMonthlyBudget != null && profile.defaultMonthlyBudget > 0.0) {
            put("defaultMonthlyBudget", profile.defaultMonthlyBudget)
          } else {
            put("defaultMonthlyBudget", JSONObject.NULL)
          }
          put("googleAccountEmail", profile.googleAccountEmail ?: JSONObject.NULL)
          put("googlePhotoUrl", profile.googlePhotoUrl ?: JSONObject.NULL)
          put("localPhotoBase64", profile.localPhotoBase64 ?: JSONObject.NULL)
        },
      )
    }

    if (customCategories.isNotEmpty()) {
      root.put(
        "customCategories",
        JSONArray(CustomCategoryCodec.encode(customCategories)),
      )
    }

    if (expenseDraft != null && expenseDraft.hasAnyUserData()) {
      root.put("expenseDraft", ExpenseDraftCodec.toJsonObject(expenseDraft))
    }

    if (expenseEditDrafts.isNotEmpty()) {
      val editObj = JSONObject()
      expenseEditDrafts.forEach { (id, draft) ->
        editObj.put(id.toString(), ExpenseDraftCodec.toJsonObject(draft))
      }
      if (editObj.length() > 0) {
        root.put("expenseEditDrafts", editObj)
      }
    }

    return root.toString(2)
  }

  fun decode(rawJson: String): Result<BackupPayload> {
    return runCatching {
      val root = JSONObject(rawJson)
      // Keep backward compatibility with legacy backups containing assistantItems, notes, checklists, or screenTimeBackup
      if (!root.has("expenses") &&
        !root.has("shoppingItems") &&
        !root.has("monthlyBudgets") &&
        !root.has("todoItems") &&
        !root.has("assistantItems") &&
        !root.has("notes") &&
        !root.has("checklists") &&
        !root.has("screenTimeBackup")
      ) {
        throw IllegalArgumentException("ভুল ব্যাকআপ ফাইল ফরম্যাট")
      }

      val exportedDate = root.optString("exportedDateIso", "")

      val customCategories =
        root.optJSONArray("customCategories")?.let { CustomCategoryCodec.decode(it.toString()) }
          ?: emptyList()
      val customCategoryKeys = customCategories.map { it.key }.toSet()

      val expenses = mutableListOf<ExpenseEntity>()
      val expensesArray = root.optJSONArray("expenses") ?: JSONArray()
      for (i in 0 until expensesArray.length()) {
        val obj = expensesArray.getJSONObject(i)
        val dateIso = obj.getString("dateIso")
        val yearMonth =
          obj.optString("yearMonth", "").ifBlank { BengaliFormatters.yearMonthFromDate(dateIso) }
        val rawCat = obj.optString("category", "OTHER")
        val resolvedCategoryKey =
          if (rawCat.startsWith("custom_", ignoreCase = true) || customCategoryKeys.contains(rawCat)) {
            rawCat
          } else {
            ExpenseCategory.fromKey(rawCat).name
          }
        expenses.add(
          ExpenseEntity(
            id = obj.optLong("id", 0L),
            amount = obj.getDouble("amount"),
            itemName = obj.optString("itemName", ""),
            category = resolvedCategoryKey,
            place = obj.optString("place", ""),
            note = obj.optString("note", ""),
            dateIso = dateIso,
            yearMonth = yearMonth,
            isNeeded = obj.optBoolean("isNeeded", true),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          )
        )
      }

      val shoppingItems = mutableListOf<ShoppingItemEntity>()
      val shoppingArray = root.optJSONArray("shoppingItems") ?: JSONArray()
      for (i in 0 until shoppingArray.length()) {
        val obj = shoppingArray.getJSONObject(i)
        val linkedId =
          if (obj.isNull("linkedExpenseId")) null else obj.optLong("linkedExpenseId")
        val rawCat = obj.optString("category", "GROCERIES")
        val resolvedCategoryKey =
          if (rawCat.startsWith("custom_", ignoreCase = true) || customCategoryKeys.contains(rawCat)) {
            rawCat
          } else {
            ExpenseCategory.fromKey(rawCat).name
          }
        shoppingItems.add(
          ShoppingItemEntity(
            id = obj.optLong("id", 0L),
            name = obj.getString("name"),
            estimatedPrice = obj.getDouble("estimatedPrice"),
            category = resolvedCategoryKey,
            place = obj.optString("place", ""),
            isBought = obj.optBoolean("isBought", false),
            linkedExpenseId = linkedId,
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          )
        )
      }

      val budgets = mutableListOf<MonthlyBudgetEntity>()
      val budgetsArray = root.optJSONArray("monthlyBudgets") ?: JSONArray()
      for (i in 0 until budgetsArray.length()) {
        val obj = budgetsArray.getJSONObject(i)
        budgets.add(
          MonthlyBudgetEntity(
            yearMonth = obj.getString("yearMonth"),
            limitAmount = obj.getDouble("limitAmount"),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
          )
        )
      }

      val todoItems = mutableListOf<TodoItemEntity>()
      val todoArray = root.optJSONArray("todoItems") ?: JSONArray()
      for (i in 0 until todoArray.length()) {
        val obj = todoArray.optJSONObject(i) ?: continue
        val title = obj.optString("title", "").trim()
        if (title.isBlank()) continue
        todoItems.add(
          TodoItemEntity(
            id = obj.optLong("id", 0L),
            title = title,
            note = obj.optString("note", ""),
            isDone = obj.optBoolean("isDone", false),
            createdDateIso =
              obj.optString("createdDateIso", "").ifBlank { BengaliFormatters.currentDateIso() },
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            reminderDateIso =
              if (obj.isNull("reminderDateIso")) null
              else obj.optString("reminderDateIso", "").ifBlank { null },
            reminderTime =
              if (obj.isNull("reminderTime")) null
              else obj.optString("reminderTime", "").ifBlank { null },
            repeatRule = ReminderRepeat.fromKey(obj.optString("repeatRule", "NONE")).name,
            calendarEventId =
              if (obj.isNull("calendarEventId")) null
              else obj.optString("calendarEventId", "").ifBlank { null },
            lastTriggeredKey =
              if (obj.isNull("lastTriggeredKey")) null
              else obj.optString("lastTriggeredKey", "").ifBlank { null },
          )
        )
      }

      // Safely read only TODO entries from legacy assistantItems; ignore NOTE and CHECKLIST entries
      val legacyAssistantArray = root.optJSONArray("assistantItems") ?: JSONArray()
      for (i in 0 until legacyAssistantArray.length()) {
        val obj = legacyAssistantArray.optJSONObject(i) ?: continue
        val rawType = obj.optString("type", "").trim().lowercase()
        val isTodoType = rawType == "todo" || rawType == "to-do" || rawType == "task"
        if (!isTodoType) continue
        val title = obj.optString("title", "").trim()
        if (title.isBlank()) continue
        todoItems.add(
          TodoItemEntity(
            id = obj.optLong("id", 0L),
            title = title,
            note = obj.optString("content", obj.optString("note", "")),
            isDone = obj.optBoolean("isDone", false),
            createdDateIso =
              obj.optString("createdDateIso", "").ifBlank { BengaliFormatters.currentDateIso() },
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            reminderDateIso =
              if (obj.isNull("reminderDateIso")) null
              else obj.optString("reminderDateIso", "").ifBlank { null },
            reminderTime =
              if (obj.isNull("reminderTime")) null
              else obj.optString("reminderTime", "").ifBlank { null },
            repeatRule = ReminderRepeat.fromKey(obj.optString("repeatRule", "NONE")).name,
            calendarEventId =
              if (obj.isNull("calendarEventId")) null
              else obj.optString("calendarEventId", "").ifBlank { null },
            lastTriggeredKey =
              if (obj.isNull("lastTriggeredKey")) null
              else obj.optString("lastTriggeredKey", "").ifBlank { null },
          )
        )
      }

      val profileObj = root.optJSONObject("profile")
      val profile =
        profileObj?.let { obj ->
          val budgetVal =
            if (!obj.isNull("defaultMonthlyBudget")) {
              obj.optDouble("defaultMonthlyBudget", Double.NaN).takeIf {
                it.isFinite() && it > 0.0
              }
            } else {
              null
            }
          BackupProfileData(
            name = if (obj.isNull("name")) "" else obj.optString("name", ""),
            defaultMonthlyBudget = budgetVal,
            googleAccountEmail =
              if (obj.isNull("googleAccountEmail")) null
              else obj.optString("googleAccountEmail", "").ifBlank { null },
            googlePhotoUrl =
              if (obj.isNull("googlePhotoUrl")) null
              else obj.optString("googlePhotoUrl", "").ifBlank { null },
            localPhotoBase64 =
              if (obj.isNull("localPhotoBase64")) null
              else obj.optString("localPhotoBase64", "").ifBlank { null },
          )
        }

      val expenseDraft =
        runCatching {
          root.optJSONObject("expenseDraft")
            ?.let { ExpenseDraftCodec.fromJsonObject(it) }
            ?.takeIf { it.hasAnyUserData() }
        }.getOrNull()

      val expenseEditDrafts =
        runCatching {
          val obj = root.optJSONObject("expenseEditDrafts") ?: return@runCatching emptyMap()
          buildMap<Long, ExpenseDraft> {
            val keys = obj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              val id = k.toLongOrNull() ?: continue
              val draftObj = obj.optJSONObject(k) ?: continue
              put(id, ExpenseDraftCodec.fromJsonObject(draftObj))
            }
          }
        }.getOrDefault(emptyMap())

      BackupPayload(
        exportedDateIso = exportedDate,
        expenses = expenses,
        shoppingItems = shoppingItems,
        monthlyBudgets = budgets,
        todoItems = todoItems,
        profile = profile,
        customCategories = customCategories,
        expenseDraft = expenseDraft,
        expenseEditDrafts = expenseEditDrafts,
      )
    }
  }
}
