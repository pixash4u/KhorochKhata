package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ExpenseEntity
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ShopPaymentEntity
import com.example.data.ShopType
import com.example.data.WalletEntity
import com.example.ui.components.ReceiptPhotoViewerDialog
import com.example.ui.components.ShopEditorSheet
import com.example.ui.components.ShopPaymentSheet
import com.example.ui.components.ShopStatementShareDialog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.ui.viewmodel.PdfReportUiState
import com.example.util.BengaliFormatters
import com.example.util.ReceiptPhotoStorage
import com.example.util.ShopLimitStatus
import com.example.util.ShopSummary
import com.example.util.ShopTimelineType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
  shopId: Long,
  uiState: ExpenseTrackerUiState,
  shopPdfState: PdfReportUiState,
  onNavigateBack: () -> Unit,
  onSaveShop: (Long?, String, ShopType, String, Double?, String?, String, List<ReceiptPhotoAttachment>) -> Unit,
  onSetArchived: (Long, Boolean) -> Unit,
  onDeleteShop: (Long) -> Unit,
  onSavePayment: (shopId: Long, walletId: Long, amount: Double, dateIso: String, note: String, editingPaymentId: Long, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
  onDeletePayment: (Long) -> Unit,
  onEditExpense: (ExpenseEntity) -> Unit,
  onFormatShareText: (ShopSummary) -> String,
  onGenerateShopPdf: (ShopSummary) -> Unit,
  onResetShopPdf: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  onSuppressNextAutoLock: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val context = LocalContext.current
  val hideBalance = uiState.isBalanceHidden

  val summary =
    remember(uiState.shopOverview.allSummaries, shopId) {
      uiState.shopOverview.allSummaries.firstOrNull { it.shop.id == shopId }
    }
  val activeWallets =
    remember(uiState.walletOverview.activeSummaries) {
      uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    }

  var showEditShop by remember { mutableStateOf(false) }
  var showPaymentSheet by remember { mutableStateOf(false) }
  var editingPayment by remember { mutableStateOf<ShopPaymentEntity?>(null) }
  var showShareDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var viewerPhoto by remember { mutableStateOf<ReceiptPhotoAttachment?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            summary?.shop?.name ?: strings.shopCreditCardTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("shop_detail_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          if (summary != null) {
            IconButton(onClick = { showEditShop = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Rounded.Edit, contentDescription = strings.editAction)
            }
            IconButton(
              onClick = { onSetArchived(summary.shop.id, !summary.shop.isArchived) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = if (summary.shop.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                contentDescription = if (summary.shop.isArchived) strings.unarchiveShopAction else strings.archiveShopAction,
              )
            }
            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error)
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      if (summary == null) {
        Text(strings.shopsEmptyTitle, modifier = Modifier.padding(32.dp))
      } else {
        val shop = summary.shop
        val limitColor =
          when (summary.limitStatus) {
            ShopLimitStatus.EXCEEDED -> MaterialTheme.colorScheme.error
            ShopLimitStatus.WARNING_80 -> semantic.warningContent
            else -> MaterialTheme.colorScheme.primary
          }

        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "shop_stats_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShopStatCard(
                  label = strings.shopOwedLabel,
                  value = BengaliFormatters.formatTakaMasked(summary.owedAmount, hideBalance, language = lang),
                  valueColor = if (summary.owedAmount > 0.001) limitColor else semantic.neededContent,
                  modifier = Modifier.weight(1f).testTag("shop_detail_owed"),
                )
                ShopStatCard(
                  label = strings.shopPurchasedThisPeriodLabel,
                  value = BengaliFormatters.formatTakaMasked(summary.totalPurchasedThisPeriod, hideBalance, language = lang),
                  valueColor = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShopStatCard(
                  label = strings.shopTotalPaidLabel,
                  value = BengaliFormatters.formatTakaMasked(summary.totalPaid, hideBalance, language = lang),
                  valueColor = semantic.neededContent,
                  modifier = Modifier.weight(1f),
                )
                ShopStatCard(
                  label = strings.shopPurchaseCountLabel,
                  value = BengaliFormatters.formatInt(summary.creditPurchaseCount, lang),
                  valueColor = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          if (shop.creditLimit != null && shop.creditLimit > 0.0) {
            item(key = "shop_limit_progress") {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.shopCreditLimitLabel, style = MaterialTheme.typography.labelMedium)
                    Text(
                      BengaliFormatters.formatTakaMasked(shop.creditLimit, hideBalance, language = lang),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { summary.limitProgressRatio.coerceIn(0f, 1f) },
                    color = limitColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                  )
                }
              }
            }
          }

          if (shop.photos.isNotEmpty()) {
            item(key = "shop_photos_strip") {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shop.photos, key = { it.photoPath }) { photo ->
                  val f = ReceiptPhotoStorage.resolveExistingThumbFile(context, photo)
                    ?: ReceiptPhotoStorage.resolveExistingPhotoFile(context, photo)
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).clickable { viewerPhoto = photo },
                  ) {
                    if (f != null) {
                      AsyncImage(
                        model = ImageRequest.Builder(context).data(f).crossfade(true).build(),
                        contentDescription = strings.receiptPhotosButton,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          item(key = "shop_action_buttons") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = { editingPayment = null; showPaymentSheet = true },
                enabled = summary.owedAmount > 0.001,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("shop_pay_button"),
              ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.payShopCreditButton, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = { showShareDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("shop_send_statement_button"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.sendShopStatementButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          item(key = "shop_timeline_title") {
            Text(strings.shopTimelineTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }

          if (summary.timeline.isEmpty()) {
            item(key = "shop_timeline_empty") {
              Text(
                text = strings.shopTimelineEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 20.dp),
              )
            }
          } else {
            items(summary.timeline, key = { it.key }) { item ->
              val isPurchase = item.type == ShopTimelineType.PURCHASE
              Surface(
                onClick = {
                  item.purchaseDetail?.expense?.let(onEditExpense)
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().testTag("shop_timeline_${item.key}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        listOfNotNull(
                          BengaliFormatters.formatBengaliShortDate(item.dateIso, lang),
                          item.subtitle.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${strings.shopOwedLabel}: ${BengaliFormatters.formatTakaMasked(item.runningBalance, hideBalance, language = lang)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text =
                        (if (isPurchase) "+ " else "- ") +
                          BengaliFormatters.formatTakaMasked(item.amount, hideBalance, language = lang),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (isPurchase) MaterialTheme.colorScheme.error else semantic.neededContent,
                    )
                    item.payment?.let { pay ->
                      Row {
                        IconButton(
                          onClick = { editingPayment = pay; showPaymentSheet = true },
                          modifier = Modifier.minimumInteractiveComponentSize().size(36.dp),
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                          onClick = { onDeletePayment(pay.id) },
                          modifier = Modifier.minimumInteractiveComponentSize().size(36.dp),
                        ) {
                          Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditShop && summary != null) {
    ShopEditorSheet(
      editingShop = summary.shop,
      onDismiss = { showEditShop = false },
      onSave = { id, name, type, phone, limit, dueDateIso, notes, photos ->
        onSaveShop(id, name, type, phone, limit, dueDateIso, notes, photos)
        showEditShop = false
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }

  if (showPaymentSheet && summary != null) {
    val maxAllowed = summary.owedAmount + (editingPayment?.amount ?: 0.0)
    ShopPaymentSheet(
      shopName = summary.shop.name,
      maxAllowedOwed = maxAllowed,
      wallets = activeWallets,
      defaultWalletId = editingPayment?.walletId ?: uiState.lastUsedWalletId,
      editingPayment = editingPayment,
      todayIso = uiState.todayIso,
      onDismiss = { showPaymentSheet = false; editingPayment = null },
      onSubmitPayment = { walletId, amt, dateIso, note, editId, onErr ->
        onSavePayment(summary.shop.id, walletId, amt, dateIso, note, editId, onErr) {
          showPaymentSheet = false
          editingPayment = null
        }
      },
    )
  }

  if (showShareDialog && summary != null) {
    ShopStatementShareDialog(
      shopName = summary.shop.name,
      shareText = onFormatShareText(summary),
      pdfState = shopPdfState,
      onGeneratePdf = { onGenerateShopPdf(summary) },
      onResetPdfState = onResetShopPdf,
      onSuppressNextAutoLock = onSuppressNextAutoLock,
      onNotifyMessage = onNotifyMessage,
      onDismiss = { showShareDialog = false },
    )
  }

  if (showDeleteConfirm && summary != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(strings.deleteShopConfirmTitle) },
      text = { Text(strings.deleteShopConfirmMsg) },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteShop(summary.shop.id)
            onNavigateBack()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text(strings.confirmDeleteButton) }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancelAction) }
      },
    )
  }

  viewerPhoto?.let { photo ->
    ReceiptPhotoViewerDialog(
      attachment = photo,
      onDismiss = { viewerPhoto = null },
      onDelete = null,
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }
}

@Composable
private fun ShopStatCard(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}
