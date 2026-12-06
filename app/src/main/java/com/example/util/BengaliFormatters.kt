package com.example.util

import com.example.ui.theme.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object BengaliFormatters {

  private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

  private val bengaliMonths =
    arrayOf(
      "জানুয়ারি",
      "ফেব্রুয়ারি",
      "মার্চ",
      "এপ্রিল",
      "মে",
      "জুন",
      "জুলাই",
      "আগস্ট",
      "সেপ্টেম্বর",
      "অক্টোবর",
      "নভেম্বর",
      "ডিসেম্বর",
    )

  private val englishMonths =
    arrayOf(
      "January",
      "February",
      "March",
      "April",
      "May",
      "June",
      "July",
      "August",
      "September",
      "October",
      "November",
      "December",
    )

  private val bengaliMonthsShort =
    arrayOf(
      "জানু",
      "ফেব",
      "মার্চ",
      "এপ্রি",
      "মে",
      "জুন",
      "জুলাই",
      "আগ",
      "সেপ্টে",
      "অক্টো",
      "নভে",
      "ডিসে",
    )

  private val englishMonthsShort =
    arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

  private val bengaliWeekdays =
    mapOf(
      Calendar.SATURDAY to "শনিবার",
      Calendar.SUNDAY to "রবিবার",
      Calendar.MONDAY to "সোমবার",
      Calendar.TUESDAY to "মঙ্গলবার",
      Calendar.WEDNESDAY to "বুধবার",
      Calendar.THURSDAY to "বৃহস্পতিবার",
      Calendar.FRIDAY to "শুক্রবার",
    )

  private val englishWeekdaysShort =
    mapOf(
      Calendar.SATURDAY to "Sat",
      Calendar.SUNDAY to "Sun",
      Calendar.MONDAY to "Mon",
      Calendar.TUESDAY to "Tue",
      Calendar.WEDNESDAY to "Wed",
      Calendar.THURSDAY to "Thu",
      Calendar.FRIDAY to "Fri",
    )

  fun toBengaliDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        sb.append(bengaliDigits[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun formatDigits(input: String, language: AppLanguage = AppLanguage.BENGALI): String =
    if (language == AppLanguage.ENGLISH) toAsciiDigits(input) else toBengaliDigits(input)

  fun toBengaliInt(value: Int): String = toBengaliDigits(value.toString())

  fun formatInt(value: Int, language: AppLanguage = AppLanguage.BENGALI): String =
    formatDigits(value.toString(), language)

  fun toAsciiDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      val idx = bengaliDigits.indexOf(ch)
      if (idx >= 0) {
        sb.append(('0'.code + idx).toChar())
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun parseAmountInput(raw: String): Double? {
    val ascii = toAsciiDigits(raw).trim()
    if (ascii.isEmpty()) return null
    return ascii.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
  }

  fun sanitizeNumericInput(raw: String): String {
    val ascii = toAsciiDigits(raw)
    val sb = StringBuilder()
    var dotSeen = false
    var decimals = 0
    for (ch in ascii) {
      if (ch in '0'..'9') {
        if (dotSeen) {
          if (decimals < 2) {
            sb.append(ch)
            decimals++
          }
        } else {
          sb.append(ch)
        }
      } else if (ch == '.' && !dotSeen) {
        if (sb.isEmpty()) sb.append('0')
        sb.append('.')
        dotSeen = true
      }
    }
    return sb.toString()
  }

  fun formatTaka(
    amount: Double,
    includeSymbol: Boolean = true,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val isNegative = amount < 0
    val absVal = kotlin.math.abs(amount)
    val roundedLong = kotlin.math.round(absVal * 100.0).toLong()
    val whole = roundedLong / 100L
    val fraction = (roundedLong % 100L).toInt()

    val groupedWhole = formatIndianGrouping(whole)
    val formattedNumber =
      if (fraction == 0) {
        groupedWhole
      } else {
        val fracStr = fraction.toString().padStart(2, '0').trimEnd('0')
        "$groupedWhole.$fracStr"
      }

    val localizedNumber = formatDigits(formattedNumber, language)
    val prefix = buildString {
      if (isNegative) append('-')
      if (includeSymbol) append("৳ ")
    }
    return "$prefix$localizedNumber"
  }

  private fun formatIndianGrouping(number: Long): String {
    val s = number.toString()
    if (s.length <= 3) return s
    val lastThree = s.substring(s.length - 3)
    val rest = s.substring(0, s.length - 3)
    val sb = StringBuilder()
    var count = 0
    for (i in rest.length - 1 downTo 0) {
      sb.append(rest[i])
      count++
      if (count == 2 && i != 0) {
        sb.append(',')
        count = 0
      }
    }
    return sb.reverse().toString() + "," + lastThree
  }

  fun currentDateIso(): String {
    val cal = Calendar.getInstance()
    return calendarToIsoDate(cal)
  }

  fun yesterdayDateIso(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -1)
    return calendarToIsoDate(cal)
  }

  fun currentYearMonth(): String = currentDateIso().substring(0, 7)

  fun yearMonthFromDate(dateIso: String): String =
    if (dateIso.length >= 7) dateIso.substring(0, 7) else currentYearMonth()

  fun millisToDateIso(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
    return sdf.format(java.util.Date(millis))
  }

  fun dateIsoToUtcMillis(dateIso: String): Long {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
    return sdf.parse(dateIso)?.time ?: System.currentTimeMillis()
  }

  private fun calendarToIsoDate(cal: Calendar): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
  }

  fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
    val parts = yearMonth.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return currentYearMonth()
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, y)
    cal.set(Calendar.MONTH, m)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, deltaMonths)
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
  }

  fun daysInMonth(yearMonth: String): Int {
    val parts = yearMonth.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, y)
    cal.set(Calendar.MONTH, m)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun remainingDaysInMonth(yearMonth: String, todayIso: String = currentDateIso()): Int {
    val totalDays = daysInMonth(yearMonth)
    val currentYm = yearMonthFromDate(todayIso)
    return when {
      yearMonth == currentYm -> {
        val currentDay = todayIso.takeLast(2).toIntOrNull()?.coerceIn(1, totalDays) ?: 1
        (totalDays - currentDay + 1).coerceAtLeast(1)
      }
      yearMonth > currentYm -> totalDays
      else -> 0
    }
  }

  fun formatBengaliDate(
    dateIso: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val parts = dateIso.split("-")
    if (parts.size != 3) return formatDigits(dateIso, language)
    val y = parts[0].toIntOrNull() ?: return formatDigits(dateIso, language)
    val m = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
    val d = (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31)
    val cal = Calendar.getInstance()
    cal.set(y, m - 1, d)
    return if (language == AppLanguage.ENGLISH) {
      val weekday = englishWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
      val monthName = englishMonthsShort[m - 1]
      "$weekday, $d $monthName $y"
    } else {
      val weekday = bengaliWeekdays[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
      val monthName = bengaliMonths[m - 1]
      "$weekday, ${toBengaliInt(d)} $monthName ${toBengaliInt(y)}"
    }
  }

  fun formatBengaliShortDate(
    dateIso: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val parts = dateIso.split("-")
    if (parts.size != 3) return formatDigits(dateIso, language)
    val m = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
    val d = (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31)
    return if (language == AppLanguage.ENGLISH) {
      "$d ${englishMonthsShort[m - 1]}"
    } else {
      "${toBengaliInt(d)} ${bengaliMonthsShort[m - 1]}"
    }
  }

  fun formatBengaliMonthYear(
    yearMonth: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val parts = yearMonth.split("-")
    if (parts.size != 2) return formatDigits(yearMonth, language)
    val y = parts[0].toIntOrNull() ?: return formatDigits(yearMonth, language)
    val m = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
    return if (language == AppLanguage.ENGLISH) {
      "${englishMonths[m - 1]} $y"
    } else {
      "${bengaliMonths[m - 1]} ${toBengaliInt(y)}"
    }
  }

  fun formatMonthShort(
    yearMonth: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val parts = yearMonth.split("-")
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
    return if (language == AppLanguage.ENGLISH) englishMonthsShort[m - 1]
    else bengaliMonthsShort[m - 1]
  }

  fun formatPercentBengali(
    ratio: Float,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val pct = kotlin.math.round(ratio * 100f).toInt()
    return "${formatInt(pct, language)}%"
  }

  fun backupFileName(dateIso: String = currentDateIso()): String = "hisab-backup-$dateIso.json"

  fun csvFileName(dateIso: String = currentDateIso()): String = "hisab-expenses-$dateIso.csv"

  fun daysBetweenDates(fromDateIso: String, toDateIso: String): Int {
    val fromMillis = dateIsoToUtcMillis(fromDateIso)
    val toMillis = dateIsoToUtcMillis(toDateIso)
    val diffMillis = toMillis - fromMillis
    return (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
  }

  fun shiftDaysIso(dateIso: String, deltaDays: Int): String {
    val parts = dateIso.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return dateIso
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val cal = Calendar.getInstance()
    cal.set(y, m, d)
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    return calendarToIsoDate(cal)
  }

  fun startOfWeekIso(dateIso: String, firstDayOfWeek: Int = Calendar.SUNDAY): String {
    val parts = dateIso.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return dateIso
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val cal = Calendar.getInstance()
    cal.set(y, m, d)
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val daysBack = (currentDow - firstDayOfWeek + 7) % 7
    cal.add(Calendar.DAY_OF_MONTH, -daysBack)
    return calendarToIsoDate(cal)
  }

  fun startOfMonthIso(yearMonth: String): String = "$yearMonth-01"

  fun endOfMonthIso(yearMonth: String): String {
    val lastDay = daysInMonth(yearMonth).toString().padStart(2, '0')
    return "$yearMonth-$lastDay"
  }

  fun formatShortDateRange(
    startIso: String,
    endIso: String,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    if (startIso.isBlank() || endIso.isBlank()) return ""
    val startLabel = formatBengaliShortDate(startIso, language)
    if (startIso == endIso) return startLabel
    val endLabel = formatBengaliShortDate(endIso, language)
    return "$startLabel – $endLabel"
  }

  fun formatTakaMasked(
    amount: Double,
    hideBalance: Boolean,
    includeSymbol: Boolean = true,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    if (hideBalance) {
      return if (includeSymbol) "৳ ••••" else "••••"
    }
    return formatTaka(amount, includeSymbol = includeSymbol, language = language)
  }

  fun formatDayMonthFull(
    dateIso: String,
    includeYear: Boolean = false,
    language: AppLanguage = AppLanguage.BENGALI,
  ): String {
    val parts = dateIso.split("-")
    if (parts.size != 3) return formatDigits(dateIso, language)
    val y = parts[0].toIntOrNull() ?: return formatDigits(dateIso, language)
    val m = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
    val d = (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31)
    return if (language == AppLanguage.ENGLISH) {
      val base = "$d ${englishMonthsShort[m - 1]}"
      if (includeYear) "$base $y" else base
    } else {
      val base = "${toBengaliInt(d)} ${bengaliMonths[m - 1]}"
      if (includeYear) "$base ${toBengaliInt(y)}" else base
    }
  }

  fun clampDayInYearMonth(yearMonth: String, day: Int): String {
    val maxDay = daysInMonth(yearMonth)
    val clamped = day.coerceIn(1, maxDay)
    return "$yearMonth-${clamped.toString().padStart(2, '0')}"
  }

  fun bengaliWeekdayName(calendarDayOfWeek: Int, language: AppLanguage = AppLanguage.BENGALI): String {
    return if (language == AppLanguage.ENGLISH) {
      when (calendarDayOfWeek) {
        Calendar.SATURDAY -> "Saturday"
        Calendar.SUNDAY -> "Sunday"
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        else -> "Friday"
      }
    } else {
      bengaliWeekdays[calendarDayOfWeek] ?: ""
    }
  }
}
