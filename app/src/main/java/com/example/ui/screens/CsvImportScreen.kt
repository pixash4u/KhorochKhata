package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.IncomeCategory
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.CsvColumnField
import com.example.util.CsvDateFormatOption
import com.example.util.CsvDelimiterOption
import com.example.util.CsvImportOptions
import com.example.util.CsvImportPlan
import com.example.util.CsvImporter
import com.example.util.CsvPreviewRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CsvImportScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onLoadDuplicateKeys: suspend () -> Set<String>,
  onExecuteImport: (CsvImportPlan, AppLanguage) -> Unit,
  onUndoLastImport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val scope = rememberCoroutineScope()

  var rawBytes by remember { mutableStateOf<ByteArray?>(null) }
  var selectedFileName by remember { mutableStateOf<String?>(null) }
  var options by remember {
    mutableStateOf(
      CsvImportOptions(
        defaultExpenseCategoryKey = ExpenseCategory.OTHER.name,
        defaultExpenseCategoryId =
          uiState.categories.firstOrNull { it.key == ExpenseCategory.OTHER.name }?.id ?: 0L,
        defaultIncomeCategoryKey = IncomeCategory.OTHER_INCOME.legacyKey,
        defaultIncomeCategoryId =
          uiState.incomeCategories.firstOrNull { it.key == IncomeCategory.OTHER_INCOME.legacyKey }?.id
            ?: 0L,
      )
    )
  }
  var mappings by remember { mutableStateOf<List<CsvColumnField>>(emptyList()) }
  var existingDuplicateKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showFallbackCatMenu by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.totalStoredExpensesCount, uiState.totalStoredIncomesCount) {
    existingDuplicateKeys = withContext(Dispatchers.IO) { onLoadDuplicateKeys() }
  }

  val parsedDoc =
    remember(rawBytes, options.delimiter, options.hasHeaderRow) {
      rawBytes?.let { bytes ->
        CsvImporter.parseRawCsv(
          rawBytes = bytes,
          delimiterOption = options.delimiter,
          hasHeaderRow = options.hasHeaderRow,
        )
      }
    }

  LaunchedEffect(parsedDoc) {
    if (parsedDoc != null) {
      mappings = CsvImporter.detectHeaderMappings(parsedDoc.headers, options.hasHeaderRow)
    } else {
      mappings = emptyList()
    }
  }

  val importPlan =
    remember(
      parsedDoc,
      mappings,
      options,
      uiState.categories,
      uiState.incomeCategories,
      existingDuplicateKeys,
      lang,
    ) {
      if (parsedDoc == null || mappings.isEmpty()) {
        null
      } else {
        CsvImporter.buildImportPlan(
          doc = parsedDoc,
          mappings = mappings,
          options = options,
          expenseCategories = uiState.categories,
          incomeCategories = uiState.incomeCategories,
          existingDuplicateKeys = existingDuplicateKeys,
          language = lang,
        )
      }
    }

  val openCsvLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val bytes =
            withContext(Dispatchers.IO) {
              runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
              }.getOrNull()
            }
          if (bytes != null) {
            existingDuplicateKeys = withContext(Dispatchers.IO) { onLoadDuplicateKeys() }
            rawBytes = bytes
            selectedFileName =
              uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "import.csv" } ?: "import.csv"
          }
        }
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.csvImportTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("csv_import_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = strings.backCd,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (!uiState.lastCsvImportBatchId.isNullOrBlank()) {
          item(key = "last_import_banner") {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
              modifier = Modifier.fillMaxWidth().testTag("csv_undo_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = uiState.lastCsvImportSummary.orEmpty().ifBlank { strings.csvImportTitle },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                  onClick = onUndoLastImport,
                  enabled = !uiState.isCsvImporting,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.height(40.dp).testTag("csv_undo_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.csvUndoLastImportButton, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }

        item(key = "pick_file_card") {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  onSuppressNextAutoLock()
                  openCsvLauncher.launch(
                    arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                  )
                },
                enabled = !uiState.isCsvImporting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("csv_pick_file_button"),
              ) {
                Icon(imageVector = Icons.Rounded.FileOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.csvPickFileButton, fontWeight = FontWeight.Bold)
              }

              if (!selectedFileName.isNullOrBlank() && parsedDoc != null) {
                Text(
                  text =
                    "$selectedFileName · ${BengaliFormatters.formatInt(parsedDoc.dataRows.size, lang)} " +
                      (if (lang == AppLanguage.ENGLISH) "rows" else "টি সারি"),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        if (parsedDoc != null && importPlan != null) {
          item(key = "options_card") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = if (lang == AppLanguage.ENGLISH) "Delimiter" else "কলাম বিভাজক",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(
                    CsvDelimiterOption.AUTO to (if (lang == AppLanguage.ENGLISH) "Auto" else "স্বয়ংক্রিয়"),
                    CsvDelimiterOption.COMMA to ",",
                    CsvDelimiterOption.SEMICOLON to ";",
                  ).forEach { (opt, label) ->
                    FilterChip(
                      selected = options.delimiter == opt,
                      onClick = { options = options.copy(delimiter = opt) },
                      label = { Text(label) },
                      modifier = Modifier.testTag("csv_delim_${opt.key}"),
                    )
                  }
                }

                Text(
                  text = strings.csvDateFormatLabel,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  CsvDateFormatOption.entries.forEach { fmt ->
                    FilterChip(
                      selected = options.dateFormat == fmt,
                      onClick = { options = options.copy(dateFormat = fmt) },
                      label = {
                        Text(if (lang == AppLanguage.ENGLISH) fmt.labelEn else fmt.labelBn)
                      },
                      modifier = Modifier.testTag("csv_date_fmt_${fmt.key}"),
                    )
                  }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                CsvSwitchRow(
                  label = if (lang == AppLanguage.ENGLISH) "First row is header" else "প্রথম সারি হেডার",
                  checked = options.hasHeaderRow,
                  onCheckedChange = { options = options.copy(hasHeaderRow = it) },
                  testTag = "csv_header_switch",
                )
                CsvSwitchRow(
                  label = strings.csvParseBengaliDigitsToggle,
                  checked = options.parseBengaliDigitsAndCurrency,
                  onCheckedChange = { options = options.copy(parseBengaliDigitsAndCurrency = it) },
                  testTag = "csv_bengali_digits_switch",
                )
                CsvSwitchRow(
                  label = strings.csvSkipDuplicatesToggle,
                  checked = options.skipDuplicates,
                  onCheckedChange = { options = options.copy(skipDuplicates = it) },
                  testTag = "csv_skip_duplicates_switch",
                )
                CsvSwitchRow(
                  label = strings.csvCreateMissingCategoriesToggle,
                  checked = options.createMissingCategories,
                  onCheckedChange = { options = options.copy(createMissingCategories = it) },
                  testTag = "csv_create_categories_switch",
                )

                if (!options.createMissingCategories) {
                  val selectedFallbackCat =
                    uiState.categories.firstOrNull {
                      (options.defaultExpenseCategoryId > 0L && it.id == options.defaultExpenseCategoryId) ||
                        it.key == options.defaultExpenseCategoryKey
                    } ?: uiState.categories.firstOrNull()
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings.csvDefaultCategoryLabel,
                      style = MaterialTheme.typography.bodyMedium,
                      modifier = Modifier.weight(1f),
                    )
                    Box {
                      OutlinedButton(
                        onClick = { showFallbackCatMenu = true },
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Text(selectedFallbackCat?.label(lang) ?: ExpenseCategory.OTHER.bengaliName)
                        Icon(imageVector = Icons.Rounded.ArrowDropDown, contentDescription = null)
                      }
                      DropdownMenu(
                        expanded = showFallbackCatMenu,
                        onDismissRequest = { showFallbackCatMenu = false },
                      ) {
                        uiState.categories.forEach { cat ->
                          DropdownMenuItem(
                            text = { Text(cat.label(lang)) },
                            onClick = {
                              options =
                                options.copy(
                                  defaultExpenseCategoryKey = cat.key,
                                  defaultExpenseCategoryId = cat.id,
                                )
                              showFallbackCatMenu = false
                            },
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          item(key = "mapping_card") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = strings.csvColumnMappingTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                parsedDoc.headers.forEachIndexed { colIndex, headerText ->
                  val currentField = mappings.getOrElse(colIndex) { CsvColumnField.IGNORE }
                  var menuOpen by remember(colIndex, parsedDoc.headers) { mutableStateOf(false) }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = headerText,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Box {
                      OutlinedButton(
                        onClick = { menuOpen = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("csv_col_map_$colIndex"),
                      ) {
                        Text(
                          text =
                            if (lang == AppLanguage.ENGLISH) currentField.labelEn
                            else currentField.labelBn,
                          style = MaterialTheme.typography.labelMedium,
                        )
                        Icon(
                          imageVector = Icons.Rounded.ArrowDropDown,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                      ) {
                        CsvColumnField.entries.forEach { field ->
                          DropdownMenuItem(
                            text = {
                              Text(
                                if (lang == AppLanguage.ENGLISH) field.labelEn else field.labelBn
                              )
                            },
                            onClick = {
                              val mutable = mappings.toMutableList()
                              if (colIndex in mutable.indices) {
                                if (field != CsvColumnField.IGNORE) {
                                  for (i in mutable.indices) {
                                    if (mutable[i] == field) mutable[i] = CsvColumnField.IGNORE
                                  }
                                }
                                mutable[colIndex] = field
                                mappings = mutable
                              }
                              menuOpen = false
                            },
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          item(key = "preview_summary_card") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = strings.csvPreviewTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  PreviewStatBadge(
                    label =
                      (if (lang == AppLanguage.ENGLISH) "Ready: " else "যোগ হবে: ") +
                        BengaliFormatters.formatInt(importPlan.willImportCount, lang),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  if (importPlan.duplicateCount > 0) {
                    PreviewStatBadge(
                      label =
                        (if (lang == AppLanguage.ENGLISH) "Dup: " else "ডুপ্লিকেট: ") +
                          BengaliFormatters.formatInt(importPlan.duplicateCount, lang),
                      containerColor = MaterialTheme.colorScheme.secondaryContainer,
                      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                  if (importPlan.invalidCount > 0) {
                    PreviewStatBadge(
                      label =
                        (if (lang == AppLanguage.ENGLISH) "Invalid: " else "ত্রুটি: ") +
                          BengaliFormatters.formatInt(importPlan.invalidCount, lang),
                      containerColor = MaterialTheme.colorScheme.errorContainer,
                      contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }

                Button(
                  onClick = { onExecuteImport(importPlan, lang) },
                  enabled = !uiState.isCsvImporting && importPlan.willImportCount > 0,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().height(50.dp).testTag("csv_import_submit_button"),
                ) {
                  if (uiState.isCsvImporting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.csvImportingLabel, fontWeight = FontWeight.Bold)
                  } else {
                    Icon(imageVector = Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text =
                        "${strings.csvImportButton} (${BengaliFormatters.formatInt(importPlan.willImportCount, lang)})",
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }

          items(
            items = importPlan.previewRows,
            key = { "csv_preview_${it.rowNumber}" },
          ) { preview ->
            CsvPreviewRowCard(preview = preview, language = lang)
          }
        }
      }
    }
  }
}

@Composable
private fun CsvSwitchRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun PreviewStatBadge(
  label: String,
  containerColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
) {
  Surface(color = containerColor, shape = RoundedCornerShape(50)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun CsvPreviewRowCard(
  preview: CsvPreviewRow,
  language: AppLanguage,
) {
  val borderColor =
    if (!preview.isValid) MaterialTheme.colorScheme.error
    else if (preview.isDuplicate) MaterialTheme.colorScheme.outlineVariant
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("csv_preview_row_${preview.rowNumber}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "#${BengaliFormatters.formatInt(preview.rowNumber, language)}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PreviewCellChip(
          text = preview.parsedDateIso ?: (if (language == AppLanguage.ENGLISH) "Invalid date" else "ভুল তারিখ"),
          isError = preview.dateError,
        )
        PreviewCellChip(
          text = preview.parsedName.ifBlank { if (language == AppLanguage.ENGLISH) "Missing name" else "নাম নেই" },
          isError = preview.nameError,
        )
        PreviewCellChip(
          text =
            preview.parsedAmount?.let { BengaliFormatters.formatTaka(it, language = language) }
              ?: (if (language == AppLanguage.ENGLISH) "Invalid amount" else "ভুল টাকা"),
          isError = preview.amountError,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val typeText =
          if (preview.isIncome) {
            if (language == AppLanguage.ENGLISH) "Income" else "আয়"
          } else {
            if (language == AppLanguage.ENGLISH) "Expense" else "খরচ"
          }
        Text(
          text = "$typeText · ${preview.parsedCategoryLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (preview.isDuplicate) {
          Text(
            text = if (language == AppLanguage.ENGLISH) "Duplicate (skip)" else "ডুপ্লিকেট (বাদ)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.SemiBold,
          )
        } else if (preview.isWillCreateCategory) {
          Text(
            text = if (language == AppLanguage.ENGLISH) "+ New category" else "+ নতুন ক্যাটাগরি",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun PreviewCellChip(
  text: String,
  isError: Boolean,
) {
  Box(
    modifier =
      Modifier.background(
        color =
          if (isError) MaterialTheme.colorScheme.errorContainer
          else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(8.dp),
      )
        .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color =
        if (isError) MaterialTheme.colorScheme.onErrorContainer
        else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
