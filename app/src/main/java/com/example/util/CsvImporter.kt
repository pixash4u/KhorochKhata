package com.example.util

import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.CsvPendingCategoryCreate
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.IncomeCategory
import com.example.data.IncomeEntity
import com.example.ui.theme.AppLanguage
import java.util.Locale

enum class CsvDelimiterOption(val key: String) {
  AUTO("auto"),
  COMMA("comma"),
  SEMICOLON("semicolon"),
}

enum class CsvDateFormatOption(val key: String, val labelBn: String, val labelEn: String) {
  AUTO("auto", "স্বয়ংক্রিয়", "Auto"),
  YYYY_MM_DD("yyyy-MM-dd", "YYYY-MM-DD", "YYYY-MM-DD"),
  DD_MM_YYYY("dd-MM-yyyy", "DD-MM-YYYY", "DD-MM-YYYY"),
  DD_SLASH_MM_YYYY("dd/MM/yyyy", "DD/MM/YYYY", "DD/MM/YYYY"),
  MM_SLASH_DD_YYYY("MM/dd/yyyy", "MM/DD/YYYY", "MM/DD/YYYY"),
}

enum class CsvColumnField(val labelBn: String, val labelEn: String) {
  IGNORE("বাদ দিন", "Ignore"),
  DATE("তারিখ", "Date"),
  NAME("নাম / উৎস", "Name / Source"),
  AMOUNT("টাকা", "Amount"),
  CATEGORY("ক্যাটাগরি", "Category"),
  PLACE("দোকান / জায়গা", "Place"),
  NEEDED_TYPE("প্রয়োজনীয় / ধরন", "Type / Necessity"),
  NOTE("নোট", "Note"),
  ENTRY_TYPE("আয় / খরচ", "Income / Expense"),
}

data class CsvParseDocument(
  val detectedDelimiter: Char,
  val headers: List<String>,
  val dataRows: List<List<String>>,
)

data class CsvImportOptions(
  val hasHeaderRow: Boolean = true,
  val delimiter: CsvDelimiterOption = CsvDelimiterOption.AUTO,
  val dateFormat: CsvDateFormatOption = CsvDateFormatOption.AUTO,
  val parseBengaliDigitsAndCurrency: Boolean = true,
  val createMissingCategories: Boolean = false,
  val defaultExpenseCategoryKey: String = ExpenseCategory.OTHER.name,
  val defaultExpenseCategoryId: Long = 0L,
  val defaultIncomeCategoryKey: String = IncomeCategory.OTHER_INCOME.legacyKey,
  val defaultIncomeCategoryId: Long = 0L,
  val skipDuplicates: Boolean = true,
)

data class CsvPreviewRow(
  val rowNumber: Int,
  val rawCells: List<String>,
  val parsedDateIso: String?,
  val parsedName: String,
  val parsedAmount: Double?,
  val parsedCategoryLabel: String,
  val parsedPlace: String,
  val parsedNote: String,
  val isNeeded: Boolean,
  val isIncome: Boolean,
  val dateError: Boolean,
  val nameError: Boolean,
  val amountError: Boolean,
  val isDuplicate: Boolean,
  val isWillCreateCategory: Boolean,
) {
  val isValid: Boolean
    get() = !dateError && !nameError && !amountError

  val willBeImported: Boolean
    get() = isValid && !isDuplicate
}

data class CsvImportPlan(
  val totalRows: Int,
  val validCount: Int,
  val invalidCount: Int,
  val duplicateCount: Int,
  val willImportCount: Int,
  val previewRows: List<CsvPreviewRow>,
  val expensesToInsert: List<ExpenseEntity>,
  val incomesToInsert: List<IncomeEntity>,
  val newCategories: List<CsvPendingCategoryCreate>,
)

object CsvImporter {

  fun parseRawCsv(
    rawBytes: ByteArray,
    delimiterOption: CsvDelimiterOption = CsvDelimiterOption.AUTO,
    hasHeaderRow: Boolean = true,
  ): CsvParseDocument {
    val text =
      rawBytes
        .toString(Charsets.UTF_8)
        .removePrefix("\uFEFF")
        .replace("\r\n", "\n")
        .replace('\r', '\n')

    val delimiter =
      when (delimiterOption) {
        CsvDelimiterOption.COMMA -> ','
        CsvDelimiterOption.SEMICOLON -> ';'
        CsvDelimiterOption.AUTO -> detectDelimiter(text)
      }

    val allRows = tokenizeCsv(text, delimiter).filter { row -> row.any { it.isNotBlank() } }
    if (allRows.isEmpty()) {
      return CsvParseDocument(detectedDelimiter = delimiter, headers = emptyList(), dataRows = emptyList())
    }

    val maxCols = allRows.maxOf { it.size }.coerceAtLeast(1)
    val normalizedRows =
      allRows.map { row ->
        if (row.size == maxCols) row else row + List(maxCols - row.size) { "" }
      }

    return if (hasHeaderRow) {
      val hdr = normalizedRows.first().mapIndexed { idx, col -> col.trim().ifBlank { "Col ${idx + 1}" } }
      CsvParseDocument(
        detectedDelimiter = delimiter,
        headers = hdr,
        dataRows = normalizedRows.drop(1),
      )
    } else {
      val hdr = (1..maxCols).map { "Column $it" }
      CsvParseDocument(
        detectedDelimiter = delimiter,
        headers = hdr,
        dataRows = normalizedRows,
      )
    }
  }

  fun detectDelimiter(text: String): Char {
    val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return ','
    var inQuotes = false
    var commas = 0
    var semicolons = 0
    for (ch in firstLine) {
      when {
        ch == '"' -> inQuotes = !inQuotes
        !inQuotes && ch == ',' -> commas++
        !inQuotes && ch == ';' -> semicolons++
      }
    }
    return if (semicolons > commas) ';' else ','
  }

  private fun tokenizeCsv(text: String, delimiter: Char): List<List<String>> {
    if (text.isBlank()) return emptyList()
    val rows = mutableListOf<List<String>>()
    var currentRow = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < text.length) {
      val ch = text[i]
      if (inQuotes) {
        if (ch == '"') {
          if (i + 1 < text.length && text[i + 1] == '"') {
            cell.append('"')
            i += 2
            continue
          } else {
            inQuotes = false
          }
        } else {
          cell.append(ch)
        }
      } else {
        when (ch) {
          '"' -> {
            if (cell.isEmpty()) {
              inQuotes = true
            } else {
              cell.append(ch)
            }
          }
          delimiter -> {
            currentRow.add(cell.toString().trim())
            cell.clear()
          }
          '\n' -> {
            currentRow.add(cell.toString().trim())
            cell.clear()
            rows.add(currentRow)
            currentRow = mutableListOf()
          }
          else -> cell.append(ch)
        }
      }
      i++
    }
    if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
      currentRow.add(cell.toString().trim())
      rows.add(currentRow)
    }
    return rows
  }

  fun detectHeaderMappings(headers: List<String>, hasHeaderRow: Boolean): List<CsvColumnField> {
    if (!hasHeaderRow) {
      // Positional fallback if no header
      return headers.mapIndexed { idx, _ ->
        when (idx) {
          0 -> CsvColumnField.DATE
          1 -> CsvColumnField.NAME
          2 -> CsvColumnField.CATEGORY
          3 -> CsvColumnField.PLACE
          4 -> CsvColumnField.NEEDED_TYPE
          5 -> CsvColumnField.AMOUNT
          6 -> CsvColumnField.NOTE
          else -> CsvColumnField.IGNORE
        }
      }
    }

    val used = mutableSetOf<CsvColumnField>()
    return headers.map { raw ->
      val norm = raw.trim().lowercase(Locale.US)
      val candidate =
        when {
          norm == "তারিখ" || norm.contains("date") || norm == "day" -> CsvColumnField.DATE
          norm == "খরচের নাম" ||
            norm == "expense name" ||
            norm == "name" ||
            norm.contains("item") ||
            norm.contains("title") ||
            norm.contains("বিবরণ") ||
            norm.contains("উৎস") ||
            norm.contains("source") ||
            norm.contains("description") -> CsvColumnField.NAME
          norm.contains("ক্যাটাগরি") || norm.contains("category") || norm == "খাত" || norm == "cat" ->
            CsvColumnField.CATEGORY
          norm.contains("দোকান") ||
            norm.contains("জায়গা") ||
            norm.contains("place") ||
            norm.contains("shop") ||
            norm.contains("route") ||
            norm.contains("merchant") -> CsvColumnField.PLACE
          norm == "আয় / খরচ" ||
            norm == "আয়/খরচ" ||
            norm == "entry type" ||
            norm == "transaction type" ||
            norm == "kind" -> CsvColumnField.ENTRY_TYPE
          norm == "ধরন" ||
            norm == "type" ||
            norm.contains("necessity") ||
            norm.contains("needed") -> CsvColumnField.NEEDED_TYPE
          norm.contains("টাকা") ||
            norm.contains("amount") ||
            norm.contains("price") ||
            norm.contains("taka") ||
            norm.contains("bdt") ||
            norm.contains("cost") -> CsvColumnField.AMOUNT
          norm.contains("নোট") ||
            norm.contains("note") ||
            norm.contains("memo") ||
            norm.contains("remark") ||
            norm.contains("comment") -> CsvColumnField.NOTE
          else -> CsvColumnField.IGNORE
        }
      if (candidate != CsvColumnField.IGNORE && candidate in used) {
        CsvColumnField.IGNORE
      } else {
        if (candidate != CsvColumnField.IGNORE) used.add(candidate)
        candidate
      }
    }
  }

  fun parseAmount(raw: String, parseBengaliAndCurrency: Boolean): Double? {
    var cleaned = raw.trim()
    if (cleaned.isEmpty()) return null
    if (parseBengaliAndCurrency) {
      cleaned = BengaliFormatters.toAsciiDigits(cleaned)
      cleaned =
        cleaned
          .replace("৳", "")
          .replace("BDT", "", ignoreCase = true)
          .replace("TK", "", ignoreCase = true)
          .replace("টাকা", "")
          .replace(",", "")
          .replace(" ", "")
          .trim()
    } else {
      cleaned = cleaned.replace(",", "").trim()
    }
    if (cleaned.isEmpty()) return null
    val value = cleaned.toDoubleOrNull() ?: return null
    return if (value.isFinite() && value > 0.0) value else null
  }

  fun parseDateToIso(
    raw: String,
    formatOption: CsvDateFormatOption,
    parseBengaliDigits: Boolean,
  ): String? {
    val normalized =
      (if (parseBengaliDigits) BengaliFormatters.toAsciiDigits(raw) else raw)
        .trim()
        .substringBefore("T")
        .substringBefore(" ")
        .trim()
    if (normalized.isEmpty()) return null

    fun buildValidIso(year: Int, month: Int, day: Int): String? {
      if (year !in 1970..2100 || month !in 1..12 || day !in 1..31) return null
      val ym = String.format(Locale.US, "%04d-%02d", year, month)
      val maxDay = BengaliFormatters.daysInMonth(ym)
      if (day > maxDay) return null
      return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    val dashParts = normalized.split("-")
    val slashParts = normalized.split("/")
    val dotParts = normalized.split(".")

    return when (formatOption) {
      CsvDateFormatOption.YYYY_MM_DD -> {
        if (dashParts.size == 3) {
          val y = dashParts[0].toIntOrNull() ?: return null
          val m = dashParts[1].toIntOrNull() ?: return null
          val d = dashParts[2].toIntOrNull() ?: return null
          buildValidIso(y, m, d)
        } else null
      }
      CsvDateFormatOption.DD_MM_YYYY -> {
        val parts = if (dashParts.size == 3) dashParts else if (dotParts.size == 3) dotParts else return null
        val d = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val y = parts[2].toIntOrNull() ?: return null
        buildValidIso(y, m, d)
      }
      CsvDateFormatOption.DD_SLASH_MM_YYYY -> {
        if (slashParts.size == 3) {
          val d = slashParts[0].toIntOrNull() ?: return null
          val m = slashParts[1].toIntOrNull() ?: return null
          val y = slashParts[2].toIntOrNull() ?: return null
          buildValidIso(y, m, d)
        } else null
      }
      CsvDateFormatOption.MM_SLASH_DD_YYYY -> {
        if (slashParts.size == 3) {
          val m = slashParts[0].toIntOrNull() ?: return null
          val d = slashParts[1].toIntOrNull() ?: return null
          val y = slashParts[2].toIntOrNull() ?: return null
          buildValidIso(y, m, d)
        } else null
      }
      CsvDateFormatOption.AUTO -> {
        when {
          dashParts.size == 3 && dashParts[0].length == 4 -> {
            val y = dashParts[0].toIntOrNull() ?: return null
            val m = dashParts[1].toIntOrNull() ?: return null
            val d = dashParts[2].toIntOrNull() ?: return null
            buildValidIso(y, m, d)
          }
          dashParts.size == 3 && dashParts[2].length == 4 -> {
            val a = dashParts[0].toIntOrNull() ?: return null
            val b = dashParts[1].toIntOrNull() ?: return null
            val y = dashParts[2].toIntOrNull() ?: return null
            if (b > 12) buildValidIso(y, a, b) else buildValidIso(y, b, a)
          }
          slashParts.size == 3 && slashParts[0].length == 4 -> {
            val y = slashParts[0].toIntOrNull() ?: return null
            val m = slashParts[1].toIntOrNull() ?: return null
            val d = slashParts[2].toIntOrNull() ?: return null
            buildValidIso(y, m, d)
          }
          slashParts.size == 3 && slashParts[2].length == 4 -> {
            val a = slashParts[0].toIntOrNull() ?: return null
            val b = slashParts[1].toIntOrNull() ?: return null
            val y = slashParts[2].toIntOrNull() ?: return null
            if (b > 12) buildValidIso(y, a, b) else buildValidIso(y, b, a)
          }
          dotParts.size == 3 && dotParts[2].length == 4 -> {
            val d = dotParts[0].toIntOrNull() ?: return null
            val m = dotParts[1].toIntOrNull() ?: return null
            val y = dotParts[2].toIntOrNull() ?: return null
            buildValidIso(y, m, d)
          }
          else -> null
        }
      }
    }
  }

  fun duplicateKey(dateIso: String, name: String, amount: Double): String {
    val cents = kotlin.math.round(amount * 100.0).toLong()
    return "${dateIso.trim()}|${name.trim().lowercase(Locale.US)}|$cents"
  }

  fun buildExistingDuplicateKeys(
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
  ): Set<String> {
    val keys = HashSet<String>(expenses.size + incomes.size + 16)
    expenses.forEach { exp -> keys.add(duplicateKey(exp.dateIso, exp.itemName, exp.amount)) }
    incomes.forEach { inc -> keys.add(duplicateKey(inc.dateIso, inc.sourceName, inc.amount)) }
    return keys
  }

  fun buildImportPlan(
    doc: CsvParseDocument,
    mappings: List<CsvColumnField>,
    options: CsvImportOptions,
    expenseCategories: List<CategoryItem>,
    incomeCategories: List<CategoryItem>,
    existingDuplicateKeys: Set<String>,
    language: AppLanguage,
  ): CsvImportPlan {
    val dateCol = mappings.indexOf(CsvColumnField.DATE)
    val nameCol = mappings.indexOf(CsvColumnField.NAME)
    val amountCol = mappings.indexOf(CsvColumnField.AMOUNT)
    val categoryCol = mappings.indexOf(CsvColumnField.CATEGORY)
    val placeCol = mappings.indexOf(CsvColumnField.PLACE)
    val neededTypeCol = mappings.indexOf(CsvColumnField.NEEDED_TYPE)
    val noteCol = mappings.indexOf(CsvColumnField.NOTE)
    val entryTypeCol = mappings.indexOf(CsvColumnField.ENTRY_TYPE)

    fun cellAt(row: List<String>, col: Int): String =
      if (col in row.indices) row[col].trim() else ""

    fun resolveExpenseCategory(rawCat: String): Pair<CategoryItem?, Boolean> {
      val trimmed = rawCat.trim()
      if (trimmed.isEmpty()) {
        val fallback =
          expenseCategories.firstOrNull {
            (options.defaultExpenseCategoryId > 0L && it.id == options.defaultExpenseCategoryId) ||
              it.key == options.defaultExpenseCategoryKey
          } ?: expenseCategories.firstOrNull { it.key == ExpenseCategory.OTHER.name }
        return fallback to false
      }
      expenseCategories.firstOrNull {
        it.bengaliName.equals(trimmed, ignoreCase = true) ||
          it.englishName.equals(trimmed, ignoreCase = true) ||
          it.key.equals(trimmed, ignoreCase = true)
      }?.let { return it to false }

      val enumMatch = ExpenseCategory.findDefaultMatchOrNull(trimmed)
      if (enumMatch != null) {
        expenseCategories.firstOrNull { it.key == enumMatch.name }?.let { return it to false }
      }

      if (options.createMissingCategories) {
        return null to true
      }
      val fallback =
        expenseCategories.firstOrNull {
          (options.defaultExpenseCategoryId > 0L && it.id == options.defaultExpenseCategoryId) ||
            it.key == options.defaultExpenseCategoryKey
        } ?: expenseCategories.firstOrNull { it.key == ExpenseCategory.OTHER.name }
      return fallback to false
    }

    fun resolveIncomeCategory(rawCat: String): Pair<CategoryItem?, Boolean> {
      val trimmed = rawCat.trim()
      if (trimmed.isEmpty()) {
        val fallback =
          incomeCategories.firstOrNull {
            (options.defaultIncomeCategoryId > 0L && it.id == options.defaultIncomeCategoryId) ||
              it.key == options.defaultIncomeCategoryKey
          } ?: incomeCategories.firstOrNull { it.key == IncomeCategory.OTHER_INCOME.legacyKey }
        return fallback to false
      }
      incomeCategories.firstOrNull {
        it.bengaliName.equals(trimmed, ignoreCase = true) ||
          it.englishName.equals(trimmed, ignoreCase = true) ||
          it.key.equals(trimmed, ignoreCase = true)
      }?.let { return it to false }

      val enumMatch = IncomeCategory.findDefaultMatchOrNull(trimmed)
      if (enumMatch != null) {
        incomeCategories.firstOrNull { it.key == enumMatch.legacyKey }?.let { return it to false }
      }

      if (options.createMissingCategories) {
        return null to true
      }
      val fallback =
        incomeCategories.firstOrNull {
          (options.defaultIncomeCategoryId > 0L && it.id == options.defaultIncomeCategoryId) ||
            it.key == options.defaultIncomeCategoryKey
        } ?: incomeCategories.firstOrNull { it.key == IncomeCategory.OTHER_INCOME.legacyKey }
      return fallback to false
    }

    val seenKeys = HashSet<String>(existingDuplicateKeys)
    val previewRows = mutableListOf<CsvPreviewRow>()
    val expensesToInsert = mutableListOf<ExpenseEntity>()
    val incomesToInsert = mutableListOf<IncomeEntity>()
    val pendingCategoryCreates = linkedMapOf<String, CsvPendingCategoryCreate>()

    var validCount = 0
    var invalidCount = 0
    var duplicateCount = 0
    val baseTime = System.currentTimeMillis()

    for (idx in doc.dataRows.indices) {
      val row = doc.dataRows[idx]
      val firstCell = row.firstOrNull()?.trim().orEmpty()
      if (firstCell.startsWith("---")) {
        break
      }
      val rawDate = cellAt(row, dateCol)
      val rawName = cellAt(row, nameCol)
      val rawAmount = cellAt(row, amountCol)
      val rawCategory = cellAt(row, categoryCol)
      val rawPlace = cellAt(row, placeCol)
      val rawNeededType = cellAt(row, neededTypeCol)
      val rawNote = cellAt(row, noteCol)
      val rawEntryType = cellAt(row, entryTypeCol)

      val parsedDateIso = parseDateToIso(rawDate, options.dateFormat, options.parseBengaliDigitsAndCurrency)
      val parsedAmount = parseAmount(rawAmount, options.parseBengaliDigitsAndCurrency)

      // Determine whether row is Income or Expense
      val isIncome =
        if (entryTypeCol >= 0 && rawEntryType.isNotBlank()) {
          isIncomeToken(rawEntryType)
        } else {
          // Support roundtrip of CsvExporter where "আয়" / "Income" is placed in the 5th column (Type / ধরন)
          isIncomeToken(rawNeededType)
        }

      val isNeeded =
        if (isIncome) {
          true
        } else if (rawNeededType.isBlank()) {
          true
        } else {
          val lower = rawNeededType.lowercase(Locale.US)
          !(lower.contains("অপ্রয়োজন") ||
            lower.contains("not needed") ||
            lower.contains("unneeded") ||
            lower == "no" ||
            lower == "false" ||
            lower == "0")
        }

      val (matchedCat, willCreateCat) =
        if (isIncome) resolveIncomeCategory(rawCategory) else resolveExpenseCategory(rawCategory)

      val resolvedCategoryLabel =
        when {
          willCreateCat -> rawCategory
          matchedCat != null -> matchedCat.label(language)
          else ->
            if (isIncome) {
              CategoryCatalog.resolveForIncome(0L, options.defaultIncomeCategoryKey, incomeCategories)
                .label(language)
            } else {
              CategoryCatalog.resolveForExpense(0L, options.defaultExpenseCategoryKey, expenseCategories)
                .label(language)
            }
        }

      val resolvedName = rawName.ifBlank { resolvedCategoryLabel.takeIf { nameCol < 0 } ?: "" }
      val dateError = parsedDateIso == null
      val amountError = parsedAmount == null
      val nameError = resolvedName.isBlank()

      val isValid = !dateError && !amountError && !nameError
      val dupKey =
        if (isValid) duplicateKey(parsedDateIso!!, resolvedName, parsedAmount!!) else null
      val isDuplicate =
        isValid && options.skipDuplicates && dupKey != null && dupKey in seenKeys

      if (!isValid) {
        invalidCount++
      } else {
        validCount++
        if (isDuplicate) {
          duplicateCount++
        } else {
          if (dupKey != null) seenKeys.add(dupKey)
          if (willCreateCat && rawCategory.isNotBlank()) {
            val createKey = "${if (isIncome) "inc" else "exp"}|${rawCategory.lowercase()}"
            pendingCategoryCreates.putIfAbsent(
              createKey,
              CsvPendingCategoryCreate(name = rawCategory, isIncome = isIncome),
            )
          }

          val rowTimestamp = baseTime + idx
          if (isIncome) {
            incomesToInsert.add(
              IncomeEntity(
                amount = parsedAmount!!,
                sourceName = resolvedName,
                category =
                  if (willCreateCat) rawCategory
                  else (matchedCat?.key ?: options.defaultIncomeCategoryKey),
                categoryId = if (willCreateCat) 0L else (matchedCat?.id ?: 0L),
                note = rawNote,
                dateIso = parsedDateIso!!,
                yearMonth = BengaliFormatters.yearMonthFromDate(parsedDateIso),
                createdAt = rowTimestamp,
              )
            )
          } else {
            expensesToInsert.add(
              ExpenseEntity(
                amount = parsedAmount!!,
                itemName = resolvedName,
                category =
                  if (willCreateCat) rawCategory
                  else (matchedCat?.key ?: options.defaultExpenseCategoryKey),
                categoryId = if (willCreateCat) 0L else (matchedCat?.id ?: 0L),
                place = rawPlace,
                note = rawNote,
                dateIso = parsedDateIso!!,
                yearMonth = BengaliFormatters.yearMonthFromDate(parsedDateIso),
                isNeeded = isNeeded,
                createdAt = rowTimestamp,
              )
            )
          }
        }
      }

      if (previewRows.size < 20) {
        previewRows.add(
          CsvPreviewRow(
            rowNumber = idx + 1,
            rawCells = row,
            parsedDateIso = parsedDateIso,
            parsedName = resolvedName.ifBlank { rawName },
            parsedAmount = parsedAmount,
            parsedCategoryLabel = resolvedCategoryLabel,
            parsedPlace = rawPlace,
            parsedNote = rawNote,
            isNeeded = isNeeded,
            isIncome = isIncome,
            dateError = dateError,
            nameError = nameError,
            amountError = amountError,
            isDuplicate = isDuplicate,
            isWillCreateCategory = willCreateCat,
          )
        )
      }
    }

    return CsvImportPlan(
      totalRows = doc.dataRows.size,
      validCount = validCount,
      invalidCount = invalidCount,
      duplicateCount = duplicateCount,
      willImportCount = expensesToInsert.size + incomesToInsert.size,
      previewRows = previewRows,
      expensesToInsert = expensesToInsert,
      incomesToInsert = incomesToInsert,
      newCategories = pendingCategoryCreates.values.toList(),
    )
  }

  private fun isIncomeToken(raw: String): Boolean {
    val norm = raw.trim().lowercase(Locale.US)
    return norm == "আয়" ||
      norm == "income" ||
      norm == "credit" ||
      norm == "earning"
  }
}
