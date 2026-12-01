package com.example

import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.ui.theme.AppLanguage
import com.example.util.BengaliFormatters
import com.example.util.CsvExporter
import com.example.util.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BengaliFormattersTest {

  @Test
  fun `formatTaka supports both Bengali and English digits with Taka symbol`() {
    assertEquals("৳ ২৫০", BengaliFormatters.formatTaka(250.0, language = AppLanguage.BENGALI))
    assertEquals("৳ ১২,৫০০", BengaliFormatters.formatTaka(12500.0, language = AppLanguage.BENGALI))
    assertEquals("৳ ১,২৫,০০০", BengaliFormatters.formatTaka(125000.0, language = AppLanguage.BENGALI))
    assertEquals("৳ ৪৫.৫", BengaliFormatters.formatTaka(45.5, language = AppLanguage.BENGALI))

    assertEquals("৳ 250", BengaliFormatters.formatTaka(250.0, language = AppLanguage.ENGLISH))
    assertEquals("৳ 1,25,000", BengaliFormatters.formatTaka(125000.0, language = AppLanguage.ENGLISH))
  }

  @Test
  fun `parseAmountInput supports both Bengali and ASCII digits`() {
    assertEquals(350.0, BengaliFormatters.parseAmountInput("৩৫০")!!, 0.01)
    assertEquals(1200.5, BengaliFormatters.parseAmountInput("1200.5")!!, 0.01)
  }

  @Test
  fun `formatBengaliMonthYear renders month and year in selected language`() {
    assertEquals("নভেম্বর ২০২৬", BengaliFormatters.formatBengaliMonthYear("2026-11", AppLanguage.BENGALI))
    assertEquals("November 2026", BengaliFormatters.formatBengaliMonthYear("2026-11", AppLanguage.ENGLISH))
  }

  @Test
  fun `backupFileName csvFileName and daysBetweenDates compute expected values`() {
    assertEquals("hisab-backup-2026-11-17.json", BengaliFormatters.backupFileName("2026-11-17"))
    assertEquals("hisab-expenses-2026-11-17.csv", BengaliFormatters.csvFileName("2026-11-17"))
    assertEquals(7, BengaliFormatters.daysBetweenDates("2026-11-10", "2026-11-17"))
    assertEquals(0, BengaliFormatters.daysBetweenDates("2026-11-17", "2026-11-17"))
  }

  @Test
  fun `PinHasher hashes and verifies 4-digit PINs securely`() {
    val hash = PinHasher.hashPin("4829")
    assertTrue(PinHasher.verifyPin("4829", hash))
    assertFalse(PinHasher.verifyPin("4820", hash))
    assertFalse(PinHasher.verifyPin("482", hash))
  }

  @Test
  fun `CsvExporter formats Bengali and English rows with proper comma and quote escaping`() {
    val expense =
      ExpenseEntity(
        amount = 120.0,
        itemName = "ডিম, ১ হালি",
        category = ExpenseCategory.GROCERIES.name,
        place = "\"সুপার\" শপ",
        note = "সকালের বাজার",
        dateIso = "2026-11-17",
        yearMonth = "2026-11",
        isNeeded = true,
      )
    val csvEn = CsvExporter.exportExpensesToCsv(listOf(expense), AppLanguage.ENGLISH)
    assertTrue(csvEn.startsWith("\uFEFFDate,Expense Name,Category,Place / Route,Type,Amount (BDT),Note"))
    assertTrue(csvEn.contains("\"ডিম, ১ হালি\""))
    assertTrue(csvEn.contains("\"\"\"সুপার\"\" শপ\""))
    assertTrue(csvEn.contains(",Needed,120,"))

    val csvBn = CsvExporter.exportExpensesToCsv(listOf(expense), AppLanguage.BENGALI)
    assertTrue(csvBn.contains(",প্রয়োজনীয়,120,"))
  }

  @Test
  fun `date range helpers compute week start shifted days and formatted labels accurately`() {
    assertEquals("2026-11-11", BengaliFormatters.shiftDaysIso("2026-11-17", -6))
    assertEquals("2026-10-19", BengaliFormatters.shiftDaysIso("2026-11-17", -29))
    // 2026-11-17 is Tuesday -> Sunday start is 2026-11-15
    assertEquals("2026-11-15", BengaliFormatters.startOfWeekIso("2026-11-17"))
    assertEquals("2026-11-01", BengaliFormatters.startOfMonthIso("2026-11"))
    assertEquals("2026-11-30", BengaliFormatters.endOfMonthIso("2026-11"))
    assertEquals(
      "১১ নভে – ১৭ নভে",
      BengaliFormatters.formatShortDateRange("2026-11-11", "2026-11-17", AppLanguage.BENGALI),
    )
    assertEquals(
      "11 Nov – 17 Nov",
      BengaliFormatters.formatShortDateRange("2026-11-11", "2026-11-17", AppLanguage.ENGLISH),
    )
  }
}
