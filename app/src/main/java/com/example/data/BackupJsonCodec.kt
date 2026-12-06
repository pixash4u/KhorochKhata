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
  val categories: List<CategoryEntity> = emptyList(),
  val expenseDraft: ExpenseDraft? = null,
  val expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
  val incomes: List<IncomeEntity> = emptyList(),
  val recurringRules: List<RecurringRuleEntity> = emptyList(),
  val incomeDraft: IncomeDraft? = null,
  val incomeEditDrafts: Map<Long, IncomeDraft> = emptyMap(),
  val periods: List<PeriodEntity> = emptyList(),
  val hasCompletedPeriodSetup: Boolean? = null,
  val expectedSalaryDay: Int? = null,
  val startWithBalanceHidden: Boolean? = null,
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
    categories: List<CategoryEntity> = emptyList(),
    expenseDraft: ExpenseDraft? = null,
    expenseEditDrafts: Map<Long, ExpenseDraft> = emptyMap(),
    incomes: List<IncomeEntity> = emptyList(),
    recurringRules: List<RecurringRuleEntity> = emptyList(),
    incomeDraft: IncomeDraft? = null,
    incomeEditDrafts: Map<Long, IncomeDraft> = emptyMap(),
    periods: List<PeriodEntity> = emptyList(),
    hasCompletedPeriodSetup: Boolean? = null,
    expectedSalaryDay: Int? = null,
    startWithBalanceHidden: Boolean? = null,
  ): String {
    val root = JSONObject()
    root.put("app", "khorochkhata")
    root.put("version", 9)
    root.put("exportedDateIso", exportedDateIso)
    root.put("exportedAtMillis", System.currentTimeMillis())

    val categoriesArray = JSONArray()
    categories.forEach { c ->
      categoriesArray.put(
        JSONObject().apply {
          put("id", c.id)
          put("name", c.name)
          put("nameEn", c.nameEn)
          put("iconKey", c.iconKey)
          put("colorHex", c.colorHex)
          put("sortOrder", c.sortOrder)
          put("isDefault", c.isDefault)
          put("isHidden", c.isHidden)
          put("legacyKey", c.legacyKey)
          put("namePlaceholder", c.namePlaceholder)
          put("placeLabel", c.placeLabel)
          put("isIncome", c.isIncome)
          if (c.monthlyBudget != null && c.monthlyBudget > 0.0) {
            put("monthlyBudget", c.monthlyBudget)
          } else {
            put("monthlyBudget", JSONObject.NULL)
          }
        }
      )
    }
    if (categoriesArray.length() > 0) {
      root.put("categories", categoriesArray)
    }

    val expensesArray = JSONArray()
    expenses.forEach { e ->
      expensesArray.put(
        JSONObject().apply {
          put("id", e.id)
          put("amount", e.amount)
          put("itemName", e.itemName)
          put("category", e.category)
          put("categoryId", e.categoryId)
          put("place", e.place)
          put("note", e.note)
          put("dateIso", e.dateIso)
          put("yearMonth", e.yearMonth)
          put("isNeeded", e.isNeeded)
          put("createdAt", e.createdAt)
          put("isAutoCreated", e.isAutoCreated)
          put("recurringRuleId", e.recurringRuleId ?: JSONObject.NULL)
          put("recurringDueDateIso", e.recurringDueDateIso ?: JSONObject.NULL)
          if (e.receiptPhotosJson.isNotBlank()) {
            put("receiptPhotosJson", e.receiptPhotosJson)
          }
          if (!e.importBatchId.isNullOrBlank()) {
            put("importBatchId", e.importBatchId)
          }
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
          put("categoryId", s.categoryId)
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

    val incomesArray = JSONArray()
    incomes.forEach { inc ->
      incomesArray.put(
        JSONObject().apply {
          put("id", inc.id)
          put("amount", inc.amount)
          put("sourceName", inc.sourceName)
          put("category", inc.category)
          put("categoryId", inc.categoryId)
          put("note", inc.note)
          put("dateIso", inc.dateIso)
          put("yearMonth", inc.yearMonth)
          put("createdAt", inc.createdAt)
          if (!inc.importBatchId.isNullOrBlank()) {
            put("importBatchId", inc.importBatchId)
          }
        }
      )
    }
    root.put("incomes", incomesArray)

    val recurringArray = JSONArray()
    recurringRules.forEach { rule ->
      recurringArray.put(
        JSONObject().apply {
          put("id", rule.id)
          put("itemName", rule.itemName)
          put("amount", rule.amount)
          put("category", rule.category)
          put("categoryId", rule.categoryId)
          put("place", rule.place)
          put("isNeeded", rule.isNeeded)
          put("frequency", rule.frequency)
          put("weekday", rule.weekday)
          put("dayOfMonth", rule.dayOfMonth)
          put("monthOfYear", rule.monthOfYear)
          put("startDateIso", rule.startDateIso)
          put("endDateIso", rule.endDateIso ?: JSONObject.NULL)
          put("remindDaysBefore", rule.remindDaysBefore)
          put("isPaused", rule.isPaused)
          put("lastProcessedDateIso", rule.lastProcessedDateIso ?: JSONObject.NULL)
          put("lastRemindedDueDateIso", rule.lastRemindedDueDateIso ?: JSONObject.NULL)
          put("createdAt", rule.createdAt)
        }
      )
    }
    root.put("recurringRules", recurringArray)

    if (incomeDraft != null && incomeDraft.hasAnyUserData()) {
      root.put("incomeDraft", IncomeDraftCodec.toJsonObject(incomeDraft))
    }

    if (incomeEditDrafts.isNotEmpty()) {
      val editObj = JSONObject()
      incomeEditDrafts.forEach { (id, draft) ->
        editObj.put(id.toString(), IncomeDraftCodec.toJsonObject(draft))
      }
      if (editObj.length() > 0) {
        root.put("incomeEditDrafts", editObj)
      }
    }

    val periodsArray = JSONArray()
    periods.forEach { p ->
      periodsArray.put(
        JSONObject().apply {
          put("id", p.id)
          put("startDate", p.startDate)
          put("endDate", p.endDate ?: JSONObject.NULL)
          put("budget", p.budget)
          put("carryOver", p.carryOver)
          put("closedAt", p.closedAt ?: JSONObject.NULL)
        }
      )
    }
    root.put("periods", periodsArray)

    if (hasCompletedPeriodSetup != null) {
      root.put("hasCompletedPeriodSetup", hasCompletedPeriodSetup)
    }
    if (expectedSalaryDay != null && expectedSalaryDay in 1..31) {
      root.put("expectedSalaryDay", expectedSalaryDay)
    }
    if (startWithBalanceHidden != null) {
      root.put("startWithBalanceHidden", startWithBalanceHidden)
    }

    return root.toString(2)
  }

  fun decode(rawJson: String): Result<BackupPayload> {
    return runCatching {
      val root = JSONObject(rawJson)
      // Keep backward compatibility with legacy backups
      if (!root.has("expenses") &&
        !root.has("shoppingItems") &&
        !root.has("monthlyBudgets") &&
        !root.has("todoItems") &&
        !root.has("categories") &&
        !root.has("incomes") &&
        !root.has("recurringRules") &&
        !root.has("periods") &&
        !root.has("assistantItems") &&
        !root.has("notes") &&
        !root.has("checklists") &&
        !root.has("screenTimeBackup")
      ) {
        throw IllegalArgumentException("ভুল ব্যাকআপ ফাইল ফরম্যাট")
      }

      val exportedDate = root.optString("exportedDateIso", "")

      val categories = mutableListOf<CategoryEntity>()
      val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
      for (i in 0 until categoriesArray.length()) {
        val obj = categoriesArray.optJSONObject(i) ?: continue
        val name = obj.optString("name", "").trim()
        if (name.isBlank()) continue
        val catBudget =
          if (obj.isNull("monthlyBudget")) null
          else obj.optDouble("monthlyBudget", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
        categories.add(
          CategoryEntity(
            id = obj.optLong("id", 0L),
            name = name,
            nameEn = obj.optString("nameEn", name).trim(),
            iconKey = obj.optString("iconKey", "category").trim(),
            colorHex = obj.optLong("colorHex", 0xFF5C768DL),
            sortOrder = obj.optInt("sortOrder", i),
            isDefault = obj.optBoolean("isDefault", false),
            isHidden = obj.optBoolean("isHidden", false),
            legacyKey = obj.optString("legacyKey", "").trim(),
            namePlaceholder = obj.optString("namePlaceholder", "").trim(),
            placeLabel = obj.optString("placeLabel", "").trim(),
            isIncome = obj.optBoolean("isIncome", false),
            monthlyBudget = catBudget,
          )
        )
      }

      val customCategories =
        root.optJSONArray("customCategories")?.let { CustomCategoryCodec.decode(it.toString()) }
          ?: emptyList()
      val customCategoryKeys =
        (customCategories.map { it.key } + categories.map { it.legacyKey }).filter { it.isNotBlank() }.toSet()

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
        val recRuleId =
          if (obj.isNull("recurringRuleId")) null
          else obj.optLong("recurringRuleId", 0L).takeIf { it > 0L }
        val recDueIso =
          if (obj.isNull("recurringDueDateIso")) null
          else obj.optString("recurringDueDateIso", "").ifBlank { null }
        expenses.add(
          ExpenseEntity(
            id = obj.optLong("id", 0L),
            amount = obj.getDouble("amount"),
            itemName = obj.optString("itemName", ""),
            category = resolvedCategoryKey,
            categoryId = obj.optLong("categoryId", 0L),
            place = obj.optString("place", ""),
            note = obj.optString("note", ""),
            dateIso = dateIso,
            yearMonth = yearMonth,
            isNeeded = obj.optBoolean("isNeeded", true),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            isAutoCreated = obj.optBoolean("isAutoCreated", false),
            recurringRuleId = recRuleId,
            recurringDueDateIso = recDueIso,
            receiptPhotosJson = obj.optString("receiptPhotosJson", ""),
            importBatchId =
              if (obj.isNull("importBatchId")) null
              else obj.optString("importBatchId", "").ifBlank { null },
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
            categoryId = obj.optLong("categoryId", 0L),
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

      val incomes = mutableListOf<IncomeEntity>()
      val incomesArray = root.optJSONArray("incomes") ?: JSONArray()
      for (i in 0 until incomesArray.length()) {
        val obj = incomesArray.optJSONObject(i) ?: continue
        val dateIso = obj.optString("dateIso", "").ifBlank { continue }
        val yearMonth =
          obj.optString("yearMonth", "").ifBlank { BengaliFormatters.yearMonthFromDate(dateIso) }
        val rawCat = obj.optString("category", IncomeCategory.OTHER_INCOME.legacyKey)
        val resolvedCategoryKey =
          if (rawCat.startsWith("custom_", ignoreCase = true) || customCategoryKeys.contains(rawCat)) {
            rawCat
          } else {
            IncomeCategory.fromKey(rawCat).legacyKey
          }
        incomes.add(
          IncomeEntity(
            id = obj.optLong("id", 0L),
            amount = obj.optDouble("amount", 0.0),
            sourceName = obj.optString("sourceName", ""),
            category = resolvedCategoryKey,
            categoryId = obj.optLong("categoryId", 0L),
            note = obj.optString("note", ""),
            dateIso = dateIso,
            yearMonth = yearMonth,
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            importBatchId =
              if (obj.isNull("importBatchId")) null
              else obj.optString("importBatchId", "").ifBlank { null },
          )
        )
      }

      val recurringRules = mutableListOf<RecurringRuleEntity>()
      val recurringArray = root.optJSONArray("recurringRules") ?: JSONArray()
      for (i in 0 until recurringArray.length()) {
        val obj = recurringArray.optJSONObject(i) ?: continue
        val itemName = obj.optString("itemName", "").trim()
        val startDateIso = obj.optString("startDateIso", "").trim()
        if (itemName.isBlank() || startDateIso.isBlank()) continue
        val rawCat = obj.optString("category", "OTHER")
        val resolvedCategoryKey =
          if (rawCat.startsWith("custom_", ignoreCase = true) || customCategoryKeys.contains(rawCat)) {
            rawCat
          } else {
            ExpenseCategory.fromKey(rawCat).name
          }
        recurringRules.add(
          RecurringRuleEntity(
            id = obj.optLong("id", 0L),
            itemName = itemName,
            amount = obj.optDouble("amount", 0.0),
            category = resolvedCategoryKey,
            categoryId = obj.optLong("categoryId", 0L),
            place = obj.optString("place", ""),
            isNeeded = obj.optBoolean("isNeeded", true),
            frequency = RecurringFrequency.fromKey(obj.optString("frequency", "MONTHLY")).key,
            weekday = obj.optInt("weekday", 1),
            dayOfMonth = obj.optInt("dayOfMonth", 1).coerceIn(1, 31),
            monthOfYear = obj.optInt("monthOfYear", 1).coerceIn(1, 12),
            startDateIso = startDateIso,
            endDateIso =
              if (obj.isNull("endDateIso")) null
              else obj.optString("endDateIso", "").ifBlank { null },
            remindDaysBefore = obj.optInt("remindDaysBefore", 1),
            isPaused = obj.optBoolean("isPaused", false),
            lastProcessedDateIso =
              if (obj.isNull("lastProcessedDateIso")) null
              else obj.optString("lastProcessedDateIso", "").ifBlank { null },
            lastRemindedDueDateIso =
              if (obj.isNull("lastRemindedDueDateIso")) null
              else obj.optString("lastRemindedDueDateIso", "").ifBlank { null },
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          )
        )
      }

      val incomeDraft =
        runCatching {
          root.optJSONObject("incomeDraft")
            ?.let { IncomeDraftCodec.fromJsonObject(it) }
            ?.takeIf { it.hasAnyUserData() }
        }.getOrNull()

      val incomeEditDrafts =
        runCatching {
          val obj = root.optJSONObject("incomeEditDrafts") ?: return@runCatching emptyMap()
          buildMap<Long, IncomeDraft> {
            val keys = obj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              val id = k.toLongOrNull() ?: continue
              val draftObj = obj.optJSONObject(k) ?: continue
              put(id, IncomeDraftCodec.fromJsonObject(draftObj))
            }
          }
        }.getOrDefault(emptyMap())

      val periods = mutableListOf<PeriodEntity>()
      val periodsArray = root.optJSONArray("periods") ?: JSONArray()
      for (i in 0 until periodsArray.length()) {
        val obj = periodsArray.optJSONObject(i) ?: continue
        val startDate = obj.optString("startDate", "").trim()
        if (startDate.isBlank()) continue
        val endDate =
          if (obj.isNull("endDate")) null
          else obj.optString("endDate", "").trim().ifBlank { null }
        val closedAt =
          if (obj.isNull("closedAt")) null
          else obj.optLong("closedAt", 0L).takeIf { it > 0L }
        periods.add(
          PeriodEntity(
            id = obj.optLong("id", 0L),
            startDate = startDate,
            endDate = endDate,
            budget = obj.optDouble("budget", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
            carryOver = obj.optDouble("carryOver", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
            closedAt = closedAt,
          )
        )
      }

      val hasCompletedPeriodSetup =
        if (root.has("hasCompletedPeriodSetup") && !root.isNull("hasCompletedPeriodSetup")) {
          root.optBoolean("hasCompletedPeriodSetup")
        } else null
      val expectedSalaryDay =
        if (root.has("expectedSalaryDay") && !root.isNull("expectedSalaryDay")) {
          root.optInt("expectedSalaryDay", -1).takeIf { it in 1..31 }
        } else null
      val startWithBalanceHidden =
        if (root.has("startWithBalanceHidden") && !root.isNull("startWithBalanceHidden")) {
          root.optBoolean("startWithBalanceHidden")
        } else null

      BackupPayload(
        exportedDateIso = exportedDate,
        expenses = expenses,
        shoppingItems = shoppingItems,
        monthlyBudgets = budgets,
        todoItems = todoItems,
        profile = profile,
        customCategories = customCategories,
        categories = categories,
        expenseDraft = expenseDraft,
        expenseEditDrafts = expenseEditDrafts,
        incomes = incomes,
        recurringRules = recurringRules,
        incomeDraft = incomeDraft,
        incomeEditDrafts = incomeEditDrafts,
        periods = periods,
        hasCompletedPeriodSetup = hasCompletedPeriodSetup,
        expectedSalaryDay = expectedSalaryDay,
        startWithBalanceHidden = startWithBalanceHidden,
      )
    }
  }
}
