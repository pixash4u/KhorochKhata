package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.CategoryPieChartCard
import com.example.ui.components.DailySpendingBarChartCard
import com.example.ui.components.NeededVsUnneededCard
import com.example.ui.components.PlaceTopSpendingCard
import com.example.ui.components.TopPurchasedItemsCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.ui.viewmodel.PieChartDateRange
import com.example.util.BengaliFormatters

@Composable
fun MonthlyReportScreen(
  uiState: ExpenseTrackerUiState,
  onShiftMonth: (Int) -> Unit,
  onSetOrEditBudget: () -> Unit,
  onSelectPieRange: (PieChartDateRange) -> Unit,
  onSelectCustomPieRange: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val activeDaysCount = uiState.dailySpendingPoints.count { it.total > 0.0 }
  val avgPerActiveDay =
    if (activeDaysCount > 0) {
      (uiState.monthlyTotal / activeDaysCount).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    } else {
      0.0
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "report_month_selector") {
        MonthSelectorRow(
          yearMonth = uiState.selectedYearMonth,
          monthlyTotal = null,
          onPrevMonth = { onShiftMonth(-1) },
          onNextMonth = { onShiftMonth(1) },
        )
      }

      item(key = "report_summary") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("monthly_summary_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Text(
              text =
                "${BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)}${strings.reportMonthTotalSuffix}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = BengaliFormatters.formatTaka(uiState.monthlyTotal, language = lang),
              style = MaterialTheme.typography.displaySmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("monthly_total_amount"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ReportMiniStat(
                label = strings.dailyAvgLabel,
                value = BengaliFormatters.formatTaka(avgPerActiveDay, language = lang),
                modifier = Modifier.weight(1f),
              )
              ReportMiniStat(
                label = strings.totalEntriesLabel,
                value = BengaliFormatters.formatInt(uiState.monthlyExpenses.size, lang),
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item(key = "report_budget") {
        BudgetProgressCard(
          yearMonth = uiState.selectedYearMonth,
          monthlyTotal = uiState.monthlyTotal,
          budget = uiState.monthlyBudget,
          progressRatio = uiState.budgetProgressRatio,
          isWarning80 = uiState.isBudgetWarning80,
          isExceeded = uiState.isBudgetExceeded,
          onSetOrEditBudget = onSetOrEditBudget,
        )
      }

      item(key = "report_needed_vs_unneeded") {
        NeededVsUnneededCard(
          neededTotal = uiState.monthlyNeededTotal,
          unneededTotal = uiState.monthlyUnneededTotal,
        )
      }

      item(key = "report_pie_chart") {
        CategoryPieChartCard(
          summaries = uiState.pieCategorySummaries,
          totalAmount = uiState.pieChartTotal,
          entriesCount = uiState.pieChartEntriesCount,
          selectedRange = uiState.pieChartRange,
          rangeStartIso = uiState.pieRangeStartIso,
          rangeEndIso = uiState.pieRangeEndIso,
          previousPeriodTotal = uiState.pieChartPreviousTotal,
          onSelectRange = onSelectPieRange,
          onSelectCustomRange = onSelectCustomPieRange,
        )
      }

      item(key = "report_top_items") {
        TopPurchasedItemsCard(items = uiState.topPurchasedItems)
      }

      item(key = "report_top_places") {
        PlaceTopSpendingCard(places = uiState.topPlaces)
      }

      item(key = "report_daily_bar_chart") {
        DailySpendingBarChartCard(dailyPoints = uiState.dailySpendingPoints)
      }
    }
  }
}

@Composable
private fun ReportMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
      ),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
