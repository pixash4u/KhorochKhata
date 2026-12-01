package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.DraftDateMode
import com.example.data.ExpenseCategory
import com.example.data.ExpenseDraft
import com.example.data.ExpenseEntity
import com.example.data.ShoppingItemEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseSuggestion
import com.example.util.BengaliFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
  recentExpenseSuggestions: List<ExpenseSuggestion>,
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
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val todayIso = remember { BengaliFormatters.currentDateIso() }
  val yesterdayIso = remember { BengaliFormatters.yesterdayDateIso() }

  val initialRestoredDraft = remember(editingExpense?.id) { restoredDraft }

  val initialAmountText =
    remember(editingExpense?.id) {
      when {
        initialRestoredDraft != null -> initialRestoredDraft.amountText
        editingExpense != null ->
          if (editingExpense.amount % 1.0 == 0.0) editingExpense.amount.toLong().toString()
          else editingExpense.amount.toString()
        else -> ""
      }
    }
  val initialCategoryKey: String? =
    remember(editingExpense?.id) {
      when {
        initialRestoredDraft != null -> initialRestoredDraft.categoryKey
        editingExpense != null -> editingExpense.category
        else -> null
      }
    }
  val initialItemName =
    remember(editingExpense?.id) {
      initialRestoredDraft?.itemName ?: editingExpense?.itemName ?: ""
    }
  val initialPlace =
    remember(editingExpense?.id) {
      initialRestoredDraft?.place ?: editingExpense?.place ?: ""
    }
  val initialNote =
    remember(editingExpense?.id) {
      initialRestoredDraft?.note ?: editingExpense?.note ?: ""
    }
  val initialDateMode =
    remember(editingExpense?.id) {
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
    }
  val initialDateIso =
    remember(editingExpense?.id) {
      when {
        initialRestoredDraft != null -> initialRestoredDraft.resolvedDateIso(todayIso)
        editingExpense != null -> editingExpense.dateIso
        else -> todayIso
      }
    }
  val initialIsNeeded =
    remember(editingExpense?.id) {
      initialRestoredDraft?.isNeeded ?: editingExpense?.isNeeded ?: true
    }

  var amountText by rememberSaveable(editingExpense?.id) { mutableStateOf(initialAmountText) }
  var selectedCategoryKey by rememberSaveable(editingExpense?.id) { mutableStateOf(initialCategoryKey) }
  var itemNameText by rememberSaveable(editingExpense?.id) { mutableStateOf(initialItemName) }
  var placeText by rememberSaveable(editingExpense?.id) { mutableStateOf(initialPlace) }
  var noteText by rememberSaveable(editingExpense?.id) { mutableStateOf(initialNote) }
  var dateSelectionMode by rememberSaveable(editingExpense?.id) { mutableStateOf(initialDateMode) }
  var dateIso by rememberSaveable(editingExpense?.id) { mutableStateOf(initialDateIso) }
  var isNeeded by rememberSaveable(editingExpense?.id) { mutableStateOf(initialIsNeeded) }

  var didSaveSuccess by remember(editingExpense?.id) { mutableStateOf(false) }
  var hasClearedWithoutEdits by remember(editingExpense?.id) { mutableStateOf(false) }

  var showAmountError by remember(editingExpense?.id) { mutableStateOf(false) }
  var showCategoryError by remember(editingExpense?.id) { mutableStateOf(false) }
  var showItemNameError by remember(editingExpense?.id) { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  var showDraftRestoredBanner by
    remember(editingExpense?.id) { mutableStateOf(initialRestoredDraft != null) }

  LaunchedEffect(editingExpense?.id) {
    if (initialRestoredDraft != null) {
      showDraftRestoredBanner = true
      delay(2000L)
      showDraftRestoredBanner = false
    }
  }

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
      updatedAt = System.currentTimeMillis(),
    )

  fun persistDraftNow(explicitDraft: ExpenseDraft? = null) {
    if (didSaveSuccess) return
    val draft = explicitDraft ?: buildDraftSnapshot()
    if (editingExpense == null) {
      if (draft.hasAnyUserData()) {
        onDraftChange(draft)
      } else {
        onClearDraft()
      }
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
    dateSelectionMode = DraftDateMode.TODAY
    dateIso = todayIso
    showAmountError = false
    showCategoryError = false
    showItemNameError = false
    showDraftRestoredBanner = false
    onClearDraft()
  }

  val latestPersistDraft by rememberUpdatedState { persistDraftNow() }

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

  val selectedCategoryItem: CategoryItem? =
    remember(selectedCategoryKey, categories) {
      selectedCategoryKey?.let { key ->
        categories.firstOrNull { it.key == key } ?: CategoryCatalog.resolve(key)
      }
    }

  val filteredCategorySuggestions =
    remember(selectedCategoryKey, itemNameText, recentExpenseSuggestions) {
      val catKey = selectedCategoryKey ?: return@remember emptyList()
      val query = itemNameText.trim()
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
    remember(selectedCategoryKey, recentExpenseSuggestions) {
      val catKey = selectedCategoryKey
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

  val closeWithAutoSave: () -> Unit = {
    focusManager.clearFocus()
    keyboardController?.hide()
    persistDraftNow()
    onDismiss()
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

    // Layered Android Back behavior: 1) hide IME -> 2) 400ms debounce guard -> 3) auto-save & close
    BackHandler {
      val now = System.currentTimeMillis()
      when {
        keyboardTracker.isVisible -> {
          dismissKeyboard()
        }
        now - keyboardTracker.lastClosedAtMs < 400L -> {
          // Back press triggered right as keyboard closed; keep the sheet open.
        }
        else -> {
          closeWithAutoSave()
        }
      }
    }

    val coroutineScope = rememberCoroutineScope()
    val amountBringIntoView = remember { BringIntoViewRequester() }
    val itemNameBringIntoView = remember { BringIntoViewRequester() }
    val placeBringIntoView = remember { BringIntoViewRequester() }
    val noteBringIntoView = remember { BringIntoViewRequester() }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .pointerInput(Unit) { detectTapGestures(onTap = { dismissKeyboard() }) },
    ) {
      // Fixed header so title + close button never push off-screen when keyboard opens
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
            text = if (editingExpense == null) strings.newExpenseTitle else strings.editExpenseTitle,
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

        AnimatedVisibility(
          visible = showDraftRestoredBanner,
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
        // 1. Amount + Quick Chips
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            val clean = BengaliFormatters.sanitizeNumericInput(it)
            amountText = clean
            hasClearedWithoutEdits = false
            showAmountError = false
            persistDraftNow(buildDraftSnapshot().copy(amountText = clean))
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
          isError = showAmountError,
          supportingText =
            if (showAmountError) {
              { Text(strings.amountError) }
            } else null,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
          keyboardActions =
            KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
          singleLine = true,
          textStyle =
            MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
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
              selected = amountText == preset.toString(),
              onClick = {
                val presetStr = preset.toString()
                amountText = presetStr
                hasClearedWithoutEdits = false
                showAmountError = false
                persistDraftNow(buildDraftSnapshot().copy(amountText = presetStr))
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

        // 2. Category Chips (none preselected on Add)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color =
            if (showCategoryError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            else androidx.compose.ui.graphics.Color.Transparent,
          border =
            if (showCategoryError) BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
            else null,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier =
              if (showCategoryError) Modifier.padding(10.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${strings.categoryLabel} *",
              style = MaterialTheme.typography.titleSmall,
              color =
                if (showCategoryError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              categories.forEach { cat ->
                val isSelected = selectedCategoryKey == cat.key
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    selectedCategoryKey = cat.key
                    hasClearedWithoutEdits = false
                    showCategoryError = false
                    persistDraftNow(buildDraftSnapshot().copy(categoryKey = cat.key))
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
                    Text(
                      text = cat.label(lang),
                      style = MaterialTheme.typography.labelLarge,
                    )
                  },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = cat.accentColor.copy(alpha = 0.18f),
                      selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                  modifier = Modifier.testTag("category_chip_${cat.key}"),
                )
              }
            }
            if (showCategoryError) {
              Text(
                text = strings.categoryError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("category_error_text"),
              )
            }
          }
        }

        // 3. Expense Name (disabled until category selected)
        val activeCategory = selectedCategoryItem
        OutlinedTextField(
          value = itemNameText,
          onValueChange = {
            itemNameText = it
            hasClearedWithoutEdits = false
            showItemNameError = false
            persistDraftNow(buildDraftSnapshot().copy(itemName = it))
          },
          enabled = activeCategory != null,
          label = { Text("${strings.expenseItemNameLabel} *") },
          placeholder = {
            Text(
              text = activeCategory?.namePlaceholder(lang) ?: strings.selectCategoryFirstHint
            )
          },
          isError = showItemNameError,
          supportingText =
            when {
              showItemNameError -> {
                { Text(strings.expenseItemNameError) }
              }
              activeCategory == null -> {
                { Text(strings.selectCategoryFirstHint) }
              }
              else -> null
            },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          keyboardActions =
            KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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
                  selected = itemNameText.equals(suggestion.name, ignoreCase = true),
                  onClick = {
                    itemNameText = suggestion.name
                    placeText = suggestion.place
                    isNeeded = suggestion.isNeeded
                    hasClearedWithoutEdits = false
                    showItemNameError = false
                    persistDraftNow(
                      buildDraftSnapshot().copy(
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

        // 4. Second field (dynamic label based on category: place / route / company)
        OutlinedTextField(
          value = placeText,
          onValueChange = {
            placeText = it
            hasClearedWithoutEdits = false
            persistDraftNow(buildDraftSnapshot().copy(place = it))
          },
          label = { Text(activeCategory?.placeLabel(lang) ?: strings.placeLabel) },
          placeholder = {
            Text(activeCategory?.placePlaceholder(lang) ?: strings.placePlaceholder)
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          keyboardActions =
            KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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
                selected = placeText == recent,
                onClick = {
                  placeText = recent
                  hasClearedWithoutEdits = false
                  persistDraftNow(buildDraftSnapshot().copy(place = recent))
                },
                label = { Text(text = recent, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
        }

        // 5. Expense Type (Needed / Not Needed)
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
            selected = isNeeded,
            icon = Icons.Rounded.CheckCircle,
            activeContainer = semantic.neededContainer,
            activeContent = semantic.neededContent,
            onClick = {
              isNeeded = true
              hasClearedWithoutEdits = false
              persistDraftNow(buildDraftSnapshot().copy(isNeeded = true))
            },
            modifier = Modifier.weight(1f).testTag("toggle_needed"),
          )
          NecessityBigButton(
            label = strings.unneededLabel,
            selected = !isNeeded,
            icon = Icons.Rounded.HighlightOff,
            activeContainer = semantic.unneededContainer,
            activeContent = semantic.unneededContent,
            onClick = {
              isNeeded = false
              hasClearedWithoutEdits = false
              persistDraftNow(buildDraftSnapshot().copy(isNeeded = false))
            },
            modifier = Modifier.weight(1f).testTag("toggle_unneeded"),
          )
        }

        // 6. Note (Optional)
        OutlinedTextField(
          value = noteText,
          onValueChange = {
            noteText = it
            hasClearedWithoutEdits = false
            persistDraftNow(buildDraftSnapshot().copy(note = it))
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

        // 7. Date (Today / Yesterday / Pick Date)
        Text(
          text = "${strings.datePrefix} ${BengaliFormatters.formatBengaliDate(dateIso, lang)}",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = dateSelectionMode == DraftDateMode.TODAY || dateIso == todayIso,
            onClick = {
              dateSelectionMode = DraftDateMode.TODAY
              dateIso = todayIso
              hasClearedWithoutEdits = false
              persistDraftNow(
                buildDraftSnapshot().copy(dateMode = DraftDateMode.TODAY, dateIso = todayIso)
              )
            },
            label = { Text(strings.todayChip) },
            modifier = Modifier.testTag("date_chip_today"),
          )
          FilterChip(
            selected = dateSelectionMode == DraftDateMode.YESTERDAY && dateIso == yesterdayIso,
            onClick = {
              dateSelectionMode = DraftDateMode.YESTERDAY
              dateIso = yesterdayIso
              hasClearedWithoutEdits = false
              persistDraftNow(
                buildDraftSnapshot().copy(dateMode = DraftDateMode.YESTERDAY, dateIso = yesterdayIso)
              )
            },
            label = { Text(strings.yesterdayChip) },
            modifier = Modifier.testTag("date_chip_yesterday"),
          )
          OutlinedButton(
            onClick = {
              dismissKeyboard()
              showDatePicker = true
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
      }

      // Fixed bottom footer: "সম্পন্ন" button above keyboard (when open) + always-visible Save & Clear buttons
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
                val parsed = BengaliFormatters.parseAmountInput(amountText)
                val invalidAmount = parsed == null || parsed <= 0.0
                val catKey = selectedCategoryKey
                val invalidCategory = catKey == null
                val invalidItem = itemNameText.isBlank()
                if (invalidAmount) showAmountError = true
                if (invalidCategory) showCategoryError = true
                if (invalidItem) showItemNameError = true
                if (!invalidAmount && !invalidCategory && !invalidItem && parsed != null && catKey != null) {
                  val finalItemName = itemNameText
                  val finalPlace = placeText
                  val finalNote = noteText
                  val finalDateIso = dateIso
                  val finalIsNeeded = isNeeded
                  didSaveSuccess = true
                  clearFormAndDraft()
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
                } else {
                  persistDraftNow()
                }
              },
              modifier =
                Modifier.weight(1.35f).height(52.dp).testTag("save_expense_button"),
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
                val fieldCount = buildDraftSnapshot().populatedFieldCount()
                if (fieldCount > 1) {
                  showClearConfirmDialog = true
                } else {
                  clearFormAndDraft()
                }
              },
              modifier = Modifier.weight(1f).height(52.dp).testTag("clear_expense_button"),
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

  if (showDatePicker) {
    val datePickerState =
      rememberDatePickerState(initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(dateIso))
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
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
              dateIso = picked
              dateSelectionMode = mode
              hasClearedWithoutEdits = false
              persistDraftNow(buildDraftSnapshot().copy(dateMode = mode, dateIso = picked))
            }
            showDatePicker = false
          }
        ) {
          Text(strings.okAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelAction) }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      title = { Text(strings.clearDraftConfirmTitle, style = MaterialTheme.typography.titleLarge) },
      text = { Text(strings.clearDraftConfirmMessage, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirmDialog = false
            clearFormAndDraft()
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
        TextButton(onClick = { showClearConfirmDialog = false }) {
          Text(strings.cancelAction)
        }
      },
    )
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
          "${BengaliFormatters.formatBengaliMonthYear(yearMonth, lang)}${strings.budgetDialogTitleSuffix}",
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
        Text(
          text = strings.budgetDialogDesc,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
