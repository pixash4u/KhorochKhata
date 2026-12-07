package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import androidx.core.app.NotificationCompat
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.BackupJsonCodec
import com.example.data.BackupProfileData
import com.example.data.CategoryCatalog
import com.example.data.CategoryIconChoice
import com.example.data.DraftDateMode
import com.example.data.ExpenseCategory
import com.example.data.ExpenseDraft
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.GoogleDriveBackupManager
import com.example.data.IncomeCategory
import com.example.data.IncomeDraft
import com.example.data.IncomeEntity
import com.example.data.MonthlyBudgetEntity
import com.example.data.RecurringFrequency
import com.example.data.RecurringRuleEntity
import com.example.data.ReminderRepeat
import com.example.data.ShoppingItemEntity
import com.example.data.TodoItemEntity
import com.example.receiver.RecurringExpenseActionReceiver
import com.example.receiver.TaskReminderActionReceiver
import com.example.ui.theme.AppLanguage
import com.example.ui.viewmodel.CategorySummary
import com.example.ui.viewmodel.DailySpendingPoint
import com.example.ui.viewmodel.ExpenseTrackerViewModel
import com.example.ui.viewmodel.ItemPurchaseSummary
import com.example.ui.viewmodel.PieChartDateRange
import com.example.ui.viewmodel.PlaceSummary
import com.example.util.BengaliFormatters
import com.example.util.CsvExporter
import com.example.util.MonthlyPdfGenerator
import com.example.util.MonthlyPdfReportInput
import com.example.util.RecurringScheduleEngine
import com.example.util.ReminderNotificationHelper
import com.example.util.TaskReminderScheduler
import com.example.worker.RecurringExecutionCoordinator
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import java.util.Calendar
import org.robolectric.Shadows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: ExpenseRepository
  private lateinit var preferencesRepository: AppPreferencesRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = ExpenseRepository(database)
    preferencesRepository = AppPreferencesRepository(context)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `read app name in Bengali from context`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("খরচখাতা", appName)
  }

  @Test
  fun `toggling shopping item bought automatically creates an expense with itemName`() = runTest {
    val item =
      ShoppingItemEntity(
        name = "চাল ৫ কেজি",
        estimatedPrice = 380.0,
        category = ExpenseCategory.GROCERIES.name,
        place = "কাঁচাবাজার",
      )
    repository.saveShoppingItem(item)
    val savedItem = repository.observeAllShoppingItems().first().first()

    val becameBought = repository.toggleShoppingItemBought(savedItem, "2026-11-17")
    assertTrue(becameBought)

    val expenses = repository.observeExpensesByDate("2026-11-17").first()
    assertEquals(1, expenses.size)
    assertEquals("চাল ৫ কেজি", expenses.first().itemName)
    assertEquals(380.0, expenses.first().amount, 0.01)
    assertEquals("কাঁচাবাজার", expenses.first().place)
    assertTrue(expenses.first().isNeeded)
  }

  @Test
  fun `backup export and restore preserves itemName and replaces current data cleanly`() =
    runTest {
      repository.saveExpense(
        ExpenseEntity(
          amount = 150.0,
          itemName = "ডিম, ১ হালি",
          category = ExpenseCategory.FOOD.name,
          place = "হোটেল",
          note = "নাশতা",
          dateIso = "2026-11-17",
          yearMonth = "2026-11",
          isNeeded = true,
        )
      )
      repository.saveShoppingItem(ShoppingItemEntity(name = "দুধ", estimatedPrice = 90.0))
      repository.setMonthlyBudget("2026-11", 15000.0)

      val json = repository.exportBackupJson("2026-11-17")

      // Mutate current data after backup
      repository.saveExpense(
        ExpenseEntity(
          amount = 999.0,
          itemName = "অতিরিক্ত",
          category = ExpenseCategory.OTHER.name,
          place = "নতুন",
          note = "পরে যোগ",
          dateIso = "2026-11-17",
          yearMonth = "2026-11",
          isNeeded = false,
        )
      )
      assertEquals(2, repository.observeAllExpenses().first().size)

      val decoded = BackupJsonCodec.decode(json).getOrThrow()
      repository.replaceAllDataFromBackup(decoded)

      val restoredExpenses = repository.observeAllExpenses().first()
      assertEquals(1, restoredExpenses.size)
      assertEquals("ডিম, ১ হালি", restoredExpenses.first().itemName)
      assertEquals(150.0, restoredExpenses.first().amount, 0.01)
      assertEquals(1, repository.observeAllShoppingItems().first().size)
      assertEquals(
        15000.0,
        repository.observeBudgetForMonth("2026-11").first()!!.limitAmount,
        0.01,
      )
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `recentItemNames search and topPurchasedItems aggregate accurately`() = runTest {
    val testDispatcher = UnconfinedTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    val store = ViewModelStore()
    try {
      val today = BengaliFormatters.currentDateIso()
      val ym = BengaliFormatters.currentYearMonth()

      repository.saveExpense(
        ExpenseEntity(
          amount = 60.0,
          itemName = "ডিম, ১ হালি",
          category = ExpenseCategory.GROCERIES.name,
          place = "স্বপ্ন",
          note = "",
          dateIso = today,
          yearMonth = ym,
          isNeeded = true,
        )
      )
      repository.saveExpense(
        ExpenseEntity(
          amount = 90.0,
          itemName = "ডিম, ১ হালি",
          category = ExpenseCategory.GROCERIES.name,
          place = "কাঁচাবাজার",
          note = "",
          dateIso = today,
          yearMonth = ym,
          isNeeded = true,
        )
      )
      repository.saveExpense(
        ExpenseEntity(
          amount = 45.0,
          itemName = "চা ও বিস্কুট",
          category = ExpenseCategory.FOOD.name,
          place = "টি স্টল",
          note = "",
          dateIso = today,
          yearMonth = ym,
          isNeeded = false,
        )
      )

      val recentNames = repository.observeRecentItemNames().first()
      assertTrue(recentNames.contains("ডিম, ১ হালি"))
      assertTrue(recentNames.contains("চা ও বিস্কুট"))

      val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository)
      val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

      viewModel.setSearchQuery("ডিম")
      val afterSearch =
        viewModel.uiState.first { it.searchQuery == "ডিম" && it.filteredTodayExpenses.size == 2 }
      assertEquals(2, afterSearch.filteredTodayExpenses.size)
      assertEquals("ডিম, ১ হালি", afterSearch.topPurchasedItems.first().itemName)
      assertEquals(150.0, afterSearch.topPurchasedItems.first().total, 0.01)
      assertEquals(2, afterSearch.topPurchasedItems.first().count)

      val grocerySuggestions =
        afterSearch.recentExpenseSuggestions.filter { it.category == ExpenseCategory.GROCERIES }
      assertEquals(1, grocerySuggestions.size)
      assertEquals("ডিম, ১ হালি", grocerySuggestions.first().name)
      assertTrue(grocerySuggestions.first().place.isNotBlank())
      assertTrue(grocerySuggestions.first().isNeeded)

      val foodSuggestions =
        afterSearch.recentExpenseSuggestions.filter { it.category == ExpenseCategory.FOOD }
      assertEquals(1, foodSuggestions.size)
      assertEquals("চা ও বিস্কুট", foodSuggestions.first().name)
      assertEquals("টি স্টল", foodSuggestions.first().place)
      assertEquals(false, foodSuggestions.first().isNeeded)

      assertEquals(
        "কোথা থেকে → কোথায়",
        ExpenseCategory.TRANSPORT.placeLabel(com.example.ui.theme.AppLanguage.BENGALI),
      )
      assertEquals(
        "যেমন: বাস ভাড়া, রিকশা",
        ExpenseCategory.TRANSPORT.namePlaceholder(com.example.ui.theme.AppLanguage.BENGALI),
      )
      assertEquals(
        "Company / Provider",
        ExpenseCategory.BILLS.placeLabel(com.example.ui.theme.AppLanguage.ENGLISH),
      )
    } finally {
      store.clear()
      Dispatchers.resetMain()
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `profile backup restore links default budget and deleteAllData clears everything`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val profileData =
          BackupProfileData(
            name = "পিয়াশ",
            defaultMonthlyBudget = 22000.0,
            googleAccountEmail = "piash@example.com",
            googlePhotoUrl = "https://example.com/photo.jpg",
          )
        val json = repository.exportBackupJson("2026-11-17", profileData)
        val decoded = BackupJsonCodec.decode(json).getOrThrow()
        assertEquals("পিয়াশ", decoded.profile!!.name)
        assertEquals(22000.0, decoded.profile!!.defaultMonthlyBudget!!, 0.01)
        assertEquals("piash@example.com", decoded.profile!!.googleAccountEmail)

        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

        viewModel.saveProfileName("পিয়াশ", showConfirmation = false)
        viewModel.saveDefaultMonthlyBudget(18000.0)
        viewModel.saveExpense(
          editingId = null,
          amount = 500.0,
          itemName = "দুপুরের খাবার",
          category = ExpenseCategory.FOOD,
          place = "হোটেল",
          note = "",
          dateIso = BengaliFormatters.currentDateIso(),
          isNeeded = true,
        )

        val loadedState =
          viewModel.uiState.first {
            it.isProfileLoaded &&
              it.profileName == "পিয়াশ" &&
              it.monthlyBudget?.limitAmount == 18000.0 &&
              it.todayExpenses.isNotEmpty()
          }
        assertEquals(18000.0, loadedState.defaultMonthlyBudget!!, 0.01)
        assertEquals(500.0, loadedState.todayTotal, 0.01)

        viewModel.deleteAllData(context)
        val clearedState =
          viewModel.uiState.first {
            it.isProfileLoaded &&
              it.profileName.isEmpty() &&
              it.defaultMonthlyBudget == null &&
              it.monthlyBudget == null &&
              it.totalStoredExpensesCount == 0 &&
              it.todayExpenses.isEmpty()
          }
        assertEquals(0, clearedState.todayExpenses.size)
        assertTrue(repository.getAllExpensesSnapshot().isEmpty())
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `pie chart date range filters aggregate expenses across rolling and custom periods`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val today = BengaliFormatters.currentDateIso()
        val threeDaysAgo = BengaliFormatters.shiftDaysIso(today, -3)
        val tenDaysAgo = BengaliFormatters.shiftDaysIso(today, -10)
        val twentyDaysAgo = BengaliFormatters.shiftDaysIso(today, -20)
        val fortyDaysAgo = BengaliFormatters.shiftDaysIso(today, -40)

        repository.saveExpense(
          ExpenseEntity(
            amount = 100.0,
            itemName = "ভাত",
            category = ExpenseCategory.FOOD.name,
            place = "হোটেল",
            note = "",
            dateIso = today,
            yearMonth = BengaliFormatters.yearMonthFromDate(today),
            isNeeded = true,
          )
        )
        repository.saveExpense(
          ExpenseEntity(
            amount = 200.0,
            itemName = "রিকশা",
            category = ExpenseCategory.TRANSPORT.name,
            place = "রোড",
            note = "",
            dateIso = threeDaysAgo,
            yearMonth = BengaliFormatters.yearMonthFromDate(threeDaysAgo),
            isNeeded = true,
          )
        )
        repository.saveExpense(
          ExpenseEntity(
            amount = 300.0,
            itemName = "ডিম",
            category = ExpenseCategory.GROCERIES.name,
            place = "বাজার",
            note = "",
            dateIso = tenDaysAgo,
            yearMonth = BengaliFormatters.yearMonthFromDate(tenDaysAgo),
            isNeeded = true,
          )
        )
        repository.saveExpense(
          ExpenseEntity(
            amount = 400.0,
            itemName = "ওষুধ",
            category = ExpenseCategory.HEALTH.name,
            place = "ফার্মেসি",
            note = "",
            dateIso = twentyDaysAgo,
            yearMonth = BengaliFormatters.yearMonthFromDate(twentyDaysAgo),
            isNeeded = true,
          )
        )
        repository.saveExpense(
          ExpenseEntity(
            amount = 500.0,
            itemName = "অন্যান্য",
            category = ExpenseCategory.OTHER.name,
            place = "দোকান",
            note = "",
            dateIso = fortyDaysAgo,
            yearMonth = BengaliFormatters.yearMonthFromDate(fortyDaysAgo),
            isNeeded = false,
          )
        )

        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

        viewModel.setPieChartDateRange(PieChartDateRange.LAST_7_DAYS)
        val last7State =
          viewModel.uiState.first {
            it.pieChartRange == PieChartDateRange.LAST_7_DAYS && it.pieChartEntriesCount == 2
          }
        assertEquals(300.0, last7State.pieChartTotal, 0.01)
        assertEquals(2, last7State.pieCategorySummaries.size)
        // 10 days ago falls inside the preceding 7-day window (days -13..-7)
        assertEquals(300.0, last7State.pieChartPreviousTotal!!, 0.01)

        viewModel.setPieChartDateRange(PieChartDateRange.LAST_30_DAYS)
        val last30State =
          viewModel.uiState.first {
            it.pieChartRange == PieChartDateRange.LAST_30_DAYS && it.pieChartEntriesCount == 4
          }
        assertEquals(1000.0, last30State.pieChartTotal, 0.01)
        assertEquals(4, last30State.pieCategorySummaries.size)
        assertEquals(500.0, last30State.pieChartPreviousTotal!!, 0.01)

        viewModel.setPieChartCustomDateRange(twentyDaysAgo, tenDaysAgo)
        val customState =
          viewModel.uiState.first {
            it.pieChartRange == PieChartDateRange.CUSTOM && it.pieChartEntriesCount == 2
          }
        assertEquals(700.0, customState.pieChartTotal, 0.01)
        assertEquals(ExpenseCategory.HEALTH, customState.pieCategorySummaries.first().category)
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @Test
  fun `google sign-in resolves default_web_client_id and formats diagnostic errors`() {
    val webClientId = GoogleDriveBackupManager.resolveWebClientId(context)
    assertEquals(
      "168215351834-i5kf8p0cmbej4ku14m48n5nq59so8u99.apps.googleusercontent.com",
      webClientId,
    )

    val cancelEn =
      GoogleDriveBackupManager.formatSignInErrorMessage(
        GetCredentialCancellationException("Activity is cancelled by the user."),
        AppLanguage.ENGLISH,
      )
    assertTrue(cancelEn.contains("cancelled", ignoreCase = true))

    val noCredBn =
      GoogleDriveBackupManager.formatSignInErrorMessage(
        NoCredentialException("No credentials available"),
        AppLanguage.BENGALI,
      )
    assertTrue(noCredBn.contains("Google অ্যাকাউন্ট"))

    val devErrEn =
      GoogleDriveBackupManager.formatDriveErrorMessage(
        ApiException(Status(CommonStatusCodes.DEVELOPER_ERROR)),
        AppLanguage.ENGLISH,
      )
    assertTrue(devErrEn.contains("10"))
    assertTrue(devErrEn.contains("DEVELOPER_ERROR"))
  }

  @Test
  fun `todo items backup v6 roundtrip and legacy backup safely ignores notes and checklists`() =
    runTest {
      repository.saveTodoItem(
        TodoItemEntity(
          title = "বিদ্যুৎ বিল জমা",
          note = "মিটার নম্বর ১২৩৪",
          createdDateIso = "2026-11-18",
          reminderDateIso = "2026-11-19",
          reminderTime = "09:00",
          repeatRule = ReminderRepeat.MONTHLY.name,
        )
      )

      val exported = repository.exportBackupJson("2026-11-18")
      val exportedRoot = org.json.JSONObject(exported)
      assertEquals(11, exportedRoot.getInt("version"))
      assertTrue(exportedRoot.has("todoItems"))
      assertTrue(exportedRoot.has("categories"))
      assertTrue(exportedRoot.has("incomes"))
      assertTrue(exportedRoot.has("recurringRules"))
      assertEquals(false, exportedRoot.has("assistantItems"))

      val decoded = BackupJsonCodec.decode(exported).getOrThrow()
      assertEquals(1, decoded.todoItems.size)

      repository.clearAllUserData()
      assertTrue(repository.getAllTodoItemsSnapshot().isEmpty())

      repository.replaceAllDataFromBackup(decoded)
      val restored = repository.getAllTodoItemsSnapshot()
      assertEquals(1, restored.size)
      val todo = restored.first()
      assertEquals("বিদ্যুৎ বিল জমা", todo.title)
      assertEquals("মিটার নম্বর ১২৩৪", todo.note)
      assertEquals("2026-11-19", todo.reminderDateIso)
      assertEquals("09:00", todo.reminderTime)
      assertEquals(ReminderRepeat.MONTHLY, todo.repeatEnum)
      assertEquals("RRULE:FREQ=MONTHLY", todo.repeatEnum.rrule)

      // Legacy v5 backup containing NOTE, TODO, CHECKLIST in assistantItems plus legacy notes/checklists arrays
      val legacyV5Json =
        """
        {
          "version": 5,
          "exportedDateIso": "2026-11-18",
          "expenses": [],
          "shoppingItems": [],
          "monthlyBudgets": [],
          "notes": [{"title": "পুরনো নোট", "content": "থাকবে না"}],
          "checklists": [{"title": "পুরনো চেকলিস্ট"}],
          "assistantItems": [
            {"id": 1, "type": "NOTE", "title": "মিটার নোট", "content": "১২৩৪৫৬", "checklistItemsJson": "[]", "isDone": false, "createdDateIso": "2026-11-18"},
            {"id": 2, "type": "TODO", "title": "গ্যাস বিল", "content": "অনলাইনে দিন", "checklistItemsJson": "[]", "isDone": false, "createdDateIso": "2026-11-18", "reminderDateIso": "2026-11-20", "reminderTime": "10:00", "repeatRule": "NONE"},
            {"id": 3, "type": "CHECKLIST", "title": "ভ্রমণ তালিকা", "content": "", "checklistItemsJson": "[{\"id\":\"s1\",\"text\":\"ব্যাগ\",\"isDone\":false}]", "isDone": false, "createdDateIso": "2026-11-18"}
          ]
        }
        """.trimIndent()
      val legacyDecoded = BackupJsonCodec.decode(legacyV5Json).getOrThrow()
      assertEquals(1, legacyDecoded.todoItems.size)
      assertEquals("গ্যাস বিল", legacyDecoded.todoItems.first().title)
      assertEquals("অনলাইনে দিন", legacyDecoded.todoItems.first().note)
    }

  @Test
  fun `reminder classifier detects overdue due and upcoming items and computes weekly repeat`() {
    val items =
      listOf(
        TodoItemEntity(
          id = 1L,
          title = "বকেয়া কাজ",
          createdDateIso = "2026-11-17",
          reminderDateIso = "2026-11-18",
          reminderTime = "08:30",
        ),
        TodoItemEntity(
          id = 2L,
          title = "রাতের কাজ",
          createdDateIso = "2026-11-18",
          reminderDateIso = "2026-11-18",
          reminderTime = "22:00",
        ),
      )

    val dueSnapshot =
      ReminderNotificationHelper.classifyReminders(
        items = items,
        currentDateIso = "2026-11-18",
        currentTimeHm = "09:00",
      )
    assertEquals(1, dueSnapshot.overdueItems.size)
    assertEquals("বকেয়া কাজ", dueSnapshot.overdueItems.first().title)
    assertEquals(1, dueSnapshot.newlyDueToAlert.size)
    assertEquals(1, dueSnapshot.todayUpcomingItems.size)
    assertEquals("রাতের কাজ", dueSnapshot.todayUpcomingItems.first().title)
    assertEquals(
      "2026-11-25",
      ReminderNotificationHelper.nextOccurrenceDateIso("2026-11-18", ReminderRepeat.WEEKLY),
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `viewmodel todo complete delete undo and reminder evaluation post and cancel notifications`() = runTest {
    val testDispatcher = UnconfinedTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    val store = ViewModelStore()
    try {
      val app = context as android.app.Application
      Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val shadowNm = Shadows.shadowOf(nm)

      val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
      val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

      viewModel.saveTodoItem(
        editingId = null,
        title = "পানির বিল জমা",
        note = "বিকাশে পেমেন্ট",
        reminderDateIso = "2026-11-18",
        reminderTime = "09:00",
        repeat = ReminderRepeat.NONE,
      )

      val withTodo = viewModel.uiState.first { it.todoItems.size == 1 }
      val savedTodo = withTodo.todoItems.first()
      assertEquals("বিকাশে পেমেন্ট", savedTodo.note)

      viewModel.evaluateDueReminders(overrideDateIso = "2026-11-18", overrideTimeHm = "09:05")
      val triggered = viewModel.uiState.first {
        it.todoItems.firstOrNull()?.lastTriggeredKey == "2026-11-18T09:00"
      }
      assertEquals(1, triggered.todoItems.size)
      assertTrue(shadowNm.allNotifications.isNotEmpty())

      // Completing cancels notification cleanly
      viewModel.toggleTodoItemDone(triggered.todoItems.first())
      val completedState = viewModel.uiState.first { it.todoItems.firstOrNull()?.isDone == true }
      assertTrue(completedState.todoItems.first().isDone)
      assertNull(shadowNm.getNotification(ReminderNotificationHelper.notificationIdForTask(savedTodo.id)))

      // Deleting emits undo item and removes from list; restore brings it back
      val completedItem = completedState.todoItems.first()
      viewModel.deleteTodoItem(completedItem)
      val deletedState = viewModel.uiState.first { it.todoItems.isEmpty() }
      assertTrue(deletedState.todoItems.isEmpty())

      viewModel.restoreDeletedTodoItem(completedItem)
      val restoredState = viewModel.uiState.first { it.todoItems.size == 1 }
      assertEquals("পানির বিল জমা", restoredState.todoItems.first().title)
    } finally {
      store.clear()
      Dispatchers.resetMain()
    }
  }


  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `categories support 16 defaults custom create edit hide reorder csv backup and reassign delete`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        repository.ensureCategoriesSeeded()
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

        val initialLoaded = viewModel.uiState.first { it.categories.size >= 16 }
        assertEquals(16, initialLoaded.categories.count { it.isDefault })
        assertTrue(initialLoaded.categories.any { it.bengaliName == "শিক্ষা" && it.isDefault })
        assertTrue(initialLoaded.categories.any { it.bengaliName == "ঋণ পরিশোধ" && it.isDefault })

        // Built-in default categories cannot be deleted even directly via repository
        val foodDefault = initialLoaded.categories.first { it.key == ExpenseCategory.FOOD.name }
        assertEquals(false, repository.deleteCategoryAndReassign(foodDefault.id, null))

        // Create two custom categories ("ফ্রিল্যান্স" and "শখ") and edit built-in "TRANSPORT"
        viewModel.saveCustomCategory(
          editingKey = null,
          nameBn = "ফ্রিল্যান্স",
          nameEn = "Freelance",
          iconKey = CategoryIconChoice.WORK.key,
          colorHex = 0xFF3F51B5L,
          placeLabel = "ক্লায়েন্ট / সাইট",
          namePlaceholder = "যেমন: সার্ভার, টুল",
        )
        viewModel.saveCustomCategory(
          editingKey = null,
          nameBn = "শখ",
          nameEn = "Hobby",
          iconKey = CategoryIconChoice.PALETTE.key,
          colorHex = 0xFF7B57B8L,
          placeLabel = "স্টুডিও",
          namePlaceholder = "যেমন: রঙ, ব্রাশ",
        )
        viewModel.saveCustomCategory(
          editingKey = ExpenseCategory.TRANSPORT.name,
          nameBn = "যাতায়াত ও ভাড়া",
          nameEn = "Commute",
          iconKey = CategoryIconChoice.BUS.key,
          colorHex = 0xFF2B7A9EL,
          placeLabel = "রুট",
          namePlaceholder = "যেমন: বাস, মেট্রো",
        )

        val withCustomState =
          viewModel.uiState.first { state ->
            state.categories.any { it.bengaliName == "ফ্রিল্যান্স" && it.isCustom } &&
              state.categories.any { it.bengaliName == "শখ" && it.isCustom } &&
              state.categories.any {
                it.key == ExpenseCategory.TRANSPORT.name &&
                  it.isCustomizedBuiltIn &&
                  it.bengaliName == "যাতায়াত ও ভাড়া"
              }
          }
        val freelanceCat = withCustomState.categories.first { it.bengaliName == "ফ্রিল্যান্স" }
        val hobbyCat = withCustomState.categories.first { it.bengaliName == "শখ" }

        // Save expenses under custom categories
        val today = BengaliFormatters.currentDateIso()
        viewModel.saveExpense(
          editingId = null,
          amount = 650.0,
          itemName = "ডোমেইন রিনিউ",
          categoryKey = freelanceCat.key,
          place = "নেমচিপ",
          note = "",
          dateIso = today,
          isNeeded = true,
        )
        viewModel.saveExpense(
          editingId = null,
          amount = 350.0,
          itemName = "স্কেচ বুক",
          categoryKey = hobbyCat.key,
          place = "শিল্পকলা",
          note = "",
          dateIso = today,
          isNeeded = false,
        )

        // Filter monthly expenses by custom category key
        viewModel.setCategoryFilterKey(freelanceCat.key)
        val filteredState =
          viewModel.uiState.first { state ->
            state.selectedCategoryFilterKey == freelanceCat.key &&
              state.filteredMonthlyExpenses.size == 1 &&
              state.monthlyExpenses.any { it.itemName == "ডোমেইন রিনিউ" && it.id > 0L } &&
              state.monthlyExpenses.any { it.itemName == "স্কেচ বুক" && it.id > 0L } &&
              state.pieCategorySummaries.any { it.categoryItem.key == freelanceCat.key }
          }
        assertEquals("ডোমেইন রিনিউ", filteredState.filteredMonthlyExpenses.first().itemName)
        val freelancePieSummary =
          filteredState.pieCategorySummaries.first { it.categoryItem.key == freelanceCat.key }
        assertEquals(650.0, freelancePieSummary.total, 0.01)
        assertEquals("ফ্রিল্যান্স", freelancePieSummary.categoryItem.label(AppLanguage.BENGALI))

        // CSV resolves custom category label
        val allExpenses = repository.getAllExpensesSnapshot()
        val csv =
          CsvExporter.exportExpensesToCsv(
            allExpenses,
            AppLanguage.BENGALI,
            filteredState.categories,
          )
        assertTrue(csv.contains("ফ্রিল্যান্স"))
        assertTrue(csv.contains("শখ"))

        // Hide/show removes from visibleCategories but keeps in full categories list
        viewModel.toggleCategoryHidden(hobbyCat.id, true)
        val hiddenState =
          viewModel.uiState.first { state ->
            state.categories.any { it.id == hobbyCat.id && it.isHidden } &&
              state.visibleCategories.none { it.id == hobbyCat.id }
          }
        assertTrue(hiddenState.entryCategories.none { it.id == hobbyCat.id })
        viewModel.toggleCategoryHidden(hobbyCat.id, false)
        viewModel.uiState.first { state ->
          state.visibleCategories.any { it.id == hobbyCat.id && !it.isHidden }
        }

        // Reordering persists custom order
        val reorderedIds = listOf(hobbyCat.id) + withCustomState.categories.map { it.id }.filterNot { it == hobbyCat.id }
        viewModel.reorderCategories(reorderedIds)
        val reorderedState = viewModel.uiState.first { it.categories.firstOrNull()?.id == hobbyCat.id }
        assertEquals(hobbyCat.id, reorderedState.categories.first().id)

        // Backup roundtrip preserves all Room categories and custom-key expenses
        val backupJson = repository.exportBackupJson(todayIso = today)
        assertEquals(11, org.json.JSONObject(backupJson).getInt("version"))
        val decoded = BackupJsonCodec.decode(backupJson).getOrThrow()
        assertEquals(18, decoded.categories.count { !it.isIncome })
        assertEquals(4, decoded.categories.count { it.isIncome })
        assertTrue(decoded.expenses.any { it.category == freelanceCat.key })

        // Deleting a custom category safely reassigns its expenses to chosen target category (HOBBY)
        viewModel.deleteCustomCategoryAndReassign(freelanceCat.id, hobbyCat.id)
        val afterDelete =
          viewModel.uiState.first { state ->
            state.categories.none { it.id == freelanceCat.id } &&
              state.selectedCategoryFilterKey == null
          }
        assertTrue(afterDelete.categories.any { it.id == hobbyCat.id })
        val expensesAfterDelete = repository.getAllExpensesSnapshot()
        val reassignedDomain = expensesAfterDelete.first { it.itemName == "ডোমেইন রিনিউ" }
        assertEquals(hobbyCat.id, reassignedDomain.categoryId)
        assertEquals(hobbyCat.key, reassignedDomain.category)

        // Resetting edited built-in restores default name
        viewModel.deleteOrResetCategory(ExpenseCategory.TRANSPORT.name)
        val afterReset =
          viewModel.uiState.first { state ->
            val transport = state.categories.first { it.key == ExpenseCategory.TRANSPORT.name }
            !transport.isCustomizedBuiltIn && transport.bengaliName == "যাতায়াত"
          }
        assertEquals(
          "যাতায়াত",
          afterReset.categories.first { it.key == ExpenseCategory.TRANSPORT.name }.bengaliName,
        )
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `expense drafts auto-save separately for new and edit handle today rollover clear count and non-blocking backup restore`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

        // 1. Empty draft is not stored; populated draft sets hasUnsavedNewExpenseDraft immediately
        viewModel.saveExpenseDraft(null, ExpenseDraft())
        val noDraftState = viewModel.uiState.first { it.isProfileLoaded && !it.hasUnsavedNewExpenseDraft }
        assertEquals(null, noDraftState.newExpenseDraft)

        val previousDayTodayDraft =
          ExpenseDraft(
            amountText = "250",
            categoryKey = ExpenseCategory.TRANSPORT.name,
            itemName = "রিকশা ভাড়া",
            place = "মিরপুর → ফার্মগেট",
            note = "সকালের",
            isNeeded = true,
            dateMode = DraftDateMode.TODAY,
            dateIso = "2026-11-10",
          )
        assertEquals(5, previousDayTodayDraft.populatedFieldCount())
        assertEquals(1, ExpenseDraft(amountText = "50").populatedFieldCount())
        val today = BengaliFormatters.currentDateIso()
        // If user selected "আজ" on a previous day, opening restores as today's date
        assertEquals(today, previousDayTodayDraft.resolvedDateIso(today))
        // Explicit custom/yesterday date keeps stored dateIso
        assertEquals(
          "2026-11-10",
          previousDayTodayDraft.copy(dateMode = DraftDateMode.CUSTOM).resolvedDateIso(today),
        )

        viewModel.saveExpenseDraft(null, previousDayTodayDraft)
        val withNewDraft =
          viewModel.uiState.first {
            it.hasUnsavedNewExpenseDraft && it.newExpenseDraft?.itemName == "রিকশা ভাড়া"
          }
        assertEquals("250", withNewDraft.newExpenseDraft!!.amountText)

        // 2. Saving a separate edit draft for expense #42 never overwrites new-expense draft
        val editDraft42 =
          ExpenseDraft(
            amountText = "480",
            categoryKey = ExpenseCategory.FOOD.name,
            itemName = "দুপুরের খাবার",
            place = "রেস্টুরেন্ট",
            isNeeded = false,
            dateMode = DraftDateMode.YESTERDAY,
            dateIso = "2026-11-17",
          )
        viewModel.saveExpenseDraft(42L, editDraft42)
        val withBothDrafts =
          viewModel.uiState.first {
            it.hasUnsavedNewExpenseDraft && it.editExpenseDrafts[42L]?.amountText == "480"
          }
        assertEquals("রিকশা ভাড়া", withBothDrafts.newExpenseDraft!!.itemName)
        assertEquals("480", withBothDrafts.editExpenseDrafts[42L]!!.amountText)

        // 3. Backup includes drafts when present and omits when empty
        val backupWithDraft =
          repository.exportBackupJson(
            todayIso = today,
            expenseDraft = withBothDrafts.newExpenseDraft,
            expenseEditDrafts = withBothDrafts.editExpenseDrafts,
          )
        val rootWithDraft = org.json.JSONObject(backupWithDraft)
        assertTrue(rootWithDraft.has("expenseDraft"))
        assertTrue(rootWithDraft.has("expenseEditDrafts"))

        val backupWithoutDraft = repository.exportBackupJson(todayIso = today)
        val rootWithoutDraft = org.json.JSONObject(backupWithoutDraft)
        assertEquals(false, rootWithoutDraft.has("expenseDraft"))
        assertEquals(false, rootWithoutDraft.has("expenseEditDrafts"))

        // Malformed draft JSON inside a backup must NEVER block decoding/restoring
        rootWithDraft.put("expenseDraft", "corrupted-not-an-object")
        val decodedFaultTolerant = BackupJsonCodec.decode(rootWithDraft.toString()).getOrThrow()
        assertEquals(null, decodedFaultTolerant.expenseDraft)
        assertEquals("480", decodedFaultTolerant.expenseEditDrafts[42L]?.amountText)

        // Saving new expense clears new-expense draft while preserving edit draft #42
        viewModel.saveExpense(
          editingId = null,
          amount = 250.0,
          itemName = "রিকশা ভাড়া",
          categoryKey = ExpenseCategory.TRANSPORT.name,
          place = "মিরপুর → ফার্মগেট",
          note = "সকালের",
          dateIso = today,
          isNeeded = true,
        )
        val afterSaveNew =
          viewModel.uiState.first { !it.hasUnsavedNewExpenseDraft && it.todayExpenses.isNotEmpty() }
        assertEquals(null, afterSaveNew.newExpenseDraft)
        assertEquals("480", afterSaveNew.editExpenseDrafts[42L]?.amountText)

        // Clearing edit draft removes only edit draft #42
        viewModel.clearExpenseDraft(42L)
        val afterClearEdit = viewModel.uiState.first { !it.editExpenseDrafts.containsKey(42L) }
        assertTrue(afterClearEdit.editExpenseDrafts.isEmpty())
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @Test
  fun `room migration 4 to 12 preserves todo items seeds 16 categories backfills categoryId and preserves expenses`() =
    runTest {
      val dbFile = context.getDatabasePath("test_migration_4_12.db")
      if (dbFile.exists()) dbFile.delete()
      dbFile.parentFile?.mkdirs()

      // Seed a realistic version-4 SQLite database on disk
      val v4Db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
      try {
        v4Db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `expenses` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `amount` REAL NOT NULL,
            `itemName` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `place` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `dateIso` TEXT NOT NULL,
            `yearMonth` TEXT NOT NULL,
            `isNeeded` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        v4Db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_yearMonth` ON `expenses` (`yearMonth`)")
        v4Db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_dateIso` ON `expenses` (`dateIso`)")
        v4Db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `shopping_items` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `estimatedPrice` REAL NOT NULL,
            `category` TEXT NOT NULL,
            `place` TEXT NOT NULL,
            `isBought` INTEGER NOT NULL,
            `linkedExpenseId` INTEGER,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        v4Db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `monthly_budgets` (
            `yearMonth` TEXT NOT NULL,
            `limitAmount` REAL NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            PRIMARY KEY(`yearMonth`)
          )
          """.trimIndent()
        )
        v4Db.execSQL(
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
        v4Db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `assistant_chat_messages` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `role` TEXT NOT NULL,
            `text` TEXT NOT NULL,
            `actionSummary` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL,
            `isError` INTEGER NOT NULL,
            `retryUserMessage` TEXT,
            `showGoogleSignInCta` INTEGER NOT NULL,
            `visualJson` TEXT NOT NULL DEFAULT ''
          )
          """.trimIndent()
        )
        v4Db.execSQL(
          "INSERT INTO expenses (amount, itemName, category, place, note, dateIso, yearMonth, isNeeded, createdAt) " +
            "VALUES (120.0, 'রিকশা', 'TRANSPORT', 'মিরপুর', '', '2026-11-19', '2026-11', 1, 1000)"
        )
        v4Db.execSQL(
          "INSERT INTO assistant_items (type, title, content, checklistItemsJson, isDone, createdDateIso, createdAt, reminderDateIso, reminderTime, repeatRule) " +
            "VALUES ('NOTE', 'নোট আইটেম', 'মুছে যাবে', '[]', 0, '2026-11-19', 1000, NULL, NULL, 'NONE')"
        )
        v4Db.execSQL(
          "INSERT INTO assistant_items (type, title, content, checklistItemsJson, isDone, createdDateIso, createdAt, reminderDateIso, reminderTime, repeatRule) " +
            "VALUES ('TODO', 'বিদ্যুৎ বিল', 'অনলাইনে পে', '[]', 0, '2026-11-19', 1000, '2026-11-20', '10:00', 'NONE')"
        )
        v4Db.execSQL(
          "INSERT INTO assistant_items (type, title, content, checklistItemsJson, isDone, createdDateIso, createdAt, reminderDateIso, reminderTime, repeatRule) " +
            "VALUES ('CHECKLIST', 'চেকলিস্ট আইটেম', '', '[]', 0, '2026-11-19', 1000, NULL, NULL, 'NONE')"
        )
        v4Db.execSQL(
          "INSERT INTO assistant_chat_messages (role, text, actionSummary, timestamp, isError, showGoogleSignInCta) " +
            "VALUES ('user', 'hello', '', 1000, 0, 0)"
        )
        v4Db.version = 4
      } finally {
        v4Db.close()
      }

      val migratedDb =
        Room.databaseBuilder(context, AppDatabase::class.java, dbFile.name)
          .addMigrations(
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
            AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13,
            AppDatabase.MIGRATION_13_14,
            AppDatabase.MIGRATION_14_15,
            AppDatabase.MIGRATION_15_16,
            AppDatabase.MIGRATION_16_17,
          )
          .allowMainThreadQueries()
          .build()
      try {
        val categories = migratedDb.categoryDao().getAllCategoriesSnapshot()
        assertEquals(16, categories.count { !it.isIncome })
        assertEquals(4, categories.count { it.isIncome })
        val transportCat = categories.first { it.legacyKey == ExpenseCategory.TRANSPORT.name }

        val expenses = migratedDb.expenseDao().observeAllExpenses().first()
        assertEquals(1, expenses.size)
        assertEquals("রিকশা", expenses.first().itemName)
        assertEquals(transportCat.id, expenses.first().categoryId)
        assertEquals(false, expenses.first().isAutoCreated)
        assertNull(expenses.first().recurringRuleId)

        // Only the TODO item must survive into todo_items; NOTE and CHECKLIST must not
        val todos = migratedDb.todoDao().getAllTodosSnapshot()
        assertEquals(1, todos.size)
        assertEquals("বিদ্যুৎ বিল", todos.first().title)
        assertEquals("অনলাইনে পে", todos.first().note)

        // Verify income and recurring_rules tables exist and work cleanly after migration 12 -> 13
        val salaryCat =
          categories.first { it.isIncome && it.legacyKey == IncomeCategory.SALARY.legacyKey }
        migratedDb
          .incomeDao()
          .insertIncome(
            IncomeEntity(
              amount = 25000.0,
              sourceName = "মাসিক বেতন",
              category = salaryCat.legacyKey ?: IncomeCategory.SALARY.name,
              categoryId = salaryCat.id,
              note = "",
              dateIso = "2026-11-20",
              yearMonth = "2026-11",
            )
          )
        assertEquals(1, migratedDb.incomeDao().getAllIncomesSnapshot().size)

        // Verify assistant_items, assistant_chat_messages and all 7 Screen Time tables were dropped
        val rawSqlite = migratedDb.openHelper.writableDatabase
        listOf(
            "income",
            "recurring_rules",
          )
          .forEach { table ->
            rawSqlite
              .query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
              .use { cursor -> assertEquals("Missing table $table", 1, cursor.count) }
          }
        listOf(
            "assistant_items",
            "assistant_chat_messages",
            "app_limits",
            "focus_modes",
            "bedtime_config",
            "daily_screen_time_stats",
            "app_daily_runtime_state",
            "screen_time_unlock_history",
            "screen_time_block_history",
          )
          .forEach { table ->
            rawSqlite
              .query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
              .use { cursor -> assertEquals("Table $table should be dropped", 0, cursor.count) }
          }

        // Verify performance indexes exist on expenses, todo_items, and categories tables
        listOf(
            "index_expenses_yearMonth",
            "index_expenses_dateIso",
            "index_expenses_category",
            "index_expenses_categoryId",
            "index_expenses_itemName",
            "index_todo_items_isDone",
            "index_todo_items_reminderDateIso",
            "index_categories_sortOrder",
            "index_categories_legacyKey",
            "index_income_yearMonth",
            "index_income_dateIso",
          )
          .forEach { idx ->
            rawSqlite
              .query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'")
              .use { cursor -> assertEquals("Missing index $idx", 1, cursor.count) }
          }
      } finally {
        migratedDb.close()
        dbFile.delete()
      }
    }

  @Test
  fun `task reminder scheduler schedules and cancels reminders without exact alarm permission`() {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val futureTodo =
      TodoItemEntity(
        id = 17L,
        title = "বাসা ভাড়া",
        note = "মাসিক",
        createdDateIso = "2099-01-01",
        reminderDateIso = "2099-01-02",
        reminderTime = "09:30",
        repeatRule = ReminderRepeat.MONTHLY.name,
      )
    TaskReminderScheduler.scheduleTaskReminder(context, futureTodo)
    assertEquals(1, shadowAlarm.scheduledAlarms.size)

    val expectedTrigger = TaskReminderScheduler.computeTriggerMillis("2099-01-02", "09:30")!!
    assertEquals(expectedTrigger, shadowAlarm.scheduledAlarms.first().triggerAtMs)

    // Completing or deleting cancels the alarm cleanly
    TaskReminderScheduler.cancelTaskReminder(context, 17L)
    assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
  }

  @Test
  fun `notification channels delete old silent and screen time channels leaving only reminders`() {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // Seed old & removed screen time channel IDs
    ReminderNotificationHelper.OLD_CHANNEL_IDS.forEach { oldId ->
      nm.createNotificationChannel(
        NotificationChannel(oldId, "Old", NotificationManager.IMPORTANCE_LOW)
      )
    }

    ReminderNotificationHelper.ensureChannel(context, AppLanguage.BENGALI)

    // Old & removed screen time channels must all be deleted
    ReminderNotificationHelper.OLD_CHANNEL_IDS.forEach { oldId ->
      assertNull("Removed channel $oldId should be deleted", nm.getNotificationChannel(oldId))
    }

    // Active reminders channel: HIGH, sound, vibration, lights, public, badge, bypassDnd=false
    val reminders = nm.getNotificationChannel(ReminderNotificationHelper.CHANNEL_REMINDERS_ID)
    assertNotNull(reminders)
    assertEquals(NotificationManager.IMPORTANCE_HIGH, reminders!!.importance)
    assertNotNull(reminders.sound)
    assertTrue(reminders.shouldVibrate())
    assertArrayEquals(ReminderNotificationHelper.REMINDER_VIBRATION_PATTERN, reminders.vibrationPattern)
    assertTrue(reminders.shouldShowLights())
    assertEquals(Notification.VISIBILITY_PUBLIC, reminders.lockscreenVisibility)
    assertTrue(reminders.canShowBadge())
    assertEquals(false, reminders.canBypassDnd())
  }

  @Test
  fun `reminder notification and test notification use reminders channel and actions`() {
    val app = context as android.app.Application
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)

    val item =
      TodoItemEntity(
        id = 42L,
        title = "গ্যাস বিল জমা",
        note = "মাসিক বিল পরিশোধ",
        createdDateIso = "2026-11-21",
        reminderDateIso = "2026-11-22",
        reminderTime = "10:15",
      )
    ReminderNotificationHelper.showReminderNotification(context, item, AppLanguage.BENGALI)

    val posted = shadowNm.allNotifications.last()
    assertEquals(ReminderNotificationHelper.CHANNEL_REMINDERS_ID, posted.channelId)
    assertEquals(NotificationCompat.CATEGORY_REMINDER, posted.category)
    assertEquals(2, posted.actions.size)
    assertEquals("সম্পন্ন", posted.actions[0].title.toString())
    assertEquals("১০ মিনিট পরে", posted.actions[1].title.toString())

    val contentShadow = Shadows.shadowOf(posted.contentIntent)
    assertEquals("tasks", contentShadow.savedIntent.getStringExtra(MainActivity.EXTRA_OPEN_ROUTE))
    assertEquals(42L, contentShadow.savedIntent.getLongExtra(MainActivity.EXTRA_OPEN_TASK_ID, -1L))

    assertTrue(ReminderNotificationHelper.sendTestNotification(context, AppLanguage.BENGALI))
    val health = ReminderNotificationHelper.inspectNotificationHealth(context, AppLanguage.BENGALI)
    assertTrue(health.hasPostNotificationPermission)
    assertEquals(1, health.channels.size)
    assertEquals(ReminderNotificationHelper.CHANNEL_REMINDERS_ID, health.channels.first().channelId)
    assertEquals(false, health.anyAlertChannelMutedOrBlocked)
  }

  @Test
  fun `backup decoder ignores legacy screenTimeBackup payload cleanly`() {
    val legacyV4Json =
      """
      {
        "version": 4,
        "exportedAtIso": "2026-11-20",
        "expenses": [
          {
            "amount": 250.0,
            "itemName": "বই",
            "category": "EDUCATION",
            "place": "নীলক্ষেত",
            "note": "",
            "dateIso": "2026-11-20",
            "yearMonth": "2026-11",
            "isNeeded": true,
            "createdAt": 1000
          }
        ],
        "shoppingItems": [],
        "monthlyBudgets": [],
        "assistantItems": [],
        "screenTimeBackup": {
          "dailyGoalMinutes": 180,
          "appLimits": [{"packageName": "com.video.app", "dailyLimitMinutes": 30}]
        }
      }
      """.trimIndent()
    val decoded = BackupJsonCodec.decode(legacyV4Json).getOrThrow()
    assertEquals(1, decoded.expenses.size)
    assertEquals("বই", decoded.expenses.first().itemName)
    assertEquals(250.0, decoded.expenses.first().amount, 0.01)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `viewmodel saveExpense and deleteExpense update filtered totals cleanly without divide-by-zero`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]
        val today = BengaliFormatters.currentDateIso()

        viewModel.saveExpense(
          editingId = null,
          amount = 320.0,
          itemName = "সবজি",
          category = ExpenseCategory.GROCERIES,
          place = "বাজার",
          note = "",
          dateIso = today,
          isNeeded = true,
        )

        val afterAdd =
          viewModel.uiState.first { it.todayExpenses.any { exp -> exp.itemName == "সবজি" } }
        assertEquals(320.0, afterAdd.todayTotal, 0.01)
        assertEquals(320.0, afterAdd.filteredTodayTotal, 0.01)
        assertEquals(0f, afterAdd.budgetProgressRatio, 0.001f)

        val savedExp = afterAdd.todayExpenses.first { it.itemName == "সবজি" }
        viewModel.deleteExpense(savedExp)
        val afterDelete =
          viewModel.uiState.first { it.todayExpenses.none { exp -> exp.itemName == "সবজি" } }
        assertEquals(0.0, afterDelete.todayTotal, 0.01)
        assertEquals(0.0, afterDelete.filteredTodayTotal, 0.01)
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @Test
  fun `preferences cleanupLegacyScreenTimePreferences preserves normal app settings`() = runTest {
    preferencesRepository.setProfileName("পরীক্ষা")
    preferencesRepository.cleanupLegacyScreenTimePreferences()
    assertEquals("পরীক্ষা", preferencesRepository.userProfile.first().name)
  }

  @Test
  fun `task reminder snooze action schedules snooze alarm 10 minutes ahead`() {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val snoozeIntent =
      Intent(context, TaskReminderActionReceiver::class.java).apply {
        action = TaskReminderActionReceiver.ACTION_SNOOZE_10M
        putExtra(TaskReminderScheduler.EXTRA_TASK_ID, 55L)
        putExtra(TaskReminderActionReceiver.EXTRA_NOTIFICATION_ID, 10_055)
      }
    val before = System.currentTimeMillis()
    TaskReminderActionReceiver().onReceive(context, snoozeIntent)
    val deadline = System.currentTimeMillis() + 3_000L
    while (shadowAlarm.scheduledAlarms.isEmpty() && System.currentTimeMillis() < deadline) {
      Thread.sleep(20L)
    }
    val after = System.currentTimeMillis()

    assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())
    val snoozeAlarm = shadowAlarm.scheduledAlarms.last()
    assertTrue(snoozeAlarm.triggerAtMs >= before + 9 * 60_000L)
    assertTrue(snoozeAlarm.triggerAtMs <= after + 11 * 60_000L)
    @Suppress("DEPRECATION")
    val opShadow = Shadows.shadowOf(snoozeAlarm.operation)
    assertEquals(55L, opShadow.savedIntent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, -1L))
    assertTrue(opShadow.savedIntent.getBooleanExtra(TaskReminderScheduler.EXTRA_IS_SNOOZE, false))
  }

  @Test
  fun `monthly pdf generator creates valid multi-page PDF document in Bengali and English`() {
    val categories = CategoryCatalog.defaultEntities().map(CategoryCatalog::fromEntity)
    val foodCat = categories.first { it.key == ExpenseCategory.FOOD.name }
    val transportCat = categories.first { it.key == ExpenseCategory.TRANSPORT.name }
    val expenses =
      (1..42).map { i ->
        val day = ((i - 1) % 28 + 1).toString().padStart(2, '0')
        ExpenseEntity(
          id = i.toLong(),
          amount = 150.0 + i * 5.0,
          itemName = "খরচ #$i",
          category = if (i % 2 == 0) ExpenseCategory.FOOD.name else ExpenseCategory.TRANSPORT.name,
          categoryId = if (i % 2 == 0) foodCat.id else transportCat.id,
          place = if (i % 2 == 0) "হোটেল" else "মিরপুর",
          note = "",
          dateIso = "2026-11-$day",
          yearMonth = "2026-11",
          isNeeded = i % 3 != 0,
        )
      }
    val total = expenses.sumOf { it.amount }
    val foodTotal = expenses.filter { it.categoryId == foodCat.id }.sumOf { it.amount }
    val transportTotal = total - foodTotal

    val bnInput =
      MonthlyPdfReportInput(
        yearMonth = "2026-11",
        profileName = "পিয়াশ",
        generatedDateIso = "2026-11-30",
        language = AppLanguage.BENGALI,
        monthlyTotal = total,
        monthlyNeededTotal = expenses.filter { it.isNeeded }.sumOf { it.amount },
        monthlyUnneededTotal = expenses.filter { !it.isNeeded }.sumOf { it.amount },
        monthlyBudget = MonthlyBudgetEntity("2026-11", 20000.0, 0L),
        dailyAvg = total / 30.0,
        totalEntries = expenses.size,
        categories = categories,
        categorySummaries =
          listOf(
            CategorySummary(foodCat, foodTotal, (foodTotal / total).toFloat(), 21),
            CategorySummary(transportCat, transportTotal, (transportTotal / total).toFloat(), 21),
          ),
        dailyPoints =
          (1..30).map { d ->
            DailySpendingPoint(
              dayOfMonth = d,
              dateIso = "2026-11-${d.toString().padStart(2, '0')}",
              total = if (d <= 28) 250.0 else 0.0,
            )
          },
        topItems = listOf(ItemPurchaseSummary("খরচ #1", 155.0, 0.05f, 1)),
        topPlaces = listOf(PlaceSummary("হোটেল", foodTotal, 0.5f, 21)),
        expenses = expenses,
        includeFullExpenseList = true,
      )

    val bnPlans = MonthlyPdfGenerator.buildPagePlans(context, bnInput)
    assertTrue("Expected multi-page PDF for 42 expenses, got ${bnPlans.size}", bnPlans.size >= 2)
    val bitmap = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    bnPlans.forEachIndexed { idx, plan ->
      MonthlyPdfGenerator.renderPlanToCanvas(
        context = context,
        canvas = canvas,
        plan = plan,
        pageNumber = idx + 1,
        totalPages = bnPlans.size,
        language = AppLanguage.BENGALI,
      )
    }
    bitmap.recycle()

    val enPlans =
      MonthlyPdfGenerator.buildPagePlans(
        context,
        bnInput.copy(language = AppLanguage.ENGLISH, includeFullExpenseList = false),
      )
    assertTrue(enPlans.isNotEmpty())
    val enBitmap = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
    val enCanvas = android.graphics.Canvas(enBitmap)
    enPlans.forEachIndexed { idx, plan ->
      MonthlyPdfGenerator.renderPlanToCanvas(
        context = context,
        canvas = enCanvas,
        plan = plan,
        pageNumber = idx + 1,
        totalPages = enPlans.size,
        language = AppLanguage.ENGLISH,
      )
    }
    enBitmap.recycle()
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `income entries compute positive and negative savings export csv and pdf and roundtrip backup v8`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        repository.ensureCategoriesSeeded()
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]
        val today = BengaliFormatters.currentDateIso()

        viewModel.saveIncome(
          editingId = null,
          amount = 20000.0,
          sourceName = "মাসিক বেতন",
          categoryKey = IncomeCategory.SALARY.name,
          note = "নভেম্বর",
          dateIso = today,
        )
        viewModel.saveExpense(
          editingId = null,
          amount = 8000.0,
          itemName = "বাসা ভাড়া",
          categoryKey = ExpenseCategory.RENT.name,
          place = "মিরপুর",
          note = "",
          dateIso = today,
          isNeeded = true,
        )

        val positiveState =
          viewModel.uiState.first {
            it.monthlyIncomeTotal == 20000.0 && it.monthlyTotal == 8000.0 && it.monthlyIncomes.size == 1
          }
        assertEquals(12000.0, positiveState.monthlySavings, 0.01)
        assertEquals(60f, positiveState.monthlySavingsPercent, 0.1f)
        assertEquals(6, positiveState.sixMonthIncomeExpensePoints.size)

        // Exceed expenses past income -> negative savings
        viewModel.saveExpense(
          editingId = null,
          amount = 15000.0,
          itemName = "ভ্রমণ",
          categoryKey = ExpenseCategory.OTHER.name,
          place = "কক্সবাজার",
          note = "",
          dateIso = today,
          isNeeded = false,
        )
        val negativeState = viewModel.uiState.first { it.monthlyTotal == 23000.0 }
        assertEquals(-3000.0, negativeState.monthlySavings, 0.01)

        // CSV contains both Expense and Income rows
        val csv =
          CsvExporter.exportExpensesToCsv(
            expenses = repository.getAllExpensesSnapshot(),
            language = AppLanguage.BENGALI,
            categories = negativeState.categories + negativeState.incomeCategories,
            incomes = negativeState.monthlyIncomes,
          )
        assertTrue(csv.contains("আয়"))
        assertTrue(csv.contains("মাসিক বেতন"))
        assertTrue(csv.contains("বাসা ভাড়া"))

        // Backup v8 preserves incomes & categories
        val json = repository.exportBackupJson(today)
        val decoded = BackupJsonCodec.decode(json).getOrThrow()
        assertEquals(1, decoded.incomes.size)
        assertEquals("মাসিক বেতন", decoded.incomes.first().sourceName)

        // Deleting income updates totals cleanly
        viewModel.deleteIncome(negativeState.monthlyIncomes.first())
        val afterDelete = viewModel.uiState.first { it.monthlyIncomes.isEmpty() }
        assertEquals(0.0, afterDelete.monthlyIncomeTotal, 0.01)
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `category monthly budgets compute ratios fire 80 and 100 alerts once per month and emit snackbar over 100`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val app = context as android.app.Application
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        repository.ensureCategoriesSeeded()
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]

        val loaded = viewModel.uiState.first { it.categories.isNotEmpty() }
        val foodCat = loaded.categories.first { it.key == ExpenseCategory.FOOD.name }
        viewModel.updateCategoryBudget(foodCat.id, 1000.0)
        viewModel.uiState.first {
          it.categories.firstOrNull { c -> c.id == foodCat.id }?.monthlyBudget == 1000.0
        }

        val snackbars = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
        val collectJob = kotlinx.coroutines.CoroutineScope(testDispatcher).launch {
          viewModel.snackbarMessages.collect { msg -> snackbars.value = snackbars.value + msg }
        }
        try {
          val today = BengaliFormatters.currentDateIso()
          // 85% triggers 80% alert once
          viewModel.saveExpense(null, 850.0, "দুপুরের খাবার", foodCat.key, "হোটেল", "", today, true)
          snackbars.first { it.size >= 1 }
          val state85 =
            viewModel.uiState.first { state ->
              state.categoryBudgetProgressList.any { it.categoryItem.id == foodCat.id && it.spent == 850.0 }
            }
          assertEquals(0.85f, state85.categoryBudgetProgressList.first().ratio, 0.01f)
          val alertCountAfter85 = shadowNm.allNotifications.size
          assertTrue(alertCountAfter85 >= 1)

          // Second expense at 90% must NOT duplicate 80% notification
          viewModel.saveExpense(null, 50.0, "চা", foodCat.key, "দোকান", "", today, true)
          snackbars.first { it.size >= 2 }
          viewModel.uiState.first { state ->
            state.categoryBudgetProgressList.any { it.categoryItem.id == foodCat.id && it.spent == 900.0 }
          }
          assertEquals(alertCountAfter85, shadowNm.allNotifications.size)

          // Crossing > 100% triggers 100% notification and exceeded snackbar
          viewModel.saveExpense(null, 200.0, "ডিনার", foodCat.key, "রেস্টুরেন্ট", "", today, false)
          val finalSnackbars = snackbars.first { it.size >= 3 }
          val state110 =
            viewModel.uiState.first { state ->
              state.categoryBudgetProgressList.any { it.categoryItem.id == foodCat.id && it.spent == 1100.0 }
            }
          assertEquals(1.1f, state110.categoryBudgetProgressList.first().ratio, 0.01f)
          assertTrue(shadowNm.allNotifications.size > alertCountAfter85)
          assertTrue(finalSnackbars.any { it.contains("এই ক্যাটাগরির বাজেট পার হয়েছে") })
        } finally {
          collectJob.cancel()
        }
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }

  @Test
  fun `recurring schedule engine handles daily weekly month-end clamping leap feb29 and reminders`() {
    val monthly31Rule =
      RecurringRuleEntity(
        id = 1L,
        itemName = "বাড়ি ভাড়া",
        amount = 15000.0,
        category = ExpenseCategory.RENT.name,
        categoryId = 1L,
        place = "মালিক",
        isNeeded = true,
        frequency = RecurringFrequency.MONTHLY.key,
        dayOfMonth = 31,
        startDateIso = "2026-01-31",
        remindDaysBefore = 3,
      )
    val febClamped = RecurringScheduleEngine.dueDatesUpTo(monthly31Rule, "2026-03-01")
    assertEquals(listOf("2026-01-31", "2026-02-28"), febClamped)

    val leapRule =
      monthly31Rule.copy(
        frequency = RecurringFrequency.YEARLY.key,
        monthOfYear = 2,
        dayOfMonth = 29,
        startDateIso = "2024-02-29",
      )
    val yearlyClamped = RecurringScheduleEngine.dueDatesUpTo(leapRule, "2026-03-01")
    assertEquals(listOf("2024-02-29", "2025-02-28", "2026-02-28"), yearlyClamped)

    val weeklyRule =
      monthly31Rule.copy(
        frequency = RecurringFrequency.WEEKLY.key,
        weekday = Calendar.FRIDAY,
        startDateIso = "2026-11-01",
      )
    val weeklyDue = RecurringScheduleEngine.dueDatesUpTo(weeklyRule, "2026-11-15")
    assertEquals(listOf("2026-11-06", "2026-11-13"), weeklyDue)

    val reminderRule =
      monthly31Rule.copy(
        dayOfMonth = 20,
        startDateIso = "2026-11-20",
        remindDaysBefore = 3,
      )
    assertEquals("2026-11-20", RecurringScheduleEngine.upcomingReminderDueDate(reminderRule, "2026-11-17"))
    assertNull(RecurringScheduleEngine.upcomingReminderDueDate(reminderRule, "2026-11-18"))
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `recurring coordinator creates auto expenses idempotently and cancel or delete handles entries`() =
    runTest {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      Dispatchers.setMain(testDispatcher)
      val store = ViewModelStore()
      try {
        val app = context as android.app.Application
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        repository.ensureCategoriesSeeded()
        val rentCat = repository.getAllCategoriesSnapshot().first { it.legacyKey == ExpenseCategory.RENT.name }

        val ruleId =
          repository.saveRecurringRule(
            RecurringRuleEntity(
              itemName = "ওয়াইফাই বিল",
              amount = 1000.0,
              category = rentCat.legacyKey ?: ExpenseCategory.BILLS.name,
              categoryId = rentCat.id,
              place = "আইএসপি",
              isNeeded = true,
              frequency = RecurringFrequency.DAILY.key,
              startDateIso = "2026-11-01",
              endDateIso = "2026-11-02",
              remindDaysBefore = 0,
            )
          )

        val firstRun =
          RecurringExecutionCoordinator.processDueRulesAndReminders(
            context = context,
            todayIso = "2026-11-02",
            databaseOverride = database,
          )
        assertEquals(2, firstRun.createdExpenseIds.size)

        // Running catch-up again for same day must not create duplicate entries
        val secondRun =
          RecurringExecutionCoordinator.processDueRulesAndReminders(
            context = context,
            todayIso = "2026-11-02",
            databaseOverride = database,
          )
        assertTrue(secondRun.createdExpenseIds.isEmpty())

        val createdExpenses = repository.getAllExpensesSnapshot()
        assertEquals(2, createdExpenses.size)
        assertTrue(createdExpenses.all { it.isAutoCreated && it.recurringRuleId == ruleId })

        // Deleting rule with deletePastAutoCreatedEntries = true removes both past entries
        val factory = ExpenseTrackerViewModel.Factory(repository, preferencesRepository, null, context)
        val viewModel = ViewModelProvider(store, factory)[ExpenseTrackerViewModel::class.java]
        viewModel.deleteRecurringRule(ruleId, deletePastAutoCreatedEntries = true)
        viewModel.uiState.first { it.recurringRules.isEmpty() }
        assertTrue(repository.getAllExpensesSnapshot().isEmpty())

        // Cancel auto-expense action receiver deletes entry on AppDatabase singleton
        val singletonDb = AppDatabase.getInstance(context)
        val singletonExpenseId =
          singletonDb
            .expenseDao()
            .insertExpense(
              ExpenseEntity(
                amount = 500.0,
                itemName = "গ্যাস",
                category = ExpenseCategory.BILLS.name,
                categoryId = rentCat.id,
                place = "তিতাস",
                note = "",
                dateIso = "2026-11-02",
                yearMonth = "2026-11",
                isNeeded = true,
                isAutoCreated = true,
              )
            )
        val cancelIntent =
          Intent(context, RecurringExpenseActionReceiver::class.java).apply {
            action = RecurringExpenseActionReceiver.ACTION_CANCEL_AUTO_EXPENSE
            putExtra(RecurringExpenseActionReceiver.EXTRA_EXPENSE_ID, singletonExpenseId)
            putExtra(RecurringExpenseActionReceiver.EXTRA_NOTIFICATION_ID, 41_001)
          }
        RecurringExpenseActionReceiver().onReceive(context, cancelIntent)
        val deadline = System.currentTimeMillis() + 3_000L
        while (singletonDb.expenseDao().getExpenseById(singletonExpenseId) != null &&
          System.currentTimeMillis() < deadline) {
          Thread.sleep(20L)
        }
        assertNull(singletonDb.expenseDao().getExpenseById(singletonExpenseId))
      } finally {
        store.clear()
        Dispatchers.resetMain()
      }
    }
}
