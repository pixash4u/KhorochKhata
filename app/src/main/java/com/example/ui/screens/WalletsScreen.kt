package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.data.WalletEntity
import com.example.data.WalletType
import com.example.ui.components.WalletEditorSheet
import com.example.ui.components.WalletTransferSheet
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.WalletBalanceSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onOpenWalletDetail: (walletId: Long) -> Unit,
  onSaveWallet: (
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    type: WalletType,
    openingBalance: Double,
    lowBalanceAlertEnabled: Boolean,
    lowBalanceThreshold: Double?,
  ) -> Unit,
  onSetWalletArchived: (walletId: Long, archived: Boolean) -> Unit,
  onReorderWallets: (orderedIds: List<Long>) -> Unit,
  onTransfer: (
    fromWalletId: Long,
    toWalletId: Long,
    amount: Double,
    fee: Double,
    dateIso: String,
    note: String,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val isEn = lang == AppLanguage.ENGLISH
  val hideBalance = uiState.isBalanceHidden

  var showEditor by remember { mutableStateOf(false) }
  var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
  var showTransfer by remember { mutableStateOf(false) }

  val activeSummaries = uiState.walletOverview.activeSummaries
  val archivedSummaries = uiState.walletOverview.archivedSummaries

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.walletsCardTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("wallets_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          if (activeSummaries.size >= 2) {
            FilledTonalButton(
              onClick = { showTransfer = true },
              modifier = Modifier.padding(end = 4.dp).testTag("open_wallet_transfer_button"),
            ) {
              Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.transferMoneyButton)
            }
          }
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
        onClick = { editingWallet = null; showEditor = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_wallet_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addWalletButton, fontWeight = FontWeight.Bold)
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "wallets_total_banner") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth().testTag("wallets_total_card"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
              Text(
                text = strings.totalWalletBalanceLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = BengaliFormatters.formatTakaMasked(uiState.walletOverview.totalBalance, hideBalance, language = lang),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("wallets_total_balance"),
              )
            }
          }
        }

        itemsIndexed(activeSummaries, key = { _, s -> s.wallet.id }) { index, summary ->
          WalletSummaryCard(
            summary = summary,
            isEnglish = isEn,
            hideBalance = hideBalance,
            canMoveUp = index > 0,
            canMoveDown = index < activeSummaries.lastIndex,
            canArchive = activeSummaries.size > 1,
            onClick = { onOpenWalletDetail(summary.wallet.id) },
            onMoveUp = {
              val ids = activeSummaries.map { it.wallet.id }.toMutableList()
              val prev = ids[index - 1]
              ids[index - 1] = ids[index]
              ids[index] = prev
              onReorderWallets(ids)
            },
            onMoveDown = {
              val ids = activeSummaries.map { it.wallet.id }.toMutableList()
              val nxt = ids[index + 1]
              ids[index + 1] = ids[index]
              ids[index] = nxt
              onReorderWallets(ids)
            },
            onEdit = { editingWallet = summary.wallet; showEditor = true },
            onToggleArchive = { onSetWalletArchived(summary.wallet.id, true) },
          )
        }

        if (archivedSummaries.isNotEmpty()) {
          item(key = "archived_wallets_heading") {
            Text(
              text = strings.archivedWalletsHeading,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 8.dp),
            )
          }
          itemsIndexed(archivedSummaries, key = { _, s -> "arch_${s.wallet.id}" }) { _, summary ->
            WalletSummaryCard(
              summary = summary,
              isEnglish = isEn,
              hideBalance = hideBalance,
              canMoveUp = false,
              canMoveDown = false,
              canArchive = true,
              onClick = { onOpenWalletDetail(summary.wallet.id) },
              onMoveUp = {},
              onMoveDown = {},
              onEdit = { editingWallet = summary.wallet; showEditor = true },
              onToggleArchive = { onSetWalletArchived(summary.wallet.id, false) },
            )
          }
        }
      }
    }
  }

  if (showEditor) {
    WalletEditorSheet(
      editingWallet = editingWallet,
      onDismiss = { showEditor = false; editingWallet = null },
      onSave = { id, name, iconKey, colorHex, type, opening, alertEnabled, threshold ->
        onSaveWallet(id, name, iconKey, colorHex, type, opening, alertEnabled, threshold)
        showEditor = false
        editingWallet = null
      },
    )
  }

  if (showTransfer) {
    WalletTransferSheet(
      wallets = activeSummaries.map { it.wallet },
      todayIso = uiState.todayIso,
      onDismiss = { showTransfer = false },
      onConfirmTransfer = { fromId, toId, amt, fee, dateIso, note ->
        onTransfer(fromId, toId, amt, fee, dateIso, note)
        showTransfer = false
      },
    )
  }
}

@Composable
private fun WalletSummaryCard(
  summary: WalletBalanceSummary,
  isEnglish: Boolean,
  hideBalance: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  canArchive: Boolean,
  onClick: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onEdit: () -> Unit,
  onToggleArchive: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val w = summary.wallet
  val accent = Color(w.colorHex)

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("wallet_card_${w.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = CategoryIconCatalog.resolveIcon(w.iconKey),
            contentDescription = w.name,
            tint = accent,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = w.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = w.walletType.label(isEnglish),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = BengaliFormatters.formatTakaMasked(summary.balance, hideBalance, language = lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (summary.balance < 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("wallet_balance_${w.id}"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "${strings.walletPeriodIncomeLabel}: ${BengaliFormatters.formatTakaMasked(summary.periodIncome, hideBalance, language = lang)} · ${strings.walletPeriodExpenseLabel}: ${BengaliFormatters.formatTakaMasked(summary.periodExpense, hideBalance, language = lang)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Row {
          if (canMoveUp) {
            IconButton(onClick = onMoveUp, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
              Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }
          if (canMoveDown) {
            IconButton(onClick = onMoveDown, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
              Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, modifier = Modifier.size(18.dp))
          }
          if (!w.isArchived && canArchive) {
            IconButton(onClick = onToggleArchive, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
              Icon(Icons.Rounded.Archive, contentDescription = strings.archiveWalletAction, modifier = Modifier.size(18.dp))
            }
          } else if (w.isArchived) {
            IconButton(onClick = onToggleArchive, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
              Icon(Icons.Rounded.Unarchive, contentDescription = strings.unarchiveWalletAction, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}
