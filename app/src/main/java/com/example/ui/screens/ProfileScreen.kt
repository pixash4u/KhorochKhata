package com.example.ui.screens

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutoBackupFrequency
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.rememberKeyboardTracker
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
  uiState: ExpenseTrackerUiState,
  isDarkMode: Boolean,
  onNavigateBack: () -> Unit,
  onSaveProfileName: (String) -> Unit,
  onSaveDefaultBudget: (Double?) -> Unit,
  onPickAvatarUri: (Context, Uri) -> Unit,
  onRemoveCustomAvatar: (Context) -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onSignInGoogle: (Context) -> Unit,
  onSignOutGoogle: (Context) -> Unit,
  onSelectAutoBackupFrequency: (AutoBackupFrequency) -> Unit,
  onBackupToDriveNow: () -> Unit,
  onRestoreFromDrive: () -> Unit,
  onConfirmRestore: () -> Unit,
  onCancelRestore: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleTheme: () -> Unit,
  onOpenSecuritySettings: () -> Unit,
  onOpenManualBackupSettings: () -> Unit,
  onExportCsvUri: (ContentResolver, Uri) -> Unit,
  onDeleteAllData: (Context) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val keyboardTracker = rememberKeyboardTracker()

  var nameInput by remember { mutableStateOf(uiState.profileName) }
  var nameError by remember { mutableStateOf(false) }
  LaunchedEffect(uiState.profileName) {
    if (nameInput != uiState.profileName && !keyboardTracker.isVisible) {
      nameInput = uiState.profileName
    }
  }

  val formatBudgetRaw: (Double?) -> String = { amt ->
    if (amt == null || amt <= 0.0) ""
    else if (amt % 1.0 == 0.0) amt.toLong().toString()
    else amt.toString()
  }

  var budgetInput by remember { mutableStateOf(formatBudgetRaw(uiState.defaultMonthlyBudget)) }
  LaunchedEffect(uiState.defaultMonthlyBudget) {
    val formatted = formatBudgetRaw(uiState.defaultMonthlyBudget)
    if (!keyboardTracker.isVisible && budgetInput != formatted) {
      budgetInput = formatted
    }
  }

  var showPhotoOptionsDialog by remember { mutableStateOf(false) }
  var deleteConfirmStep by remember { mutableIntStateOf(0) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        onPickAvatarUri(context, uri)
      }
    }

  val csvExportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
      if (uri != null) {
        onExportCsvUri(context.contentResolver, uri)
      }
    }

  val launchGalleryPicker = {
    onSuppressNextAutoLock()
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  val dismissKeyboard: () -> Unit = {
    focusManager.clearFocus()
    keyboardController?.hide()
  }

  val attemptBackNavigation: () -> Unit = {
    val recentlyClosed = System.currentTimeMillis() - keyboardTracker.lastClosedAtMs < 400L
    when {
      keyboardTracker.isVisible -> dismissKeyboard()
      recentlyClosed -> Unit
      else -> onNavigateBack()
    }
  }

  BackHandler(enabled = showPhotoOptionsDialog || deleteConfirmStep > 0 || true) {
    when {
      showPhotoOptionsDialog -> showPhotoOptionsDialog = false
      deleteConfirmStep > 0 -> deleteConfirmStep = 0
      else -> attemptBackNavigation()
    }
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

  val isAutoBackupActive =
    !uiState.googleAccountEmail.isNullOrBlank() &&
      uiState.autoBackupFrequency != AutoBackupFrequency.OFF

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.profileTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = attemptBackNavigation,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("profile_back_button"),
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
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .pointerInput(Unit) { detectTapGestures(onTap = { dismissKeyboard() }) },
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Profile Header Card (Avatar + Edit Button + Name + Email)
        item(key = "profile_header_card") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_identity_card"),
            shape = RoundedCornerShape(24.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(contentAlignment = Alignment.BottomEnd) {
                ProfileAvatar(
                  profileName = uiState.profileName,
                  localAvatarPath = uiState.localAvatarPath,
                  avatarUpdatedAt = uiState.avatarUpdatedAt,
                  googlePhotoUrl = uiState.googlePhotoUrl,
                  size = 96.dp,
                  modifier = Modifier.testTag("profile_screen_avatar"),
                )
                Surface(
                  onClick = {
                    if (!uiState.localAvatarPath.isNullOrBlank()) {
                      showPhotoOptionsDialog = true
                    } else {
                      launchGalleryPicker()
                    }
                  },
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                  shadowElevation = 3.dp,
                  modifier = Modifier.size(36.dp).testTag("edit_profile_photo_button"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.CameraAlt,
                      contentDescription = strings.editPhotoCd,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              if (!uiState.googleAccountEmail.isNullOrBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(50),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Email,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = uiState.googleAccountEmail,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }

              // Editable Name
              OutlinedTextField(
                value = nameInput,
                onValueChange = {
                  nameInput = it
                  nameError = false
                },
                label = { Text(strings.nameLabel) },
                placeholder = { Text(strings.namePlaceholder) },
                leadingIcon = {
                  Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
                },
                isError = nameError,
                supportingText =
                  if (nameError) {
                    { Text(strings.nameRequiredError) }
                  } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions =
                  KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                  ),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      val trimmed = nameInput.trim()
                      if (trimmed.isBlank()) {
                        nameError = true
                      } else {
                        onSaveProfileName(trimmed)
                        dismissKeyboard()
                      }
                    }
                  ),
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
              )

              val nameDirty = nameInput.trim() != uiState.profileName.trim()
              Button(
                onClick = {
                  val trimmed = nameInput.trim()
                  if (trimmed.isBlank()) {
                    nameError = true
                  } else {
                    onSaveProfileName(trimmed)
                    dismissKeyboard()
                  }
                },
                enabled = nameDirty && nameInput.trim().isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_name_button"),
              ) {
                Text(strings.saveAction, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // 2. Default Monthly Budget Card (linked to Home Budget Card)
        item(key = "default_budget_card") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_budget_card"),
            shape = RoundedCornerShape(22.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Savings,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
                Column {
                  Text(
                    text = strings.defaultBudgetLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = strings.defaultBudgetHelper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              OutlinedTextField(
                value = budgetInput,
                onValueChange = { budgetInput = BengaliFormatters.sanitizeNumericInput(it) },
                placeholder = { Text(strings.defaultBudgetPlaceholder) },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions =
                  KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                  ),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      val parsed = BengaliFormatters.parseAmountInput(budgetInput)
                      onSaveDefaultBudget(parsed)
                      dismissKeyboard()
                    }
                  ),
                modifier = Modifier.fillMaxWidth().testTag("profile_default_budget_input"),
              )

              val parsedInput = BengaliFormatters.parseAmountInput(budgetInput)?.takeIf { it > 0.0 }
              val budgetDirty = parsedInput != uiState.defaultMonthlyBudget
              FilledTonalButton(
                onClick = {
                  onSaveDefaultBudget(parsedInput)
                  dismissKeyboard()
                },
                enabled = budgetDirty,
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.fillMaxWidth().height(48.dp).testTag("save_default_budget_button"),
              ) {
                Text(strings.saveAction, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // 3. This Month's Quick Summary
        item(key = "month_quick_summary_card") {
          val monthTitle =
            BengaliFormatters.formatBengaliMonthYear(uiState.selectedYearMonth, lang)
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_month_summary_card"),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.monthQuickSummaryTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                QuickSummaryStatTile(
                  label = strings.totalSpentLabel,
                  value = BengaliFormatters.formatTaka(uiState.monthlyTotal, language = lang),
                  valueColor = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
                QuickSummaryStatTile(
                  label = strings.totalEntriesLabel,
                  value =
                    "${BengaliFormatters.formatInt(uiState.monthlyExpenses.size, lang)}${strings.entriesCountSuffix}",
                  valueColor = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                QuickSummaryStatTile(
                  label = strings.neededLabel,
                  value = BengaliFormatters.formatTaka(uiState.monthlyNeededTotal, language = lang),
                  valueColor = semantic.neededContent,
                  modifier = Modifier.weight(1f),
                )
                QuickSummaryStatTile(
                  label = strings.unneededLabel,
                  value =
                    BengaliFormatters.formatTaka(uiState.monthlyUnneededTotal, language = lang),
                  valueColor = semantic.unneededContent,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        // 4. Google Account & Auto Backup Section
        item(key = "profile_google_section") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_google_card"),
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
                  modifier = Modifier.size(26.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.googleAccountSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text =
                      if (isAutoBackupActive) strings.autoBackupStatusActive
                      else strings.autoBackupStatusOff,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (isAutoBackupActive) semantic.neededContent
                      else MaterialTheme.colorScheme.onSurfaceVariant,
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
                  modifier =
                    Modifier.fillMaxWidth().height(50.dp).testTag("profile_google_signin_button"),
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
                      Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    TextButton(
                      onClick = { onSignOutGoogle(context) },
                      enabled = !uiState.isDriveBusy,
                      modifier = Modifier.testTag("profile_google_signout_button"),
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
                    )
                  }
                }

                Text(
                  text = "${strings.lastBackupLabelPrefix} $dateSummary",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  FilledTonalButton(
                    onClick = onBackupToDriveNow,
                    enabled = !uiState.isDriveBusy,
                    modifier = Modifier.weight(1f).height(48.dp),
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
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  OutlinedButton(
                    onClick = onRestoreFromDrive,
                    enabled = !uiState.isDriveBusy,
                    modifier = Modifier.weight(1f).height(48.dp),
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
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        // 5. Language Switch & Dark Mode Toggle Card
        item(key = "profile_appearance_language_card") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_preferences_card"),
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
              Text(
                text = strings.appearanceAndLanguageTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Language,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = strings.languageTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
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
                        .height(48.dp)
                        .testTag("profile_language_option_${option.code}"),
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

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                    imageVector =
                      if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = strings.darkModeTitle,
                      style = MaterialTheme.typography.titleSmall,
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
                  modifier = Modifier.testTag("profile_theme_switch"),
                )
              }
            }
          }
        }

        // 6. Links to PIN/Biometric, Manual Backup/Restore, and CSV Export
        item(key = "profile_links_card") {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_links_card"),
            shape = RoundedCornerShape(22.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = strings.securityAndDataLinksTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )

              ProfileActionLinkRow(
                icon = Icons.Rounded.Lock,
                title = strings.pinAndBiometricLinkTitle,
                subtitle = strings.pinAndBiometricLinkDesc,
                onClick = onOpenSecuritySettings,
                testTag = "profile_link_security",
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              ProfileActionLinkRow(
                icon = Icons.Rounded.Backup,
                title = strings.manualBackupLinkTitle,
                subtitle = strings.manualBackupLinkDesc,
                onClick = onOpenManualBackupSettings,
                testTag = "profile_link_backup",
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              ProfileActionLinkRow(
                icon = Icons.Rounded.FileDownload,
                title = strings.exportCsvButton,
                subtitle = strings.exportCsvDesc,
                onClick = {
                  onSuppressNextAutoLock()
                  csvExportLauncher.launch(BengaliFormatters.csvFileName(uiState.todayIso))
                },
                testTag = "profile_export_csv_button",
              )
            }
          }
        }

        // 7. Danger Zone: Delete All Data in Red with Double Confirmation
        item(key = "profile_delete_all_data") {
          Button(
            onClick = { deleteConfirmStep = 1 },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            shape = RoundedCornerShape(16.dp),
            modifier =
              Modifier.fillMaxWidth().height(54.dp).testTag("delete_all_data_button"),
          ) {
            Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.deleteAllDataButton,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Keyboard "সম্পন্ন" / "Done" Accessory Floating Bar (innerPadding already clears IME + nav bars)
      AnimatedVisibility(
        visible = keyboardTracker.isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomEnd),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(50),
          shadowElevation = 4.dp,
          modifier = Modifier.padding(end = 16.dp, bottom = 10.dp),
        ) {
          TextButton(
            onClick = dismissKeyboard,
            modifier = Modifier.testTag("profile_keyboard_done_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.KeyboardHide,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = strings.doneKeyboardButton, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  if (showPhotoOptionsDialog) {
    AlertDialog(
      onDismissRequest = { showPhotoOptionsDialog = false },
      title = { Text(strings.photoOptionsTitle, style = MaterialTheme.typography.titleLarge) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              showPhotoOptionsDialog = false
              launchGalleryPicker()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(strings.changePhotoAction)
          }
          OutlinedButton(
            onClick = {
              showPhotoOptionsDialog = false
              onRemoveCustomAvatar(context)
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(strings.removePhotoAction, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPhotoOptionsDialog = false }) { Text(strings.cancelAction) }
      },
    )
  }

  // Double Confirmation Step 1
  if (deleteConfirmStep == 1) {
    AlertDialog(
      onDismissRequest = { deleteConfirmStep = 0 },
      title = { Text(strings.deleteAllConfirm1Title) },
      text = { Text(strings.deleteAllConfirm1Msg) },
      confirmButton = {
        Button(
          onClick = { deleteConfirmStep = 2 },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("delete_all_confirm_step1"),
        ) {
          Text(strings.deleteAllConfirmContinueButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmStep = 0 }) { Text(strings.cancelAction) }
      },
    )
  }

  // Double Confirmation Step 2 (Final)
  if (deleteConfirmStep == 2) {
    AlertDialog(
      onDismissRequest = { deleteConfirmStep = 0 },
      title = {
        Text(
          text = strings.deleteAllConfirm2Title,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Bold,
        )
      },
      text = { Text(strings.deleteAllConfirm2Msg) },
      confirmButton = {
        Button(
          onClick = {
            deleteConfirmStep = 0
            onDeleteAllData(context)
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("delete_all_confirm_step2"),
        ) {
          Text(strings.deleteAllConfirmFinalButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmStep = 0 }) { Text(strings.cancelAction) }
      },
    )
  }

  uiState.pendingRestorePayload?.let { payload ->
    RestoreConfirmDialog(
      payload = payload,
      onDismiss = onCancelRestore,
      onConfirm = onConfirmRestore,
    )
  }
}

@Composable
private fun QuickSummaryStatTile(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ProfileActionLinkRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
