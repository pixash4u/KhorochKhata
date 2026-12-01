package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.CategoryCatalog
import com.example.data.CustomCategoryConfig
import com.example.data.ExpenseEntity
import com.example.ui.theme.AppLanguage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object CsvExporter {

  fun exportExpensesToCsv(
    expenses: List<ExpenseEntity>,
    language: AppLanguage,
    customCategories: List<CustomCategoryConfig> = emptyList(),
  ): String {
    val sb = StringBuilder()
    sb.append('\uFEFF')
    if (language == AppLanguage.ENGLISH) {
      sb.appendLine("Date,Expense Name,Category,Place / Route,Type,Amount (BDT),Note")
    } else {
      sb.appendLine("তারিখ,খরচের নাম,ক্যাটাগরি,দোকান / জায়গা,ধরন,টাকা (৳),নোট")
    }

    expenses.forEach { exp ->
      val catLabel = CategoryCatalog.resolve(exp.category, customCategories).label(language)
      val typeLabel =
        if (language == AppLanguage.ENGLISH) {
          if (exp.isNeeded) "Needed" else "Not Needed"
        } else {
          if (exp.isNeeded) "প্রয়োজনীয়" else "অপ্রয়োজনীয়"
        }
      val amountStr =
        if (exp.amount % 1.0 == 0.0) exp.amount.toLong().toString() else exp.amount.toString()

      val row =
        listOf(
            exp.dateIso,
            exp.itemName,
            catLabel,
            exp.place,
            typeLabel,
            amountStr,
            exp.note,
          )
          .joinToString(",") { escapeCsvCell(it) }
      sb.appendLine(row)
    }
    return sb.toString()
  }

  private fun escapeCsvCell(raw: String): String {
    val cleaned = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
    val needsQuotes =
      cleaned.contains(',') || cleaned.contains('"') || cleaned.startsWith(' ') || cleaned.endsWith(' ')
    return if (needsQuotes) {
      "\"${cleaned.replace("\"", "\"\"")}\""
    } else {
      cleaned
    }
  }
}

object AvatarStorageHelper {
  private const val AVATAR_FILE_NAME = "profile_avatar.jpg"

  fun savePickedAvatar(context: Context, uri: Uri): String? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = 512
        var sampleSize = 1
        while (
          boundsOpts.outWidth / sampleSize > maxDim * 2 ||
            boundsOpts.outHeight / sampleSize > maxDim * 2
        ) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          } ?: return null

        val scaled = scaleBitmapDown(decoded, maxDim)
        if (scaled !== decoded) {
          decoded.recycle()
        }

        val outFile = File(context.filesDir, AVATAR_FILE_NAME)
        FileOutputStream(outFile).use { fos ->
          scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
          fos.flush()
        }
        scaled.recycle()
        outFile.absolutePath
      }
      .getOrNull()
  }

  fun encodeAvatarToBase64(path: String?): String? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val scaled = scaleBitmapDown(bitmap, 256)
        if (scaled !== bitmap) {
          bitmap.recycle()
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, baos)
        scaled.recycle()
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
      }
      .getOrNull()
  }

  fun restoreAvatarFromBase64(context: Context, base64: String?): String? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val outFile = File(context.filesDir, AVATAR_FILE_NAME)
        FileOutputStream(outFile).use { fos ->
          decoded.compress(Bitmap.CompressFormat.JPEG, 85, fos)
          fos.flush()
        }
        decoded.recycle()
        outFile.absolutePath
      }
      .getOrNull()
  }

  fun deleteLocalAvatar(context: Context, path: String?) {
    runCatching {
      if (!path.isNullOrBlank()) {
        File(path).delete()
      }
      File(context.filesDir, AVATAR_FILE_NAME).delete()
    }
  }

  private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = kotlin.math.min(maxDim.toFloat() / w.toFloat(), maxDim.toFloat() / h.toFloat())
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}
