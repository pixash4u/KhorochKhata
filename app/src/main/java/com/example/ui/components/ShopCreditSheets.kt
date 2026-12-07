package com.example.ui.components

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ShopEntity
import com.example.data.ShopPaymentEntity
import com.example.data.ShopType
import com.example.data.WalletEntity
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.PdfReportUiState
import com.example.util.BengaliFormatters
import com.example.util.ReceiptPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShopEditorSheet(
  editingShop: ShopEntity?,
  onDismiss: () -> Unit,
  onSave: (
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
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val isEn = lang == AppLanguage.ENGLISH
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(editingShop?.id) { mutableStateOf(editingShop?.name ?: "") }
  var shopType by remember(editingShop?.id) { mutableStateOf(editingShop?.shopTypeEnum ?: ShopType.GROCERY) }
  var phone by remember(editingShop?.id) { mutableStateOf(editingShop?.phone ?: "") }
  var creditLimitText by remember(editingShop?.id) {
    mutableStateOf(
      editingShop?.creditLimit?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var dueDateIso by remember(editingShop?.id) { mutableStateOf(editingShop?.dueDateIso) }
  var notes by remember(editingShop?.id) { mutableStateOf(editingShop?.notes ?: "") }
  var photos by remember(editingShop?.id) { mutableStateOf(editingShop?.photos ?: emptyList()) }
  var viewerPhoto by remember { mutableStateOf<ReceiptPhotoAttachment?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf(false) }
  var isProcessingPhotos by remember { mutableStateOf(false) }

  val photoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    ) { uris ->
      if (uris.isNotEmpty()) {
        scope.launch {
          isProcessingPhotos = true
          try {
            val remaining = (ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE - photos.size).coerceAtLeast(0)
            val imported =
              withContext(Dispatchers.IO) {
                uris.take(remaining).mapNotNull { ReceiptPhotoStorage.importAndCompressUri(context, it) }
              }
            if (imported.isNotEmpty()) {
              photos = (photos + imported).take(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
            }
          } finally {
            isProcessingPhotos = false
          }
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (editingShop == null) strings.newShopTitle else strings.editShopTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            nameError = false
          },
          label = { Text(strings.shopNameLabel) },
          placeholder = { Text(strings.shopNamePlaceholder) },
          isError = nameError,
          supportingText = if (nameError) { { Text(strings.shopNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shop_name_input"),
        )

        Text(text = strings.shopTypeLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ShopType.entries.forEach { t ->
            FilterChip(
              selected = shopType == t,
              onClick = { shopType = t },
              leadingIcon = {
                Icon(shopTypeIcon(t), contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(t.displayName(isEn)) },
              modifier = Modifier.testTag("shop_type_chip_${t.key}"),
            )
          }
        }

        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.shopPhoneLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shop_phone_input"),
        )

        OutlinedTextField(
          value = creditLimitText,
          onValueChange = { creditLimitText = BengaliFormatters.sanitizeNumericInput(it) },
          label = { Text(strings.shopCreditLimitLabel) },
          prefix = { Text("৳ ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shop_limit_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.weight(1f).height(48.dp).testTag("shop_due_date_button"),
          ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                dueDateIso?.let {
                  "${strings.shopDueDateLabel}: ${BengaliFormatters.formatBengaliShortDate(it, lang)}"
                } ?: strings.shopNoDueDate,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (dueDateIso != null) {
            IconButton(
              onClick = { dueDateIso = null },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = strings.clearFormButton)
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.shopNotesLabel) },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("shop_notes_input"),
        )

        OutlinedButton(
          onClick = {
            if (photos.size >= ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE) {
              Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
            } else {
              onSuppressNextAutoLock()
              photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
          },
          enabled = !isProcessingPhotos && photos.size < ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shop_pick_photos_button"),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            "${strings.receiptPhotosButton} (${BengaliFormatters.formatInt(photos.size, lang)}/${BengaliFormatters.formatInt(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE, lang)})"
          )
        }

        if (photos.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(photos, key = { _, p -> p.photoPath }) { _, photo ->
              val file =
                remember(photo.thumbPath, photo.photoPath, photo.fileName) {
                  ReceiptPhotoStorage.resolveExistingThumbFile(context, photo)
                    ?: ReceiptPhotoStorage.resolveExistingPhotoFile(context, photo)
                }
              Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable { viewerPhoto = photo },
              ) {
                if (file != null) {
                  AsyncImage(
                    model = ImageRequest.Builder(context).data(file).crossfade(true).build(),
                    contentDescription = strings.receiptPhotosButton,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp),
                  )
                }
              }
            }
          }
        }
      }

      Button(
        onClick = {
          if (name.isBlank()) {
            nameError = true
          } else {
            val limit = BengaliFormatters.parseAmountInput(creditLimitText)?.takeIf { it > 0.0 }
            onSave(editingShop?.id, name.trim(), shopType, phone.trim(), limit, dueDateIso, notes.trim(), photos)
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_shop_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }

  if (showDatePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          BengaliFormatters.dateIsoToUtcMillis(dueDateIso ?: BengaliFormatters.currentDateIso())
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { dueDateIso = BengaliFormatters.millisToDateIso(it) }
            showDatePicker = false
          }
        ) { Text(strings.okAction) }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  viewerPhoto?.let { active ->
    ReceiptPhotoViewerDialog(
      attachment = active,
      onDismiss = { viewerPhoto = null },
      onDelete = {
        photos = photos.filterNot { it.photoPath == active.photoPath }
        viewerPhoto = null
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShopPaymentSheet(
  shopName: String,
  maxAllowedOwed: Double,
  wallets: List<WalletEntity>,
  defaultWalletId: Long,
  editingPayment: ShopPaymentEntity?,
  todayIso: String,
  onDismiss: () -> Unit,
  onSubmitPayment: (
    walletId: Long,
    amount: Double,
    dateIso: String,
    note: String,
    editingPaymentId: Long,
    onError: (String) -> Unit,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val initialAmount =
    editingPayment?.amount ?: maxAllowedOwed.takeIf { it > 0.0 }
  var amountText by remember(editingPayment?.id, maxAllowedOwed) {
    mutableStateOf(
      initialAmount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else String.format(java.util.Locale.US, "%.2f", it)
      } ?: ""
    )
  }
  var selectedWalletId by remember(editingPayment?.id, defaultWalletId) {
    mutableLongStateOf(editingPayment?.walletId ?: defaultWalletId)
  }
  var dateIso by remember(editingPayment?.id) { mutableStateOf(editingPayment?.dateIso ?: todayIso) }
  var note by remember(editingPayment?.id) { mutableStateOf(editingPayment?.note ?: "") }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.shopPaymentSheetTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "$shopName · ${strings.shopOwedLabel}: ${BengaliFormatters.formatTaka(maxAllowedOwed, language = lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = {
          amountText = BengaliFormatters.sanitizeNumericInput(it)
          validationError = null
        },
        label = { Text(strings.amountLabel) },
        prefix = { Text("৳ ") },
        isError = validationError != null,
        supportingText = validationError?.let { err -> { Text(err) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("shop_payment_amount_input"),
      )

      Text(text = strings.walletChipLabel, style = MaterialTheme.typography.titleSmall)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        wallets.forEach { w ->
          FilterChip(
            selected = selectedWalletId == w.id,
            onClick = { selectedWalletId = w.id },
            label = { Text(w.name) },
            modifier = Modifier.testTag("shop_payment_wallet_${w.id}"),
          )
        }
      }

      OutlinedButton(
        onClick = { showDatePicker = true },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("${strings.datePrefix} ${BengaliFormatters.formatBengaliDate(dateIso, lang)}")
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text(strings.noteLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("shop_payment_note_input"),
      )

      Button(
        onClick = {
          val parsed = BengaliFormatters.parseAmountInput(amountText)
          when {
            parsed == null || parsed <= 0.0 -> validationError = strings.amountError
            parsed > maxAllowedOwed + 0.009 -> {
              val limitStr = BengaliFormatters.formatTaka(maxAllowedOwed, language = lang)
              validationError = String.format(strings.shopPaymentOverpayErrorFormat, limitStr)
            }
            else -> {
              onSubmitPayment(
                selectedWalletId,
                parsed,
                dateIso,
                note.trim(),
                editingPayment?.id ?: 0L,
              ) { err -> validationError = err }
            }
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_shop_payment_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }

  if (showDatePicker) {
    val pickerState =
      rememberDatePickerState(initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(dateIso))
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { dateIso = BengaliFormatters.millisToDateIso(it) }
            showDatePicker = false
          }
        ) { Text(strings.okAction) }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
fun ShopStatementShareDialog(
  shopName: String,
  shareText: String,
  pdfState: PdfReportUiState,
  onGeneratePdf: () -> Unit,
  onResetPdfState: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val readyFile = (pdfState as? PdfReportUiState.Ready)?.result?.file
  val legacyCreateDocLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
      val src = readyFile
      if (uri != null && src != null && src.exists()) {
        scope.launch {
          val ok =
            withContext(Dispatchers.IO) {
              runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  src.inputStream().use { input -> input.copyTo(out) }
                  out.flush()
                } ?: error("Null stream")
              }.isSuccess
            }
          onNotifyMessage(if (ok) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError)
        }
      }
    }

  Dialog(
    onDismissRequest = {
      onResetPdfState()
      onDismiss()
    }
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth().testTag("shop_statement_share_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${strings.sendShopStatementButton} · $shopName",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          IconButton(
            onClick = {
              onResetPdfState()
              onDismiss()
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
          }
        }

        OutlinedButton(
          onClick = {
            onSuppressNextAutoLock()
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
              }
            context.startActivity(Intent.createChooser(intent, strings.sendShopStatementButton))
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_shop_text_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.shareShopTextOption, fontWeight = FontWeight.SemiBold)
        }

        when (pdfState) {
          is PdfReportUiState.Idle -> {
            Button(
              onClick = onGeneratePdf,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_shop_pdf_button"),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.shareShopPdfOption, fontWeight = FontWeight.SemiBold)
            }
          }
          is PdfReportUiState.Generating -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(10.dp))
              Text(strings.generatingPdfLabel)
            }
          }
          is PdfReportUiState.Error -> {
            Text(pdfState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(onClick = onGeneratePdf, modifier = Modifier.fillMaxWidth().height(48.dp)) {
              Text(strings.shareShopPdfOption)
            }
          }
          is PdfReportUiState.Ready -> {
            val result = pdfState.result
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                  text = "${result.fileName} (${BengaliFormatters.formatInt(result.pageCount, lang)}p)",
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  onSuppressNextAutoLock()
                  shareGeneratedPdf(context, result.file, strings.sendShopStatementButton)
                },
                modifier = Modifier.weight(1f).height(46.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.sharePdfButton)
              }
              OutlinedButton(
                onClick = {
                  onSuppressNextAutoLock()
                  if (!openGeneratedPdf(context, result.file)) {
                    onNotifyMessage(strings.pdfNoViewerError)
                  }
                },
                modifier = Modifier.weight(1f).height(46.dp),
              ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.openPdfButton)
              }
            }
            Button(
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                  scope.launch {
                    val ok =
                      withContext(Dispatchers.IO) {
                        savePdfToDownloadsMediaStore(context, result.file, result.fileName)
                      }
                    onNotifyMessage(if (ok) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError)
                  }
                } else {
                  onSuppressNextAutoLock()
                  legacyCreateDocLauncher.launch(result.fileName)
                }
              },
              modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.saveToDownloadsButton)
            }
          }
        }
      }
    }
  }
}
