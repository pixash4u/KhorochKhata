package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutoBackupFrequency
import com.example.data.BackupPayload
import com.example.ui.components.CategoryManagerSheet
import com.example.ui.components.NotificationSettingsCard
import com.example.ui.components.SalaryDayPickerDialog
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters
import com.example.util.ReceiptPhotoStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsInfoSheetType {
  AUTO_BACKUP,
  BIOMETRIC,
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: ExpenseTrackerUiState,
  isDarkMode: Boolean,
  onToggleTheme: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSetPin: (String) -> Unit,
  onVerifyCurrentPin: (String) -> Boolean,
  onDisablePinLock: () -> Unit,
  onSetBiometricEnabled: (Boolean) -> Unit,
  onLockNow: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onSignInGoogle: (Context) -> Unit,
  onSignOutGoogle: (Context) -> Unit,
  onSelectAutoBackupFrequency: (AutoBackupFrequency) -> Unit,
  onBackupToDriveNow: () -> Unit,
  onRestoreFromDrive: () -> Unit,
  onExportBackupUri: (android.content.ContentResolver, android.net.Uri) -> Unit,
  onExportCsvUri: (android.content.ContentResolver, android.net.Uri) -> Unit,
  onPrepareRestoreUri: (android.content.ContentResolver, android.net.Uri) -> Unit,
  onConfirmRestore: () -> Unit,
  onCancelRestore: () -> Unit,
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
  onToggleCategoryHidden: (categoryId: Long, hidden: Boolean) -> Unit,
  onReorderCategories: (orderedIds: List<Long>) -> Unit,
  onDeleteCategoryAndReassign: (categoryId: Long, targetCategoryId: Long) -> Unit,
  onResetDefaultCategory: (categoryId: Long) -> Unit,
  onOpenPdfDialog: () -> Unit = {},
  onRequestNotificationPermission: () -> Unit = {},
  onShowMessage: (String) -> Unit = {},
  onOpenRecurringExpenses: () -> Unit = {},
  onSetCategoryBudgetAlertsEnabled: (Boolean) -> Unit = {},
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
  onOpenClosePeriodSheet: () -> Unit = {},
  onReopenLastClosedPeriod: () -> Unit = {},
  onSetExpectedSalaryDay: (Int?) -> Unit = {},
  onOpenPeriodHistory: () -> Unit = {},
  onSetStartWithBalanceHidden: (Boolean) -> Unit = {},
  onSetBackupIncludePhotos: (Boolean) -> Unit = {},
  onOpenCsvImport: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  var activePinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
  var showCategoryManagerSheet by remember { mutableStateOf(false) }
  var activeInfoSheetType by remember { mutableStateOf<SettingsInfoSheetType?>(null) }
  var showSalaryDayDialog by remember { mutableStateOf(false) }

  val biometricAvailable = remember(context) { isDeviceBiometricAvailable(context) }

  val createBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
      if (uri != null) {
        onExportBackupUri(context.contentResolver, uri)
      }
    }

  val openRestoreLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onPrepareRestoreUri(context.contentResolver, uri)
      }
    }

  val createCsvLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
      if (uri != null) {
        onExportCsvUri(context.contentResolver, uri)
      }
    }

  val launchBackupPicker = {
    onSuppressNextAutoLock()
    val fileName =
      if (uiState.backupIncludePhotos) {
        "hisab-backup-${uiState.todayIso}.zip"
      } else {
        BengaliFormatters.backupFileName(uiState.todayIso)
      }
    createBackupLauncher.launch(fileName)
  }

  val launchRestorePicker = {
    onSuppressNextAutoLock()
    openRestoreLauncher.launch(
      arrayOf("application/json", "application/zip", "application/octet-stream", "text/plain", "*/*")
    )
  }

  val launchCsvPicker = {
    onSuppressNextAutoLock()
    createCsvLauncher.launch(BengaliFormatters.csvFileName(uiState.todayIso))
  }

  val dateSummary =
    if (uiState.lastBackupDateIso != null) {
      val formatted = BengaliFormatters.formatBengaliDate(uiState.lastBackupDateIso, lang)
      val ago =
        when (val days = uiState.daysSinceLastBackup ?: 0) {
          0 -> strings.todayText
          1 -> strings.oneDayAgoText
          else -> "${BengaliFormatters.formatInt(days, lang)} ${strings.daysAgoSuffix}"
        }
      "$formatted ($ago)"
    } else {
      strings.noBackupYet
    }

  val driveDateTimeSummary =
    remember(uiState.lastBackupTimestampMs, uiState.lastBackupDateIso, lang, strings) {
      val ts = uiState.lastBackupTimestampMs
      when {
        ts != null && ts > 0L -> {
          val iso =
            uiState.lastBackupDateIso
              ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))
          val dateText = BengaliFormatters.formatBengaliDate(iso, lang)
          val rawTime = SimpleDateFormat("hh:mm a", Locale.US).format(Date(ts))
          val timeText = BengaliFormatters.formatDigits(rawTime, lang)
          String.format(strings.driveLastBackupFormat, "$dateText, $timeText")
        }
        !uiState.lastBackupDateIso.isNullOrBlank() -> {
          String.format(
            strings.driveLastBackupFormat,
            BengaliFormatters.formatBengaliDate(uiState.lastBackupDateIso, lang),
          )
        }
        else -> strings.driveBackupNotYet
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // ==================== SECTION 1: অ্যাপ (App) ====================
      item(key = "section_app") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SettingsSectionLabel(text = strings.sectionApp)

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              // 1. ক্যাটাগরি
              SettingsChevronRow(
                icon = Icons.Rounded.Category,
                title = strings.manageCategoriesShortTitle,
                badgeText = BengaliFormatters.formatInt(uiState.visibleCategories.size, lang),
                onClick = { showCategoryManagerSheet = true },
                modifier = Modifier.testTag("settings_categories_card"),
              )

              SettingsRowDivider()

              // 1b. পুনরাবৃত্ত খরচ
              SettingsChevronRow(
                icon = Icons.Rounded.Repeat,
                title = strings.recurringExpensesTitle,
                badgeText =
                  if (uiState.totalStoredRecurringRulesCount > 0) {
                    BengaliFormatters.formatInt(uiState.totalStoredRecurringRulesCount, lang)
                  } else null,
                onClick = onOpenRecurringExpenses,
                modifier = Modifier.testTag("settings_recurring_card"),
              )

              SettingsRowDivider()

              // 1c. ক্যাটাগরি বাজেট অ্যালার্ট
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.categoryBudgetAlertsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Switch(
                  checked = uiState.categoryBudgetAlertsEnabled,
                  onCheckedChange = onSetCategoryBudgetAlertsEnabled,
                  modifier = Modifier.testTag("settings_category_budget_alert_switch"),
                )
              }

              SettingsRowDivider()

              // 2. ডার্ক মোড
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector =
                      if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.darkModeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Switch(
                  checked = isDarkMode,
                  onCheckedChange = { onToggleTheme() },
                  modifier = Modifier.testTag("settings_theme_switch"),
                )
              }

              SettingsRowDivider()

              // 3. ভাষা (Compact segmented switch)
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("settings_language_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.languageTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  modifier = Modifier.height(40.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    AppLanguage.entries.forEach { option ->
                      val selected = lang == option
                      val shortLabel =
                        if (option == AppLanguage.BENGALI) "বাংলা" else "EN"
                      Surface(
                        onClick = { onSelectLanguage(option) },
                        shape = RoundedCornerShape(50),
                        color =
                          if (selected) MaterialTheme.colorScheme.primary
                          else Color.Transparent,
                        modifier =
                          Modifier.height(34.dp).testTag("language_option_${option.code}"),
                      ) {
                        Box(
                          contentAlignment = Alignment.Center,
                          modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                          Text(
                            text = shortLabel,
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
            }
          }

          NotificationSettingsCard(
            onRequestNotificationPermission = onRequestNotificationPermission,
            onSuppressNextAutoLock = onSuppressNextAutoLock,
            onShowMessage = onShowMessage,
          )
        }
      }

      // ==================== SECTION 1B: মাস (Salary-Cycle Period) ====================
      item(key = "section_period") {
        val hasClosedPeriods = uiState.allPeriods.any { !it.isOpen }
        val salaryDayLabel =
          uiState.expectedSalaryDay?.let { day ->
            String.format(strings.expectedSalaryDayFormat, BengaliFormatters.formatInt(day, lang))
          } ?: strings.expectedSalaryDayNotSet
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SettingsSectionLabel(text = strings.sectionPeriodTitle)

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().testTag("settings_period_card"),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DateRange,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = uiState.activePeriodLabel.ifBlank {
                    BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }

              SettingsRowDivider()

              SettingsChevronRow(
                icon = Icons.Rounded.EventAvailable,
                title = strings.closePeriodButton,
                onClick = onOpenClosePeriodSheet,
                modifier = Modifier.testTag("settings_close_period_row"),
              )

              if (hasClosedPeriods) {
                SettingsRowDivider()
                SettingsChevronRow(
                  icon = Icons.Rounded.Undo,
                  title = strings.reopenLastPeriodButton,
                  onClick = onReopenLastClosedPeriod,
                  modifier = Modifier.testTag("settings_reopen_period_row"),
                )
              }

              SettingsRowDivider()

              SettingsChevronRow(
                icon = Icons.Rounded.EventRepeat,
                title = strings.expectedSalaryDayTitle,
                badgeText = salaryDayLabel,
                onClick = { showSalaryDayDialog = true },
                modifier = Modifier.testTag("settings_salary_day_row"),
              )

              SettingsRowDivider()

              SettingsChevronRow(
                icon = Icons.Rounded.History,
                title = strings.periodHistoryTitle,
                badgeText = BengaliFormatters.formatInt(uiState.allPeriods.size, lang),
                onClick = onOpenPeriodHistory,
                modifier = Modifier.testTag("settings_period_history_row"),
              )
            }
          }
        }
      }

      // ==================== SECTION 2: নিরাপত্তা (Security) ====================
      item(key = "section_security") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SettingsSectionLabel(text = strings.sectionSecurity)

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().testTag("settings_security_card"),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              // PIN Lock controls
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Security,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp),
                    )
                    Text(
                      text = strings.securityTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  Surface(
                    color =
                      if (uiState.isPinLockEnabled) semantic.neededContainer
                      else MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector =
                          if (uiState.isPinLockEnabled) Icons.Rounded.Lock
                          else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint =
                          if (uiState.isPinLockEnabled) semantic.neededContent
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text =
                          if (uiState.isPinLockEnabled) strings.notifStatusActive
                          else strings.freqOff,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color =
                          if (uiState.isPinLockEnabled) semantic.neededContent
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }

                if (!uiState.isPinLockEnabled) {
                  Button(
                    onClick = { activePinDialogMode = PinDialogMode.SET_NEW },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("set_pin_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Lock,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.setPinButton,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                } else {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilledTonalButton(
                      onClick = { activePinDialogMode = PinDialogMode.CHANGE },
                      modifier = Modifier.weight(1f).height(48.dp).testTag("change_pin_button"),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Text(strings.changePinButton, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                      onClick = { activePinDialogMode = PinDialogMode.DISABLE },
                      modifier = Modifier.weight(1f).height(48.dp).testTag("remove_pin_button"),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Text(strings.removePinButton, style = MaterialTheme.typography.labelLarge)
                    }
                  }

                  FilledTonalButton(
                    onClick = onLockNow,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_now_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Lock,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.lockNowButton, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }

              SettingsRowDivider()

              // Biometric Unlock + "i" button
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.biometricUnlockTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  SettingsInfoIconButton(
                    contentDescription = strings.infoButtonCd,
                    onClick = { activeInfoSheetType = SettingsInfoSheetType.BIOMETRIC },
                    modifier = Modifier.testTag("biometric_info_button"),
                  )
                }
                Switch(
                  checked = uiState.isBiometricEnabled,
                  enabled = uiState.isPinLockEnabled && biometricAvailable,
                  onCheckedChange = onSetBiometricEnabled,
                  modifier = Modifier.testTag("biometric_toggle_switch"),
                )
              }

              SettingsRowDivider()

              // Start with balance hidden toggle
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.startWithBalanceHiddenTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Switch(
                  checked = uiState.startWithBalanceHidden,
                  onCheckedChange = onSetStartWithBalanceHidden,
                  modifier = Modifier.testTag("settings_start_hide_balance_switch"),
                )
              }
            }
          }
        }
      }

      // ==================== SECTION 3: ডেটা (Data) ====================
      item(key = "section_data") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SettingsSectionLabel(text = strings.sectionData)

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              // 1. Google Drive Auto Backup + "i" button
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(16.dp)
                    .testTag("settings_auto_backup_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CloudDone,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp),
                    )
                    Text(
                      text = strings.driveSectionShortTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    SettingsInfoIconButton(
                      contentDescription = strings.infoButtonCd,
                      onClick = { activeInfoSheetType = SettingsInfoSheetType.AUTO_BACKUP },
                      modifier = Modifier.testTag("auto_backup_info_button"),
                    )
                  }
                  if (uiState.isDriveBusy) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      strokeWidth = 2.dp,
                    )
                  }
                }

                if (uiState.googleAccountEmail == null) {
                  Button(
                    onClick = { onSignInGoogle(context) },
                    enabled = !uiState.isDriveBusy,
                    modifier =
                      Modifier.fillMaxWidth().height(48.dp).testTag("google_signin_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(imageVector = Icons.Rounded.AccountCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signInGoogleButton, fontWeight = FontWeight.Bold)
                  }
                } else {
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = uiState.googleAccountEmail,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      TextButton(
                        onClick = { onSignOutGoogle(context) },
                        enabled = !uiState.isDriveBusy,
                        modifier = Modifier.testTag("google_signout_button"),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.Logout,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.signOutGoogleButton)
                      }
                    }
                  }

                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    val freqOptions =
                      listOf(
                        AutoBackupFrequency.EVERY_DAY to strings.freqEveryDay,
                        AutoBackupFrequency.EVERY_3_DAYS to strings.freqEvery3Days,
                        AutoBackupFrequency.EVERY_7_DAYS to strings.freqEvery7Days,
                        AutoBackupFrequency.OFF to strings.freqOff,
                      )
                    freqOptions.forEach { (freq, label) ->
                      FilterChip(
                        selected = uiState.autoBackupFrequency == freq,
                        onClick = { onSelectAutoBackupFrequency(freq) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("freq_chip_${freq.key}"),
                      )
                    }
                  }

                  Text(
                    text = driveDateTimeSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("auto_backup_last_date"),
                  )

                  if (!uiState.lastAutoBackupError.isNullOrBlank()) {
                    Text(
                      text = uiState.lastAutoBackupError,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                      modifier = Modifier.testTag("auto_backup_error_text"),
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    FilledTonalButton(
                      onClick = onBackupToDriveNow,
                      enabled = !uiState.isDriveBusy,
                      modifier =
                        Modifier.weight(1f).height(48.dp).testTag("drive_backup_now_button"),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = strings.backupToDriveNowButton,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    OutlinedButton(
                      onClick = onRestoreFromDrive,
                      enabled = !uiState.isDriveBusy,
                      modifier =
                        Modifier.weight(1f).height(48.dp).testTag("drive_restore_button"),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = strings.restoreFromDriveButton,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }

              SettingsRowDivider()

              // 2. Manual Backup & Restore
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(16.dp)
                    .testTag("settings_backup_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.backupAndRestoreTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }

                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("last_backup_status"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Column {
                      Text(
                        text = strings.lastBackupDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = dateSummary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  BackupCountChip(
                    label = strings.countExpenses,
                    count = uiState.totalStoredExpensesCount,
                    modifier = Modifier.weight(1f),
                  )
                  BackupCountChip(
                    label = strings.countIncomes,
                    count = uiState.totalStoredIncomesCount,
                    modifier = Modifier.weight(1f),
                  )
                  BackupCountChip(
                    label = strings.countRecurringRules,
                    count = uiState.totalStoredRecurringRulesCount,
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  BackupCountChip(
                    label = strings.countShopping,
                    count = uiState.shoppingPending.size + uiState.shoppingBought.size,
                    modifier = Modifier.weight(1f),
                  )
                  BackupCountChip(
                    label = strings.countTodos,
                    count = uiState.todoItems.size,
                    modifier = Modifier.weight(1f),
                  )
                  BackupCountChip(
                    label = strings.countPeriods,
                    count = uiState.allPeriods.size,
                    modifier = Modifier.weight(1f),
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Image,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = strings.backupWithPhotosToggle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    if (uiState.receiptPhotosTotalBytes > 0L) {
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                      ) {
                        Text(
                          text =
                            ReceiptPhotoStorage.formatStorageSize(
                              uiState.receiptPhotosTotalBytes,
                              lang,
                            ),
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                      }
                    }
                  }
                  Switch(
                    checked = uiState.backupIncludePhotos,
                    onCheckedChange = onSetBackupIncludePhotos,
                    modifier = Modifier.testTag("backup_include_photos_switch"),
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = launchBackupPicker,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("backup_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Download,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.backupButtonLabel,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  OutlinedButton(
                    onClick = launchRestorePicker,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("restore_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Restore,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.restoreButtonLabel,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }

              SettingsRowDivider()

              // 3. CSV Import row
              SettingsChevronRow(
                icon = Icons.Rounded.UploadFile,
                title = strings.csvImportTitle,
                onClick = onOpenCsvImport,
                modifier = Modifier.testTag("settings_import_csv_button"),
              )

              SettingsRowDivider()

              // 4. CSV Export row
              SettingsChevronRow(
                icon = Icons.Rounded.FileDownload,
                title = strings.exportCsvButton,
                onClick = launchCsvPicker,
                modifier = Modifier.testTag("settings_export_csv_button"),
              )

              SettingsRowDivider()

              // 4. Monthly PDF row
              SettingsChevronRow(
                icon = Icons.Rounded.PictureAsPdf,
                title = strings.monthlyPdfTitle,
                onClick = onOpenPdfDialog,
                modifier = Modifier.testTag("settings_monthly_pdf_row"),
              )
            }
          }
        }
      }
    }
  }

  activePinDialogMode?.let { mode ->
    PinSetupDialog(
      mode = mode,
      onVerifyCurrentPin = onVerifyCurrentPin,
      onPinConfirmed = { newPin ->
        onSetPin(newPin)
        activePinDialogMode = null
      },
      onDisableConfirmed = {
        onDisablePinLock()
        activePinDialogMode = null
      },
      onDismiss = { activePinDialogMode = null },
    )
  }

  uiState.pendingRestorePayload?.let { payload ->
    RestoreConfirmDialog(
      payload = payload,
      onDismiss = onCancelRestore,
      onConfirm = onConfirmRestore,
    )
  }

  if (showCategoryManagerSheet) {
    CategoryManagerSheet(
      categories = uiState.categories,
      categoryExpenseCounts = uiState.categoryExpenseCounts,
      onDismiss = { showCategoryManagerSheet = false },
      onSaveCategory = onSaveCategory,
      onToggleHidden = onToggleCategoryHidden,
      onReorderCategories = onReorderCategories,
      onDeleteCategoryAndReassign = onDeleteCategoryAndReassign,
      onResetDefaultCategory = onResetDefaultCategory,
      incomeCategories = uiState.incomeCategories,
      categoryIncomeCounts = uiState.categoryIncomeCounts,
      onSaveCategoryWithType = onSaveCategoryWithType,
      onUpdateCategoryBudget = onUpdateCategoryBudget,
    )
  }

  if (showSalaryDayDialog) {
    SalaryDayPickerDialog(
      currentDay = uiState.expectedSalaryDay,
      onDismiss = { showSalaryDayDialog = false },
      onSelectDay = { day ->
        onSetExpectedSalaryDay(day)
        showSalaryDayDialog = false
      },
    )
  }

  activeInfoSheetType?.let { infoType ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { activeInfoSheetType = null },
      sheetState = sheetState,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text =
            if (infoType == SettingsInfoSheetType.AUTO_BACKUP) strings.autoBackupInfoTitle
            else strings.biometricInfoTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            if (infoType == SettingsInfoSheetType.AUTO_BACKUP) strings.autoBackupInfoBody
            else strings.biometricInfoBody,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = { activeInfoSheetType = null }) {
            Text(strings.okAction)
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = 6.dp),
  )
}

@Composable
private fun SettingsRowDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant,
    thickness = 0.8.dp,
    modifier = Modifier.padding(horizontal = 16.dp),
  )
}

@Composable
private fun SettingsChevronRow(
  icon: ImageVector,
  title: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    if (!badgeText.isNullOrBlank()) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = CircleShape,
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
      }
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SettingsInfoIconButton(
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize().size(32.dp),
  ) {
    Box(
      modifier =
        Modifier.size(22.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun BackupCountChip(
  label: String,
  count: Int,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = BengaliFormatters.formatInt(count, lang),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun RestoreConfirmDialog(
  payload: BackupPayload,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val expCount = BengaliFormatters.formatInt(payload.expenses.size, lang)
  val incCount = BengaliFormatters.formatInt(payload.incomes.size, lang)
  val recCount = BengaliFormatters.formatInt(payload.recurringRules.size, lang)
  val shopCount = BengaliFormatters.formatInt(payload.shoppingItems.size, lang)
  val budgetCount = BengaliFormatters.formatInt(payload.monthlyBudgets.size, lang)
  val todoCount = BengaliFormatters.formatInt(payload.todoItems.size, lang)
  val periodCount = BengaliFormatters.formatInt(payload.periods.size, lang)
  val backupDateLine =
    if (payload.exportedDateIso.isNotBlank()) {
      "\n${strings.restoreBackupDatePrefix} ${BengaliFormatters.formatBengaliDate(payload.exportedDateIso, lang)}"
    } else ""

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.restoreConfirmTitle,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Text(
        text =
          "${strings.restoreConfirmBodyIntro}$backupDateLine\n\n• ${strings.countExpenses}: $expCount\n• ${strings.countIncomes}: $incCount\n• ${strings.countRecurringRules}: $recCount\n• ${strings.countShopping}: $shopCount\n• ${strings.countBudgets}: $budgetCount\n• ${strings.countTodos}: $todoCount\n• ${strings.countPeriods}: $periodCount\n\n${strings.restoreConfirmQuestion}",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("confirm_restore_button"),
      ) {
        Text(strings.restoreConfirmYes)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } },
  )
}
