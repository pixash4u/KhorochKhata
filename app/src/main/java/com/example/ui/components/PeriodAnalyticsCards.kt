package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.util.BengaliFormatters
import com.example.util.PeriodComparisonResult
import com.example.util.YearlyPeriodBarPoint
import kotlin.math.abs

@Composable
fun PeriodComparisonCard(
  comparison: PeriodComparisonResult?,
  hideBalance: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  Card(
    modifier = modifier.fillMaxWidth().testTag("period_comparison_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = strings.comparisonCardTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (comparison == null) {
        Text(
          text = strings.noPreviousPeriodForComparison,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Text(
          text = "${comparison.previous.label} → ${comparison.current.label}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ComparisonDeltaTile(
            label = strings.expenseLegendLabel,
            deltaAmount = comparison.spentDelta,
            deltaPercent = comparison.spentDeltaPercent,
            positiveIsGood = false,
            hideBalance = hideBalance,
            modifier = Modifier.weight(1f),
          )
          ComparisonDeltaTile(
            label = strings.incomeLegendLabel,
            deltaAmount = comparison.incomeDelta,
            deltaPercent = comparison.incomeDeltaPercent,
            positiveIsGood = true,
            hideBalance = hideBalance,
            modifier = Modifier.weight(1f),
          )
          ComparisonDeltaTile(
            label = strings.monthlySavingsLabel,
            deltaAmount = comparison.savingsDelta,
            deltaPercent = comparison.savingsDeltaPercent,
            positiveIsGood = true,
            hideBalance = hideBalance,
            modifier = Modifier.weight(1f),
          )
        }

        val inc = comparison.biggestIncrease
        val dec = comparison.biggestDecrease
        if (inc != null || dec != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (inc != null) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = semantic.unneededContent,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      "${strings.biggestIncreaseLabel} ${inc.categoryName} (+${BengaliFormatters.formatTakaMasked(inc.deltaAmount, hideBalance, language = lang)})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              if (dec != null) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                    contentDescription = null,
                    tint = semantic.neededContent,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      "${strings.biggestDecreaseLabel} ${dec.categoryName} (-${BengaliFormatters.formatTakaMasked(abs(dec.deltaAmount), hideBalance, language = lang)})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        val topCategoryDiffs = comparison.categoryDiffs.take(6)
        if (topCategoryDiffs.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            topCategoryDiffs.forEach { diff ->
              val catColor = Color(diff.colorHex)
              val isIncrease = diff.deltaAmount > 0.0
              val isDecrease = diff.deltaAmount < 0.0
              val diffColor =
                when {
                  isIncrease -> semantic.unneededContent
                  isDecrease -> semantic.neededContent
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
              val arrowPrefix =
                when {
                  isIncrease -> "↑ "
                  isDecrease -> "↓ "
                  else -> ""
                }
              val pctPart =
                diff.deltaPercent?.let {
                  val sign = if (it > 0) "+" else ""
                  " ($sign${BengaliFormatters.formatInt(it, lang)}%)"
                } ?: ""

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(28.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(catColor.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = CategoryIconCatalog.resolveIcon(diff.iconKey),
                    contentDescription = diff.categoryName,
                    tint = catColor,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Text(
                  text = diff.categoryName,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text =
                    "$arrowPrefix${BengaliFormatters.formatTakaMasked(abs(diff.deltaAmount), hideBalance, language = lang)}$pctPart",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = diffColor,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ComparisonDeltaTile(
  label: String,
  deltaAmount: Double,
  deltaPercent: Int?,
  positiveIsGood: Boolean,
  hideBalance: Boolean,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  val isPositive = deltaAmount > 0.0
  val isZero = deltaAmount == 0.0
  val tint =
    when {
      isZero -> MaterialTheme.colorScheme.onSurfaceVariant
      (isPositive && positiveIsGood) || (!isPositive && !positiveIsGood) -> semantic.neededContent
      else -> semantic.unneededContent
    }
  val arrow =
    when {
      deltaAmount > 0.0 -> "↑ "
      deltaAmount < 0.0 -> "↓ "
      else -> ""
    }
  val amtText =
    BengaliFormatters.formatTakaMasked(abs(deltaAmount), hideBalance, language = lang)
  val pctText =
    deltaPercent?.let { "${if (it > 0) "+" else ""}${BengaliFormatters.formatInt(it, lang)}%" } ?: "—"

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "$arrow$amtText",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = pctText,
        style = MaterialTheme.typography.labelSmall,
        color = tint,
      )
    }
  }
}

@Composable
fun LocalInsightsCard(
  insights: List<String>,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current

  Card(
    modifier = modifier.fillMaxWidth().testTag("local_insights_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lightbulb,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.insightsCardTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (insights.isEmpty()) {
        Text(
          text = strings.noEnoughDataForInsights,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        insights.take(5).forEach { line ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.padding(top = 6.dp)
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
            Text(
              text = line,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun YearlyGroupedChartCard(
  points: List<YearlyPeriodBarPoint>,
  hideBalance: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current

  val maxAmount =
    remember(points) {
      points.maxOfOrNull { maxOf(it.income, it.expense, abs(it.savings)) } ?: 0.0
    }
  var selectedIndex by remember(points) {
    mutableIntStateOf((points.lastIndex).coerceAtLeast(0))
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("yearly_grouped_chart_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.yearlyIncomeVsExpenseTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LegendDotItem(strings.incomeLegendLabel, semantic.neededContent)
        LegendDotItem(strings.expenseLegendLabel, semantic.unneededContent)
        LegendDotItem(strings.monthlySavingsLabel, MaterialTheme.colorScheme.primary)
      }

      if (points.isEmpty()) {
        Text(
          text = strings.yearlyEmptyTitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val selected = points.getOrNull(selectedIndex)
        if (selected != null) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = selected.fullLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text =
                    "${strings.incomeLegendLabel}: ${BengaliFormatters.formatTakaMasked(selected.income, hideBalance, language = lang)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = semantic.neededContent,
                )
                Text(
                  text =
                    "${strings.expenseLegendLabel}: ${BengaliFormatters.formatTakaMasked(selected.expense, hideBalance, language = lang)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = semantic.unneededContent,
                )
                Text(
                  text =
                    "${strings.monthlySavingsLabel}: ${BengaliFormatters.formatTakaMasked(selected.savings, hideBalance, language = lang)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (selected.savings < 0.0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        val incomeColor = semantic.neededContent
        val expenseColor = semantic.unneededContent
        val savingsLineColor = MaterialTheme.colorScheme.primary
        val emptyColor = MaterialTheme.colorScheme.surfaceVariant
        val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(180.dp)
              .pointerInput(points) {
                detectTapGestures { offset ->
                  val count = points.size
                  if (count > 0 && size.width > 0) {
                    val slotW = size.width.toFloat() / count
                    selectedIndex = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                  }
                }
              }
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val count = points.size
            if (count == 0) return@Canvas
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceIn(4.dp.toPx(), 16.dp.toPx())
            val gap = (barW * 0.25f).coerceAtLeast(1.5.dp.toPx())
            val chartH = size.height - 8.dp.toPx()

            val linePath = Path()
            points.forEachIndexed { idx, pt ->
              val slotLeft = idx * slotW
              if (idx == selectedIndex) {
                drawRoundRect(
                  color = highlightBg,
                  topLeft = Offset(slotLeft + 1.dp.toPx(), 0f),
                  size = Size((slotW - 2.dp.toPx()).coerceAtLeast(1f), size.height),
                  cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
              }

              val pairWidth = barW * 2f + gap
              val pairLeft = slotLeft + (slotW - pairWidth) / 2f

              val incRatio =
                if (maxAmount > 0.0) (pt.income / maxAmount).toFloat().coerceIn(0f, 1f) else 0f
              val expRatio =
                if (maxAmount > 0.0) (pt.expense / maxAmount).toFloat().coerceIn(0f, 1f) else 0f

              val incH =
                if (pt.income > 0.0) (incRatio * chartH).coerceAtLeast(5.dp.toPx()) else 3.dp.toPx()
              val expH =
                if (pt.expense > 0.0) (expRatio * chartH).coerceAtLeast(5.dp.toPx()) else 3.dp.toPx()

              drawRoundRect(
                color = if (pt.income > 0.0) incomeColor else emptyColor,
                topLeft = Offset(pairLeft, size.height - incH),
                size = Size(barW, incH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
              )
              drawRoundRect(
                color = if (pt.expense > 0.0) expenseColor else emptyColor,
                topLeft = Offset(pairLeft + barW + gap, size.height - expH),
                size = Size(barW, expH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
              )

              // Savings trend point
              val savClamped = pt.savings.coerceAtLeast(0.0)
              val savRatio =
                if (maxAmount > 0.0) (savClamped / maxAmount).toFloat().coerceIn(0f, 1f) else 0f
              val ptX = slotLeft + slotW / 2f
              val ptY = size.height - (savRatio * chartH).coerceAtLeast(4.dp.toPx())
              if (idx == 0) linePath.moveTo(ptX, ptY) else linePath.lineTo(ptX, ptY)
            }

            if (points.size >= 2 && maxAmount > 0.0) {
              drawPath(
                path = linePath,
                color = savingsLineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
          points.forEachIndexed { idx, pt ->
            Text(
              text = pt.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
              color =
                if (idx == selectedIndex) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDotItem(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
