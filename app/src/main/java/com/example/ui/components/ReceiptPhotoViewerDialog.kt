package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ReceiptPhotoAttachment
import com.example.ui.theme.LocalAppStrings
import com.example.util.ReceiptPhotoStorage

@Composable
fun ReceiptPhotoViewerDialog(
  attachment: ReceiptPhotoAttachment,
  onDismiss: () -> Unit,
  onDelete: (() -> Unit)? = null,
  onSuppressNextAutoLock: () -> Unit = {},
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current

  val photoFile =
    remember(attachment.photoPath, attachment.fileName) {
      ReceiptPhotoStorage.resolveExistingPhotoFile(context, attachment)
    }

  var scale by remember(attachment.photoPath) { mutableFloatStateOf(1f) }
  var offset by remember(attachment.photoPath) { mutableStateOf(Offset.Zero) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(attachment.photoPath) {
              detectTransformGestures { _, pan, zoom, _ ->
                val newScale = (scale * zoom).coerceIn(1f, 4f)
                scale = newScale
                if (newScale <= 1.01f) {
                  offset = Offset.Zero
                } else {
                  offset =
                    Offset(
                      x = (offset.x + pan.x).coerceIn(-800f, 800f),
                      y = (offset.y + pan.y).coerceIn(-1000f, 1000f),
                    )
                }
              }
            }
            .pointerInput(attachment.photoPath) {
              detectTapGestures(
                onDoubleTap = {
                  if (scale > 1.2f) {
                    scale = 1f
                    offset = Offset.Zero
                  } else {
                    scale = 2.2f
                  }
                }
              )
            },
        contentAlignment = Alignment.Center,
      ) {
        if (photoFile != null) {
          AsyncImage(
            model =
              ImageRequest.Builder(context)
                .data(photoFile)
                .crossfade(true)
                .build(),
            contentDescription = strings.receiptPhotoViewerTitle,
            contentScale = ContentScale.Fit,
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y,
                )
                .testTag("receipt_photo_viewer_image"),
          )
        } else {
          Text(
            text = strings.receiptPhotoViewerTitle,
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("receipt_viewer_close"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = strings.closeSheetCd,
              tint = Color.White,
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.receiptPhotoViewerTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (photoFile != null) {
            IconButton(
              onClick = {
                val shareUri = ReceiptPhotoStorage.shareUriForPhoto(context, attachment)
                if (shareUri != null) {
                  onSuppressNextAutoLock()
                  runCatching {
                    val intent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                    context.startActivity(
                      Intent.createChooser(intent, strings.receiptPhotoViewerTitle)
                    )
                  }
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("receipt_viewer_share"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = strings.receiptPhotoShareCd,
                tint = Color.White,
              )
            }
          }
          if (onDelete != null) {
            IconButton(
              onClick = { showDeleteConfirm = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("receipt_viewer_delete"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = strings.deleteAction,
                tint = Color(0xFFFF8A80),
              )
            }
          }
        }
      }
    }
  }

  if (showDeleteConfirm && onDelete != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(strings.receiptPhotoDeleteConfirmTitle) },
      text = { Text(strings.receiptPhotoDeleteConfirmMsg) },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("receipt_viewer_delete_confirm"),
        ) {
          Text(strings.confirmDeleteButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text(strings.cancelAction)
        }
      },
    )
  }
}
