package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.data.ExpenseEntity
import com.example.data.IncomeEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.SearchCriteria
import com.example.util.SearchEntryTypeFilter
import com.example.util.SearchNecessityFilter
import com.example.util.SearchPeriodFilter
import com.example.util.SearchResultRow
import com.example.util.SearchSortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFilterScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onUpdateCriteria: ((SearchCriteria) -> SearchCriteria) -> Unit,
  onResetCriteria: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onEditExpense: (ExpenseEntity) -> Unit,
  onEditIncome: (IncomeEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val criteria = uiState.searchCriteria
  val results = uiState.searchResults
  val hideBalance = uiState.isBalanceHidden

  var minAmountText by remember(criteria.minAmount) {
    mutableStateOf(
      criteria.minAmount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var maxAmountText by remember(criteria.maxAmount) {
    mutableStateOf(
      criteria.maxAmount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var showCustomRangeDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.searchScreenTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("search_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          IconButton(
            onClick = onToggleBalanceHidden,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("search_hide_balance_button"),
          ) {
            Icon(
              imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = strings.hideBalanceCd,
            )
          }
          IconButton(
            onClick = onResetCriteria,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("search_reset_filters_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = strings.searchResetFiltersButton)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "search_input") {
          OutlinedTextField(
            value = criteria.query,
            onValueChange = { q -> onUpdateCriteria { it.copy(query = q) } },
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (criteria.query.isNotEmpty()) {
                IconButton(onClick = { onUpdateCriteria { it.copy(query = "") } }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.clearSearchCd)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("search_screen_input"),
          )
        }

        item(key = "search_totals_banner") {
          val countStr = BengaliFormatters.formatInt(results.matchCount, lang)
          val spentStr = BengaliFormatters.formatTakaMasked(results.totalSpent, hideBalance, language = lang)
          val incomeStr = BengaliFormatters.formatTakaMasked(results.totalIncome, hideBalance, language = lang)
          val netStr = BengaliFormatters.formatTakaMasked(results.netAmount, hideBalance, language = lang)
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("search_totals_banner"),
          ) {
            Text(
              text = String.format(strings.searchTotalsBannerFormat, countStr, spentStr, incomeStr, netStr),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        item(key = "search_filters_card") {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // Period filter row
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(
                  SearchPeriodFilter.ALL to strings.searchFilterPeriodAll,
                  SearchPeriodFilter.CURRENT to strings.searchFilterPeriodCurrent,
                  SearchPeriodFilter.PREVIOUS to strings.searchFilterPeriodPrevious,
                ).forEach { (opt, label) ->
                  FilterChip(
                    selected = criteria.periodFilter == opt,
                    onClick = { onUpdateCriteria { it.copy(periodFilter = opt) } },
                    label = { Text(label) },
                    modifier = Modifier.testTag("search_period_${opt.name.lowercase()}"),
                  )
                }
                FilterChip(
                  selected = criteria.periodFilter == SearchPeriodFilter.CUSTOM,
                  onClick = { showCustomRangeDialog = true },
                  label = { Text(strings.searchFilterPeriodCustom) },
                  modifier = Modifier.testTag("search_period_custom"),
                )
              }

              // Entry type + Necessity row
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(
                  SearchEntryTypeFilter.ALL to strings.searchFilterTypeAll,
                  SearchEntryTypeFilter.EXPENSE to strings.searchFilterTypeExpense,
                  SearchEntryTypeFilter.INCOME to strings.searchFilterTypeIncome,
                ).forEach { (typeOpt, label) ->
                  FilterChip(
                    selected = criteria.entryTypeFilter == typeOpt,
                    onClick = { onUpdateCriteria { it.copy(entryTypeFilter = typeOpt) } },
                    label = { Text(label) },
                    modifier = Modifier.testTag("search_type_${typeOpt.name.lowercase()}"),
                  )
                }

                if (criteria.entryTypeFilter != SearchEntryTypeFilter.INCOME) {
                  listOf(
                    SearchNecessityFilter.NEEDED to strings.searchFilterNeedYes,
                    SearchNecessityFilter.UNNEEDED to strings.searchFilterNeedNo,
                  ).forEach { (needOpt, label) ->
                    val selected = criteria.necessityFilter == needOpt
                    FilterChip(
                      selected = selected,
                      onClick = {
                        onUpdateCriteria {
                          it.copy(
                            necessityFilter = if (selected) SearchNecessityFilter.ALL else needOpt
                          )
                        }
                      },
                      label = { Text(label) },
                      modifier = Modifier.testTag("search_need_${needOpt.name.lowercase()}"),
                    )
                  }
                }
              }

              // Min / Max amount row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = minAmountText,
                  onValueChange = { raw ->
                    val clean = BengaliFormatters.sanitizeNumericInput(raw)
                    minAmountText = clean
                    onUpdateCriteria { it.copy(minAmount = BengaliFormatters.parseAmountInput(clean)) }
                  },
                  label = { Text(strings.searchMinAmountLabel) },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("search_min_amount_input"),
                )
                OutlinedTextField(
                  value = maxAmountText,
                  onValueChange = { raw ->
                    val clean = BengaliFormatters.sanitizeNumericInput(raw)
                    maxAmountText = clean
                    onUpdateCriteria { it.copy(maxAmount = BengaliFormatters.parseAmountInput(clean)) }
                  },
                  label = { Text(strings.searchMaxAmountLabel) },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("search_max_amount_input"),
                )
              }

              // Category multi-select chips
              val filterCategories =
                when (criteria.entryTypeFilter) {
                  SearchEntryTypeFilter.EXPENSE -> uiState.categories
                  SearchEntryTypeFilter.INCOME -> uiState.incomeCategories
                  SearchEntryTypeFilter.ALL -> uiState.categories + uiState.incomeCategories
                }
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = criteria.selectedCategoryIds.isEmpty(),
                  onClick = { onUpdateCriteria { it.copy(selectedCategoryIds = emptySet()) } },
                  label = { Text(strings.allCategoriesChip) },
                )
                filterCategories.forEach { cat ->
                  val selected = cat.id in criteria.selectedCategoryIds
                  FilterChip(
                    selected = selected,
                    onClick = {
                      onUpdateCriteria { current ->
                        val nextSet =
                          if (cat.id in current.selectedCategoryIds) {
                            current.selectedCategoryIds - cat.id
                          } else {
                            current.selectedCategoryIds + cat.id
                          }
                        current.copy(selectedCategoryIds = nextSet)
                      }
                    },
                    label = { Text(cat.label(lang)) },
                    modifier = Modifier.testTag("search_cat_chip_${cat.id}"),
                  )
                }
              }

              // Sort options
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(
                  SearchSortOption.DATE_DESC to strings.searchSortDateDesc,
                  SearchSortOption.DATE_ASC to strings.searchSortDateAsc,
                  SearchSortOption.AMOUNT_DESC to strings.searchSortAmountDesc,
                  SearchSortOption.AMOUNT_ASC to strings.searchSortAmountAsc,
                ).forEach { (sortOpt, label) ->
                  FilterChip(
                    selected = criteria.sortOption == sortOpt,
                    onClick = { onUpdateCriteria { it.copy(sortOption = sortOpt) } },
                    label = { Text(label) },
                    modifier = Modifier.testTag("search_sort_${sortOpt.name.lowercase()}"),
                  )
                }
              }
            }
          }
        }

        if (results.rows.isEmpty()) {
          item(key = "search_empty") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                  modifier = Modifier.size(40.dp),
                )
                Text(
                  text = strings.noSearchResultsTitle,
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }
          }
        } else {
          items(items = results.rows, key = { it.key }) { row ->
            SearchResultItemCard(
              row = row,
              shopName = row.expense?.let { uiState.shopOverview.shopNameByExpenseId[it.id] },
              hideBalance = hideBalance,
              neededColor = semantic.neededContent,
              onClick = {
                row.expense?.let(onEditExpense)
                row.income?.let(onEditIncome)
              },
            )
          }
        }
      }
    }
  }

  if (showCustomRangeDialog) {
    val startMs =
      criteria.customStartIso?.let { BengaliFormatters.dateIsoToUtcMillis(it) }
    val endMs =
      criteria.customEndIso?.let { BengaliFormatters.dateIsoToUtcMillis(it) }
    val pickerState =
      rememberDateRangePickerState(
        initialSelectedStartDateMillis = startMs,
        initialSelectedEndDateMillis = endMs,
      )
    DatePickerDialog(
      onDismissRequest = { showCustomRangeDialog = false },
      confirmButton = {
        TextButton(
          enabled = pickerState.selectedStartDateMillis != null,
          onClick = {
            val s = pickerState.selectedStartDateMillis
            val e = pickerState.selectedEndDateMillis ?: s
            if (s != null && e != null) {
              val sIso = BengaliFormatters.millisToDateIso(s)
              val eIso = BengaliFormatters.millisToDateIso(e)
              onUpdateCriteria {
                it.copy(
                  periodFilter = SearchPeriodFilter.CUSTOM,
                  customStartIso = minOf(sIso, eIso),
                  customEndIso = maxOf(sIso, eIso),
                )
              }
            }
            showCustomRangeDialog = false
          },
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomRangeDialog = false }) { Text(strings.cancelAction) }
      },
    ) {
      DateRangePicker(state = pickerState, modifier = Modifier.height(480.dp))
    }
  }
}

@Composable
private fun SearchResultItemCard(
  row: SearchResultRow,
  shopName: String?,
  hideBalance: Boolean,
  neededColor: Color,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val accentColor = Color(row.categoryColorHex)
  val dateStr = BengaliFormatters.formatBengaliShortDate(row.dateIso, lang)
  val isCredit = row.expense?.isCreditPurchase == true

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth().testTag("search_row_${row.key}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = CategoryIconCatalog.resolveIcon(row.categoryIconKey),
          contentDescription = row.categoryName,
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = row.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isCredit) {
            Surface(
              color = semantic.warningContainer,
              shape = androidx.compose.foundation.shape.CircleShape,
            ) {
              Text(
                text = strings.onCreditBadgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = semantic.warningContent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        val subtitleFull =
          listOfNotNull(row.subtitle, shopName?.takeIf { it.isNotBlank() }, dateStr)
            .joinToString(" · ")
        Text(
          text = subtitleFull,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text =
          (if (row.isIncome) "+ " else "") +
            BengaliFormatters.formatTakaMasked(row.amount, hideBalance, language = lang),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (row.isIncome) neededColor else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
