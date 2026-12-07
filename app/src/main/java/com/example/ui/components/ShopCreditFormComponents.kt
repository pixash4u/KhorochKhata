package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.data.CreditPurchaseItemDraft
import com.example.data.ShopEntity
import com.example.data.ShopType
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.util.BengaliFormatters

internal fun shopTypeIcon(type: ShopType): androidx.compose.ui.graphics.vector.ImageVector =
  when (type) {
    ShopType.GROCERY -> CategoryIconCatalog.resolveIcon("cart")
    ShopType.PHARMACY -> CategoryIconCatalog.resolveIcon("medical")
    ShopType.VEGETABLE -> CategoryIconCatalog.resolveIcon("eco")
    ShopType.OTHER -> CategoryIconCatalog.resolveIcon("store")
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreditPurchaseFormSection(
  isCreditPurchase: Boolean,
  onToggleCredit: (Boolean) -> Unit,
  shops: List<ShopEntity>,
  selectedShopId: Long?,
  showShopError: Boolean,
  onSelectShop: (ShopEntity) -> Unit,
  onOpenNewShopDialog: () -> Unit,
  creditItems: List<CreditPurchaseItemDraft>,
  itemSuggestions: List<String>,
  onCreditItemsChange: (List<CreditPurchaseItemDraft>) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  Surface(
    color =
      if (isCreditPurchase) semantic.warningContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    border =
      if (isCreditPurchase) BorderStroke(1.dp, semantic.warningContent.copy(alpha = 0.35f))
      else null,
    modifier = Modifier.fillMaxWidth().testTag("credit_purchase_section"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
            imageVector = Icons.Rounded.Storefront,
            contentDescription = null,
            tint = if (isCreditPurchase) semantic.warningContent else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = strings.onCreditSwitchLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Switch(
          checked = isCreditPurchase,
          onCheckedChange = onToggleCredit,
          modifier = Modifier.testTag("credit_purchase_switch"),
        )
      }

      if (isCreditPurchase) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color =
            if (showShopError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            else Color.Transparent,
          border =
            if (showShopError) BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
            else null,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = if (showShopError) Modifier.padding(8.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = strings.shopPickerLabel,
              style = MaterialTheme.typography.labelLarge,
              color =
                if (showShopError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              shops.forEach { shop ->
                val selected = selectedShopId == shop.id
                FilterChip(
                  selected = selected,
                  onClick = { onSelectShop(shop) },
                  leadingIcon = {
                    Icon(
                      imageVector = shopTypeIcon(shop.shopTypeEnum),
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(shop.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = semantic.warningContainer,
                      selectedLabelColor = semantic.warningContent,
                    ),
                  modifier = Modifier.testTag("credit_shop_chip_${shop.id}"),
                )
              }
              FilterChip(
                selected = false,
                onClick = onOpenNewShopDialog,
                label = { Text(strings.newShopInlineButton, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("credit_new_shop_chip"),
              )
            }
            if (showShopError) {
              Text(
                text = strings.creditShopRequiredError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("credit_shop_error_text"),
              )
            }
          }
        }

        // Optional itemized breakdown
        Text(
          text = strings.creditItemsSectionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )

        creditItems.forEachIndexed { index, item ->
          CreditItemEditorRow(
            index = index,
            item = item,
            itemSuggestions = itemSuggestions,
            lang = lang,
            onUpdate = { updated ->
              val mutable = creditItems.toMutableList()
              mutable[index] = updated
              onCreditItemsChange(mutable)
            },
            onRemove = {
              val mutable = creditItems.toMutableList()
              mutable.removeAt(index)
              onCreditItemsChange(mutable)
            },
          )
        }

        OutlinedButton(
          onClick = { onCreditItemsChange(creditItems + CreditPurchaseItemDraft()) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("add_credit_item_row_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.addCreditItemRowLabel)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreditItemEditorRow(
  index: Int,
  item: CreditPurchaseItemDraft,
  itemSuggestions: List<String>,
  lang: AppLanguage,
  onUpdate: (CreditPurchaseItemDraft) -> Unit,
  onRemove: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val matchingSuggestions =
    remember(item.itemName, itemSuggestions) {
      val q = item.itemName.trim()
      if (q.isEmpty()) itemSuggestions.take(4)
      else itemSuggestions.filter { it.contains(q, ignoreCase = true) && !it.equals(q, true) }.take(4)
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("credit_item_row_$index"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedTextField(
          value = item.itemName,
          onValueChange = { onUpdate(item.copy(itemName = it)) },
          placeholder = { Text(strings.creditItemNamePlaceholder) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.weight(1f).testTag("credit_item_name_$index"),
        )
        IconButton(
          onClick = onRemove,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("remove_credit_item_$index"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = strings.deleteAction,
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      if (matchingSuggestions.isNotEmpty() && item.itemName.isBlank()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          matchingSuggestions.forEach { sugg ->
            FilterChip(
              selected = false,
              onClick = { onUpdate(item.copy(itemName = sugg)) },
              label = { Text(sugg, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = item.quantityText,
          onValueChange = {
            onUpdate(item.copy(quantityText = BengaliFormatters.sanitizeNumericInput(it)))
          },
          label = { Text(strings.creditItemQtyLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
          modifier = Modifier.weight(0.9f).testTag("credit_item_qty_$index"),
        )
        OutlinedTextField(
          value = item.unitPriceText,
          onValueChange = {
            onUpdate(item.copy(unitPriceText = BengaliFormatters.sanitizeNumericInput(it)))
          },
          label = { Text(strings.creditItemUnitPriceLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
          modifier = Modifier.weight(1.1f).testTag("credit_item_price_$index"),
        )
        item.computedLineTotal()?.let { total ->
          Text(
            text = BengaliFormatters.formatTaka(total, language = lang),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddShopDialog(
  onDismiss: () -> Unit,
  onCreateShop: (name: String, type: ShopType, phone: String, creditLimit: Double?) -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val isEn = lang == AppLanguage.ENGLISH

  var name by remember { mutableStateOf("") }
  var shopType by remember { mutableStateOf(ShopType.GROCERY) }
  var phone by remember { mutableStateOf("") }
  var limitText by remember { mutableStateOf("") }
  var nameError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.newShopTitle, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            nameError = false
          },
          label = { Text(strings.shopNameLabel) },
          placeholder = { Text(strings.shopNamePlaceholder) },
          isError = nameError,
          supportingText = if (nameError) { { Text(strings.shopNameError) } } else null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("quick_shop_name_input"),
        )
        Text(text = strings.shopTypeLabel, style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ShopType.entries.forEach { t ->
            FilterChip(
              selected = shopType == t,
              onClick = { shopType = t },
              leadingIcon = {
                Icon(shopTypeIcon(t), contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(t.displayName(isEn)) },
              modifier = Modifier.testTag("quick_shop_type_${t.key}"),
            )
          }
        }
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.shopPhoneLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("quick_shop_phone_input"),
        )
        OutlinedTextField(
          value = limitText,
          onValueChange = { limitText = BengaliFormatters.sanitizeNumericInput(it) },
          label = { Text(strings.shopCreditLimitLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("quick_shop_limit_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) {
            nameError = true
          } else {
            val limit = BengaliFormatters.parseAmountInput(limitText)?.takeIf { it > 0.0 }
            onCreateShop(name.trim(), shopType, phone.trim(), limit)
          }
        },
        modifier = Modifier.testTag("quick_shop_save_button"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
    },
  )
}
