package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryColorPalette
import com.example.data.CategoryIconCatalog
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsTxType
import com.example.data.WalletEntity
import com.example.data.WalletType
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.util.BengaliFormatters
import com.example.util.SavingsGoalSummary

private val WALLET_ICON_KEYS = listOf("payments", "smartphone", "bank", "wallet", "credit_card", "savings", "money_bag")
private val GOAL_ICON_KEYS = listOf("savings", "flag", "laptop", "flight", "home", "medical", "school", "star")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WalletEditorSheet(
  editingWallet: WalletEntity?,
  onDismiss: () -> Unit,
  onSave: (
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    type: WalletType,
    openingBalance: Double,
    lowBalanceAlertEnabled: Boolean,
    lowBalanceThreshold: Double?,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEn = LocalAppLanguage.current == AppLanguage.ENGLISH
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(editingWallet?.id) { mutableStateOf(editingWallet?.name ?: "") }
  var walletType by remember(editingWallet?.id) { mutableStateOf(editingWallet?.walletType ?: WalletType.MOBILE_BANKING) }
  var iconKey by remember(editingWallet?.id) { mutableStateOf(editingWallet?.iconKey ?: walletType.defaultIconKey) }
  var colorHex by remember(editingWallet?.id) { mutableLongStateOf(editingWallet?.colorHex ?: CategoryColorPalette.first()) }
  var openingBalanceText by remember(editingWallet?.id) {
    mutableStateOf(
      editingWallet?.openingBalance?.let {
        if (it == 0.0) "0" else if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: "0"
    )
  }
  var lowAlertEnabled by remember(editingWallet?.id) { mutableStateOf(editingWallet?.lowBalanceAlertEnabled ?: false) }
  var thresholdText by remember(editingWallet?.id) {
    mutableStateOf(
      editingWallet?.lowBalanceThreshold?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var nameError by remember { mutableStateOf(false) }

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
          text = if (editingWallet == null) strings.newWalletTitle else strings.editWalletTitle,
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
          label = { Text(strings.walletNameLabel) },
          placeholder = { Text(strings.walletNamePlaceholder) },
          isError = nameError,
          supportingText = if (nameError) { { Text(strings.walletNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wallet_name_input"),
        )

        Text(text = strings.walletTypeLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          WalletType.entries.forEach { t ->
            FilterChip(
              selected = walletType == t,
              onClick = {
                walletType = t
                if (editingWallet == null) iconKey = t.defaultIconKey
              },
              label = { Text(t.label(isEn)) },
              modifier = Modifier.testTag("wallet_type_chip_${t.key}"),
            )
          }
        }

        Text(text = strings.categoryIconLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          WALLET_ICON_KEYS.forEach { key ->
            val selected = iconKey == key
            Surface(
              onClick = { iconKey = key },
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) Color(colorHex).copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = CategoryIconCatalog.resolveIcon(key),
                  contentDescription = key,
                  tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        Text(text = strings.categoryColorLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategoryColorPalette.take(8).forEach { hex ->
            val selected = colorHex == hex
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .then(
                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    else Modifier
                  )
                  .clickable { colorHex = hex }
            )
          }
        }

        OutlinedTextField(
          value = openingBalanceText,
          onValueChange = { openingBalanceText = BengaliFormatters.sanitizeNumericInput(it) },
          label = { Text(strings.openingBalanceLabel) },
          prefix = { Text("৳ ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wallet_opening_balance_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(text = strings.lowBalanceAlertLabel, style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = lowAlertEnabled,
            onCheckedChange = { lowAlertEnabled = it },
            modifier = Modifier.testTag("wallet_low_alert_switch"),
          )
        }

        if (lowAlertEnabled) {
          OutlinedTextField(
            value = thresholdText,
            onValueChange = { thresholdText = BengaliFormatters.sanitizeNumericInput(it) },
            label = { Text(strings.lowBalanceThresholdLabel) },
            prefix = { Text("৳ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("wallet_threshold_input"),
          )
        }
      }

      Button(
        onClick = {
          if (name.isBlank()) {
            nameError = true
          } else {
            val opening = BengaliFormatters.parseAmountInput(openingBalanceText) ?: 0.0
            val threshold =
              if (lowAlertEnabled) BengaliFormatters.parseAmountInput(thresholdText)?.takeIf { it > 0.0 }
              else null
            onSave(editingWallet?.id, name.trim(), iconKey, colorHex, walletType, opening, lowAlertEnabled, threshold)
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_wallet_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WalletTransferSheet(
  wallets: List<WalletEntity>,
  todayIso: String,
  onDismiss: () -> Unit,
  onConfirmTransfer: (
    fromWalletId: Long,
    toWalletId: Long,
    amount: Double,
    fee: Double,
    dateIso: String,
    note: String,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var fromId by remember(wallets) { mutableLongStateOf(wallets.firstOrNull()?.id ?: WalletEntity.DEFAULT_WALLET_ID) }
  var toId by remember(wallets) {
    mutableLongStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id ?: WalletEntity.DEFAULT_WALLET_ID)
  }
  var amountText by remember { mutableStateOf("") }
  var feeText by remember { mutableStateOf("") }
  var dateIso by remember { mutableStateOf(todayIso) }
  var note by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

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
          .padding(bottom = 16.dp)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.transferSheetTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }

      Text(strings.transferFromLabel, style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        wallets.forEach { w ->
          FilterChip(
            selected = fromId == w.id,
            onClick = { fromId = w.id; errorMsg = null },
            label = { Text(w.name) },
            modifier = Modifier.testTag("transfer_from_${w.id}"),
          )
        }
      }

      Text(strings.transferToLabel, style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        wallets.forEach { w ->
          FilterChip(
            selected = toId == w.id,
            onClick = { toId = w.id; errorMsg = null },
            label = { Text(w.name) },
            modifier = Modifier.testTag("transfer_to_${w.id}"),
          )
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = BengaliFormatters.sanitizeNumericInput(it); errorMsg = null },
        label = { Text(strings.amountLabel) },
        prefix = { Text("৳ ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input"),
      )

      OutlinedTextField(
        value = feeText,
        onValueChange = { feeText = BengaliFormatters.sanitizeNumericInput(it) },
        label = { Text(strings.transferFeeLabel) },
        prefix = { Text("৳ ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("transfer_fee_input"),
      )

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text(strings.noteLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("transfer_note_input"),
      )

      if (errorMsg != null) {
        Text(
          text = errorMsg ?: "",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          val parsedAmt = BengaliFormatters.parseAmountInput(amountText)
          val parsedFee = BengaliFormatters.parseAmountInput(feeText)?.coerceAtLeast(0.0) ?: 0.0
          when {
            fromId == toId -> errorMsg = strings.transferSameWalletError
            parsedAmt == null || parsedAmt <= 0.0 -> errorMsg = strings.amountError
            else -> onConfirmTransfer(fromId, toId, parsedAmt, parsedFee, dateIso, note.trim())
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_transfer_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.transferMoneyButton, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalEditorSheet(
  editingGoal: SavingsGoalEntity?,
  onDismiss: () -> Unit,
  onSave: (
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    targetAmount: Double,
    startingAmount: Double,
    targetDateIso: String?,
    monthlyReminderEnabled: Boolean,
    monthlyReminderDay: Int,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(editingGoal?.id) { mutableStateOf(editingGoal?.name ?: "") }
  var iconKey by remember(editingGoal?.id) { mutableStateOf(editingGoal?.iconKey ?: "savings") }
  var colorHex by remember(editingGoal?.id) { mutableLongStateOf(editingGoal?.colorHex ?: CategoryColorPalette.first()) }
  var targetText by remember(editingGoal?.id) {
    mutableStateOf(
      editingGoal?.targetAmount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var startingText by remember(editingGoal?.id) {
    mutableStateOf(
      editingGoal?.startingAmount?.takeIf { it > 0.0 }?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: ""
    )
  }
  var targetDateIso by remember(editingGoal?.id) { mutableStateOf(editingGoal?.targetDateIso) }
  var reminderEnabled by remember(editingGoal?.id) { mutableStateOf(editingGoal?.monthlyReminderEnabled ?: false) }
  var reminderDayText by remember(editingGoal?.id) { mutableStateOf((editingGoal?.monthlyReminderDay ?: 5).toString()) }
  var showDatePicker by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf(false) }
  var targetError by remember { mutableStateOf(false) }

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
          text = if (editingGoal == null) strings.newGoalTitle else strings.editGoalTitle,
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
          onValueChange = { name = it; nameError = false },
          label = { Text(strings.goalNameLabel) },
          placeholder = { Text(strings.goalNamePlaceholder) },
          isError = nameError,
          supportingText = if (nameError) { { Text(strings.goalNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_name_input"),
        )

        OutlinedTextField(
          value = targetText,
          onValueChange = { targetText = BengaliFormatters.sanitizeNumericInput(it); targetError = false },
          label = { Text(strings.goalTargetAmountLabel) },
          prefix = { Text("৳ ") },
          isError = targetError,
          supportingText = if (targetError) { { Text(strings.amountError) } } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_target_input"),
        )

        OutlinedTextField(
          value = startingText,
          onValueChange = { startingText = BengaliFormatters.sanitizeNumericInput(it) },
          label = { Text(strings.goalStartingAmountLabel) },
          prefix = { Text("৳ ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_starting_input"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          GOAL_ICON_KEYS.forEach { key ->
            val selected = iconKey == key
            Surface(
              onClick = { iconKey = key },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) Color(colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
              border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(CategoryIconCatalog.resolveIcon(key), contentDescription = key, tint = Color(colorHex))
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                targetDateIso?.let {
                  "${strings.goalTargetDateLabel}: ${BengaliFormatters.formatBengaliShortDate(it, lang)}"
                } ?: strings.goalNoTargetDate,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (targetDateIso != null) {
            IconButton(onClick = { targetDateIso = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Rounded.Close, contentDescription = strings.clearFormButton)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.goalMonthlyReminderToggle, style = MaterialTheme.typography.bodyMedium)
          Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
        }

        if (reminderEnabled) {
          OutlinedTextField(
            value = reminderDayText,
            onValueChange = { reminderDayText = BengaliFormatters.toAsciiDigits(it).filter { c -> c in '0'..'9' }.take(2) },
            label = { Text(strings.goalReminderDayLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Button(
        onClick = {
          val target = BengaliFormatters.parseAmountInput(targetText)
          if (name.isBlank()) nameError = true
          if (target == null || target <= 0.0) targetError = true
          if (!nameError && !targetError && target != null) {
            val starting = BengaliFormatters.parseAmountInput(startingText)?.coerceAtLeast(0.0) ?: 0.0
            val day = (reminderDayText.toIntOrNull() ?: 5).coerceIn(1, 28)
            onSave(editingGoal?.id, name.trim(), iconKey, colorHex, target, starting, targetDateIso, reminderEnabled, day)
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_goal_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }

  if (showDatePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = BengaliFormatters.dateIsoToUtcMillis(targetDateIso ?: BengaliFormatters.currentDateIso())
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { targetDateIso = BengaliFormatters.millisToDateIso(it) }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavingsTransactionSheet(
  goalName: String,
  txType: SavingsTxType,
  wallets: List<WalletEntity>,
  defaultWalletId: Long,
  todayIso: String,
  onDismiss: () -> Unit,
  onConfirm: (walletId: Long, amount: Double, dateIso: String, note: String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedWalletId by remember(defaultWalletId) { mutableLongStateOf(defaultWalletId) }
  var amountText by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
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
        text = "${if (txType == SavingsTxType.DEPOSIT) strings.goalDepositTitle else strings.goalWithdrawTitle} · $goalName",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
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
        modifier = Modifier.fillMaxWidth().testTag("goal_tx_amount_input"),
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
          val amt = BengaliFormatters.parseAmountInput(amountText)
          if (amt == null || amt <= 0.0) amountError = true
          else onConfirm(selectedWalletId, amt, todayIso, note.trim())
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_goal_tx_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.saveAction, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalHistorySheet(
  summary: SavingsGoalSummary,
  hideBalance: Boolean,
  onDismiss: () -> Unit,
  onDeleteTransaction: (txId: Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
          .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${summary.goal.name} · ${strings.goalHistoryTitle}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
        }
      }
      if (summary.transactions.isEmpty()) {
        Text(
          text = strings.walletLedgerEmpty,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 24.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(320.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(summary.transactions, key = { it.id }) { tx ->
            val isDeposit = tx.txType == SavingsTxType.DEPOSIT
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isDeposit) strings.goalDepositButton else strings.goalWithdrawButton,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text =
                    listOfNotNull(
                      BengaliFormatters.formatBengaliShortDate(tx.dateIso, lang),
                      tx.note.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text =
                  (if (isDeposit) "+ " else "- ") +
                    BengaliFormatters.formatTakaMasked(tx.amount, hideBalance, language = lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isDeposit) semantic.neededContent else MaterialTheme.colorScheme.error,
              )
              IconButton(
                onClick = { onDeleteTransaction(tx.id) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = strings.deleteAction,
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }
    }
  }
}
