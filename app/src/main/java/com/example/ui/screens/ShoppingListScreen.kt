package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.ShoppingItemEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.util.BengaliFormatters

@Composable
fun ShoppingListScreen(
  uiState: ExpenseTrackerUiState,
  onAddShoppingItem: () -> Unit,
  onToggleBought: (ShoppingItemEntity) -> Unit,
  onEditItem: (ShoppingItemEntity) -> Unit,
  onDeleteItem: (ShoppingItemEntity) -> Unit,
  onClearBoughtItems: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "shopping_summary") {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("shopping_summary_card"),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.shoppingTitle,
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text =
                    "${strings.pendingCountLabel} ${BengaliFormatters.formatInt(uiState.shoppingPending.size, lang)} • ${strings.estimatedLabel} ${BengaliFormatters.formatTaka(uiState.shoppingPendingEstimatedTotal, language = lang)}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
              }
              Icon(
                imageVector = Icons.Rounded.ShoppingCart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(34.dp),
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
              onClick = onAddShoppingItem,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_shopping_item_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.addShoppingItemButton,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      item(key = "shopping_tip") {
        Text(
          text = strings.shoppingTip,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      if (uiState.shoppingPending.isEmpty() && uiState.shoppingBought.isEmpty()) {
        item(key = "empty_shopping") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              ),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ShoppingCart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = strings.emptyShoppingTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = strings.emptyShoppingDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      items(items = uiState.shoppingPending, key = { "pending_${it.id}" }) { item ->
        ShoppingItemCard(
          item = item,
          categories = uiState.categories,
          onToggleBought = { onToggleBought(item) },
          onEdit = { onEditItem(item) },
          onDelete = { onDeleteItem(item) },
        )
      }

      if (uiState.shoppingBought.isNotEmpty()) {
        item(key = "bought_header") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                "${strings.boughtSectionLabel} (${BengaliFormatters.formatInt(uiState.shoppingBought.size, lang)})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = onClearBoughtItems,
              modifier = Modifier.testTag("clear_bought_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.clearAllBought)
            }
          }
        }

        items(items = uiState.shoppingBought, key = { "bought_${it.id}" }) { item ->
          ShoppingItemCard(
            item = item,
            categories = uiState.categories,
            onToggleBought = { onToggleBought(item) },
            onEdit = { onEditItem(item) },
            onDelete = { onDeleteItem(item) },
          )
        }
      }
    }
  }
}

@Composable
private fun ShoppingItemCard(
  item: ShoppingItemEntity,
  categories: List<CategoryItem>,
  onToggleBought: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val category =
    categories.firstOrNull { it.key == item.category } ?: CategoryCatalog.resolve(item.category)

  Card(
    onClick = onToggleBought,
    modifier = Modifier.fillMaxWidth().testTag("shopping_item_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (item.isBought) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (item.isBought) 0.dp else 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onToggleBought,
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("toggle_bought_${item.id}"),
      ) {
        Icon(
          imageVector =
            if (item.isBought) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (item.isBought) strings.markUnboughtCd else strings.markBoughtCd,
          tint =
            if (item.isBought) semantic.neededContent else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleMedium,
          color =
            if (item.isBought) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
          textDecoration = if (item.isBought) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            color = category.accentColor.copy(alpha = 0.14f),
            shape = CircleShape,
          ) {
            Text(
              text = category.label(lang),
              style = MaterialTheme.typography.labelSmall,
              color = category.accentColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          if (item.place.isNotBlank()) {
            Text(
              text = item.place,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (item.isBought) {
            Surface(
              color = semantic.neededContainer,
              shape = CircleShape,
            ) {
              Text(
                text = strings.addedToExpenseBadge,
                style = MaterialTheme.typography.labelSmall,
                color = semantic.neededContent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = BengaliFormatters.formatTaka(item.estimatedPrice, language = lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color =
            if (item.isBought) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!item.isBought) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().size(38.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = strings.editAction,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          IconButton(
            onClick = onDelete,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .size(38.dp)
                .testTag("delete_shopping_${item.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = strings.deleteAction,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
