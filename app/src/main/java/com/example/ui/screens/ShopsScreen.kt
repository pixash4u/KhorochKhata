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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ShopType
import com.example.ui.components.ShopEditorSheet
import com.example.ui.components.shopTypeIcon
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.ShopLimitStatus
import com.example.util.ShopSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopsScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenShopDetail: (shopId: Long) -> Unit,
  onOpenPayShopsAfterSalary: () -> Unit,
  onSaveShop: (
    editingId: Long?,
    name: String,
    type: ShopType,
    phone: String,
    creditLimit: Double?,
    dueDateIso: String?,
    notes: String,
    photos: List<ReceiptPhotoAttachment>,
  ) -> Unit,
  onSuppressNextAutoLock: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val isEn = lang == AppLanguage.ENGLISH
  val semantic = LocalSemanticColors.current
  val hideBalance = uiState.isBalanceHidden

  var showEditor by remember { mutableStateOf(false) }

  val totalOwed = uiState.shopOverview.totalOwed
  val activeShops = uiState.shopOverview.activeSummaries
  val archivedShops = uiState.shopOverview.archivedSummaries

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.shopCreditCardTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("shops_back_button"),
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
        modifier = Modifier.testTag("add_shop_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addShopButton, fontWeight = FontWeight.Bold)
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "shops_total_banner") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (totalOwed > 0.001) semantic.warningContainer
                  else MaterialTheme.colorScheme.primaryContainer
              ),
            modifier = Modifier.fillMaxWidth().testTag("shops_total_owed_card"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              val owedText = BengaliFormatters.formatTakaMasked(totalOwed, hideBalance, language = lang)
              Text(
                text = String.format(strings.shopTotalOwedBannerFormat, owedText),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (totalOwed > 0.001) semantic.warningContent else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("shops_total_owed_text"),
              )
              if (totalOwed > 0.001) {
                Button(
                  onClick = onOpenPayShopsAfterSalary,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pay_shops_after_salary_button"),
                ) {
                  Text(strings.payShopsAfterSalaryTitle, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        item(key = "shops_search") {
          OutlinedTextField(
            value = uiState.shopSearchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(strings.shopsSearchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (uiState.shopSearchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.clearSearchCd)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("shops_search_input"),
          )
        }

        if (activeShops.isEmpty() && archivedShops.isEmpty()) {
          item(key = "shops_empty") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
              Text(strings.shopsEmptyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
              Text(strings.shopsEmptyDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
          }
        } else {
          items(activeShops, key = { it.shop.id }) { summary ->
            ShopListItemCard(
              summary = summary,
              todayIso = uiState.todayIso,
              isEnglish = isEn,
              hideBalance = hideBalance,
              onClick = { onOpenShopDetail(summary.shop.id) },
            )
          }

          if (archivedShops.isNotEmpty()) {
            item(key = "archived_shops_header") {
              Text(
                text = strings.archivedShopsHeading,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
            items(archivedShops, key = { "arch_${it.shop.id}" }) { summary ->
              ShopListItemCard(
                summary = summary,
                todayIso = uiState.todayIso,
                isEnglish = isEn,
                hideBalance = hideBalance,
                onClick = { onOpenShopDetail(summary.shop.id) },
              )
            }
          }
        }
      }
    }
  }

  if (showEditor) {
    ShopEditorSheet(
      editingShop = null,
      onDismiss = { showEditor = false },
      onSave = { id, name, type, phone, limit, dueDateIso, notes, photos ->
        onSaveShop(id, name, type, phone, limit, dueDateIso, notes, photos)
        showEditor = false
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }
}

@Composable
private fun ShopListItemCard(
  summary: ShopSummary,
  todayIso: String,
  isEnglish: Boolean,
  hideBalance: Boolean,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val shop = summary.shop

  val limitColor =
    when (summary.limitStatus) {
      ShopLimitStatus.EXCEEDED -> MaterialTheme.colorScheme.error
      ShopLimitStatus.WARNING_80 -> semantic.warningContent
      else -> MaterialTheme.colorScheme.primary
    }

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth().testTag("shop_card_${shop.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = shopTypeIcon(shop.shopTypeEnum),
            contentDescription = shop.name,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = shop.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${shop.shopTypeEnum.displayName(isEnglish)} · ${BengaliFormatters.formatInt(summary.creditPurchaseCount, lang)} ${strings.shopPurchaseCountLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (shop.dueDateIso != null && summary.owedAmount > 0.001) {
              val overdue = shop.dueDateIso <= todayIso
              Surface(
                color = if (overdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = CircleShape,
              ) {
                Text(
                  text = BengaliFormatters.formatBengaliShortDate(shop.dueDateIso, lang),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
        Text(
          text = BengaliFormatters.formatTakaMasked(summary.owedAmount, hideBalance, language = lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (summary.owedAmount > 0.001) limitColor else semantic.neededContent,
          modifier = Modifier.testTag("shop_owed_${shop.id}"),
        )
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
      }

      if (shop.creditLimit != null && shop.creditLimit > 0.0) {
        LinearProgressIndicator(
          progress = { summary.limitProgressRatio.coerceIn(0f, 1f) },
          color = limitColor,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).testTag("shop_limit_bar_${shop.id}"),
        )
      }
    }
  }
}
