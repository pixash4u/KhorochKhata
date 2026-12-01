package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ReminderRepeat
import com.example.data.TodoItemEntity
import com.example.ui.components.ReminderPickerDialog
import com.example.ui.components.TodoEditorDialog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.ReminderNotificationHelper

enum class TodoFilter {
  ALL,
  TODAY,
  UPCOMING,
  COMPLETED,
}

@Composable
fun TasksScreen(
  uiState: ExpenseTrackerUiState,
  onSaveTodo: (
    editingId: Long?,
    title: String,
    note: String,
    reminderDateIso: String?,
    reminderTime: String?,
    repeat: ReminderRepeat,
  ) -> Unit,
  onToggleTodoDone: (TodoItemEntity) -> Unit,
  onUpdateTodoReminder: (TodoItemEntity, String?, String?, ReminderRepeat) -> Unit,
  onDeleteTodo: (TodoItemEntity) -> Unit,
  onEnsureNotificationPermission: () -> Unit,
  onRequestNotificationPermissionExplicit: () -> Unit = onEnsureNotificationPermission,
  requestedTaskId: Long? = null,
  onConsumeRequestedTaskId: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var selectedFilter by rememberSaveable { mutableStateOf(TodoFilter.ALL) }
  var sortAscending by rememberSaveable { mutableStateOf(true) }
  var isCompletedExpanded by rememberSaveable { mutableStateOf(true) }

  var showEditorDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<TodoItemEntity?>(null) }
  var reminderTargetItem by remember { mutableStateOf<TodoItemEntity?>(null) }

  var hasNotificationPermission by remember {
    mutableStateOf(ReminderNotificationHelper.areNotificationsEnabled(context))
  }
  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = ReminderNotificationHelper.areNotificationsEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  LaunchedEffect(requestedTaskId, uiState.todoItems) {
    if (requestedTaskId != null && requestedTaskId > 0L) {
      val matched = uiState.todoItems.firstOrNull { it.id == requestedTaskId }
      if (matched != null) {
        selectedFilter = if (matched.isDone) TodoFilter.COMPLETED else TodoFilter.ALL
        editingItem = matched
        showEditorDialog = true
      }
      onConsumeRequestedTaskId()
    }
  }

  val (currentDateIso, currentTimeHm) = remember(uiState.todoItems, uiState.todayIso) {
    ReminderNotificationHelper.currentDhakaDateAndTime()
  }

  val pendingTodos = remember(uiState.todoItems, sortAscending) {
    sortTodos(uiState.todoItems.filter { !it.isDone }, sortAscending)
  }
  val completedTodos = remember(uiState.todoItems, sortAscending) {
    sortCompletedTodos(uiState.todoItems.filter { it.isDone }, sortAscending)
  }
  val todayTodos = remember(pendingTodos, currentDateIso) {
    pendingTodos.filter { it.hasReminder && it.reminderDateIso == currentDateIso }
  }
  val upcomingTodos = remember(pendingTodos, currentDateIso, currentTimeHm) {
    pendingTodos.filter { item ->
      val d = item.reminderDateIso
      val t = item.reminderTime
      d != null && t != null && (d > currentDateIso || (d == currentDateIso && t > currentTimeHm))
    }
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!hasNotificationPermission) {
        item(key = "notif_perm_banner") {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
              ),
            modifier = Modifier.fillMaxWidth().testTag("tasks_notif_perm_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.notifBannerMissingTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                  text = strings.notifBannerMissingDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
              Button(
                onClick = onRequestNotificationPermissionExplicit,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                  ),
                modifier = Modifier.testTag("tasks_notif_allow_btn"),
              ) {
                Text(strings.notifPermAllowButton)
              }
            }
          }
        }
      }

      if (uiState.overdueReminders.isNotEmpty() || uiState.todayUpcomingReminders.isNotEmpty()) {
        item(key = "reminders_overview") {
          TodayAndOverdueRemindersCard(
            overdue = uiState.overdueReminders,
            todayUpcoming = uiState.todayUpcomingReminders,
            onToggleDone = onToggleTodoDone,
            onEditReminder = { item ->
              onEnsureNotificationPermission()
              reminderTargetItem = item
            },
          )
        }
      }

      item(key = "add_and_sort_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.weight(1f, fill = false),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.todoOfflineSavedHint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Spacer(modifier = Modifier.width(8.dp))

          Button(
            onClick = {
              editingItem = null
              showEditorDialog = true
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("tasks_add_item_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.todoAddButton, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      item(key = "filter_and_sort_bar") {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val filterChips = listOf(
            TodoFilter.ALL to "${strings.todoFilterAll} (${BengaliFormatters.formatInt(uiState.todoItems.size, lang)})",
            TodoFilter.TODAY to "${strings.todoFilterToday} (${BengaliFormatters.formatInt(todayTodos.size, lang)})",
            TodoFilter.UPCOMING to "${strings.todoFilterUpcoming} (${BengaliFormatters.formatInt(upcomingTodos.size, lang)})",
            TodoFilter.COMPLETED to "${strings.todoFilterCompleted} (${BengaliFormatters.formatInt(completedTodos.size, lang)})",
          )
          filterChips.forEach { (filter, label) ->
            FilterChip(
              selected = selectedFilter == filter,
              onClick = { selectedFilter = filter },
              label = { Text(label, maxLines = 1) },
              modifier = Modifier.testTag("todo_filter_${filter.name.lowercase()}"),
            )
          }

          FilterChip(
            selected = false,
            onClick = { sortAscending = !sortAscending },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                text = if (sortAscending) strings.todoSortByDateAsc else strings.todoSortByDateDesc,
                maxLines = 1,
              )
            },
            modifier = Modifier.testTag("todo_sort_btn"),
          )
        }
      }

      when (selectedFilter) {
        TodoFilter.ALL -> {
          if (pendingTodos.isEmpty() && completedTodos.isEmpty()) {
            item(key = "empty_todos") {
              EmptyTodoStateCard(
                title = strings.todoEmptyTitle,
                desc = strings.todoEmptyDesc,
                addLabel = strings.todoAddButton,
                onAddClick = {
                  editingItem = null
                  showEditorDialog = true
                },
              )
            }
          } else {
            items(pendingTodos, key = { it.id }) { item ->
              TodoItemCard(
                item = item,
                isOverdue = isTodoOverdue(item, currentDateIso, currentTimeHm),
                onToggleDone = { onToggleTodoDone(item) },
                onEdit = {
                  editingItem = item
                  showEditorDialog = true
                },
                onEditReminder = {
                  onEnsureNotificationPermission()
                  reminderTargetItem = item
                },
                onDelete = { onDeleteTodo(item) },
              )
            }

            if (completedTodos.isNotEmpty()) {
              item(key = "completed_section_header") {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier =
                    Modifier.fillMaxWidth()
                      .clickable { isCompletedExpanded = !isCompletedExpanded }
                      .testTag("todo_completed_section_header"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "${strings.todoCompletedSectionTitle} (${BengaliFormatters.formatInt(completedTodos.size, lang)})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                      imageVector =
                        if (isCompletedExpanded) Icons.Rounded.ExpandLess
                        else Icons.Rounded.ExpandMore,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (isCompletedExpanded) {
                items(completedTodos, key = { "completed_${it.id}" }) { item ->
                  TodoItemCard(
                    item = item,
                    isOverdue = false,
                    onToggleDone = { onToggleTodoDone(item) },
                    onEdit = {
                      editingItem = item
                      showEditorDialog = true
                    },
                    onEditReminder = {
                      onEnsureNotificationPermission()
                      reminderTargetItem = item
                    },
                    onDelete = { onDeleteTodo(item) },
                  )
                }
              }
            }
          }
        }

        TodoFilter.TODAY -> {
          if (todayTodos.isEmpty()) {
            item(key = "empty_today") {
              EmptyTodoStateCard(
                title = strings.todoEmptyFilteredTitle,
                desc = strings.todoEmptyFilteredDesc,
                addLabel = strings.todoAddButton,
                onAddClick = {
                  editingItem = null
                  showEditorDialog = true
                },
              )
            }
          } else {
            items(todayTodos, key = { it.id }) { item ->
              TodoItemCard(
                item = item,
                isOverdue = isTodoOverdue(item, currentDateIso, currentTimeHm),
                onToggleDone = { onToggleTodoDone(item) },
                onEdit = {
                  editingItem = item
                  showEditorDialog = true
                },
                onEditReminder = {
                  onEnsureNotificationPermission()
                  reminderTargetItem = item
                },
                onDelete = { onDeleteTodo(item) },
              )
            }
          }
        }

        TodoFilter.UPCOMING -> {
          if (upcomingTodos.isEmpty()) {
            item(key = "empty_upcoming") {
              EmptyTodoStateCard(
                title = strings.todoEmptyFilteredTitle,
                desc = strings.todoEmptyFilteredDesc,
                addLabel = strings.todoAddButton,
                onAddClick = {
                  editingItem = null
                  showEditorDialog = true
                },
              )
            }
          } else {
            items(upcomingTodos, key = { it.id }) { item ->
              TodoItemCard(
                item = item,
                isOverdue = false,
                onToggleDone = { onToggleTodoDone(item) },
                onEdit = {
                  editingItem = item
                  showEditorDialog = true
                },
                onEditReminder = {
                  onEnsureNotificationPermission()
                  reminderTargetItem = item
                },
                onDelete = { onDeleteTodo(item) },
              )
            }
          }
        }

        TodoFilter.COMPLETED -> {
          if (completedTodos.isEmpty()) {
            item(key = "empty_completed") {
              EmptyTodoStateCard(
                title = strings.todoEmptyFilteredTitle,
                desc = strings.todoEmptyFilteredDesc,
                addLabel = strings.todoAddButton,
                onAddClick = {
                  editingItem = null
                  showEditorDialog = true
                },
              )
            }
          } else {
            items(completedTodos, key = { it.id }) { item ->
              TodoItemCard(
                item = item,
                isOverdue = false,
                onToggleDone = { onToggleTodoDone(item) },
                onEdit = {
                  editingItem = item
                  showEditorDialog = true
                },
                onEditReminder = {
                  onEnsureNotificationPermission()
                  reminderTargetItem = item
                },
                onDelete = { onDeleteTodo(item) },
              )
            }
          }
        }
      }

      item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }

  if (showEditorDialog) {
    TodoEditorDialog(
      editingItem = editingItem,
      onDismiss = {
        showEditorDialog = false
        editingItem = null
      },
      onSave = { id, title, note, remDate, remTime, repeat ->
        if (!remDate.isNullOrBlank() && !remTime.isNullOrBlank()) {
          onEnsureNotificationPermission()
        }
        onSaveTodo(id, title, note, remDate, remTime, repeat)
        showEditorDialog = false
        editingItem = null
      },
    )
  }

  reminderTargetItem?.let { item ->
    ReminderPickerDialog(
      initialDateIso = item.reminderDateIso,
      initialTimeHm = item.reminderTime,
      initialRepeat = item.repeatEnum,
      hasExistingReminder = item.hasReminder,
      onDismiss = { reminderTargetItem = null },
      onClearReminder = {
        onUpdateTodoReminder(item, null, null, ReminderRepeat.NONE)
        reminderTargetItem = null
      },
      onSaveReminder = { dateIso, timeHm, repeat ->
        onEnsureNotificationPermission()
        onUpdateTodoReminder(item, dateIso, timeHm, repeat)
        reminderTargetItem = null
      },
    )
  }
}

private fun isTodoOverdue(
  item: TodoItemEntity,
  currentDateIso: String,
  currentTimeHm: String,
): Boolean {
  if (item.isDone || !item.hasReminder) return false
  val d = item.reminderDateIso ?: return false
  val t = item.reminderTime ?: return false
  return d < currentDateIso || (d == currentDateIso && t <= currentTimeHm)
}

private fun sortTodos(items: List<TodoItemEntity>, ascending: Boolean): List<TodoItemEntity> {
  val withReminder = items.filter { it.hasReminder }
  val withoutReminder = items.filter { !it.hasReminder }.sortedByDescending { it.createdAt }
  val sortedReminders =
    if (ascending) {
      withReminder.sortedWith(
        compareBy<TodoItemEntity> { it.reminderDateIso }.thenBy { it.reminderTime }
      )
    } else {
      withReminder.sortedWith(
        compareByDescending<TodoItemEntity> { it.reminderDateIso }
          .thenByDescending { it.reminderTime }
      )
    }
  return sortedReminders + withoutReminder
}

private fun sortCompletedTodos(items: List<TodoItemEntity>, ascending: Boolean): List<TodoItemEntity> {
  return if (ascending) {
    items.sortedBy { it.createdAt }
  } else {
    items.sortedByDescending { it.createdAt }
  }
}

@Composable
private fun TodayAndOverdueRemindersCard(
  overdue: List<TodoItemEntity>,
  todayUpcoming: List<TodoItemEntity>,
  onToggleDone: (TodoItemEntity) -> Unit,
  onEditReminder: (TodoItemEntity) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val hasOverdue = overdue.isNotEmpty()
  Card(
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (hasOverdue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
          else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      ),
    border =
      BorderStroke(
        1.dp,
        if (hasOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
      ),
    modifier = Modifier.fillMaxWidth().testTag("tasks_reminders_summary_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = if (hasOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.todoRemindersHeader,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = if (hasOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
      }

      overdue.forEach { item ->
        val dateText =
          item.reminderDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, lang) }.orEmpty()
        val timeText =
          item.reminderTime?.let { ReminderNotificationHelper.formatTimeLabel(it, lang) }.orEmpty()
        ReminderCompactRow(
          item = item,
          badgeText = "${strings.todoOverdueBadge} • $dateText $timeText",
          isOverdue = true,
          onToggleDone = { onToggleDone(item) },
          onEditReminder = { onEditReminder(item) },
        )
      }
      todayUpcoming.forEach { item ->
        val timeText =
          item.reminderTime?.let { ReminderNotificationHelper.formatTimeLabel(it, lang) }
            ?: strings.todoTodayBadge
        ReminderCompactRow(
          item = item,
          badgeText = "${strings.todoTodayBadge} • $timeText",
          isOverdue = false,
          onToggleDone = { onToggleDone(item) },
          onEditReminder = { onEditReminder(item) },
        )
      }
    }
  }
}

@Composable
private fun ReminderCompactRow(
  item: TodoItemEntity,
  badgeText: String,
  isOverdue: Boolean,
  onToggleDone: () -> Unit,
  onEditReminder: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IconButton(
        onClick = onToggleDone,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Rounded.RadioButtonUnchecked,
          contentDescription = strings.todoMarkDoneCd,
          tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
      }
      Column(modifier = Modifier.weight(1f).clickable { onEditReminder() }) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun TodoItemCard(
  item: TodoItemEntity,
  isOverdue: Boolean,
  onToggleDone: () -> Unit,
  onEdit: () -> Unit,
  onEditReminder: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val containerColor =
    when {
      item.isDone -> MaterialTheme.colorScheme.surfaceContainerLow
      isOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.24f)
      else -> MaterialTheme.colorScheme.surface
    }
  val borderColor =
    when {
      isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(if (isOverdue) 1.2.dp else 1.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("task_item_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(
          onClick = onToggleDone,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_done_toggle_${item.id}"),
        ) {
          Icon(
            imageVector =
              if (item.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = strings.todoMarkDoneCd,
            tint =
              when {
                item.isDone -> MaterialTheme.colorScheme.primary
                isOverdue -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }

        Column(modifier = Modifier.weight(1f).clickable { onEdit() }) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
            color =
              when {
                item.isDone -> MaterialTheme.colorScheme.onSurfaceVariant
                isOverdue -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
              },
          )
          if (item.note.isNotBlank()) {
            Text(
              text = item.note,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        IconButton(
          onClick = onEditReminder,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_reminder_btn_${item.id}"),
        ) {
          Icon(
            imageVector =
              if (item.hasReminder) Icons.Rounded.NotificationsActive
              else Icons.Rounded.NotificationsOff,
            contentDescription = strings.todoReminderButtonCd,
            tint =
              when {
                isOverdue -> MaterialTheme.colorScheme.error
                item.hasReminder -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }

        IconButton(
          onClick = onEdit,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_edit_btn_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = strings.editAction,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_delete_btn_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = strings.deleteAction,
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      if (item.hasReminder) {
        val dateText =
          item.reminderDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, lang) }.orEmpty()
        val timeText =
          item.reminderTime?.let { ReminderNotificationHelper.formatTimeLabel(it, lang) }.orEmpty()
        val repeatText =
          if (item.repeatEnum != ReminderRepeat.NONE) " • ${item.repeatEnum.label(lang)}" else ""

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (isOverdue) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint =
                  if (isOverdue) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  if (isOverdue) "${strings.todoOverdueBadge} • $dateText • $timeText$repeatText"
                  else "$dateText • $timeText$repeatText",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color =
                  if (isOverdue) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyTodoStateCard(
  title: String,
  desc: String,
  addLabel: String,
  onAddClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.TaskAlt,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = desc,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      FilledTonalButton(
        onClick = onAddClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("tasks_empty_add_btn"),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(addLabel)
      }
    }
  }
}
