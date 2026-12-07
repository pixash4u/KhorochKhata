package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.DebtEntity
import com.example.data.ExpenseEntity
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ReceiptPhotoAttachmentCodec
import com.example.data.ShopEntity
import com.example.ui.theme.AppLanguage
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

object ReceiptPhotoStorage {
  const val MAX_PHOTOS_PER_EXPENSE = 3
  private const val RECEIPT_PHOTOS_DIR = "receipt_photos"
  private const val CAMERA_TEMP_DIR = "camera_temp"
  private const val MAX_LONG_EDGE_PX = 1280
  private const val THUMB_LONG_EDGE_PX = 240
  private const val JPEG_QUALITY = 80
  private const val ZIP_BACKUP_JSON_NAME = "backup.json"

  fun receiptPhotosDir(context: Context): File =
    File(context.filesDir, RECEIPT_PHOTOS_DIR).apply { mkdirs() }

  fun cameraTempDir(context: Context): File =
    File(context.cacheDir, CAMERA_TEMP_DIR).apply { mkdirs() }

  fun createCameraTempUri(context: Context): Pair<File, Uri> {
    val dir = cameraTempDir(context)
    val file =
      File(dir, "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return file to uri
  }

  fun shareUriForPhoto(context: Context, attachment: ReceiptPhotoAttachment): Uri? {
    val file = resolveExistingPhotoFile(context, attachment) ?: return null
    val photosRoot = receiptPhotosDir(context).canonicalFile
    val canonical = file.canonicalFile
    val targetFile =
      if (canonical.path.startsWith(photosRoot.path)) {
        canonical
      } else {
        val copy = File(cameraTempDir(context), file.name)
        runCatching { file.copyTo(copy, overwrite = true) }.getOrNull() ?: return null
        copy
      }
    return runCatching {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
    }.getOrNull()
  }

  fun resolveExistingPhotoFile(context: Context, attachment: ReceiptPhotoAttachment): File? {
    if (attachment.photoPath.isNotBlank()) {
      val direct = File(attachment.photoPath)
      if (direct.exists() && direct.length() > 0L) return direct
    }
    if (attachment.fileName.isNotBlank()) {
      val inDir = File(receiptPhotosDir(context), attachment.fileName)
      if (inDir.exists() && inDir.length() > 0L) return inDir
    }
    return null
  }

  fun resolveExistingThumbFile(context: Context, attachment: ReceiptPhotoAttachment): File? {
    if (attachment.thumbPath.isNotBlank()) {
      val direct = File(attachment.thumbPath)
      if (direct.exists() && direct.length() > 0L) return direct
    }
    if (attachment.fileName.isNotBlank()) {
      val thumbName = thumbFileNameFor(attachment.fileName)
      val thumbInDir = File(receiptPhotosDir(context), thumbName)
      if (thumbInDir.exists() && thumbInDir.length() > 0L) return thumbInDir
    }
    return resolveExistingPhotoFile(context, attachment)
  }

  fun thumbFileNameFor(fileName: String): String {
    val dotIdx = fileName.lastIndexOf('.')
    val base = if (dotIdx > 0) fileName.substring(0, dotIdx) else fileName
    return if (base.endsWith("_thumb")) "$base.jpg" else "${base}_thumb.jpg"
  }

  fun importAndCompressUri(context: Context, uri: Uri): ReceiptPhotoAttachment? {
    return runCatching {
        val orientation =
          runCatching {
              context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                  ExifInterface.TAG_ORIENTATION,
                  ExifInterface.ORIENTATION_NORMAL,
                )
              }
            }
            .getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > MAX_LONG_EDGE_PX * 2) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          } ?: return null

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        val fullScaled = scaleDownLongEdge(oriented, MAX_LONG_EDGE_PX)
        if (fullScaled !== oriented) oriented.recycle()

        val id = "rcpt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val fileName = "$id.jpg"
        val thumbName = "${id}_thumb.jpg"
        val dir = receiptPhotosDir(context)
        val photoFile = File(dir, fileName)
        val thumbFile = File(dir, thumbName)

        FileOutputStream(photoFile).use { fos ->
          fullScaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
          fos.flush()
        }

        val thumbBitmap = scaleDownLongEdge(fullScaled, THUMB_LONG_EDGE_PX)
        FileOutputStream(thumbFile).use { fos ->
          thumbBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
          fos.flush()
        }
        if (thumbBitmap !== fullScaled) thumbBitmap.recycle()
        fullScaled.recycle()

        ReceiptPhotoAttachment(
          photoPath = photoFile.absolutePath,
          thumbPath = thumbFile.absolutePath,
          fileName = fileName,
        )
      }
      .getOrNull()
  }

  fun importFromFile(
    context: Context,
    sourceFile: File,
    deleteSourceAfter: Boolean = false,
  ): ReceiptPhotoAttachment? {
    return try {
      if (!sourceFile.exists() || sourceFile.length() == 0L) return null
      importAndCompressUri(context, Uri.fromFile(sourceFile))
    } finally {
      if (deleteSourceAfter) {
        runCatching { sourceFile.delete() }
      }
    }
  }

  fun ensureThumbnailForLocalPhoto(context: Context, photoFile: File, thumbFile: File) {
    if (!photoFile.exists() || thumbFile.exists()) return
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(photoFile.absolutePath, bounds)
      var sample = 1
      while (max(bounds.outWidth / sample, bounds.outHeight / sample) > THUMB_LONG_EDGE_PX * 2) {
        sample *= 2
      }
      val decoded =
        BitmapFactory.decodeFile(
          photoFile.absolutePath,
          BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return
      val scaled = scaleDownLongEdge(decoded, THUMB_LONG_EDGE_PX)
      if (scaled !== decoded) decoded.recycle()
      FileOutputStream(thumbFile).use { fos ->
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
        fos.flush()
      }
      scaled.recycle()
    }
  }

  fun rebindAttachmentsToLocalDir(context: Context, rawPhotosJson: String): String {
    val parsed = ReceiptPhotoAttachmentCodec.decodeList(rawPhotosJson)
    if (parsed.isEmpty()) return ""
    val dir = receiptPhotosDir(context)
    val rebound =
      parsed.map { item ->
        val safeName = File(item.fileName.ifBlank { item.photoPath }).name
        val photoFile = File(dir, safeName)
        val thumbName = thumbFileNameFor(safeName)
        val thumbFile = File(dir, thumbName)
        if (photoFile.exists() && !thumbFile.exists()) {
          ensureThumbnailForLocalPhoto(context, photoFile, thumbFile)
        }
        ReceiptPhotoAttachment(
          photoPath = photoFile.absolutePath,
          thumbPath = thumbFile.absolutePath,
          fileName = safeName,
        )
      }
    return ReceiptPhotoAttachmentCodec.encodeList(rebound)
  }

  fun deleteAttachmentFiles(attachment: ReceiptPhotoAttachment) {
    runCatching {
      if (attachment.photoPath.isNotBlank()) File(attachment.photoPath).delete()
      if (attachment.thumbPath.isNotBlank()) File(attachment.thumbPath).delete()
    }
  }

  fun deleteAttachments(attachments: List<ReceiptPhotoAttachment>) {
    attachments.forEach(::deleteAttachmentFiles)
  }

  fun clearAllReceiptPhotos(context: Context) {
    runCatching {
      receiptPhotosDir(context).listFiles()?.forEach { it.delete() }
      cameraTempDir(context).listFiles()?.forEach { it.delete() }
    }
  }

  fun calculateReceiptPhotosSizeBytes(context: Context): Long {
    val dir = File(context.filesDir, RECEIPT_PHOTOS_DIR)
    if (!dir.exists()) return 0L
    return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
  }

  fun formatStorageSize(bytes: Long, language: AppLanguage): String {
    if (bytes <= 0L) {
      return if (language == AppLanguage.ENGLISH) "0 KB" else "০ KB"
    }
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
      val rounded = kb.toInt().coerceAtLeast(1)
      "${BengaliFormatters.formatInt(rounded, language)} KB"
    } else {
      val mb = kb / 1024.0
      val formatted = String.format(Locale.US, "%.1f", mb)
      "${BengaliFormatters.formatDigits(formatted, language)} MB"
    }
  }

  fun writeBackupZip(
    context: Context,
    jsonContent: String,
    expenses: List<ExpenseEntity>,
    outputStream: OutputStream,
    debts: List<DebtEntity> = emptyList(),
    shops: List<ShopEntity> = emptyList(),
  ) {
    val addedNames = hashSetOf<String>()
    ZipOutputStream(outputStream.buffered()).use { zos ->
      zos.putNextEntry(ZipEntry(ZIP_BACKUP_JSON_NAME))
      zos.write(jsonContent.toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      val allAttachments =
        expenses.flatMap { it.receiptPhotos } +
          debts.flatMap { it.photos } +
          shops.flatMap { it.photos }
      allAttachments.forEach { attachment ->
        val photoFile = resolveExistingPhotoFile(context, attachment)
        val safePhotoName = File(attachment.fileName.ifBlank { photoFile?.name.orEmpty() }).name
        if (photoFile != null && photoFile.exists() && safePhotoName.isNotBlank() &&
          addedNames.add(safePhotoName)
        ) {
          zos.putNextEntry(ZipEntry("$RECEIPT_PHOTOS_DIR/$safePhotoName"))
          photoFile.inputStream().use { it.copyTo(zos) }
          zos.closeEntry()
        }
        val thumbFile = resolveExistingThumbFile(context, attachment)
        val thumbName = thumbFileNameFor(safePhotoName)
        if (thumbFile != null && thumbFile.exists() && thumbFile != photoFile &&
          addedNames.add(thumbName)
        ) {
          zos.putNextEntry(ZipEntry("$RECEIPT_PHOTOS_DIR/$thumbName"))
          thumbFile.inputStream().use { it.copyTo(zos) }
          zos.closeEntry()
        }
      }
      zos.flush()
    }
  }

  fun isZipStream(bytes: ByteArray): Boolean {
    return bytes.size >= 4 &&
      bytes[0] == 0x50.toByte() &&
      bytes[1] == 0x4B.toByte() &&
      bytes[2] == 0x03.toByte() &&
      bytes[3] == 0x04.toByte()
  }

  fun extractBackupFromZipOrJson(context: Context, bytes: ByteArray): Result<String> {
    if (!isZipStream(bytes)) {
      return runCatching { bytes.toString(Charsets.UTF_8) }
    }
    return runCatching {
      val targetDir = receiptPhotosDir(context)
      var foundJson: String? = null
      val extractedPhotos = mutableListOf<File>()

      ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          if (!entry.isDirectory) {
            val rawName = entry.name.replace('\\', '/')
            val baseName = File(rawName).name
            val isJsonEntry =
              rawName == ZIP_BACKUP_JSON_NAME ||
                (!rawName.contains('/') && rawName.endsWith(".json", ignoreCase = true))
            val isPhotoEntry =
              rawName.startsWith("$RECEIPT_PHOTOS_DIR/") &&
                baseName.isNotBlank() &&
                !baseName.contains("..") &&
                (baseName.endsWith(".jpg", ignoreCase = true) ||
                  baseName.endsWith(".jpeg", ignoreCase = true) ||
                  baseName.endsWith(".png", ignoreCase = true) ||
                  baseName.endsWith(".webp", ignoreCase = true))

            if (isJsonEntry && (foundJson == null || rawName == ZIP_BACKUP_JSON_NAME)) {
              foundJson = zis.readBytes().toString(Charsets.UTF_8)
            } else if (isPhotoEntry) {
              val dest = File(targetDir, baseName)
              if (dest.canonicalPath.startsWith(targetDir.canonicalPath)) {
                FileOutputStream(dest).use { fos ->
                  zis.copyTo(fos)
                  fos.flush()
                }
                if (!baseName.endsWith("_thumb.jpg", ignoreCase = true)) {
                  extractedPhotos.add(dest)
                }
              }
            }
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }

      extractedPhotos.forEach { photo ->
        val thumb = File(targetDir, thumbFileNameFor(photo.name))
        if (!thumb.exists()) {
          ensureThumbnailForLocalPhoto(context, photo, thumb)
        }
      }

      foundJson ?: throw IllegalArgumentException("ZIP ফাইলের ভেতরে backup.json পাওয়া যায়নি")
    }
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.preScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.preScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleDownLongEdge(bitmap: Bitmap, maxLongEdge: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    val longest = max(w, h)
    if (longest <= maxLongEdge || longest <= 0) return bitmap
    val ratio = min(maxLongEdge.toFloat() / w.toFloat(), maxLongEdge.toFloat() / h.toFloat())
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}
