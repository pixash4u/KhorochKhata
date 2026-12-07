package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.ExpenseEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.util.BengaliFormatters

@Composable
fun ExpenseRowCard(
  expense: ExpenseEntity,
  categories: List<CategoryItem> = emptyList(),
  showFullDate: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
  asGroupedRow: Boolean = false,
  showDivider: Boolean = false,
  hideBalance: Boolean = false,
  shopName: String? = null,
) {
  val category =
    CategoryCatalog.resolveForExpense(expense.categoryId, expense.category, categories)
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val necessityText = if (expense.isNeeded) strings.neededLabel else strings.unneededLabel
  val hasItemName = expense.itemName.isNotBlank()
  val primaryTitle =
    when {
      hasItemName -> expense.itemName
      expense.place.isNotBlank() -> expense.place
      expense.note.isNotBlank() -> expense.note
      else -> category.label(lang)
    }

  val subtitleParts = buildList {
    add(category.label(lang))
    add(necessityText)
    if (!shopName.isNullOrBlank()) {
      add(shopName)
    }
    if (showFullDate) {
      add(BengaliFormatters.formatBengaliShortDate(expense.dateIso, lang))
    }
  }
  val subtitleText = subtitleParts.joinToString(" · ")

  val rowContent: @Composable () -> Unit = {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .then(
              if (asGroupedRow) {
                Modifier.clickable(onClick = onEdit).testTag("expense_card_${expense.id}")
              } else {
                Modifier
              }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(category.accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = category.icon,
            contentDescription = category.label(lang),
            tint = category.accentColor,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = primaryTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (expense.isCreditPurchase) {
              val semantic = com.example.ui.theme.LocalSemanticColors.current
              Surface(
                color = semantic.warningContainer,
                shape = CircleShape,
                modifier = Modifier.testTag("credit_badge_${expense.id}"),
              ) {
                Text(
                  text = strings.onCreditBadgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = semantic.warningContent,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            if (expense.isAutoCreated) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.testTag("auto_created_badge_${expense.id}"),
              ) {
                Text(
                  text = strings.autoCreatedBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            if (expense.receiptPhotos.isNotEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                shape = CircleShape,
                modifier = Modifier.testTag("receipt_photo_badge_${expense.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = strings.receiptPhotosButton,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(12.dp),
                  )
                  if (expense.receiptPhotos.size > 1) {
                    Text(
                      text = BengaliFormatters.formatInt(expense.receiptPhotos.size, lang),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }
            }
          }
          Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (hasItemName && expense.place.isNotBlank()) {
            Text(
              text = expense.place,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = BengaliFormatters.formatTakaMasked(expense.amount, hideBalance, language = lang),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onEdit,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .size(40.dp)
                  .testTag("edit_expense_${expense.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = strings.editAction,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = onDelete,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .size(40.dp)
                  .testTag("delete_expense_${expense.id}"),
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

      if (showDivider) {
        HorizontalDivider(
          color = MaterialTheme.colorScheme.outlineVariant,
          thickness = 0.8.dp,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }

  if (asGroupedRow) {
    Box(modifier = modifier.fillMaxWidth()) { rowContent() }
  } else {
    Card(
      onClick = onEdit,
      modifier = modifier.fillMaxWidth().testTag("expense_card_${expense.id}"),
      shape = RoundedCornerShape(20.dp),
      colors =
        CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
      rowContent()
    }
  }
}
