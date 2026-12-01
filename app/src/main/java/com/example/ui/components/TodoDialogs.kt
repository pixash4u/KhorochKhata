package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ReminderRepeat
import com.example.data.TodoItemEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.util.BengaliFormatters
import com.example.util.ReminderNotificationHelper
import java.util.Locale

@Composable
fun TodoEditorDialog(
  editingItem: TodoItemEntity?,
  onDismiss: () -> Unit,
  onSave: (
    editingId: Long?,
    title: String,
    note: String,
    reminderDateIso: String?,
    reminderTime: String?,
    repeat: ReminderRepeat,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  var title by rememberSaveable(editingItem?.id) {
    mutableStateOf(editingItem?.title.orEmpty())
  }
  var note by rememberSaveable(editingItem?.id) {
    mutableStateOf(editingItem?.note.orEmpty())
  }
  var reminderDateIso by rememberSaveable(editingItem?.id) {
    mutableStateOf(editingItem?.reminderDateIso)
  }
  var reminderTime by rememberSaveable(editingItem?.id) {
    mutableStateOf(editingItem?.reminderTime)
  }
  var repeatKey by rememberSaveable(editingItem?.id) {
    mutableStateOf((editingItem?.repeatEnum ?: ReminderRepeat.NONE).key)
  }
  var showTitleError by remember { mutableStateOf(false) }
  var showReminderPicker by remember { mutableStateOf(false) }

  val currentRepeat = ReminderRepeat.fromKey(repeatKey)
  val hasReminder = !reminderDateIso.isNullOrBlank() && !reminderTime.isNullOrBlank()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (editingItem == null) strings.todoNewTitle else strings.todoEditTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            if (it.isNotBlank()) showTitleError = false
          },
          label = { Text(strings.todoTitleLabel) },
          isError = showTitleError,
          supportingText =
            if (showTitleError) {
              { Text(strings.todoTitleError, color = MaterialTheme.colorScheme.error) }
            } else null,
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("todo_title_input"),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.todoNoteLabel) },
          placeholder = { Text(strings.todoNotePlaceholder) },
          maxLines = 3,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("todo_note_input"),
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                if (hasReminder) Icons.Rounded.NotificationsActive
                else Icons.Rounded.NotificationsOff,
              contentDescription = null,
              tint =
                if (hasReminder) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (hasReminder) {
                    val d = BengaliFormatters.formatBengaliShortDate(reminderDateIso!!, lang)
                    val t = ReminderNotificationHelper.formatTimeLabel(reminderTime!!, lang)
                    val rep =
                      if (currentRepeat != ReminderRepeat.NONE) " • ${currentRepeat.label(lang)}"
                      else ""
                    "$d • $t$rep"
                  } else {
                    strings.todoReminderDialogTitle
                  },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (hasReminder) FontWeight.SemiBold else FontWeight.Normal,
                color =
                  if (hasReminder) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (hasReminder) {
              IconButton(
                onClick = {
                  reminderDateIso = null
                  reminderTime = null
                  repeatKey = ReminderRepeat.NONE.key
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("todo_editor_clear_reminder_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = strings.todoClearReminderButton,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            FilledTonalButton(
              onClick = { showReminderPicker = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("todo_editor_reminder_btn"),
            ) {
              Text(
                text = if (hasReminder) strings.editAction else strings.todoSaveReminderButton,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isBlank()) {
            showTitleError = true
            return@Button
          }
          onSave(
            editingItem?.id,
            title.trim(),
            note.trim(),
            reminderDateIso?.takeIf { it.isNotBlank() },
            reminderTime?.takeIf { it.isNotBlank() },
            if (hasReminder) currentRepeat else ReminderRepeat.NONE,
          )
        },
        modifier = Modifier.testTag("todo_editor_save_btn"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("todo_editor_cancel_btn"),
      ) {
        Text(strings.cancelAction)
      }
    },
  )

  if (showReminderPicker) {
    ReminderPickerDialog(
      initialDateIso = reminderDateIso,
      initialTimeHm = reminderTime,
      initialRepeat = currentRepeat,
      hasExistingReminder = hasReminder,
      onDismiss = { showReminderPicker = false },
      onClearReminder = {
        reminderDateIso = null
        reminderTime = null
        repeatKey = ReminderRepeat.NONE.key
        showReminderPicker = false
      },
      onSaveReminder = { pickedDate, pickedTime, pickedRepeat ->
        reminderDateIso = pickedDate
        reminderTime = pickedTime
        repeatKey = pickedRepeat.key
        showReminderPicker = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderPickerDialog(
  initialDateIso: String?,
  initialTimeHm: String?,
  initialRepeat: ReminderRepeat,
  hasExistingReminder: Boolean,
  onDismiss: () -> Unit,
  onClearReminder: () -> Unit,
  onSaveReminder: (dateIso: String, timeHm: String, repeat: ReminderRepeat) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val (todayDhaka, _) = remember { ReminderNotificationHelper.currentDhakaDateAndTime() }

  var selectedDateIso by rememberSaveable {
    mutableStateOf(initialDateIso?.takeIf { it.isNotBlank() } ?: todayDhaka)
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var selectedRepeatKey by rememberSaveable { mutableStateOf(initialRepeat.key) }

  val initialParts = (initialTimeHm ?: "09:00").split(":")
  val initHour = initialParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
  val initMinute = initialParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
  val timePickerState = rememberTimePickerState(
    initialHour = initHour,
    initialMinute = initMinute,
    is24Hour = false,
  )

  val selectedRepeat = ReminderRepeat.fromKey(selectedRepeatKey)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.todoReminderDialogTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = { showDatePicker = true },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("reminder_pick_date_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarToday,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              "${strings.todoReminderDateLabel}: ${BengaliFormatters.formatBengaliDate(selectedDateIso, lang)}",
            fontWeight = FontWeight.SemiBold,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = strings.todoReminderTimeLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }

        TimePicker(state = timePickerState)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = strings.todoReminderRepeatLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ReminderRepeat.entries.forEach { repeatOption ->
              FilterChip(
                selected = selectedRepeat == repeatOption,
                onClick = { selectedRepeatKey = repeatOption.key },
                label = { Text(repeatOption.label(lang)) },
                modifier = Modifier.testTag("reminder_repeat_${repeatOption.key}"),
              )
            }
          }
        }

        if (hasExistingReminder) {
          OutlinedButton(
            onClick = onClearReminder,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("reminder_clear_btn"),
          ) {
            Text(
              text = strings.todoClearReminderButton,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val formattedTime =
            String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
          onSaveReminder(selectedDateIso, formattedTime, selectedRepeat)
        },
        modifier = Modifier.testTag("reminder_picker_save_btn"),
      ) {
        Text(strings.todoSaveReminderButton)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("reminder_picker_cancel_btn"),
      ) {
        Text(strings.cancelAction)
      }
    },
  )

  if (showDatePicker) {
    val datePickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(selectedDateIso)
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              selectedDateIso = BengaliFormatters.millisToDateIso(millis)
            }
            showDatePicker = false
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(strings.cancelAction)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}
