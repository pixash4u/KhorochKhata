package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.CustomCategoryConfig
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.ExpenseEntity
import com.example.data.IncomeEntity
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsGoalTransactionEntity
import com.example.data.SavingsTxType
import com.example.data.ShopEntity
import com.example.data.ShopPaymentEntity
import com.example.data.CreditPurchaseEntity
import com.example.data.WalletEntity
import com.example.data.WalletTransferEntity
import com.example.ui.theme.AppLanguage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object CsvExporter {

  fun exportExpensesToCsv(
    expenses: List<ExpenseEntity>,
    language: AppLanguage,
    customCategories: List<CustomCategoryConfig> = emptyList(),
    incomes: List<IncomeEntity> = emptyList(),
    wallets: List<WalletEntity> = emptyList(),
    transfers: List<WalletTransferEntity> = emptyList(),
    savingsGoals: List<SavingsGoalEntity> = emptyList(),
    savingsTransactions: List<SavingsGoalTransactionEntity> = emptyList(),
    debts: List<DebtEntity> = emptyList(),
    debtPayments: List<DebtPaymentEntity> = emptyList(),
    shops: List<ShopEntity> = emptyList(),
    creditPurchases: List<CreditPurchaseEntity> = emptyList(),
    shopPayments: List<ShopPaymentEntity> = emptyList(),
  ): String {
    return exportExpensesToCsv(
      expenses = expenses,
      language = language,
      categories = CategoryCatalog.resolveAll(customCategories) +
        CategoryCatalog.defaultIncomeEntities().map { CategoryCatalog.fromEntity(it) },
      incomes = incomes,
      wallets = wallets,
      transfers = transfers,
      savingsGoals = savingsGoals,
      savingsTransactions = savingsTransactions,
      debts = debts,
      debtPayments = debtPayments,
      shops = shops,
      creditPurchases = creditPurchases,
      shopPayments = shopPayments,
    )
  }

  @JvmName("exportExpensesToCsvWithCategories")
  fun exportExpensesToCsv(
    expenses: List<ExpenseEntity>,
    language: AppLanguage,
    categories: List<CategoryItem>,
    incomes: List<IncomeEntity> = emptyList(),
    wallets: List<WalletEntity> = emptyList(),
    transfers: List<WalletTransferEntity> = emptyList(),
    savingsGoals: List<SavingsGoalEntity> = emptyList(),
    savingsTransactions: List<SavingsGoalTransactionEntity> = emptyList(),
    debts: List<DebtEntity> = emptyList(),
    debtPayments: List<DebtPaymentEntity> = emptyList(),
    shops: List<ShopEntity> = emptyList(),
    creditPurchases: List<CreditPurchaseEntity> = emptyList(),
    shopPayments: List<ShopPaymentEntity> = emptyList(),
  ): String {
    val walletNames = wallets.associate { it.id to it.name }
    val defaultWalletName =
      wallets.firstOrNull { it.id == WalletEntity.DEFAULT_WALLET_ID }?.name
        ?: if (language == AppLanguage.ENGLISH) "Cash" else "নগদ"

    fun formatNum(value: Double): String =
      if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    val sb = StringBuilder()
    sb.append('\uFEFF')
    if (language == AppLanguage.ENGLISH) {
      sb.appendLine("Date,Expense Name,Category,Place / Route,Type,Amount (BDT),Note,Wallet,On Credit")
    } else {
      sb.appendLine("তারিখ,খরচের নাম,ক্যাটাগরি,দোকান / জায়গা,ধরন,টাকা (৳),নোট,ওয়ালেট,বাকিতে")
    }

    expenses.forEach { exp ->
      val catLabel =
        CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, categories).label(language)
      val typeLabel =
        if (language == AppLanguage.ENGLISH) {
          if (exp.isNeeded) "Needed" else "Not Needed"
        } else {
          if (exp.isNeeded) "প্রয়োজনীয়" else "অপ্রয়োজনীয়"
        }
      val walletLabel = walletNames[exp.walletId] ?: defaultWalletName
      val creditLabel =
        if (exp.isCreditPurchase) {
          if (language == AppLanguage.ENGLISH) "Credit" else "বাকিতে"
        } else {
          if (language == AppLanguage.ENGLISH) "Cash" else "নগদ"
        }

      val row =
        listOf(
            exp.dateIso,
            exp.itemName,
            catLabel,
            exp.place,
            typeLabel,
            formatNum(exp.amount),
            exp.note,
            walletLabel,
            creditLabel,
          )
          .joinToString(",") { escapeCsvCell(it) }
      sb.appendLine(row)
    }

    incomes.forEach { inc ->
      val catLabel =
        CategoryCatalog.resolveForIncome(inc.categoryId, inc.category, categories).label(language)
      val entryTypeLabel = if (language == AppLanguage.ENGLISH) "Income" else "আয়"
      val walletLabel = walletNames[inc.walletId] ?: defaultWalletName

      val row =
        listOf(
            inc.dateIso,
            inc.sourceName,
            catLabel,
            "",
            entryTypeLabel,
            formatNum(inc.amount),
            inc.note,
            walletLabel,
            "",
          )
          .joinToString(",") { escapeCsvCell(it) }
      sb.appendLine(row)
    }

    if (transfers.isNotEmpty()) {
      sb.appendLine()
      if (language == AppLanguage.ENGLISH) {
        sb.appendLine("--- Wallet Transfers ---")
        sb.appendLine("Date,From Wallet,To Wallet,Amount (BDT),Fee (BDT),Note")
      } else {
        sb.appendLine("--- ওয়ালেট ট্রান্সফার ---")
        sb.appendLine("তারিখ,যে ওয়ালেট থেকে,যে ওয়ালেটে,টাকা (৳),চার্জ/ফি (৳),নোট")
      }
      transfers.forEach { tr ->
        val fromName = walletNames[tr.fromWalletId] ?: defaultWalletName
        val toName = walletNames[tr.toWalletId] ?: defaultWalletName
        sb.appendLine(
          listOf(
              tr.dateIso,
              fromName,
              toName,
              formatNum(tr.amount),
              formatNum(tr.fee),
              tr.note,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
    }

    if (savingsGoals.isNotEmpty() || savingsTransactions.isNotEmpty()) {
      val goalNames = savingsGoals.associate { it.id to it.name }
      sb.appendLine()
      if (language == AppLanguage.ENGLISH) {
        sb.appendLine("--- Savings Goals & Transactions ---")
        sb.appendLine("Date,Goal,Type,Amount (BDT),Wallet,Target (BDT),Note")
      } else {
        sb.appendLine("--- সঞ্চয় লক্ষ্য ও লেনদেন ---")
        sb.appendLine("তারিখ,লক্ষ্য,ধরন,টাকা (৳),ওয়ালেট,লক্ষ্যমাত্রা (৳),নোট")
      }
      val goalMap = savingsGoals.associateBy { it.id }
      savingsTransactions.forEach { tx ->
        val goal = goalMap[tx.goalId]
        val kind =
          if (tx.txType == SavingsTxType.DEPOSIT) {
            if (language == AppLanguage.ENGLISH) "Deposit" else "জমা"
          } else {
            if (language == AppLanguage.ENGLISH) "Withdraw" else "তোলা"
          }
        sb.appendLine(
          listOf(
              tx.dateIso,
              goalNames[tx.goalId] ?: "",
              kind,
              formatNum(tx.amount),
              walletNames[tx.walletId] ?: defaultWalletName,
              goal?.let { formatNum(it.targetAmount) } ?: "",
              tx.note,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
    }

    if (debts.isNotEmpty() || debtPayments.isNotEmpty()) {
      sb.appendLine()
      if (language == AppLanguage.ENGLISH) {
        sb.appendLine("--- Debt Ledger ---")
        sb.appendLine("Date,Person,Type,Amount (BDT),Wallet,Due Date,Settled,Note")
      } else {
        sb.appendLine("--- ধার-দেনা খাতা ---")
        sb.appendLine("তারিখ,ব্যক্তি,ধরন,টাকা (৳),ওয়ালেট,পরিশোধের তারিখ,নিষ্পত্তি,নোট")
      }
      val debtMap = debts.associateBy { it.id }
      debts.forEach { d ->
        val kind =
          if (d.debtType == DebtType.LENT) {
            if (language == AppLanguage.ENGLISH) "Lent" else "আমি দিয়েছি"
          } else {
            if (language == AppLanguage.ENGLISH) "Borrowed" else "আমি নিয়েছি"
          }
        val settledLabel =
          if (d.isSettled) {
            if (language == AppLanguage.ENGLISH) "Settled" else "হ্যাঁ"
          } else {
            if (language == AppLanguage.ENGLISH) "Pending" else "বকেয়া"
          }
        sb.appendLine(
          listOf(
              d.dateIso,
              d.personName,
              kind,
              formatNum(d.amount),
              walletNames[d.walletId] ?: defaultWalletName,
              d.dueDateIso.orEmpty(),
              settledLabel,
              d.note,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
      debtPayments.forEach { p ->
        val parent = debtMap[p.debtId]
        val kind = if (language == AppLanguage.ENGLISH) "Repayment" else "পরিশোধ"
        sb.appendLine(
          listOf(
              p.dateIso,
              parent?.personName.orEmpty(),
              kind,
              formatNum(p.amount),
              walletNames[p.walletId] ?: defaultWalletName,
              "",
              "",
              p.note,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
    }

    if (shops.isNotEmpty() || creditPurchases.isNotEmpty() || shopPayments.isNotEmpty()) {
      val shopMap = shops.associateBy { it.id }
      val expenseMap = expenses.associateBy { it.id }
      val purchasedByShop =
        creditPurchases.groupBy { it.shopId }.mapValues { (_, list) ->
          list.sumOf { expenseMap[it.expenseId]?.amount ?: 0.0 }
        }
      val paidByShop =
        shopPayments.groupBy { it.shopId }.mapValues { (_, list) ->
          list.sumOf { it.amount }
        }
      sb.appendLine()
      if (language == AppLanguage.ENGLISH) {
        sb.appendLine("--- Shop Credit Ledger ---")
        sb.appendLine("Shop,Type,Entry,Date,Amount (BDT),Owed (BDT),Wallet,Note")
      } else {
        sb.appendLine("--- দোকান বাকি খাতা ---")
        sb.appendLine("দোকান,ধরন,এন্ট্রি,তারিখ,টাকা (৳),মোট বাকি (৳),ওয়ালেট,নোট")
      }
      shops.forEach { s ->
        val totalP = purchasedByShop[s.id] ?: 0.0
        val totalPay = paidByShop[s.id] ?: 0.0
        val owed = (totalP - totalPay).coerceAtLeast(0.0)
        sb.appendLine(
          listOf(
              s.name,
              s.shopTypeEnum.displayName(language == AppLanguage.ENGLISH),
              if (language == AppLanguage.ENGLISH) "Shop Balance" else "দোকানের বাকি",
              "",
              formatNum(totalP),
              formatNum(owed),
              "",
              s.notes,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
      shopPayments.forEach { sp ->
        val shop = shopMap[sp.shopId]
        sb.appendLine(
          listOf(
              shop?.name.orEmpty(),
              shop?.shopTypeEnum?.displayName(language == AppLanguage.ENGLISH).orEmpty(),
              if (language == AppLanguage.ENGLISH) "Payment" else "পরিশোধ",
              sp.dateIso,
              formatNum(sp.amount),
              "",
              walletNames[sp.walletId] ?: defaultWalletName,
              sp.note,
            )
            .joinToString(",") { escapeCsvCell(it) }
        )
      }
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
