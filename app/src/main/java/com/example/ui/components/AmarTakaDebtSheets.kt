package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.ReceiptPhotoAttachment
import com.example.data.WalletEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.util.BengaliFormatters
import com.example.util.ReceiptPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtEditorSheet(
  editingDebt: DebtEntity?,
  personSuggestions: List<String>,
  wallets: List<WalletEntity>,
  defaultWalletId: Long,
  todayIso: String,
  onDismiss: () -> Unit,
  onSave: (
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
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var debtType by remember(editingDebt?.id) { mutableStateOf(editingDebt?.debtType ?: DebtType.LENT) }
  var personName by remember(editingDebt?.id) { mutableStateOf(editingDebt?.personName ?: "") }
  var amountText by remember(editingDebt?.id) {
    mutableStateOf(
      editingDebt?.amount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var selectedWalletId by remember(editingDebt?.id, defaultWalletId) {
    mutableLongStateOf(editingDebt?.walletId ?: defaultWalletId)
  }
  var dateIso by remember(editingDebt?.id) { mutableStateOf(editingDebt?.dateIso ?: todayIso) }
  var dueDateIso by remember(editingDebt?.id) { mutableStateOf(editingDebt?.dueDateIso) }
  var note by remember(editingDebt?.id) { mutableStateOf(editingDebt?.note ?: "") }
  var photos by remember(editingDebt?.id) { mutableStateOf(editingDebt?.photos ?: emptyList()) }
  var viewerPhoto by remember { mutableStateOf<ReceiptPhotoAttachment?>(null) }
  var pickingDueDate by remember { mutableStateOf<Boolean?>(null) }
  var personError by remember { mutableStateOf(false) }
  var amountError by remember { mutableStateOf(false) }

  val photoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    ) { uris ->
      if (uris.isNotEmpty()) {
        scope.launch {
          val remaining = (ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE - photos.size).coerceAtLeast(0)
          val imported =
            withContext(Dispatchers.IO) {
              uris.take(remaining).mapNotNull { ReceiptPhotoStorage.importAndCompressUri(context, it) }
            }
          if (imported.isNotEmpty()) {
            photos = (photos + imported).take(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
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
          text = if (editingDebt == null) strings.newDebtTitle else strings.editDebtTitle,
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = debtType == DebtType.LENT,
            onClick = { debtType = DebtType.LENT },
            label = { Text(strings.debtTypeLent) },
            modifier = Modifier.weight(1f).testTag("debt_type_lent"),
          )
          FilterChip(
            selected = debtType == DebtType.BORROWED,
            onClick = { debtType = DebtType.BORROWED },
            label = { Text(strings.debtTypeBorrowed) },
            modifier = Modifier.weight(1f).testTag("debt_type_borrowed"),
          )
        }

        OutlinedTextField(
          value = personName,
          onValueChange = { personName = it; personError = false },
          label = { Text(strings.debtPersonNameLabel) },
          placeholder = { Text(strings.debtPersonNamePlaceholder) },
          isError = personError,
          supportingText = if (personError) { { Text(strings.debtPersonNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("debt_person_input"),
        )

        val filteredPeople =
          remember(personName, personSuggestions) {
            val q = personName.trim()
            if (q.isEmpty()) personSuggestions.take(5)
            else personSuggestions.filter { it.contains(q, ignoreCase = true) && !it.equals(q, true) }.take(5)
          }
        if (filteredPeople.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            filteredPeople.forEach { suggestion ->
              FilterChip(
                selected = false,
                onClick = { personName = suggestion; personError = false },
                label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = BengaliFormatters.sanitizeNumericInput(it); amountError = false },
          label = { Text(strings.amountLabel) },
          prefix = { Text("৳ ") },
          isError = amountError,
          supportingText = if (amountError) { { Text(strings.amountError) } } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("debt_amount_input"),
        )

        Text(strings.walletChipLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          wallets.forEach { w ->
            FilterChip(
              selected = selectedWalletId == w.id,
              onClick = { selectedWalletId = w.id },
              label = { Text(w.name) },
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { pickingDueDate = false },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(BengaliFormatters.formatBengaliShortDate(dateIso, lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = { pickingDueDate = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text(
              dueDateIso?.let { BengaliFormatters.formatBengaliShortDate(it, lang) } ?: strings.debtNoDueDate,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (dueDateIso != null) {
            IconButton(onClick = { dueDateIso = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Rounded.Close, contentDescription = strings.clearFormButton)
            }
          }
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.noteLabel) },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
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
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp),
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
          val parsed = BengaliFormatters.parseAmountInput(amountText)
          if (personName.isBlank()) personError = true
          if (parsed == null || parsed <= 0.0) amountError = true
          if (!personError && !amountError && parsed != null) {
            onSave(editingDebt?.id, debtType, personName.trim(), parsed, selectedWalletId, dateIso, dueDateIso, note.trim(), photos)
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_debt_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }

  pickingDueDate?.let { isDue ->
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(if (isDue) (dueDateIso ?: todayIso) else dateIso)
      )
    DatePickerDialog(
      onDismissRequest = { pickingDueDate = null },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { ms ->
              val picked = BengaliFormatters.millisToDateIso(ms)
              if (isDue) dueDateIso = picked else dateIso = picked
            }
            pickingDueDate = null
          }
        ) { Text(strings.okAction) }
      },
      dismissButton = {
        TextButton(onClick = { pickingDueDate = null }) { Text(strings.cancelAction) }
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
fun DebtRepaymentSheet(
  personName: String,
  remainingAmount: Double,
  wallets: List<WalletEntity>,
  defaultWalletId: Long,
  editingPayment: DebtPaymentEntity?,
  todayIso: String,
  onDismiss: () -> Unit,
  onConfirm: (walletId: Long, amount: Double, dateIso: String, note: String, editingPaymentId: Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val initAmt = editingPayment?.amount ?: remainingAmount.takeIf { it > 0.0 }
  var amountText by remember(editingPayment?.id, remainingAmount) {
    mutableStateOf(
      initAmt?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
    )
  }
  var selectedWalletId by remember(editingPayment?.id, defaultWalletId) {
    mutableLongStateOf(editingPayment?.walletId ?: defaultWalletId)
  }
  var dateIso by remember(editingPayment?.id) { mutableStateOf(editingPayment?.dateIso ?: todayIso) }
  var note by remember(editingPayment?.id) { mutableStateOf(editingPayment?.note ?: "") }
  var amountError by remember { mutableStateOf(false) }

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
      Text(
        text = "${strings.debtRepaymentTitle} · $personName",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${strings.debtRemainingLabel}: ${BengaliFormatters.formatTaka(remainingAmount, language = lang)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = BengaliFormatters.sanitizeNumericInput(it); amountError = false },
        label = { Text(strings.amountLabel) },
        prefix = { Text("৳ ") },
        isError = amountError,
        supportingText = if (amountError) { { Text(strings.amountError) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("debt_repayment_amount_input"),
      )
      Text(strings.walletChipLabel, style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        wallets.forEach { w ->
          FilterChip(selected = selectedWalletId == w.id, onClick = { selectedWalletId = w.id }, label = { Text(w.name) })
        }
      }
      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text(strings.noteLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Button(
        onClick = {
          val parsed = BengaliFormatters.parseAmountInput(amountText)
          if (parsed == null || parsed <= 0.0) amountError = true
          else onConfirm(selectedWalletId, parsed, dateIso, note.trim(), editingPayment?.id ?: 0L)
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_debt_repayment_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }
}
