package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.CategoryColorPalette
import com.example.data.CategoryIconCatalog
import com.example.data.CategoryItem
import com.example.data.ExpenseCategory
import com.example.data.IncomeCategory
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
  categories: List<CategoryItem>,
  categoryExpenseCounts: Map<Long, Int>,
  onDismiss: () -> Unit,
  onSaveCategory: (
    editingId: Long?,
    editingKey: String?,
    nameBn: String,
    nameEn: String,
    iconKey: String,
    colorHex: Long,
    placeLabel: String,
    namePlaceholder: String,
  ) -> Unit,
  onToggleHidden: (categoryId: Long, hidden: Boolean) -> Unit,
  onReorderCategories: (orderedIds: List<Long>) -> Unit,
  onDeleteCategoryAndReassign: (categoryId: Long, targetCategoryId: Long) -> Unit,
  onResetDefaultCategory: (categoryId: Long) -> Unit,
  incomeCategories: List<CategoryItem> = emptyList(),
  categoryIncomeCounts: Map<Long, Int> = emptyMap(),
  onSaveCategoryWithType: ((
    editingId: Long?,
    editingKey: String?,
    nameBn: String,
    nameEn: String,
    iconKey: String,
    colorHex: Long,
    placeLabel: String,
    namePlaceholder: String,
    isIncome: Boolean,
  ) -> Unit)? = null,
  onUpdateCategoryBudget: (categoryId: Long, monthlyBudget: Double?) -> Unit = { _, _ -> },
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var showIncomeCategoriesTab by remember { mutableStateOf(false) }
  var showEditorDialog by remember { mutableStateOf(false) }
  var editingCategoryItem by remember { mutableStateOf<CategoryItem?>(null) }
  var pendingDeleteCategory by remember { mutableStateOf<CategoryItem?>(null) }
  var budgetEditingCategory by remember { mutableStateOf<CategoryItem?>(null) }

  val activeSourceCategories =
    if (showIncomeCategoriesTab) incomeCategories else categories
  val activeCategoryCounts =
    if (showIncomeCategoriesTab) categoryIncomeCounts else categoryExpenseCounts

  var orderedCategories by remember(activeSourceCategories) { mutableStateOf(activeSourceCategories) }
  var draggingId by remember { mutableStateOf<Long?>(null) }
  var dragDeltaY by remember { mutableFloatStateOf(0f) }
  var rowHeightPx by remember { mutableIntStateOf(160) }

  LaunchedEffect(activeSourceCategories, draggingId) {
    if (draggingId == null) {
      orderedCategories = activeSourceCategories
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
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.manageCategoriesShortTitle,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      if (incomeCategories.isNotEmpty() || onSaveCategoryWithType != null) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(false to strings.expenseCategoriesTab, true to strings.incomeCategoriesTab)
              .forEach { (isIncTab, label) ->
                val selected = showIncomeCategoriesTab == isIncTab
                Surface(
                  onClick = {
                    showIncomeCategoriesTab = isIncTab
                    draggingId = null
                  },
                  shape = RoundedCornerShape(50),
                  color =
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                  modifier =
                    Modifier.weight(1f)
                      .height(36.dp)
                      .testTag(if (isIncTab) "cat_mgr_tab_income" else "cat_mgr_tab_expense"),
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

      Button(
        onClick = {
          editingCategoryItem = null
          showEditorDialog = true
        },
        modifier =
          Modifier.fillMaxWidth().height(48.dp).testTag("add_custom_category_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addCategoryButton, fontWeight = FontWeight.SemiBold)
      }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 500.dp),
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(vertical = 4.dp),
        ) {
          itemsIndexed(orderedCategories, key = { _, item -> item.id }) { index, cat ->
            val isDragged = draggingId == cat.id
            val count = activeCategoryCounts[cat.id] ?: 0
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .onSizeChanged { size ->
                    if (size.height > 0) rowHeightPx = size.height
                  }
                  .zIndex(if (isDragged) 2f else 0f)
                  .graphicsLayer {
                    if (isDragged) {
                      translationY = dragDeltaY
                      scaleX = 1.02f
                      scaleY = 1.02f
                    }
                  }
                  .background(
                    if (isDragged) MaterialTheme.colorScheme.surfaceContainer
                    else Color.Transparent
                  )
            ) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .then(
                      if (!cat.isIncome) {
                        Modifier.clickable { budgetEditingCategory = cat }
                      } else {
                        Modifier
                      }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .alpha(if (cat.isHidden) 0.55f else 1f)
                    .testTag("category_manager_row_${cat.key}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(cat.accentColor.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = cat.icon,
                    contentDescription = cat.label(lang),
                    tint = cat.accentColor,
                    modifier = Modifier.size(21.dp),
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cat.label(lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (cat.isCustom) {
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Text(
                          text = strings.customCategoryBadge,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                      }
                    }
                    if (cat.isHidden) {
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Text(
                          text = strings.hiddenCategoryBadge,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                      }
                    }
                    if (!cat.isIncome) {
                      val catBudget = cat.monthlyBudget
                      if (catBudget != null && catBudget > 0.0) {
                        Surface(
                          color = MaterialTheme.colorScheme.secondaryContainer,
                          shape = RoundedCornerShape(6.dp),
                          modifier = Modifier.testTag("category_budget_badge_${cat.key}"),
                        ) {
                          Text(
                            text = BengaliFormatters.formatTaka(catBudget, language = lang),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                          )
                        }
                      } else {
                        Text(
                          text = strings.setBudgetShort,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                    if (count > 0) {
                      Text(
                        text = "${BengaliFormatters.formatInt(count, lang)} ${strings.pieEntriesCountLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }

                IconButton(
                  onClick = { onToggleHidden(cat.id, !cat.isHidden) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .size(40.dp)
                      .testTag("toggle_hide_category_${cat.key}"),
                ) {
                  Icon(
                    imageVector =
                      if (cat.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription =
                      if (cat.isHidden) strings.showCategoryCd else strings.hideCategoryCd,
                    tint =
                      if (cat.isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                      else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }

                IconButton(
                  onClick = {
                    editingCategoryItem = cat
                    showEditorDialog = true
                  },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .size(40.dp)
                      .testTag("edit_category_${cat.key}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = strings.editAction,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                  )
                }

                if (cat.isCustom) {
                  IconButton(
                    onClick = { pendingDeleteCategory = cat },
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("delete_category_${cat.key}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = strings.deleteAction,
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(19.dp),
                    )
                  }
                } else if (cat.isCustomizedBuiltIn) {
                  IconButton(
                    onClick = { onResetDefaultCategory(cat.id) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("reset_category_${cat.key}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.RestartAlt,
                      contentDescription = strings.resetToDefaultButton,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(19.dp),
                    )
                  }
                }

                Box(
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .size(36.dp)
                      .pointerInput(cat.id) {
                        detectDragGestures(
                          onDragStart = {
                            draggingId = cat.id
                            dragDeltaY = 0f
                          },
                          onDrag = { change, dragAmount ->
                            change.consume()
                            dragDeltaY += dragAmount.y
                            val threshold = (rowHeightPx * 0.65f).coerceAtLeast(48f)
                            val curIndex = orderedCategories.indexOfFirst { it.id == cat.id }
                            if (curIndex >= 0) {
                              if (dragDeltaY > threshold && curIndex < orderedCategories.lastIndex) {
                                val mutable = orderedCategories.toMutableList()
                                val item = mutable.removeAt(curIndex)
                                mutable.add(curIndex + 1, item)
                                orderedCategories = mutable
                                dragDeltaY -= rowHeightPx
                              } else if (dragDeltaY < -threshold && curIndex > 0) {
                                val mutable = orderedCategories.toMutableList()
                                val item = mutable.removeAt(curIndex)
                                mutable.add(curIndex - 1, item)
                                orderedCategories = mutable
                                dragDeltaY += rowHeightPx
                              }
                            }
                          },
                          onDragEnd = {
                            val ids = orderedCategories.map { it.id }
                            draggingId = null
                            dragDeltaY = 0f
                            onReorderCategories(ids)
                          },
                          onDragCancel = {
                            draggingId = null
                            dragDeltaY = 0f
                            orderedCategories = activeSourceCategories
                          },
                        )
                      }
                      .testTag("drag_category_${cat.key}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = strings.dragReorderCd,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              if (index < orderedCategories.lastIndex) {
                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant,
                  thickness = 0.8.dp,
                  modifier = Modifier.padding(horizontal = 14.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showEditorDialog) {
    CategoryEditorDialog(
      editingCategory = editingCategoryItem,
      onDismiss = {
        showEditorDialog = false
        editingCategoryItem = null
      },
      onSave = { name, placeLabel, exampleHint, iconKey, colorHex ->
        val currentEdit = editingCategoryItem
        val nameBn =
          if (lang == AppLanguage.ENGLISH && currentEdit != null && currentEdit.bengaliName.isNotBlank()) {
            currentEdit.bengaliName
          } else {
            name
          }
        val nameEn =
          if (lang == AppLanguage.BENGALI && currentEdit != null && currentEdit.isDefault && currentEdit.englishName.isNotBlank()) {
            currentEdit.englishName
          } else {
            name
          }
        if (onSaveCategoryWithType != null) {
          onSaveCategoryWithType.invoke(
            currentEdit?.id,
            currentEdit?.key,
            nameBn,
            nameEn,
            iconKey,
            colorHex,
            placeLabel,
            exampleHint,
            currentEdit?.isIncome ?: showIncomeCategoriesTab,
          )
        } else {
          onSaveCategory(
            currentEdit?.id,
            currentEdit?.key,
            nameBn,
            nameEn,
            iconKey,
            colorHex,
            placeLabel,
            exampleHint,
          )
        }
        showEditorDialog = false
        editingCategoryItem = null
      },
    )
  }

  budgetEditingCategory?.let { cat ->
    CategoryBudgetDialog(
      category = cat,
      onDismiss = { budgetEditingCategory = null },
      onSave = { budgetVal ->
        onUpdateCategoryBudget(cat.id, budgetVal)
        budgetEditingCategory = null
      },
    )
  }

  pendingDeleteCategory?.let { catToDelete ->
    val expenseCount = activeCategoryCounts[catToDelete.id] ?: 0
    val candidates =
      orderedCategories.filter { it.id != catToDelete.id }
    val defaultTargetId =
      candidates.firstOrNull {
        it.key == ExpenseCategory.OTHER.name || it.key == IncomeCategory.OTHER_INCOME.legacyKey
      }?.id
        ?: candidates.firstOrNull()?.id
        ?: 0L
    var selectedTargetId by remember(catToDelete.id) { mutableLongStateOf(defaultTargetId) }

    AlertDialog(
      onDismissRequest = { pendingDeleteCategory = null },
      title = {
        Text(text = strings.deleteCategoryTitle, style = MaterialTheme.typography.titleLarge)
      },
      text = {
        if (expenseCount > 0 && candidates.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text =
                "\"${catToDelete.label(lang)}\" (${BengaliFormatters.formatInt(expenseCount, lang)}) — ${strings.deleteCategoryHasExpensesMsg}",
              style = MaterialTheme.typography.bodyMedium,
            )
            Text(
              text = strings.moveExpensesToLabel,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
              items(candidates, key = { it.id }) { target ->
                val isSelected = selectedTargetId == target.id
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { selectedTargetId = target.id }
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("reassign_target_${target.key}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  RadioButton(
                    selected = isSelected,
                    onClick = { selectedTargetId = target.id },
                  )
                  Icon(
                    imageVector = target.icon,
                    contentDescription = null,
                    tint = target.accentColor,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = target.label(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        } else {
          Text(
            text = "\"${catToDelete.label(lang)}\" — ${strings.deleteCategoryConfirmMsg}",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteCategoryAndReassign(catToDelete.id, selectedTargetId)
            pendingDeleteCategory = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_delete_category_button"),
        ) {
          Text(
            if (expenseCount > 0) strings.moveAndDeleteButton
            else strings.confirmDeleteButton
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteCategory = null }) {
          Text(strings.cancelAction)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
  editingCategory: CategoryItem? = null,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    placeLabel: String,
    exampleHint: String,
    iconKey: String,
    colorHex: Long,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  var nameText by
    remember(editingCategory) { mutableStateOf(editingCategory?.label(lang).orEmpty()) }
  var placeLabelText by
    remember(editingCategory) {
      mutableStateOf(
        if (editingCategory != null && editingCategory.isCustom) {
          editingCategory.placeLabel(lang).takeIf {
            it != "জায়গা" && it != "Place"
          }.orEmpty()
        } else {
          ""
        }
      )
    }
  var exampleHintText by
    remember(editingCategory) {
      mutableStateOf(
        if (editingCategory != null && editingCategory.isCustom) {
          editingCategory.namePlaceholder(lang).takeIf {
            it != "যেমন: খরচের নাম" && it != "e.g. Expense name"
          }.orEmpty()
        } else {
          ""
        }
      )
    }
  var selectedIconKey by
    remember(editingCategory) {
      mutableStateOf(editingCategory?.iconKey ?: CategoryIconCatalog.entries.first().key)
    }
  var selectedColorHex by
    remember(editingCategory) {
      mutableLongStateOf(editingCategory?.colorHex ?: CategoryColorPalette.first())
    }
  var iconQuery by remember { mutableStateOf("") }
  var showNameError by remember { mutableStateOf(false) }

  val filteredIcons = remember(iconQuery) { CategoryIconCatalog.search(iconQuery) }
  val groupedIcons =
    remember(filteredIcons, lang) {
      filteredIcons.groupBy { CategoryIconCatalog.topicLabel(it, lang == AppLanguage.ENGLISH) }
    }
  val selectedColor = Color(selectedColorHex)
  val selectedIcon = remember(selectedIconKey) { CategoryIconCatalog.resolveIcon(selectedIconKey) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth(0.92f)
          .widthIn(max = 520.dp)
          .heightIn(max = 720.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text(
          text =
            if (editingCategory == null) strings.newCategoryTitle else strings.editCategoryTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Live preview header
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = selectedColor.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(selectedColor.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = selectedIcon,
                contentDescription = null,
                tint = selectedColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = nameText.ifBlank { strings.categoryNameInputPlaceholder },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color =
                if (nameText.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = nameText,
            onValueChange = {
              nameText = it
              showNameError = false
            },
            label = { Text(strings.categoryNameInputLabel) },
            placeholder = { Text(strings.categoryNameInputPlaceholder) },
            isError = showNameError,
            supportingText =
              if (showNameError) {
                { Text(strings.categoryNameError) }
              } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions =
              KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
          )

          Text(
            text = strings.categoryColorLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CategoryColorPalette.forEach { hex ->
              val selected = selectedColorHex == hex
              val color = Color(hex)
              val checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(CircleShape)
                    .clickable { selectedColorHex = hex }
                    .testTag("category_color_$hex"),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier =
                    Modifier.size(32.dp)
                      .clip(CircleShape)
                      .background(color)
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color =
                          if (selected) MaterialTheme.colorScheme.onSurface
                          else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = checkTint,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }

          Text(
            text = strings.categoryIconLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )

          OutlinedTextField(
            value = iconQuery,
            onValueChange = { iconQuery = it },
            placeholder = { Text(strings.searchIconsPlaceholder) },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (iconQuery.isNotBlank()) {
                IconButton(onClick = { iconQuery = "" }) {
                  Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.clearSearchCd)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("category_icon_search_input"),
          )

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().height(210.dp),
          ) {
            if (groupedIcons.isEmpty()) {
              Box(modifier = Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = strings.noIconsFound,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                groupedIcons.forEach { (topicTitle, icons) ->
                  item(key = "topic_$topicTitle") {
                    Text(
                      text = topicTitle,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                  }
                  val chunks = icons.chunked(5)
                  itemsIndexed(
                    chunks,
                    key = { idx, _ -> "chunk_${topicTitle}_$idx" },
                  ) { _, rowItems ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      rowItems.forEach { choice ->
                        val selected = selectedIconKey == choice.key
                        Box(
                          modifier =
                            Modifier.size(48.dp)
                              .clip(RoundedCornerShape(12.dp))
                              .background(
                                if (selected) selectedColor.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surface
                              )
                              .border(
                                width = if (selected) 2.dp else 1.dp,
                                color =
                                  if (selected) selectedColor
                                  else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp),
                              )
                              .clickable { selectedIconKey = choice.key }
                              .testTag("category_icon_${choice.key}"),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = choice.icon,
                            contentDescription = choice.key,
                            tint =
                              if (selected) selectedColor
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          OutlinedTextField(
            value = placeLabelText,
            onValueChange = { placeLabelText = it },
            label = { Text(strings.categoryPlaceLabelInput) },
            placeholder = { Text(strings.categoryPlaceLabelPlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions =
              KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth().testTag("category_place_label_input"),
          )

          OutlinedTextField(
            value = exampleHintText,
            onValueChange = { exampleHintText = it },
            label = { Text(strings.categoryExampleInputLabel) },
            placeholder = { Text(strings.categoryExamplePlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  focusManager.clearFocus()
                  keyboardController?.hide()
                }
              ),
            modifier = Modifier.fillMaxWidth().testTag("category_example_input"),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(onClick = onDismiss) {
            Text(strings.cancelAction)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              focusManager.clearFocus()
              keyboardController?.hide()
              if (nameText.isBlank()) {
                showNameError = true
              } else {
                onSave(
                  nameText.trim(),
                  placeLabelText.trim(),
                  exampleHintText.trim(),
                  selectedIconKey,
                  selectedColorHex,
                )
              }
            },
            modifier = Modifier.testTag("save_category_button"),
          ) {
            Text(strings.saveAction)
          }
        }
      }
    }
  }
}

@Composable
fun CategoryBudgetDialog(
  category: CategoryItem,
  onDismiss: () -> Unit,
  onSave: (Double?) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val initialText =
    remember(category.id, category.monthlyBudget) {
      category.monthlyBudget?.takeIf { it > 0.0 }?.let { amt ->
        if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
      }.orEmpty()
    }
  var budgetText by remember(category.id, category.monthlyBudget) { mutableStateOf(initialText) }
  var showError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(category.accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = category.accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = category.label(lang),
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = budgetText,
          onValueChange = {
            budgetText = BengaliFormatters.sanitizeNumericInput(it)
            showError = false
          },
          label = { Text(strings.categoryBudgetLabel) },
          placeholder = { Text(strings.categoryBudgetPlaceholder) },
          prefix = { Text("৳ ") },
          isError = showError,
          supportingText = if (showError) { { Text(strings.amountError) } } else null,
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("category_budget_input"),
        )
        if (category.monthlyBudget != null && category.monthlyBudget > 0.0) {
          TextButton(
            onClick = { onSave(null) },
            modifier = Modifier.testTag("clear_category_budget_button"),
          ) {
            Text(
              text = strings.categoryBudgetClearButton,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (budgetText.isBlank()) {
            onSave(null)
          } else {
            val parsed = BengaliFormatters.parseAmountInput(budgetText)
            if (parsed == null || parsed <= 0.0) {
              showError = true
            } else {
              onSave(parsed)
            }
          }
        },
        modifier = Modifier.testTag("save_category_budget_button"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancelAction)
      }
    },
  )
}
