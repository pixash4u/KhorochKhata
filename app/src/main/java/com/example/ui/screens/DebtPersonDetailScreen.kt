package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.ReceiptPhotoAttachment
import com.example.data.WalletEntity
import com.example.ui.components.DebtEditorSheet
import com.example.ui.components.DebtRepaymentSheet
import com.example.ui.components.ReceiptPhotoViewerDialog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.DebtItemSummary
import com.example.util.PersonDebtGroup
import com.example.util.ReceiptPhotoStorage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtPersonDetailScreen(
  personKey: String,
  uiState: ExpenseTrackerUiState,
  onFormatShareText: (PersonDebtGroup) -> String,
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
  onDeleteDebt: (DebtEntity) -> Unit,
  onSaveRepayment: (debtId: Long, walletId: Long, amount: Double, dateIso: String, note: String, editingPaymentId: Long) -> Unit,
  onDeletePayment: (Long) -> Unit,
  onSuppressNextAutoLock: () -> Unit = {},
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val context = LocalContext.current
  val hideBalance = uiState.isBalanceHidden

  val group =
    remember(uiState.debtOverview.personGroups, personKey) {
      uiState.debtOverview.personGroups.firstOrNull { it.normalizedKey == personKey }
    }
  val activeWallets =
    remember(uiState.walletOverview.activeSummaries) {
      uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    }

  var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
  var repayingItem by remember { mutableStateOf<DebtItemSummary?>(null) }
  var editingPayment by remember { mutableStateOf<Pair<DebtItemSummary, DebtPaymentEntity>?>(null) }
  var viewerPhoto by remember { mutableStateOf<ReceiptPhotoAttachment?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            group?.personName ?: strings.debtsCardTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("debt_person_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          if (group != null) {
            IconButton(
              onClick = {
                onSuppressNextAutoLock()
                val text = onFormatShareText(group)
                val intent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, strings.debtShareSummaryCd))
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("share_debt_summary_button"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = strings.debtShareSummaryCd)
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      if (group == null) {
        Text(
          text = strings.debtsEmptyTitle,
          style = MaterialTheme.typography.bodyLarge,
          modifier = Modifier.padding(32.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "person_net_card") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text =
                    if (group.netAmount >= 0.0) strings.debtReceivableTotalLabel
                    else strings.debtPayableTotalLabel,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = BengaliFormatters.formatTakaMasked(kotlin.math.abs(group.netAmount), hideBalance, language = lang),
                  style = MaterialTheme.typography.displaySmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }

          items(group.items, key = { it.debt.id }) { item ->
            val d = item.debt
            val isLent = d.debtType == DebtType.LENT
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              modifier = Modifier.fillMaxWidth().testTag("debt_item_card_${d.id}"),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isLent) strings.debtTypeLent else strings.debtTypeBorrowed,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (isLent) semantic.neededContent else MaterialTheme.colorScheme.error,
                    )
                    Text(
                      text = BengaliFormatters.formatBengaliShortDate(d.dateIso, lang),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = BengaliFormatters.formatTakaMasked(d.amount, hideBalance, language = lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  IconButton(onClick = { editingDebt = d }, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, modifier = Modifier.size(18.dp))
                  }
                  IconButton(onClick = { onDeleteDebt(d) }, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                  }
                }

                LinearProgressIndicator(
                  progress = { item.progressRatio.coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    "${strings.debtPaidLabel}: ${BengaliFormatters.formatTakaMasked(item.paidAmount, hideBalance, language = lang)}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                  Text(
                    "${strings.debtRemainingLabel}: ${BengaliFormatters.formatTakaMasked(item.remainingAmount, hideBalance, language = lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }

                if (d.photos.isNotEmpty()) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(d.photos, key = { it.photoPath }) { p ->
                      val f = ReceiptPhotoStorage.resolveExistingThumbFile(context, p)
                        ?: ReceiptPhotoStorage.resolveExistingPhotoFile(context, p)
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).clickable { viewerPhoto = p },
                      ) {
                        if (f != null) {
                          AsyncImage(
                            model = ImageRequest.Builder(context).data(f).crossfade(true).build(),
                            contentDescription = strings.receiptPhotosButton,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp),
                          )
                        }
                      }
                    }
                  }
                }

                if (item.remainingAmount > 0.001) {
                  FilledTonalButton(
                    onClick = { repayingItem = item },
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("debt_repay_button_${d.id}"),
                  ) {
                    Text(strings.debtAddRepaymentButton, fontWeight = FontWeight.SemiBold)
                  }
                }

                if (item.payments.isNotEmpty()) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  Text(strings.debtPaymentsHistoryTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  item.payments.forEach { pay ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "${BengaliFormatters.formatBengaliShortDate(pay.dateIso, lang)} · ${BengaliFormatters.formatTakaMasked(pay.amount, hideBalance, language = lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                      )
                      IconButton(
                        onClick = { editingPayment = item to pay },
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

  editingDebt?.let { debt ->
    DebtEditorSheet(
      editingDebt = debt,
      personSuggestions = uiState.debtOverview.distinctPersonNames,
      wallets = activeWallets,
      defaultWalletId = uiState.lastUsedWalletId,
      todayIso = uiState.todayIso,
      onDismiss = { editingDebt = null },
      onSave = { id, type, person, amount, walletId, dateIso, dueDateIso, note, photos ->
        onSaveDebt(id, type, person, amount, walletId, dateIso, dueDateIso, note, photos)
        editingDebt = null
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }

  repayingItem?.let { item ->
    DebtRepaymentSheet(
      personName = item.debt.personName,
      remainingAmount = item.remainingAmount,
      wallets = activeWallets,
      defaultWalletId = uiState.lastUsedWalletId,
      editingPayment = null,
      todayIso = uiState.todayIso,
      onDismiss = { repayingItem = null },
      onConfirm = { walletId, amt, dateIso, note, editId ->
        onSaveRepayment(item.debt.id, walletId, amt, dateIso, note, editId)
        repayingItem = null
      },
    )
  }

  editingPayment?.let { (item, payment) ->
    DebtRepaymentSheet(
      personName = item.debt.personName,
      remainingAmount = item.remainingAmount + payment.amount,
      wallets = activeWallets,
      defaultWalletId = payment.walletId,
      editingPayment = payment,
      todayIso = uiState.todayIso,
      onDismiss = { editingPayment = null },
      onConfirm = { walletId, amt, dateIso, note, editId ->
        onSaveRepayment(item.debt.id, walletId, amt, dateIso, note, editId)
        editingPayment = null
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
