package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MonthlyBudgetEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.CategoryBudgetProgressItem
import com.example.ui.viewmodel.CategorySummary
import com.example.ui.viewmodel.DailySpendingPoint
import com.example.ui.viewmodel.ItemPurchaseSummary
import com.example.ui.viewmodel.MonthlyIncomeExpensePoint
import com.example.ui.viewmodel.PieChartDateRange
import com.example.ui.viewmodel.PlaceSummary
import com.example.util.BengaliFormatters
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BudgetProgressCard(
  yearMonth: String,
  monthlyTotal: Double,
  budget: MonthlyBudgetEntity?,
  progressRatio: Float,
  isWarning80: Boolean,
  isExceeded: Boolean,
  onSetOrEditBudget: () -> Unit,
  modifier: Modifier = Modifier,
  periodLabelOverride: String? = null,
  hideBalance: Boolean = false,
) {
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val animatedProgress by
    animateFloatAsState(
      targetValue = progressRatio.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 240),
      label = "budgetProgress",
    )

  val barColor =
    when {
      isExceeded -> semantic.unneededContent
      isWarning80 -> semantic.warningContent
      else -> MaterialTheme.colorScheme.primary
    }

  val warningContainer =
    when {
      isExceeded -> semantic.unneededContainer
      isWarning80 -> semantic.warningContainer
      else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

  val warningContent =
    when {
      isExceeded -> semantic.unneededContent
      isWarning80 -> semantic.warningContent
      else -> MaterialTheme.colorScheme.onSurface
    }

  Card(
    modifier = modifier.fillMaxWidth().testTag("budget_progress_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              "${strings.monthlyBudgetPrefix} (${periodLabelOverride?.takeIf { it.isNotBlank() } ?: BengaliFormatters.formatBengaliMonthYear(yearMonth, lang)})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (budget != null && budget.limitAmount > 0.0) {
            val remaining = budget.limitAmount - monthlyTotal
            val statusText =
              if (remaining >= 0) {
                "${strings.remainingLabel} ${BengaliFormatters.formatTakaMasked(remaining, hideBalance, language = lang)}"
              } else {
                "${strings.overBudgetLabel} ${BengaliFormatters.formatTakaMasked(-remaining, hideBalance, language = lang)}"
              }
            Text(
              text = statusText,
              style = MaterialTheme.typography.bodySmall,
              color =
                if (remaining < 0) semantic.unneededContent
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Text(
              text = strings.budgetNotSet,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        FilledTonalButton(
          onClick = onSetOrEditBudget,
          modifier = Modifier.testTag("set_budget_button"),
          contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (budget == null) strings.setBudgetShort else strings.editBudgetShort,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      if (budget != null && budget.limitAmount > 0.0) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              "${BengaliFormatters.formatTakaMasked(monthlyTotal, hideBalance, language = lang)} / ${BengaliFormatters.formatTakaMasked(budget.limitAmount, hideBalance, language = lang)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(
            color = barColor.copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            Text(
              text = BengaliFormatters.formatPercentBengali(progressRatio, lang),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = barColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
          progress = { animatedProgress },
          modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
          color = barColor,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
          strokeCap = StrokeCap.Round,
        )

        if (isWarning80) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            color = warningContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("budget_warning_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = warningContent,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = if (isExceeded) strings.budgetExceeded else strings.budgetWarning80,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = warningContent,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun NeededVsUnneededCard(
  neededTotal: Double,
  unneededTotal: Double,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val combined = neededTotal + unneededTotal
  val neededRatio = if (combined > 0.0) (neededTotal / combined).toFloat() else 0.5f
  val unneededRatio = if (combined > 0.0) (unneededTotal / combined).toFloat() else 0.5f

  Card(
    modifier = modifier.fillMaxWidth().testTag("needed_vs_unneeded_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text(
        text = strings.neededVsUnneededTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (combined > 0.0) {
          if (neededRatio > 0f) {
            Box(
              modifier =
                Modifier.weight(neededRatio.coerceAtLeast(0.01f))
                  .fillMaxSize()
                  .background(semantic.neededContent)
            )
          }
          if (unneededRatio > 0f) {
            Box(
              modifier =
                Modifier.weight(unneededRatio.coerceAtLeast(0.01f))
                  .fillMaxSize()
                  .background(semantic.unneededContent)
            )
          }
        } else {
          Box(
            modifier =
              Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ComparisonTile(
          label = strings.neededLabel,
          amount = neededTotal,
          percentText =
            if (combined > 0) BengaliFormatters.formatPercentBengali(neededRatio, lang)
            else BengaliFormatters.formatPercentBengali(0f, lang),
          containerColor = semantic.neededContainer,
          contentColor = semantic.neededContent,
          hideBalance = hideBalance,
          modifier = Modifier.weight(1f),
        )
        ComparisonTile(
          label = strings.unneededLabel,
          amount = unneededTotal,
          percentText =
            if (combined > 0) BengaliFormatters.formatPercentBengali(unneededRatio, lang)
            else BengaliFormatters.formatPercentBengali(0f, lang),
          containerColor = semantic.unneededContainer,
          contentColor = semantic.unneededContent,
          hideBalance = hideBalance,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun ComparisonTile(
  label: String,
  amount: Double,
  percentText: String,
  containerColor: Color,
  contentColor: Color,
  hideBalance: Boolean,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  Surface(
    color = containerColor.copy(alpha = 0.7f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = contentColor,
        )
        Text(
          text = percentText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = contentColor,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = BengaliFormatters.formatTakaMasked(amount, hideBalance, language = lang),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = contentColor,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryPieChartCard(
  summaries: List<CategorySummary>,
  totalAmount: Double,
  entriesCount: Int,
  selectedRange: PieChartDateRange,
  rangeStartIso: String,
  rangeEndIso: String,
  previousPeriodTotal: Double?,
  onSelectRange: (PieChartDateRange) -> Unit,
  onSelectCustomRange: (String, String) -> Unit,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  var showCustomRangePicker by remember { mutableStateOf(false) }

  val animFactor by
    animateFloatAsState(
      targetValue = if (summaries.isEmpty()) 0f else 1f,
      animationSpec = tween(durationMillis = 260),
      label = "pieSweep",
    )

  Card(
    modifier = modifier.fillMaxWidth().testTag("category_pie_chart_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.categorySpendingTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = CircleShape,
        ) {
          Text(
            text = "${BengaliFormatters.formatInt(entriesCount, lang)} ${strings.pieEntriesCountLabel}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Date Range Filter Chips
      val rangeOptions =
        listOf(
          PieChartDateRange.THIS_MONTH to strings.pieRangeThisMonth,
          PieChartDateRange.THIS_WEEK to strings.pieRangeThisWeek,
          PieChartDateRange.LAST_7_DAYS to strings.pieRangeLast7Days,
          PieChartDateRange.LAST_30_DAYS to strings.pieRangeLast30Days,
        )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        rangeOptions.forEach { (option, label) ->
          val isSelected = selectedRange == option
          FilterChip(
            selected = isSelected,
            onClick = { onSelectRange(option) },
            label = { Text(label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier = Modifier.testTag("pie_range_chip_${option.key}"),
          )
        }

        val isCustomSelected = selectedRange == PieChartDateRange.CUSTOM
        FilterChip(
          selected = isCustomSelected,
          onClick = { showCustomRangePicker = true },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.DateRange,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text(strings.pieRangeCustom) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("pie_range_chip_custom"),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Active Date Range Window & Evolution Comparison Pill
      val formattedRange = BengaliFormatters.formatShortDateRange(rangeStartIso, rangeEndIso, lang)
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (formattedRange.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("pie_chart_date_range_label"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = formattedRange,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        if (previousPeriodTotal != null && previousPeriodTotal > 0.0 && totalAmount > 0.0) {
          val deltaRatio =
            ((totalAmount - previousPeriodTotal) / previousPeriodTotal)
              .toFloat()
              .takeIf { it.isFinite() } ?: 0f
          val pct = (abs(deltaRatio) * 100f).roundToInt()
          val isUp = totalAmount > previousPeriodTotal
          val isSame = pct == 0
          val badgeContainer =
            when {
              isSame -> MaterialTheme.colorScheme.surfaceContainer
              isUp -> semantic.unneededContainer
              else -> semantic.neededContainer
            }
          val badgeContent =
            when {
              isSame -> MaterialTheme.colorScheme.onSurfaceVariant
              isUp -> semantic.unneededContent
              else -> semantic.neededContent
            }
          val badgeText =
            when {
              isSame -> strings.pieVsPrevPeriodSame
              isUp -> "${BengaliFormatters.formatInt(pct, lang)}% ${strings.pieVsPrevPeriodUpSuffix}"
              else -> "${BengaliFormatters.formatInt(pct, lang)}% ${strings.pieVsPrevPeriodDownSuffix}"
            }

          Surface(
            color = badgeContainer,
            shape = CircleShape,
            modifier = Modifier.testTag("pie_chart_evolution_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (!isSame) {
                Icon(
                  imageVector =
                    if (isUp) Icons.AutoMirrored.Rounded.TrendingUp
                    else Icons.AutoMirrored.Rounded.TrendingDown,
                  contentDescription = null,
                  tint = badgeContent,
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeContent,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (summaries.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.PieChartOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            modifier = Modifier.size(40.dp),
          )
          Text(
            text = strings.pieNoExpensesInRange,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Box(
          modifier = Modifier.fillMaxWidth().height(210.dp),
          contentAlignment = Alignment.Center,
        ) {
          val trackColor = MaterialTheme.colorScheme.surfaceVariant
          Canvas(modifier = Modifier.size(185.dp)) {
            val strokeWidth = 34.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
              color = trackColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth),
            )

            var startAngle = -90f
            val gapDegrees = if (summaries.size > 1) 2.5f else 0f
            summaries.forEach { item ->
              val safeRatio = item.ratio.takeIf { it.isFinite() && it >= 0f } ?: 0f
              val fullSweep = safeRatio * 360f * animFactor
              val sweep = (fullSweep - gapDegrees).coerceAtLeast(1f)
              drawArc(
                color = item.categoryItem.accentColor,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
              )
              startAngle += fullSweep
            }
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = strings.totalSpentLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = BengaliFormatters.formatTakaMasked(totalAmount, hideBalance, language = lang),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("pie_chart_total_amount"),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          summaries.forEach { item ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(12.dp).clip(CircleShape).background(item.categoryItem.accentColor)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Icon(
                imageVector = item.categoryItem.icon,
                contentDescription = null,
                tint = item.categoryItem.accentColor,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = item.categoryItem.label(lang),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = BengaliFormatters.formatPercentBengali(item.ratio, lang),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = BengaliFormatters.formatTakaMasked(item.total, hideBalance, language = lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }

  if (showCustomRangePicker) {
    val initialStartMillis =
      rangeStartIso.takeIf { it.isNotBlank() }?.let { BengaliFormatters.dateIsoToUtcMillis(it) }
    val initialEndMillis =
      rangeEndIso.takeIf { it.isNotBlank() }?.let { BengaliFormatters.dateIsoToUtcMillis(it) }
    val dateRangePickerState =
      rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartMillis,
        initialSelectedEndDateMillis = initialEndMillis,
      )

    DatePickerDialog(
      onDismissRequest = { showCustomRangePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val startMs = dateRangePickerState.selectedStartDateMillis
            val endMs = dateRangePickerState.selectedEndDateMillis ?: startMs
            if (startMs != null && endMs != null) {
              val sIso = BengaliFormatters.millisToDateIso(startMs)
              val eIso = BengaliFormatters.millisToDateIso(endMs)
              onSelectCustomRange(sIso, eIso)
            }
            showCustomRangePicker = false
          },
          enabled = dateRangePickerState.selectedStartDateMillis != null,
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomRangePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DateRangePicker(
        state = dateRangePickerState,
        title = {
          Text(
            text = strings.pieCustomRangeDialogTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
          )
        },
        showModeToggle = false,
        modifier = Modifier.height(480.dp),
      )
    }
  }
}

@Composable
fun PlaceTopSpendingCard(
  places: List<PlaceSummary>,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  Card(
    modifier = modifier.fillMaxWidth().testTag("place_top_spending_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text(
        text = strings.placeTopSpendingTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      if (places.isEmpty()) {
        Text(
          text = strings.noPlaceData,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          places.forEachIndexed { idx, item ->
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                  ) {
                    Text(
                      text = BengaliFormatters.formatInt(idx + 1, lang),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = item.placeName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "(${BengaliFormatters.formatInt(item.count, lang)} ${strings.timesSuffix})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = BengaliFormatters.formatTakaMasked(item.total, hideBalance, language = lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(modifier = Modifier.height(5.dp))
              LinearProgressIndicator(
                progress = { item.ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun TopPurchasedItemsCard(
  items: List<ItemPurchaseSummary>,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  Card(
    modifier = modifier.fillMaxWidth().testTag("top_purchased_items_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text(
        text = strings.topPurchasedItemsTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      if (items.isEmpty()) {
        Text(
          text = strings.noPurchasedItemsData,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items.forEachIndexed { idx, item ->
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = CircleShape,
                  ) {
                    Text(
                      text = BengaliFormatters.formatInt(idx + 1, lang),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "(${BengaliFormatters.formatInt(item.count, lang)} ${strings.timesSuffix})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = BengaliFormatters.formatTakaMasked(item.total, hideBalance, language = lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(modifier = Modifier.height(5.dp))
              LinearProgressIndicator(
                progress = { item.ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun DailySpendingBarChartCard(
  dailyPoints: List<DailySpendingPoint>,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val maxDaily = remember(dailyPoints) { dailyPoints.maxOfOrNull { it.total } ?: 0.0 }
  val activeDays = remember(dailyPoints) { dailyPoints.filter { it.total > 0.0 } }
  val avgDaily =
    remember(dailyPoints) {
      if (activeDays.isEmpty()) 0.0 else activeDays.sumOf { it.total } / activeDays.size
    }

  var selectedDayIndex by remember(dailyPoints) {
    mutableIntStateOf(
      dailyPoints.indexOfLast { it.total > 0.0 }.takeIf { it >= 0 } ?: 0
    )
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("daily_bar_chart_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.dailyChartTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (maxDaily > 0.0) {
          Text(
            text = "${strings.avgPrefix} ${BengaliFormatters.formatTakaMasked(avgDaily, hideBalance, language = lang)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (maxDaily <= 0.0 || dailyPoints.isEmpty()) {
        Text(
          text = strings.noDailyData,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val selectedPoint = dailyPoints.getOrNull(selectedDayIndex)
        if (selectedPoint != null) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = BengaliFormatters.formatBengaliShortDate(selectedPoint.dateIso, lang),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "•",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = BengaliFormatters.formatTakaMasked(selectedPoint.total, hideBalance, language = lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val barPrimary = MaterialTheme.colorScheme.primary
        val barMuted = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        val barEmpty = MaterialTheme.colorScheme.surfaceVariant
        val avgLineColor = MaterialTheme.colorScheme.secondary

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(160.dp)
              .pointerInput(dailyPoints) {
                detectTapGestures { offset ->
                  val count = dailyPoints.size
                  if (count > 0 && size.width > 0) {
                    val slotWidth = size.width.toFloat() / count
                    val idx = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                    selectedDayIndex = idx
                  }
                }
              }
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val count = dailyPoints.size
            if (count == 0) return@Canvas
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.64f).coerceAtLeast(3.dp.toPx())
            val chartHeight = size.height - 6.dp.toPx()

            if (avgDaily > 0.0 && maxDaily > 0.0) {
              val avgY =
                (chartHeight - ((avgDaily / maxDaily).toFloat() * chartHeight) + 3.dp.toPx())
                  .takeIf { it.isFinite() } ?: chartHeight
              drawLine(
                color = avgLineColor.copy(alpha = 0.7f),
                start = Offset(0f, avgY),
                end = Offset(size.width, avgY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
              )
            }

            dailyPoints.forEachIndexed { idx, pt ->
              val left = idx * slotWidth + (slotWidth - barWidth) / 2f
              val ratio =
                (pt.total / maxDaily).toFloat().takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
              val barHeight =
                if (pt.total > 0.0) (ratio * chartHeight).coerceAtLeast(6.dp.toPx())
                else 3.dp.toPx()
              val top = size.height - barHeight
              val color =
                when {
                  pt.total <= 0.0 -> barEmpty
                  idx == selectedDayIndex -> barPrimary
                  else -> barMuted
                }
              drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        val lastDay = dailyPoints.last().dayOfMonth
        val midDay = (lastDay / 2f).roundToInt()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = BengaliFormatters.formatInt(1, lang),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = BengaliFormatters.formatInt(midDay, lang),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = BengaliFormatters.formatInt(lastDay, lang),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun SixMonthIncomeExpenseChartCard(
  points: List<MonthlyIncomeExpensePoint>,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  val maxAmount =
    remember(points) { points.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0.0 }
  var selectedIndex by remember(points) {
    mutableIntStateOf(
      points.indexOfLast { it.income > 0.0 || it.expense > 0.0 }.takeIf { it >= 0 }
        ?: (points.lastIndex.coerceAtLeast(0))
    )
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("six_month_income_expense_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.sixMonthIncomeExpenseTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ChartLegendDot(
            label = strings.incomeLegendLabel,
            color = semantic.neededContent,
          )
          ChartLegendDot(
            label = strings.expenseLegendLabel,
            color = semantic.unneededContent,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      val selected = points.getOrNull(selectedIndex)
      if (selected != null) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = BengaliFormatters.formatBengaliMonthYear(selected.yearMonth, lang),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text =
                  "${strings.incomeLegendLabel}: ${BengaliFormatters.formatTakaMasked(selected.income, hideBalance, language = lang)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = semantic.neededContent,
              )
              Text(
                text =
                  "${strings.expenseLegendLabel}: ${BengaliFormatters.formatTakaMasked(selected.expense, hideBalance, language = lang)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = semantic.unneededContent,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (points.isEmpty()) {
        Text(
          text = strings.noChartData,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val incomeColor = semantic.neededContent
        val expenseColor = semantic.unneededContent
        val emptyTrackColor = MaterialTheme.colorScheme.surfaceVariant
        val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(160.dp)
              .pointerInput(points) {
                detectTapGestures { offset ->
                  val count = points.size
                  if (count > 0 && size.width > 0) {
                    val slotW = size.width.toFloat() / count
                    selectedIndex = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                  }
                }
              }
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val count = points.size
            if (count == 0) return@Canvas
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
            val gap = (barW * 0.28f).coerceAtLeast(2.dp.toPx())
            val chartH = size.height - 6.dp.toPx()

            points.forEachIndexed { idx, pt ->
              val slotLeft = idx * slotW
              if (idx == selectedIndex) {
                drawRoundRect(
                  color = highlightBg,
                  topLeft = Offset(slotLeft + 2.dp.toPx(), 0f),
                  size = Size((slotW - 4.dp.toPx()).coerceAtLeast(1f), size.height),
                  cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
              }

              val totalPairWidth = barW * 2f + gap
              val pairLeft = slotLeft + (slotW - totalPairWidth) / 2f

              val incomeRatio =
                if (maxAmount > 0.0) (pt.income / maxAmount).toFloat().coerceIn(0f, 1f) else 0f
              val expenseRatio =
                if (maxAmount > 0.0) (pt.expense / maxAmount).toFloat().coerceIn(0f, 1f) else 0f

              val incH =
                if (pt.income > 0.0) (incomeRatio * chartH).coerceAtLeast(6.dp.toPx())
                else 3.dp.toPx()
              val expH =
                if (pt.expense > 0.0) (expenseRatio * chartH).coerceAtLeast(6.dp.toPx())
                else 3.dp.toPx()

              drawRoundRect(
                color = if (pt.income > 0.0) incomeColor else emptyTrackColor,
                topLeft = Offset(pairLeft, size.height - incH),
                size = Size(barW, incH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              )
              drawRoundRect(
                color = if (pt.expense > 0.0) expenseColor else emptyTrackColor,
                topLeft = Offset(pairLeft + barW + gap, size.height - expH),
                size = Size(barW, expH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
          points.forEachIndexed { idx, pt ->
            Text(
              text = pt.monthLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
              color =
                if (idx == selectedIndex) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChartLegendDot(
  label: String,
  color: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun CategoryBudgetProgressCard(
  items: List<CategoryBudgetProgressItem>,
  onCategoryClick: (CategoryBudgetProgressItem) -> Unit,
  modifier: Modifier = Modifier,
  hideBalance: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  Card(
    modifier = modifier.fillMaxWidth().testTag("category_budget_progress_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = strings.categoryBudgetProgressTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      items.forEach { item ->
        val cat = item.categoryItem
        val hasBudget = item.budget > 0.0
        val barColor =
          when {
            item.ratio > 1.0f -> semantic.unneededContent
            item.ratio >= 0.8f -> semantic.warningContent
            else -> semantic.neededContent
          }
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onCategoryClick(item) }
              .minimumInteractiveComponentSize()
              .padding(horizontal = 6.dp, vertical = 8.dp)
              .testTag("category_budget_item_${cat.id}"),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(cat.accentColor.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = cat.icon,
                contentDescription = cat.label(lang),
                tint = cat.accentColor,
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              text = cat.label(lang),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (hasBudget) {
              Text(
                text =
                  "${BengaliFormatters.formatTakaMasked(item.spent, hideBalance, language = lang)} / ${BengaliFormatters.formatTakaMasked(item.budget, hideBalance, language = lang)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Surface(
                color = barColor.copy(alpha = 0.14f),
                shape = CircleShape,
              ) {
                Text(
                  text = BengaliFormatters.formatPercentBengali(item.ratio, lang),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = barColor,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            } else {
              Text(
                text =
                  if (item.spent > 0.0) {
                    "${BengaliFormatters.formatTakaMasked(item.spent, hideBalance, language = lang)} · ${strings.categoryBudgetSetHint}"
                  } else {
                    strings.categoryBudgetSetHint
                  },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
              )
            }
          }

          if (hasBudget) {
            LinearProgressIndicator(
              progress = { item.ratio.coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
              color = barColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
            )
          }
        }
      }
    }
  }
}
