package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.CreditPurchaseEntity
import com.example.data.CreditPurchaseItemDraft
import com.example.data.CreditPurchaseItemEntity
import com.example.data.DraftDateMode
import com.example.data.ExpenseCategory
import com.example.data.ExpenseDraft
import com.example.data.ExpenseEntity
import com.example.data.IncomeDraft
import com.example.data.IncomeEntity
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ShopEntity
import com.example.data.ShopType
import com.example.data.ShoppingItemEntity
import com.example.data.WalletEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseSuggestion
import com.example.util.BengaliFormatters
import com.example.util.ReceiptPhotoStorage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class KeyboardStateHolder {
  var isVisible by mutableStateOf(false)
  var lastClosedAtMs by mutableLongStateOf(0L)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun rememberKeyboardTracker(): KeyboardStateHolder {
  val density = LocalDensity.current
  val imeBottom = WindowInsets.ime.getBottom(density)
  val imeFlag = WindowInsets.isImeVisible
  val imeVisibleNow = imeFlag || imeBottom > 0

  val holder = remember { KeyboardStateHolder() }
  var previouslyVisible by remember { mutableStateOf(false) }

  LaunchedEffect(imeVisibleNow) {
    if (previouslyVisible && !imeVisibleNow) {
      holder.lastClosedAtMs = System.currentTimeMillis()
    }
    previouslyVisible = imeVisibleNow
    holder.isVisible = imeVisibleNow
  }

  return holder
}

@Composable
internal fun DiscardChangesDialog(
  onDismissKeepEditing: () -> Unit,
  onConfirmDiscard: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismissKeepEditing,
    title = { Text(strings.discardDialogTitle, style = MaterialTheme.typography.titleLarge) },
    text = { Text(strings.discardDialogMessage, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirmDiscard,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.testTag("confirm_discard_button"),
      ) {
        Text(strings.discardConfirmYes)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismissKeepEditing) { Text(strings.discardConfirmNo) }
    },
  )
}

@Stable
private class ExpenseFormHolder(
  val editingExpense: ExpenseEntity?,
  val todayIso: String,
  initialRestoredDraft: ExpenseDraft?,
  yesterdayIso: String,
  val defaultWalletId: Long,
  private val onDraftChange: (ExpenseDraft) -> Unit,
  private val onClearDraft: () -> Unit,
) {
  var amountText by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.amountText
        editingExpense != null ->
          if (editingExpense.amount % 1.0 == 0.0) editingExpense.amount.toLong().toString()
          else editingExpense.amount.toString()
        else -> ""
      }
    )
  var selectedCategoryKey by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.categoryKey
        editingExpense != null -> editingExpense.category
        else -> null
      }
    )
  var itemNameText by mutableStateOf(initialRestoredDraft?.itemName ?: editingExpense?.itemName ?: "")
  var placeText by mutableStateOf(initialRestoredDraft?.place ?: editingExpense?.place ?: "")
  var noteText by mutableStateOf(initialRestoredDraft?.note ?: editingExpense?.note ?: "")
  var dateSelectionMode by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.dateMode
        editingExpense != null ->
          when (editingExpense.dateIso) {
            todayIso -> DraftDateMode.TODAY
            yesterdayIso -> DraftDateMode.YESTERDAY
            else -> DraftDateMode.CUSTOM
          }
        else -> DraftDateMode.TODAY
      }
    )
  var dateIso by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.resolvedDateIso(todayIso)
        editingExpense != null -> editingExpense.dateIso
        else -> todayIso
      }
    )
  var isNeeded by mutableStateOf(initialRestoredDraft?.isNeeded ?: editingExpense?.isNeeded ?: true)
  var receiptPhotos by
    mutableStateOf(
      initialRestoredDraft?.receiptPhotos ?: editingExpense?.receiptPhotos ?: emptyList()
    )
  var walletId by
    mutableLongStateOf(
      initialRestoredDraft?.walletId ?: editingExpense?.walletId ?: defaultWalletId
    )
  var isCreditPurchase by
    mutableStateOf(
      initialRestoredDraft?.isCreditPurchase ?: editingExpense?.isCreditPurchase ?: false
    )
  var creditShopId by mutableStateOf<Long?>(initialRestoredDraft?.creditShopId)
  var creditItems by
    mutableStateOf<List<CreditPurchaseItemDraft>>(
      initialRestoredDraft?.creditItems ?: emptyList()
    )
  val newlyAddedPhotoPaths = mutableStateListOf<String>()
  var activeViewerPhoto by mutableStateOf<ReceiptPhotoAttachment?>(null)
  var isProcessingPhotos by mutableStateOf(false)
  var repeatMonthly by mutableStateOf(false)
  var didSaveSuccess by mutableStateOf(false)
  var hasClearedWithoutEdits by mutableStateOf(false)
  var showAmountError by mutableStateOf(false)
  var showCategoryError by mutableStateOf(false)
  var showItemNameError by mutableStateOf(false)
  var showCreditShopError by mutableStateOf(false)
  var showDraftRestoredBanner by mutableStateOf(initialRestoredDraft != null)

  fun buildDraftSnapshot(): ExpenseDraft =
    ExpenseDraft(
      amountText = amountText,
      categoryKey = selectedCategoryKey,
      itemName = itemNameText,
      place = placeText,
      note = noteText,
      isNeeded = isNeeded,
      dateMode = dateSelectionMode,
      dateIso = dateIso,
      receiptPhotos = receiptPhotos,
      walletId = walletId,
      isCreditPurchase = isCreditPurchase,
      creditShopId = creditShopId,
      creditItems = creditItems,
      updatedAt = System.currentTimeMillis(),
    )

  fun persistDraftNow(explicitDraft: ExpenseDraft? = null) {
    if (didSaveSuccess) return
    val draft = explicitDraft ?: buildDraftSnapshot()
    if (editingExpense == null) {
      if (draft.hasAnyUserData()) onDraftChange(draft) else onClearDraft()
    } else {
      if (hasClearedWithoutEdits && !draft.hasAnyUserData()) {
        onClearDraft()
      } else if (!hasClearedWithoutEdits && draft.matchesExpense(editingExpense)) {
        onClearDraft()
      } else {
        onDraftChange(draft)
      }
    }
  }

  fun clearFormAndDraft() {
    hasClearedWithoutEdits = true
    amountText = ""
    selectedCategoryKey = null
    itemNameText = ""
    placeText = ""
    noteText = ""
    isNeeded = true
    receiptPhotos.forEach { photo ->
      if (photo.photoPath in newlyAddedPhotoPaths) {
        ReceiptPhotoStorage.deleteAttachmentFiles(photo)
      }
    }
    newlyAddedPhotoPaths.clear()
    receiptPhotos = emptyList()
    walletId = defaultWalletId
    isCreditPurchase = false
    creditShopId = null
    creditItems = emptyList()
    dateSelectionMode = DraftDateMode.TODAY
    dateIso = todayIso
    showAmountError = false
    showCategoryError = false
    showItemNameError = false
    showCreditShopError = false
    showDraftRestoredBanner = false
    onClearDraft()
  }
}

@Stable
private class IncomeFormHolder(
  val editingIncome: IncomeEntity?,
  val todayIso: String,
  initialRestoredDraft: IncomeDraft?,
  yesterdayIso: String,
  val defaultWalletId: Long,
  private val onDraftChange: (IncomeDraft) -> Unit,
  private val onClearDraft: () -> Unit,
) {
  var amountText by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.amountText
        editingIncome != null ->
          if (editingIncome.amount % 1.0 == 0.0) editingIncome.amount.toLong().toString()
          else editingIncome.amount.toString()
        else -> ""
      }
    )
  var selectedCategoryKey by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.categoryKey
        editingIncome != null -> editingIncome.category
        else -> null
      }
    )
  var sourceText by mutableStateOf(initialRestoredDraft?.sourceName ?: editingIncome?.sourceName ?: "")
  var noteText by mutableStateOf(initialRestoredDraft?.note ?: editingIncome?.note ?: "")
  var dateSelectionMode by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.dateMode
        editingIncome != null ->
          when (editingIncome.dateIso) {
            todayIso -> DraftDateMode.TODAY
            yesterdayIso -> DraftDateMode.YESTERDAY
            else -> DraftDateMode.CUSTOM
          }
        else -> DraftDateMode.TODAY
      }
    )
  var dateIso by
    mutableStateOf(
      when {
        initialRestoredDraft != null -> initialRestoredDraft.resolvedDateIso(todayIso)
        editingIncome != null -> editingIncome.dateIso
        else -> todayIso
      }
    )
  var walletId by
    mutableLongStateOf(
      initialRestoredDraft?.walletId ?: editingIncome?.walletId ?: defaultWalletId
    )
  var didSaveSuccess by mutableStateOf(false)
  var hasClearedWithoutEdits by mutableStateOf(false)
  var showAmountError by mutableStateOf(false)
  var showCategoryError by mutableStateOf(false)
  var showSourceError by mutableStateOf(false)
  var showDraftRestoredBanner by mutableStateOf(initialRestoredDraft != null)

  fun buildDraftSnapshot(): IncomeDraft =
    IncomeDraft(
      amountText = amountText,
      categoryKey = selectedCategoryKey,
      sourceName = sourceText,
      note = noteText,
      dateMode = dateSelectionMode,
      dateIso = dateIso,
      walletId = walletId,
      updatedAt = System.currentTimeMillis(),
    )

  fun persistDraftNow(explicitDraft: IncomeDraft? = null) {
    if (didSaveSuccess) return
    val draft = explicitDraft ?: buildDraftSnapshot()
    if (editingIncome == null) {
      if (draft.hasAnyUserData()) onDraftChange(draft) else onClearDraft()
    } else {
      if (hasClearedWithoutEdits && !draft.hasAnyUserData()) {
        onClearDraft()
      } else if (!hasClearedWithoutEdits && draft.matchesIncome(editingIncome)) {
        onClearDraft()
      } else {
        onDraftChange(draft)
      }
    }
  }

  fun clearFormAndDraft() {
    hasClearedWithoutEdits = true
    amountText = ""
    selectedCategoryKey = null
    sourceText = ""
    noteText = ""
    walletId = defaultWalletId
    dateSelectionMode = DraftDateMode.TODAY
    dateIso = todayIso
    showAmountError = false
    showCategoryError = false
    showSourceError = false
    showDraftRestoredBanner = false
    onClearDraft()
  }
}

@Stable
private class SheetDialogHolder(initialIsIncome: Boolean) {
  var isIncomeMode by mutableStateOf(initialIsIncome)
  var showDatePicker by mutableStateOf(false)
  var showClearConfirmDialog by mutableStateOf(false)
  var showInlineCategoryDialog by mutableStateOf(false)
  var showInlineQuickShopDialog by mutableStateOf(false)
}

@OptIn(
  ExperimentalMaterial3Api::class,
  ExperimentalLayoutApi::class,
  ExperimentalFoundationApi::class,
)
@Composable
fun ExpenseEntrySheet(
  editingExpense: ExpenseEntity?,
  restoredDraft: ExpenseDraft? = null,
  categories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList()),
  fullCategories: List<CategoryItem> = categories,
  recentExpenseSuggestions: List<ExpenseSuggestion>,
  onCreateCategory: (
    suspend (
      nameBn: String,
      nameEn: String,
      iconKey: String,
      colorHex: Long,
      placeLabel: String,
      namePlaceholder: String,
    ) -> CategoryItem
  )? = null,
  onDraftChange: (ExpenseDraft) -> Unit = {},
  onClearDraft: () -> Unit = {},
  onDismiss: () -> Unit,
  onSave: (
    editingId: Long?,
    amount: Double,
    itemName: String,
    categoryKey: String,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
  ) -> Unit,
  editingIncome: IncomeEntity? = null,
  restoredIncomeDraft: IncomeDraft? = null,
  incomeCategories: List<CategoryItem> =
    CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity),
  fullIncomeCategories: List<CategoryItem> = incomeCategories,
  onCreateIncomeCategory: (
    suspend (
      nameBn: String,
      nameEn: String,
      iconKey: String,
      colorHex: Long,
      placeLabel: String,
      namePlaceholder: String,
    ) -> CategoryItem
  )? = null,
  onIncomeDraftChange: (IncomeDraft) -> Unit = {},
  onClearIncomeDraft: () -> Unit = {},
  onSaveIncome: (
    editingId: Long?,
    amount: Double,
    sourceName: String,
    categoryKey: String,
    note: String,
    dateIso: String,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSaveExpenseWithRepeat: ((
    editingId: Long?,
    amount: Double,
    itemName: String,
    categoryKey: String,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
    repeatMonthly: Boolean,
  ) -> Unit)? = null,
  onSaveExpenseWithRepeatAndPhotos: ((
    editingId: Long?,
    amount: Double,
    itemName: String,
    categoryKey: String,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
    repeatMonthly: Boolean,
    receiptPhotos: List<ReceiptPhotoAttachment>,
  ) -> Unit)? = null,
  onSuppressNextAutoLock: () -> Unit = {},
  wallets: List<WalletEntity> = listOf(WalletEntity.defaultCashWallet()),
  lastUsedWalletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  shops: List<ShopEntity> = emptyList(),
  creditItemSuggestions: List<String> = emptyList(),
  onLoadCreditDetails: (suspend (Long) -> Pair<CreditPurchaseEntity, List<CreditPurchaseItemEntity>>?)? = null,
  onCreateQuickShop: ((name: String, type: ShopType, phone: String, creditLimit: Double?, onCreated: (Long) -> Unit) -> Unit)? = null,
  onSaveExpenseFull: ((
    editingId: Long?,
    amount: Double,
    itemName: String,
    categoryKey: String,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
    repeatMonthly: Boolean,
    receiptPhotos: List<ReceiptPhotoAttachment>,
    walletId: Long,
    isCreditPurchase: Boolean,
    creditShopId: Long?,
    creditItems: List<CreditPurchaseItemDraft>,
  ) -> Unit)? = null,
  onSaveIncomeWithWallet: ((
    editingId: Long?,
    amount: Double,
    sourceName: String,
    categoryKey: String,
    note: String,
    dateIso: String,
    walletId: Long,
  ) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val outerCoroutineScope = rememberCoroutineScope()

  val todayIso = remember { BengaliFormatters.currentDateIso() }
  val yesterdayIso = remember { BengaliFormatters.yesterdayDateIso() }
  val canSwitchType = editingExpense == null && editingIncome == null
  val activeWallets =
    remember(wallets) { wallets.filter { !it.isArchived }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) } }
  val resolvedDefaultWalletId =
    remember(activeWallets, lastUsedWalletId) {
      activeWallets.firstOrNull { it.id == lastUsedWalletId }?.id
        ?: activeWallets.first().id
    }

  val uiStateHolder =
    remember(editingExpense?.id, editingIncome?.id) {
      SheetDialogHolder(
        initialIsIncome =
          editingIncome != null ||
            (editingExpense == null && restoredDraft == null && restoredIncomeDraft != null)
      )
    }

  val initialRestoredDraft = remember(editingExpense?.id) { restoredDraft }
  val initialRestoredIncomeDraft = remember(editingIncome?.id) { restoredIncomeDraft }

  val expenseForm =
    remember(editingExpense?.id) {
      ExpenseFormHolder(
        editingExpense = editingExpense,
        todayIso = todayIso,
        initialRestoredDraft = initialRestoredDraft,
        yesterdayIso = yesterdayIso,
        defaultWalletId = resolvedDefaultWalletId,
        onDraftChange = onDraftChange,
        onClearDraft = onClearDraft,
      )
    }

  val incomeForm =
    remember(editingIncome?.id) {
      IncomeFormHolder(
        editingIncome = editingIncome,
        todayIso = todayIso,
        initialRestoredDraft = initialRestoredIncomeDraft,
        yesterdayIso = yesterdayIso,
        defaultWalletId = resolvedDefaultWalletId,
        onDraftChange = onIncomeDraftChange,
        onClearDraft = onClearIncomeDraft,
      )
    }

  LaunchedEffect(editingExpense?.id) {
    if (editingExpense != null && editingExpense.isCreditPurchase && initialRestoredDraft == null && onLoadCreditDetails != null) {
      val loaded = onLoadCreditDetails(editingExpense.id)
      if (loaded != null) {
        expenseForm.isCreditPurchase = true
        expenseForm.creditShopId = loaded.first.shopId
        expenseForm.creditItems =
          loaded.second.map { item ->
            val qStr =
              if (item.quantity % 1.0 == 0.0) item.quantity.toLong().toString()
              else item.quantity.toString()
            val pStr =
              if (item.unitPrice <= 0.0) ""
              else if (item.unitPrice % 1.0 == 0.0) item.unitPrice.toLong().toString()
              else item.unitPrice.toString()
            CreditPurchaseItemDraft(itemName = item.itemName, quantityText = qStr, unitPriceText = pStr)
          }
      }
    }
    if (initialRestoredDraft != null) {
      expenseForm.showDraftRestoredBanner = true
      delay(2000L)
      expenseForm.showDraftRestoredBanner = false
    }
  }
  LaunchedEffect(editingIncome?.id) {
    if (initialRestoredIncomeDraft != null) {
      incomeForm.showDraftRestoredBanner = true
      delay(2000L)
      incomeForm.showDraftRestoredBanner = false
    }
  }

  val latestPersistDraft by rememberUpdatedState {
    if (uiStateHolder.isIncomeMode) incomeForm.persistDraftNow() else expenseForm.persistDraftNow()
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP) {
        latestPersistDraft()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      latestPersistDraft()
    }
  }

  val closeWithAutoSave: () -> Unit = {
    focusManager.clearFocus()
    keyboardController?.hide()
    if (uiStateHolder.isIncomeMode) incomeForm.persistDraftNow() else expenseForm.persistDraftNow()
    onDismiss()
  }

  var pendingCameraPhotoFile by remember { mutableStateOf<File?>(null) }
  val cameraLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicture()) { success ->
      val file = pendingCameraPhotoFile
      pendingCameraPhotoFile = null
      if (success && file != null && file.exists()) {
        outerCoroutineScope.launch {
          expenseForm.isProcessingPhotos = true
          try {
            val attachment =
              withContext(Dispatchers.IO) {
                ReceiptPhotoStorage.importFromFile(context, file, deleteSourceAfter = true)
              }
            if (attachment != null) {
              if (expenseForm.receiptPhotos.size >= ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE) {
                ReceiptPhotoStorage.deleteAttachmentFiles(attachment)
                Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
              } else {
                val updated = expenseForm.receiptPhotos + attachment
                expenseForm.newlyAddedPhotoPaths.add(attachment.photoPath)
                expenseForm.receiptPhotos = updated
                expenseForm.hasClearedWithoutEdits = false
                expenseForm.persistDraftNow(
                  expenseForm.buildDraftSnapshot().copy(receiptPhotos = updated)
                )
              }
            }
          } finally {
            expenseForm.isProcessingPhotos = false
          }
        }
      } else {
        file?.delete()
      }
    }

  val galleryLauncher =
    rememberLauncherForActivityResult(
      contract =
        ActivityResultContracts.PickMultipleVisualMedia(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    ) { uris ->
      if (uris.isNotEmpty()) {
        outerCoroutineScope.launch {
          expenseForm.isProcessingPhotos = true
          try {
            val remainingSlots =
              (ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE - expenseForm.receiptPhotos.size)
                .coerceAtLeast(0)
            if (remainingSlots == 0) {
              Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
              return@launch
            }
            val pickedUris = uris.take(remainingSlots)
            if (uris.size > remainingSlots) {
              Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
            }
            val imported =
              withContext(Dispatchers.IO) {
                pickedUris.mapNotNull { uri -> ReceiptPhotoStorage.importAndCompressUri(context, uri) }
              }
            if (imported.isNotEmpty()) {
              imported.forEach { expenseForm.newlyAddedPhotoPaths.add(it.photoPath) }
              val updated =
                (expenseForm.receiptPhotos + imported).take(
                  ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE
                )
              expenseForm.receiptPhotos = updated
              expenseForm.hasClearedWithoutEdits = false
              expenseForm.persistDraftNow(
                expenseForm.buildDraftSnapshot().copy(receiptPhotos = updated)
              )
            }
          } finally {
            expenseForm.isProcessingPhotos = false
          }
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = closeWithAutoSave,
    sheetState = sheetState,
    properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    val keyboardTracker = rememberKeyboardTracker()
    val dismissKeyboard: () -> Unit = {
      focusManager.clearFocus()
      keyboardController?.hide()
    }

    val launchCameraPhoto: () -> Unit = {
      if (expenseForm.receiptPhotos.size >= ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE) {
        Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
      } else {
        dismissKeyboard()
        onSuppressNextAutoLock()
        val (file, uri) = ReceiptPhotoStorage.createCameraTempUri(context)
        pendingCameraPhotoFile = file
        cameraLauncher.launch(uri)
      }
    }

    val launchGalleryPhotos: () -> Unit = {
      if (expenseForm.receiptPhotos.size >= ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE) {
        Toast.makeText(context, strings.receiptPhotoMaxLimitMsg, Toast.LENGTH_SHORT).show()
      } else {
        dismissKeyboard()
        onSuppressNextAutoLock()
        galleryLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      }
    }

    BackHandler {
      val now = System.currentTimeMillis()
      when {
        keyboardTracker.isVisible -> dismissKeyboard()
        now - keyboardTracker.lastClosedAtMs < 400L -> Unit
        else -> closeWithAutoSave()
      }
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .pointerInput(Unit) { detectTapGestures(onTap = { dismissKeyboard() }) },
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              when {
                uiStateHolder.isIncomeMode && editingIncome != null -> strings.editIncomeTitle
                uiStateHolder.isIncomeMode -> strings.newIncomeTitle
                editingExpense != null -> strings.editExpenseTitle
                else -> strings.newExpenseTitle
              },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = closeWithAutoSave,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("close_expense_sheet_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = strings.closeSheetCd,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (canSwitchType) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().height(44.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(false to strings.switchExpenseTab, true to strings.switchIncomeTab)
                .forEach { (incomeTab, label) ->
                  val selected = uiStateHolder.isIncomeMode == incomeTab
                  Surface(
                    onClick = { uiStateHolder.isIncomeMode = incomeTab },
                    shape = RoundedCornerShape(50),
                    color =
                      if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier =
                      Modifier.weight(1f)
                        .height(36.dp)
                        .testTag(if (incomeTab) "entry_mode_income" else "entry_mode_expense"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color =
                          if (selected) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
            }
          }
        }

        val activeDraftBannerVisible =
          if (uiStateHolder.isIncomeMode) incomeForm.showDraftRestoredBanner
          else expenseForm.showDraftRestoredBanner
        AnimatedVisibility(
          visible = activeDraftBannerVisible,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("draft_restored_label"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = strings.draftRestoredLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (uiStateHolder.isIncomeMode) {
          IncomeEntryFormFields(
            form = incomeForm,
            incomeCategories = incomeCategories,
            fullIncomeCategories = fullIncomeCategories,
            wallets = activeWallets,
            todayIso = todayIso,
            yesterdayIso = yesterdayIso,
            canAddCategory = onCreateIncomeCategory != null,
            dismissKeyboard = dismissKeyboard,
            onOpenInlineCategory = { uiStateHolder.showInlineCategoryDialog = true },
            onOpenDatePicker = { uiStateHolder.showDatePicker = true },
          )
        } else {
          ExpenseEntryFormFields(
            form = expenseForm,
            categories = categories,
            fullCategories = fullCategories,
            wallets = activeWallets,
            shops = shops,
            creditItemSuggestions = creditItemSuggestions,
            recentExpenseSuggestions = recentExpenseSuggestions,
            todayIso = todayIso,
            yesterdayIso = yesterdayIso,
            showRepeatSwitch = editingExpense == null && !expenseForm.isCreditPurchase,
            canAddCategory = onCreateCategory != null,
            dismissKeyboard = dismissKeyboard,
            onOpenInlineCategory = { uiStateHolder.showInlineCategoryDialog = true },
            onOpenNewShopDialog = { uiStateHolder.showInlineQuickShopDialog = true },
            onOpenDatePicker = { uiStateHolder.showDatePicker = true },
            onTakePhoto = launchCameraPhoto,
            onPickPhotos = launchGalleryPhotos,
            onViewPhoto = { expenseForm.activeViewerPhoto = it },
          )
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          AnimatedVisibility(visible = keyboardTracker.isVisible, enter = fadeIn(), exit = fadeOut()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = dismissKeyboard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("keyboard_done_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.KeyboardHide,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.doneKeyboardButton,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                dismissKeyboard()
                if (uiStateHolder.isIncomeMode) {
                  val parsed = BengaliFormatters.parseAmountInput(incomeForm.amountText)
                  val invalidAmount = parsed == null || parsed <= 0.0
                  val catKey = incomeForm.selectedCategoryKey
                  val invalidCategory = catKey == null
                  val invalidSource = incomeForm.sourceText.isBlank()
                  if (invalidAmount) incomeForm.showAmountError = true
                  if (invalidCategory) incomeForm.showCategoryError = true
                  if (invalidSource) incomeForm.showSourceError = true
                  if (!invalidAmount && !invalidCategory && !invalidSource && parsed != null && catKey != null) {
                    val finalSource = incomeForm.sourceText
                    val finalNote = incomeForm.noteText
                    val finalDateIso = incomeForm.dateIso
                    val finalWalletId = incomeForm.walletId
                    incomeForm.didSaveSuccess = true
                    incomeForm.clearFormAndDraft()
                    val walletIncomeSaver = onSaveIncomeWithWallet
                    if (walletIncomeSaver != null) {
                      walletIncomeSaver.invoke(
                        editingIncome?.id,
                        parsed,
                        finalSource,
                        catKey,
                        finalNote,
                        finalDateIso,
                        finalWalletId,
                      )
                    } else {
                      onSaveIncome(
                        editingIncome?.id,
                        parsed,
                        finalSource,
                        catKey,
                        finalNote,
                        finalDateIso,
                      )
                    }
                  } else {
                    incomeForm.persistDraftNow()
                  }
                } else {
                  val parsed = BengaliFormatters.parseAmountInput(expenseForm.amountText)
                  val invalidAmount = parsed == null || parsed <= 0.0
                  val catKey = expenseForm.selectedCategoryKey
                  val invalidCategory = catKey == null
                  val invalidItem = expenseForm.itemNameText.isBlank()
                  val invalidCreditShop = expenseForm.isCreditPurchase && expenseForm.creditShopId == null
                  if (invalidAmount) expenseForm.showAmountError = true
                  if (invalidCategory) expenseForm.showCategoryError = true
                  if (invalidItem) expenseForm.showItemNameError = true
                  if (invalidCreditShop) expenseForm.showCreditShopError = true
                  if (!invalidAmount && !invalidCategory && !invalidItem && !invalidCreditShop && parsed != null && catKey != null) {
                    val finalItemName = expenseForm.itemNameText
                    val finalPlace = expenseForm.placeText
                    val finalNote = expenseForm.noteText
                    val finalDateIso = expenseForm.dateIso
                    val finalIsNeeded = expenseForm.isNeeded
                    val finalRepeatMonthly = expenseForm.repeatMonthly && editingExpense == null && !expenseForm.isCreditPurchase
                    val finalPhotos = expenseForm.receiptPhotos.toList()
                    val finalWalletId = expenseForm.walletId
                    val finalIsCredit = expenseForm.isCreditPurchase
                    val finalCreditShopId = expenseForm.creditShopId
                    val finalCreditItems = expenseForm.creditItems.toList()
                    expenseForm.didSaveSuccess = true
                    expenseForm.newlyAddedPhotoPaths.clear()
                    expenseForm.clearFormAndDraft()
                    val fullSaver = onSaveExpenseFull
                    val photoRepeatSaver = onSaveExpenseWithRepeatAndPhotos
                    val repeatSaver = onSaveExpenseWithRepeat
                    if (fullSaver != null) {
                      fullSaver.invoke(
                        editingExpense?.id,
                        parsed,
                        finalItemName,
                        catKey,
                        finalPlace,
                        finalNote,
                        finalDateIso,
                        finalIsNeeded,
                        finalRepeatMonthly,
                        finalPhotos,
                        finalWalletId,
                        finalIsCredit,
                        finalCreditShopId,
                        finalCreditItems,
                      )
                    } else if (photoRepeatSaver != null) {
                      photoRepeatSaver.invoke(
                        editingExpense?.id,
                        parsed,
                        finalItemName,
                        catKey,
                        finalPlace,
                        finalNote,
                        finalDateIso,
                        finalIsNeeded,
                        finalRepeatMonthly,
                        finalPhotos,
                      )
                    } else if (repeatSaver != null) {
                      repeatSaver.invoke(
                        editingExpense?.id,
                        parsed,
                        finalItemName,
                        catKey,
                        finalPlace,
                        finalNote,
                        finalDateIso,
                        finalIsNeeded,
                        finalRepeatMonthly,
                      )
                    } else {
                      onSave(
                        editingExpense?.id,
                        parsed,
                        finalItemName,
                        catKey,
                        finalPlace,
                        finalNote,
                        finalDateIso,
                        finalIsNeeded,
                      )
                    }
                  } else {
                    expenseForm.persistDraftNow()
                  }
                }
              },
              modifier =
                Modifier.weight(1.35f)
                  .height(52.dp)
                  .testTag(if (uiStateHolder.isIncomeMode) "save_income_button" else "save_expense_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Text(
                text = strings.saveAction,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }

            OutlinedButton(
              onClick = {
                dismissKeyboard()
                val fieldCount =
                  if (uiStateHolder.isIncomeMode) incomeForm.buildDraftSnapshot().populatedFieldCount()
                  else expenseForm.buildDraftSnapshot().populatedFieldCount()
                if (fieldCount > 1) {
                  uiStateHolder.showClearConfirmDialog = true
                } else {
                  if (uiStateHolder.isIncomeMode) incomeForm.clearFormAndDraft()
                  else expenseForm.clearFormAndDraft()
                }
              },
              modifier =
                Modifier.weight(1f)
                  .height(52.dp)
                  .testTag(if (uiStateHolder.isIncomeMode) "clear_income_button" else "clear_expense_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Text(
                text = strings.clearFormButton,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }

  if (uiStateHolder.showDatePicker) {
    val activeIso = if (uiStateHolder.isIncomeMode) incomeForm.dateIso else expenseForm.dateIso
    val datePickerState =
      rememberDatePickerState(initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(activeIso))
    DatePickerDialog(
      onDismissRequest = { uiStateHolder.showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val picked = BengaliFormatters.millisToDateIso(millis)
              val mode =
                when (picked) {
                  todayIso -> DraftDateMode.TODAY
                  yesterdayIso -> DraftDateMode.YESTERDAY
                  else -> DraftDateMode.CUSTOM
                }
              if (uiStateHolder.isIncomeMode) {
                incomeForm.dateIso = picked
                incomeForm.dateSelectionMode = mode
                incomeForm.hasClearedWithoutEdits = false
                incomeForm.persistDraftNow(
                  incomeForm.buildDraftSnapshot().copy(dateMode = mode, dateIso = picked)
                )
              } else {
                expenseForm.dateIso = picked
                expenseForm.dateSelectionMode = mode
                expenseForm.hasClearedWithoutEdits = false
                expenseForm.persistDraftNow(
                  expenseForm.buildDraftSnapshot().copy(dateMode = mode, dateIso = picked)
                )
              }
            }
            uiStateHolder.showDatePicker = false
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { uiStateHolder.showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (uiStateHolder.showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { uiStateHolder.showClearConfirmDialog = false },
      title = { Text(strings.clearDraftConfirmTitle, style = MaterialTheme.typography.titleLarge) },
      text = { Text(strings.clearDraftConfirmMessage, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        Button(
          onClick = {
            uiStateHolder.showClearConfirmDialog = false
            if (uiStateHolder.isIncomeMode) incomeForm.clearFormAndDraft()
            else expenseForm.clearFormAndDraft()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_clear_draft_button"),
        ) {
          Text(strings.clearDraftConfirmYes)
        }
      },
      dismissButton = {
        TextButton(onClick = { uiStateHolder.showClearConfirmDialog = false }) {
          Text(strings.cancelAction)
        }
      },
    )
  }

  val inlineCreator = if (uiStateHolder.isIncomeMode) onCreateIncomeCategory else onCreateCategory
  if (uiStateHolder.showInlineCategoryDialog && inlineCreator != null) {
    CategoryEditorDialog(
      editingCategory = null,
      onDismiss = { uiStateHolder.showInlineCategoryDialog = false },
      onSave = { name, placeLabel, exampleHint, iconKey, colorHex ->
        outerCoroutineScope.launch {
          val created =
            inlineCreator.invoke(name, name, iconKey, colorHex, placeLabel, exampleHint)
          if (uiStateHolder.isIncomeMode) {
            incomeForm.selectedCategoryKey = created.key
            incomeForm.hasClearedWithoutEdits = false
            incomeForm.showCategoryError = false
            incomeForm.persistDraftNow(incomeForm.buildDraftSnapshot().copy(categoryKey = created.key))
          } else {
            expenseForm.selectedCategoryKey = created.key
            expenseForm.hasClearedWithoutEdits = false
            expenseForm.showCategoryError = false
            expenseForm.persistDraftNow(expenseForm.buildDraftSnapshot().copy(categoryKey = created.key))
          }
          uiStateHolder.showInlineCategoryDialog = false
        }
      },
    )
  }

  if (uiStateHolder.showInlineQuickShopDialog && onCreateQuickShop != null) {
    QuickAddShopDialog(
      onDismiss = { uiStateHolder.showInlineQuickShopDialog = false },
      onCreateShop = { shopName, shopType, phone, limit ->
        onCreateQuickShop.invoke(shopName, shopType, phone, limit) { newShopId ->
          expenseForm.isCreditPurchase = true
          expenseForm.creditShopId = newShopId
          expenseForm.showCreditShopError = false
          expenseForm.hasClearedWithoutEdits = false
          if (expenseForm.placeText.isBlank()) {
            expenseForm.placeText = shopName
          }
          expenseForm.persistDraftNow(
            expenseForm.buildDraftSnapshot().copy(
              isCreditPurchase = true,
              creditShopId = newShopId,
              place = expenseForm.placeText,
            )
          )
          uiStateHolder.showInlineQuickShopDialog = false
        }
      },
    )
  }

  expenseForm.activeViewerPhoto?.let { activePhoto ->
    ReceiptPhotoViewerDialog(
      attachment = activePhoto,
      onDismiss = { expenseForm.activeViewerPhoto = null },
      onDelete = {
        val remaining = expenseForm.receiptPhotos.filterNot { it.photoPath == activePhoto.photoPath }
        if (activePhoto.photoPath in expenseForm.newlyAddedPhotoPaths) {
          expenseForm.newlyAddedPhotoPaths.remove(activePhoto.photoPath)
          ReceiptPhotoStorage.deleteAttachmentFiles(activePhoto)
        }
        expenseForm.receiptPhotos = remaining
        expenseForm.hasClearedWithoutEdits = false
        expenseForm.activeViewerPhoto = null
        expenseForm.persistDraftNow(
          expenseForm.buildDraftSnapshot().copy(receiptPhotos = remaining)
        )
      },
      onSuppressNextAutoLock = onSuppressNextAutoLock,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun IncomeEntryFormFields(
  form: IncomeFormHolder,
  incomeCategories: List<CategoryItem>,
  fullIncomeCategories: List<CategoryItem>,
  wallets: List<WalletEntity>,
  todayIso: String,
  yesterdayIso: String,
  canAddCategory: Boolean,
  dismissKeyboard: () -> Unit,
  onOpenInlineCategory: () -> Unit,
  onOpenDatePicker: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val coroutineScope = rememberCoroutineScope()
  val amountBringIntoView = remember { BringIntoViewRequester() }
  val sourceBringIntoView = remember { BringIntoViewRequester() }
  val noteBringIntoView = remember { BringIntoViewRequester() }

  val selectedIncomeCategoryItem: CategoryItem? =
    remember(form.selectedCategoryKey, incomeCategories, fullIncomeCategories) {
      form.selectedCategoryKey?.let { key ->
        incomeCategories.firstOrNull { it.key == key }
          ?: fullIncomeCategories.firstOrNull { it.key == key }
          ?: CategoryCatalog.resolveForIncome(0L, key, fullIncomeCategories)
      }
    }

  val chipIncomeCategories =
    remember(incomeCategories, fullIncomeCategories, form.selectedCategoryKey) {
      val selectedKey = form.selectedCategoryKey
      if (selectedKey != null && incomeCategories.none { it.key == selectedKey }) {
        val hiddenSelected = fullIncomeCategories.firstOrNull { it.key == selectedKey }
        if (hiddenSelected != null) incomeCategories + hiddenSelected else incomeCategories
      } else {
        incomeCategories
      }
    }

  OutlinedTextField(
    value = form.amountText,
    onValueChange = {
      val clean = BengaliFormatters.sanitizeNumericInput(it)
      form.amountText = clean
      form.hasClearedWithoutEdits = false
      form.showAmountError = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(amountText = clean))
    },
    label = { Text(strings.amountLabel) },
    prefix = {
      Text(
        text = "৳ ",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    },
    placeholder = { Text(strings.amountPlaceholder) },
    isError = form.showAmountError,
    supportingText =
      if (form.showAmountError) {
        { Text(strings.amountError) }
      } else null,
    keyboardOptions =
      KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    keyboardActions =
      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    singleLine = true,
    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(amountBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              amountBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("income_amount_input"),
  )

  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    listOf(500, 1000, 5000, 10000, 20000).forEach { preset ->
      FilterChip(
        selected = form.amountText == preset.toString(),
        onClick = {
          val presetStr = preset.toString()
          form.amountText = presetStr
          form.hasClearedWithoutEdits = false
          form.showAmountError = false
          form.persistDraftNow(form.buildDraftSnapshot().copy(amountText = presetStr))
        },
        label = {
          Text(
            text = "৳ ${BengaliFormatters.formatInt(preset, lang)}",
            style = MaterialTheme.typography.labelLarge,
          )
        },
      )
    }
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      if (form.showCategoryError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
      else Color.Transparent,
    border =
      if (form.showCategoryError) BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
      else null,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = if (form.showCategoryError) Modifier.padding(10.dp) else Modifier,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "${strings.categoryLabel} *",
        style = MaterialTheme.typography.titleSmall,
        color =
          if (form.showCategoryError) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurface,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        chipIncomeCategories.forEach { cat ->
          val isSelected = form.selectedCategoryKey == cat.key
          FilterChip(
            selected = isSelected,
            onClick = {
              form.selectedCategoryKey = cat.key
              form.hasClearedWithoutEdits = false
              form.showCategoryError = false
              form.persistDraftNow(form.buildDraftSnapshot().copy(categoryKey = cat.key))
            },
            leadingIcon = {
              Icon(
                imageVector = cat.icon,
                contentDescription = null,
                tint =
                  if (isSelected) cat.accentColor
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            },
            label = {
              Text(text = cat.label(lang), style = MaterialTheme.typography.labelLarge)
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = cat.accentColor.copy(alpha = 0.18f),
                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
              ),
            modifier = Modifier.testTag("income_category_chip_${cat.key}"),
          )
        }
        if (canAddCategory) {
          FilterChip(
            selected = false,
            onClick = {
              dismissKeyboard()
              onOpenInlineCategory()
            },
            label = {
              Text(
                text = strings.newCategoryChipLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            },
            modifier = Modifier.testTag("add_income_category_inline_chip"),
          )
        }
      }
      if (form.showCategoryError) {
        Text(
          text = strings.categoryError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }

  OutlinedTextField(
    value = form.sourceText,
    onValueChange = {
      form.sourceText = it
      form.hasClearedWithoutEdits = false
      form.showSourceError = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(sourceName = it))
    },
    label = { Text("${strings.incomeSourceLabel} *") },
    placeholder = {
      Text(selectedIncomeCategoryItem?.namePlaceholder(lang) ?: strings.incomeSourcePlaceholder)
    },
    isError = form.showSourceError,
    supportingText =
      if (form.showSourceError) {
        { Text(strings.incomeSourceError) }
      } else null,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    singleLine = true,
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(sourceBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              sourceBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("income_source_input"),
  )

  OutlinedTextField(
    value = form.noteText,
    onValueChange = {
      form.noteText = it
      form.hasClearedWithoutEdits = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(note = it))
    },
    label = { Text(strings.noteLabel) },
    placeholder = { Text(strings.notePlaceholder) },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
    maxLines = 2,
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(noteBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              noteBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("income_note_input"),
  )

  if (wallets.isNotEmpty()) {
    Text(
      text = strings.walletChipLabel,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      wallets.forEach { w ->
        FilterChip(
          selected = form.walletId == w.id,
          onClick = {
            form.walletId = w.id
            form.hasClearedWithoutEdits = false
            form.persistDraftNow(form.buildDraftSnapshot().copy(walletId = w.id))
          },
          label = { Text(w.name) },
          modifier = Modifier.testTag("income_wallet_chip_${w.id}"),
        )
      }
    }
  }

  Text(
    text = "${strings.datePrefix} ${BengaliFormatters.formatBengaliDate(form.dateIso, lang)}",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurface,
  )
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = form.dateSelectionMode == DraftDateMode.TODAY || form.dateIso == todayIso,
      onClick = {
        form.dateSelectionMode = DraftDateMode.TODAY
        form.dateIso = todayIso
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(
          form.buildDraftSnapshot().copy(dateMode = DraftDateMode.TODAY, dateIso = todayIso)
        )
      },
      label = { Text(strings.todayChip) },
      modifier = Modifier.testTag("income_date_chip_today"),
    )
    FilterChip(
      selected = form.dateSelectionMode == DraftDateMode.YESTERDAY && form.dateIso == yesterdayIso,
      onClick = {
        form.dateSelectionMode = DraftDateMode.YESTERDAY
        form.dateIso = yesterdayIso
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(
          form.buildDraftSnapshot().copy(dateMode = DraftDateMode.YESTERDAY, dateIso = yesterdayIso)
        )
      },
      label = { Text(strings.yesterdayChip) },
      modifier = Modifier.testTag("income_date_chip_yesterday"),
    )
    OutlinedButton(
      onClick = {
        dismissKeyboard()
        onOpenDatePicker()
      },
      modifier = Modifier.weight(1f).testTag("income_pick_date_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.CalendarToday,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(strings.pickDateButton, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ExpenseEntryFormFields(
  form: ExpenseFormHolder,
  categories: List<CategoryItem>,
  fullCategories: List<CategoryItem>,
  wallets: List<WalletEntity>,
  shops: List<ShopEntity>,
  creditItemSuggestions: List<String>,
  recentExpenseSuggestions: List<ExpenseSuggestion>,
  todayIso: String,
  yesterdayIso: String,
  showRepeatSwitch: Boolean,
  canAddCategory: Boolean,
  dismissKeyboard: () -> Unit,
  onOpenInlineCategory: () -> Unit,
  onOpenNewShopDialog: () -> Unit,
  onOpenDatePicker: () -> Unit,
  onTakePhoto: () -> Unit = {},
  onPickPhotos: () -> Unit = {},
  onViewPhoto: (ReceiptPhotoAttachment) -> Unit = {},
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val coroutineScope = rememberCoroutineScope()
  val amountBringIntoView = remember { BringIntoViewRequester() }
  val itemNameBringIntoView = remember { BringIntoViewRequester() }
  val placeBringIntoView = remember { BringIntoViewRequester() }
  val noteBringIntoView = remember { BringIntoViewRequester() }

  val selectedCategoryItem: CategoryItem? =
    remember(form.selectedCategoryKey, categories, fullCategories) {
      form.selectedCategoryKey?.let { key ->
        categories.firstOrNull { it.key == key }
          ?: fullCategories.firstOrNull { it.key == key }
          ?: CategoryCatalog.resolveForExpense(0L, key, fullCategories)
      }
    }

  val chipCategories =
    remember(categories, fullCategories, form.selectedCategoryKey) {
      val selectedKey = form.selectedCategoryKey
      if (selectedKey != null && categories.none { it.key == selectedKey }) {
        val hiddenSelected = fullCategories.firstOrNull { it.key == selectedKey }
        if (hiddenSelected != null) categories + hiddenSelected else categories
      } else {
        categories
      }
    }

  val filteredCategorySuggestions =
    remember(form.selectedCategoryKey, form.itemNameText, recentExpenseSuggestions) {
      val catKey = form.selectedCategoryKey ?: return@remember emptyList()
      val query = form.itemNameText.trim()
      val sameCategory = recentExpenseSuggestions.filter { it.categoryKey == catKey }
      if (query.isEmpty()) {
        emptyList()
      } else {
        sameCategory
          .filter { suggestion ->
            suggestion.name.contains(query, ignoreCase = true) &&
              !suggestion.name.equals(query, ignoreCase = true)
          }
          .take(6)
      }
    }

  val categoryPlaceSuggestions =
    remember(form.selectedCategoryKey, recentExpenseSuggestions) {
      val catKey = form.selectedCategoryKey
      if (catKey != null) {
        recentExpenseSuggestions
          .filter { it.categoryKey == catKey && it.place.isNotBlank() }
          .map { it.place }
          .distinct()
          .take(5)
      } else {
        emptyList()
      }
    }

  OutlinedTextField(
    value = form.amountText,
    onValueChange = {
      val clean = BengaliFormatters.sanitizeNumericInput(it)
      form.amountText = clean
      form.hasClearedWithoutEdits = false
      form.showAmountError = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(amountText = clean))
    },
    label = { Text(strings.amountLabel) },
    prefix = {
      Text(
        text = "৳ ",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    },
    placeholder = { Text(strings.amountPlaceholder) },
    isError = form.showAmountError,
    supportingText =
      if (form.showAmountError) {
        { Text(strings.amountError) }
      } else null,
    keyboardOptions =
      KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    keyboardActions =
      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    singleLine = true,
    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(amountBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              amountBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("expense_amount_input"),
  )

  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    listOf(50, 100, 200, 500, 1000).forEach { preset ->
      FilterChip(
        selected = form.amountText == preset.toString(),
        onClick = {
          val presetStr = preset.toString()
          form.amountText = presetStr
          form.hasClearedWithoutEdits = false
          form.showAmountError = false
          form.persistDraftNow(form.buildDraftSnapshot().copy(amountText = presetStr))
        },
        label = {
          Text(
            text = "৳ ${BengaliFormatters.formatInt(preset, lang)}",
            style = MaterialTheme.typography.labelLarge,
          )
        },
      )
    }
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      if (form.showCategoryError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
      else Color.Transparent,
    border =
      if (form.showCategoryError) BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
      else null,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = if (form.showCategoryError) Modifier.padding(10.dp) else Modifier,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "${strings.categoryLabel} *",
        style = MaterialTheme.typography.titleSmall,
        color =
          if (form.showCategoryError) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurface,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        chipCategories.forEach { cat ->
          val isSelected = form.selectedCategoryKey == cat.key
          FilterChip(
            selected = isSelected,
            onClick = {
              form.selectedCategoryKey = cat.key
              form.hasClearedWithoutEdits = false
              form.showCategoryError = false
              form.persistDraftNow(form.buildDraftSnapshot().copy(categoryKey = cat.key))
            },
            leadingIcon = {
              Icon(
                imageVector = cat.icon,
                contentDescription = null,
                tint =
                  if (isSelected) cat.accentColor
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            },
            label = {
              Text(text = cat.label(lang), style = MaterialTheme.typography.labelLarge)
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = cat.accentColor.copy(alpha = 0.18f),
                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
              ),
            modifier = Modifier.testTag("category_chip_${cat.key}"),
          )
        }
        if (canAddCategory) {
          FilterChip(
            selected = false,
            onClick = {
              dismissKeyboard()
              onOpenInlineCategory()
            },
            label = {
              Text(
                text = strings.newCategoryChipLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            },
            modifier = Modifier.testTag("add_category_inline_chip"),
          )
        }
      }
      if (form.showCategoryError) {
        Text(
          text = strings.categoryError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("category_error_text"),
        )
      }
    }
  }

  val activeCategory = selectedCategoryItem
  OutlinedTextField(
    value = form.itemNameText,
    onValueChange = {
      form.itemNameText = it
      form.hasClearedWithoutEdits = false
      form.showItemNameError = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(itemName = it))
    },
    enabled = activeCategory != null,
    label = { Text("${strings.expenseItemNameLabel} *") },
    placeholder = {
      Text(text = activeCategory?.namePlaceholder(lang) ?: strings.selectCategoryFirstHint)
    },
    isError = form.showItemNameError,
    supportingText =
      when {
        form.showItemNameError -> {
          { Text(strings.expenseItemNameError) }
        }
        activeCategory == null -> {
          { Text(strings.selectCategoryFirstHint) }
        }
        else -> null
      },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    singleLine = true,
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(itemNameBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              itemNameBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("expense_item_name_input"),
  )

  if (filteredCategorySuggestions.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = strings.suggestionsLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        filteredCategorySuggestions.forEach { suggestion ->
          FilterChip(
            selected = form.itemNameText.equals(suggestion.name, ignoreCase = true),
            onClick = {
              form.itemNameText = suggestion.name
              form.placeText = suggestion.place
              form.isNeeded = suggestion.isNeeded
              form.hasClearedWithoutEdits = false
              form.showItemNameError = false
              form.persistDraftNow(
                form.buildDraftSnapshot().copy(
                  itemName = suggestion.name,
                  place = suggestion.place,
                  isNeeded = suggestion.isNeeded,
                )
              )
            },
            label = {
              val chipText =
                if (suggestion.place.isNotBlank()) "${suggestion.name} (${suggestion.place})"
                else suggestion.name
              Text(text = chipText, style = MaterialTheme.typography.labelMedium)
            },
            modifier = Modifier.testTag("expense_suggestion_chip_${suggestion.name}"),
          )
        }
      }
    }
  }

  OutlinedTextField(
    value = form.placeText,
    onValueChange = {
      form.placeText = it
      form.hasClearedWithoutEdits = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(place = it))
    },
    label = { Text(activeCategory?.placeLabel(lang) ?: strings.placeLabel) },
    placeholder = {
      Text(activeCategory?.placePlaceholder(lang) ?: strings.placePlaceholder)
    },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    singleLine = true,
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(placeBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              placeBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("expense_place_input"),
  )

  if (categoryPlaceSuggestions.isNotEmpty()) {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      categoryPlaceSuggestions.forEach { recent ->
        FilterChip(
          selected = form.placeText == recent,
          onClick = {
            form.placeText = recent
            form.hasClearedWithoutEdits = false
            form.persistDraftNow(form.buildDraftSnapshot().copy(place = recent))
          },
          label = { Text(text = recent, style = MaterialTheme.typography.labelMedium) },
        )
      }
    }
  }

  Text(
    text = strings.expenseTypeLabel,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurface,
  )
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    NecessityBigButton(
      label = strings.neededLabel,
      selected = form.isNeeded,
      icon = Icons.Rounded.CheckCircle,
      activeContainer = semantic.neededContainer,
      activeContent = semantic.neededContent,
      onClick = {
        form.isNeeded = true
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(form.buildDraftSnapshot().copy(isNeeded = true))
      },
      modifier = Modifier.weight(1f).testTag("toggle_needed"),
    )
    NecessityBigButton(
      label = strings.unneededLabel,
      selected = !form.isNeeded,
      icon = Icons.Rounded.HighlightOff,
      activeContainer = semantic.unneededContainer,
      activeContent = semantic.unneededContent,
      onClick = {
        form.isNeeded = false
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(form.buildDraftSnapshot().copy(isNeeded = false))
      },
      modifier = Modifier.weight(1f).testTag("toggle_unneeded"),
    )
  }

  CreditPurchaseFormSection(
    isCreditPurchase = form.isCreditPurchase,
    onToggleCredit = { enabled ->
      form.isCreditPurchase = enabled
      form.showCreditShopError = false
      form.hasClearedWithoutEdits = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(isCreditPurchase = enabled))
    },
    shops = shops,
    selectedShopId = form.creditShopId,
    showShopError = form.showCreditShopError,
    onSelectShop = { shop ->
      form.creditShopId = shop.id
      form.showCreditShopError = false
      form.hasClearedWithoutEdits = false
      if (form.placeText.isBlank()) {
        form.placeText = shop.name
      }
      form.persistDraftNow(
        form.buildDraftSnapshot().copy(creditShopId = shop.id, place = form.placeText)
      )
    },
    onOpenNewShopDialog = {
      dismissKeyboard()
      onOpenNewShopDialog()
    },
    creditItems = form.creditItems,
    itemSuggestions = creditItemSuggestions,
    onCreditItemsChange = { updatedItems ->
      form.creditItems = updatedItems
      val itemsTotal = updatedItems.sumOf { it.computedLineTotal() ?: 0.0 }
      if (itemsTotal > 0.0) {
        form.amountText =
          if (itemsTotal % 1.0 == 0.0) itemsTotal.toLong().toString()
          else String.format(java.util.Locale.US, "%.2f", itemsTotal)
        form.showAmountError = false
      }
      form.hasClearedWithoutEdits = false
      form.persistDraftNow(
        form.buildDraftSnapshot().copy(creditItems = updatedItems, amountText = form.amountText)
      )
    },
  )

  if (!form.isCreditPurchase && wallets.isNotEmpty()) {
    Text(
      text = strings.walletChipLabel,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      wallets.forEach { w ->
        FilterChip(
          selected = form.walletId == w.id,
          onClick = {
            form.walletId = w.id
            form.hasClearedWithoutEdits = false
            form.persistDraftNow(form.buildDraftSnapshot().copy(walletId = w.id))
          },
          label = { Text(w.name) },
          modifier = Modifier.testTag("expense_wallet_chip_${w.id}"),
        )
      }
    }
  }

  OutlinedTextField(
    value = form.noteText,
    onValueChange = {
      form.noteText = it
      form.hasClearedWithoutEdits = false
      form.persistDraftNow(form.buildDraftSnapshot().copy(note = it))
    },
    label = { Text(strings.noteLabel) },
    placeholder = { Text(strings.notePlaceholder) },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
    maxLines = 2,
    modifier =
      Modifier.fillMaxWidth()
        .bringIntoViewRequester(noteBringIntoView)
        .onFocusChanged { state ->
          if (state.isFocused) {
            coroutineScope.launch {
              delay(200L)
              noteBringIntoView.bringIntoView()
            }
          }
        }
        .testTag("expense_note_input"),
  )

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().testTag("receipt_photos_section"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            "${strings.receiptPhotosButton} (${BengaliFormatters.formatInt(form.receiptPhotos.size, lang)}/${BengaliFormatters.formatInt(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE, lang)})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (form.isProcessingPhotos) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onTakePhoto,
          enabled =
            !form.isProcessingPhotos &&
              form.receiptPhotos.size < ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_camera_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.receiptPhotoCamera,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = onPickPhotos,
          enabled =
            !form.isProcessingPhotos &&
              form.receiptPhotos.size < ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_gallery_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.receiptPhotoGallery,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (form.receiptPhotos.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          itemsIndexed(
            items = form.receiptPhotos,
            key = { _, item -> item.photoPath },
          ) { index, photo ->
            val previewFile =
              remember(photo.thumbPath, photo.photoPath, photo.fileName) {
                ReceiptPhotoStorage.resolveExistingThumbFile(context, photo)
                  ?: ReceiptPhotoStorage.resolveExistingPhotoFile(context, photo)
              }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier =
                Modifier.size(72.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onViewPhoto(photo) }
                  .testTag("receipt_photo_thumb_$index"),
            ) {
              if (previewFile != null) {
                AsyncImage(
                  model =
                    ImageRequest.Builder(context)
                      .data(previewFile)
                      .crossfade(true)
                      .build(),
                  contentDescription = strings.receiptPhotosButton,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(72.dp),
                )
              } else {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = strings.receiptPhotosButton,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  Text(
    text = "${strings.datePrefix} ${BengaliFormatters.formatBengaliDate(form.dateIso, lang)}",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurface,
  )
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = form.dateSelectionMode == DraftDateMode.TODAY || form.dateIso == todayIso,
      onClick = {
        form.dateSelectionMode = DraftDateMode.TODAY
        form.dateIso = todayIso
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(
          form.buildDraftSnapshot().copy(dateMode = DraftDateMode.TODAY, dateIso = todayIso)
        )
      },
      label = { Text(strings.todayChip) },
      modifier = Modifier.testTag("date_chip_today"),
    )
    FilterChip(
      selected = form.dateSelectionMode == DraftDateMode.YESTERDAY && form.dateIso == yesterdayIso,
      onClick = {
        form.dateSelectionMode = DraftDateMode.YESTERDAY
        form.dateIso = yesterdayIso
        form.hasClearedWithoutEdits = false
        form.persistDraftNow(
          form.buildDraftSnapshot().copy(dateMode = DraftDateMode.YESTERDAY, dateIso = yesterdayIso)
        )
      },
      label = { Text(strings.yesterdayChip) },
      modifier = Modifier.testTag("date_chip_yesterday"),
    )
    OutlinedButton(
      onClick = {
        dismissKeyboard()
        onOpenDatePicker()
      },
      modifier = Modifier.weight(1f).testTag("pick_date_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.CalendarToday,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(strings.pickDateButton, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
  }

  if (showRepeatSwitch) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = strings.repeatMonthlySwitchLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Switch(
          checked = form.repeatMonthly,
          onCheckedChange = { form.repeatMonthly = it },
          modifier = Modifier.testTag("repeat_monthly_switch"),
        )
      }
    }
  }
}

@Composable
private fun NecessityBigButton(
  label: String,
  selected: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  activeContainer: androidx.compose.ui.graphics.Color,
  activeContent: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(52.dp),
    shape = RoundedCornerShape(14.dp),
    color = if (selected) activeContainer else MaterialTheme.colorScheme.surfaceContainer,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) activeContent else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingItemDialog(
  editingItem: ShoppingItemEntity?,
  categories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList()),
  onDismiss: () -> Unit,
  onSave: (
    editingId: Long?,
    name: String,
    estimatedPrice: Double,
    categoryKey: String,
    place: String,
    existingIsBought: Boolean,
    existingLinkedExpenseId: Long?,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val initialName = remember(editingItem) { editingItem?.name ?: "" }
  val initialPrice =
    remember(editingItem) {
      editingItem?.let {
        if (it.estimatedPrice % 1.0 == 0.0) it.estimatedPrice.toLong().toString()
        else it.estimatedPrice.toString()
      } ?: ""
    }
  val initialCategoryKey =
    remember(editingItem) { editingItem?.category ?: ExpenseCategory.GROCERIES.name }
  val initialPlace = remember(editingItem) { editingItem?.place ?: "" }

  var nameText by rememberSaveable(editingItem?.id) { mutableStateOf(initialName) }
  var priceText by rememberSaveable(editingItem?.id) { mutableStateOf(initialPrice) }
  var selectedCategoryKey by rememberSaveable(editingItem?.id) { mutableStateOf(initialCategoryKey) }
  var placeText by rememberSaveable(editingItem?.id) { mutableStateOf(initialPlace) }
  var nameError by remember { mutableStateOf(false) }
  var priceError by remember { mutableStateOf(false) }
  var showDiscardDialog by remember { mutableStateOf(false) }

  val hasUnsavedChanges =
    if (editingItem == null) {
      nameText.isNotBlank() || priceText.isNotBlank() || placeText.isNotBlank()
    } else {
      nameText != initialName ||
        priceText != initialPrice ||
        selectedCategoryKey != initialCategoryKey ||
        placeText != initialPlace
    }

  AlertDialog(
    onDismissRequest = {
      focusManager.clearFocus()
      keyboardController?.hide()
      if (hasUnsavedChanges) showDiscardDialog = true else onDismiss()
    },
    properties = DialogProperties(dismissOnBackPress = false),
    title = {
      Text(
        text =
          if (editingItem == null) strings.addShoppingDialogTitle
          else strings.editShoppingDialogTitle,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      val keyboardTracker = rememberKeyboardTracker()
      val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
      }

      BackHandler {
        val now = System.currentTimeMillis()
        when {
          keyboardTracker.isVisible -> dismissKeyboard()
          now - keyboardTracker.lastClosedAtMs < 400L -> Unit
          hasUnsavedChanges -> showDiscardDialog = true
          else -> onDismiss()
        }
      }

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .pointerInput(Unit) { detectTapGestures(onTap = { dismissKeyboard() }) },
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (keyboardTracker.isVisible) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            FilledTonalButton(onClick = dismissKeyboard) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.doneKeyboardButton)
            }
          }
        }

        OutlinedTextField(
          value = nameText,
          onValueChange = {
            nameText = it
            nameError = false
          },
          label = { Text(strings.itemNameLabel) },
          placeholder = { Text(strings.itemNamePlaceholder) },
          isError = nameError,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shopping_name_input"),
        )
        OutlinedTextField(
          value = priceText,
          onValueChange = {
            priceText = BengaliFormatters.sanitizeNumericInput(it)
            priceError = false
          },
          label = { Text(strings.estimatedPriceLabel) },
          prefix = { Text("৳ ") },
          placeholder = { Text(strings.estimatedPricePlaceholder) },
          isError = priceError,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
          keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shopping_price_input"),
        )
        OutlinedTextField(
          value = placeText,
          onValueChange = { placeText = it },
          label = { Text(strings.shopOptionalLabel) },
          placeholder = { Text(strings.shopOptionalPlaceholder) },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          text = strings.categoryLabel,
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategoryKey == cat.key,
              onClick = { selectedCategoryKey = cat.key },
              label = { Text(cat.label(lang), style = MaterialTheme.typography.labelMedium) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          val parsedPrice = BengaliFormatters.parseAmountInput(priceText)
          if (nameText.isBlank()) {
            nameError = true
          }
          if (parsedPrice == null || parsedPrice <= 0.0) {
            priceError = true
          }
          if (nameText.isNotBlank() && parsedPrice != null && parsedPrice > 0.0) {
            onSave(
              editingItem?.id,
              nameText,
              parsedPrice,
              selectedCategoryKey,
              placeText,
              editingItem?.isBought ?: false,
              editingItem?.linkedExpenseId,
            )
          }
        },
        modifier = Modifier.testTag("save_shopping_item_button"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          if (hasUnsavedChanges) showDiscardDialog = true else onDismiss()
        }
      ) {
        Text(strings.cancelAction)
      }
    },
  )

  if (showDiscardDialog) {
    DiscardChangesDialog(
      onDismissKeepEditing = { showDiscardDialog = false },
      onConfirmDiscard = {
        showDiscardDialog = false
        onDismiss()
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetSetDialog(
  yearMonth: String,
  currentLimit: Double?,
  onDismiss: () -> Unit,
  onSave: (Double) -> Unit,
  titleOverride: String? = null,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val initialLimitText =
    remember(currentLimit) {
      currentLimit?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    }

  var limitText by rememberSaveable(yearMonth, currentLimit) { mutableStateOf(initialLimitText) }
  var showError by remember { mutableStateOf(false) }
  var showDiscardDialog by remember { mutableStateOf(false) }

  val hasUnsavedChanges = limitText != initialLimitText && limitText.isNotBlank()

  AlertDialog(
    onDismissRequest = {
      focusManager.clearFocus()
      keyboardController?.hide()
      if (hasUnsavedChanges) showDiscardDialog = true else onDismiss()
    },
    properties = DialogProperties(dismissOnBackPress = false),
    title = {
      Text(
        text =
          if (!titleOverride.isNullOrBlank()) "$titleOverride${strings.budgetDialogTitleSuffix}"
          else "${BengaliFormatters.formatBengaliMonthYear(yearMonth, lang)}${strings.budgetDialogTitleSuffix}",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      val keyboardTracker = rememberKeyboardTracker()
      val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
      }

      BackHandler {
        val now = System.currentTimeMillis()
        when {
          keyboardTracker.isVisible -> dismissKeyboard()
          now - keyboardTracker.lastClosedAtMs < 400L -> Unit
          hasUnsavedChanges -> showDiscardDialog = true
          else -> onDismiss()
        }
      }

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .pointerInput(Unit) { detectTapGestures(onTap = { dismissKeyboard() }) },
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = limitText,
          onValueChange = {
            limitText = BengaliFormatters.sanitizeNumericInput(it)
            showError = false
          },
          label = { Text(strings.budgetLimitLabel) },
          prefix = { Text("৳ ") },
          placeholder = { Text(strings.budgetLimitPlaceholder) },
          isError = showError,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("budget_limit_input"),
        )
        if (keyboardTracker.isVisible) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            FilledTonalButton(onClick = dismissKeyboard) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.doneKeyboardButton)
            }
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(10000, 15000, 20000, 30000, 50000).forEach { preset ->
            FilterChip(
              selected = limitText == preset.toString(),
              onClick = {
                limitText = preset.toString()
                showError = false
              },
              label = {
                Text(BengaliFormatters.formatTaka(preset.toDouble(), language = lang))
              },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          val parsed = BengaliFormatters.parseAmountInput(limitText)
          if (parsed == null || parsed <= 0.0) {
            showError = true
          } else {
            onSave(parsed)
          }
        },
        modifier = Modifier.testTag("save_budget_button"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          onDismiss()
        }
      ) {
        Text(strings.cancelAction)
      }
    },
  )

  if (showDiscardDialog) {
    DiscardChangesDialog(
      onDismissKeepEditing = { showDiscardDialog = false },
      onConfirmDiscard = {
        showDiscardDialog = false
        onDismiss()
      },
    )
  }
}

@Composable
fun DeleteConfirmDialog(
  title: String,
  message: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text(strings.confirmDeleteButton)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } },
  )
}
