package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.PdfReportUiState
import com.example.util.BengaliFormatters
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MonthlyPdfDialog(
  initialYearMonth: String,
  pdfState: PdfReportUiState,
  onGeneratePdf: (
    yearMonth: String,
    includeFullList: Boolean,
    includeReceiptPhotos: Boolean,
    includeAmarTakaSummary: Boolean,
  ) -> Unit,
  onResetState: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  onDismiss: () -> Unit,
  periodLabel: String? = null,
  onShiftPeriod: ((Int) -> Unit)? = null,
  canPrevPeriod: Boolean = true,
  canNextPeriod: Boolean = true,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var selectedMonth by remember(initialYearMonth) { mutableStateOf(initialYearMonth) }
  var includeFullList by remember { mutableStateOf(true) }
  var includeReceiptPhotos by remember { mutableStateOf(false) }
  var includeAmarTakaSummary by remember { mutableStateOf(true) }

  val readyFile = (pdfState as? PdfReportUiState.Ready)?.result?.file
  val readyFileName = (pdfState as? PdfReportUiState.Ready)?.result?.fileName ?: "KhorochKhata.pdf"

  val legacyCreateDocLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
      val sourceFile = readyFile
      if (uri != null && sourceFile != null && sourceFile.exists()) {
        scope.launch {
          val ok =
            withContext(Dispatchers.IO) {
              runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  sourceFile.inputStream().use { input -> input.copyTo(out) }
                  out.flush()
                } ?: error("Output stream null")
              }.isSuccess
            }
          onNotifyMessage(if (ok) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError)
        }
      }
    }

  Dialog(
    onDismissRequest = {
      onResetState()
      onDismiss()
    }
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth().testTag("monthly_pdf_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.generatePdfDialogTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = {
              onResetState()
              onDismiss()
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
          }
        }

        // Month picker row
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(
              onClick = {
                if (onShiftPeriod != null) {
                  onShiftPeriod(-1)
                } else {
                  selectedMonth = BengaliFormatters.shiftYearMonth(selectedMonth, -1)
                }
                if (pdfState !is PdfReportUiState.Idle) onResetState()
              },
              enabled = pdfState !is PdfReportUiState.Generating && (onShiftPeriod == null || canPrevPeriod),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_prev_month"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = strings.prevMonthCd,
              )
            }
            Text(
              text =
                periodLabel?.takeIf { it.isNotBlank() }
                  ?: BengaliFormatters.formatBengaliMonthYear(selectedMonth, lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
              textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(
              onClick = {
                if (onShiftPeriod != null) {
                  onShiftPeriod(1)
                } else {
                  selectedMonth = BengaliFormatters.shiftYearMonth(selectedMonth, 1)
                }
                if (pdfState !is PdfReportUiState.Idle) onResetState()
              },
              enabled = pdfState !is PdfReportUiState.Generating && (onShiftPeriod == null || canNextPeriod),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_next_month"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.nextMonthCd,
              )
            }
          }
        }

        // Include full expense list switch
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.includeFullExpenseListLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = includeFullList,
                onCheckedChange = {
                  includeFullList = it
                  if (pdfState !is PdfReportUiState.Idle) onResetState()
                },
                enabled = pdfState !is PdfReportUiState.Generating,
                modifier = Modifier.testTag("pdf_include_list_switch"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.includeReceiptPhotosPdfLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = includeReceiptPhotos,
                onCheckedChange = {
                  includeReceiptPhotos = it
                  if (pdfState !is PdfReportUiState.Idle) onResetState()
                },
                enabled = pdfState !is PdfReportUiState.Generating,
                modifier = Modifier.testTag("pdf_include_receipts_switch"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.includeAmarTakaPdfLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = includeAmarTakaSummary,
                onCheckedChange = {
                  includeAmarTakaSummary = it
                  if (pdfState !is PdfReportUiState.Idle) onResetState()
                },
                enabled = pdfState !is PdfReportUiState.Generating,
                modifier = Modifier.testTag("pdf_include_amar_taka_switch"),
              )
            }
          }
        }

        when (pdfState) {
          is PdfReportUiState.Idle -> {
            Button(
              onClick = {
                onGeneratePdf(
                  selectedMonth,
                  includeFullList,
                  includeReceiptPhotos,
                  includeAmarTakaSummary,
                )
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_pdf_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(text = strings.generatePdfButton, fontWeight = FontWeight.SemiBold)
            }
          }

          is PdfReportUiState.Generating -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = strings.generatingPdfLabel,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }

          is PdfReportUiState.Error -> {
            Text(
              text = pdfState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
            Button(
              onClick = {
                onGeneratePdf(
                  selectedMonth,
                  includeFullList,
                  includeReceiptPhotos,
                  includeAmarTakaSummary,
                )
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_pdf_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(strings.generatePdfButton)
            }
          }

          is PdfReportUiState.Ready -> {
            val result = pdfState.result
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.pdfReadyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text =
                      "${result.fileName} · ${BengaliFormatters.formatInt(result.pageCount, lang)}p",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  onSuppressNextAutoLock()
                  shareGeneratedPdf(context, result.file, strings.monthlyPdfTitle)
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("pdf_share_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.sharePdfButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }

              OutlinedButton(
                onClick = {
                  onSuppressNextAutoLock()
                  val opened = openGeneratedPdf(context, result.file)
                  if (!opened) {
                    onNotifyMessage(strings.pdfNoViewerError)
                  }
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("pdf_open_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.openPdfButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }

            Button(
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                  scope.launch {
                    val saved =
                      withContext(Dispatchers.IO) {
                        savePdfToDownloadsMediaStore(context, result.file, result.fileName)
                      }
                    onNotifyMessage(
                      if (saved) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError
                    )
                  }
                } else {
                  onSuppressNextAutoLock()
                  legacyCreateDocLauncher.launch(result.fileName)
                }
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pdf_download_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.saveToDownloadsButton, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(
            onClick = {
              onResetState()
              onDismiss()
            }
          ) {
            Text(strings.closeSheetCd)
          }
        }
      }
    }
  }
}

@Composable
fun YearlyPdfDialog(
  pdfState: PdfReportUiState,
  onRetry: () -> Unit,
  onResetState: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val readyFile = (pdfState as? PdfReportUiState.Ready)?.result?.file
  val legacyCreateDocLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
      val sourceFile = readyFile
      if (uri != null && sourceFile != null && sourceFile.exists()) {
        scope.launch {
          val ok =
            withContext(Dispatchers.IO) {
              runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  sourceFile.inputStream().use { input -> input.copyTo(out) }
                  out.flush()
                } ?: error("Output stream null")
              }.isSuccess
            }
          onNotifyMessage(if (ok) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError)
        }
      }
    }

  Dialog(
    onDismissRequest = {
      onResetState()
      onDismiss()
    }
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth().testTag("yearly_pdf_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.yearlyPdfButton,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = {
              onResetState()
              onDismiss()
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeSheetCd)
          }
        }

        when (pdfState) {
          is PdfReportUiState.Idle,
          is PdfReportUiState.Generating -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Text(text = strings.generatingPdfLabel, style = MaterialTheme.typography.bodyMedium)
            }
          }

          is PdfReportUiState.Error -> {
            Text(
              text = pdfState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
            Button(
              onClick = onRetry,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(strings.generatePdfButton)
            }
          }

          is PdfReportUiState.Ready -> {
            val result = pdfState.result
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.pdfReadyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "${result.fileName} · ${BengaliFormatters.formatInt(result.pageCount, lang)}p",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  onSuppressNextAutoLock()
                  shareGeneratedPdf(context, result.file, strings.yearlyPdfButton)
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("yearly_pdf_share_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.sharePdfButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }

              OutlinedButton(
                onClick = {
                  onSuppressNextAutoLock()
                  val opened = openGeneratedPdf(context, result.file)
                  if (!opened) onNotifyMessage(strings.pdfNoViewerError)
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("yearly_pdf_open_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.openPdfButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }

            Button(
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                  scope.launch {
                    val saved =
                      withContext(Dispatchers.IO) {
                        savePdfToDownloadsMediaStore(context, result.file, result.fileName)
                      }
                    onNotifyMessage(
                      if (saved) strings.pdfSavedToDownloadsMsg else strings.pdfSaveFailedError
                    )
                  }
                } else {
                  onSuppressNextAutoLock()
                  legacyCreateDocLauncher.launch(result.fileName)
                }
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("yearly_pdf_download_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.saveToDownloadsButton, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(
            onClick = {
              onResetState()
              onDismiss()
            }
          ) {
            Text(strings.closeSheetCd)
          }
        }
      }
    }
  }
}

internal fun pdfContentUri(context: Context, file: File): Uri =
  FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

internal fun shareGeneratedPdf(context: Context, file: File, chooserTitle: String) {
  runCatching {
    val uri = pdfContentUri(context, file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
  }
}

internal fun openGeneratedPdf(context: Context, file: File): Boolean {
  return runCatching {
      val uri = pdfContentUri(context, file)
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/pdf")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(intent)
      true
    }
    .getOrDefault(false)
}

internal fun savePdfToDownloadsMediaStore(
  context: Context,
  sourceFile: File,
  displayName: String,
): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !sourceFile.exists()) return false
  return runCatching {
      val resolver = context.contentResolver
      val values =
        ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, displayName)
          put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
          put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KhorochKhata")
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
      val uri =
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
      resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
        out.flush()
      } ?: return false
      values.clear()
      values.put(MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      true
    }
    .getOrDefault(false)
}
