package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.WalletEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PayShopsAfterSalaryScreen(
  uiState: ExpenseTrackerUiState,
  onNavigateBack: () -> Unit,
  onConfirmBatchPay: (
    items: List<Triple<Long, Long, Double>>,
    dateIso: String,
    note: String,
    onValidationError: (String) -> Unit,
    onSuccess: () -> Unit,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val owedShops =
    remember(uiState.shopOverview.activeSummaries) {
      uiState.shopOverview.activeSummaries.filter { it.owedAmount > 0.001 }
    }
  val activeWallets =
    remember(uiState.walletOverview.activeSummaries) {
      uiState.walletOverview.activeSummaries.map { it.wallet }.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    }

  val checkedMap = remember(owedShops) {
    mutableStateMapOf<Long, Boolean>().apply {
      owedShops.forEach { put(it.shop.id, true) }
    }
  }
  val amountMap = remember(owedShops) {
    mutableStateMapOf<Long, String>().apply {
      owedShops.forEach {
        val amt = it.owedAmount
        put(
          it.shop.id,
          if (amt % 1.0 == 0.0) amt.toLong().toString()
          else String.format(java.util.Locale.US, "%.2f", amt)
        )
      }
    }
  }
  val walletMap = remember(owedShops, uiState.lastUsedWalletId) {
    mutableStateMapOf<Long, Long>().apply {
      owedShops.forEach { put(it.shop.id, uiState.lastUsedWalletId) }
    }
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.payShopsAfterSalaryTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pay_shops_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
    bottomBar = {
      if (owedShops.isNotEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            validationError?.let { err ->
              Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("pay_shops_error_text"),
              )
            }
            Button(
              onClick = {
                val chosen = mutableListOf<Triple<Long, Long, Double>>()
                for (summary in owedShops) {
                  val sid = summary.shop.id
                  if (checkedMap[sid] == true) {
                    val amt = BengaliFormatters.parseAmountInput(amountMap[sid] ?: "")
                    if (amt == null || amt <= 0.0) {
                      validationError = "${summary.shop.name}: ${strings.amountError}"
                      return@Button
                    }
                    if (amt > summary.owedAmount + 0.009) {
                      val limitStr = BengaliFormatters.formatTaka(summary.owedAmount, language = lang)
                      validationError = "${summary.shop.name}: ${String.format(strings.shopPaymentOverpayErrorFormat, limitStr)}"
                      return@Button
                    }
                    val wid = walletMap[sid] ?: uiState.lastUsedWalletId
                    chosen.add(Triple(sid, wid, amt))
                  }
                }
                if (chosen.isEmpty()) {
                  validationError = strings.payShopsNoneSelectedError
                } else {
                  onConfirmBatchPay(chosen, uiState.todayIso, "", { err -> validationError = err }) {
                    onNavigateBack()
                  }
                }
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_batch_pay_shops_button"),
            ) {
              Text(strings.payShopsConfirmButton, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "pay_shops_subtitle") {
          Text(
            text = strings.payShopsAfterSalarySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        items(owedShops, key = { it.shop.id }) { summary ->
          val sid = summary.shop.id
          val isChecked = checkedMap[sid] == true
          val selectedWallet = walletMap[sid] ?: uiState.lastUsedWalletId

          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth().testTag("pay_shop_row_$sid"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                  checked = isChecked,
                  onCheckedChange = { checkedMap[sid] = it; validationError = null },
                  modifier = Modifier.testTag("pay_shop_checkbox_$sid"),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(summary.shop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    "${strings.shopOwedLabel}: ${BengaliFormatters.formatTaka(summary.owedAmount, language = lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }

              if (isChecked) {
                OutlinedTextField(
                  value = amountMap[sid] ?: "",
                  onValueChange = {
                    amountMap[sid] = BengaliFormatters.sanitizeNumericInput(it)
                    validationError = null
                  },
                  label = { Text(strings.amountLabel) },
                  prefix = { Text("৳ ") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("pay_shop_amount_$sid"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  activeWallets.forEach { w ->
                    FilterChip(
                      selected = selectedWallet == w.id,
                      onClick = { walletMap[sid] = w.id },
                      label = { Text(w.name) },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
