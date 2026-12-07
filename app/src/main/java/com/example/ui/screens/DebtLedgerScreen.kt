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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DebtType
import com.example.data.ReceiptPhotoAttachment
import com.example.data.WalletEntity
import com.example.ui.components.DebtEditorSheet
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.DebtFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtLedgerScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onSetFilter: (DebtFilter) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenPerson: (personKey: String) -> Unit,
  onSaveDebt: (
    editingId: Long?,
    debtType: DebtType,
    personName: String,
    amount: Double,
    walletId: Long,
    dateIso: String,
    dueDateIso: String?,
    note: String,
    photos: List<ReceiptPhotoAttachment>,
  ) -> Unit,
  onSuppressNextAutoLock: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val hideBalance = uiState.isBalanceHidden
  val activeWallets =
    remember(uiState.walletOverview.activeSummaries) {
      uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    }

  var showEditor by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.debtsCardTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("debts_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          IconButton(onClick = onToggleBalanceHidden, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(
              imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = strings.hideBalanceCd,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showEditor = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_debt_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addDebtButton, fontWeight = FontWeight.Bold)
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "debts_summary_card") {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth().testTag("debts_summary_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(strings.debtReceivableTotalLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  BengaliFormatters.formatTakaMasked(uiState.debtOverview.totalToReceive, hideBalance, language = lang),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = semantic.neededContent,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(strings.debtPayableTotalLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  BengaliFormatters.formatTakaMasked(uiState.debtOverview.totalToPay, hideBalance, language = lang),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        item(key = "debts_filters") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(
                DebtFilter.ALL to strings.debtFilterAll,
                DebtFilter.DUE to strings.debtFilterDue,
                DebtFilter.SETTLED to strings.debtFilterSettled,
              ).forEach { (filter, label) ->
                FilterChip(
                  selected = uiState.debtFilter == filter,
                  onClick = { onSetFilter(filter) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("debt_filter_${filter.name.lowercase()}"),
                )
              }
            }
            OutlinedTextField(
              value = uiState.debtSearchQuery,
              onValueChange = onSearchQueryChange,
              placeholder = { Text(strings.debtSearchPlaceholder) },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              trailingIcon = {
                if (uiState.debtSearchQuery.isNotEmpty()) {
                  IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.clearSearchCd)
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("debt_search_input"),
            )
          }
        }

        if (uiState.debtOverview.personGroups.isEmpty()) {
          item(key = "debts_empty") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
              Text(strings.debtsEmptyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
              Text(strings.debtsEmptyDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
          }
        } else {
          items(uiState.debtOverview.personGroups, key = { it.normalizedKey }) { group ->
            Card(
              onClick = { onOpenPerson(group.normalizedKey) },
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              modifier = Modifier.fillMaxWidth().testTag("debt_person_${group.normalizedKey}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(group.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  val sub =
                    listOfNotNull(
                      "${strings.debtReceivableTotalLabel}: ${BengaliFormatters.formatTakaMasked(group.totalLentRemaining, hideBalance, language = lang)}",
                      "${strings.debtPayableTotalLabel}: ${BengaliFormatters.formatTakaMasked(group.totalBorrowedRemaining, hideBalance, language = lang)}",
                    ).joinToString(" · ")
                  Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = BengaliFormatters.formatTakaMasked(group.netAmount, hideBalance, language = lang),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color =
                    when {
                      group.netAmount > 0.001 -> semantic.neededContent
                      group.netAmount < -0.001 -> MaterialTheme.colorScheme.error
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }
  }

  if (showEditor) {
    DebtEditorSheet(
      editingDebt = null,
      personSuggestions = uiState.debtOverview.distinctPersonNames,
      wallets = activeWallets,
      defaultWalletId = uiState.lastUsedWalletId,
      todayIso = uiState.todayIso,
      onDismiss = { showEditor = false },
      onSave = { id, type, person, amount, walletId, dateIso, dueDateIso, note, photos ->
        onSaveDebt(id, type, person, amount, walletId, dateIso, dueDateIso, note, photos)
        showEditor = false
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }
}
