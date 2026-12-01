package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.TodoItemEntity
import com.example.receiver.TaskReminderReceiver
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object TaskReminderScheduler {
  const val EXTRA_TASK_ID = "extra_task_id"
  const val EXTRA_IS_SNOOZE = "extra_is_snooze"

  fun computeTriggerMillis(
    dateIso: String,
    timeHm: String,
    timeZone: TimeZone = TimeZone.getTimeZone(ReminderNotificationHelper.DHAKA_TZ_ID),
  ): Long? {
    val dateParts = dateIso.split("-")
    val timeParts = timeHm.split(":")
    val year = dateParts.getOrNull(0)?.toIntOrNull() ?: return null
    val month = (dateParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val day = dateParts.getOrNull(2)?.toIntOrNull() ?: 1
    val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: return null
    val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
    if (hour !in 0..23 || minute !in 0..59) return null

    val cal =
      Calendar.getInstance(timeZone, Locale.US).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return cal.timeInMillis
  }

  fun scheduleTaskReminder(context: Context, item: TodoItemEntity) {
    if (item.id <= 0L || item.isDone || !item.hasReminder) {
      cancelTaskReminder(context, item.id)
      return
    }
    val dateIso = item.reminderDateIso ?: return
    val timeHm = item.reminderTime ?: return
    val triggerAt = computeTriggerMillis(dateIso, timeHm) ?: return
    val now = System.currentTimeMillis()
    if (triggerAt <= now) {
      return
    }

    val pending = buildTaskPendingIntent(context, item.id, isSnooze = false)
    scheduleAlarmAt(context, triggerAt, pending)
  }

  fun scheduleSnoozedTaskReminder(
    context: Context,
    itemId: Long,
    triggerAtMillis: Long,
  ) {
    if (itemId <= 0L) return
    val pending = buildTaskPendingIntent(context, itemId, isSnooze = true)
    scheduleAlarmAt(context, triggerAtMillis, pending)
  }

  fun cancelSnoozedTaskReminder(context: Context, itemId: Long) {
    if (itemId <= 0L) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = buildTaskPendingIntent(context, itemId, isSnooze = true)
    runCatching { alarmManager.cancel(pending) }
    pending.cancel()
  }

  fun cancelTaskReminder(context: Context, itemId: Long) {
    if (itemId <= 0L) return
    ReminderNotificationHelper.cancelReminderNotification(context, itemId)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = buildTaskPendingIntent(context, itemId, isSnooze = false)
    runCatching { alarmManager.cancel(pending) }
    pending.cancel()
    cancelSnoozedTaskReminder(context, itemId)
  }

  fun rescheduleAllTaskReminders(context: Context, items: List<TodoItemEntity>) {
    items.forEach { item ->
      if (item.isDone || !item.hasReminder) {
        cancelTaskReminder(context, item.id)
      } else {
        scheduleTaskReminder(context, item)
      }
    }
  }

  private fun buildTaskPendingIntent(
    context: Context,
    itemId: Long,
    isSnooze: Boolean,
  ): PendingIntent {
    val intent =
      Intent(context, TaskReminderReceiver::class.java).apply {
        putExtra(EXTRA_TASK_ID, itemId)
        putExtra(EXTRA_IS_SNOOZE, isSnooze)
      }
    val reqCode =
      if (isSnooze) {
        35_000 + (abs(itemId) % 5_000L).toInt()
      } else {
        30_000 + (abs(itemId) % 5_000L).toInt()
      }
    return PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun scheduleAlarmAt(
    context: Context,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    try {
      val canExact = ReminderNotificationHelper.canScheduleExactAlarms(context)
      if (canExact) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      } else {
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
    } catch (_: SecurityException) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        runCatching {
          alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
          )
        }
      }
    }
  }
}
