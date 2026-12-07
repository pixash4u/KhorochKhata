package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.ExpenseCategory
import com.example.data.RecurringFrequency
import com.example.data.RecurringRuleEntity
import com.example.data.WalletEntity
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppStrings
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.RecurringScheduleEngine
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringExpensesScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onSaveRule: (
    editingId: Long?,
    itemName: String,
    amount: Double,
    categoryKey: String,
    place: String,
    isNeeded: Boolean,
    frequency: RecurringFrequency,
    weekday: Int,
    dayOfMonth: Int,
    monthOfYear: Int,
    startDateIso: String,
    endDateIso: String?,
    remindDaysBefore: Int,
    isPaused: Boolean,
    walletId: Long,
  ) -> Unit,
  onTogglePaused: (ruleId: Long, isPaused: Boolean) -> Unit,
  onDeleteRule: (ruleId: Long, deletePastAutoCreatedEntries: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }

  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  var showRuleSheet by remember { mutableStateOf(false) }
  var editingRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
  var pendingDeleteRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.recurringExpensesTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("recurring_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = strings.backCd,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = {
          editingRule = null
          showRuleSheet = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_recurring_button"),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = strings.newCategoryChipLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (uiState.recurringRules.isEmpty()) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 560.dp)
              .padding(horizontal = 24.dp, vertical = 48.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = strings.recurringEmptyTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = strings.recurringEmptyDesc,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(uiState.recurringRules, key = { it.id }) { rule ->
            RecurringRuleCard(
              rule = rule,
              categories = uiState.categories,
              todayIso = uiState.todayIso,
              onTogglePaused = { paused -> onTogglePaused(rule.id, paused) },
              onEdit = {
                editingRule = rule
                showRuleSheet = true
              },
              onDelete = { pendingDeleteRule = rule },
            )
          }
        }
      }
    }
  }

  if (showRuleSheet) {
    val activeWallets =
      remember(uiState.walletOverview.activeSummaries) {
        uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty {
          listOf(WalletEntity.defaultCashWallet())
        }
      }
    RecurringRuleEditorSheet(
      editingRule = editingRule,
      categories = uiState.entryCategories,
      fullCategories = uiState.categories,
      wallets = activeWallets,
      defaultWalletId = uiState.lastUsedWalletId,
      todayIso = uiState.todayIso,
      onDismiss = {
        showRuleSheet = false
        editingRule = null
      },
      onSave = {
        itemName,
        amount,
        categoryKey,
        place,
        isNeeded,
        frequency,
        weekday,
        dayOfMonth,
        monthOfYear,
        startDateIso,
        endDateIso,
        remindDaysBefore,
        walletId,
        ->
        onSaveRule(
          editingRule?.id,
          itemName,
          amount,
          categoryKey,
          place,
          isNeeded,
          frequency,
          weekday,
          dayOfMonth,
          monthOfYear,
          startDateIso,
          endDateIso,
          remindDaysBefore,
          editingRule?.isPaused ?: false,
          walletId,
        )
        showRuleSheet = false
        editingRule = null
      },
    )
  }

  pendingDeleteRule?.let { ruleToDelete ->
    AlertDialog(
      onDismissRequest = { pendingDeleteRule = null },
      title = {
        Text(
          text = strings.deleteRecurringTitle,
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text =
              "${ruleToDelete.itemName} (${BengaliFormatters.formatTaka(ruleToDelete.amount, language = lang)})",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          OutlinedButton(
            onClick = {
              onDeleteRule(ruleToDelete.id, false)
              pendingDeleteRule = null
            },
            modifier = Modifier.fillMaxWidth().testTag("delete_recurring_keep_past"),
          ) {
            Text(
              text = strings.deleteRecurringKeepPastButton,
              textAlign = TextAlign.Center,
            )
          }
          Button(
            onClick = {
              onDeleteRule(ruleToDelete.id, true)
              pendingDeleteRule = null
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            modifier = Modifier.fillMaxWidth().testTag("delete_recurring_delete_past"),
          ) {
            Text(
              text = strings.deleteRecurringDeletePastButton,
              textAlign = TextAlign.Center,
            )
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { pendingDeleteRule = null }) {
          Text(strings.cancelAction)
        }
      },
    )
  }
}

@Composable
private fun RecurringRuleCard(
  rule: RecurringRuleEntity,
  categories: List<CategoryItem>,
  todayIso: String,
  onTogglePaused: (Boolean) -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val cat = CategoryCatalog.resolveForExpense(rule.categoryId, rule.category, categories)
  val nextDue =
    remember(rule, todayIso) {
      RecurringScheduleEngine.nextDueDateAfter(rule, todayIso)
    }
  val freqSummary = formatFrequencySummary(rule, strings, lang)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("recurring_rule_card_${rule.id}"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(cat.accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = cat.icon,
            contentDescription = cat.label(lang),
            tint = cat.accentColor,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = rule.itemName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (rule.isPaused) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = CircleShape,
              ) {
                Text(
                  text = strings.recurringPausedBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = "${cat.label(lang)} · $freqSummary",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = BengaliFormatters.formatTaka(rule.amount, language = lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            if (nextDue != null) {
              "${strings.recurringNextDuePrefix} ${BengaliFormatters.formatBengaliShortDate(nextDue, lang)}"
            } else {
              strings.recurringPausedBadge
            },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Switch(
            checked = !rule.isPaused,
            onCheckedChange = { active -> onTogglePaused(!active) },
            modifier = Modifier.testTag("recurring_pause_switch_${rule.id}"),
          )
          IconButton(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_recurring_${rule.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = strings.editAction,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_recurring_${rule.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = strings.deleteAction,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}

private fun formatFrequencySummary(
  rule: RecurringRuleEntity,
  strings: AppStrings,
  lang: AppLanguage,
): String {
  return when (rule.frequencyEnum) {
    RecurringFrequency.DAILY -> strings.freqDaily
    RecurringFrequency.WEEKLY -> "${strings.freqWeekly} (${weekdayLabel(rule.weekday, lang)})"
    RecurringFrequency.MONTHLY ->
      "${strings.freqMonthly} · ${BengaliFormatters.formatInt(rule.dayOfMonth, lang)}"
    RecurringFrequency.YEARLY ->
      "${strings.freqYearly} · ${BengaliFormatters.formatInt(rule.dayOfMonth, lang)}/${BengaliFormatters.formatInt(rule.monthOfYear, lang)}"
  }
}

private fun weekdayLabel(weekday: Int, lang: AppLanguage): String =
  when (weekday) {
    Calendar.SUNDAY -> if (lang == AppLanguage.ENGLISH) "Sun" else "রবি"
    Calendar.MONDAY -> if (lang == AppLanguage.ENGLISH) "Mon" else "সোম"
    Calendar.TUESDAY -> if (lang == AppLanguage.ENGLISH) "Tue" else "মঙ্গল"
    Calendar.WEDNESDAY -> if (lang == AppLanguage.ENGLISH) "Wed" else "বুধ"
    Calendar.THURSDAY -> if (lang == AppLanguage.ENGLISH) "Thu" else "বৃহঃ"
    Calendar.FRIDAY -> if (lang == AppLanguage.ENGLISH) "Fri" else "শুক্র"
    else -> if (lang == AppLanguage.ENGLISH) "Sat" else "শনি"
  }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecurringRuleEditorSheet(
  editingRule: RecurringRuleEntity?,
  categories: List<CategoryItem>,
  fullCategories: List<CategoryItem>,
  wallets: List<WalletEntity>,
  defaultWalletId: Long,
  todayIso: String,
  onDismiss: () -> Unit,
  onSave: (
    itemName: String,
    amount: Double,
    categoryKey: String,
    place: String,
    isNeeded: Boolean,
    frequency: RecurringFrequency,
    weekday: Int,
    dayOfMonth: Int,
    monthOfYear: Int,
    startDateIso: String,
    endDateIso: String?,
    remindDaysBefore: Int,
    walletId: Long,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val defaultDay = todayIso.takeLast(2).toIntOrNull()?.coerceIn(1, 31) ?: 1
  val defaultMonth = todayIso.substring(5, 7).toIntOrNull()?.coerceIn(1, 12) ?: 1

  var itemName by remember(editingRule?.id) { mutableStateOf(editingRule?.itemName ?: "") }
  var amountText by
    remember(editingRule?.id) {
      mutableStateOf(
        editingRule?.let {
          if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
        } ?: ""
      )
    }
  var selectedCategoryKey by
    remember(editingRule?.id) {
      mutableStateOf(
        editingRule?.category
          ?: categories.firstOrNull()?.key
          ?: ExpenseCategory.BILLS.name
      )
    }
  var selectedWalletId by
    remember(editingRule?.id, defaultWalletId) {
      androidx.compose.runtime.mutableLongStateOf(
        editingRule?.walletId ?: defaultWalletId
      )
    }
  var placeText by remember(editingRule?.id) { mutableStateOf(editingRule?.place ?: "") }
  var isNeeded by remember(editingRule?.id) { mutableStateOf(editingRule?.isNeeded ?: true) }
  var frequency by
    remember(editingRule?.id) {
      mutableStateOf(editingRule?.frequencyEnum ?: RecurringFrequency.MONTHLY)
    }
  var weekday by remember(editingRule?.id) { mutableIntStateOf(editingRule?.weekday ?: Calendar.SUNDAY) }
  var dayOfMonthText by
    remember(editingRule?.id) {
      mutableStateOf((editingRule?.dayOfMonth ?: defaultDay).toString())
    }
  var monthOfYear by
    remember(editingRule?.id) { mutableIntStateOf(editingRule?.monthOfYear ?: defaultMonth) }
  var startDateIso by
    remember(editingRule?.id) { mutableStateOf(editingRule?.startDateIso ?: todayIso) }
  var endDateIso by remember(editingRule?.id) { mutableStateOf(editingRule?.endDateIso) }
  var remindDaysBefore by
    remember(editingRule?.id) { mutableIntStateOf(editingRule?.remindDaysBefore ?: 1) }

  var nameError by remember { mutableStateOf(false) }
  var amountError by remember { mutableStateOf(false) }
  var pickingDateForEnd by remember { mutableStateOf<Boolean?>(null) }

  val chipCategories =
    remember(categories, fullCategories, selectedCategoryKey) {
      if (categories.any { it.key == selectedCategoryKey }) categories
      else {
        val extra = fullCategories.firstOrNull { it.key == selectedCategoryKey }
        if (extra != null) categories + extra else categories
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (editingRule == null) strings.newRecurringTitle else strings.editRecurringTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = itemName,
          onValueChange = {
            itemName = it
            nameError = false
          },
          label = { Text("${strings.expenseItemNameLabel} *") },
          isError = nameError,
          supportingText = if (nameError) { { Text(strings.expenseItemNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("recurring_name_input"),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = BengaliFormatters.sanitizeNumericInput(it)
            amountError = false
          },
          label = { Text("${strings.amountLabel} *") },
          prefix = { Text("৳ ") },
          isError = amountError,
          supportingText = if (amountError) { { Text(strings.amountError) } } else null,
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth().testTag("recurring_amount_input"),
        )

        Text(
          text = strings.categoryLabel,
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          chipCategories.forEach { cat ->
            FilterChip(
              selected = selectedCategoryKey == cat.key,
              onClick = { selectedCategoryKey = cat.key },
              label = { Text(cat.label(lang)) },
              modifier = Modifier.testTag("recurring_category_${cat.key}"),
            )
          }
        }

        OutlinedTextField(
          value = placeText,
          onValueChange = { placeText = it },
          label = { Text(strings.placeLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("recurring_place_input"),
        )

        if (wallets.isNotEmpty()) {
          Text(
            text = strings.walletChipLabel,
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            wallets.forEach { w ->
              FilterChip(
                selected = selectedWalletId == w.id,
                onClick = { selectedWalletId = w.id },
                label = { Text(w.name) },
                modifier = Modifier.testTag("recurring_wallet_${w.id}"),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = isNeeded,
            onClick = { isNeeded = true },
            label = { Text(strings.neededLabel) },
          )
          FilterChip(
            selected = !isNeeded,
            onClick = { isNeeded = false },
            label = { Text(strings.unneededLabel) },
          )
        }

        Text(
          text = strings.recurringFreqLabel,
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            RecurringFrequency.DAILY to strings.freqDaily,
            RecurringFrequency.WEEKLY to strings.freqWeekly,
            RecurringFrequency.MONTHLY to strings.freqMonthly,
            RecurringFrequency.YEARLY to strings.freqYearly,
          ).forEach { (freq, label) ->
            FilterChip(
              selected = frequency == freq,
              onClick = { frequency = freq },
              label = { Text(label) },
              modifier = Modifier.testTag("recurring_freq_${freq.key}"),
            )
          }
        }

        if (frequency == RecurringFrequency.WEEKLY) {
          Text(text = strings.recurringWeekdayLabel, style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              Calendar.SATURDAY,
              Calendar.SUNDAY,
              Calendar.MONDAY,
              Calendar.TUESDAY,
              Calendar.WEDNESDAY,
              Calendar.THURSDAY,
              Calendar.FRIDAY,
            ).forEach { dow ->
              FilterChip(
                selected = weekday == dow,
                onClick = { weekday = dow },
                label = { Text(weekdayLabel(dow, lang)) },
              )
            }
          }
        }

        if (frequency == RecurringFrequency.YEARLY) {
          Text(text = strings.recurringMonthLabel, style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            (1..12).forEach { m ->
              val ym = String.format(java.util.Locale.US, "2026-%02d", m)
              FilterChip(
                selected = monthOfYear == m,
                onClick = { monthOfYear = m },
                label = { Text(BengaliFormatters.formatMonthShort(ym, lang)) },
              )
            }
          }
        }

        if (frequency == RecurringFrequency.MONTHLY || frequency == RecurringFrequency.YEARLY) {
          OutlinedTextField(
            value = dayOfMonthText,
            onValueChange = { raw ->
              val digits = BengaliFormatters.toAsciiDigits(raw).filter { it in '0'..'9' }.take(2)
              dayOfMonthText = digits
            },
            label = { Text("${strings.recurringDayOfMonthLabel} (১-৩১)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("recurring_day_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { pickingDateForEnd = false },
            modifier = Modifier.weight(1f).testTag("recurring_start_date_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${strings.recurringStartDateLabel}: ${BengaliFormatters.formatBengaliShortDate(startDateIso, lang)}",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          OutlinedButton(
            onClick = { pickingDateForEnd = true },
            modifier = Modifier.weight(1f).testTag("recurring_end_date_button"),
          ) {
            Text(
              text =
                endDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, lang) }
                  ?: strings.recurringNoEndDate,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (endDateIso != null) {
            IconButton(
              onClick = { endDateIso = null },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.clearFormButton)
            }
          }
        }

        Text(
          text = strings.recurringRemindBeforeLabel,
          style = MaterialTheme.typography.titleSmall,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            0 to strings.remindSameDay,
            1 to strings.remind1DayBefore,
            3 to strings.remind3DaysBefore,
          ).forEach { (days, label) ->
            FilterChip(
              selected = remindDaysBefore == days,
              onClick = { remindDaysBefore = days },
              label = { Text(label) },
              modifier = Modifier.testTag("recurring_remind_$days"),
            )
          }
        }
      }

      Button(
        onClick = {
          val parsedAmt = BengaliFormatters.parseAmountInput(amountText)
          val badName = itemName.isBlank()
          val badAmt = parsedAmt == null || parsedAmt <= 0.0
          if (badName) nameError = true
          if (badAmt) amountError = true
          if (!badName && !badAmt && parsedAmt != null) {
            val dom = (dayOfMonthText.toIntOrNull() ?: defaultDay).coerceIn(1, 31)
            onSave(
              itemName.trim(),
              parsedAmt,
              selectedCategoryKey,
              placeText.trim(),
              isNeeded,
              frequency,
              weekday,
              dom,
              monthOfYear,
              startDateIso,
              endDateIso,
              remindDaysBefore,
              selectedWalletId,
            )
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_recurring_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(text = strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }

  pickingDateForEnd?.let { isEnd ->
    val currentIso = if (isEnd) (endDateIso ?: startDateIso) else startDateIso
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(currentIso)
      )
    DatePickerDialog(
      onDismissRequest = { pickingDateForEnd = null },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { ms ->
              val picked = BengaliFormatters.millisToDateIso(ms)
              if (isEnd) endDateIso = picked else startDateIso = picked
            }
            pickingDateForEnd = null
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingDateForEnd = null }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
