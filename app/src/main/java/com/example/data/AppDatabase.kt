package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      ExpenseEntity::class,
      ShoppingItemEntity::class,
      MonthlyBudgetEntity::class,
      TodoItemEntity::class,
      CategoryEntity::class,
      IncomeEntity::class,
      RecurringRuleEntity::class,
      PeriodEntity::class,
      WalletEntity::class,
      WalletTransferEntity::class,
      SavingsGoalEntity::class,
      SavingsGoalTransactionEntity::class,
      DebtEntity::class,
      DebtPaymentEntity::class,
      ShopEntity::class,
      CreditPurchaseEntity::class,
      CreditPurchaseItemEntity::class,
      ShopPaymentEntity::class,
    ],
  version = 17,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun expenseDao(): ExpenseDao

  abstract fun shoppingDao(): ShoppingDao

  abstract fun budgetDao(): BudgetDao

  abstract fun todoDao(): TodoDao

  abstract fun categoryDao(): CategoryDao

  abstract fun incomeDao(): IncomeDao

  abstract fun recurringRuleDao(): RecurringRuleDao

  abstract fun periodDao(): PeriodDao

  abstract fun walletDao(): WalletDao

  abstract fun walletTransferDao(): WalletTransferDao

  abstract fun savingsGoalDao(): SavingsGoalDao

  abstract fun debtDao(): DebtDao

  abstract fun shopCreditDao(): ShopCreditDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE expenses ADD COLUMN itemName TEXT NOT NULL DEFAULT ''")
        }
      }

    val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `assistant_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `type` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `content` TEXT NOT NULL,
              `checklistItemsJson` TEXT NOT NULL,
              `isDone` INTEGER NOT NULL,
              `createdDateIso` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `reminderDateIso` TEXT,
              `reminderTime` TEXT,
              `repeatRule` TEXT NOT NULL,
              `calendarEventId` TEXT,
              `lastTriggeredKey` TEXT
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `assistant_chat_messages` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `role` TEXT NOT NULL,
              `text` TEXT NOT NULL,
              `actionSummary` TEXT NOT NULL,
              `timestamp` INTEGER NOT NULL,
              `isError` INTEGER NOT NULL,
              `retryUserMessage` TEXT,
              `showGoogleSignInCta` INTEGER NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE assistant_chat_messages ADD COLUMN visualJson TEXT NOT NULL DEFAULT ''"
          )
        }
      }

    val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("DROP TABLE IF EXISTS `assistant_chat_messages`")
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_limits` (
              `packageName` TEXT NOT NULL,
              `dailyLimitMinutes` INTEGER NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `isMindfulPauseEnabled` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`packageName`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `focus_modes` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `blockedPackagesJson` TEXT NOT NULL,
              `daysOfWeekJson` TEXT NOT NULL,
              `startTimeHm` TEXT NOT NULL,
              `endTimeHm` TEXT NOT NULL,
              `isScheduleEnabled` INTEGER NOT NULL,
              `manualActiveUntilMillis` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `bedtime_config` (
              `id` INTEGER NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `bedtimeHm` TEXT NOT NULL,
              `wakeTimeHm` TEXT NOT NULL,
              `blockedPackagesJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_screen_time_stats` (
              `dateIso` TEXT NOT NULL,
              `totalUsageMillis` INTEGER NOT NULL,
              `goalMinutes` INTEGER NOT NULL,
              `goalMet` INTEGER NOT NULL,
              `unlocksCount` INTEGER NOT NULL,
              `topAppsJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`dateIso`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_daily_runtime_state` (
              `packageName` TEXT NOT NULL,
              `dateIso` TEXT NOT NULL,
              `snoozesUsedToday` INTEGER NOT NULL,
              `snoozeUntilMillis` INTEGER NOT NULL,
              `notified80Percent` INTEGER NOT NULL,
              `lastMindfulPauseAt` INTEGER NOT NULL,
              PRIMARY KEY(`packageName`)
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_5_6 =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `app_limits` ADD COLUMN `blockDurationMode` TEXT NOT NULL DEFAULT 'until_midnight'"
          )
          db.execSQL(
            "ALTER TABLE `app_limits` ADD COLUMN `customBlockDurationMinutes` INTEGER NOT NULL DEFAULT 120"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `activeBlockUntilMillis` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `isCustomLongLock` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `notifiedLimitReached` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `emergencyUnlocksUsedToday` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `screen_time_unlock_history` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `packageName` TEXT NOT NULL,
              `appName` TEXT NOT NULL,
              `dateIso` TEXT NOT NULL,
              `unlockedAtMillis` INTEGER NOT NULL,
              `method` TEXT NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_6_7 =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `focus_modes` ADD COLUMN `isStrictMode` INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE `focus_modes` ADD COLUMN `strictUnlockUsedDateIso` TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE `focus_modes` ADD COLUMN `manualDurationMinutes` INTEGER NOT NULL DEFAULT 25"
          )
          db.execSQL(
            "ALTER TABLE `bedtime_config` ADD COLUMN `daysOfWeekJson` TEXT NOT NULL DEFAULT '[1,2,3,4,5,6,7]'"
          )
          db.execSQL(
            "ALTER TABLE `bedtime_config` ADD COLUMN `blockAllNonEssential` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "ALTER TABLE `bedtime_config` ADD COLUMN `snoozeUntilMillis` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `bedtime_config` ADD COLUMN `lastSnoozedNightKey` TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `screen_time_block_history` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `packageName` TEXT NOT NULL,
              `appName` TEXT NOT NULL,
              `dateIso` TEXT NOT NULL,
              `reason` TEXT NOT NULL,
              `detailLabel` TEXT NOT NULL,
              `blockedAtMillis` INTEGER NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_7_8 =
      object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `app_limits` ADD COLUMN `isDailyEnabled` INTEGER NOT NULL DEFAULT 1")
          db.execSQL(
            "ALTER TABLE `app_limits` ADD COLUMN `isUseAndBreakEnabled` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE `app_limits` ADD COLUMN `useLimitMinutes` INTEGER NOT NULL DEFAULT 10")
          db.execSQL("ALTER TABLE `app_limits` ADD COLUMN `breakMinutes` INTEGER NOT NULL DEFAULT 10")
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `usedInCurrentRoundMs` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `blockedUntilTimestamp` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `roundsToday` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `notifiedUseBreak80Percent` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `app_daily_runtime_state` ADD COLUMN `pendingBreakEndNotifyMillis` INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    val MIGRATION_8_9 =
      object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `daily_screen_time_stats` ADD COLUMN `blocksTriggeredCount` INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    val MIGRATION_9_10 =
      object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("DROP TABLE IF EXISTS `app_limits`")
          db.execSQL("DROP TABLE IF EXISTS `focus_modes`")
          db.execSQL("DROP TABLE IF EXISTS `bedtime_config`")
          db.execSQL("DROP TABLE IF EXISTS `daily_screen_time_stats`")
          db.execSQL("DROP TABLE IF EXISTS `app_daily_runtime_state`")
          db.execSQL("DROP TABLE IF EXISTS `screen_time_unlock_history`")
          db.execSQL("DROP TABLE IF EXISTS `screen_time_block_history`")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_dateIso` ON `expenses` (`dateIso`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_category` ON `expenses` (`category`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_itemName` ON `expenses` (`itemName`)")
        }
      }

    val MIGRATION_10_11 =
      object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `todo_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `title` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `isDone` INTEGER NOT NULL,
              `createdDateIso` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `reminderDateIso` TEXT,
              `reminderTime` TEXT,
              `repeatRule` TEXT NOT NULL,
              `calendarEventId` TEXT,
              `lastTriggeredKey` TEXT
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT INTO `todo_items` (`id`, `title`, `note`, `isDone`, `createdDateIso`, `createdAt`, `reminderDateIso`, `reminderTime`, `repeatRule`, `calendarEventId`, `lastTriggeredKey`)
            SELECT `id`, `title`, `content`, `isDone`, `createdDateIso`, `createdAt`, `reminderDateIso`, `reminderTime`, `repeatRule`, `calendarEventId`, `lastTriggeredKey`
            FROM `assistant_items`
            WHERE UPPER(`type`) = 'TODO'
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_todo_items_isDone` ON `todo_items` (`isDone`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_todo_items_reminderDateIso` ON `todo_items` (`reminderDateIso`)")
          db.execSQL("DROP TABLE IF EXISTS `assistant_items`")
          db.execSQL("DROP TABLE IF EXISTS `notes`")
          db.execSQL("DROP TABLE IF EXISTS `checklists`")
        }
      }

    val MIGRATION_11_12 =
      object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `categories` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `nameEn` TEXT NOT NULL,
              `iconKey` TEXT NOT NULL,
              `colorHex` INTEGER NOT NULL,
              `sortOrder` INTEGER NOT NULL,
              `isDefault` INTEGER NOT NULL,
              `isHidden` INTEGER NOT NULL,
              `legacyKey` TEXT NOT NULL,
              `namePlaceholder` TEXT NOT NULL,
              `placeLabel` TEXT NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_categories_sortOrder` ON `categories` (`sortOrder`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_categories_legacyKey` ON `categories` (`legacyKey`)"
          )

          seedDefaultExpenseCategoriesV12(db)

          db.execSQL("ALTER TABLE `expenses` ADD COLUMN `categoryId` INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_categoryId` ON `expenses` (`categoryId`)"
          )
          db.execSQL(
            "ALTER TABLE `shopping_items` ADD COLUMN `categoryId` INTEGER NOT NULL DEFAULT 0"
          )

          // Discover any orphaned / legacy custom category keys and insert them cleanly
          val existingLookup = mutableMapOf<String, Long>()
          var maxSort = 0
          db.query("SELECT id, legacyKey, name, nameEn, sortOrder FROM categories").use { cursor ->
            while (cursor.moveToNext()) {
              val id = cursor.getLong(0)
              val legacy = cursor.getString(1).trim()
              val name = cursor.getString(2).trim()
              val nameEn = cursor.getString(3).trim()
              val sort = cursor.getInt(4)
              if (sort >= maxSort) maxSort = sort + 1
              if (legacy.isNotEmpty()) existingLookup[legacy.lowercase()] = id
              if (name.isNotEmpty()) existingLookup[name.lowercase()] = id
              if (nameEn.isNotEmpty()) existingLookup[nameEn.lowercase()] = id
            }
          }

          val rawKeys = linkedSetOf<String>()
          db.query("SELECT DISTINCT category FROM expenses").use { cursor ->
            while (cursor.moveToNext()) {
              val key = cursor.getString(0)?.trim().orEmpty()
              if (key.isNotEmpty()) rawKeys.add(key)
            }
          }
          db.query("SELECT DISTINCT category FROM shopping_items").use { cursor ->
            while (cursor.moveToNext()) {
              val key = cursor.getString(0)?.trim().orEmpty()
              if (key.isNotEmpty()) rawKeys.add(key)
            }
          }

          rawKeys.forEach { rawKey ->
            val norm = rawKey.lowercase()
            if (!existingLookup.containsKey(norm)) {
              val builtInMatch = ExpenseCategory.findDefaultMatchOrNull(rawKey)
              if (builtInMatch != null) {
                val mappedId = existingLookup[builtInMatch.name.lowercase()]
                if (mappedId != null) {
                  existingLookup[norm] = mappedId
                }
              } else {
                val displayName =
                  if (rawKey.startsWith("custom_", ignoreCase = true)) "কাস্টম" else rawKey
                db.execSQL(
                  """
                  INSERT INTO `categories`
                    (`name`, `nameEn`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `isHidden`, `legacyKey`, `namePlaceholder`, `placeLabel`)
                  VALUES (?, ?, ?, ?, ?, 0, 0, ?, '', '')
                  """.trimIndent(),
                  arrayOf<Any>(
                    displayName,
                    displayName,
                    "category",
                    0xFF5C768DL,
                    maxSort++,
                    rawKey,
                  ),
                )
                db.query(
                    "SELECT id FROM categories WHERE legacyKey = ? ORDER BY id DESC LIMIT 1",
                    arrayOf(rawKey),
                  )
                  .use { c ->
                    if (c.moveToFirst()) {
                      existingLookup[norm] = c.getLong(0)
                    }
                  }
              }
            }
          }

          val otherId =
            existingLookup[ExpenseCategory.OTHER.name.lowercase()]
              ?: (ExpenseCategory.OTHER.ordinal + 1).toLong()

          rawKeys.forEach { rawKey ->
            val resolvedId = existingLookup[rawKey.lowercase()] ?: otherId
            db.execSQL(
              "UPDATE `expenses` SET `categoryId` = ? WHERE `category` = ?",
              arrayOf<Any>(resolvedId, rawKey),
            )
            db.execSQL(
              "UPDATE `shopping_items` SET `categoryId` = ? WHERE `category` = ?",
              arrayOf<Any>(resolvedId, rawKey),
            )
          }
          db.execSQL(
            "UPDATE `expenses` SET `categoryId` = ? WHERE `categoryId` <= 0",
            arrayOf<Any>(otherId),
          )
          db.execSQL(
            "UPDATE `shopping_items` SET `categoryId` = ? WHERE `categoryId` <= 0",
            arrayOf<Any>(otherId),
          )
        }
      }

    val MIGRATION_12_13 =
      object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `categories` ADD COLUMN `isIncome` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `categories` ADD COLUMN `monthlyBudget` REAL")
          db.execSQL(
            "ALTER TABLE `expenses` ADD COLUMN `isAutoCreated` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE `expenses` ADD COLUMN `recurringRuleId` INTEGER")
          db.execSQL("ALTER TABLE `expenses` ADD COLUMN `recurringDueDateIso` TEXT")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_recurringRuleId` ON `expenses` (`recurringRuleId`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `income` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `amount` REAL NOT NULL,
              `sourceName` TEXT NOT NULL,
              `category` TEXT NOT NULL,
              `categoryId` INTEGER NOT NULL,
              `note` TEXT NOT NULL,
              `dateIso` TEXT NOT NULL,
              `yearMonth` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_income_yearMonth` ON `income` (`yearMonth`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_income_dateIso` ON `income` (`dateIso`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_income_categoryId` ON `income` (`categoryId`)")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recurring_rules` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `itemName` TEXT NOT NULL,
              `amount` REAL NOT NULL,
              `category` TEXT NOT NULL,
              `categoryId` INTEGER NOT NULL,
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
              `lastProcessedDateIso` TEXT,
              `lastRemindedDueDateIso` TEXT,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recurring_rules_isPaused` ON `recurring_rules` (`isPaused`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recurring_rules_categoryId` ON `recurring_rules` (`categoryId`)"
          )

          CategoryCatalog.defaultIncomeEntities().forEach { cat ->
            db.execSQL(
              """
              INSERT INTO `categories`
                (`name`, `nameEn`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `isHidden`, `legacyKey`, `namePlaceholder`, `placeLabel`, `isIncome`, `monthlyBudget`)
              SELECT ?, ?, ?, ?, ?, 1, 0, ?, '', '', 1, NULL
              WHERE NOT EXISTS (SELECT 1 FROM `categories` WHERE `legacyKey` = ?)
              """.trimIndent(),
              arrayOf<Any>(
                cat.name,
                cat.nameEn,
                cat.iconKey,
                cat.colorHex,
                cat.sortOrder,
                cat.legacyKey,
                cat.legacyKey,
              ),
            )
          }
        }
      }

    val MIGRATION_13_14 =
      object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `periods` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `startDate` TEXT NOT NULL,
              `endDate` TEXT,
              `budget` REAL NOT NULL,
              `carryOver` REAL NOT NULL,
              `closedAt` INTEGER
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_periods_startDate` ON `periods` (`startDate`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_periods_endDate` ON `periods` (`endDate`)")
        }
      }

    val MIGRATION_14_15 =
      object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `expenses` ADD COLUMN `receiptPhotosJson` TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL("ALTER TABLE `expenses` ADD COLUMN `importBatchId` TEXT")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_importBatchId` ON `expenses` (`importBatchId`)"
          )
          db.execSQL("ALTER TABLE `income` ADD COLUMN `importBatchId` TEXT")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_income_importBatchId` ON `income` (`importBatchId`)"
          )
        }
      }

    val MIGRATION_15_16 =
      object : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `wallets` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `iconKey` TEXT NOT NULL,
              `colorHex` INTEGER NOT NULL,
              `type` TEXT NOT NULL,
              `openingBalance` REAL NOT NULL,
              `sortOrder` INTEGER NOT NULL,
              `isArchived` INTEGER NOT NULL,
              `isDefault` INTEGER NOT NULL,
              `lowBalanceAlertEnabled` INTEGER NOT NULL,
              `lowBalanceThreshold` REAL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_wallets_sortOrder` ON `wallets` (`sortOrder`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_wallets_isArchived` ON `wallets` (`isArchived`)")

          seedDefaultWallet(db)

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `wallet_transfers` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `fromWalletId` INTEGER NOT NULL,
              `toWalletId` INTEGER NOT NULL,
              `amount` REAL NOT NULL,
              `fee` REAL NOT NULL,
              `feeExpenseId` INTEGER,
              `dateIso` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_fromWalletId` ON `wallet_transfers` (`fromWalletId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_toWalletId` ON `wallet_transfers` (`toWalletId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_dateIso` ON `wallet_transfers` (`dateIso`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `savings_goals` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `iconKey` TEXT NOT NULL,
              `colorHex` INTEGER NOT NULL,
              `targetAmount` REAL NOT NULL,
              `startingAmount` REAL NOT NULL,
              `targetDateIso` TEXT,
              `monthlyReminderEnabled` INTEGER NOT NULL,
              `monthlyReminderDay` INTEGER NOT NULL,
              `lastRemindedMonth` TEXT,
              `isCompleted` INTEGER NOT NULL,
              `isArchived` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_goals_isArchived` ON `savings_goals` (`isArchived`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_goals_isCompleted` ON `savings_goals` (`isCompleted`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `savings_goal_transactions` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `goalId` INTEGER NOT NULL,
              `walletId` INTEGER NOT NULL,
              `type` TEXT NOT NULL,
              `amount` REAL NOT NULL,
              `dateIso` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_goal_transactions_goalId` ON `savings_goal_transactions` (`goalId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_goal_transactions_walletId` ON `savings_goal_transactions` (`walletId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_goal_transactions_dateIso` ON `savings_goal_transactions` (`dateIso`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `debts` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `type` TEXT NOT NULL,
              `personName` TEXT NOT NULL,
              `amount` REAL NOT NULL,
              `walletId` INTEGER NOT NULL,
              `dateIso` TEXT NOT NULL,
              `dueDateIso` TEXT,
              `note` TEXT NOT NULL,
              `photosJson` TEXT NOT NULL,
              `isSettled` INTEGER NOT NULL,
              `snoozedUntilDateIso` TEXT,
              `lastRemindedKey` TEXT,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_type` ON `debts` (`type`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_personName` ON `debts` (`personName`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_walletId` ON `debts` (`walletId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_dueDateIso` ON `debts` (`dueDateIso`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_isSettled` ON `debts` (`isSettled`)")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `debt_payments` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `debtId` INTEGER NOT NULL,
              `walletId` INTEGER NOT NULL,
              `amount` REAL NOT NULL,
              `dateIso` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_debt_payments_debtId` ON `debt_payments` (`debtId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_debt_payments_walletId` ON `debt_payments` (`walletId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_debt_payments_dateIso` ON `debt_payments` (`dateIso`)"
          )

          db.execSQL(
            "ALTER TABLE `expenses` ADD COLUMN `walletId` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_walletId` ON `expenses` (`walletId`)"
          )
          db.execSQL(
            "UPDATE `expenses` SET `walletId` = 1 WHERE `walletId` <= 0"
          )

          db.execSQL(
            "ALTER TABLE `income` ADD COLUMN `walletId` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_income_walletId` ON `income` (`walletId`)"
          )
          db.execSQL(
            "UPDATE `income` SET `walletId` = 1 WHERE `walletId` <= 0"
          )

          db.execSQL(
            "ALTER TABLE `recurring_rules` ADD COLUMN `walletId` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recurring_rules_walletId` ON `recurring_rules` (`walletId`)"
          )
          db.execSQL(
            "UPDATE `recurring_rules` SET `walletId` = 1 WHERE `walletId` <= 0"
          )
        }
      }

    val MIGRATION_16_17 =
      object : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `expenses` ADD COLUMN `isCreditPurchase` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_isCreditPurchase` ON `expenses` (`isCreditPurchase`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `shops` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `type` TEXT NOT NULL,
              `phone` TEXT NOT NULL,
              `creditLimit` REAL,
              `notes` TEXT NOT NULL,
              `dueDateIso` TEXT,
              `photosJson` TEXT NOT NULL,
              `isArchived` INTEGER NOT NULL,
              `snoozedUntilDateIso` TEXT,
              `lastRemindedKey` TEXT,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shops_isArchived` ON `shops` (`isArchived`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shops_dueDateIso` ON `shops` (`dueDateIso`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `credit_purchases` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `shopId` INTEGER NOT NULL,
              `expenseId` INTEGER NOT NULL,
              `dateIso` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_credit_purchases_shopId` ON `credit_purchases` (`shopId`)"
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_credit_purchases_expenseId` ON `credit_purchases` (`expenseId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_credit_purchases_dateIso` ON `credit_purchases` (`dateIso`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `credit_purchase_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `purchaseId` INTEGER NOT NULL,
              `itemName` TEXT NOT NULL,
              `quantity` REAL NOT NULL,
              `unitPrice` REAL NOT NULL,
              `lineTotal` REAL NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_credit_purchase_items_purchaseId` ON `credit_purchase_items` (`purchaseId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_credit_purchase_items_itemName` ON `credit_purchase_items` (`itemName`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `shop_payments` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `shopId` INTEGER NOT NULL,
              `walletId` INTEGER NOT NULL,
              `amount` REAL NOT NULL,
              `dateIso` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shop_payments_shopId` ON `shop_payments` (`shopId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shop_payments_walletId` ON `shop_payments` (`walletId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shop_payments_dateIso` ON `shop_payments` (`dateIso`)"
          )
        }
      }

    private fun seedDefaultWallet(db: SupportSQLiteDatabase) {
      val cash = WalletEntity.defaultCashWallet()
      db.execSQL(
        """
        INSERT OR IGNORE INTO `wallets`
          (`id`, `name`, `iconKey`, `colorHex`, `type`, `openingBalance`, `sortOrder`, `isArchived`, `isDefault`, `lowBalanceAlertEnabled`, `lowBalanceThreshold`, `createdAt`)
        VALUES (?, ?, ?, ?, ?, ?, ?, 0, 1, 0, NULL, ?)
        """.trimIndent(),
        arrayOf<Any>(
          cash.id,
          cash.name,
          cash.iconKey,
          cash.colorHex,
          cash.type,
          cash.openingBalance,
          cash.sortOrder,
          cash.createdAt,
        ),
      )
    }

    private fun seedDefaultExpenseCategoriesV12(db: SupportSQLiteDatabase) {
      CategoryCatalog.defaultEntities().forEach { cat ->
        db.execSQL(
          """
          INSERT OR IGNORE INTO `categories`
            (`id`, `name`, `nameEn`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `isHidden`, `legacyKey`, `namePlaceholder`, `placeLabel`)
          VALUES (?, ?, ?, ?, ?, ?, 1, 0, ?, ?, ?)
          """.trimIndent(),
          arrayOf<Any>(
            cat.id,
            cat.name,
            cat.nameEn,
            cat.iconKey,
            cat.colorHex,
            cat.sortOrder,
            cat.legacyKey,
            cat.namePlaceholder,
            cat.placeLabel,
          ),
        )
      }
    }

    private fun seedDefaultCategories(db: SupportSQLiteDatabase) {
      CategoryCatalog.allDefaultEntities().forEach { cat ->
        db.execSQL(
          """
          INSERT OR IGNORE INTO `categories`
            (`id`, `name`, `nameEn`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `isHidden`, `legacyKey`, `namePlaceholder`, `placeLabel`, `isIncome`, `monthlyBudget`)
          VALUES (?, ?, ?, ?, ?, ?, 1, 0, ?, ?, ?, ?, NULL)
          """.trimIndent(),
          arrayOf<Any>(
            cat.id,
            cat.name,
            cat.nameEn,
            cat.iconKey,
            cat.colorHex,
            cat.sortOrder,
            cat.legacyKey,
            cat.namePlaceholder,
            cat.placeLabel,
            if (cat.isIncome) 1 else 0,
          ),
        )
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "khoroch_khata_db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
              )
              .addCallback(
                object : RoomDatabase.Callback() {
                  override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    seedDefaultCategories(db)
                    seedDefaultWallet(db)
                  }
                }
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
