package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.BackupJsonCodec
import com.example.data.CategoryCatalog
import com.example.data.CreditPurchaseItemEntity
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.IncomeCategory
import com.example.data.IncomeEntity
import com.example.data.PeriodEntity
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsGoalTransactionEntity
import com.example.data.SavingsTxType
import com.example.data.ShopEntity
import com.example.data.ShopPaymentEntity
import com.example.data.ShopType
import com.example.data.WalletEntity
import com.example.data.WalletType
import com.example.ui.theme.AppLanguage
import com.example.util.CsvExporter
import com.example.util.MoneyManagerEngine
import com.example.util.MonthlyPdfGenerator
import com.example.util.MonthlyPdfReportInput
import com.example.util.ShopLimitStatus
import com.example.util.ShopTimelineType
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmarTakaAndShopCreditRobolectricTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: ExpenseRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = ExpenseRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `migration 15 to 17 seeds default cash wallet preserves expenses and creates shop credit tables`() =
    runTest {
      val dbName = "migration_15_17_test_${UUID.randomUUID()}.db"
      val dbFile = context.getDatabasePath(dbName)
      dbFile.parentFile?.mkdirs()

      val v15 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
      try {
        v15.execSQL(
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
            `recurringRuleId` INTEGER,
            `receiptPhotosJson` TEXT NOT NULL DEFAULT '',
            `importBatchId` TEXT
          )
          """.trimIndent()
        )
        v15.execSQL(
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
            `createdAt` INTEGER NOT NULL,
            `importBatchId` TEXT
          )
          """.trimIndent()
        )
        v15.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `recurring_rules` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `itemName` TEXT NOT NULL,
            `amount` REAL NOT NULL,
            `category` TEXT NOT NULL,
            `categoryId` INTEGER NOT NULL DEFAULT 0,
            `place` TEXT NOT NULL,
            `isNeeded` INTEGER NOT NULL,
            `frequency` TEXT NOT NULL,
            `weekday` INTEGER NOT NULL,
            `dayOfMonth` INTEGER NOT NULL,
            `monthOfYear` INTEGER NOT NULL,
            `startDateIso` TEXT NOT NULL,
            `endDateIso` TEXT,
            `remindDaysBefore` INTEGER NOT NULL,
            `isPaused` INTEGER NOT NULL,
            `lastGeneratedDateIso` TEXT,
            `lastRemindedDateIso` TEXT,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        v15.execSQL(
          "INSERT INTO expenses (amount, itemName, category, categoryId, place, note, dateIso, yearMonth, isNeeded, createdAt) " +
            "VALUES (420.0, 'পুরনো বাজার', 'GROCERIES', 0, 'স্বপ্ন', '', '2026-11-15', '2026-11', 1, 1000)"
        )
        v15.execSQL(
          "INSERT INTO income (amount, sourceName, category, categoryId, note, dateIso, yearMonth, createdAt) " +
            "VALUES (30000.0, 'বেতন', 'SALARY', 0, '', '2026-11-05', '2026-11', 900)"
        )
        v15.version = 15
      } finally {
        v15.close()
      }

      val migratedDb =
        androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
          .create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
              .name(dbName)
              .callback(
                object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(17) {
                  override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}

                  override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                  ) {
                    if (oldVersion < 16) AppDatabase.MIGRATION_15_16.migrate(db)
                    if (oldVersion < 17) AppDatabase.MIGRATION_16_17.migrate(db)
                  }
                }
              )
              .build()
          )
          .writableDatabase
      try {
        migratedDb.query("SELECT id, name, isDefault FROM wallets WHERE id = 1").use { c ->
          assertTrue(c.moveToFirst())
          assertEquals("নগদ", c.getString(1))
          assertEquals(1, c.getInt(2))
        }

        migratedDb.query("SELECT itemName, walletId, isCreditPurchase FROM expenses").use { c ->
          assertTrue(c.moveToFirst())
          assertEquals("পুরনো বাজার", c.getString(0))
          assertEquals(WalletEntity.DEFAULT_WALLET_ID, c.getLong(1))
          assertEquals(0, c.getInt(2))
        }

        migratedDb.query("SELECT sourceName, walletId FROM income").use { c ->
          assertTrue(c.moveToFirst())
          assertEquals("বেতন", c.getString(0))
          assertEquals(WalletEntity.DEFAULT_WALLET_ID, c.getLong(1))
        }

        listOf(
            "wallets",
            "wallet_transfers",
            "savings_goals",
            "savings_goal_transactions",
            "debts",
            "debt_payments",
            "shops",
            "credit_purchases",
            "credit_purchase_items",
            "shop_payments",
          )
          .forEach { table ->
            migratedDb
              .query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
              .use { c -> assertEquals("Missing table $table", 1, c.count) }
          }
      } finally {
        migratedDb.close()
        dbFile.delete()
      }
    }

  @Test
  fun `wallet balance ignores credit expenses and accounts for transfers fees savings debts and shop payments`() =
    runTest {
      repository.ensureDefaultWalletSeeded()
      val bkashId =
        repository.saveWallet(
          WalletEntity(
            name = "বিকাশ",
            iconKey = "phone_android",
            colorHex = 0xFFD81B60L,
            type = WalletType.MOBILE_BANKING.key,
            openingBalance = 2000.0,
          )
        )

      val cashWallet = repository.getAllWalletsSnapshot().first { it.id == WalletEntity.DEFAULT_WALLET_ID }
      repository.saveWallet(cashWallet.copy(openingBalance = 1000.0))

      val shopId =
        repository.saveShop(
          ShopEntity(name = "রহিম স্টোর", type = ShopType.GROCERY.key, creditLimit = 5000.0)
        )

      // +10000 income to bKash (bKash = 12000)
      repository.saveIncome(
        IncomeEntity(
          amount = 10000.0,
          sourceName = "বেতন",
          category = IncomeCategory.SALARY.legacyKey,
          dateIso = "2026-12-01",
          yearMonth = "2026-12",
          walletId = bkashId,
        )
      )
      // -500 cash expense from Cash (Cash = 500)
      repository.saveExpense(
        ExpenseEntity(
          amount = 500.0,
          itemName = "নাস্তা",
          category = ExpenseCategory.FOOD.name,
          place = "হোটেল",
          note = "",
          dateIso = "2026-12-02",
          yearMonth = "2026-12",
          isNeeded = true,
          walletId = WalletEntity.DEFAULT_WALLET_ID,
          isCreditPurchase = false,
        )
      )
      // 1500 credit purchase on shop -> MUST NOT deduct any wallet!
      repository.saveCreditExpenseTransaction(
        expense =
          ExpenseEntity(
            amount = 1500.0,
            itemName = "মাসিক বাজার",
            category = ExpenseCategory.GROCERIES.name,
            place = "রহিম স্টোর",
            note = "",
            dateIso = "2026-12-03",
            yearMonth = "2026-12",
            isNeeded = true,
            walletId = bkashId,
            isCreditPurchase = true,
          ),
        shopId = shopId,
        items =
          listOf(
            CreditPurchaseItemEntity(purchaseId = 0L, itemName = "চাল", quantity = 10.0, unitPrice = 80.0, lineTotal = 800.0),
            CreditPurchaseItemEntity(purchaseId = 0L, itemName = "ডাল", quantity = 5.0, unitPrice = 140.0, lineTotal = 700.0),
          ),
      )
      // Transfer 3000 from bKash to Cash with 50 fee (bKash = 12000 - 3000 - 50 = 8950; Cash = 500 + 3000 = 3500)
      repository.saveWalletTransferTransaction(
        fromWalletId = bkashId,
        toWalletId = WalletEntity.DEFAULT_WALLET_ID,
        amount = 3000.0,
        fee = 50.0,
        dateIso = "2026-12-04",
        note = "ক্যাশ আউট",
      )
      // Savings deposit 1000 from bKash (bKash = 7950)
      val goalId =
        repository.saveSavingsGoal(
          SavingsGoalEntity(name = "জরুরি তহবিল", targetAmount = 10000.0, startingAmount = 500.0)
        )
      repository.saveSavingsTransaction(
        SavingsGoalTransactionEntity(
          goalId = goalId,
          walletId = bkashId,
          type = SavingsTxType.DEPOSIT.key,
          amount = 1000.0,
          dateIso = "2026-12-05",
        )
      )
      // Lent 400 from Cash, repaid 150 to Cash (Cash = 3500 - 400 + 150 = 3250)
      val debtId =
        repository.saveDebt(
          DebtEntity(
            type = DebtType.LENT.key,
            personName = "সুমন",
            amount = 400.0,
            walletId = WalletEntity.DEFAULT_WALLET_ID,
            dateIso = "2026-12-05",
          )
        )
      repository.saveDebtPaymentTransaction(
        DebtPaymentEntity(
          debtId = debtId,
          walletId = WalletEntity.DEFAULT_WALLET_ID,
          amount = 150.0,
          dateIso = "2026-12-06",
        )
      )
      // Pay 700 to Rahim Store from bKash (bKash = 7950 - 700 = 7250; shop owed = 1500 - 700 = 800)
      repository.saveShopPaymentTransaction(
        ShopPaymentEntity(
          shopId = shopId,
          walletId = bkashId,
          amount = 700.0,
          dateIso = "2026-12-06",
          note = "আংশিক পরিশোধ",
        )
      )

      val overview =
        MoneyManagerEngine.computeWalletOverview(
          wallets = repository.getAllWalletsSnapshot(),
          expenses = repository.getAllExpensesSnapshot(),
          incomes = repository.getAllIncomesSnapshot(),
          transfers = repository.getAllWalletTransfersSnapshot(),
          savingsTransactions = repository.getAllSavingsGoalTransactionsSnapshot(),
          debts = repository.getAllDebtsSnapshot(),
          debtPayments = repository.getAllDebtPaymentsSnapshot(),
          shopPayments = repository.getAllShopPaymentsSnapshot(),
        )

      val cashBalance = overview.activeSummaries.first { it.wallet.id == WalletEntity.DEFAULT_WALLET_ID }.balance
      val bkashBalance = overview.activeSummaries.first { it.wallet.id == bkashId }.balance
      assertEquals(3250.0, cashBalance, 0.01)
      assertEquals(7250.0, bkashBalance, 0.01)
      assertEquals(10500.0, overview.totalBalance, 0.01)

      val ledger =
        MoneyManagerEngine.buildWalletLedger(
          walletId = bkashId,
          wallets = repository.getAllWalletsSnapshot(),
          expenses = repository.getAllExpensesSnapshot(),
          incomes = repository.getAllIncomesSnapshot(),
          transfers = repository.getAllWalletTransfersSnapshot(),
          savingsGoals = repository.getAllSavingsGoalsSnapshot(),
          savingsTransactions = repository.getAllSavingsGoalTransactionsSnapshot(),
          debts = repository.getAllDebtsSnapshot(),
          debtPayments = repository.getAllDebtPaymentsSnapshot(),
          language = AppLanguage.BENGALI,
          shops = repository.getAllShopsSnapshot(),
          shopPayments = repository.getAllShopPaymentsSnapshot(),
        )
      // Credit expense should not appear as a deduction in bKash wallet ledger
      assertFalse(ledger.any { it.title == "মাসিক বাজার" })
      assertTrue(ledger.any { it.title.contains("রহিম স্টোর") && !it.isPositiveFlow && it.amount == 700.0 })
    }

  @Test
  fun `shop credit rejects overpayment computes limits running balance timeline backup v11 and pdf`() =
    runTest {
      repository.ensureDefaultWalletSeeded()
      val period =
        PeriodEntity(startDate = "2026-12-01", endDate = null, budget = 20000.0, closedAt = null)
      database.periodDao().insertPeriod(period)

      val rahimId =
        repository.saveShop(
          ShopEntity(
            name = "রহিম মুদি",
            type = ShopType.GROCERY.key,
            phone = "01711000000",
            creditLimit = 1000.0,
            dueDateIso = "2026-12-06",
          )
        )
      val pharmaId =
        repository.saveShop(
          ShopEntity(
            name = "সেবা ফার্মেসি",
            type = ShopType.PHARMACY.key,
            creditLimit = 500.0,
          )
        )

      // Purchase 1: 850 on 2026-12-02 (85% of 1000 limit -> WARNING_80)
      val exp1Id =
        repository.saveCreditExpenseTransaction(
          expense =
            ExpenseEntity(
              amount = 850.0,
              itemName = "তেল ও চাল",
              category = ExpenseCategory.GROCERIES.name,
              place = "রহিম মুদি",
              note = "",
              dateIso = "2026-12-02",
              yearMonth = "2026-12",
              isNeeded = true,
            ),
          shopId = rahimId,
          items =
            listOf(
              CreditPurchaseItemEntity(purchaseId = 0L, itemName = "সয়াবিন তেল", quantity = 2.0, unitPrice = 175.0, lineTotal = 350.0),
              CreditPurchaseItemEntity(purchaseId = 0L, itemName = "চাল", quantity = 5.0, unitPrice = 100.0, lineTotal = 500.0),
            ),
        )
      // Purchase 2: 300 on 2026-12-04 (total 1150 -> EXCEEDED)
      repository.saveCreditExpenseTransaction(
        expense =
          ExpenseEntity(
            amount = 300.0,
            itemName = "চিনি",
            category = ExpenseCategory.GROCERIES.name,
            place = "রহিম মুদি",
            note = "",
            dateIso = "2026-12-04",
            yearMonth = "2026-12",
            isNeeded = true,
          ),
        shopId = rahimId,
        items = emptyList(),
      )
      // Pharmacy purchase 200
      repository.saveCreditExpenseTransaction(
        expense =
          ExpenseEntity(
            amount = 200.0,
            itemName = "প্যারাসিটামল",
            category = ExpenseCategory.HEALTH.name,
            place = "সেবা ফার্মেসি",
            note = "",
            dateIso = "2026-12-05",
            yearMonth = "2026-12",
            isNeeded = true,
          ),
        shopId = pharmaId,
        items = emptyList(),
      )

      // Single payment > owed (1200 > 1150) MUST fail
      val overpaySingle =
        runCatching {
          repository.saveShopPaymentTransaction(
            ShopPaymentEntity(
              shopId = rahimId,
              walletId = WalletEntity.DEFAULT_WALLET_ID,
              amount = 1200.0,
              dateIso = "2026-12-06",
            )
          )
        }
      assertTrue(overpaySingle.isFailure)

      // Partial payment 450 succeeds (owed becomes 700 -> SAFE under 1000)
      val paymentId =
        repository.saveShopPaymentTransaction(
          ShopPaymentEntity(
            shopId = rahimId,
            walletId = WalletEntity.DEFAULT_WALLET_ID,
            amount = 450.0,
            dateIso = "2026-12-06",
            note = "আংশিক",
          )
        )
      assertTrue(paymentId > 0L)

      // Batch payment rejecting if any shop exceeds remaining owed
      val overpayBatch =
        runCatching {
          repository.payMultipleShopsBatchTransaction(
            items =
              listOf(
                Triple(rahimId, WalletEntity.DEFAULT_WALLET_ID, 700.0),
                Triple(pharmaId, WalletEntity.DEFAULT_WALLET_ID, 250.0), // > 200 owed
              ),
            dateIso = "2026-12-06",
          )
        }
      assertTrue(overpayBatch.isFailure)

      val overview =
        MoneyManagerEngine.computeShopOverview(
          shops = repository.getAllShopsSnapshot(),
          creditPurchases = repository.getAllCreditPurchasesSnapshot(),
          creditItems = repository.getAllCreditPurchaseItemsSnapshot(),
          shopPayments = repository.getAllShopPaymentsSnapshot(),
          expenses = repository.getAllExpensesSnapshot(),
          wallets = repository.getAllWalletsSnapshot(),
          currentPeriod = period,
          todayIso = "2026-12-06",
          language = AppLanguage.BENGALI,
        )
      assertEquals(900.0, overview.totalOwed, 0.01) // 700 + 200
      val rahimSummary = overview.activeSummaries.first { it.shop.id == rahimId }
      assertEquals(700.0, rahimSummary.owedAmount, 0.01)
      assertEquals(1150.0, rahimSummary.totalPurchasedThisPeriod, 0.01)
      assertEquals(450.0, rahimSummary.totalPaid, 0.01)
      assertEquals(2, rahimSummary.creditPurchaseCount)
      assertEquals(ShopLimitStatus.SAFE, rahimSummary.limitStatus)
      assertEquals(1, overview.dueTodayOrOverdueCount)
      assertTrue(overview.allItemNameSuggestions.contains("সয়াবিন তেল"))

      // Timeline newest-first with running balance:
      // 12-06 payment -450 -> running 700; 12-04 purchase +300 -> running 1150; 12-02 purchase +850 -> running 850
      assertEquals(3, rahimSummary.timeline.size)
      assertEquals(ShopTimelineType.PAYMENT, rahimSummary.timeline[0].type)
      assertEquals(700.0, rahimSummary.timeline[0].runningBalance, 0.01)
      assertEquals(ShopTimelineType.PURCHASE, rahimSummary.timeline[1].type)
      assertEquals(1150.0, rahimSummary.timeline[1].runningBalance, 0.01)
      assertEquals(850.0, rahimSummary.timeline[2].runningBalance, 0.01)

      // Convert exp1 from credit -> cash expense cleans up credit purchase link & itemized rows
      val exp1 = repository.getAllExpensesSnapshot().first { it.id == exp1Id }
      repository.saveExpense(exp1.copy(isCreditPurchase = false))
      assertNull(repository.getCreditPurchaseForExpenseSnapshot(exp1Id))

      // Re-add credit purchase so backup/PDF tests have full data
      repository.saveCreditExpenseTransaction(
        expense = exp1.copy(isCreditPurchase = true),
        shopId = rahimId,
        items = listOf(CreditPurchaseItemEntity(purchaseId = 0L, itemName = "সয়াবিন তেল", quantity = 2.0, unitPrice = 175.0, lineTotal = 350.0)),
      )

      // Batch pay both shops completely -> owed becomes 0
      val paidCount =
        repository.payMultipleShopsBatchTransaction(
          items =
            listOf(
              Triple(rahimId, WalletEntity.DEFAULT_WALLET_ID, 700.0),
              Triple(pharmaId, WalletEntity.DEFAULT_WALLET_ID, 200.0),
            ),
          dateIso = "2026-12-07",
          note = "বেতনের পর শোধ",
        )
      assertEquals(2, paidCount)

      // Backup v11 JSON export & restore roundtrip
      val json = repository.exportBackupJson("2026-12-07")
      assertEquals(11, JSONObject(json).getInt("version"))
      val decoded = BackupJsonCodec.decode(json).getOrThrow()
      assertEquals(2, decoded.shops.size)
      assertTrue(decoded.creditPurchases.isNotEmpty())
      assertTrue(decoded.creditPurchaseItems.isNotEmpty())
      assertEquals(3, decoded.shopPayments.size)

      repository.clearAllUserData()
      repository.replaceAllDataFromBackup(decoded)
      assertEquals(2, repository.getAllShopsSnapshot().size)
      assertEquals(3, repository.getAllShopPaymentsSnapshot().size)

      // CSV includes credit shop context cleanly
      val csv =
        CsvExporter.exportExpensesToCsv(
          expenses = repository.getAllExpensesSnapshot(),
          language = AppLanguage.BENGALI,
          categories = CategoryCatalog.defaultEntities().map(CategoryCatalog::fromEntity),
          wallets = repository.getAllWalletsSnapshot(),
          shops = repository.getAllShopsSnapshot(),
          creditPurchases = repository.getAllCreditPurchasesSnapshot(),
          shopPayments = repository.getAllShopPaymentsSnapshot(),
        )
      assertTrue(csv.contains("রহিম মুদি"))

      // PDF page plans for Shop Statement & Monthly Report with Amar Taka + Shop summary
      val shopPages =
        MonthlyPdfGenerator.buildShopStatementPagePlans(
          context = context,
          summary = rahimSummary,
          periodLabel = "১ ডিসেম্বর – চলমান",
          profileName = "Test",
          generatedDateIso = "2026-12-07",
          language = AppLanguage.BENGALI,
        )
      assertTrue(shopPages.isNotEmpty())
      val shopBmp = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
      val shopCanvas = android.graphics.Canvas(shopBmp)
      shopPages.forEachIndexed { idx, plan ->
        MonthlyPdfGenerator.renderPlanToCanvas(
          context = context,
          canvas = shopCanvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = shopPages.size,
          language = AppLanguage.BENGALI,
        )
      }
      shopBmp.recycle()

      val monthlyPages =
        MonthlyPdfGenerator.buildPagePlans(
          context = context,
          input =
            MonthlyPdfReportInput(
              yearMonth = "2026-12",
              profileName = "Test",
              generatedDateIso = "2026-12-07",
              language = AppLanguage.BENGALI,
              monthlyTotal = 1350.0,
              monthlyNeededTotal = 1350.0,
              monthlyUnneededTotal = 0.0,
              monthlyBudget = null,
              dailyAvg = 200.0,
              totalEntries = 3,
              categories = CategoryCatalog.defaultEntities().map(CategoryCatalog::fromEntity),
              categorySummaries = emptyList(),
              dailyPoints = emptyList(),
              topItems = emptyList(),
              topPlaces = emptyList(),
              expenses = repository.getAllExpensesSnapshot(),
              includeFullExpenseList = false,
              includeAmarTakaSummary = true,
              shopSummaries = overview.activeSummaries,
              totalShopOwed = overview.totalOwed,
            ),
        )
      assertTrue(monthlyPages.isNotEmpty())
      val monthBmp = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
      val monthCanvas = android.graphics.Canvas(monthBmp)
      monthlyPages.forEachIndexed { idx, plan ->
        MonthlyPdfGenerator.renderPlanToCanvas(
          context = context,
          canvas = monthCanvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = monthlyPages.size,
          language = AppLanguage.BENGALI,
        )
      }
      monthBmp.recycle()
    }
}
