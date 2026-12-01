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
    ],
  version = 11,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun expenseDao(): ExpenseDao

  abstract fun shoppingDao(): ShoppingDao

  abstract fun budgetDao(): BudgetDao

  abstract fun todoDao(): TodoDao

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
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
