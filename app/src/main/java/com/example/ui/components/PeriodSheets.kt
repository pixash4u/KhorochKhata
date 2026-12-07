package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.PeriodEntity
import com.example.data.UndoClosePeriodResult
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.util.BengaliFormatters
import com.example.util.PeriodMetricsSummary

@Stable
class FirstPeriodSetupFormState(
  initialStartDateIso: String,
  initialBudgetText: String,
) {
  var startDateIso by mutableStateOf(initialStartDateIso)
  var budgetText by mutableStateOf(initialBudgetText)
  var showDatePicker by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FirstPeriodSetupDialog(
  defaultBudget: Double?,
  todayIso: String,
  onConfirm: (startDateIso: String, budget: Double) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val initialStart = remember(todayIso) { "${BengaliFormatters.yearMonthFromDate(todayIso)}-01" }
  val initialBudget =
    remember(defaultBudget) {
      defaultBudget
        ?.takeIf { it > 0.0 }
        ?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
        ?: ""
    }
  val form = remember(initialStart, initialBudget) { FirstPeriodSetupFormState(initialStart, initialBudget) }

  AlertDialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    title = {
      Text(
        text = strings.periodSetupTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          onClick = { form.showDatePicker = true },
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("period_setup_date_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.periodSetupStartDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = BengaliFormatters.formatDayMonthFull(form.startDateIso, includeYear = true, language = lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        OutlinedTextField(
          value = form.budgetText,
          onValueChange = { form.budgetText = BengaliFormatters.sanitizeNumericInput(it) },
          label = { Text(strings.periodSetupBudgetLabel) },
          prefix = { Text("৳ ") },
          placeholder = { Text(strings.budgetLimitPlaceholder) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("period_setup_budget_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(10000, 15000, 20000, 30000, 50000).forEach { preset ->
            FilterChip(
              selected = form.budgetText == preset.toString(),
              onClick = { form.budgetText = preset.toString() },
              label = { Text(BengaliFormatters.formatTaka(preset.toDouble(), language = lang)) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = BengaliFormatters.parseAmountInput(form.budgetText) ?: 0.0
          onConfirm(form.startDateIso, parsed)
        },
        modifier = Modifier.height(48.dp).testTag("period_setup_confirm_button"),
      ) {
        Text(strings.periodSetupStartButton, fontWeight = FontWeight.Bold)
      }
    },
  )

  if (form.showDatePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(form.startDateIso)
      )
    DatePickerDialog(
      onDismissRequest = { form.showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { ms ->
              form.startDateIso = BengaliFormatters.millisToDateIso(ms)
            }
            form.showDatePicker = false
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { form.showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Stable
class ClosePeriodFormState(
  initialClosingDateIso: String,
  initialNextBudgetText: String,
) {
  var closingDateIso by mutableStateOf(initialClosingDateIso)
  var nextBudgetText by mutableStateOf(initialNextBudgetText)
  var carryOverRemaining by mutableStateOf(false)
  var showDatePicker by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClosePeriodSheet(
  openPeriod: PeriodEntity,
  metrics: PeriodMetricsSummary?,
  defaultBudget: Double?,
  todayIso: String,
  hideBalance: Boolean,
  onDismiss: () -> Unit,
  onConfirmClose: (closingDateIso: String, nextBudget: Double, carryOverRemaining: Boolean) -> Unit,
  creditSpent: Double = 0.0,
  cashSpent: Double = 0.0,
  shopOverview: com.example.util.ShopOverviewSummary = com.example.util.ShopOverviewSummary(),
  onNavigateToPayShops: () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val safeInitialClose =
    remember(todayIso, openPeriod.startDate) {
      if (todayIso >= openPeriod.startDate) todayIso else openPeriod.startDate
    }
  val initialNextBudget =
    remember(openPeriod.budget, defaultBudget) {
      val base = openPeriod.budget.takeIf { it > 0.0 } ?: defaultBudget?.takeIf { it > 0.0 }
      base?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
    }
  val form =
    remember(openPeriod.id, safeInitialClose, initialNextBudget) {
      ClosePeriodFormState(safeInitialClose, initialNextBudget)
    }

  val spent = metrics?.spent ?: 0.0
  val income = metrics?.income ?: 0.0
  val savings = metrics?.savings ?: (income - spent)
  val effectiveBudget = metrics?.effectiveBudget ?: openPeriod.effectiveBudget
  val remainingBudget = (effectiveBudget - spent).coerceAtLeast(0.0)
  val neededSpent = metrics?.neededSpent ?: 0.0
  val unneededSpent = metrics?.unneededSpent ?: 0.0

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .testTag("close_period_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.closePeriodSheetTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      // Closing date picker row
      Surface(
        onClick = { form.showDatePicker = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("close_period_date_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.closePeriodDateLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = BengaliFormatters.formatDayMonthFull(form.closingDateIso, includeYear = true, language = lang),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Summary card for the period being closed
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SummaryMetricLine(
            label = strings.monthlyIncomeLabel,
            value = BengaliFormatters.formatTakaMasked(income, hideBalance, language = lang),
            valueColor = semantic.neededContent,
          )
          SummaryMetricLine(
            label = strings.expenseLegendLabel,
            value = BengaliFormatters.formatTakaMasked(spent, hideBalance, language = lang),
            valueColor = MaterialTheme.colorScheme.onSurface,
          )
          SummaryMetricLine(
            label = "${strings.neededLabel} / ${strings.unneededLabel}",
            value =
              "${BengaliFormatters.formatTakaMasked(neededSpent, hideBalance, language = lang)} · ${BengaliFormatters.formatTakaMasked(unneededSpent, hideBalance, language = lang)}",
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          SummaryMetricLine(
            label = strings.monthlySavingsLabel,
            value = BengaliFormatters.formatTakaMasked(savings, hideBalance, language = lang),
            valueColor = if (savings < 0.0) MaterialTheme.colorScheme.error else semantic.neededContent,
          )
          if (effectiveBudget > 0.0) {
            val budgetRem = effectiveBudget - spent
            SummaryMetricLine(
              label = if (budgetRem >= 0.0) strings.budgetRemainingShortLabel else strings.overBudgetLabel,
              value = BengaliFormatters.formatTakaMasked(kotlin.math.abs(budgetRem), hideBalance, language = lang),
              valueColor = if (budgetRem >= 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
          }
          if (creditSpent > 0.0 || cashSpent > 0.0) {
            val creditStr = BengaliFormatters.formatTakaMasked(creditSpent, hideBalance, language = lang)
            val cashStr = BengaliFormatters.formatTakaMasked(cashSpent, hideBalance, language = lang)
            Text(
              text = String.format(strings.periodCreditCashSplitFormat, creditStr, cashStr),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      val owedShops =
        remember(shopOverview.activeSummaries) {
          shopOverview.activeSummaries.filter { it.owedAmount > 0.001 }
        }
      if (owedShops.isNotEmpty()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = semantic.warningContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, semantic.warningContent.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth().testTag("close_period_shop_owed_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.periodShopOwedSectionTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = semantic.warningContent,
              )
              Text(
                text =
                  BengaliFormatters.formatTakaMasked(
                    shopOverview.totalOwed,
                    hideBalance,
                    language = lang,
                  ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = semantic.warningContent,
              )
            }
            owedShops.take(4).forEach { summary ->
              SummaryMetricLine(
                label = summary.shop.name,
                value =
                  BengaliFormatters.formatTakaMasked(
                    summary.owedAmount,
                    hideBalance,
                    language = lang,
                  ),
                valueColor = MaterialTheme.colorScheme.onSurface,
              )
            }
            OutlinedButton(
              onClick = {
                onDismiss()
                onNavigateToPayShops()
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().height(44.dp).testTag("close_period_pay_shops_button"),
            ) {
              Text(strings.payShopsAfterSalaryTitle, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      // Next period budget
      OutlinedTextField(
        value = form.nextBudgetText,
        onValueChange = { form.nextBudgetText = BengaliFormatters.sanitizeNumericInput(it) },
        label = { Text(strings.closePeriodNextBudgetLabel) },
        prefix = { Text("৳ ") },
        placeholder = { Text(strings.budgetLimitPlaceholder) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("close_period_next_budget_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(10000, 15000, 20000, 30000, 50000).forEach { preset ->
          FilterChip(
            selected = form.nextBudgetText == preset.toString(),
            onClick = { form.nextBudgetText = preset.toString() },
            label = { Text(BengaliFormatters.formatTaka(preset.toDouble(), language = lang)) },
          )
        }
      }

      // Carry over toggle
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = strings.closePeriodCarryOverToggle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            if (form.carryOverRemaining) {
              val hintAmt = BengaliFormatters.formatTakaMasked(remainingBudget, hideBalance, language = lang)
              Text(
                text = String.format(strings.closePeriodCarryOverHintFormat, hintAmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Switch(
            checked = form.carryOverRemaining,
            onCheckedChange = { form.carryOverRemaining = it },
            modifier = Modifier.testTag("close_period_carry_over_switch"),
          )
        }
      }

      Button(
        onClick = {
          val parsedNext = BengaliFormatters.parseAmountInput(form.nextBudgetText) ?: 0.0
          onConfirmClose(form.closingDateIso, parsedNext, form.carryOverRemaining)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_close_period_button"),
      ) {
        Text(strings.closePeriodConfirmButton, fontWeight = FontWeight.Bold)
      }
    }
  }

  if (form.showDatePicker) {
    val minUtc = remember(openPeriod.startDate) { BengaliFormatters.dateIsoToUtcMillis(openPeriod.startDate) }
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(form.closingDateIso),
        selectableDates =
          object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= minUtc
          },
      )
    DatePickerDialog(
      onDismissRequest = { form.showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { ms ->
              val picked = BengaliFormatters.millisToDateIso(ms)
              if (picked >= openPeriod.startDate) {
                form.closingDateIso = picked
              }
            }
            form.showDatePicker = false
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { form.showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
private fun SummaryMetricLine(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}

@Stable
class EditPeriodDatesFormState(
  initialStartDate: String,
  initialEndDate: String?,
) {
  var startDateIso by mutableStateOf(initialStartDate)
  var endDateIso by mutableStateOf(initialEndDate)
  var editingField by mutableStateOf<Int?>(null) // 1 = start, 2 = end
  var showError by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPeriodDatesDialog(
  period: PeriodEntity,
  onDismiss: () -> Unit,
  onSave: (startDate: String?, endDate: String?, onDone: (Boolean) -> Unit) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val form =
    remember(period.id, period.startDate, period.endDate) {
      EditPeriodDatesFormState(period.startDate, period.endDate)
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.editPeriodDatesTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
          onClick = {
            form.showError = false
            form.editingField = 1
          },
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("edit_period_start_date_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(
                text = strings.periodSetupStartDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = BengaliFormatters.formatDayMonthFull(form.startDateIso, includeYear = true, language = lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        if (!period.isOpen) {
          Surface(
            onClick = {
              form.showError = false
              form.editingField = 2
            },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("edit_period_end_date_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column {
                Text(
                  text = strings.periodEndDateLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text =
                    form.endDateIso?.let {
                      BengaliFormatters.formatDayMonthFull(it, includeYear = true, language = lang)
                    } ?: "",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        if (form.showError) {
          Text(
            text = strings.periodDatesInvalidError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val end = form.endDateIso
          if (end != null && form.startDateIso > end) {
            form.showError = true
            return@Button
          }
          onSave(form.startDateIso, end) { ok ->
            if (ok) onDismiss() else form.showError = true
          }
        },
        modifier = Modifier.testTag("save_period_dates_button"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
  )

  form.editingField?.let { field ->
    val currentIso =
      if (field == 1) form.startDateIso else (form.endDateIso ?: form.startDateIso)
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(currentIso)
      )
    DatePickerDialog(
      onDismissRequest = { form.editingField = null },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { ms ->
              val picked = BengaliFormatters.millisToDateIso(ms)
              if (field == 1) form.startDateIso = picked else form.endDateIso = picked
            }
            form.editingField = null
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { form.editingField = null }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
fun UndoCloseMergeDialog(
  info: UndoClosePeriodResult.NeedsMergeConfirmation,
  onDismiss: () -> Unit,
  onConfirmMerge: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val countStr = BengaliFormatters.formatInt(info.entriesInOpenPeriod, lang)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.reopenMergeConfirmTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = String.format(strings.reopenMergeConfirmMsg, countStr),
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmMerge,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("confirm_reopen_merge_button"),
      ) {
        Text(strings.reopenMergeConfirmYes)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaryDayPickerDialog(
  currentDay: Int?,
  onDismiss: () -> Unit,
  onSelectDay: (Int?) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.EventRepeat,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.expectedSalaryDayDialogTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          (1..31).forEach { day ->
            val selected = currentDay == day
            Surface(
              onClick = { onSelectDay(day) },
              shape = CircleShape,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.size(44.dp).testTag("salary_day_option_$day"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = BengaliFormatters.formatInt(day, lang),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
    dismissButton = {
      if (currentDay != null) {
        TextButton(
          onClick = { onSelectDay(null) },
          modifier = Modifier.testTag("clear_salary_day_button"),
        ) {
          Text(strings.expectedSalaryDayClear, color = MaterialTheme.colorScheme.error)
        }
      }
    },
  )
}
