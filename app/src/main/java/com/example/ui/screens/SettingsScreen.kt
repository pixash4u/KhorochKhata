package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutoBackupFrequency
import com.example.data.BackupPayload
import com.example.data.CategoryColorPalette
import com.example.data.CategoryIconChoice
import com.example.data.CategoryItem
import com.example.ui.components.NotificationSettingsCard
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@OptIn(ExperimentalLayoutApi::class)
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
  onSaveCustomCategory: (
    editingKey: String?,
    nameBn: String,
    nameEn: String,
    iconKey: String,
    colorHex: Long,
    placeLabel: String,
    namePlaceholder: String,
  ) -> Unit,
  onDeleteOrResetCategory: (String) -> Unit,
  onRequestNotificationPermission: () -> Unit = {},
  onShowMessage: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  var activePinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
  var showCategoryEditorDialog by remember { mutableStateOf(false) }
  var editingCategoryItem by remember { mutableStateOf<CategoryItem?>(null) }
  var pendingDeleteCategory by remember { mutableStateOf<CategoryItem?>(null) }

  val biometricAvailable = remember(context) { isDeviceBiometricAvailable(context) }

  val createBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json")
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
    val fileName = BengaliFormatters.backupFileName(uiState.todayIso)
    createBackupLauncher.launch(fileName)
  }

  val launchRestorePicker = {
    onSuppressNextAutoLock()
    openRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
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

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Language Selector Card (Bengali & English)
      item(key = "language_card") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_language_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
              Column {
                Text(
                  text = strings.languageTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.languageDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AppLanguage.entries.forEach { option ->
                val selected = lang == option
                Surface(
                  onClick = { onSelectLanguage(option) },
                  modifier =
                    Modifier.weight(1f)
                      .height(50.dp)
                      .testTag("language_option_${option.code}"),
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                  border =
                    BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                  Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                      text = option.nativeLabel,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color =
                        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 1a. Notification Settings Card
      item(key = "notifications_settings_card") {
        NotificationSettingsCard(
          onRequestNotificationPermission = onRequestNotificationPermission,
          onSuppressNextAutoLock = onSuppressNextAutoLock,
          onShowMessage = onShowMessage,
        )
      }

      // 1b. Expense Categories Management Card (Create & Edit Custom Categories)
      item(key = "categories_manage_card") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_categories_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.manageCategoriesTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.manageCategoriesDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              uiState.categories.forEach { cat ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("settings_category_row_${cat.key}"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier =
                        Modifier.size(38.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .background(cat.accentColor.copy(alpha = 0.16f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = cat.icon,
                        contentDescription = null,
                        tint = cat.accentColor,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = cat.label(lang),
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (cat.isCustom || cat.isCustomizedBuiltIn) {
                          Surface(
                            color = cat.accentColor.copy(alpha = 0.15f),
                            shape = CircleShape,
                          ) {
                            Text(
                              text =
                                if (cat.isCustom) strings.customCategoryBadge
                                else strings.editedBuiltInBadge,
                              style = MaterialTheme.typography.labelSmall,
                              color = cat.accentColor,
                              fontWeight = FontWeight.SemiBold,
                              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = cat.placeLabel(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(
                      onClick = {
                        editingCategoryItem = cat
                        showCategoryEditorDialog = true
                      },
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .testTag("edit_category_${cat.key}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editAction,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                      )
                    }
                    if (cat.isCustom) {
                      IconButton(
                        onClick = { pendingDeleteCategory = cat },
                        modifier =
                          Modifier.minimumInteractiveComponentSize()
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
                        onClick = { onDeleteOrResetCategory(cat.key) },
                        modifier =
                          Modifier.minimumInteractiveComponentSize()
                            .testTag("reset_category_${cat.key}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.RestartAlt,
                          contentDescription = strings.resetToDefaultButton,
                          tint = MaterialTheme.colorScheme.secondary,
                          modifier = Modifier.size(19.dp),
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
                showCategoryEditorDialog = true
              },
              modifier =
                Modifier.fillMaxWidth().height(50.dp).testTag("add_custom_category_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.addCategoryButton,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // 2. App Lock & Security Card (4-digit PIN + Biometric)
      item(key = "security_lock_card") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_security_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
              Column {
                Text(
                  text = strings.securityTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.securityDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Surface(
              color =
                if (uiState.isPinLockEnabled) semantic.neededContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector =
                    if (uiState.isPinLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                  contentDescription = null,
                  tint =
                    if (uiState.isPinLockEnabled) semantic.neededContent
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text =
                    if (uiState.isPinLockEnabled) strings.pinLockActive
                    else strings.pinLockInactive,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }

            if (!uiState.isPinLockEnabled) {
              Button(
                onClick = { activePinDialogMode = PinDialogMode.SET_NEW },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("set_pin_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(imageVector = Icons.Rounded.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.setPinButton,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Fingerprint,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
                Column {
                  Text(
                    text = strings.biometricUnlockTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text =
                      when {
                        !biometricAvailable -> strings.biometricUnavailableDesc
                        !uiState.isPinLockEnabled -> strings.biometricNeedsPinDesc
                        else -> strings.biometricAvailableDesc
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Switch(
                checked = uiState.isBiometricEnabled,
                enabled = uiState.isPinLockEnabled && biometricAvailable,
                onCheckedChange = onSetBiometricEnabled,
                modifier = Modifier.testTag("biometric_toggle_switch"),
              )
            }
          }
        }
      }

      // 3. Auto Backup (Google Drive appDataFolder) Card
      item(key = "auto_backup_drive_card") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_auto_backup_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.autoBackupTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.autoBackupDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (uiState.isDriveBusy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                )
              }
            }

            if (uiState.googleAccountEmail == null) {
              Button(
                onClick = { onSignInGoogle(context) },
                enabled = !uiState.isDriveBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_signin_button"),
                shape = RoundedCornerShape(16.dp),
              ) {
                Icon(imageVector = Icons.Rounded.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.signInGoogleButton,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            } else {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AccountCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                      Text(
                        text = strings.signedInAsPrefix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = uiState.googleAccountEmail,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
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

              Text(
                text = strings.backupFrequencyLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )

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
                text = "${strings.lastBackupLabelPrefix} $dateSummary",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("auto_backup_last_date"),
              )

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
        }
      }

      // 4. Manual Backup & Restore Card (JSON export/import fallback)
      item(key = "backup_restore_card") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_backup_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
              Column {
                Text(
                  text = strings.backupAndRestoreTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.backupAndRestoreDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("last_backup_status"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column {
                  Text(
                    text = strings.lastBackupDateLabel,
                    style = MaterialTheme.typography.labelMedium,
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
                label = strings.countShopping,
                count = uiState.shoppingPending.size + uiState.shoppingBought.size,
                modifier = Modifier.weight(1f),
              )
              BackupCountChip(
                label = strings.countTodos,
                count = uiState.todoItems.size,
                modifier = Modifier.weight(1f),
              )
            }

            Button(
              onClick = launchBackupPicker,
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("backup_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.backupButtonLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }

            OutlinedButton(
              onClick = launchRestorePicker,
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restore_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Restore, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.restoreButtonLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }

            FilledTonalButton(
              onClick = launchCsvPicker,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_export_csv_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(imageVector = Icons.Rounded.FileDownload, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.exportCsvButton,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }

            Text(
              text =
                "${strings.backupFileNamePrefix} ${BengaliFormatters.backupFileName(uiState.todayIso)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // 5. Theme Mode Card
      item(key = "theme_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
              Column {
                Text(
                  text = strings.darkModeTitle,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (isDarkMode) strings.darkModeOnDesc else strings.darkModeOffDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = isDarkMode,
              onCheckedChange = { onToggleTheme() },
              modifier = Modifier.testTag("settings_theme_switch"),
            )
          }
        }
      }

      // 6. Offline Storage Info Card
      item(key = "offline_info_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.OfflinePin,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp),
            )
            Column {
              Text(
                text = strings.offlineFullTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = strings.offlineFullDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

  if (showCategoryEditorDialog) {
    val existingCfg =
      editingCategoryItem?.let { item ->
        uiState.customCategoryConfigs.firstOrNull { it.key == item.key }
      }
    CategoryEditorDialog(
      editingCategory = editingCategoryItem,
      existingPlaceLabel = existingCfg?.placeLabel ?: "",
      existingNamePlaceholder = existingCfg?.namePlaceholder ?: "",
      onDismiss = {
        showCategoryEditorDialog = false
        editingCategoryItem = null
      },
      onSave = { name, placeLabel, exampleHint, iconKey, colorHex ->
        val existingKey = editingCategoryItem?.key
        val nameBn =
          if (lang == AppLanguage.ENGLISH && existingCfg != null && existingCfg.nameBn.isNotBlank()) {
            existingCfg.nameBn
          } else {
            name
          }
        val nameEn =
          if (lang == AppLanguage.BENGALI && existingCfg != null && existingCfg.nameEn.isNotBlank() && editingCategoryItem?.isCustom == false) {
            existingCfg.nameEn
          } else {
            name
          }
        onSaveCustomCategory(
          existingKey,
          nameBn,
          nameEn,
          iconKey,
          colorHex,
          placeLabel,
          exampleHint,
        )
        showCategoryEditorDialog = false
        editingCategoryItem = null
      },
    )
  }

  pendingDeleteCategory?.let { cat ->
    AlertDialog(
      onDismissRequest = { pendingDeleteCategory = null },
      title = { Text(strings.deleteCategoryTitle, style = MaterialTheme.typography.titleLarge) },
      text = {
        Text(
          text = "\"${cat.label(lang)}\" — ${strings.deleteCategoryConfirmMsg}",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteOrResetCategory(cat.key)
            pendingDeleteCategory = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_delete_category_button"),
        ) {
          Text(strings.confirmDeleteButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteCategory = null }) { Text(strings.cancelAction) }
      },
    )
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
  val shopCount = BengaliFormatters.formatInt(payload.shoppingItems.size, lang)
  val budgetCount = BengaliFormatters.formatInt(payload.monthlyBudgets.size, lang)
  val todoCount = BengaliFormatters.formatInt(payload.todoItems.size, lang)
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
          "${strings.restoreConfirmBodyIntro}$backupDateLine\n\n• ${strings.countExpenses}: $expCount\n• ${strings.countShopping}: $shopCount\n• ${strings.countBudgets}: $budgetCount\n• ${strings.countTodos}: $todoCount\n\n${strings.restoreConfirmQuestion}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
  editingCategory: CategoryItem?,
  existingPlaceLabel: String,
  existingNamePlaceholder: String,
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
        existingPlaceLabel.ifBlank {
          editingCategory?.placeLabel(lang).orEmpty()
        }
      )
    }
  var exampleHintText by
    remember(editingCategory) {
      mutableStateOf(
        existingNamePlaceholder.ifBlank {
          editingCategory?.namePlaceholder(lang).orEmpty()
        }
      )
    }
  var selectedIconKey by
    remember(editingCategory) {
      mutableStateOf(editingCategory?.iconKey ?: CategoryIconChoice.SCHOOL.key)
    }
  var selectedColorHex by
    remember(editingCategory) {
      mutableLongStateOf(editingCategory?.colorHex ?: CategoryColorPalette.first())
    }
  var showNameError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (editingCategory == null) strings.newCategoryTitle else strings.editCategoryTitle,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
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
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
          modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
        )

        OutlinedTextField(
          value = placeLabelText,
          onValueChange = { placeLabelText = it },
          label = { Text(strings.categoryPlaceLabelInput) },
          placeholder = { Text(strings.categoryPlaceLabelPlaceholder) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
          modifier = Modifier.fillMaxWidth().testTag("category_place_label_input"),
        )

        OutlinedTextField(
          value = exampleHintText,
          onValueChange = { exampleHintText = it },
          label = { Text(strings.categoryExampleInputLabel) },
          placeholder = { Text(strings.categoryExamplePlaceholder) },
          singleLine = true,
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

        Text(
          text = strings.categoryIconLabel,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategoryIconChoice.entries.forEach { choice ->
            val selected = selectedIconKey == choice.key
            val swatchColor = Color(selectedColorHex)
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (selected) swatchColor.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceContainer
                  )
                  .border(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                      if (selected) swatchColor else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp),
                  )
                  .clickable { selectedIconKey = choice.key }
                  .testTag("category_icon_${choice.key}"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = choice.icon,
                contentDescription = choice.key,
                tint = if (selected) swatchColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        Text(
          text = strings.categoryColorLabel,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CategoryColorPalette.forEach { hex ->
            val selected = selectedColorHex == hex
            val color = Color(hex)
            val checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable { selectedColorHex = hex }
                  .testTag("category_color_$hex"),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier.size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                      width = if (selected) 3.dp else 1.dp,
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
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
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
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelAction) } },
  )
}
