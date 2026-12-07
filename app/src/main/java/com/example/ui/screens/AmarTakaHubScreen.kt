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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmarTakaHubScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onOpenWallets: () -> Unit,
  onOpenSavingsGoals: () -> Unit,
  onOpenDebts: () -> Unit,
  onOpenShops: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val hideBalance = uiState.isBalanceHidden

  val activeGoals = uiState.savingsGoalSummaries.filter { !it.goal.isArchived && !it.goal.isCompleted }
  val totalGoalSaved = activeGoals.sumOf { it.savedAmount }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(strings.amarTakaTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
              strings.amarTakaSubtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("amar_taka_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          IconButton(
            onClick = onToggleBalanceHidden,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("amar_taka_hide_balance"),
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
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "hub_wallets") {
          AmarTakaHubCard(
            title = strings.walletsCardTitle,
            subtitle =
              "${strings.totalWalletBalanceLabel}: ${BengaliFormatters.formatTakaMasked(uiState.walletOverview.totalBalance, hideBalance, language = lang)}",
            icon = Icons.Rounded.AccountBalanceWallet,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onOpenWallets,
            modifier = Modifier.testTag("hub_wallets_card"),
          )
        }
        item(key = "hub_savings_goals") {
          val goalSavedStr = BengaliFormatters.formatTakaMasked(totalGoalSaved, hideBalance, language = lang)
          val activeCountStr = BengaliFormatters.formatInt(activeGoals.size, lang)
          AmarTakaHubCard(
            title = strings.savingsGoalsCardTitle,
            subtitle = String.format(strings.activeGoalsSummaryFormat, activeCountStr, goalSavedStr),
            icon = Icons.Rounded.Savings,
            accentColor = semantic.neededContent,
            onClick = onOpenSavingsGoals,
            modifier = Modifier.testTag("hub_goals_card"),
          )
        }
        item(key = "hub_debts") {
          val recStr = BengaliFormatters.formatTakaMasked(uiState.debtOverview.totalToReceive, hideBalance, language = lang)
          val payStr = BengaliFormatters.formatTakaMasked(uiState.debtOverview.totalToPay, hideBalance, language = lang)
          AmarTakaHubCard(
            title = strings.debtsCardTitle,
            subtitle = String.format(strings.debtsHubSummaryFormat, recStr, payStr),
            icon = Icons.Rounded.Handshake,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = onOpenDebts,
            modifier = Modifier.testTag("hub_debts_card"),
          )
        }
        item(key = "hub_shops") {
          val owedStr = BengaliFormatters.formatTakaMasked(uiState.shopOverview.totalOwed, hideBalance, language = lang)
          AmarTakaHubCard(
            title = strings.shopCreditCardTitle,
            subtitle = String.format(strings.shopTotalOwedBannerFormat, owedStr),
            icon = Icons.Rounded.Storefront,
            accentColor = semantic.warningContent,
            onClick = onOpenShops,
            modifier = Modifier.testTag("hub_shops_card"),
          )
        }
      }
    }
  }
}

@Composable
private fun AmarTakaHubCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
