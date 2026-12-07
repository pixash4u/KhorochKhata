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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsTxType
import com.example.data.WalletEntity
import com.example.ui.components.SavingsGoalEditorSheet
import com.example.ui.components.SavingsGoalHistorySheet
import com.example.ui.components.SavingsTransactionSheet
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.SavingsGoalSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onSaveGoal: (
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    targetAmount: Double,
    startingAmount: Double,
    targetDateIso: String?,
    monthlyReminderEnabled: Boolean,
    monthlyReminderDay: Int,
  ) -> Unit,
  onSaveTransaction: (goalId: Long, txType: SavingsTxType, walletId: Long, amount: Double, dateIso: String, note: String) -> Unit,
  onDeleteTransaction: (txId: Long) -> Unit,
  onSetCompleted: (goalId: Long, completed: Boolean) -> Unit,
  onSetArchived: (goalId: Long, archived: Boolean) -> Unit,
  onDeleteGoal: (goalId: Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val hideBalance = uiState.isBalanceHidden
  val activeWallets =
    remember(uiState.walletOverview.activeSummaries) {
      uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    }

  var showEditor by remember { mutableStateOf(false) }
  var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
  var txSheetState by remember { mutableStateOf<Pair<SavingsGoalSummary, SavingsTxType>?>(null) }
  var historyGoal by remember { mutableStateOf<SavingsGoalSummary?>(null) }

  val activeGoals = uiState.savingsGoalSummaries.filter { !it.goal.isArchived && !it.goal.isCompleted }
  val doneGoals = uiState.savingsGoalSummaries.filter { it.goal.isArchived || it.goal.isCompleted }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.savingsGoalsCardTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("goals_back_button"),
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
        onClick = { editingGoal = null; showEditor = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_goal_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addGoalButton, fontWeight = FontWeight.Bold)
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (uiState.savingsGoalSummaries.isEmpty()) {
          item(key = "goals_empty") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
              Text(strings.goalsEmptyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
              Text(strings.goalsEmptyDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
          }
        } else {
          items(activeGoals, key = { it.goal.id }) { summary ->
            SavingsGoalCard(
              summary = summary,
              hideBalance = hideBalance,
              onDeposit = { txSheetState = summary to SavingsTxType.DEPOSIT },
              onWithdraw = { txSheetState = summary to SavingsTxType.WITHDRAW },
              onHistory = { historyGoal = summary },
              onEdit = { editingGoal = summary.goal; showEditor = true },
              onComplete = { onSetCompleted(summary.goal.id, true) },
              onArchive = { onSetArchived(summary.goal.id, true) },
              onDelete = { onDeleteGoal(summary.goal.id) },
            )
          }

          if (doneGoals.isNotEmpty()) {
            item(key = "done_goals_header") {
              Text(
                text = strings.goalCompletedSectionTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
            items(doneGoals, key = { "done_${it.goal.id}" }) { summary ->
              SavingsGoalCard(
                summary = summary,
                hideBalance = hideBalance,
                onDeposit = { txSheetState = summary to SavingsTxType.DEPOSIT },
                onWithdraw = { txSheetState = summary to SavingsTxType.WITHDRAW },
                onHistory = { historyGoal = summary },
                onEdit = { editingGoal = summary.goal; showEditor = true },
                onComplete = { onSetCompleted(summary.goal.id, !summary.goal.isCompleted) },
                onArchive = { onSetArchived(summary.goal.id, !summary.goal.isArchived) },
                onDelete = { onDeleteGoal(summary.goal.id) },
              )
            }
          }
        }
      }
    }
  }

  if (showEditor) {
    SavingsGoalEditorSheet(
      editingGoal = editingGoal,
      onDismiss = { showEditor = false; editingGoal = null },
      onSave = { id, name, iconKey, colorHex, target, starting, targetDate, remEnabled, remDay ->
        onSaveGoal(id, name, iconKey, colorHex, target, starting, targetDate, remEnabled, remDay)
        showEditor = false
        editingGoal = null
      },
    )
  }

  txSheetState?.let { (summary, txType) ->
    SavingsTransactionSheet(
      goalName = summary.goal.name,
      txType = txType,
      wallets = activeWallets,
      defaultWalletId = uiState.lastUsedWalletId,
      todayIso = uiState.todayIso,
      onDismiss = { txSheetState = null },
      onConfirm = { walletId, amt, dateIso, note ->
        onSaveTransaction(summary.goal.id, txType, walletId, amt, dateIso, note)
        txSheetState = null
      },
    )
  }

  historyGoal?.let { stale ->
    val liveSummary = uiState.savingsGoalSummaries.firstOrNull { it.goal.id == stale.goal.id } ?: stale
    SavingsGoalHistorySheet(
      summary = liveSummary,
      hideBalance = hideBalance,
      onDismiss = { historyGoal = null },
      onDeleteTransaction = onDeleteTransaction,
    )
  }
}

@Composable
private fun SavingsGoalCard(
  summary: SavingsGoalSummary,
  hideBalance: Boolean,
  onDeposit: () -> Unit,
  onWithdraw: () -> Unit,
  onHistory: () -> Unit,
  onEdit: () -> Unit,
  onComplete: () -> Unit,
  onArchive: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val g = summary.goal
  val accent = Color(g.colorHex)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("goal_card_${g.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(CategoryIconCatalog.resolveIcon(g.iconKey), contentDescription = g.name, tint = accent)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(g.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (summary.isAchieved || g.isCompleted) {
              Surface(color = semantic.neededContainer, shape = CircleShape) {
                Text(
                  text = strings.goalCompletedCongratsBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = semantic.neededContent,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text =
              "${strings.goalSavedLabel}: ${BengaliFormatters.formatTakaMasked(summary.savedAmount, hideBalance, language = lang)} / ${BengaliFormatters.formatTakaMasked(g.targetAmount, hideBalance, language = lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
          Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onComplete, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = strings.goalMarkCompletedAction, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onArchive, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
          Icon(Icons.Rounded.Archive, contentDescription = strings.goalArchiveAction, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        }
      }

      LinearProgressIndicator(
        progress = { summary.progressRatio.coerceIn(0f, 1f) },
        color = accent,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
      )

      if (summary.paceHint.isNotBlank()) {
        Text(
          text = summary.paceHint,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
          onClick = onDeposit,
          modifier = Modifier.weight(1f).height(44.dp).testTag("goal_deposit_${g.id}"),
        ) {
          Text(strings.goalDepositButton)
        }
        OutlinedButton(
          onClick = onWithdraw,
          modifier = Modifier.weight(1f).height(44.dp).testTag("goal_withdraw_${g.id}"),
        ) {
          Text(strings.goalWithdrawButton)
        }
        OutlinedButton(
          onClick = onHistory,
          modifier = Modifier.weight(0.9f).height(44.dp).testTag("goal_history_${g.id}"),
        ) {
          Text(strings.goalHistoryButton)
        }
      }
    }
  }
}
