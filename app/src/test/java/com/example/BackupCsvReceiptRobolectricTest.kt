package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.BackupJsonCodec
import com.example.data.CategoryCatalog
import com.example.data.DraftDateMode
import com.example.data.DriveOfflineException
import com.example.data.ExpenseCategory
import com.example.data.ExpenseDraft
import com.example.data.ExpenseDraftCodec
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.GoogleDriveBackupManager
import com.example.data.IncomeCategory
import com.example.data.IncomeEntity
import com.example.data.PeriodEntity
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ReceiptPhotoAttachmentCodec
import com.example.ui.theme.AppLanguage
import com.example.util.CsvDateFormatOption
import com.example.util.CsvDelimiterOption
import com.example.util.CsvExporter
import com.example.util.CsvImportOptions
import com.example.util.CsvImporter
import com.example.util.MonthlyPdfGenerator
import com.example.util.MonthlyPdfReportInput
import com.example.util.ReceiptPhotoStorage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupCsvReceiptRobolectricTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: ExpenseRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    ReceiptPhotoStorage.clearAllReceiptPhotos(context)
    database =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = ExpenseRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
    ReceiptPhotoStorage.clearAllReceiptPhotos(context)
  }

  @Test
  fun `migration 14 to 15 adds receiptPhotosJson and importBatchId without data loss`() {
    val dbName = "migration_14_15_test_${UUID.randomUUID()}.db"
    val dbFile = context.getDatabasePath(dbName)
    dbFile.parentFile?.mkdirs()

    val v14 =
      SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    v14.version = 14
    v14.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `expenses` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        `amount` REAL NOT NULL,
        `itemName` TEXT NOT NULL,
        `category` TEXT NOT NULL,
        `categoryId` INTEGER NOT NULL DEFAULT 0,
        `place` TEXT NOT NULL,
        `note` TEXT NOT NULL,
        `dateIso` TEXT NOT NULL,
        `yearMonth` TEXT NOT NULL,
        `isNeeded` INTEGER NOT NULL,
        `createdAt` INTEGER NOT NULL,
        `isAutoCreated` INTEGER NOT NULL DEFAULT 0,
        `recurringRuleId` INTEGER
      )
      """.trimIndent()
    )
    v14.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `income` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        `amount` REAL NOT NULL,
        `sourceName` TEXT NOT NULL,
        `category` TEXT NOT NULL,
        `categoryId` INTEGER NOT NULL DEFAULT 0,
        `note` TEXT NOT NULL,
        `dateIso` TEXT NOT NULL,
        `yearMonth` TEXT NOT NULL,
        `createdAt` INTEGER NOT NULL
      )
      """.trimIndent()
    )
    v14.execSQL(
      "INSERT INTO expenses (amount, itemName, category, categoryId, place, note, dateIso, yearMonth, isNeeded, createdAt) " +
        "VALUES (250.0, 'বাজার', 'GROCERIES', 0, 'স্বপ্ন', '', '2026-11-10', '2026-11', 1, 1000)"
    )
    v14.execSQL(
      "INSERT INTO income (amount, sourceName, category, categoryId, note, dateIso, yearMonth, createdAt) " +
        "VALUES (40000.0, 'বেতন', 'SALARY', 0, '', '2026-11-01', '2026-11', 900)"
    )
    v14.close()

    val migratedDb =
      FrameworkSQLiteOpenHelperFactory()
        .create(
          androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(
              object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(15) {
                override fun onCreate(db: SupportSQLiteDatabase) {}

                override fun onUpgrade(
                  db: SupportSQLiteDatabase,
                  oldVersion: Int,
                  newVersion: Int,
                ) {
                  AppDatabase.MIGRATION_14_15.migrate(db)
                }
              }
            )
            .build()
        )
        .writableDatabase

    migratedDb.query("SELECT itemName, receiptPhotosJson, importBatchId FROM expenses").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("বাজার", c.getString(0))
      assertEquals("", c.getString(1))
      assertTrue(c.isNull(2))
    }
    migratedDb.query("SELECT sourceName, importBatchId FROM income").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("বেতন", c.getString(0))
      assertTrue(c.isNull(1))
    }
    migratedDb.close()
    dbFile.delete()
  }

  @Test
  fun `drive backup manager enforces appData scope backup json filename 3 versions and network msg`() {
    assertEquals("https://www.googleapis.com/auth/drive.appdata", GoogleDriveBackupManager.DRIVE_APPDATA_SCOPE)
    assertEquals("backup.json", GoogleDriveBackupManager.BACKUP_FILE_NAME)
    assertEquals(3, GoogleDriveBackupManager.MAX_BACKUP_VERSIONS)
    assertTrue(GoogleDriveBackupManager.isNetworkFailure(DriveOfflineException("No internet")))
  }

  @Test
  fun `csv exporter to importer roundtrip supports bom semicolon quotes bengali digits duplicates and undo`() =
    runTest {
      repository.ensureCategoriesSeeded()
      val expCats =
        repository.getAllCategoriesSnapshot().filter { !it.isIncome }.map(CategoryCatalog::fromEntity)
      val incCats =
        repository.getAllCategoriesSnapshot().filter { it.isIncome }.map(CategoryCatalog::fromEntity)

      // Existing open period starting 2026-12-01
      database.periodDao().insertPeriod(
        PeriodEntity(
          startDate = "2026-12-01",
          endDate = "",
          budget = 25000.0,
          closedAt = null,
        )
      )

      // Export via CsvExporter and roundtrip via CsvImporter
      val sampleExp =
        ExpenseEntity(
          amount = 340.0,
          itemName = "ডিম, \"দেশি\"",
          category = ExpenseCategory.GROCERIES.name,
          place = "কাঁচাবাজার",
          note = "সকাল",
          dateIso = "2026-12-02",
          yearMonth = "2026-12",
          isNeeded = true,
        )
      val sampleInc =
        IncomeEntity(
          amount = 50000.0,
          sourceName = "মাসিক বেতন",
          category = IncomeCategory.SALARY.legacyKey,
          note = "",
          dateIso = "2026-12-01",
          yearMonth = "2026-12",
        )
      val exportedCsv =
        CsvExporter.exportExpensesToCsv(
          expenses = listOf(sampleExp),
          language = AppLanguage.BENGALI,
          categories = expCats + incCats,
          incomes = listOf(sampleInc),
        )

      val doc1 = CsvImporter.parseRawCsv(exportedCsv.toByteArray(Charsets.UTF_8))
      val mappings1 = CsvImporter.detectHeaderMappings(doc1.headers, hasHeaderRow = true)
      val plan1 =
        CsvImporter.buildImportPlan(
          doc = doc1,
          mappings = mappings1,
          options = CsvImportOptions(),
          expenseCategories = expCats,
          incomeCategories = incCats,
          existingDuplicateKeys = emptySet(),
          language = AppLanguage.BENGALI,
        )
      assertEquals(1, plan1.expensesToInsert.size)
      assertEquals(1, plan1.incomesToInsert.size)
      assertEquals("ডিম, \"দেশি\"", plan1.expensesToInsert.first().itemName)

      // Semicolon + Bengali digits + older period backfill + new category + duplicate skip
      val rawSemicolonCsv =
        "\uFEFFতারিখ;খরচের নাম;ক্যাটাগরি;টাকা;নোট\n" +
          "১৫-১১-২০২৬;\"নতুন; বই\";বইপত্র;৳১,২০০;নোট১\n" +
          "15-11-2026;\"নতুন; বই\";বইপত্র;1200;ডুপ্লিকেট\n" +
          "খরচ;খারাপ নাম;;অবৈধ;\n"

      val doc2 =
        CsvImporter.parseRawCsv(
          rawSemicolonCsv.toByteArray(Charsets.UTF_8),
          delimiterOption = CsvDelimiterOption.AUTO,
          hasHeaderRow = true,
        )
      assertEquals(';', doc2.detectedDelimiter)
      val mappings2 = CsvImporter.detectHeaderMappings(doc2.headers, hasHeaderRow = true)
      val plan2 =
        CsvImporter.buildImportPlan(
          doc = doc2,
          mappings = mappings2,
          options =
            CsvImportOptions(
              dateFormat = CsvDateFormatOption.AUTO,
              parseBengaliDigitsAndCurrency = true,
              createMissingCategories = true,
              skipDuplicates = true,
            ),
          expenseCategories = expCats,
          incomeCategories = incCats,
          existingDuplicateKeys = emptySet(),
          language = AppLanguage.BENGALI,
        )
      assertEquals(3, plan2.totalRows)
      assertEquals(1, plan2.invalidCount)
      assertEquals(1, plan2.duplicateCount)
      assertEquals(1, plan2.willImportCount)
      assertEquals(1, plan2.newCategories.size)
      assertEquals(1200.0, plan2.expensesToInsert.first().amount, 0.01)
      assertEquals("2026-11-15", plan2.expensesToInsert.first().dateIso)

      val batchId = "csv_test_batch"
      val res =
        repository.importCsvBatchTransaction(
          batchId = batchId,
          expensesToInsert = plan2.expensesToInsert,
          incomesToInsert = plan2.incomesToInsert,
          newCategories = plan2.newCategories,
          defaultFallbackBudget = 20000.0,
        )
      assertEquals(1, res.expensesInserted)
      assertEquals(1, res.categoriesCreated)
      assertEquals(1, res.periodsBackfilled)
      assertEquals(1, repository.observeAllExpenses().first().size)

      // 1-tap Undo deletes the imported batch cleanly
      val deleted = repository.undoCsvImportBatchTransaction(batchId)
      assertEquals(1, deleted)
      assertEquals(0, repository.observeAllExpenses().first().size)
    }

  @Test
  fun `receipt photos compress to max 1280px, roundtrip zip backup, draft json, and pdf`() =
    runTest {
      // Create a large test JPEG (2000x1000) in cacheDir
      val tempLarge = File(context.cacheDir, "large_test_receipt.jpg")
      val bmp = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
      FileOutputStream(tempLarge).use { fos ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
      }
      bmp.recycle()

      val attachment = ReceiptPhotoStorage.importFromFile(context, tempLarge, deleteSourceAfter = true)
      assertNotNull(attachment)
      attachment!!
      assertFalse(tempLarge.exists())

      val fullFile = File(attachment.photoPath)
      val thumbFile = File(attachment.thumbPath)
      assertTrue(fullFile.exists() && fullFile.length() > 0L)
      assertTrue(thumbFile.exists() && thumbFile.length() > 0L)

      val fullBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(fullFile.absolutePath, fullBounds)
      assertTrue(max(fullBounds.outWidth, fullBounds.outHeight) <= 1280)

      val thumbBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(thumbFile.absolutePath, thumbBounds)
      assertTrue(max(thumbBounds.outWidth, thumbBounds.outHeight) <= 240)

      // ExpenseDraft serialization preserves receiptPhotos
      val draft =
        ExpenseDraft(
          amountText = "450",
          categoryKey = ExpenseCategory.GROCERIES.name,
          itemName = "সবজি",
          dateMode = DraftDateMode.TODAY,
          dateIso = "2026-12-06",
          receiptPhotos = listOf(attachment),
        )
      val decodedDraft = ExpenseDraftCodec.decode(ExpenseDraftCodec.encode(draft))
      assertNotNull(decodedDraft)
      assertEquals(1, decodedDraft!!.receiptPhotos.size)
      assertEquals(attachment.fileName, decodedDraft.receiptPhotos.first().fileName)

      // Save expense + export ZIP backup + wipe local files + extract ZIP backup
      val exp =
        ExpenseEntity(
          amount = 450.0,
          itemName = "সবজি",
          category = ExpenseCategory.GROCERIES.name,
          place = "বাজার",
          note = "",
          dateIso = "2026-12-06",
          yearMonth = "2026-12",
          isNeeded = true,
          receiptPhotosJson = ReceiptPhotoAttachmentCodec.encodeList(listOf(attachment)),
        )
      repository.saveExpense(exp)
      val savedExpenses = repository.observeAllExpenses().first()
      val backupJson = repository.exportBackupJson("2026-12-06")

      val zipBytes =
        ByteArrayOutputStream().use { bos ->
          ReceiptPhotoStorage.writeBackupZip(context, backupJson, savedExpenses, bos)
          bos.toByteArray()
        }
      assertTrue(ReceiptPhotoStorage.isZipStream(zipBytes))

      ReceiptPhotoStorage.clearAllReceiptPhotos(context)
      assertFalse(fullFile.exists())

      val extractedJson = ReceiptPhotoStorage.extractBackupFromZipOrJson(context, zipBytes).getOrThrow()
      val payload = BackupJsonCodec.decode(extractedJson).getOrThrow()
      assertEquals(1, payload.expenses.size)
      assertTrue(File(ReceiptPhotoStorage.receiptPhotosDir(context), attachment.fileName).exists())

      // Plan and render PDF pages with receipt photos thumbnail grid
      val pdfInput =
        MonthlyPdfReportInput(
          yearMonth = "2026-12",
          profileName = "Test",
          generatedDateIso = "2026-12-06",
          language = AppLanguage.BENGALI,
          monthlyTotal = 450.0,
          monthlyNeededTotal = 450.0,
          monthlyUnneededTotal = 0.0,
          monthlyBudget = null,
          dailyAvg = 75.0,
          totalEntries = 1,
          categories = CategoryCatalog.defaultEntities().map(CategoryCatalog::fromEntity),
          categorySummaries = emptyList(),
          dailyPoints = emptyList(),
          topItems = emptyList(),
          topPlaces = emptyList(),
          expenses = savedExpenses,
          includeFullExpenseList = true,
          incomes = emptyList(),
          includeReceiptPhotos = true,
        )
      val plans = MonthlyPdfGenerator.buildPagePlans(context, pdfInput)
      assertTrue(plans.isNotEmpty())
      val pageBitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
      val pageCanvas = android.graphics.Canvas(pageBitmap)
      plans.forEachIndexed { idx, plan ->
        MonthlyPdfGenerator.renderPlanToCanvas(
          context = context,
          canvas = pageCanvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = plans.size,
          language = AppLanguage.BENGALI,
        )
      }
      pageBitmap.recycle()
    }
}
