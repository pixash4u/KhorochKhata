package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.IncomeEntity
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.CategoryBudgetDialog
import com.example.ui.components.CategoryBudgetProgressCard
import com.example.ui.components.CategoryPieChartCard
import com.example.ui.components.DailySpendingBarChartCard
import com.example.ui.components.LocalInsightsCard
import com.example.ui.components.NeededVsUnneededCard
import com.example.ui.components.PeriodComparisonCard
import com.example.ui.components.PlaceTopSpendingCard
import com.example.ui.components.SixMonthIncomeExpenseChartCard
import com.example.ui.components.TopPurchasedItemsCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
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
  onOpenPdfDialog: () -> Unit = {},
  onUpdateCategoryBudget: (categoryId: Long, monthlyBudget: Double?) -> Unit = { _, _ -> },
  onEditIncome: (IncomeEntity) -> Unit = {},
  onDeleteIncome: (IncomeEntity) -> Unit = {},
  onOpenClosePeriodSheet: () -> Unit = {},
  onOpenPeriodHistory: () -> Unit = {},
  onOpenYearlyReport: () -> Unit = {},
  onOpenSearch: () -> Unit = {},
  onOpenShops: () -> Unit = {},
  onOpenPayShops: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val hideBalance = uiState.isBalanceHidden

  var showIncomeTab by rememberSaveable { mutableStateOf(false) }
  var budgetEditingCategory by remember { mutableStateOf<CategoryItem?>(null) }

  val periodLabel =
    uiState.selectedPeriodLabel.ifBlank {
      BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)
    }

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
      item(key = "report_period_selector") {
        PeriodSelectorRow(
          periodLabel = periodLabel,
          canPrev = uiState.canSelectPrevPeriod,
          canNext = uiState.canSelectNextPeriod,
          onPrevPeriod = { onShiftMonth(-1) },
          onNextPeriod = { onShiftMonth(1) },
        )
      }

      item(key = "report_period_actions") {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (uiState.selectedPeriod.isOpen) {
            Button(
              onClick = onOpenClosePeriodSheet,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(44.dp).testTag("report_close_period_button"),
            ) {
              Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.closePeriodButton, fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = onOpenPeriodHistory,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(44.dp).testTag("report_period_history_button"),
          ) {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.periodHistoryTitle)
          }
          OutlinedButton(
            onClick = onOpenYearlyReport,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(44.dp).testTag("report_yearly_button"),
          ) {
            Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.yearlyReportTitle)
          }
          OutlinedButton(
            onClick = onOpenSearch,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(44.dp).testTag("report_search_button"),
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.searchIconCd)
          }
        }
      }

      item(key = "report_tab_switch") {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth().height(46.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(false to strings.reportTabSummary, true to strings.reportTabIncome)
              .forEach { (isIncome, label) ->
                val selected = showIncomeTab == isIncome
                Surface(
                  onClick = { showIncomeTab = isIncome },
                  shape = RoundedCornerShape(50),
                  color =
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                  modifier =
                    Modifier.weight(1f)
                      .fillMaxSize()
                      .testTag(if (isIncome) "report_tab_income" else "report_tab_summary"),
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color =
                        if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
          }
        }
      }

      if (showIncomeTab) {
        item(key = "income_month_header") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("income_tab_summary_card"),
            shape = RoundedCornerShape(22.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = semantic.neededContainer.copy(alpha = 0.72f)
              ),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
              Text(
                text = strings.monthlyIncomeLabel,
                style = MaterialTheme.typography.titleMedium,
                color = semantic.neededContent,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = BengaliFormatters.formatTakaMasked(uiState.monthlyIncomeTotal, hideBalance, language = lang),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = semantic.neededContent,
                modifier = Modifier.testTag("income_tab_total_amount"),
              )
            }
          }
        }

        if (uiState.monthlyIncomes.isEmpty()) {
          item(key = "income_empty_state") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccountBalanceWallet,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                  modifier = Modifier.size(40.dp),
                )
                Text(
                  text = strings.emptyMonthIncomeTitle,
                  style = MaterialTheme.typography.titleMedium,
                  textAlign = TextAlign.Center,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          item(key = "income_list_card") {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                uiState.monthlyIncomes.forEachIndexed { index, income ->
                  IncomeRowItem(
                    income = income,
                    incomeCategories = uiState.incomeCategories,
                    hideBalance = hideBalance,
                    onEdit = { onEditIncome(income) },
                    onDelete = { onDeleteIncome(income) },
                    showDivider = index < uiState.monthlyIncomes.lastIndex,
                  )
                }
              }
            }
          }
        }
      } else {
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
                text = "$periodLabel${strings.reportMonthTotalSuffix}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = BengaliFormatters.formatTakaMasked(uiState.monthlyTotal, hideBalance, language = lang),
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
                  value = BengaliFormatters.formatTakaMasked(avgPerActiveDay, hideBalance, language = lang),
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

        item(key = "report_income_savings") {
          val savingsColor =
            if (uiState.monthlySavings < 0.0 && !hideBalance) MaterialTheme.colorScheme.error
            else semantic.neededContent
          Card(
            modifier = Modifier.fillMaxWidth().testTag("report_income_savings_card"),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ReportMiniStat(
                  label = strings.monthlyIncomeLabel,
                  value = BengaliFormatters.formatTakaMasked(uiState.monthlyIncomeTotal, hideBalance, language = lang),
                  valueColor = semantic.neededContent,
                  modifier = Modifier.weight(1f),
                )
                ReportMiniStat(
                  label = strings.monthlySavingsLabel,
                  value = BengaliFormatters.formatTakaMasked(uiState.monthlySavings, hideBalance, language = lang),
                  valueColor = savingsColor,
                  modifier = Modifier.weight(1f),
                )
                ReportMiniStat(
                  label = strings.savingsPercentLabel,
                  value = BengaliFormatters.formatPercentBengali(uiState.monthlySavingsPercent, lang),
                  valueColor = savingsColor,
                  modifier = Modifier.weight(0.85f),
                )
              }
              if (uiState.periodSavingsDeposited > 0.0 ||
                uiState.selectedPeriodCreditSpent > 0.0 ||
                uiState.selectedPeriodCashSpent > 0.0
              ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (uiState.periodSavingsDeposited > 0.0) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings.periodSavingsLabel,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text =
                        BengaliFormatters.formatTakaMasked(
                          uiState.periodSavingsDeposited,
                          hideBalance,
                          language = lang,
                        ),
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                if (uiState.selectedPeriodCreditSpent > 0.0) {
                  val creditStr =
                    BengaliFormatters.formatTakaMasked(
                      uiState.selectedPeriodCreditSpent,
                      hideBalance,
                      language = lang,
                    )
                  val cashStr =
                    BengaliFormatters.formatTakaMasked(
                      uiState.selectedPeriodCashSpent,
                      hideBalance,
                      language = lang,
                    )
                  Text(
                    text = String.format(strings.periodCreditCashSplitFormat, creditStr, cashStr),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.warningContent,
                  )
                }
              }
            }
          }
        }

        if (uiState.shopOverview.totalOwed > 0.001 || uiState.shopOverview.activeSummaries.isNotEmpty()) {
          item(key = "report_shop_credit_summary") {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("report_shop_credit_card"),
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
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
                    text = strings.shopCreditCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      BengaliFormatters.formatTakaMasked(
                        uiState.shopOverview.totalOwed,
                        hideBalance,
                        language = lang,
                      ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (uiState.shopOverview.totalOwed > 0.001) semantic.warningContent
                      else MaterialTheme.colorScheme.primary,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = onOpenShops,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp),
                  ) {
                    Text(strings.shopCreditCardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  if (uiState.shopOverview.totalOwed > 0.001) {
                    FilledTonalButton(
                      onClick = onOpenPayShops,
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                      Text(
                        strings.payShopsAfterSalaryTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        item(key = "report_period_comparison") {
          PeriodComparisonCard(
            comparison = uiState.periodComparison,
            hideBalance = hideBalance,
          )
        }

        item(key = "report_period_insights") {
          LocalInsightsCard(insights = uiState.periodInsights)
        }

        item(key = "report_six_month_income_expense") {
          SixMonthIncomeExpenseChartCard(
            points = uiState.sixMonthIncomeExpensePoints,
            hideBalance = hideBalance,
          )
        }

        item(key = "report_monthly_pdf") {
          FilledTonalButton(
            onClick = onOpenPdfDialog,
            shape = RoundedCornerShape(16.dp),
            modifier =
              Modifier.fillMaxWidth().height(48.dp).testTag("report_monthly_pdf_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.monthlyPdfTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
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
            periodLabelOverride = periodLabel,
            hideBalance = hideBalance,
          )
        }

        if (uiState.categoryBudgetProgressList.isNotEmpty()) {
          item(key = "report_category_budgets") {
            CategoryBudgetProgressCard(
              items = uiState.categoryBudgetProgressList,
              onCategoryClick = { budgetEditingCategory = it.categoryItem },
              hideBalance = hideBalance,
            )
          }
        }

        item(key = "report_needed_vs_unneeded") {
          NeededVsUnneededCard(
            neededTotal = uiState.monthlyNeededTotal,
            unneededTotal = uiState.monthlyUnneededTotal,
            hideBalance = hideBalance,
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
            hideBalance = hideBalance,
          )
        }

        item(key = "report_top_items") {
          TopPurchasedItemsCard(
            items = uiState.topPurchasedItems,
            hideBalance = hideBalance,
          )
        }

        item(key = "report_top_places") {
          PlaceTopSpendingCard(
            places = uiState.topPlaces,
            hideBalance = hideBalance,
          )
        }

        item(key = "report_daily_bar_chart") {
          DailySpendingBarChartCard(
            dailyPoints = uiState.dailySpendingPoints,
            hideBalance = hideBalance,
          )
        }
      }
    }
  }

  budgetEditingCategory?.let { cat ->
    CategoryBudgetDialog(
      category = cat,
      onDismiss = { budgetEditingCategory = null },
      onSave = { budget ->
        onUpdateCategoryBudget(cat.id, budget)
        budgetEditingCategory = null
      },
    )
  }
}

@Composable
private fun PeriodSelectorRow(
  periodLabel: String,
  canPrev: Boolean,
  canNext: Boolean,
  onPrevPeriod: () -> Unit,
  onNextPeriod: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().testTag("period_selector_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onPrevPeriod,
        enabled = canPrev,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_period_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ChevronLeft,
          contentDescription = strings.prevPeriodCd,
          tint =
            if (canPrev) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        )
      }

      Text(
        text = periodLabel,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
      )

      IconButton(
        onClick = onNextPeriod,
        enabled = canNext,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("next_period_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = strings.nextPeriodCd,
          tint =
            if (canNext) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        )
      }
    }
  }
}

@Composable
private fun IncomeRowItem(
  income: IncomeEntity,
  incomeCategories: List<CategoryItem>,
  hideBalance: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  showDivider: Boolean,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val category = CategoryCatalog.resolveForIncome(income.categoryId, income.category, incomeCategories)
  val primaryTitle = income.sourceName.ifBlank { category.label(lang) }
  val dateStr = BengaliFormatters.formatBengaliShortDate(income.dateIso, lang)
  val subtitle = "${category.label(lang)} · $dateStr"

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .testTag("income_row_${income.id}"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(category.accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = category.icon,
          contentDescription = category.label(lang),
          tint = category.accentColor,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = primaryTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (income.note.isNotBlank()) {
          Text(
            text = income.note,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = BengaliFormatters.formatTakaMasked(income.amount, hideBalance, language = lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = semantic.neededContent,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onEdit,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("edit_income_${income.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = strings.editAction,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("delete_income_${income.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = strings.deleteAction,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    if (showDivider) {
      HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = 0.8.dp,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }
  }
}

@Composable
private fun ReportMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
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
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
