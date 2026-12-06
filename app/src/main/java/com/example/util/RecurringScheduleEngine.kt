package com.example.util

import com.example.data.RecurringFrequency
import com.example.data.RecurringRuleEntity
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object RecurringScheduleEngine {
  private const val MAX_GENERATION_STEPS = 2000

  private fun dhakaCalendar(): Calendar =
    Calendar.getInstance(TimeZone.getTimeZone(ReminderNotificationHelper.DHAKA_TZ_ID), Locale.US)

  private fun parseIso(dateIso: String): Triple<Int, Int, Int>? {
    val parts = dateIso.trim().split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull()?.coerceIn(1, 12) ?: return null
    val d = parts[2].toIntOrNull()?.coerceIn(1, 31) ?: return null
    return Triple(y, m, d)
  }

  private fun formatIso(year: Int, month1Based: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day)

  fun maxDayOfMonth(year: Int, month1Based: Int): Int {
    val cal = dhakaCalendar()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun allOccurrencesInRange(
    rule: RecurringRuleEntity,
    upToDateIso: String,
    limit: Int = MAX_GENERATION_STEPS,
  ): List<String> {
    val endCap =
      rule.endDateIso?.takeIf { it.length == 10 && it < upToDateIso } ?: upToDateIso
    if (rule.startDateIso.length != 10 || endCap.length != 10) return emptyList()
    if (endCap < rule.startDateIso) return emptyList()

    val startParts = parseIso(rule.startDateIso) ?: return emptyList()
    val results = mutableListOf<String>()

    when (rule.frequencyEnum) {
      RecurringFrequency.DAILY -> {
        val cal = dhakaCalendar().apply {
          set(startParts.first, startParts.second - 1, startParts.third, 0, 0, 0)
          set(Calendar.MILLISECOND, 0)
        }
        var count = 0
        while (count < limit) {
          val iso =
            formatIso(
              cal.get(Calendar.YEAR),
              cal.get(Calendar.MONTH) + 1,
              cal.get(Calendar.DAY_OF_MONTH),
            )
          if (iso > endCap) break
          if (iso >= rule.startDateIso) {
            results.add(iso)
          }
          cal.add(Calendar.DAY_OF_MONTH, 1)
          count++
        }
      }

      RecurringFrequency.WEEKLY -> {
        val targetDow = rule.weekday.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
        val cal = dhakaCalendar().apply {
          set(startParts.first, startParts.second - 1, startParts.third, 0, 0, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        val delta = (targetDow - currentDow + 7) % 7
        if (delta > 0) {
          cal.add(Calendar.DAY_OF_MONTH, delta)
        }
        var count = 0
        while (count < limit) {
          val iso =
            formatIso(
              cal.get(Calendar.YEAR),
              cal.get(Calendar.MONTH) + 1,
              cal.get(Calendar.DAY_OF_MONTH),
            )
          if (iso > endCap) break
          if (iso >= rule.startDateIso) {
            results.add(iso)
          }
          cal.add(Calendar.DAY_OF_MONTH, 7)
          count++
        }
      }

      RecurringFrequency.MONTHLY -> {
        var year = startParts.first
        var month1 = startParts.second
        val targetDay = rule.dayOfMonth.coerceIn(1, 31)
        var count = 0
        while (count < limit) {
          val day = targetDay.coerceAtMost(maxDayOfMonth(year, month1))
          val iso = formatIso(year, month1, day)
          if (iso > endCap) break
          if (iso >= rule.startDateIso) {
            results.add(iso)
          }
          month1++
          if (month1 > 12) {
            month1 = 1
            year++
          }
          count++
        }
      }

      RecurringFrequency.YEARLY -> {
        var year = startParts.first
        val targetMonth1 = rule.monthOfYear.coerceIn(1, 12)
        val targetDay = rule.dayOfMonth.coerceIn(1, 31)
        var count = 0
        while (count < limit) {
          val day = targetDay.coerceAtMost(maxDayOfMonth(year, targetMonth1))
          val iso = formatIso(year, targetMonth1, day)
          if (iso > endCap) break
          if (iso >= rule.startDateIso) {
            results.add(iso)
          }
          year++
          count++
        }
      }
    }

    return results
  }

  fun dueDatesUpTo(rule: RecurringRuleEntity, upToDateIso: String): List<String> {
    if (rule.isPaused) return emptyList()
    val lastProcessed = rule.lastProcessedDateIso?.takeIf { it.length == 10 }
    return allOccurrencesInRange(rule, upToDateIso).filter { dateIso ->
      lastProcessed == null || dateIso > lastProcessed
    }
  }

  fun nextDueDateAfter(rule: RecurringRuleEntity, fromDateIso: String): String? {
    if (rule.startDateIso.length != 10 || fromDateIso.length != 10) return null
    val startParts = parseIso(rule.startDateIso) ?: return null
    val lastProcessed = rule.lastProcessedDateIso?.takeIf { it.length == 10 }
    val endLimit = rule.endDateIso?.takeIf { it.length == 10 }
    if (endLimit != null && endLimit < fromDateIso) return null

    fun isEligible(iso: String): Boolean {
      if (iso < rule.startDateIso) return false
      if (iso < fromDateIso) return false
      if (lastProcessed != null && iso <= lastProcessed) return false
      return true
    }

    return when (rule.frequencyEnum) {
      RecurringFrequency.DAILY -> {
        val cal = dhakaCalendar().apply {
          set(startParts.first, startParts.second - 1, startParts.third, 0, 0, 0)
          set(Calendar.MILLISECOND, 0)
        }
        repeat(MAX_GENERATION_STEPS) {
          val iso =
            formatIso(
              cal.get(Calendar.YEAR),
              cal.get(Calendar.MONTH) + 1,
              cal.get(Calendar.DAY_OF_MONTH),
            )
          if (endLimit != null && iso > endLimit) return null
          if (isEligible(iso)) return iso
          cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        null
      }

      RecurringFrequency.WEEKLY -> {
        val targetDow = rule.weekday.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
        val cal = dhakaCalendar().apply {
          set(startParts.first, startParts.second - 1, startParts.third, 0, 0, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val delta = (targetDow - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
        if (delta > 0) cal.add(Calendar.DAY_OF_MONTH, delta)
        repeat(MAX_GENERATION_STEPS) {
          val iso =
            formatIso(
              cal.get(Calendar.YEAR),
              cal.get(Calendar.MONTH) + 1,
              cal.get(Calendar.DAY_OF_MONTH),
            )
          if (endLimit != null && iso > endLimit) return null
          if (isEligible(iso)) return iso
          cal.add(Calendar.DAY_OF_MONTH, 7)
        }
        null
      }

      RecurringFrequency.MONTHLY -> {
        var year = startParts.first
        var month1 = startParts.second
        val targetDay = rule.dayOfMonth.coerceIn(1, 31)
        repeat(MAX_GENERATION_STEPS) {
          val day = targetDay.coerceAtMost(maxDayOfMonth(year, month1))
          val iso = formatIso(year, month1, day)
          if (endLimit != null && iso > endLimit) return null
          if (isEligible(iso)) return iso
          month1++
          if (month1 > 12) {
            month1 = 1
            year++
          }
        }
        null
      }

      RecurringFrequency.YEARLY -> {
        var year = startParts.first
        val targetMonth1 = rule.monthOfYear.coerceIn(1, 12)
        val targetDay = rule.dayOfMonth.coerceIn(1, 31)
        repeat(MAX_GENERATION_STEPS) {
          val day = targetDay.coerceAtMost(maxDayOfMonth(year, targetMonth1))
          val iso = formatIso(year, targetMonth1, day)
          if (endLimit != null && iso > endLimit) return null
          if (isEligible(iso)) return iso
          year++
        }
        null
      }
    }
  }

  fun upcomingReminderDueDate(rule: RecurringRuleEntity, todayIso: String): String? {
    if (rule.isPaused || rule.remindDaysBefore < 0) return null
    val nextDue = nextDueDateAfter(rule, todayIso) ?: return null
    if (rule.lastRemindedDueDateIso == nextDue) return null
    val daysUntil = BengaliFormatters.daysBetweenDates(todayIso, nextDue)
    return if (daysUntil == rule.remindDaysBefore) nextDue else null
  }
}
