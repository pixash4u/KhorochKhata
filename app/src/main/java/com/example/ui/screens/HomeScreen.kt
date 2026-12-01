package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.OfflinePin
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
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.ExpenseRowCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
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
    if (uiState.homeShowAllMonth) uiState.filteredMonthlyExpenses else uiState.filteredTodayExpenses
  var visibleCount by
    rememberSaveable(
      uiState.homeShowAllMonth,
      uiState.selectedYearMonth,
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 0. Personalized Greeting
      if (uiState.profileName.isNotBlank()) {
        item(key = "home_greeting") {
          Text(
            text = "${strings.homeGreetingPrefix} ${uiState.profileName.trim()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp).testTag("home_greeting_text"),
          )
        }
      }

      // 1. Today's Total Hero Card
      item(key = "hero_today") {
        TodayHeroCard(
          todayIso = uiState.todayIso,
          todayTotal = uiState.todayTotal,
          todayNeeded = uiState.todayNeededTotal,
          todayUnneeded = uiState.todayUnneededTotal,
          todayCount = uiState.todayExpenses.size,
        )
      }

      // 2. Monthly Budget Progress Strip (with 80% warning)
      item(key = "home_budget") {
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

      // 3. Today vs Monthly Filter Switch + Search Bar + Month Picker
      item(key = "filter_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HomeModeTabButton(
              title =
                "${strings.todayExpensesTab} (${BengaliFormatters.formatInt(uiState.todayExpenses.size, lang)})",
              selected = !uiState.homeShowAllMonth,
              onClick = { onToggleShowAllMonth(false) },
              modifier = Modifier.weight(1f).testTag("tab_today_expenses"),
            )
            HomeModeTabButton(
              title =
                "${strings.monthAllTab} (${BengaliFormatters.formatInt(uiState.monthlyExpenses.size, lang)})",
              selected = uiState.homeShowAllMonth,
              onClick = { onToggleShowAllMonth(true) },
              modifier = Modifier.weight(1f).testTag("tab_month_expenses"),
            )
          }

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
                  modifier = Modifier.testTag("clear_search_button"),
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
              MonthSelectorRow(
                yearMonth = uiState.selectedYearMonth,
                monthlyTotal = uiState.monthlyTotal,
                onPrevMonth = { onShiftMonth(-1) },
                onNextMonth = { onShiftMonth(1) },
              )

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = uiState.selectedCategoryFilterKey == null,
                  onClick = { onSelectCategoryFilter(null) },
                  label = { Text(strings.allCategoriesChip) },
                )
                uiState.categories.forEach { cat ->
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

      // 4. Section Header
      item(key = "section_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (uiState.homeShowAllMonth) {
                "${BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)}${strings.monthExpensesSuffix}"
              } else {
                strings.todayExpensesHeading
              },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (displayedExpenses.isNotEmpty()) {
            val subTotal =
              if (uiState.homeShowAllMonth) uiState.filteredMonthlyTotal else uiState.filteredTodayTotal
            Text(
              text = BengaliFormatters.formatTaka(subTotal, language = lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // 5. Expenses List or Empty State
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
        items(items = visibleExpenses, key = { it.id }) { expense ->
          ExpenseRowCard(
            expense = expense,
            categories = uiState.categories,
            showFullDate = uiState.homeShowAllMonth,
            onEdit = { onEditExpense(expense) },
            onDelete = { onDeleteExpense(expense) },
          )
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
private fun TodayHeroCard(
  todayIso: String,
  todayTotal: Double,
  todayNeeded: Double,
  todayUnneeded: Double,
  todayCount: Int,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val heroGradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primary,
          MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        )
    )
  val onPrimary = MaterialTheme.colorScheme.onPrimary

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(26.dp))
        .background(heroGradient)
        .padding(20.dp)
        .testTag("today_total_card")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = BengaliFormatters.formatBengaliDate(todayIso, lang),
          style = MaterialTheme.typography.labelLarge,
          color = onPrimary.copy(alpha = 0.9f),
        )
        Surface(
          color = onPrimary.copy(alpha = 0.16f),
          shape = CircleShape,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.OfflinePin,
              contentDescription = null,
              tint = onPrimary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = strings.offlineBadge,
              style = MaterialTheme.typography.labelSmall,
              color = onPrimary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = strings.todayTotalLabel,
        style = MaterialTheme.typography.titleMedium,
        color = onPrimary.copy(alpha = 0.92f),
      )

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = BengaliFormatters.formatTaka(todayTotal, language = lang),
          style = MaterialTheme.typography.displaySmall,
          fontWeight = FontWeight.Bold,
          color = onPrimary,
          modifier = Modifier.testTag("today_total_amount"),
        )
        Text(
          text = "(${BengaliFormatters.formatInt(todayCount, lang)}${strings.entriesCountSuffix})",
          style = MaterialTheme.typography.bodyMedium,
          color = onPrimary.copy(alpha = 0.85f),
          modifier = Modifier.padding(bottom = 6.dp),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HeroStatPill(
          icon = Icons.Rounded.CheckCircle,
          label = strings.neededLabel,
          amount = todayNeeded,
          bg = Color.White.copy(alpha = 0.16f),
          fg = onPrimary,
          modifier = Modifier.weight(1f),
        )
        HeroStatPill(
          icon = Icons.Rounded.HighlightOff,
          label = strings.unneededLabel,
          amount = todayUnneeded,
          bg = Color.White.copy(alpha = 0.16f),
          fg = onPrimary,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun HeroStatPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  amount: Double,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  Surface(
    color = bg,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = fg.copy(alpha = 0.85f),
        )
        Text(
          text = BengaliFormatters.formatTaka(amount, language = lang),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = fg,
        )
      }
    }
  }
}

@Composable
private fun HomeModeTabButton(
  title: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(48.dp),
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceContainerLow,
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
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
    shape = RoundedCornerShape(22.dp),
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
        imageVector =
          if (isSearchActive) Icons.Rounded.Search else Icons.AutoMirrored.Rounded.ReceiptLong,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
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
      Text(
        text = if (isSearchActive) strings.noSearchResultsTip else strings.emptyExpensesTip,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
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
