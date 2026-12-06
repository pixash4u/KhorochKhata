package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PeriodEntity
import com.example.ui.components.EditPeriodDatesDialog
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.PeriodMetricsSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodHistoryScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onSelectPeriod: (Long) -> Unit,
  onUpdatePeriodBoundaries: (periodId: Long, newStart: String?, newEnd: String?, onDone: (Boolean) -> Unit) -> Unit,
  onReopenLastPeriod: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val hideBalance = uiState.isBalanceHidden
  val hasClosedPeriod = uiState.allPeriods.any { !it.isOpen }

  var editingPeriod by remember { mutableStateOf<PeriodEntity?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.periodHistoryTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("period_history_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          IconButton(
            onClick = onToggleBalanceHidden,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = strings.hideBalanceCd,
            )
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
        if (hasClosedPeriod) {
          item(key = "history_reopen_row") {
            OutlinedButton(
              onClick = onReopenLastPeriod,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("history_reopen_last_period_button"),
            ) {
              Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.size(8.dp))
              Text(strings.reopenLastPeriodButton, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        if (uiState.periodMetricsList.isEmpty()) {
          item(key = "history_empty") {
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
                  imageVector = Icons.Rounded.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                  modifier = Modifier.size(40.dp),
                )
                Text(text = strings.yearlyEmptyTitle, style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        } else {
          items(items = uiState.periodMetricsList, key = { it.period.id }) { item ->
            PeriodHistoryCard(
              summary = item,
              hideBalance = hideBalance,
              neededColor = semantic.neededContent,
              onClick = { onSelectPeriod(item.period.id) },
              onEditDates = { editingPeriod = item.period },
            )
          }
        }
      }
    }
  }

  editingPeriod?.let { target ->
    EditPeriodDatesDialog(
      period = target,
      onDismiss = { editingPeriod = null },
      onSave = { startDate, endDate, onDone ->
        onUpdatePeriodBoundaries(target.id, startDate, endDate, onDone)
      },
    )
  }
}

@Composable
private fun PeriodHistoryCard(
  summary: PeriodMetricsSummary,
  hideBalance: Boolean,
  neededColor: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  onEditDates: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val statusLabel =
    if (summary.period.isOpen) {
      if (lang == AppLanguage.ENGLISH) "Open" else "চলমান"
    } else {
      if (lang == AppLanguage.ENGLISH) "Closed" else "সমাপ্ত"
    }

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("period_history_card_${summary.period.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = summary.label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            color =
              if (summary.period.isOpen) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainer,
            shape = CircleShape,
          ) {
            Text(
              text = statusLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color =
                if (summary.period.isOpen) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        IconButton(
          onClick = onEditDates,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_period_dates_${summary.period.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.EditCalendar,
            contentDescription = strings.editPeriodDatesTitle,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryStatTile(
          label = strings.incomeLegendLabel,
          value = BengaliFormatters.formatTakaMasked(summary.income, hideBalance, language = lang),
          valueColor = neededColor,
          modifier = Modifier.weight(1f),
        )
        HistoryStatTile(
          label = strings.expenseLegendLabel,
          value = BengaliFormatters.formatTakaMasked(summary.spent, hideBalance, language = lang),
          valueColor = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        HistoryStatTile(
          label = strings.monthlySavingsLabel,
          value = BengaliFormatters.formatTakaMasked(summary.savings, hideBalance, language = lang),
          valueColor =
            if (summary.savings < 0.0) MaterialTheme.colorScheme.error else neededColor,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun HistoryStatTile(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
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
}
