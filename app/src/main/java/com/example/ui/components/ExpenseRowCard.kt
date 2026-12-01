package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ui.theme.LocalSemanticColors
import com.example.util.BengaliFormatters

@Composable
fun ExpenseRowCard(
  expense: ExpenseEntity,
  categories: List<CategoryItem> = emptyList(),
  showFullDate: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val category =
    categories.firstOrNull { it.key == expense.category }
      ?: CategoryCatalog.resolve(expense.category)
  val semantic = LocalSemanticColors.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  val necessityContainer =
    if (expense.isNeeded) semantic.neededContainer else semantic.unneededContainer
  val necessityContent =
    if (expense.isNeeded) semantic.neededContent else semantic.unneededContent
  val necessityText = if (expense.isNeeded) strings.neededLabel else strings.unneededLabel

  val hasItemName = expense.itemName.isNotBlank()
  val primaryTitle =
    when {
      hasItemName -> expense.itemName
      expense.place.isNotBlank() -> expense.place
      expense.note.isNotBlank() -> expense.note
      else -> category.label(lang)
    }

  Card(
    onClick = onEdit,
    modifier = modifier.fillMaxWidth().testTag("expense_card_${expense.id}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(category.accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = category.icon,
          contentDescription = category.label(lang),
          tint = category.accentColor,
          modifier = Modifier.size(26.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = primaryTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        val showPlaceInline = hasItemName && expense.place.isNotBlank()
        if (showPlaceInline || expense.note.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (showPlaceInline) {
              Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
              )
              val secondaryLine =
                if (expense.note.isNotBlank()) "${expense.place} • ${expense.note}"
                else expense.place
              Text(
                text = secondaryLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            } else if (expense.note.isNotBlank() && primaryTitle != expense.note) {
              Text(
                text = expense.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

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
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          Surface(
            color = necessityContainer,
            shape = CircleShape,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector =
                  if (expense.isNeeded) Icons.Rounded.CheckCircle
                  else Icons.Rounded.HighlightOff,
                contentDescription = null,
                tint = necessityContent,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = necessityText,
                style = MaterialTheme.typography.labelSmall,
                color = necessityContent,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          if (showFullDate) {
            Text(
              text = BengaliFormatters.formatBengaliShortDate(expense.dateIso, lang),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = BengaliFormatters.formatTaka(expense.amount, language = lang),
          style = MaterialTheme.typography.titleLarge,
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
              modifier = Modifier.size(19.dp),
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
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}
