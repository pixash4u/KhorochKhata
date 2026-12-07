package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseEntity
import com.example.data.MonthlyBudgetEntity
import com.example.ui.components.ExpenseRowCard
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@Composable
fun HomeScreen(
  uiState: ExpenseTrackerUiState,
  onToggleShowAllMonth: (Boolean) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onSelectCategoryFilter: (String?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onQuickAddExpense: () -> Unit,
  onEditExpense: (ExpenseEntity) -> Unit,
  onDeleteExpense: (ExpenseEntity) -> Unit,
  onSetOrEditBudget: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val displayedExpenses =
    if (uiState.homeShowAllMonth) uiState.filteredHomePeriodExpenses else uiState.filteredTodayExpenses
  val hideBalance = uiState.isBalanceHidden
  var visibleCount by
    rememberSaveable(
      uiState.homeShowAllMonth,
      uiState.activeOpenPeriod.id,
      uiState.selectedCategoryFilterKey,
      uiState.searchQuery,
    ) {
      mutableIntStateOf(30)
    }
  val visibleExpenses =
    remember(displayedExpenses, visibleCount) { displayedExpenses.take(visibleCount) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. White 24dp rounded Budget Ring + Today / Remaining Summary Card + 1 muted line under it
      item(key = "home_summary_card") {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val periodBudgetAmount = uiState.homePeriodBudget
          HomeBudgetRingCard(
            todayTotal = uiState.todayTotal,
            periodTotal = uiState.homePeriodTotal,
            budgetAmount = periodBudgetAmount,
            progressRatio = uiState.homePeriodBudgetRatio,
            isWarning80 = uiState.homePeriodBudgetWarning80,
            isExceeded = uiState.homePeriodBudgetExceeded,
            hideBalance = hideBalance,
            onSetOrEditBudget = onSetOrEditBudget,
          )

          if (periodBudgetAmount > 0.0) {
            val mutedLine =
              uiState.homePaceResult?.formattedHint
                ?: run {
                  val budgetStr =
                    BengaliFormatters.formatTakaMasked(periodBudgetAmount, hideBalance, language = lang)
                  if (lang == AppLanguage.ENGLISH) "Budget $budgetStr" else "মাসের বাজেট $budgetStr"
                }

            Text(
              text = mutedLine,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("home_budget_muted_line"),
            )

            if (uiState.homePeriodTotal > periodBudgetAmount) {
              Text(
                text = strings.homeMonthlyBudgetExceededWarning,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("home_budget_exceeded_warning"),
              )
            }
          }

          val incomeStr =
            BengaliFormatters.formatTakaMasked(uiState.homePeriodIncomeTotal, hideBalance, language = lang)
          val savingsStr =
            BengaliFormatters.formatTakaMasked(uiState.homePeriodSavings, hideBalance, language = lang)
          val fullSavingsLine = String.format(strings.homeIncomeSavingsFormat, incomeStr, savingsStr)
          val isNegativeSavings = uiState.homePeriodSavings < 0.0 && !hideBalance
          val errorColor = MaterialTheme.colorScheme.error
          val annotatedSavingsLine = buildAnnotatedString {
            append(fullSavingsLine)
            if (isNegativeSavings) {
              val idx = fullSavingsLine.lastIndexOf(savingsStr)
              if (idx >= 0) {
                addStyle(
                  SpanStyle(color = errorColor, fontWeight = FontWeight.SemiBold),
                  start = idx,
                  end = idx + savingsStr.length,
                )
              }
            }
          }
          Text(
            text = annotatedSavingsLine,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("home_income_savings_line"),
          )
        }
      }

      // 2. Segmented Switch ("আজ | এই মাস") + Search Bar + Active Period Range / Category Filters
      item(key = "filter_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          HomeSegmentedModeSwitch(
            showAllMonth = uiState.homeShowAllMonth,
            onToggleShowAllMonth = onToggleShowAllMonth,
          )

          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = {
                    onSearchQueryChange("")
                    focusManager.clearFocus()
                    keyboardController?.hide()
                  },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.clearSearchCd,
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
              KeyboardActions(
                onSearch = {
                  focusManager.clearFocus()
                  keyboardController?.hide()
                }
              ),
            modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
          )

          AnimatedVisibility(
            visible = uiState.homeShowAllMonth,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("home_active_period_badge"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = uiState.activePeriodLabel.ifBlank {
                      BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text =
                      BengaliFormatters.formatTakaMasked(
                        uiState.homePeriodTotal,
                        hideBalance,
                        language = lang,
                      ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = uiState.selectedCategoryFilterKey == null,
                  onClick = { onSelectCategoryFilter(null) },
                  label = { Text(strings.allCategoriesChip) },
                )
                uiState.visibleCategories.forEach { cat ->
                  FilterChip(
                    selected = uiState.selectedCategoryFilterKey == cat.key,
                    onClick = { onSelectCategoryFilter(cat.key) },
                    label = { Text(cat.label(lang)) },
                  )
                }
              }
            }
          }
        }
      }

      // 3. Section Header
      item(key = "section_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val periodHeading =
            uiState.activePeriodLabel.ifBlank {
              BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)
            }
          Text(
            text =
              if (uiState.homeShowAllMonth) {
                "$periodHeading${strings.monthExpensesSuffix}"
              } else {
                strings.todayExpensesHeading
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          if (displayedExpenses.isNotEmpty()) {
            val subTotal =
              if (uiState.homeShowAllMonth) uiState.filteredHomePeriodTotal else uiState.filteredTodayTotal
            Text(
              text = BengaliFormatters.formatTakaMasked(subTotal, hideBalance, language = lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // 4. Expenses List (grouped white card with hairline dividers) or Empty State
      if (displayedExpenses.isEmpty()) {
        item(key = "empty_expenses") {
          EmptyExpensesCard(
            isMonthlyMode = uiState.homeShowAllMonth,
            isSearchActive = uiState.searchQuery.isNotBlank(),
            onClearSearch = { onSearchQueryChange("") },
            onQuickAddExpense = onQuickAddExpense,
          )
        }
      } else {
        item(key = "expenses_grouped_list") {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              visibleExpenses.forEachIndexed { index, expense ->
                ExpenseRowCard(
                  expense = expense,
                  categories = uiState.categories,
                  showFullDate = uiState.homeShowAllMonth,
                  onEdit = { onEditExpense(expense) },
                  onDelete = { onDeleteExpense(expense) },
                  asGroupedRow = true,
                  showDivider = index < visibleExpenses.lastIndex,
                  hideBalance = hideBalance,
                  shopName = uiState.shopOverview.shopNameByExpenseId[expense.id],
                )
              }
            }
          }
        }

        if (displayedExpenses.size > visibleExpenses.size) {
          item(key = "home_load_more") {
            Box(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              OutlinedButton(
                onClick = { visibleCount += 30 },
                modifier = Modifier.height(48.dp).testTag("home_load_more_button"),
              ) {
                Text(strings.loadMoreButton)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeBudgetRingCard(
  todayTotal: Double,
  periodTotal: Double,
  budgetAmount: Double,
  progressRatio: Float,
  isWarning80: Boolean,
  isExceeded: Boolean,
  hideBalance: Boolean,
  onSetOrEditBudget: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  val hasBudget = budgetAmount > 0.0
  val trackColor = MaterialTheme.colorScheme.secondaryContainer
  val ringColor =
    when {
      isExceeded -> MaterialTheme.colorScheme.error
      isWarning80 -> semantic.warningContent
      else -> MaterialTheme.colorScheme.primary
    }
  val sweepRatio = if (hasBudget) progressRatio.coerceIn(0f, 1f) else 0f
  val pctText =
    if (hasBudget) BengaliFormatters.formatPercentBengali(progressRatio, lang)
    else BengaliFormatters.formatPercentBengali(0f, lang)

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("today_total_card"),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    tonalElevation = 0.dp,
    shadowElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Left: Budget Ring (12dp stroke, % spent, "খরচ হয়েছে" under it)
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier.size(108.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            drawArc(
              color = trackColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (sweepRatio > 0f) {
              drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * sweepRatio,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )
            }
          }
          Text(
            text = pctText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = strings.spentRingCaption,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      // Right: Stacked Today Total & Remaining Budget
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = strings.todayShortLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = BengaliFormatters.formatTakaMasked(todayTotal, hideBalance, language = lang),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("today_total_amount"),
          )
        }

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onSetOrEditBudget)
              .minimumInteractiveComponentSize()
              .padding(vertical = 2.dp)
              .testTag("set_budget_button"),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (hasBudget) {
            val remaining = budgetAmount - periodTotal
            val isOver = remaining < 0.0
            Text(
              text = if (isOver) strings.overBudgetLabel else strings.budgetRemainingShortLabel,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                BengaliFormatters.formatTakaMasked(
                  kotlin.math.abs(remaining),
                  hideBalance,
                  language = lang,
                ),
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color =
                if (isOver && !hideBalance) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Text(
              text = strings.budgetRemainingShortLabel,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = strings.setBudgetShort,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeSegmentedModeSwitch(
  showAllMonth: Boolean,
  onToggleShowAllMonth: (Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = Modifier.fillMaxWidth().height(48.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      SegmentedOptionPill(
        label = strings.homeTodayPill,
        selected = !showAllMonth,
        onClick = { onToggleShowAllMonth(false) },
        modifier = Modifier.weight(1f).testTag("tab_today_expenses"),
      )
      SegmentedOptionPill(
        label = strings.homeMonthPill,
        selected = showAllMonth,
        onClick = { onToggleShowAllMonth(true) },
        modifier = Modifier.weight(1f).testTag("tab_month_expenses"),
      )
    }
  }
}

@Composable
private fun SegmentedOptionPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color =
      if (selected) MaterialTheme.colorScheme.primary
      else androidx.compose.ui.graphics.Color.Transparent,
    modifier = modifier.fillMaxSize(),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MonthSelectorRow(
  yearMonth: String,
  monthlyTotal: Double?,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().testTag("month_selector_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onPrevMonth,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_month_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ChevronLeft,
          contentDescription = strings.prevMonthCd,
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = BengaliFormatters.formatBengaliMonthYear(yearMonth, lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (monthlyTotal != null) {
          Text(
            text =
              "${strings.monthlyTotalPrefix} ${BengaliFormatters.formatTaka(monthlyTotal, language = lang)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      IconButton(
        onClick = onNextMonth,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("next_month_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = strings.nextMonthCd,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun EmptyExpensesCard(
  isMonthlyMode: Boolean,
  isSearchActive: Boolean,
  onClearSearch: () -> Unit,
  onQuickAddExpense: () -> Unit,
) {
  val strings = LocalAppStrings.current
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector =
          if (isSearchActive) Icons.Rounded.Search else Icons.AutoMirrored.Rounded.ReceiptLong,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(44.dp),
      )
      Text(
        text =
          when {
            isSearchActive -> strings.noSearchResultsTitle
            isMonthlyMode -> strings.emptyMonthTitle
            else -> strings.emptyTodayTitle
          },
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (isSearchActive) {
        OutlinedButton(
          onClick = onClearSearch,
          modifier = Modifier.height(48.dp),
        ) {
          Text(strings.clearSearchCd)
        }
      } else {
        Button(
          onClick = onQuickAddExpense,
          modifier = Modifier.height(48.dp).testTag("empty_state_add_button"),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.addExpenseButton)
        }
      }
    }
  }
}
