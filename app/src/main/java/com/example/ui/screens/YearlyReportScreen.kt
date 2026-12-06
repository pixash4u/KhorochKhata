package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryIconCatalog
import com.example.ui.components.YearlyGroupedChartCard
import com.example.ui.components.YearlyPdfDialog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ExpenseTrackerUiState
import com.example.ui.viewmodel.PdfReportUiState
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearlyReportScreen(
  uiState: ExpenseTrackerUiState,
  yearlyPdfState: PdfReportUiState,
  onNavigateBack: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onGenerateYearlyPdf: () -> Unit,
  onResetYearlyPdfState: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val summary = uiState.yearlyReportSummary
  val hideBalance = uiState.isBalanceHidden
  val context = LocalContext.current
  var showPdfDialog by rememberSaveable { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = strings.yearlyReportTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("yearly_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd)
          }
        },
        actions = {
          IconButton(
            onClick = onToggleBalanceHidden,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = strings.hideBalanceCd,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "yearly_summary_card") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth().testTag("yearly_summary_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = strings.yearlyAvgSummaryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              if (summary.rangeLabel.isNotBlank()) {
                Text(
                  text = summary.rangeLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                YearlyStatBox(
                  label = strings.incomeLegendLabel,
                  totalText = BengaliFormatters.formatTakaMasked(summary.totalIncome, hideBalance, language = lang),
                  avgText =
                    "${strings.avgPrefix} ${BengaliFormatters.formatTakaMasked(summary.avgIncomePerPeriod, hideBalance, language = lang)}",
                  tint = semantic.neededContent,
                  modifier = Modifier.weight(1f),
                )
                YearlyStatBox(
                  label = strings.expenseLegendLabel,
                  totalText = BengaliFormatters.formatTakaMasked(summary.totalExpense, hideBalance, language = lang),
                  avgText =
                    "${strings.avgPrefix} ${BengaliFormatters.formatTakaMasked(summary.avgExpensePerPeriod, hideBalance, language = lang)}",
                  tint = semantic.unneededContent,
                  modifier = Modifier.weight(1f),
                )
                YearlyStatBox(
                  label = strings.monthlySavingsLabel,
                  totalText = BengaliFormatters.formatTakaMasked(summary.totalSavings, hideBalance, language = lang),
                  avgText =
                    "${strings.avgPrefix} ${BengaliFormatters.formatTakaMasked(summary.avgSavingsPerPeriod, hideBalance, language = lang)}",
                  tint =
                    if (summary.totalSavings < 0.0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        item(key = "yearly_pdf_button") {
          FilledTonalButton(
            onClick = {
              onResetYearlyPdfState()
              onGenerateYearlyPdf()
              showPdfDialog = true
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("yearly_pdf_button"),
          ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.yearlyPdfButton, fontWeight = FontWeight.Bold)
          }
        }

        item(key = "yearly_grouped_chart") {
          YearlyGroupedChartCard(
            points = summary.periodPoints,
            hideBalance = hideBalance,
          )
        }

        item(key = "yearly_category_share") {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = strings.yearlyCategoryShareTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )

              if (summary.topCategories.isEmpty()) {
                Text(
                  text = strings.yearlyEmptyTitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                summary.topCategories.forEach { item ->
                  val catColor = Color(item.colorHex)
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                          imageVector = CategoryIconCatalog.resolveIcon(item.iconKey),
                          contentDescription = item.categoryName,
                          tint = catColor,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                      Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text = BengaliFormatters.formatPercentBengali(item.sharePercent, lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = BengaliFormatters.formatTakaMasked(item.totalAmount, hideBalance, language = lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    LinearProgressIndicator(
                      progress = { item.sharePercent.coerceIn(0f, 1f) },
                      modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                      color = catColor,
                      trackColor = MaterialTheme.colorScheme.surfaceVariant,
                      strokeCap = StrokeCap.Round,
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

  if (showPdfDialog) {
    YearlyPdfDialog(
      pdfState = yearlyPdfState,
      onRetry = onGenerateYearlyPdf,
      onResetState = onResetYearlyPdfState,
      onSuppressNextAutoLock = onSuppressNextAutoLock,
      onNotifyMessage = onNotifyMessage,
      onDismiss = { showPdfDialog = false },
    )
  }
}

@Composable
private fun YearlyStatBox(
  label: String,
  totalText: String,
  avgText: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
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
      )
      Text(
        text = totalText,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = avgText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
