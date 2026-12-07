package com.example.ui.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.KhorochKhataApplication
import com.example.data.AppPreferencesRepository
import com.example.data.AutoBackupFrequency
import com.example.data.BackupJsonCodec
import com.example.data.BackupPayload
import com.example.data.BackupProfileData
import com.example.data.CategoryCatalog
import com.example.data.CategoryEntity
import com.example.data.CategoryItem
import com.example.data.CreditPurchaseEntity
import com.example.data.CreditPurchaseItemDraft
import com.example.data.CreditPurchaseItemEntity
import com.example.data.CustomCategoryConfig
import com.example.data.DebtEntity
import com.example.data.DebtPaymentEntity
import com.example.data.DebtType
import com.example.data.DriveAuthOutcome
import com.example.data.DriveOfflineException
import com.example.data.DriveRateOrQuotaException
import com.example.data.DriveUnauthorizedException
import com.example.data.ExpenseCategory
import com.example.data.ExpenseDraft
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.GoogleDriveBackupManager
import com.example.data.IncomeCategory
import com.example.data.IncomeDraft
import com.example.data.IncomeEntity
import com.example.data.MonthlyBudgetEntity
import com.example.data.PeriodEntity
import com.example.data.ReceiptPhotoAttachment
import com.example.data.ReceiptPhotoAttachmentCodec
import com.example.data.RecurringFrequency
import com.example.data.RecurringRuleEntity
import com.example.data.ReminderRepeat
import com.example.data.SavingsGoalEntity
import com.example.data.SavingsGoalTransactionEntity
import com.example.data.SavingsTxType
import com.example.data.ShopEntity
import com.example.data.ShopPaymentEntity
import com.example.data.ShopType
import com.example.data.ShoppingItemEntity
import com.example.data.TodoItemEntity
import com.example.data.UndoClosePeriodResult
import com.example.data.UserProfilePrefs
import com.example.data.WalletEntity
import com.example.data.WalletTransferEntity
import com.example.data.WalletType
import com.example.ui.theme.AppLanguage
import com.example.worker.DriveAutoBackupScheduler
import com.example.worker.RecurringExecutionCoordinator
import com.example.worker.RecurringExpenseScheduler
import com.example.util.AvatarStorageHelper
import com.example.util.BengaliFormatters
import com.example.util.CsvExporter
import com.example.util.CsvImportPlan
import com.example.util.CsvImporter
import com.example.util.DebtFilter
import com.example.util.DebtOverviewSummary
import com.example.util.GeneratedPdfResult
import com.example.util.MoneyManagerEngine
import com.example.util.MonthlyPdfGenerator
import com.example.util.MonthlyPdfReportInput
import com.example.util.PeriodAnalyticsEngine
import com.example.util.PeriodComparisonResult
import com.example.util.PeriodMetricsSummary
import com.example.util.PinHasher
import com.example.util.ReceiptPhotoStorage
import com.example.util.ReminderNotificationHelper
import com.example.util.SalaryCyclePaceResult
import com.example.util.SavingsGoalSummary
import com.example.util.SearchCriteria
import com.example.util.SearchResultsSummary
import com.example.util.ShopOverviewSummary
import com.example.util.ShopSummary
import com.example.util.TaskReminderScheduler
import com.example.util.WalletLedgerItem
import com.example.util.WalletOverviewSummary
import com.example.util.YearlyPdfReportInput
import com.example.util.YearlyReportSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CategorySummary(
  val categoryItem: CategoryItem,
  val total: Double,
  val ratio: Float,
  val count: Int,
) {
  val category: ExpenseCategory
    get() = ExpenseCategory.fromKey(categoryItem.key)
}

data class PlaceSummary(
  val placeName: String,
  val total: Double,
  val ratio: Float,
  val count: Int,
)

data class ItemPurchaseSummary(
  val itemName: String,
  val total: Double,
  val ratio: Float,
  val count: Int,
)

data class ExpenseSuggestion(
  val name: String,
  val categoryKey: String,
  val place: String,
  val isNeeded: Boolean,
) {
  val category: ExpenseCategory
    get() = ExpenseCategory.fromKey(categoryKey)
}

data class DailySpendingPoint(
  val dayOfMonth: Int,
  val dateIso: String,
  val total: Double,
)

data class MonthlyIncomeExpensePoint(
  val yearMonth: String,
  val monthLabel: String,
  val income: Double,
  val expense: Double,
)

data class CategoryBudgetProgressItem(
  val categoryItem: CategoryItem,
  val spent: Double,
  val budget: Double,
  val ratio: Float,
)

enum class PendingDrivePurpose {
  SIGN_IN_BACKUP,
  MANUAL_BACKUP,
  RESTORE,
  CALENDAR_SYNC,
}

data class PendingDriveAction(
  val pendingIntent: PendingIntent,
  val purpose: PendingDrivePurpose,
)

data class DriveRestorePromptState(
  val modifiedLabel: String,
  val accountEmail: String,
)

enum class PieChartDateRange(val key: String) {
  THIS_MONTH("month"),
  THIS_WEEK("week"),
  LAST_7_DAYS("7d"),
  LAST_30_DAYS("30d"),
  CUSTOM("custom"),
}

sealed interface PdfReportUiState {
  data object Idle : PdfReportUiState
  data object Generating : PdfReportUiState
  data class Ready(val result: GeneratedPdfResult) : PdfReportUiState
  data class Error(val message: String) : PdfReportUiState
}

data class ExpenseTrackerUiState(
  val todayIso: String = BengaliFormatters.currentDateIso(),
  val selectedYearMonth: String = BengaliFormatters.currentYearMonth(),
  val homeShowAllMonth: Boolean = false,
  val categories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList()),
  val visibleCategories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList()),
  val entryCategories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList()),
  val categoryExpenseCounts: Map<Long, Int> = emptyMap(),
  val customCategoryConfigs: List<CustomCategoryConfig> = emptyList(),
  val selectedCategoryFilterKey: String? = null,
  val searchQuery: String = "",
  val todayExpenses: List<ExpenseEntity> = emptyList(),
  val filteredTodayExpenses: List<ExpenseEntity> = emptyList(),
  val filteredTodayTotal: Double = 0.0,
  val todayTotal: Double = 0.0,
  val todayNeededTotal: Double = 0.0,
  val todayUnneededTotal: Double = 0.0,
  val monthlyExpenses: List<ExpenseEntity> = emptyList(),
  val filteredMonthlyExpenses: List<ExpenseEntity> = emptyList(),
  val filteredMonthlyTotal: Double = 0.0,
  val monthlyTotal: Double = 0.0,
  val monthlyNeededTotal: Double = 0.0,
  val monthlyUnneededTotal: Double = 0.0,
  val monthlyBudget: MonthlyBudgetEntity? = null,
  val budgetProgressRatio: Float = 0f,
  val isBudgetWarning80: Boolean = false,
  val isBudgetExceeded: Boolean = false,
  val categorySummaries: List<CategorySummary> = emptyList(),
  val topPurchasedItems: List<ItemPurchaseSummary> = emptyList(),
  val topPlaces: List<PlaceSummary> = emptyList(),
  val dailySpendingPoints: List<DailySpendingPoint> = emptyList(),
  val shoppingPending: List<ShoppingItemEntity> = emptyList(),
  val shoppingBought: List<ShoppingItemEntity> = emptyList(),
  val shoppingPendingEstimatedTotal: Double = 0.0,
  val recentPlaces: List<String> = emptyList(),
  val recentItemNames: List<String> = emptyList(),
  val recentExpenseSuggestions: List<ExpenseSuggestion> = emptyList(),
  val isDarkModePreference: Boolean? = null,
  val language: AppLanguage = AppLanguage.BENGALI,
  val isSecurityInitialized: Boolean = false,
  val isPinLockEnabled: Boolean = false,
  val isBiometricEnabled: Boolean = false,
  val isAppUnlocked: Boolean = true,
  val lastBackupDateIso: String? = null,
  val lastBackupTimestampMs: Long? = null,
  val daysSinceLastBackup: Int? = null,
  val googleAccountEmail: String? = null,
  val autoBackupFrequency: AutoBackupFrequency = AutoBackupFrequency.EVERY_7_DAYS,
  val backupIncludePhotos: Boolean = false,
  val lastAutoBackupError: String? = null,
  val receiptPhotosTotalBytes: Long = 0L,
  val isDriveBusy: Boolean = false,
  val totalStoredExpensesCount: Int = 0,
  val totalStoredBudgetsCount: Int = 0,
  val pendingRestorePayload: BackupPayload? = null,
  val pendingDriveRestorePrompt: DriveRestorePromptState? = null,
  val lastCsvImportBatchId: String? = null,
  val lastCsvImportSummary: String? = null,
  val isCsvImporting: Boolean = false,
  val profileName: String = "",
  val isProfileLoaded: Boolean = false,
  val localAvatarPath: String? = null,
  val avatarUpdatedAt: Long = 0L,
  val googlePhotoUrl: String? = null,
  val defaultMonthlyBudget: Double? = null,
  val pieChartRange: PieChartDateRange = PieChartDateRange.THIS_MONTH,
  val pieRangeStartIso: String = "",
  val pieRangeEndIso: String = "",
  val pieCategorySummaries: List<CategorySummary> = emptyList(),
  val pieChartTotal: Double = 0.0,
  val pieChartEntriesCount: Int = 0,
  val pieChartPreviousTotal: Double? = null,
  val todoItems: List<TodoItemEntity> = emptyList(),
  val overdueReminders: List<TodoItemEntity> = emptyList(),
  val todayUpcomingReminders: List<TodoItemEntity> = emptyList(),
  val hasAskedNotificationPermission: Boolean = false,
  val newExpenseDraft: ExpenseDraft? = null,
  val editExpenseDrafts: Map<Long, ExpenseDraft> = emptyMap(),
  val incomeCategories: List<CategoryItem> =
    CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity),
  val visibleIncomeCategories: List<CategoryItem> =
    CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity),
  val entryIncomeCategories: List<CategoryItem> =
    CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity),
  val categoryIncomeCounts: Map<Long, Int> = emptyMap(),
  val monthlyIncomes: List<IncomeEntity> = emptyList(),
  val monthlyIncomeTotal: Double = 0.0,
  val monthlySavings: Double = 0.0,
  val monthlySavingsPercent: Float = 0f,
  val sixMonthIncomeExpensePoints: List<MonthlyIncomeExpensePoint> = emptyList(),
  val categoryBudgetProgressList: List<CategoryBudgetProgressItem> = emptyList(),
  val recurringRules: List<RecurringRuleEntity> = emptyList(),
  val categoryBudgetAlertsEnabled: Boolean = true,
  val totalStoredIncomesCount: Int = 0,
  val totalStoredRecurringRulesCount: Int = 0,
  val newIncomeDraft: IncomeDraft? = null,
  val editIncomeDrafts: Map<Long, IncomeDraft> = emptyMap(),
  // Salary-cycle periods, comparison, insights, search, yearly & hide balance
  val allPeriods: List<PeriodEntity> = emptyList(),
  val activeOpenPeriod: PeriodEntity = PeriodAnalyticsEngine.fallbackOpenPeriod(),
  val selectedPeriod: PeriodEntity = PeriodAnalyticsEngine.fallbackOpenPeriod(),
  val previousPeriod: PeriodEntity? = null,
  val canSelectPrevPeriod: Boolean = false,
  val canSelectNextPeriod: Boolean = false,
  val activePeriodLabel: String = "",
  val selectedPeriodLabel: String = "",
  val hasCompletedPeriodSetup: Boolean = false,
  val needsFirstPeriodSetup: Boolean = false,
  val expectedSalaryDay: Int? = null,
  val homePeriodExpenses: List<ExpenseEntity> = emptyList(),
  val filteredHomePeriodExpenses: List<ExpenseEntity> = emptyList(),
  val filteredHomePeriodTotal: Double = 0.0,
  val homePeriodTotal: Double = 0.0,
  val homePeriodIncomeTotal: Double = 0.0,
  val homePeriodSavings: Double = 0.0,
  val homePeriodBudget: Double = 0.0,
  val homePeriodBudgetRatio: Float = 0f,
  val homePeriodBudgetWarning80: Boolean = false,
  val homePeriodBudgetExceeded: Boolean = false,
  val homePaceResult: SalaryCyclePaceResult? = null,
  val isBalanceHidden: Boolean = false,
  val startWithBalanceHidden: Boolean = false,
  val periodMetricsList: List<PeriodMetricsSummary> = emptyList(),
  val periodComparison: PeriodComparisonResult? = null,
  val periodInsights: List<String> = emptyList(),
  val yearlyReportSummary: YearlyReportSummary = YearlyReportSummary(),
  val searchCriteria: SearchCriteria = SearchCriteria(),
  val searchResults: SearchResultsSummary = SearchResultsSummary(),
  val pendingUndoMergeConfirmation: UndoClosePeriodResult.NeedsMergeConfirmation? = null,
  // Amar Taka (Wallets, Savings Goals, Debt Ledger) & Shop Credit Ledger
  val walletOverview: WalletOverviewSummary = WalletOverviewSummary(),
  val walletTransfers: List<WalletTransferEntity> = emptyList(),
  val lastUsedWalletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  val savingsGoalSummaries: List<SavingsGoalSummary> = emptyList(),
  val periodSavingsDeposited: Double = 0.0,
  val debtOverview: DebtOverviewSummary = DebtOverviewSummary(),
  val debtFilter: DebtFilter = DebtFilter.ALL,
  val debtSearchQuery: String = "",
  val shopOverview: ShopOverviewSummary = ShopOverviewSummary(),
  val shopSearchQuery: String = "",
  val homePeriodCreditSpent: Double = 0.0,
  val homePeriodCashSpent: Double = 0.0,
  val selectedPeriodCreditSpent: Double = 0.0,
  val selectedPeriodCashSpent: Double = 0.0,
) {
  val hasUnsavedNewExpenseDraft: Boolean
    get() = newExpenseDraft?.hasAnyUserData() == true

  val totalShopOwed: Double
    get() = shopOverview.totalOwed

  val creditItemSuggestions: List<String>
    get() = shopOverview.allItemNameSuggestions
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseTrackerViewModel(
  private val repository: ExpenseRepository,
  private val preferencesRepository: AppPreferencesRepository,
  private val driveManager: GoogleDriveBackupManager? = null,
  private val appContext: Context? = null,
) : ViewModel() {

  private val todayIsoFlow = MutableStateFlow(BengaliFormatters.currentDateIso())
  private val selectedYearMonthFlow = MutableStateFlow(BengaliFormatters.currentYearMonth())
  private val homeShowAllMonthFlow = MutableStateFlow(false)
  private val selectedCategoryFilterFlow = MutableStateFlow<String?>(null)
  private val searchQueryFlow = MutableStateFlow("")
  private val pendingRestorePayloadFlow = MutableStateFlow<BackupPayload?>(null)
  private val isUnlockedThisSessionFlow = MutableStateFlow(false)
  private val isDriveBusyFlow = MutableStateFlow(false)
  private val pieRangeSelectionFlow =
    MutableStateFlow<Pair<PieChartDateRange, Pair<String, String>?>>(
      PieChartDateRange.THIS_MONTH to null
    )
  private val reminderClockTickFlow = MutableStateFlow(0L)
  private val newDraftOverrideFlow = MutableStateFlow<DraftOverrideSlot?>(null)
  private val editDraftsOverrideFlow = MutableStateFlow<Map<Long, ExpenseDraft?>>(emptyMap())
  private val newIncomeDraftOverrideFlow = MutableStateFlow<IncomeDraftOverrideSlot?>(null)
  private val editIncomeDraftsOverrideFlow = MutableStateFlow<Map<Long, IncomeDraft?>>(emptyMap())
  private val optimisticExpenseFlow = MutableStateFlow(OptimisticExpenseState())
  private val tempOptimisticIdCounter = AtomicLong(-1L)
  private val cancelledOptimisticTempIds =
    java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
  private val resolvedOptimisticTempIdToDbId =
    java.util.concurrent.ConcurrentHashMap<Long, Long>()
  private val selectedPeriodIdFlow = MutableStateFlow<Long?>(null)
  private val isBalanceHiddenSessionFlow = MutableStateFlow<Boolean?>(null)
  private val searchCriteriaFlow = MutableStateFlow(SearchCriteria())
  private val pendingUndoMergeConfirmationFlow =
    MutableStateFlow<UndoClosePeriodResult.NeedsMergeConfirmation?>(null)
  private val receiptPhotosTotalBytesFlow =
    MutableStateFlow(appContext?.let { ReceiptPhotoStorage.calculateReceiptPhotosSizeBytes(it) } ?: 0L)
  private val pendingDriveRestorePromptFlow = MutableStateFlow<DriveRestorePromptState?>(null)
  private val isCsvImportingFlow = MutableStateFlow(false)
  private val debtFilterFlow = MutableStateFlow(DebtFilter.ALL)
  private val debtSearchQueryFlow = MutableStateFlow("")
  private val shopSearchQueryFlow = MutableStateFlow("")

  @Volatile private var latestPinHash: String? = null
  @Volatile private var latestLanguage: AppLanguage = AppLanguage.BENGALI
  @Volatile
  private var latestResolvedCategories: List<CategoryItem> = CategoryCatalog.resolveAll(emptyList())
  @Volatile
  private var latestResolvedIncomeCategories: List<CategoryItem> =
    CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity)
  @Volatile private var latestPeriods: List<PeriodEntity> = emptyList()
  @Volatile private var latestSelectedPeriod: PeriodEntity = PeriodAnalyticsEngine.fallbackOpenPeriod()
  @Volatile private var lastRestoredFromDriveToken: String? = null
  private var suppressNextBackgroundLock = false
  private var hasAttemptedAutoBackupThisSession = false
  private var hasRunDeferredMaintenance = false
  private var pendingCalendarSyncItemId: Long? = null

  private val _pdfReportState = MutableStateFlow<PdfReportUiState>(PdfReportUiState.Idle)
  val pdfReportState: StateFlow<PdfReportUiState> = _pdfReportState

  private val _yearlyPdfReportState = MutableStateFlow<PdfReportUiState>(PdfReportUiState.Idle)
  val yearlyPdfReportState: StateFlow<PdfReportUiState> = _yearlyPdfReportState

  private val _shopStatementPdfState = MutableStateFlow<PdfReportUiState>(PdfReportUiState.Idle)
  val shopStatementPdfState: StateFlow<PdfReportUiState> = _shopStatementPdfState

  private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

  private val safeExceptionHandler =
    KhorochKhataApplication.createCoroutineExceptionHandler {
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Something went wrong. Please try again."
        else "দুঃখিত! একটি সমস্যা হয়েছে। আবার চেষ্টা করুন।"
      )
    }

  init {
    viewModelScope.launch(Dispatchers.IO + safeExceptionHandler) {
      repository.ensureCategoriesSeeded()
      repository.ensureDefaultWalletSeeded()
      val legacyCats = preferencesRepository.customCategories.first()
      if (legacyCats.isNotEmpty()) {
        repository.syncLegacyCustomCategories(legacyCats)
      }
    }
  }

  private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

  private val _driveResolutionRequests = MutableSharedFlow<PendingDriveAction>(extraBufferCapacity = 2)
  val driveResolutionRequests: SharedFlow<PendingDriveAction> =
    _driveResolutionRequests.asSharedFlow()

  private val _deletedTodoUndoRequests = MutableSharedFlow<TodoItemEntity>(extraBufferCapacity = 4)
  val deletedTodoUndoRequests: SharedFlow<TodoItemEntity> =
    _deletedTodoUndoRequests.asSharedFlow()

  private val todayExpensesFlow =
    todayIsoFlow.flatMapLatest { dateIso -> repository.observeExpensesByDate(dateIso) }

  private val monthlyExpensesFlow =
    selectedYearMonthFlow.flatMapLatest { ym -> repository.observeExpensesByMonth(ym) }

  private val monthlyBudgetFlow =
    selectedYearMonthFlow.flatMapLatest { ym -> repository.observeBudgetForMonth(ym) }

  private val baseFilterStateFlow =
    combine(
      todayIsoFlow,
      selectedYearMonthFlow,
      homeShowAllMonthFlow,
      selectedCategoryFilterFlow,
      searchQueryFlow,
      preferencesRepository.isDarkMode,
      pieRangeSelectionFlow,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val pieSelection = values[6] as Pair<PieChartDateRange, Pair<String, String>?>
      FilterSlice(
        todayIso = values[0] as String,
        selectedYearMonth = values[1] as String,
        homeShowAllMonth = values[2] as Boolean,
        categoryFilterKey = values[3] as String?,
        searchQuery = values[4] as String,
        isDarkModePreference = values[5] as Boolean?,
        pieChartRange = pieSelection.first,
        customPieRange = pieSelection.second,
      )
    }

  private val securityAndLangFlow =
    combine(
      preferencesRepository.appLanguage,
      preferencesRepository.pinHash,
      preferencesRepository.isBiometricEnabled,
      isUnlockedThisSessionFlow,
      preferencesRepository.userProfile,
      preferencesRepository.customCategories,
      preferencesRepository.hasAskedNotificationPermission,
    ) { values ->
      val lang = values[0] as AppLanguage
      val pinHash = values[1] as String?
      val biometricEnabled = values[2] as Boolean
      val unlockedSession = values[3] as Boolean
      val userProfile = values[4] as UserProfilePrefs
      @Suppress("UNCHECKED_CAST")
      val customCategories = values[5] as List<CustomCategoryConfig>
      val hasAskedNotif = values[6] as Boolean
      latestPinHash = pinHash
      latestLanguage = lang
      val lockEnabled = pinHash != null
      SecuritySlice(
        language = lang,
        isPinLockEnabled = lockEnabled,
        isBiometricEnabled = lockEnabled && biometricEnabled,
        isAppUnlocked = !lockEnabled || unlockedSession,
        userProfile = userProfile,
        customCategories = customCategories,
        hasAskedNotificationPermission = hasAskedNotif,
      )
    }

  private val drivePrefsSliceFlow =
    combine(
      preferencesRepository.lastBackupDateIso,
      preferencesRepository.lastBackupTimestampMs,
      preferencesRepository.googleAccountEmail,
      preferencesRepository.autoBackupFrequency,
      preferencesRepository.backupIncludePhotos,
      preferencesRepository.lastAutoBackupError,
    ) { values ->
      DrivePrefsSlice(
        lastBackupDateIso = values[0] as String?,
        lastBackupTimestampMs = values[1] as Long?,
        googleAccountEmail = values[2] as String?,
        autoBackupFrequency = values[3] as AutoBackupFrequency,
        backupIncludePhotos = values[4] as Boolean,
        lastAutoBackupError = values[5] as String?,
      )
    }

  private val csvAndPhotoMetaFlow =
    combine(
      preferencesRepository.lastCsvImportBatchId,
      preferencesRepository.lastCsvImportSummary,
      receiptPhotosTotalBytesFlow,
      pendingDriveRestorePromptFlow,
      isCsvImportingFlow,
    ) { batchId, summary, photoBytes, drivePrompt, csvBusy ->
      CsvAndPhotoMetaSlice(
        lastCsvImportBatchId = batchId,
        lastCsvImportSummary = summary,
        receiptPhotosTotalBytes = photoBytes,
        pendingDriveRestorePrompt = drivePrompt,
        isCsvImporting = csvBusy,
      )
    }

  private val backupMetaFlow =
    combine(
      drivePrefsSliceFlow,
      csvAndPhotoMetaFlow,
      isDriveBusyFlow,
      repository.observeAllExpenses(),
      repository.observeAllBudgets(),
      pendingRestorePayloadFlow,
    ) { values ->
      val drivePrefs = values[0] as DrivePrefsSlice
      val csvAndPhoto = values[1] as CsvAndPhotoMetaSlice
      @Suppress("UNCHECKED_CAST") val allExpenses = values[3] as List<ExpenseEntity>
      @Suppress("UNCHECKED_CAST") val allBudgets = values[4] as List<MonthlyBudgetEntity>
      BackupSlice(
        lastBackupDateIso = drivePrefs.lastBackupDateIso,
        lastBackupTimestampMs = drivePrefs.lastBackupTimestampMs,
        googleAccountEmail = drivePrefs.googleAccountEmail,
        autoBackupFrequency = drivePrefs.autoBackupFrequency,
        backupIncludePhotos = drivePrefs.backupIncludePhotos,
        lastAutoBackupError = drivePrefs.lastAutoBackupError,
        isDriveBusy = values[2] as Boolean,
        allExpenses = allExpenses,
        totalBudgetsCount = allBudgets.size,
        pendingRestore = values[5] as BackupPayload?,
        receiptPhotosTotalBytes = csvAndPhoto.receiptPhotosTotalBytes,
        pendingDriveRestorePrompt = csvAndPhoto.pendingDriveRestorePrompt,
        lastCsvImportBatchId = csvAndPhoto.lastCsvImportBatchId,
        lastCsvImportSummary = csvAndPhoto.lastCsvImportSummary,
        isCsvImporting = csvAndPhoto.isCsvImporting,
      )
    }

  private val suggestionsFlow =
    combine(
      repository.observeRecentPlaces(),
      repository.observeRecentItemNames(),
      repository.observeAllCategories(),
    ) { places, items, categoryEntities ->
      SuggestionsAndCategoriesSlice(places, items, categoryEntities)
    }

  private val todoAndOptimisticFlow =
    combine(
      repository.observeAllTodoItems(),
      reminderClockTickFlow,
      optimisticExpenseFlow,
    ) { items, _, optimistic ->
      TodoAndOptimisticSlice(
        items = items,
        optimisticExpenses = optimistic,
      )
    }

  private val draftsSliceFlow =
    combine(
      preferencesRepository.expenseDraft,
      preferencesRepository.expenseEditDrafts,
      newDraftOverrideFlow,
      editDraftsOverrideFlow,
    ) { persistedNew, persistedEdits, newOverride, editOverrides ->
      val effectiveNew =
        when (newOverride) {
          is DraftOverrideSlot.Value -> newOverride.draft
          null -> persistedNew
        }?.takeIf { it.hasAnyUserData() }
      val effectiveEdits =
        buildMap {
          putAll(persistedEdits)
          editOverrides.forEach { (id, overrideDraft) ->
            if (overrideDraft == null) remove(id) else put(id, overrideDraft)
          }
        }
      DraftSlice(
        newExpenseDraft = effectiveNew,
        editExpenseDrafts = effectiveEdits,
      )
    }

  private val incomeDraftsSliceFlow =
    combine(
      preferencesRepository.incomeDraft,
      preferencesRepository.incomeEditDrafts,
      newIncomeDraftOverrideFlow,
      editIncomeDraftsOverrideFlow,
    ) { persistedNew, persistedEdits, newOverride, editOverrides ->
      val effectiveNew =
        when (newOverride) {
          is IncomeDraftOverrideSlot.Value -> newOverride.draft
          null -> persistedNew
        }?.takeIf { it.hasAnyUserData() }
      val effectiveEdits =
        buildMap {
          putAll(persistedEdits)
          editOverrides.forEach { (id, overrideDraft) ->
            if (overrideDraft == null) remove(id) else put(id, overrideDraft)
          }
        }
      IncomeDraftSlice(
        newIncomeDraft = effectiveNew,
        editIncomeDrafts = effectiveEdits,
      )
    }

  private val incomeAndRecurringFlow =
    combine(
      repository.observeAllIncomes(),
      repository.observeAllRecurringRules(),
      preferencesRepository.categoryBudgetAlertsEnabled,
      incomeDraftsSliceFlow,
    ) { incomes, rules, alertsEnabled, incDraftSlice ->
      IncomeAndRecurringSlice(
        allIncomes = incomes,
        recurringRules = rules,
        categoryBudgetAlertsEnabled = alertsEnabled,
        newIncomeDraft = incDraftSlice.newIncomeDraft,
        editIncomeDrafts = incDraftSlice.editIncomeDrafts,
      )
    }

  private val periodAndSearchMetaFlow =
    combine(
      repository.observeAllPeriods(),
      preferencesRepository.hasCompletedPeriodSetup,
      preferencesRepository.expectedSalaryDay,
      preferencesRepository.startWithBalanceHidden,
      selectedPeriodIdFlow,
      isBalanceHiddenSessionFlow,
      searchCriteriaFlow,
      pendingUndoMergeConfirmationFlow,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val periods = values[0] as List<PeriodEntity>
      val hasSetup = values[1] as Boolean
      val salaryDay = values[2] as Int?
      val startHidden = values[3] as Boolean
      val selectedPeriodId = values[4] as Long?
      val sessionHidden = values[5] as Boolean?
      val searchCrit = values[6] as SearchCriteria
      val undoConfirm = values[7] as UndoClosePeriodResult.NeedsMergeConfirmation?
      PeriodAndSearchSlice(
        periods = periods,
        hasCompletedSetup = hasSetup,
        expectedSalaryDay = salaryDay,
        startWithBalanceHidden = startHidden,
        selectedPeriodId = selectedPeriodId,
        isBalanceHidden = sessionHidden ?: startHidden,
        searchCriteria = searchCrit,
        pendingUndoMergeConfirmation = undoConfirm,
      )
    }

  private val walletsAndTransfersFlow =
    combine(
      repository.observeAllWallets(),
      repository.observeAllWalletTransfers(),
    ) { wallets, transfers ->
      wallets to transfers
    }

  private val savingsSliceFlow =
    combine(
      repository.observeAllSavingsGoals(),
      repository.observeAllSavingsGoalTransactions(),
    ) { goals, txs ->
      goals to txs
    }

  private val debtsSliceFlow =
    combine(
      repository.observeAllDebts(),
      repository.observeAllDebtPayments(),
      debtFilterFlow,
      debtSearchQueryFlow,
    ) { debts, payments, filter, query ->
      DebtsRawSlice(debts, payments, filter, query)
    }

  private val shopsSliceFlow =
    combine(
      repository.observeAllShops(),
      repository.observeAllCreditPurchases(),
      repository.observeAllCreditPurchaseItems(),
      repository.observeAllShopPayments(),
    ) { shops, purchases, items, payments ->
      ShopsRawSlice(shops, purchases, items, payments)
    }

  private val amarTakaMetaFlow =
    combine(
      preferencesRepository.lastUsedWalletId,
      shopSearchQueryFlow,
    ) { lastWalletId, shopQuery ->
      lastWalletId to shopQuery
    }

  private val amarTakaAndShopsFlow =
    combine(
      walletsAndTransfersFlow,
      savingsSliceFlow,
      debtsSliceFlow,
      shopsSliceFlow,
      amarTakaMetaFlow,
    ) { walletsTransfers, savings, debtsSlice, shopsSlice, meta ->
      AmarTakaAndShopsSlice(
        wallets = walletsTransfers.first,
        transfers = walletsTransfers.second,
        savingsGoals = savings.first,
        savingsTransactions = savings.second,
        debts = debtsSlice.debts,
        debtPayments = debtsSlice.payments,
        debtFilter = debtsSlice.filter,
        debtSearchQuery = debtsSlice.query,
        shops = shopsSlice.shops,
        creditPurchases = shopsSlice.purchases,
        creditPurchaseItems = shopsSlice.items,
        shopPayments = shopsSlice.payments,
        lastUsedWalletId = meta.first,
        shopSearchQuery = meta.second,
      )
    }

  val uiState: StateFlow<ExpenseTrackerUiState> =
    combine(
      baseFilterStateFlow,
      todayExpensesFlow,
      monthlyExpensesFlow,
      monthlyBudgetFlow,
      repository.observeAllShoppingItems(),
      suggestionsFlow,
      backupMetaFlow,
      securityAndLangFlow,
      todoAndOptimisticFlow,
      draftsSliceFlow,
      incomeAndRecurringFlow,
      periodAndSearchMetaFlow,
      amarTakaAndShopsFlow,
    ) { values ->
      val filter = values[0] as FilterSlice
      @Suppress("UNCHECKED_CAST") val todayList = values[1] as List<ExpenseEntity>
      @Suppress("UNCHECKED_CAST") val monthList = values[2] as List<ExpenseEntity>
      val budget = values[3] as MonthlyBudgetEntity?
      @Suppress("UNCHECKED_CAST") val shoppingList = values[4] as List<ShoppingItemEntity>
      val suggestions = values[5] as SuggestionsAndCategoriesSlice
      val backupSlice = values[6] as BackupSlice
      val securitySlice = values[7] as SecuritySlice
      val todoSlice = values[8] as TodoAndOptimisticSlice
      val draftSlice = values[9] as DraftSlice
      val incomeAndRecurringSlice = values[10] as IncomeAndRecurringSlice
      val periodSlice = values[11] as PeriodAndSearchSlice
      val amarTakaSlice = values[12] as AmarTakaAndShopsSlice

      buildUiState(
        filter = filter,
        todayExpenses = todayList,
        monthlyExpenses = monthList,
        budget = budget,
        shoppingItems = shoppingList,
        recentPlaces = suggestions.recentPlaces,
        recentItemNames = suggestions.recentItemNames,
        categoryEntities = suggestions.categories,
        backupSlice = backupSlice,
        securitySlice = securitySlice,
        todoSlice = todoSlice,
        draftSlice = draftSlice,
        incomeAndRecurringSlice = incomeAndRecurringSlice,
        periodSlice = periodSlice,
        amarTakaSlice = amarTakaSlice,
      )
    }
      .flowOn(Dispatchers.Default)
      .catch {
        emit(ExpenseTrackerUiState(isSecurityInitialized = true, isProfileLoaded = true))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseTrackerUiState(),
      )

  fun runDeferredStartupMaintenance() {
    if (hasRunDeferredMaintenance) return
    hasRunDeferredMaintenance = true
    viewModelScope.launch(Dispatchers.IO + safeExceptionHandler) {
      runCatching { repository.ensureCategoriesSeeded() }
      runCatching { repository.ensureDefaultWalletSeeded() }
      runCatching {
        val legacyCats = preferencesRepository.customCategories.first()
        if (legacyCats.isNotEmpty()) {
          repository.syncLegacyCustomCategories(legacyCats)
        }
      }
      runCatching { preferencesRepository.cleanupLegacyScreenTimePreferences() }
      runCatching { checkSalaryDayReminderIfDue() }
      runCatching {
        appContext?.let { RecurringExecutionCoordinator.evaluateAmarTakaNotifications(it) }
      }
      runCatching { refreshReceiptPhotosStorageBytes() }
      runCatching {
        val ctx = appContext
        val email = preferencesRepository.googleAccountEmail.first()
        if (ctx != null && !email.isNullOrBlank()) {
          val freq = preferencesRepository.autoBackupFrequency.first()
          DriveAutoBackupScheduler.syncPeriodicSchedule(ctx, freq)
        }
      }
    }
  }

  private fun refreshReceiptPhotosStorageBytes() {
    val ctx = appContext ?: return
    receiptPhotosTotalBytesFlow.value = ReceiptPhotoStorage.calculateReceiptPhotosSizeBytes(ctx)
  }

  fun refreshTodayIfNeeded() {
    val nowIso = BengaliFormatters.currentDateIso()
    if (todayIsoFlow.value != nowIso) {
      todayIsoFlow.value = nowIso
    }
  }

  fun shiftSelectedMonth(deltaMonths: Int) {
    selectedYearMonthFlow.value =
      BengaliFormatters.shiftYearMonth(selectedYearMonthFlow.value, deltaMonths)
  }

  fun setHomeShowAllMonth(showAll: Boolean) {
    homeShowAllMonthFlow.value = showAll
  }

  fun setCategoryFilterKey(categoryKey: String?) {
    selectedCategoryFilterFlow.value =
      if (selectedCategoryFilterFlow.value == categoryKey) null else categoryKey
  }

  fun setCategoryFilter(category: ExpenseCategory?) {
    setCategoryFilterKey(category?.name)
  }

  fun setSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun setPieChartDateRange(range: PieChartDateRange) {
    pieRangeSelectionFlow.update { current -> range to current.second }
  }

  fun setPieChartCustomDateRange(startIso: String, endIso: String) {
    val normalized =
      if (startIso <= endIso) startIso to endIso else endIso to startIso
    pieRangeSelectionFlow.value = PieChartDateRange.CUSTOM to normalized
  }

  // ==================== Salary-Cycle Periods, Search & Hide Balance Actions ====================

  fun completeInitialPeriodSetup(startDateIso: String, budget: Double) {
    viewModelScope.launch(safeExceptionHandler) {
      val cleanBudget = budget.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
      val openPeriod =
        withContext(Dispatchers.IO) {
          val defBudget = preferencesRepository.userProfile.first().defaultMonthlyBudget
          val created =
            repository.completeInitialPeriodSetupTransaction(
              initialStartDate = startDateIso,
              initialBudget = cleanBudget,
              fallbackDefaultBudget = defBudget,
            )
          preferencesRepository.setHasCompletedPeriodSetup(true)
          if (cleanBudget > 0.0 && defBudget == null) {
            preferencesRepository.setDefaultMonthlyBudget(cleanBudget)
          }
          created
        }
      selectedPeriodIdFlow.value = openPeriod.id
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Period configured"
        else "নতুন মাস শুরু হয়েছে"
      )
    }
  }

  fun closeCurrentPeriod(
    closingDateIso: String,
    nextPeriodBudget: Double,
    carryOverRemaining: Boolean,
  ) {
    viewModelScope.launch(safeExceptionHandler) {
      val cleanNextBudget = nextPeriodBudget.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
      val nextOpen =
        withContext(Dispatchers.IO) {
          val defBudget = preferencesRepository.userProfile.first().defaultMonthlyBudget ?: 0.0
          val created =
            repository.closeCurrentPeriodTransaction(
              closingDateIso = closingDateIso,
              nextPeriodBudget = cleanNextBudget,
              carryOverRemaining = carryOverRemaining,
              defaultFallbackBudget = defBudget,
            )
          if (created != null) {
            preferencesRepository.setHasCompletedPeriodSetup(true)
            if (cleanNextBudget > 0.0) {
              preferencesRepository.setDefaultMonthlyBudget(cleanNextBudget)
            }
          }
          created
        }
      if (nextOpen != null) {
        selectedPeriodIdFlow.value = nextOpen.id
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Period closed, new period started"
          else "মাস শেষ হয়েছে, নতুন মাস শুরু হলো"
        )
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Invalid closing date"
          else "সঠিক শেষ তারিখ নির্বাচন করুন"
        )
      }
    }
  }

  fun undoReopenLastPeriod(mergeConfirmed: Boolean = false) {
    viewModelScope.launch(safeExceptionHandler) {
      val outcome =
        withContext(Dispatchers.IO) {
          repository.undoLastClosedPeriodTransaction(mergeIfCurrentHasEntries = mergeConfirmed)
        }
      when (outcome) {
        is UndoClosePeriodResult.Success -> {
          pendingUndoMergeConfirmationFlow.value = null
          selectedPeriodIdFlow.value = null
          _snackbarMessages.tryEmit(
            if (latestLanguage == AppLanguage.ENGLISH) "Last closed period reopened"
            else "আগের মাস আবার চালু হয়েছে"
          )
        }
        is UndoClosePeriodResult.NeedsMergeConfirmation -> {
          pendingUndoMergeConfirmationFlow.value = outcome
        }
        is UndoClosePeriodResult.NoClosedPeriodFound -> {
          pendingUndoMergeConfirmationFlow.value = null
          _snackbarMessages.tryEmit(
            if (latestLanguage == AppLanguage.ENGLISH) "No closed period to reopen"
            else "পুনরায় চালু করার মতো কোনো শেষ মাস নেই"
          )
        }
      }
    }
  }

  fun dismissUndoMergeConfirmation() {
    pendingUndoMergeConfirmationFlow.value = null
  }

  fun updatePeriodBoundaries(
    periodId: Long,
    newStartDate: String?,
    newEndDate: String?,
    onResult: (Boolean) -> Unit = {},
  ) {
    viewModelScope.launch(safeExceptionHandler) {
      val ok =
        withContext(Dispatchers.IO) {
          repository.updatePeriodBoundariesTransaction(periodId, newStartDate, newEndDate)
        }
      onResult(ok)
      _snackbarMessages.tryEmit(
        if (ok) {
          if (latestLanguage == AppLanguage.ENGLISH) "Period dates updated"
          else "মাসের তারিখ আপডেট হয়েছে"
        } else {
          if (latestLanguage == AppLanguage.ENGLISH) "Invalid dates (overlaps adjacent period)"
          else "তারিখ সঠিক নয় (অন্য মাসের সাথে মিলে যাচ্ছে বা শুরু শেষের পরে)"
        }
      )
    }
  }

  fun setExpectedSalaryDay(day: Int?) {
    viewModelScope.launch(safeExceptionHandler) {
      preferencesRepository.setExpectedSalaryDay(day?.takeIf { it in 1..31 })
      withContext(Dispatchers.IO) { checkSalaryDayReminderIfDue() }
      _snackbarMessages.tryEmit(
        if (day != null && day in 1..31) {
          if (latestLanguage == AppLanguage.ENGLISH) "Expected salary day saved"
          else "সম্ভাব্য বেতনের তারিখ সেভ হয়েছে"
        } else {
          if (latestLanguage == AppLanguage.ENGLISH) "Expected salary day cleared"
          else "সম্ভাব্য বেতনের তারিখ সরানো হয়েছে"
        }
      )
    }
  }

  fun selectPeriodById(periodId: Long) {
    selectedPeriodIdFlow.value = periodId
  }

  fun shiftSelectedPeriod(deltaFromOldToNew: Int) {
    val allDesc = latestPeriods.sortedByDescending { it.startDate }
    if (allDesc.isEmpty()) {
      // Calendar month fallback when DB periods table is empty
      shiftSelectedMonth(deltaFromOldToNew)
      return
    }
    val curIdx = allDesc.indexOfFirst { it.id == latestSelectedPeriod.id }.coerceAtLeast(0)
    // Negative delta means go backward in time (higher index in DESC list); positive means newer (lower index)
    val nextIdx = (curIdx - deltaFromOldToNew).coerceIn(0, allDesc.lastIndex)
    selectedPeriodIdFlow.value = allDesc[nextIdx].id
  }

  fun toggleBalanceHidden() {
    val current = uiState.value.isBalanceHidden
    isBalanceHiddenSessionFlow.value = !current
  }

  fun setStartWithBalanceHidden(hidden: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      preferencesRepository.setStartWithBalanceHidden(hidden)
      isBalanceHiddenSessionFlow.value = hidden
    }
  }

  fun updateSearchCriteria(transform: (SearchCriteria) -> SearchCriteria) {
    searchCriteriaFlow.update(transform)
  }

  fun resetSearchCriteria() {
    searchCriteriaFlow.value = SearchCriteria()
  }

  private suspend fun checkSalaryDayReminderIfDue() {
    val ctx = appContext ?: return
    val openPeriod = repository.getOpenPeriodSnapshot() ?: return
    val salaryDay = preferencesRepository.expectedSalaryDay.first()
    val lastKey = preferencesRepository.lastSalaryReminderPeriodKey.first()
    val today = BengaliFormatters.currentDateIso()
    val (due, key) =
      PeriodAnalyticsEngine.isSalaryReminderDue(
        openPeriod = openPeriod,
        expectedSalaryDay = salaryDay,
        todayIso = today,
        lastSentKey = lastKey,
      )
    if (due && key != null) {
      ReminderNotificationHelper.showSalaryDayClosePeriodNotification(ctx, openPeriod, latestLanguage)
      preferencesRepository.markSalaryReminderSent(key)
    }
  }

  fun toggleTheme(currentlyDark: Boolean) {
    viewModelScope.launch { preferencesRepository.setDarkMode(!currentlyDark) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { preferencesRepository.setAppLanguage(language) }
  }

  fun toggleLanguage() {
    val next =
      if (latestLanguage == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
    setLanguage(next)
  }

  fun setPinLock(newPin: String) {
    viewModelScope.launch {
      val hash = PinHasher.hashPin(newPin)
      preferencesRepository.setPinHash(hash)
      isUnlockedThisSessionFlow.value = true
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "4-digit PIN lock enabled"
        else "৪-সংখ্যার পিন লক চালু হয়েছে"
      )
    }
  }

  fun verifyPin(inputPin: String): Boolean {
    val stored = latestPinHash ?: return false
    return PinHasher.verifyPin(inputPin, stored)
  }

  fun verifyPinAndUnlock(inputPin: String): Boolean {
    val ok = verifyPin(inputPin)
    if (ok) {
      isUnlockedThisSessionFlow.value = true
    }
    return ok
  }

  fun unlockWithBiometric() {
    isUnlockedThisSessionFlow.value = true
  }

  fun disablePinLock() {
    viewModelScope.launch {
      preferencesRepository.clearPinAndBiometric()
      isUnlockedThisSessionFlow.value = true
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "App lock disabled"
        else "অ্যাপ লক বন্ধ করা হয়েছে"
      )
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setBiometricEnabled(enabled)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (enabled) "Biometric unlock enabled" else "Biometric unlock disabled"
        } else {
          if (enabled) "বায়োমেট্রিক আনলক চালু হয়েছে" else "বায়োমেট্রিক আনলক বন্ধ হয়েছে"
        }
      )
    }
  }

  fun suppressNextAutoLock() {
    suppressNextBackgroundLock = true
  }

  fun onAppBackgrounded() {
    if (suppressNextBackgroundLock) {
      suppressNextBackgroundLock = false
      return
    }
    if (latestPinHash != null) {
      isUnlockedThisSessionFlow.value = false
    }
  }

  fun lockAppNow() {
    if (latestPinHash != null) {
      isUnlockedThisSessionFlow.value = false
    }
  }

  suspend fun createOrUpdateCategorySuspend(
    editingId: Long? = null,
    editingKey: String? = null,
    nameBn: String,
    nameEn: String = "",
    iconKey: String,
    colorHex: Long,
    placeLabel: String = "",
    namePlaceholder: String = "",
    isIncome: Boolean = false,
    monthlyBudget: Double? = null,
  ): CategoryItem {
    val cleanBn = nameBn.trim()
    val cleanEn = nameEn.trim().ifBlank { cleanBn }
    val saved =
      withContext(Dispatchers.IO) {
        repository.saveCategory(
          editingId = editingId,
          legacyKeyHint = editingKey,
          nameBn = cleanBn,
          nameEn = cleanEn,
          iconKey = iconKey,
          colorHex = colorHex,
          placeLabel = placeLabel.trim(),
          namePlaceholder = namePlaceholder.trim(),
          isIncome = isIncome,
          monthlyBudget = monthlyBudget,
        )
      }
    val item = CategoryCatalog.fromEntity(saved)
    val isEditing = (editingId != null && editingId > 0L) || !editingKey.isNullOrBlank()
    _snackbarMessages.tryEmit(
      if (latestLanguage == AppLanguage.ENGLISH) {
        if (isEditing) "Category updated: $cleanEn" else "Category added: $cleanEn"
      } else {
        if (isEditing) "ক্যাটাগরি আপডেট হয়েছে: $cleanBn" else "নতুন ক্যাটাগরি যোগ হয়েছে: $cleanBn"
      }
    )
    return item
  }

  fun saveCategory(
    editingId: Long?,
    editingKey: String?,
    nameBn: String,
    nameEn: String = "",
    iconKey: String,
    colorHex: Long,
    placeLabel: String = "",
    namePlaceholder: String = "",
    isIncome: Boolean = false,
    monthlyBudget: Double? = null,
  ) {
    if (nameBn.isBlank()) return
    viewModelScope.launch(safeExceptionHandler) {
      createOrUpdateCategorySuspend(
        editingId = editingId,
        editingKey = editingKey,
        nameBn = nameBn,
        nameEn = nameEn,
        iconKey = iconKey,
        colorHex = colorHex,
        placeLabel = placeLabel,
        namePlaceholder = namePlaceholder,
        isIncome = isIncome,
        monthlyBudget = monthlyBudget,
      )
    }
  }

  fun updateCategoryBudget(categoryId: Long, monthlyBudget: Double?) {
    viewModelScope.launch(safeExceptionHandler) {
      val valid = monthlyBudget?.takeIf { it.isFinite() && it > 0.0 }
      withContext(Dispatchers.IO) {
        repository.updateCategoryBudget(categoryId, valid)
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (valid != null) "Category budget saved" else "Category budget removed"
        } else {
          if (valid != null) "ক্যাটাগরি বাজেট সেভ হয়েছে" else "ক্যাটাগরি বাজেট সরানো হয়েছে"
        }
      )
    }
  }

  fun setCategoryBudgetAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      preferencesRepository.setCategoryBudgetAlertsEnabled(enabled)
    }
  }

  fun saveCustomCategory(
    editingKey: String?,
    nameBn: String,
    nameEn: String = "",
    iconKey: String,
    colorHex: Long,
    placeLabel: String = "",
    namePlaceholder: String = "",
  ) {
    saveCategory(
      editingId = null,
      editingKey = editingKey,
      nameBn = nameBn,
      nameEn = nameEn,
      iconKey = iconKey,
      colorHex = colorHex,
      placeLabel = placeLabel,
      namePlaceholder = namePlaceholder,
    )
  }

  fun toggleCategoryHidden(categoryId: Long, hidden: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.setCategoryHidden(categoryId, hidden) }
      if (hidden) {
        val catKey = latestResolvedCategories.firstOrNull { it.id == categoryId }?.key
        if (catKey != null && selectedCategoryFilterFlow.value == catKey) {
          selectedCategoryFilterFlow.value = null
        }
      }
    }
  }

  fun reorderCategories(orderedIds: List<Long>) {
    if (orderedIds.isEmpty()) return
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.updateCategoryOrders(orderedIds) }
    }
  }

  fun deleteCustomCategoryAndReassign(categoryId: Long, targetCategoryId: Long?) {
    viewModelScope.launch(safeExceptionHandler) {
      val catKey = latestResolvedCategories.firstOrNull { it.id == categoryId }?.key
      val deleted =
        withContext(Dispatchers.IO) {
          repository.deleteCategoryAndReassign(categoryId, targetCategoryId)
        }
      if (deleted) {
        if (catKey != null && selectedCategoryFilterFlow.value == catKey) {
          selectedCategoryFilterFlow.value = null
        }
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Category deleted"
          else "ক্যাটাগরি মুছে ফেলা হয়েছে"
        )
      }
    }
  }

  fun resetDefaultCategory(categoryId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.resetBuiltInCategory(categoryId) }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Category reset to default"
        else "ক্যাটাগরি ডিফল্টে রিসেট হয়েছে"
      )
    }
  }

  fun deleteOrResetCategory(key: String) {
    val isBuiltIn = ExpenseCategory.entries.any { it.name == key }
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val snapshot = repository.getAllCategoriesSnapshot()
        val match = snapshot.firstOrNull { it.legacyKey == key }
        if (match != null) {
          if (match.isDefault) {
            repository.resetBuiltInCategory(match.id)
          } else {
            val otherId = snapshot.firstOrNull { it.legacyKey == ExpenseCategory.OTHER.name }?.id
            repository.deleteCategoryAndReassign(match.id, otherId)
          }
        } else if (!isBuiltIn) {
          repository.reassignDeletedCategoryToOther(key)
        }
        preferencesRepository.deleteOrResetCustomCategory(key)
      }
      if (!isBuiltIn && selectedCategoryFilterFlow.value == key) {
        selectedCategoryFilterFlow.value = null
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (isBuiltIn) "Category reset to default" else "Category deleted"
        } else {
          if (isBuiltIn) "ক্যাটাগরি ডিফল্টে রিসেট হয়েছে" else "ক্যাটাগরি মুছে ফেলা হয়েছে"
        }
      )
    }
  }

  fun saveExpense(
    editingId: Long?,
    amount: Double,
    itemName: String,
    category: ExpenseCategory,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
    receiptPhotos: List<ReceiptPhotoAttachment> = emptyList(),
    walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
    isCreditPurchase: Boolean = false,
    creditShopId: Long? = null,
    creditItems: List<CreditPurchaseItemDraft> = emptyList(),
  ) {
    saveExpense(
      editingId = editingId,
      amount = amount,
      itemName = itemName,
      categoryKey = category.name,
      place = place,
      note = note,
      dateIso = dateIso,
      isNeeded = isNeeded,
      receiptPhotos = receiptPhotos,
      walletId = walletId,
      isCreditPurchase = isCreditPurchase,
      creditShopId = creditShopId,
      creditItems = creditItems,
    )
  }

  fun saveExpenseDraft(editingExpenseId: Long?, draft: ExpenseDraft) {
    if (editingExpenseId == null) {
      val sanitized = draft.takeIf { it.hasAnyUserData() }
      newDraftOverrideFlow.value = DraftOverrideSlot.Value(sanitized)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.saveExpenseDraft(sanitized)
      }
    } else {
      editDraftsOverrideFlow.value = editDraftsOverrideFlow.value + (editingExpenseId to draft)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.saveEditExpenseDraft(editingExpenseId, draft)
      }
    }
  }

  fun clearExpenseDraft(editingExpenseId: Long?) {
    if (editingExpenseId == null) {
      newDraftOverrideFlow.value = DraftOverrideSlot.Value(null)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.clearExpenseDraft()
      }
    } else {
      editDraftsOverrideFlow.value = editDraftsOverrideFlow.value + (editingExpenseId to null)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.clearEditExpenseDraft(editingExpenseId)
      }
    }
  }

  suspend fun loadCreditDetailsForExpense(
    expenseId: Long,
  ): Pair<CreditPurchaseEntity, List<CreditPurchaseItemEntity>>? =
    withContext(Dispatchers.IO) {
      repository.getCreditPurchaseForExpenseSnapshot(expenseId)
    }

  fun saveExpense(
    editingId: Long?,
    amount: Double,
    itemName: String,
    categoryKey: String,
    place: String,
    note: String,
    dateIso: String,
    isNeeded: Boolean,
    repeatMonthly: Boolean = false,
    receiptPhotos: List<ReceiptPhotoAttachment> = emptyList(),
    walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
    isCreditPurchase: Boolean = false,
    creditShopId: Long? = null,
    creditItems: List<CreditPurchaseItemDraft> = emptyList(),
  ) {
    if (!amount.isFinite() || amount <= 0.0) return
    val useCredit = isCreditPurchase && (creditShopId != null && creditShopId > 0L)
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    if (editingId == null) {
      newDraftOverrideFlow.value = DraftOverrideSlot.Value(null)
    } else {
      editDraftsOverrideFlow.value = editDraftsOverrideFlow.value + (editingId to null)
    }

    val trimmedItemName = itemName.trim()
    val trimmedPlace = place.trim()
    val trimmedNote = note.trim()
    val yearMonth = BengaliFormatters.yearMonthFromDate(dateIso)
    val nowMs = System.currentTimeMillis()
    val tempId = if (editingId == null) tempOptimisticIdCounter.getAndDecrement() else null
    val resolvedCategory = CategoryCatalog.resolveForExpense(0L, categoryKey, latestResolvedCategories)
    val safePhotos = receiptPhotos.take(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    val photosJson = ReceiptPhotoAttachmentCodec.encodeList(safePhotos)

    val optimisticEntity =
      ExpenseEntity(
        id = editingId ?: tempId!!,
        amount = amount,
        itemName = trimmedItemName,
        category = resolvedCategory.key,
        categoryId = resolvedCategory.id,
        place = trimmedPlace,
        note = trimmedNote,
        dateIso = dateIso,
        yearMonth = yearMonth,
        isNeeded = isNeeded,
        createdAt = nowMs,
        receiptPhotosJson = photosJson,
        walletId = resolvedWalletId,
        isCreditPurchase = useCredit,
      )

    // Optimistically reflect change in UI immediately before Room completes IO
    optimisticExpenseFlow.update { current ->
      if (editingId == null) {
        current.copy(pendingAdds = listOf(optimisticEntity) + current.pendingAdds)
      } else {
        current.copy(upserts = current.upserts + (editingId to optimisticEntity))
      }
    }
    if (editingId == null && yearMonth != selectedYearMonthFlow.value) {
      selectedYearMonthFlow.value = yearMonth
    }

    viewModelScope.launch(safeExceptionHandler) {
      val dbEntity = optimisticEntity.copy(id = editingId ?: 0L)
      var categoryExceededSnackbar = false
      var shopLimitExceededName: String? = null
      var cancelledDuringSave = false
      val saveResult =
        withContext(Dispatchers.IO) {
          runCatching {
            if (tempId != null && tempId in cancelledOptimisticTempIds) {
              cancelledDuringSave = true
              if (safePhotos.isNotEmpty()) {
                ReceiptPhotoStorage.deleteAttachments(safePhotos)
              }
              refreshReceiptPhotosStorageBytes()
              preferencesRepository.clearExpenseDraft()
              return@runCatching
            }
            val previousPhotos =
              if (editingId != null) repository.getExpenseById(editingId)?.receiptPhotos.orEmpty()
              else emptyList()
            val savedExpenseId =
              if (useCredit && creditShopId != null) {
                val itemEntities =
                  creditItems
                    .filter { it.itemName.isNotBlank() }
                    .map { line ->
                      val qty = line.parsedQuantity() ?: 1.0
                      val unit = line.parsedUnitPrice() ?: 0.0
                      CreditPurchaseItemEntity(
                        purchaseId = 0L,
                        itemName = line.itemName.trim(),
                        quantity = qty,
                        unitPrice = unit,
                        lineTotal = qty * unit,
                      )
                    }
                repository.saveCreditExpenseTransaction(
                  expense = dbEntity,
                  shopId = creditShopId,
                  items = itemEntities,
                )
              } else {
                repository.saveExpense(dbEntity)
              }
            if (!useCredit) {
              preferencesRepository.setLastUsedWalletId(resolvedWalletId)
            }
            if (tempId != null && savedExpenseId > 0L) {
              resolvedOptimisticTempIdToDbId[tempId] = savedExpenseId
              resolvedOptimisticTempIdToDbId.remove(tempId + 64L)
              if (tempId in cancelledOptimisticTempIds) {
                cancelledDuringSave = true
                if (resolvedOptimisticTempIdToDbId.remove(tempId) != null) {
                  repository.deleteExpense(dbEntity.copy(id = savedExpenseId))
                  if (safePhotos.isNotEmpty()) {
                    ReceiptPhotoStorage.deleteAttachments(safePhotos)
                  }
                  refreshReceiptPhotosStorageBytes()
                }
                preferencesRepository.clearExpenseDraft()
                return@runCatching
              }
            }
            val keptKeys = safePhotos.map { it.fileName.ifBlank { it.photoPath } }.toSet()
            val removedOriginals =
              previousPhotos.filter { prev ->
                prev.fileName.ifBlank { prev.photoPath } !in keptKeys
              }
            if (removedOriginals.isNotEmpty()) {
              ReceiptPhotoStorage.deleteAttachments(removedOriginals)
            }
            refreshReceiptPhotosStorageBytes()
            if (editingId == null) {
              preferencesRepository.clearExpenseDraft()
              if (repeatMonthly && !useCredit) {
                val day = dateIso.takeLast(2).toIntOrNull()?.coerceIn(1, 31) ?: 1
                val ruleTitle = trimmedItemName.ifBlank { resolvedCategory.label(latestLanguage) }
                val rule =
                  RecurringRuleEntity(
                    itemName = ruleTitle,
                    amount = amount,
                    category = resolvedCategory.key,
                    categoryId = resolvedCategory.id,
                    place = trimmedPlace,
                    isNeeded = isNeeded,
                    frequency = RecurringFrequency.MONTHLY.key,
                    dayOfMonth = day,
                    startDateIso = dateIso,
                    endDateIso = null,
                    remindDaysBefore = 1,
                    isPaused = false,
                    lastProcessedDateIso = dateIso,
                    walletId = resolvedWalletId,
                  )
                repository.saveRecurringRule(rule)
                appContext?.let { ctx -> RecurringExpenseScheduler.ensureDailyScheduled(ctx) }
              }
            } else {
              preferencesRepository.clearEditExpenseDraft(editingId)
            }

            if (useCredit && creditShopId != null) {
              val shopSummary =
                MoneyManagerEngine.computeShopOverview(
                  shops = repository.getAllShopsSnapshot(),
                  creditPurchases = repository.getAllCreditPurchasesSnapshot(),
                  creditItems = repository.getAllCreditPurchaseItemsSnapshot(),
                  shopPayments = repository.getAllShopPaymentsSnapshot(),
                  expenses = repository.getAllExpensesSnapshot(),
                  todayIso = dateIso,
                  language = latestLanguage,
                ).allSummaries.firstOrNull { it.shop.id == creditShopId }
              if (shopSummary?.limitStatus == com.example.util.ShopLimitStatus.EXCEEDED) {
                shopLimitExceededName = shopSummary.shop.name
              }
            }

            // Check per-category budget thresholds scoped to the active/matching salary-cycle period (or calendar month fallback)
            val freshCategories =
              repository.getAllCategoriesSnapshot().map(CategoryCatalog::fromEntity)
            val targetCat =
              freshCategories.firstOrNull { !it.isIncome && it.id == resolvedCategory.id }
                ?: resolvedCategory
            val catBudget = targetCat.monthlyBudget
            if (catBudget != null && catBudget > 0.0 && savedExpenseId > 0L) {
              val allPeriods = repository.getAllPeriodsSnapshot()
              val matchingPeriod = PeriodAnalyticsEngine.findPeriodForDate(dateIso, allPeriods)
              val allExpenses = repository.getAllExpensesSnapshot()
              val (periodSpent, alertScopeKey, periodLabel) =
                if (matchingPeriod != null) {
                  val spent =
                    allExpenses
                      .filter {
                        PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, matchingPeriod) &&
                          (it.categoryId == targetCat.id ||
                            (it.categoryId <= 0L && it.category.equals(targetCat.key, ignoreCase = true)))
                      }
                      .sumOf { it.amount }
                  val label =
                    PeriodAnalyticsEngine.formatPeriodRangeLabel(
                      matchingPeriod.startDate,
                      matchingPeriod.endDate,
                      latestLanguage,
                    )
                  Triple(spent, "period_${matchingPeriod.id}", label)
                } else {
                  val monthSpent =
                    allExpenses
                      .filter {
                        it.yearMonth == yearMonth &&
                          (it.categoryId == targetCat.id ||
                            (it.categoryId <= 0L && it.category.equals(targetCat.key, ignoreCase = true)))
                      }
                      .sumOf { it.amount }
                  Triple(monthSpent, yearMonth, "")
                }
              val ratio = periodSpent / catBudget
              if (ratio > 1.0) {
                categoryExceededSnackbar = true
              }
              val alertsEnabled = preferencesRepository.categoryBudgetAlertsEnabled.first()
              if (alertsEnabled) {
                if (ratio >= 1.0) {
                  val key100 = "$alertScopeKey|${targetCat.id}|100"
                  if (preferencesRepository.markCategoryBudgetAlertTriggered(key100)) {
                    appContext?.let { ctx ->
                      ReminderNotificationHelper.showCategoryBudgetAlertNotification(
                        context = ctx,
                        categoryName = targetCat.label(latestLanguage),
                        spent = periodSpent,
                        budget = catBudget,
                        thresholdPercent = 100,
                        yearMonth = yearMonth,
                        categoryId = targetCat.id,
                        language = latestLanguage,
                        periodLabel = periodLabel,
                      )
                    }
                  }
                } else if (ratio >= 0.80) {
                  val key80 = "$alertScopeKey|${targetCat.id}|80"
                  if (preferencesRepository.markCategoryBudgetAlertTriggered(key80)) {
                    appContext?.let { ctx ->
                      ReminderNotificationHelper.showCategoryBudgetAlertNotification(
                        context = ctx,
                        categoryName = targetCat.label(latestLanguage),
                        spent = periodSpent,
                        budget = catBudget,
                        thresholdPercent = 80,
                        yearMonth = yearMonth,
                        categoryId = targetCat.id,
                        language = latestLanguage,
                        periodLabel = periodLabel,
                      )
                    }
                  }
                }
              }
            }
            appContext?.let { ctx ->
              RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
            }
          }
        }
      val wasCancelled =
        cancelledDuringSave || (tempId != null && tempId in cancelledOptimisticTempIds)
      optimisticExpenseFlow.update { current ->
        if (tempId != null) {
          current.copy(pendingAdds = current.pendingAdds.filterNot { it.id == tempId })
        } else if (editingId != null) {
          current.copy(upserts = current.upserts - editingId)
        } else {
          current
        }
      }
      if (wasCancelled) return@launch
      if (saveResult.isSuccess) {
        when {
          shopLimitExceededName != null -> {
            val sName = shopLimitExceededName!!
            _snackbarMessages.tryEmit(
              if (latestLanguage == AppLanguage.ENGLISH) "$sName credit limit exceeded!"
              else "$sName-এর বাকির সীমা ছাড়িয়ে গেছে!"
            )
          }
          categoryExceededSnackbar -> {
            _snackbarMessages.tryEmit(
              if (latestLanguage == AppLanguage.ENGLISH) "Category budget exceeded"
              else "এই ক্যাটাগরির বাজেট পার হয়েছে"
            )
          }
          else -> {
            val formattedAmt = BengaliFormatters.formatTaka(amount, language = latestLanguage)
            _snackbarMessages.tryEmit(
              if (latestLanguage == AppLanguage.ENGLISH) {
                when {
                  editingId != null -> "Expense updated"
                  useCredit -> "Credit expense saved ($formattedAmt)"
                  else -> "Expense saved ($formattedAmt)"
                }
              } else {
                when {
                  editingId != null -> "খরচ আপডেট করা হয়েছে"
                  useCredit -> "বাকিতে খরচ সংরক্ষিত হয়েছে ($formattedAmt)"
                  else -> "নতুন খরচ সংরক্ষিত হয়েছে ($formattedAmt)"
                }
              }
            )
          }
        }
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Something went wrong. Please try again."
          else "দুঃখিত! একটি সমস্যা হয়েছে। আবার চেষ্টা করুন।"
        )
      }
    }
  }

  // ==================== Income Actions ====================

  fun saveIncomeDraft(editingIncomeId: Long?, draft: IncomeDraft) {
    if (editingIncomeId == null) {
      val sanitized = draft.takeIf { it.hasAnyUserData() }
      newIncomeDraftOverrideFlow.value = IncomeDraftOverrideSlot.Value(sanitized)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.saveIncomeDraft(sanitized)
      }
    } else {
      editIncomeDraftsOverrideFlow.value = editIncomeDraftsOverrideFlow.value + (editingIncomeId to draft)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.saveEditIncomeDraft(editingIncomeId, draft)
      }
    }
  }

  fun clearIncomeDraft(editingIncomeId: Long?) {
    if (editingIncomeId == null) {
      newIncomeDraftOverrideFlow.value = IncomeDraftOverrideSlot.Value(null)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.clearIncomeDraft()
      }
    } else {
      editIncomeDraftsOverrideFlow.value = editIncomeDraftsOverrideFlow.value + (editingIncomeId to null)
      viewModelScope.launch(NonCancellable) {
        preferencesRepository.clearEditIncomeDraft(editingIncomeId)
      }
    }
  }

  fun saveIncome(
    editingId: Long?,
    amount: Double,
    sourceName: String,
    categoryKey: String,
    note: String,
    dateIso: String,
    walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  ) {
    if (!amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    if (editingId == null) {
      newIncomeDraftOverrideFlow.value = IncomeDraftOverrideSlot.Value(null)
    } else {
      editIncomeDraftsOverrideFlow.value = editIncomeDraftsOverrideFlow.value + (editingId to null)
    }
    val yearMonth = BengaliFormatters.yearMonthFromDate(dateIso)
    val resolvedCategory =
      CategoryCatalog.resolveForIncome(0L, categoryKey, latestResolvedIncomeCategories)
    val entity =
      IncomeEntity(
        id = editingId ?: 0L,
        amount = amount,
        sourceName = sourceName.trim(),
        category = resolvedCategory.key,
        categoryId = resolvedCategory.id,
        note = note.trim(),
        dateIso = dateIso,
        yearMonth = yearMonth,
        createdAt = System.currentTimeMillis(),
        walletId = resolvedWalletId,
      )
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.saveIncome(entity)
        preferencesRepository.setLastUsedWalletId(resolvedWalletId)
        if (editingId == null) {
          preferencesRepository.clearIncomeDraft()
        } else {
          preferencesRepository.clearEditIncomeDraft(editingId)
        }
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      if (editingId == null && yearMonth != selectedYearMonthFlow.value) {
        selectedYearMonthFlow.value = yearMonth
      }
      val formattedAmt = BengaliFormatters.formatTaka(amount, language = latestLanguage)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Income saved ($formattedAmt)" else "Income updated"
        } else {
          if (editingId == null) "আয় সংরক্ষিত হয়েছে ($formattedAmt)" else "আয় আপডেট করা হয়েছে"
        }
      )
    }
  }

  fun deleteIncome(income: IncomeEntity) {
    editIncomeDraftsOverrideFlow.value = editIncomeDraftsOverrideFlow.value + (income.id to null)
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteIncome(income)
        preferencesRepository.clearEditIncomeDraft(income.id)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Income deleted"
        else "আয়ের এন্ট্রি মুছে ফেলা হয়েছে"
      )
    }
  }

  // ==================== Recurring Rules Actions ====================

  fun saveRecurringRule(
    editingId: Long?,
    itemName: String,
    amount: Double,
    categoryKey: String,
    place: String,
    isNeeded: Boolean,
    frequency: RecurringFrequency,
    weekday: Int,
    dayOfMonth: Int,
    monthOfYear: Int,
    startDateIso: String,
    endDateIso: String?,
    remindDaysBefore: Int,
    isPaused: Boolean = false,
    walletId: Long = WalletEntity.DEFAULT_WALLET_ID,
  ) {
    if (itemName.isBlank() || !amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val resolvedCategory = CategoryCatalog.resolveForExpense(0L, categoryKey, latestResolvedCategories)
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val existing = editingId?.let { repository.getRecurringRuleById(it) }
        val cleanEnd = endDateIso?.trim()?.takeIf { it.length == 10 }
        val rule =
          RecurringRuleEntity(
            id = existing?.id ?: 0L,
            itemName = itemName.trim(),
            amount = amount,
            category = resolvedCategory.key,
            categoryId = resolvedCategory.id,
            place = place.trim(),
            isNeeded = isNeeded,
            frequency = frequency.key,
            weekday = weekday,
            dayOfMonth = dayOfMonth.coerceIn(1, 31),
            monthOfYear = monthOfYear.coerceIn(1, 12),
            startDateIso = startDateIso,
            endDateIso = cleanEnd,
            remindDaysBefore = remindDaysBefore,
            isPaused = isPaused,
            lastProcessedDateIso = existing?.lastProcessedDateIso,
            lastRemindedDueDateIso = existing?.lastRemindedDueDateIso,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            walletId = resolvedWalletId,
          )
        repository.saveRecurringRule(rule)
        appContext?.let { ctx ->
          RecurringExpenseScheduler.ensureDailyScheduled(ctx)
          if (!isPaused) {
            RecurringExecutionCoordinator.processDueRulesAndReminders(ctx)
          }
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Recurring rule saved" else "Recurring rule updated"
        } else {
          if (editingId == null) "পুনরাবৃত্ত নিয়ম সেভ হয়েছে" else "পুনরাবৃত্ত নিয়ম আপডেট হয়েছে"
        }
      )
    }
  }

  fun toggleRecurringRulePaused(ruleId: Long, isPaused: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.setRecurringRulePaused(ruleId, isPaused)
        if (!isPaused) {
          appContext?.let { ctx ->
            RecurringExecutionCoordinator.processDueRulesAndReminders(ctx)
          }
        }
      }
    }
  }

  fun deleteRecurringRule(ruleId: Long, deletePastAutoCreatedEntries: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteRecurringRule(ruleId, deletePastAutoCreatedEntries)
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Recurring rule deleted"
        else "পুনরাবৃত্ত নিয়ম মুছে ফেলা হয়েছে"
      )
    }
  }

  fun processRecurringExpensesCatchUp() {
    val ctx = appContext ?: return
    viewModelScope.launch(Dispatchers.IO + safeExceptionHandler) {
      RecurringExpenseScheduler.ensureDailyScheduled(ctx)
      RecurringExecutionCoordinator.processDueRulesAndReminders(ctx)
    }
  }

  suspend fun findExpenseById(expenseId: Long): ExpenseEntity? =
    withContext(Dispatchers.IO) { repository.getExpenseById(expenseId) }

  fun deleteExpense(expense: ExpenseEntity) {
    editDraftsOverrideFlow.value = editDraftsOverrideFlow.value + (expense.id to null)
    if (expense.id < 0L) {
      cancelledOptimisticTempIds.add(expense.id)
      optimisticExpenseFlow.update { current ->
        current.copy(pendingAdds = current.pendingAdds.filterNot { it.id == expense.id })
      }
      val resolvedDbId = resolvedOptimisticTempIdToDbId.remove(expense.id)
      if (resolvedDbId != null && resolvedDbId > 0L) {
        deleteExpense(expense.copy(id = resolvedDbId))
        return
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Expense deleted"
        else "খরচের এন্ট্রি মুছে ফেলা হয়েছে"
      )
      return
    }
    optimisticExpenseFlow.update { current ->
      current.copy(deletedIds = current.deletedIds + expense.id)
    }
    viewModelScope.launch(safeExceptionHandler) {
      val deleteResult =
        withContext(Dispatchers.IO) {
          runCatching {
            val attachmentsToRemove =
              repository.getExpenseById(expense.id)?.receiptPhotos ?: expense.receiptPhotos
            repository.deleteExpense(expense)
            preferencesRepository.clearEditExpenseDraft(expense.id)
            if (attachmentsToRemove.isNotEmpty()) {
              ReceiptPhotoStorage.deleteAttachments(attachmentsToRemove)
            }
            refreshReceiptPhotosStorageBytes()
            appContext?.let { ctx ->
              RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
            }
          }
        }
      optimisticExpenseFlow.update { current ->
        current.copy(deletedIds = current.deletedIds - expense.id)
      }
      if (deleteResult.isSuccess) {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Expense deleted"
          else "খরচের এন্ট্রি মুছে ফেলা হয়েছে"
        )
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Something went wrong. Please try again."
          else "দুঃখিত! একটি সমস্যা হয়েছে। আবার চেষ্টা করুন।"
        )
      }
    }
  }

  fun saveShoppingItem(
    editingId: Long?,
    name: String,
    estimatedPrice: Double,
    category: ExpenseCategory,
    place: String,
    existingIsBought: Boolean = false,
    existingLinkedExpenseId: Long? = null,
  ) {
    saveShoppingItem(
      editingId = editingId,
      name = name,
      estimatedPrice = estimatedPrice,
      categoryKey = category.name,
      place = place,
      existingIsBought = existingIsBought,
      existingLinkedExpenseId = existingLinkedExpenseId,
    )
  }

  fun saveShoppingItem(
    editingId: Long?,
    name: String,
    estimatedPrice: Double,
    categoryKey: String,
    place: String,
    existingIsBought: Boolean = false,
    existingLinkedExpenseId: Long? = null,
  ) {
    viewModelScope.launch {
      val item =
        ShoppingItemEntity(
          id = editingId ?: 0L,
          name = name.trim(),
          estimatedPrice = estimatedPrice,
          category = categoryKey,
          place = place.trim(),
          isBought = existingIsBought,
          linkedExpenseId = existingLinkedExpenseId,
          createdAt = System.currentTimeMillis(),
        )
      repository.saveShoppingItem(item)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Added to shopping list: ${name.trim()}"
          else "Shopping item updated"
        } else {
          if (editingId == null) "কেনার তালিকায় যোগ হয়েছে: ${name.trim()}"
          else "তালিকার আইটেম আপডেট হয়েছে"
        }
      )
    }
  }

  fun toggleShoppingItemBought(item: ShoppingItemEntity) {
    viewModelScope.launch {
      val today = BengaliFormatters.currentDateIso()
      todayIsoFlow.value = today
      val becameBought = repository.toggleShoppingItemBought(item, today)
      val amt = BengaliFormatters.formatTaka(item.estimatedPrice, language = latestLanguage)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (becameBought) "Bought! Added to expenses: ${item.name} ($amt)"
          else "Moved back to shopping list: ${item.name}"
        } else {
          if (becameBought) "কেনা হয়েছে! খরচে যোগ হয়েছে: ${item.name} ($amt)"
          else "কেনার তালিকায় ফিরিয়ে আনা হয়েছে: ${item.name}"
        }
      )
    }
  }

  fun deleteShoppingItem(item: ShoppingItemEntity) {
    viewModelScope.launch {
      repository.deleteShoppingItem(item)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Removed from shopping list"
        else "তালিকা থেকে মুছে ফেলা হয়েছে"
      )
    }
  }

  fun clearBoughtShoppingItems() {
    viewModelScope.launch {
      repository.deleteBoughtShoppingItems()
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Cleared bought items"
        else "কেনা আইটেমগুলো মুছে ফেলা হয়েছে"
      )
    }
  }

  fun setMonthlyBudget(limitAmount: Double) {
    viewModelScope.launch {
      val periods = repository.getAllPeriodsSnapshot()
      if (periods.isNotEmpty()) {
        val target = periods.firstOrNull { it.id == latestSelectedPeriod.id } ?: periods.firstOrNull { it.isOpen }
        if (target != null) {
          repository.updatePeriodBudgetTransaction(target.id, limitAmount)
        }
      }
      val ym = selectedYearMonthFlow.value
      repository.setMonthlyBudget(ym, limitAmount)
      if (ym == BengaliFormatters.currentYearMonth() ||
        preferencesRepository.userProfile.first().defaultMonthlyBudget == null
      ) {
        preferencesRepository.setDefaultMonthlyBudget(limitAmount)
      }
      val label =
        if (periods.isNotEmpty()) {
          val target = periods.firstOrNull { it.id == latestSelectedPeriod.id } ?: periods.first()
          PeriodAnalyticsEngine.formatPeriodRangeLabel(target.startDate, target.endDate, latestLanguage)
        } else {
          BengaliFormatters.formatBengaliMonthYear(ym, latestLanguage)
        }
      val formatted = BengaliFormatters.formatTaka(limitAmount, language = latestLanguage)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Budget set for $label: $formatted"
        else "$label-এর বাজেট সেট হয়েছে: $formatted"
      )
    }
  }

  fun saveProfileName(name: String, showConfirmation: Boolean = true) {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return
    viewModelScope.launch {
      preferencesRepository.setProfileName(trimmed)
      if (showConfirmation) {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Profile saved"
          else "প্রোফাইল তথ্য সংরক্ষিত হয়েছে"
        )
      }
    }
  }

  fun saveDefaultMonthlyBudget(limitAmount: Double?) {
    viewModelScope.launch {
      val validAmount = limitAmount?.takeIf { it > 0.0 }
      preferencesRepository.setDefaultMonthlyBudget(validAmount)
      if (validAmount != null) {
        val currentYm = BengaliFormatters.currentYearMonth()
        repository.setMonthlyBudget(currentYm, validAmount)
        if (selectedYearMonthFlow.value != currentYm) {
          repository.setMonthlyBudget(selectedYearMonthFlow.value, validAmount)
        }
        val openPeriod = repository.getOpenPeriodSnapshot()
        if (openPeriod != null && openPeriod.budget <= 0.0) {
          repository.updatePeriodBudgetTransaction(openPeriod.id, validAmount)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (validAmount != null) "Default monthly budget updated"
          else "Default monthly budget cleared"
        } else {
          if (validAmount != null) "ডিফল্ট মাসিক বাজেট আপডেট হয়েছে"
          else "ডিফল্ট মাসিক বাজেট মুছে ফেলা হয়েছে"
        }
      )
    }
  }

  fun savePickedAvatar(context: Context, uri: Uri) {
    viewModelScope.launch {
      val savedPath =
        withContext(Dispatchers.IO) { AvatarStorageHelper.savePickedAvatar(context, uri) }
      if (savedPath != null) {
        preferencesRepository.setLocalAvatarPath(savedPath)
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Profile photo updated"
          else "প্রোফাইল ছবি আপডেট হয়েছে"
        )
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Could not load selected photo"
          else "নির্বাচিত ছবিটি সংরক্ষণ করা যায়নি"
        )
      }
    }
  }

  fun removeCustomAvatar(context: Context) {
    viewModelScope.launch {
      val currentPath = preferencesRepository.userProfile.first().localAvatarPath
      withContext(Dispatchers.IO) {
        AvatarStorageHelper.deleteLocalAvatar(context, currentPath)
      }
      preferencesRepository.setLocalAvatarPath(null)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Custom profile photo removed"
        else "কাস্টম প্রোফাইল ছবি সরানো হয়েছে"
      )
    }
  }

  fun exportCsvToUri(contentResolver: ContentResolver, uri: Uri) {
    viewModelScope.launch {
      val today = BengaliFormatters.currentDateIso()
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val expenses = repository.getAllExpensesSnapshot()
            val incomes = repository.getAllIncomesSnapshot()
            val dbCategories = repository.getAllCategoriesSnapshot()
            val categories =
              if (dbCategories.isEmpty()) latestResolvedCategories + latestResolvedIncomeCategories
              else dbCategories.map(CategoryCatalog::fromEntity)
            val wallets = repository.getAllWalletsSnapshot()
            val transfers = repository.getAllWalletTransfersSnapshot()
            val goals = repository.getAllSavingsGoalsSnapshot()
            val goalTxs = repository.getAllSavingsGoalTransactionsSnapshot()
            val debts = repository.getAllDebtsSnapshot()
            val debtPayments = repository.getAllDebtPaymentsSnapshot()
            val shops = repository.getAllShopsSnapshot()
            val creditPurchases = repository.getAllCreditPurchasesSnapshot()
            val shopPayments = repository.getAllShopPaymentsSnapshot()
            val csv =
              CsvExporter.exportExpensesToCsv(
                expenses = expenses,
                language = latestLanguage,
                categories = categories,
                incomes = incomes,
                wallets = wallets,
                transfers = transfers,
                savingsGoals = goals,
                savingsTransactions = goalTxs,
                debts = debts,
                debtPayments = debtPayments,
                shops = shops,
                creditPurchases = creditPurchases,
                shopPayments = shopPayments,
              )
            contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
              out.flush()
            } ?: error("Write error")
          }
        }
      val fileName = BengaliFormatters.csvFileName(today)
      if (result.isSuccess) {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "CSV exported ($fileName)"
          else "CSV সফলভাবে এক্সপোর্ট হয়েছে ($fileName)"
        )
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Could not export CSV. Please try again."
          else "CSV এক্সপোর্ট করা যায়নি। আবার চেষ্টা করুন।"
        )
      }
    }
  }

  fun deleteAllData(activityContext: Context? = null) {
    newDraftOverrideFlow.value = DraftOverrideSlot.Value(null)
    editDraftsOverrideFlow.value = emptyMap()
    newIncomeDraftOverrideFlow.value = IncomeDraftOverrideSlot.Value(null)
    editIncomeDraftsOverrideFlow.value = emptyMap()
    viewModelScope.launch(safeExceptionHandler) {
      if (activityContext != null) {
        runCatching { driveManager?.signOutGoogle(activityContext) }
      }
      val ctx = activityContext ?: appContext
      val currentAvatarPath = preferencesRepository.userProfile.first().localAvatarPath
      val existingTasks = repository.getAllTodoItemsSnapshot()
      val existingDebts = repository.getAllDebtsSnapshot()
      val existingShops = repository.getAllShopsSnapshot()
      withContext(Dispatchers.IO) {
        ctx?.let { context ->
          AvatarStorageHelper.deleteLocalAvatar(context, currentAvatarPath)
          ReceiptPhotoStorage.clearAllReceiptPhotos(context)
          DriveAutoBackupScheduler.cancelAll(context)
          existingTasks.forEach { TaskReminderScheduler.cancelTaskReminder(context, it.id) }
          existingDebts.forEach {
            ReminderNotificationHelper.cancelDebtReminderNotification(context, it.id)
          }
          existingShops.forEach {
            ReminderNotificationHelper.cancelShopReminderNotification(context, it.id)
          }
          ReminderNotificationHelper.cancelSalaryShopReminderNotification(context)
        }
      }
      repository.clearAllUserData()
      repository.ensureDefaultWalletSeeded()
      preferencesRepository.clearAllDataPreferences()
      receiptPhotosTotalBytesFlow.value = 0L
      pendingDriveRestorePromptFlow.value = null
      lastRestoredFromDriveToken = null
      optimisticExpenseFlow.value = OptimisticExpenseState()
      newDraftOverrideFlow.value = null
      editDraftsOverrideFlow.value = emptyMap()
      newIncomeDraftOverrideFlow.value = null
      editIncomeDraftsOverrideFlow.value = emptyMap()
      searchQueryFlow.value = ""
      debtSearchQueryFlow.value = ""
      debtFilterFlow.value = DebtFilter.ALL
      shopSearchQueryFlow.value = ""
      selectedCategoryFilterFlow.value = null
      homeShowAllMonthFlow.value = false
      selectedPeriodIdFlow.value = null
      isBalanceHiddenSessionFlow.value = false
      searchCriteriaFlow.value = SearchCriteria()
      pendingUndoMergeConfirmationFlow.value = null
      isUnlockedThisSessionFlow.value = true
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "All data deleted permanently"
        else "সব ডেটা স্থায়ীভাবে মুছে ফেলা হয়েছে"
      )
    }
  }

  private suspend fun currentDraftsForBackup(): Pair<ExpenseDraft?, Map<Long, ExpenseDraft>> {
    val persistedNew = preferencesRepository.expenseDraft.first()
    val persistedEdits = preferencesRepository.expenseEditDrafts.first()
    val newDraft =
      when (val slot = newDraftOverrideFlow.value) {
        is DraftOverrideSlot.Value -> slot.draft
        null -> persistedNew
      }?.takeIf { it.hasAnyUserData() }
    val editDrafts =
      buildMap {
        putAll(persistedEdits)
        editDraftsOverrideFlow.value.forEach { (id, overrideDraft) ->
          if (overrideDraft == null) remove(id) else put(id, overrideDraft)
        }
      }
    return newDraft to editDrafts
  }

  private suspend fun currentIncomeDraftsForBackup(): Pair<IncomeDraft?, Map<Long, IncomeDraft>> {
    val persistedNew = preferencesRepository.incomeDraft.first()
    val persistedEdits = preferencesRepository.incomeEditDrafts.first()
    val newDraft =
      when (val slot = newIncomeDraftOverrideFlow.value) {
        is IncomeDraftOverrideSlot.Value -> slot.draft
        null -> persistedNew
      }?.takeIf { it.hasAnyUserData() }
    val editDrafts =
      buildMap {
        putAll(persistedEdits)
        editIncomeDraftsOverrideFlow.value.forEach { (id, overrideDraft) ->
          if (overrideDraft == null) remove(id) else put(id, overrideDraft)
        }
      }
    return newDraft to editDrafts
  }

  private suspend fun buildCurrentBackupProfileData(): BackupProfileData {
    val profile = preferencesRepository.userProfile.first()
    val email = preferencesRepository.googleAccountEmail.first()
    val localPhotoBase64 =
      withContext(Dispatchers.IO) {
        AvatarStorageHelper.encodeAvatarToBase64(profile.localAvatarPath)
      }
    return BackupProfileData(
      name = profile.name,
      defaultMonthlyBudget = profile.defaultMonthlyBudget,
      googleAccountEmail = email,
      googlePhotoUrl = profile.googlePhotoUrl,
      localPhotoBase64 = localPhotoBase64,
    )
  }

  fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
    viewModelScope.launch {
      preferencesRepository.setAutoBackupFrequency(frequency)
      val ctx = appContext
      val email = preferencesRepository.googleAccountEmail.first()
      if (ctx != null && !email.isNullOrBlank()) {
        DriveAutoBackupScheduler.syncPeriodicSchedule(ctx, frequency)
      }
    }
  }

  fun setBackupIncludePhotos(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setBackupIncludePhotos(enabled)
    }
  }

  fun triggerAutoBackupIfDueOnLaunch() {
    if (hasAttemptedAutoBackupThisSession) return
    hasAttemptedAutoBackupThisSession = true
    val manager = driveManager ?: return

    viewModelScope.launch(safeExceptionHandler) {
      val email = preferencesRepository.googleAccountEmail.first() ?: return@launch
      if (email.isBlank()) return@launch
      val frequency = preferencesRepository.autoBackupFrequency.first()
      appContext?.let { ctx -> DriveAutoBackupScheduler.syncPeriodicSchedule(ctx, frequency) }
      val intervalDays = frequency.intervalDays ?: return@launch

      val today = BengaliFormatters.currentDateIso()
      val lastBackup = preferencesRepository.lastBackupDateIso.first()
      val isDue =
        lastBackup == null || BengaliFormatters.daysBetweenDates(lastBackup, today) >= intervalDays
      if (!isDue) return@launch

      val result =
        runCatching {
          val token = manager.tryGetSilentAccessToken().getOrThrow()
          val profileData = buildCurrentBackupProfileData()
          val customCats = preferencesRepository.customCategories.first()
          val (newDraft, editDrafts) = currentDraftsForBackup()
          val (newIncomeDraft, editIncomeDrafts) = currentIncomeDraftsForBackup()
          val hasPeriodSetup = preferencesRepository.hasCompletedPeriodSetup.first()
          val salaryDay = preferencesRepository.expectedSalaryDay.first()
          val startHidden = preferencesRepository.startWithBalanceHidden.first()
          val lastWalletId = preferencesRepository.lastUsedWalletId.first()
          val includePhotos = preferencesRepository.backupIncludePhotos.first()
          if (includePhotos) {
            val (allExpenses, allDebts, allShops) =
              withContext(Dispatchers.IO) {
                Triple(
                  repository.getAllExpensesSnapshot(),
                  repository.getAllDebtsSnapshot(),
                  repository.getAllShopsSnapshot(),
                )
              }
            manager.syncReceiptPhotosToDrive(token, allExpenses, allDebts, allShops).getOrThrow()
          }
          val json =
            withContext(Dispatchers.IO) {
              repository.exportBackupJson(
                todayIso = today,
                profile = profileData,
                customCategories = customCats,
                expenseDraft = newDraft,
                expenseEditDrafts = editDrafts,
                incomeDraft = newIncomeDraft,
                incomeEditDrafts = editIncomeDrafts,
                hasCompletedPeriodSetup = hasPeriodSetup,
                expectedSalaryDay = salaryDay,
                startWithBalanceHidden = startHidden,
                lastUsedWalletId = lastWalletId,
              )
            }
          manager.uploadBackupToAppDataFolder(token, json).getOrThrow()
        }

      if (result.isSuccess) {
        preferencesRepository.setLastBackupSuccess(System.currentTimeMillis(), today)
      } else {
        val silentMsg =
          if (latestLanguage == AppLanguage.ENGLISH) "Backup failed, check internet"
          else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
        preferencesRepository.setLastAutoBackupError(silentMsg)
        _toastMessages.tryEmit(silentMsg)
      }
    }
  }

  fun signInWithGoogle(activityContext: Context) {
    val manager = driveManager ?: return
    val pkgName = activityContext.packageName ?: appContext?.packageName
    viewModelScope.launch {
      isDriveBusyFlow.value = true
      suppressNextAutoLock()
      val signInResult = manager.signInWithGoogle(activityContext)
      signInResult
        .onSuccess { accountInfo ->
          preferencesRepository.setGoogleAccount(accountInfo.email, accountInfo.photoUrl)
          val existingName = preferencesRepository.userProfile.first().name
          if (existingName.isBlank() && !accountInfo.displayName.isNullOrBlank()) {
            preferencesRepository.setProfileName(accountInfo.displayName)
          }
          suppressNextAutoLock()
          val authResult = manager.authorizeDriveAppData(activityContext)
          authResult
            .onSuccess { outcome ->
              when (outcome) {
                is DriveAuthOutcome.Ready -> {
                  suppressNextBackgroundLock = false
                  handleSuccessfulDriveSignInAndAuth(
                    email = accountInfo.email,
                    token = outcome.accessToken,
                  )
                }
                is DriveAuthOutcome.NeedsResolution -> {
                  isDriveBusyFlow.value = false
                  _driveResolutionRequests.tryEmit(
                    PendingDriveAction(outcome.pendingIntent, PendingDrivePurpose.SIGN_IN_BACKUP)
                  )
                }
              }
            }
            .onFailure { err ->
              suppressNextBackgroundLock = false
              isDriveBusyFlow.value = false
              _snackbarMessages.tryEmit(
                GoogleDriveBackupManager.formatDriveErrorMessage(err, latestLanguage, pkgName)
              )
            }
        }
        .onFailure { err ->
          suppressNextBackgroundLock = false
          isDriveBusyFlow.value = false
          _snackbarMessages.tryEmit(
            GoogleDriveBackupManager.formatSignInErrorMessage(err, latestLanguage, pkgName)
          )
        }
    }
  }

  private suspend fun handleSuccessfulDriveSignInAndAuth(
    email: String?,
    token: String,
  ) {
    val manager = driveManager ?: run {
      isDriveBusyFlow.value = false
      return
    }
    val resolvedEmail = email ?: preferencesRepository.googleAccountEmail.first().orEmpty()
    manager.tryGetSilentCalendarAccessToken().onSuccess { calToken ->
      syncAllActiveRemindersWithCalendarToken(calToken)
    }

    val isFreshLocalDb =
      withContext(Dispatchers.IO) {
        repository.getAllExpensesSnapshot().isEmpty() &&
          repository.getAllIncomesSnapshot().isEmpty()
      }
    val alreadyPromptedForEmail =
      resolvedEmail.isNotBlank() &&
        preferencesRepository.promptedDriveRestoreEmail.first() == resolvedEmail
    val remoteMeta =
      if (isFreshLocalDb && !alreadyPromptedForEmail) {
        manager.getLatestBackupMetadata(token).getOrNull()
      } else {
        null
      }

    isDriveBusyFlow.value = false
    if (remoteMeta != null && resolvedEmail.isNotBlank()) {
      preferencesRepository.setPromptedDriveRestoreEmail(resolvedEmail)
      pendingDriveRestorePromptFlow.value =
        DriveRestorePromptState(
          modifiedLabel = formatDriveModifiedLabel(remoteMeta.modifiedTimeIso, latestLanguage),
          accountEmail = resolvedEmail,
        )
    } else {
      val freq = preferencesRepository.autoBackupFrequency.first()
      appContext?.let { ctx ->
        DriveAutoBackupScheduler.syncPeriodicSchedule(ctx, freq)
        DriveAutoBackupScheduler.enqueueOneTimeAfterSignIn(ctx)
      }
      if (resolvedEmail.isNotBlank()) {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Signed in: $resolvedEmail"
          else "Google যুক্ত হয়েছে: $resolvedEmail"
        )
      }
    }
  }

  fun dismissPendingDriveRestorePrompt() {
    pendingDriveRestorePromptFlow.value = null
    viewModelScope.launch {
      val email = preferencesRepository.googleAccountEmail.first()
      if (!email.isNullOrBlank()) {
        val freq = preferencesRepository.autoBackupFrequency.first()
        appContext?.let { ctx ->
          DriveAutoBackupScheduler.syncPeriodicSchedule(ctx, freq)
          DriveAutoBackupScheduler.enqueueOneTimeAfterSignIn(ctx)
        }
      }
    }
  }

  fun confirmPendingDriveRestorePrompt(activityContext: Context? = null) {
    pendingDriveRestorePromptFlow.value = null
    restoreFromGoogleDrive(activityContext)
  }

  fun signOutGoogle(activityContext: Context) {
    viewModelScope.launch {
      driveManager?.signOutGoogle(activityContext)
      preferencesRepository.clearGoogleAccount()
      pendingDriveRestorePromptFlow.value = null
      lastRestoredFromDriveToken = null
      appContext?.let { DriveAutoBackupScheduler.cancelAll(it) }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Signed out of Google Drive"
        else "Google অ্যাকাউন্ট থেকে সাইন-আউট হয়েছে"
      )
    }
  }

  fun backupNowToGoogleDrive(activityContext: Context? = null) {
    val manager = driveManager ?: return
    val pkgName = activityContext?.packageName ?: appContext?.packageName
    viewModelScope.launch {
      isDriveBusyFlow.value = true
      suppressNextAutoLock()
      val authResult =
        if (activityContext != null) manager.authorizeDriveAppData(activityContext)
        else manager.authorizeDriveAppData()
      authResult
        .onSuccess { outcome ->
          when (outcome) {
            is DriveAuthOutcome.Ready -> {
              suppressNextBackgroundLock = false
              performDriveUploadWithToken(outcome.accessToken, allowSilentRetry = true)
            }
            is DriveAuthOutcome.NeedsResolution -> {
              isDriveBusyFlow.value = false
              _driveResolutionRequests.tryEmit(
                PendingDriveAction(outcome.pendingIntent, PendingDrivePurpose.MANUAL_BACKUP)
              )
            }
          }
        }
        .onFailure { err ->
          suppressNextBackgroundLock = false
          isDriveBusyFlow.value = false
          _snackbarMessages.tryEmit(
            GoogleDriveBackupManager.formatDriveErrorMessage(err, latestLanguage, pkgName)
          )
        }
    }
  }

  fun restoreFromGoogleDrive(activityContext: Context? = null) {
    val manager = driveManager ?: return
    val pkgName = activityContext?.packageName ?: appContext?.packageName
    viewModelScope.launch {
      isDriveBusyFlow.value = true
      suppressNextAutoLock()
      val authResult =
        if (activityContext != null) manager.authorizeDriveAppData(activityContext)
        else manager.authorizeDriveAppData()
      authResult
        .onSuccess { outcome ->
          when (outcome) {
            is DriveAuthOutcome.Ready -> {
              suppressNextBackgroundLock = false
              performDriveDownloadWithToken(outcome.accessToken, allowSilentRetry = true)
            }
            is DriveAuthOutcome.NeedsResolution -> {
              isDriveBusyFlow.value = false
              _driveResolutionRequests.tryEmit(
                PendingDriveAction(outcome.pendingIntent, PendingDrivePurpose.RESTORE)
              )
            }
          }
        }
        .onFailure { err ->
          suppressNextBackgroundLock = false
          isDriveBusyFlow.value = false
          _snackbarMessages.tryEmit(
            GoogleDriveBackupManager.formatDriveErrorMessage(err, latestLanguage, pkgName)
          )
        }
    }
  }

  fun onDriveAuthResolutionResult(
    resultCode: Int,
    data: Intent?,
    purpose: PendingDrivePurpose,
    activityContext: Context? = null,
  ) {
    val manager = driveManager ?: return
    val pkgName = activityContext?.packageName ?: appContext?.packageName
    if (resultCode != Activity.RESULT_OK) {
      isDriveBusyFlow.value = false
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Google Drive permission was not granted."
        else "Google Drive অনুমতি দেওয়া হয়নি।"
      )
      return
    }
    viewModelScope.launch {
      val tokenResult =
        if (activityContext != null) manager.extractAccessTokenFromActivityResult(data, activityContext)
        else manager.extractAccessTokenFromActivityResult(data)
      tokenResult
        .onSuccess { token ->
          when (purpose) {
            PendingDrivePurpose.SIGN_IN_BACKUP -> {
              val email = preferencesRepository.googleAccountEmail.first()
              handleSuccessfulDriveSignInAndAuth(email = email, token = token)
            }
            PendingDrivePurpose.MANUAL_BACKUP ->
              performDriveUploadWithToken(token, allowSilentRetry = true)
            PendingDrivePurpose.RESTORE ->
              performDriveDownloadWithToken(token, allowSilentRetry = true)
            PendingDrivePurpose.CALENDAR_SYNC -> {
              val targetId = pendingCalendarSyncItemId
              pendingCalendarSyncItemId = null
              if (targetId != null) {
                repository.getTodoItemById(targetId)?.let { item ->
                  syncSingleItemWithToken(token, item)
                }
              } else {
                syncAllActiveRemindersWithCalendarToken(token)
              }
            }
          }
        }
        .onFailure { err ->
          isDriveBusyFlow.value = false
          _snackbarMessages.tryEmit(
            GoogleDriveBackupManager.formatDriveErrorMessage(err, latestLanguage, pkgName)
          )
        }
    }
  }

  private suspend fun performDriveUploadWithToken(
    token: String,
    allowSilentRetry: Boolean = true,
  ) {
    val manager = driveManager ?: return
    isDriveBusyFlow.value = true
    val today = BengaliFormatters.currentDateIso()
    todayIsoFlow.value = today
    val result =
      runCatching {
        val profileData = buildCurrentBackupProfileData()
        val customCats = preferencesRepository.customCategories.first()
        val (newDraft, editDrafts) = currentDraftsForBackup()
        val (newIncomeDraft, editIncomeDrafts) = currentIncomeDraftsForBackup()
        val hasPeriodSetup = preferencesRepository.hasCompletedPeriodSetup.first()
        val salaryDay = preferencesRepository.expectedSalaryDay.first()
        val startHidden = preferencesRepository.startWithBalanceHidden.first()
        val lastWalletId = preferencesRepository.lastUsedWalletId.first()
        val includePhotos = preferencesRepository.backupIncludePhotos.first()
        if (includePhotos) {
          val (allExpenses, allDebts, allShops) =
            withContext(Dispatchers.IO) {
              Triple(
                repository.getAllExpensesSnapshot(),
                repository.getAllDebtsSnapshot(),
                repository.getAllShopsSnapshot(),
              )
            }
          manager.syncReceiptPhotosToDrive(token, allExpenses, allDebts, allShops).getOrThrow()
        }
        val json =
          withContext(Dispatchers.IO) {
            repository.exportBackupJson(
              todayIso = today,
              profile = profileData,
              customCategories = customCats,
              expenseDraft = newDraft,
              expenseEditDrafts = editDrafts,
              incomeDraft = newIncomeDraft,
              incomeEditDrafts = editIncomeDrafts,
              hasCompletedPeriodSetup = hasPeriodSetup,
              expectedSalaryDay = salaryDay,
              startWithBalanceHidden = startHidden,
              lastUsedWalletId = lastWalletId,
            )
          }
        manager.uploadBackupToAppDataFolder(token, json).getOrThrow()
      }

    if (result.isSuccess) {
      isDriveBusyFlow.value = false
      preferencesRepository.setLastBackupSuccess(System.currentTimeMillis(), today)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Backup uploaded to Google Drive"
        else "Google Drive-এ ব্যাকআপ সফল হয়েছে"
      )
      return
    }

    val err = result.exceptionOrNull()!!
    if (err is DriveUnauthorizedException && allowSilentRetry) {
      val refreshed = manager.tryGetSilentAccessToken()
      if (refreshed.isSuccess) {
        performDriveUploadWithToken(refreshed.getOrThrow(), allowSilentRetry = false)
        return
      }
      val authOutcome = manager.authorizeDriveAppData()
      if (authOutcome.isSuccess && authOutcome.getOrNull() is DriveAuthOutcome.NeedsResolution) {
        isDriveBusyFlow.value = false
        val pending = (authOutcome.getOrNull() as DriveAuthOutcome.NeedsResolution).pendingIntent
        _driveResolutionRequests.tryEmit(
          PendingDriveAction(pending, PendingDrivePurpose.MANUAL_BACKUP)
        )
        return
      }
    }

    isDriveBusyFlow.value = false
    val msg =
      when {
        GoogleDriveBackupManager.isNetworkFailure(err) ->
          if (latestLanguage == AppLanguage.ENGLISH) "Backup failed, check internet"
          else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
        err is DriveRateOrQuotaException || err is DriveUnauthorizedException ->
          GoogleDriveBackupManager.formatDriveErrorMessage(
            err,
            latestLanguage,
            appContext?.packageName,
          )
        else ->
          if (latestLanguage == AppLanguage.ENGLISH) "Google Drive backup failed. Try again."
          else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
      }
    preferencesRepository.setLastAutoBackupError(msg)
    _snackbarMessages.tryEmit(msg)
  }

  private suspend fun performDriveDownloadWithToken(
    token: String,
    allowSilentRetry: Boolean = true,
  ) {
    val manager = driveManager ?: return
    isDriveBusyFlow.value = true
    val downloadResult = manager.downloadBackupFromAppDataFolder(token)
    if (downloadResult.isFailure) {
      val err = downloadResult.exceptionOrNull()!!
      if (err is DriveUnauthorizedException && allowSilentRetry) {
        val refreshed = manager.tryGetSilentAccessToken()
        if (refreshed.isSuccess) {
          performDriveDownloadWithToken(refreshed.getOrThrow(), allowSilentRetry = false)
          return
        }
        val authOutcome = manager.authorizeDriveAppData()
        if (authOutcome.isSuccess && authOutcome.getOrNull() is DriveAuthOutcome.NeedsResolution) {
          isDriveBusyFlow.value = false
          val pending = (authOutcome.getOrNull() as DriveAuthOutcome.NeedsResolution).pendingIntent
          _driveResolutionRequests.tryEmit(
            PendingDriveAction(pending, PendingDrivePurpose.RESTORE)
          )
          return
        }
      }
      isDriveBusyFlow.value = false
      val msg =
        when {
          err is NoSuchElementException ->
            if (latestLanguage == AppLanguage.ENGLISH) "No backup found in your Google Drive yet."
            else "আপনার Google Drive-এ এখনও কোনো ব্যাকআপ পাওয়া যায়নি।"
          GoogleDriveBackupManager.isNetworkFailure(err) ->
            if (latestLanguage == AppLanguage.ENGLISH) "Backup failed, check internet"
            else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
          err is DriveRateOrQuotaException || err is DriveUnauthorizedException ->
            GoogleDriveBackupManager.formatDriveErrorMessage(
              err,
              latestLanguage,
              appContext?.packageName,
            )
          else ->
            if (latestLanguage == AppLanguage.ENGLISH) "Failed to download backup from Google Drive."
            else "Google Drive থেকে ব্যাকআপ ডাউনলোড করা যায়নি।"
        }
      _snackbarMessages.tryEmit(msg)
      return
    }

    isDriveBusyFlow.value = false
    val rawJson = downloadResult.getOrThrow()
    val decoded = BackupJsonCodec.decode(rawJson)
    decoded
      .onSuccess { payload ->
        lastRestoredFromDriveToken = token
        pendingRestorePayloadFlow.value = payload
      }
      .onFailure {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Drive backup file is corrupted."
          else "Google Drive ব্যাকআপ ফাইলটি পড়া যায়নি।"
        )
      }
  }

  fun exportBackupToUri(contentResolver: ContentResolver, uri: Uri) {
    viewModelScope.launch {
      val today = BengaliFormatters.currentDateIso()
      todayIsoFlow.value = today
      val includePhotos = preferencesRepository.backupIncludePhotos.first()
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val profileData = buildCurrentBackupProfileData()
            val customCats = preferencesRepository.customCategories.first()
            val (newDraft, editDrafts) = currentDraftsForBackup()
            val (newIncomeDraft, editIncomeDrafts) = currentIncomeDraftsForBackup()
            val hasPeriodSetup = preferencesRepository.hasCompletedPeriodSetup.first()
            val salaryDay = preferencesRepository.expectedSalaryDay.first()
            val startHidden = preferencesRepository.startWithBalanceHidden.first()
            val lastWalletId = preferencesRepository.lastUsedWalletId.first()
            val json =
              repository.exportBackupJson(
                todayIso = today,
                profile = profileData,
                customCategories = customCats,
                expenseDraft = newDraft,
                expenseEditDrafts = editDrafts,
                incomeDraft = newIncomeDraft,
                incomeEditDrafts = editIncomeDrafts,
                hasCompletedPeriodSetup = hasPeriodSetup,
                expectedSalaryDay = salaryDay,
                startWithBalanceHidden = startHidden,
                lastUsedWalletId = lastWalletId,
              )
            val allExpenses =
              if (includePhotos) repository.getAllExpensesSnapshot() else emptyList()
            val allDebts =
              if (includePhotos) repository.getAllDebtsSnapshot() else emptyList()
            val allShops =
              if (includePhotos) repository.getAllShopsSnapshot() else emptyList()
            contentResolver.openOutputStream(uri)?.use { out ->
              val ctx = appContext
              if (includePhotos && ctx != null) {
                ReceiptPhotoStorage.writeBackupZip(ctx, json, allExpenses, out, allDebts, allShops)
              } else {
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
              }
            } ?: error("Write error")
          }
        }
      val fileName =
        if (includePhotos) "hisab-backup-$today.zip"
        else BengaliFormatters.backupFileName(today)
      if (result.isSuccess) {
        preferencesRepository.setLastBackupSuccess(System.currentTimeMillis(), today)
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Backup saved ($fileName)"
          else "ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে ($fileName)"
        )
      } else {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Could not save backup. Please try again."
          else "ব্যাকআপ সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।"
        )
      }
    }
  }

  fun prepareRestoreFromUri(contentResolver: ContentResolver, uri: Uri) {
    viewModelScope.launch {
      val decoded =
        withContext(Dispatchers.IO) {
          runCatching {
            val bytes =
              contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Read error")
            val raw =
              appContext?.let { ctx ->
                ReceiptPhotoStorage.extractBackupFromZipOrJson(ctx, bytes).getOrThrow()
              } ?: bytes.toString(Charsets.UTF_8)
            BackupJsonCodec.decode(raw).getOrThrow()
          }
        }
      decoded
        .onSuccess { payload ->
          lastRestoredFromDriveToken = null
          pendingRestorePayloadFlow.value = payload
        }
        .onFailure {
          _snackbarMessages.tryEmit(
            if (latestLanguage == AppLanguage.ENGLISH) "Invalid backup JSON or ZIP file selected."
            else "দুঃখিত! সঠিক হিসাব ব্যাকআপ JSON বা ZIP ফাইল নির্বাচন করুন।"
          )
        }
    }
  }

  fun confirmRestore() {
    val payload = pendingRestorePayloadFlow.value ?: return
    val driveTokenForPhotos = lastRestoredFromDriveToken
    viewModelScope.launch(safeExceptionHandler) {
      val reboundPayload =
        withContext(Dispatchers.IO) {
          val ctx = appContext
          val adjustedExpenses =
            if (ctx != null) {
              payload.expenses.map { exp ->
                if (exp.receiptPhotosJson.isBlank()) exp
                else exp.copy(
                  receiptPhotosJson =
                    ReceiptPhotoStorage.rebindAttachmentsToLocalDir(ctx, exp.receiptPhotosJson)
                )
              }
            } else {
              payload.expenses
            }
          val adjustedDebts =
            if (ctx != null) {
              payload.debts.map { debt ->
                if (debt.photosJson.isBlank()) debt
                else debt.copy(
                  photosJson =
                    ReceiptPhotoStorage.rebindAttachmentsToLocalDir(ctx, debt.photosJson)
                )
              }
            } else {
              payload.debts
            }
          val adjustedShops =
            if (ctx != null) {
              payload.shops.map { shop ->
                if (shop.photosJson.isBlank()) shop
                else shop.copy(
                  photosJson =
                    ReceiptPhotoStorage.rebindAttachmentsToLocalDir(ctx, shop.photosJson)
                )
              }
            } else {
              payload.shops
            }
          val adjustedPayload =
            payload.copy(
              expenses = adjustedExpenses,
              debts = adjustedDebts,
              shops = adjustedShops,
            )
          if (driveTokenForPhotos != null && driveManager != null) {
            runCatching {
              driveManager.downloadMissingReceiptPhotosFromDrive(
                accessToken = driveTokenForPhotos,
                expenses = adjustedPayload.expenses,
                debts = adjustedPayload.debts,
                shops = adjustedPayload.shops,
              )
            }
          }
          adjustedPayload
        }
      lastRestoredFromDriveToken = null
      repository.replaceAllDataSafely(reboundPayload)
      preferencesRepository.replaceCustomCategories(reboundPayload.customCategories)
      preferencesRepository.replaceDraftsFromBackup(
        reboundPayload.expenseDraft,
        reboundPayload.expenseEditDrafts,
        reboundPayload.incomeDraft,
        reboundPayload.incomeEditDrafts,
      )
      newDraftOverrideFlow.value =
        DraftOverrideSlot.Value(reboundPayload.expenseDraft?.takeIf { it.hasAnyUserData() })
      editDraftsOverrideFlow.value = reboundPayload.expenseEditDrafts
      newIncomeDraftOverrideFlow.value =
        IncomeDraftOverrideSlot.Value(reboundPayload.incomeDraft?.takeIf { it.hasAnyUserData() })
      editIncomeDraftsOverrideFlow.value = reboundPayload.incomeEditDrafts
      reboundPayload.profile?.let { profileData ->
        val restoredAvatarPath =
          appContext?.let { ctx ->
            withContext(Dispatchers.IO) {
              AvatarStorageHelper.restoreAvatarFromBase64(ctx, profileData.localPhotoBase64)
            }
          }
        preferencesRepository.restoreProfileFromBackup(profileData, restoredAvatarPath)
      }
      if (reboundPayload.hasCompletedPeriodSetup != null) {
        preferencesRepository.setHasCompletedPeriodSetup(reboundPayload.hasCompletedPeriodSetup)
      } else if (
        reboundPayload.periods.isNotEmpty() ||
          reboundPayload.expenses.isNotEmpty() ||
          reboundPayload.incomes.isNotEmpty()
      ) {
        preferencesRepository.setHasCompletedPeriodSetup(true)
      }
      if (reboundPayload.expectedSalaryDay != null) {
        preferencesRepository.setExpectedSalaryDay(reboundPayload.expectedSalaryDay)
      }
      if (reboundPayload.startWithBalanceHidden != null) {
        preferencesRepository.setStartWithBalanceHidden(reboundPayload.startWithBalanceHidden)
        isBalanceHiddenSessionFlow.value = reboundPayload.startWithBalanceHidden
      }
      reboundPayload.lastUsedWalletId?.takeIf { it > 0L }?.let { restoredWalletId ->
        preferencesRepository.setLastUsedWalletId(restoredWalletId)
      }
      selectedPeriodIdFlow.value = null
      withContext(Dispatchers.IO) { refreshReceiptPhotosStorageBytes() }
      appContext?.let { ctx ->
        TaskReminderScheduler.rescheduleAllTaskReminders(ctx, reboundPayload.todoItems)
      }
      pendingRestorePayloadFlow.value = null
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "All data restored successfully!"
        else "সব ডেটা সফলভাবে রিস্টোর হয়েছে!"
      )
    }
  }

  fun cancelRestore() {
    lastRestoredFromDriveToken = null
    pendingRestorePayloadFlow.value = null
  }

  // ==================== CSV Import Actions ====================

  suspend fun getCsvDuplicateKeysSnapshot(): Set<String> =
    withContext(Dispatchers.IO) {
      CsvImporter.buildExistingDuplicateKeys(
        expenses = repository.getAllExpensesSnapshot(),
        incomes = repository.getAllIncomesSnapshot(),
      )
    }

  fun executeCsvImport(plan: CsvImportPlan, language: AppLanguage) {
    if (isCsvImportingFlow.value || plan.willImportCount <= 0) return
    isCsvImportingFlow.value = true
    viewModelScope.launch(safeExceptionHandler) {
      val batchId = "csv_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
      val defaultBudget = preferencesRepository.userProfile.first().defaultMonthlyBudget ?: 0.0
      val execResult =
        withContext(Dispatchers.IO) {
          runCatching {
            repository.importCsvBatchTransaction(
              batchId = batchId,
              expensesToInsert = plan.expensesToInsert,
              incomesToInsert = plan.incomesToInsert,
              newCategories = plan.newCategories,
              defaultFallbackBudget = defaultBudget,
            )
          }
        }
      isCsvImportingFlow.value = false
      execResult
        .onSuccess { res ->
          val totalInserted = res.expensesInserted + res.incomesInserted
          val skipped = (plan.totalRows - totalInserted).coerceAtLeast(0)
          val addedStr = BengaliFormatters.formatInt(totalInserted, language)
          val skippedStr = BengaliFormatters.formatInt(skipped, language)
          val summary =
            if (language == AppLanguage.ENGLISH) "$addedStr added, $skippedStr skipped"
            else "${addedStr}টি যোগ হয়েছে, ${skippedStr}টি বাদ"
          preferencesRepository.setLastCsvImportInfo(batchId, summary)
          _snackbarMessages.tryEmit(summary)
        }
        .onFailure {
          _snackbarMessages.tryEmit(
            if (language == AppLanguage.ENGLISH) "CSV import failed. Please check the file."
            else "CSV ইমপোর্ট ব্যর্থ হয়েছে। ফাইলটি আবার দেখুন।"
          )
        }
    }
  }

  fun undoLastCsvImport() {
    viewModelScope.launch(safeExceptionHandler) {
      val batchId = preferencesRepository.lastCsvImportBatchId.first() ?: return@launch
      val removedCount =
        withContext(Dispatchers.IO) { repository.undoCsvImportBatchTransaction(batchId) }
      preferencesRepository.setLastCsvImportInfo(null, null)
      val countStr = BengaliFormatters.formatInt(removedCount, latestLanguage)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Removed $countStr imported entries"
        else "${countStr}টি ইমপোর্ট করা এন্ট্রি মুছে ফেলা হয়েছে"
      )
    }
  }

  private fun formatDriveModifiedLabel(modifiedIso: String?, language: AppLanguage): String {
    if (modifiedIso.isNullOrBlank()) {
      return if (language == AppLanguage.ENGLISH) "Google Drive" else "Google Drive"
    }
    return runCatching {
      val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
      parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
      val cleaned = modifiedIso.take(19)
      val parsed = parser.parse(cleaned) ?: return modifiedIso.take(10)
      val localDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
      val localTime = SimpleDateFormat("hh:mm a", Locale.US).format(parsed)
      val formattedDate = BengaliFormatters.formatBengaliDate(localDate, language)
      val formattedTime = BengaliFormatters.formatDigits(localTime, language)
      "$formattedDate, $formattedTime"
    }.getOrElse { BengaliFormatters.formatBengaliDate(modifiedIso.take(10), language) }
  }

  private fun matchesSearchQuery(
    expense: ExpenseEntity,
    rawQuery: String,
    categories: List<CategoryItem>,
  ): Boolean {
    if (rawQuery.isBlank()) return true
    val q = rawQuery.trim().lowercase()
    val asciiQ = BengaliFormatters.toAsciiDigits(q)
    val amountStr =
      if (expense.amount % 1.0 == 0.0) expense.amount.toLong().toString()
      else expense.amount.toString()
    val resolvedCat = CategoryCatalog.resolveForExpense(expense.categoryId, expense.category, categories)
    return expense.itemName.lowercase().contains(q) ||
      expense.place.lowercase().contains(q) ||
      expense.note.lowercase().contains(q) ||
      resolvedCat.bengaliName.lowercase().contains(q) ||
      resolvedCat.englishName.lowercase().contains(q) ||
      amountStr.contains(asciiQ) ||
      BengaliFormatters.formatTaka(expense.amount, includeSymbol = false, language = AppLanguage.BENGALI)
        .lowercase()
        .contains(q)
  }

  private fun safeRatio(part: Double, total: Double): Float {
    if (!part.isFinite() || !total.isFinite() || total <= 0.0) return 0f
    val raw = (part / total).toFloat()
    return if (raw.isFinite() && raw >= 0f) raw else 0f
  }

  private fun applyOptimisticExpenses(
    baseList: List<ExpenseEntity>,
    optimistic: OptimisticExpenseState,
    matcher: (ExpenseEntity) -> Boolean,
  ): List<ExpenseEntity> {
    if (
      optimistic.deletedIds.isEmpty() &&
        optimistic.upserts.isEmpty() &&
        optimistic.pendingAdds.isEmpty()
    ) {
      return baseList
    }
    val updated =
      baseList.mapNotNull { exp ->
        if (exp.id in optimistic.deletedIds) null
        else optimistic.upserts[exp.id]?.takeIf(matcher) ?: exp
      }
    val extraAdds =
      optimistic.pendingAdds.filter { pending ->
        matcher(pending) &&
          updated.none { existing ->
            existing.createdAt == pending.createdAt &&
              existing.amount == pending.amount &&
              existing.itemName == pending.itemName &&
              existing.dateIso == pending.dateIso
          }
      }
    return if (extraAdds.isEmpty()) updated else extraAdds + updated
  }

  private fun buildUiState(
    filter: FilterSlice,
    todayExpenses: List<ExpenseEntity>,
    monthlyExpenses: List<ExpenseEntity>,
    budget: MonthlyBudgetEntity?,
    shoppingItems: List<ShoppingItemEntity>,
    recentPlaces: List<String>,
    recentItemNames: List<String>,
    categoryEntities: List<CategoryEntity>,
    backupSlice: BackupSlice,
    securitySlice: SecuritySlice,
    todoSlice: TodoAndOptimisticSlice,
    draftSlice: DraftSlice,
    incomeAndRecurringSlice: IncomeAndRecurringSlice,
    periodSlice: PeriodAndSearchSlice,
    amarTakaSlice: AmarTakaAndShopsSlice,
  ): ExpenseTrackerUiState {
    val customCats = securitySlice.customCategories
    val expenseCategoryEntities = categoryEntities.filter { !it.isIncome }
    val incomeCategoryEntities = categoryEntities.filter { it.isIncome }
    val resolvedCategories =
      if (expenseCategoryEntities.isNotEmpty()) {
        expenseCategoryEntities.map(CategoryCatalog::fromEntity)
      } else {
        CategoryCatalog.resolveAll(customCats)
      }
    val resolvedIncomeCategories =
      if (incomeCategoryEntities.isNotEmpty()) {
        incomeCategoryEntities.map(CategoryCatalog::fromEntity)
      } else {
        CategoryCatalog.defaultIncomeEntities().map(CategoryCatalog::fromEntity)
      }
    latestResolvedCategories = resolvedCategories
    latestResolvedIncomeCategories = resolvedIncomeCategories

    val optimistic = todoSlice.optimisticExpenses
    val effectiveTodayExpenses =
      applyOptimisticExpenses(todayExpenses, optimistic) { it.dateIso == filter.todayIso }
    val effectiveAllExpenses =
      applyOptimisticExpenses(backupSlice.allExpenses, optimistic) { true }

    val periodsDesc = periodSlice.periods.sortedByDescending { it.startDate }
    latestPeriods = periodsDesc
    val hasRealPeriods = periodsDesc.isNotEmpty()
    val defaultFallbackBudgetAmount =
      budget?.limitAmount ?: securitySlice.userProfile.defaultMonthlyBudget ?: 0.0

    val activeOpenPeriod =
      if (hasRealPeriods) {
        periodsDesc.firstOrNull { it.isOpen } ?: periodsDesc.first()
      } else {
        PeriodAnalyticsEngine.fallbackOpenPeriod(filter.todayIso, defaultFallbackBudgetAmount)
      }

    val selectedPeriod =
      if (hasRealPeriods) {
        periodsDesc.firstOrNull { it.id == periodSlice.selectedPeriodId } ?: activeOpenPeriod
      } else {
        val currentYm = BengaliFormatters.yearMonthFromDate(filter.todayIso)
        if (filter.selectedYearMonth == currentYm) {
          activeOpenPeriod
        } else {
          PeriodEntity(
            id = 0L,
            startDate = BengaliFormatters.startOfMonthIso(filter.selectedYearMonth),
            endDate = BengaliFormatters.endOfMonthIso(filter.selectedYearMonth),
            budget = defaultFallbackBudgetAmount,
            carryOver = 0.0,
            closedAt = 0L,
          )
        }
      }
    latestSelectedPeriod = selectedPeriod

    val selectedIdxInDesc =
      if (hasRealPeriods) periodsDesc.indexOfFirst { it.id == selectedPeriod.id }.coerceAtLeast(0) else -1
    val previousPeriod =
      if (hasRealPeriods && selectedIdxInDesc >= 0) periodsDesc.getOrNull(selectedIdxInDesc + 1)
      else null
    val canSelectPrevPeriod =
      if (hasRealPeriods) selectedIdxInDesc < periodsDesc.lastIndex else true
    val canSelectNextPeriod =
      if (hasRealPeriods) selectedIdxInDesc > 0 else true

    val activePeriodLabel =
      PeriodAnalyticsEngine.formatPeriodRangeLabel(
        startIso = activeOpenPeriod.startDate,
        endIso = activeOpenPeriod.endDate,
        language = securitySlice.language,
      )
    val selectedPeriodLabel =
      if (hasRealPeriods) {
        PeriodAnalyticsEngine.formatPeriodRangeLabel(
          startIso = selectedPeriod.startDate,
          endIso = selectedPeriod.endDate,
          language = securitySlice.language,
        )
      } else {
        PeriodAnalyticsEngine.formatPeriodRangeLabel(
          startIso = selectedPeriod.startDate,
          endIso = selectedPeriod.endDate,
          language = securitySlice.language,
        )
      }

    val effectiveMonthlyExpenses =
      if (hasRealPeriods) {
        effectiveAllExpenses
          .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, selectedPeriod) }
          .sortedWith(compareByDescending<ExpenseEntity> { it.dateIso }.thenByDescending { it.createdAt })
      } else {
        applyOptimisticExpenses(monthlyExpenses, optimistic) { it.yearMonth == filter.selectedYearMonth }
      }

    val homePeriodExpenses =
      if (hasRealPeriods) {
        effectiveAllExpenses
          .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, activeOpenPeriod) }
          .sortedWith(compareByDescending<ExpenseEntity> { it.dateIso }.thenByDescending { it.createdAt })
      } else {
        applyOptimisticExpenses(monthlyExpenses, optimistic) {
          it.yearMonth == BengaliFormatters.yearMonthFromDate(filter.todayIso)
        }
      }

    val categoryCounts = mutableMapOf<Long, Int>()
    effectiveAllExpenses.forEach { exp ->
      val catId = CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, resolvedCategories).id
      categoryCounts[catId] = (categoryCounts[catId] ?: 0) + 1
    }
    val visibleCategories = resolvedCategories.filter { !it.isHidden }
    val entryCategories =
      visibleCategories.sortedWith(
        compareByDescending<CategoryItem> { categoryCounts[it.id] ?: 0 }.thenBy { it.sortOrder }
      )

    val incomeCategoryCounts = mutableMapOf<Long, Int>()
    incomeAndRecurringSlice.allIncomes.forEach { inc ->
      val catId = CategoryCatalog.resolveForIncome(inc.categoryId, inc.category, resolvedIncomeCategories).id
      incomeCategoryCounts[catId] = (incomeCategoryCounts[catId] ?: 0) + 1
    }
    val visibleIncomeCategories = resolvedIncomeCategories.filter { !it.isHidden }
    val entryIncomeCategories =
      visibleIncomeCategories.sortedWith(
        compareByDescending<CategoryItem> { incomeCategoryCounts[it.id] ?: 0 }.thenBy { it.sortOrder }
      )

    val todayTotal = effectiveTodayExpenses.sumOf { it.amount }
    val todayNeeded = effectiveTodayExpenses.filter { it.isNeeded }.sumOf { it.amount }
    val todayUnneeded = effectiveTodayExpenses.filter { !it.isNeeded }.sumOf { it.amount }

    val filteredToday =
      if (filter.searchQuery.isBlank()) {
        effectiveTodayExpenses
      } else {
        effectiveTodayExpenses.filter {
          matchesSearchQuery(it, filter.searchQuery, resolvedCategories)
        }
      }
    val filteredTodayTotal = filteredToday.sumOf { it.amount }

    val filteredMonthly =
      effectiveMonthlyExpenses.filter { exp ->
        val matchesCategory =
          filter.categoryFilterKey == null ||
            CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, resolvedCategories).key ==
              filter.categoryFilterKey
        val matchesSearch = matchesSearchQuery(exp, filter.searchQuery, resolvedCategories)
        matchesCategory && matchesSearch
      }
    val filteredMonthlyTotal = filteredMonthly.sumOf { it.amount }

    val filteredHomePeriodExpenses =
      homePeriodExpenses.filter { exp ->
        val matchesCategory =
          filter.categoryFilterKey == null ||
            CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, resolvedCategories).key ==
              filter.categoryFilterKey
        val matchesSearch = matchesSearchQuery(exp, filter.searchQuery, resolvedCategories)
        matchesCategory && matchesSearch
      }
    val filteredHomePeriodTotal = filteredHomePeriodExpenses.sumOf { it.amount }

    val monthlyTotal = effectiveMonthlyExpenses.sumOf { it.amount }
    val monthlyNeeded = effectiveMonthlyExpenses.filter { it.isNeeded }.sumOf { it.amount }
    val monthlyUnneeded = effectiveMonthlyExpenses.filter { !it.isNeeded }.sumOf { it.amount }

    val effectiveBudget =
      if (hasRealPeriods) {
        selectedPeriod.effectiveBudget
          .takeIf { it > 0.0 }
          ?.let { eff ->
            MonthlyBudgetEntity(
              yearMonth = BengaliFormatters.yearMonthFromDate(selectedPeriod.startDate),
              limitAmount = eff,
              updatedAt = selectedPeriod.closedAt ?: 0L,
            )
          }
      } else {
        budget
          ?: securitySlice.userProfile.defaultMonthlyBudget
            ?.takeIf { it > 0.0 }
            ?.let { defLimit ->
              MonthlyBudgetEntity(
                yearMonth = filter.selectedYearMonth,
                limitAmount = defLimit,
                updatedAt = 0L,
              )
            }
      }

    val budgetRatio =
      if (effectiveBudget != null && effectiveBudget.limitAmount > 0.0) {
        safeRatio(monthlyTotal, effectiveBudget.limitAmount)
      } else {
        0f
      }
    val isWarning80 =
      effectiveBudget != null && effectiveBudget.limitAmount > 0.0 && budgetRatio >= 0.80f
    val isExceeded =
      effectiveBudget != null && effectiveBudget.limitAmount > 0.0 && budgetRatio >= 1.0f

    val homePeriodTotal = homePeriodExpenses.sumOf { it.amount }
    val homePeriodBudget = activeOpenPeriod.effectiveBudget
    val homePeriodBudgetRatio =
      if (homePeriodBudget > 0.0) safeRatio(homePeriodTotal, homePeriodBudget) else 0f
    val homePeriodBudgetWarning80 = homePeriodBudget > 0.0 && homePeriodBudgetRatio >= 0.80f
    val homePeriodBudgetExceeded = homePeriodBudget > 0.0 && homePeriodBudgetRatio >= 1.0f
    val homePeriodIncomeTotal =
      if (hasRealPeriods) {
        incomeAndRecurringSlice.allIncomes
          .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, activeOpenPeriod) }
          .sumOf { it.amount }
      } else {
        val currentYm = BengaliFormatters.yearMonthFromDate(filter.todayIso)
        incomeAndRecurringSlice.allIncomes
          .filter { it.yearMonth == currentYm }
          .sumOf { it.amount }
      }
    val homePeriodSavings = homePeriodIncomeTotal - homePeriodTotal

    val homePaceResult =
      PeriodAnalyticsEngine.computeSalaryCyclePace(
        effectiveBudget = homePeriodBudget,
        spent = homePeriodTotal,
        period = activeOpenPeriod,
        expectedSalaryDay = periodSlice.expectedSalaryDay,
        todayIso = filter.todayIso,
        language = securitySlice.language,
        hideBalance = periodSlice.isBalanceHidden,
      )

    val categorySummaries =
      if (monthlyTotal > 0.0) {
        effectiveMonthlyExpenses
          .groupBy { CategoryCatalog.resolveForExpense(it.categoryId, it.category, resolvedCategories) }
          .map { (catItem, list) ->
            val sum = list.sumOf { it.amount }
            CategorySummary(
              categoryItem = catItem,
              total = sum,
              ratio = safeRatio(sum, monthlyTotal),
              count = list.size,
            )
          }
          .sortedByDescending { it.total }
      } else {
        emptyList()
      }

    val (pieStartIso, pieEndIso) =
      when (filter.pieChartRange) {
        PieChartDateRange.THIS_MONTH ->
          if (hasRealPeriods) {
            selectedPeriod.startDate to (selectedPeriod.endDate ?: filter.todayIso)
          } else {
            BengaliFormatters.startOfMonthIso(filter.selectedYearMonth) to
              BengaliFormatters.endOfMonthIso(filter.selectedYearMonth)
          }
        PieChartDateRange.THIS_WEEK ->
          BengaliFormatters.startOfWeekIso(filter.todayIso) to filter.todayIso
        PieChartDateRange.LAST_7_DAYS ->
          BengaliFormatters.shiftDaysIso(filter.todayIso, -6) to filter.todayIso
        PieChartDateRange.LAST_30_DAYS ->
          BengaliFormatters.shiftDaysIso(filter.todayIso, -29) to filter.todayIso
        PieChartDateRange.CUSTOM ->
          filter.customPieRange
            ?: (BengaliFormatters.shiftDaysIso(filter.todayIso, -6) to filter.todayIso)
      }

    val pieExpenses =
      effectiveAllExpenses.filter { exp ->
        exp.dateIso >= pieStartIso && exp.dateIso <= pieEndIso
      }
    val pieTotal = pieExpenses.sumOf { it.amount }
    val pieCategorySummaries =
      if (pieTotal > 0.0) {
        pieExpenses
          .groupBy { CategoryCatalog.resolveForExpense(it.categoryId, it.category, resolvedCategories) }
          .map { (catItem, list) ->
            val sum = list.sumOf { it.amount }
            CategorySummary(
              categoryItem = catItem,
              total = sum,
              ratio = safeRatio(sum, pieTotal),
              count = list.size,
            )
          }
          .sortedByDescending { it.total }
      } else {
        emptyList()
      }

    val (prevPieStartIso, prevPieEndIso) =
      if (filter.pieChartRange == PieChartDateRange.THIS_MONTH) {
        if (hasRealPeriods && previousPeriod != null) {
          previousPeriod.startDate to (previousPeriod.endDate ?: BengaliFormatters.shiftDaysIso(selectedPeriod.startDate, -1))
        } else {
          val prevYm = BengaliFormatters.shiftYearMonth(filter.selectedYearMonth, -1)
          BengaliFormatters.startOfMonthIso(prevYm) to BengaliFormatters.endOfMonthIso(prevYm)
        }
      } else {
        val spanDays = (BengaliFormatters.daysBetweenDates(pieStartIso, pieEndIso) + 1).coerceAtLeast(1)
        val prevEnd = BengaliFormatters.shiftDaysIso(pieStartIso, -1)
        val prevStart = BengaliFormatters.shiftDaysIso(prevEnd, -(spanDays - 1))
        prevStart to prevEnd
      }
    val prevPieTotal =
      effectiveAllExpenses
        .asSequence()
        .filter { exp -> exp.dateIso >= prevPieStartIso && exp.dateIso <= prevPieEndIso }
        .sumOf { it.amount }
        .takeIf { it > 0.0 }

    val topPurchasedItems =
      if (monthlyTotal > 0.0) {
        effectiveMonthlyExpenses
          .filter { it.itemName.isNotBlank() }
          .groupBy { it.itemName.trim().lowercase() }
          .map { (_, list) ->
            val displayName = list.first().itemName.trim()
            val sum = list.sumOf { it.amount }
            ItemPurchaseSummary(
              itemName = displayName,
              total = sum,
              ratio = safeRatio(sum, monthlyTotal),
              count = list.size,
            )
          }
          .sortedByDescending { it.total }
          .take(10)
      } else {
        emptyList()
      }

    val unspecifiedPlaceLabel =
      if (securitySlice.language == AppLanguage.ENGLISH) "Unspecified Place"
      else "অনির্ধারিত জায়গা"

    val topPlaces =
      if (monthlyTotal > 0.0) {
        effectiveMonthlyExpenses
          .groupBy { it.place.trim().ifEmpty { unspecifiedPlaceLabel } }
          .map { (place, list) ->
            val sum = list.sumOf { it.amount }
            PlaceSummary(
              placeName = place,
              total = sum,
              ratio = safeRatio(sum, monthlyTotal),
              count = list.size,
            )
          }
          .sortedByDescending { it.total }
          .take(10)
      } else {
        emptyList()
      }

    val dailyPoints =
      if (hasRealPeriods) {
        val rangeStart = selectedPeriod.startDate
        val rangeEnd =
          selectedPeriod.endDate ?: if (filter.todayIso >= rangeStart) filter.todayIso else rangeStart
        val totalSpan =
          (BengaliFormatters.daysBetweenDates(rangeStart, rangeEnd) + 1).coerceIn(1, 45)
        val totalsByIso =
          effectiveMonthlyExpenses
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        (0 until totalSpan).map { offset ->
          val iso = BengaliFormatters.shiftDaysIso(rangeStart, offset)
          val dayNum = iso.takeLast(2).toIntOrNull() ?: (offset + 1)
          DailySpendingPoint(
            dayOfMonth = dayNum,
            dateIso = iso,
            total = totalsByIso[iso] ?: 0.0,
          )
        }
      } else {
        val numDays = BengaliFormatters.daysInMonth(filter.selectedYearMonth)
        val totalsByDay =
          effectiveMonthlyExpenses
            .groupBy { it.dateIso.takeLast(2).toIntOrNull() ?: 1 }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        (1..numDays).map { day ->
          val dayStr = day.toString().padStart(2, '0')
          DailySpendingPoint(
            dayOfMonth = day,
            dateIso = "${filter.selectedYearMonth}-$dayStr",
            total = totalsByDay[day] ?: 0.0,
          )
        }
      }

    val pendingShopping = shoppingItems.filter { !it.isBought }
    val boughtShopping = shoppingItems.filter { it.isBought }
    val pendingEstimate = pendingShopping.sumOf { it.estimatedPrice }

    val daysSinceBackup =
      backupSlice.lastBackupDateIso?.let { lastIso ->
        BengaliFormatters.daysBetweenDates(lastIso, filter.todayIso).coerceAtLeast(0)
      }

    val recentExpenseSuggestions =
      effectiveAllExpenses
        .asSequence()
        .filter { it.itemName.isNotBlank() }
        .distinctBy {
          CategoryCatalog.resolveForExpense(it.categoryId, it.category, resolvedCategories).key to
            it.itemName.trim().lowercase()
        }
        .map { exp ->
          ExpenseSuggestion(
            name = exp.itemName.trim(),
            categoryKey =
              CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, resolvedCategories).key,
            place = exp.place.trim(),
            isNeeded = exp.isNeeded,
          )
        }
        .toList()

    val (dhakaDateIso, dhakaTimeHm) = ReminderNotificationHelper.currentDhakaDateAndTime()
    val dueSnapshot =
      ReminderNotificationHelper.classifyReminders(
        items = todoSlice.items,
        currentDateIso = dhakaDateIso,
        currentTimeHm = dhakaTimeHm,
      )

    val monthlyIncomes =
      if (hasRealPeriods) {
        incomeAndRecurringSlice.allIncomes.filter {
          PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, selectedPeriod)
        }
      } else {
        incomeAndRecurringSlice.allIncomes.filter { it.yearMonth == filter.selectedYearMonth }
      }
    val monthlyIncomeTotal = monthlyIncomes.sumOf { it.amount }
    val monthlySavings = monthlyIncomeTotal - monthlyTotal
    val monthlySavingsPercent =
      if (monthlyIncomeTotal > 0.0) {
        ((monthlySavings / monthlyIncomeTotal) * 100.0).toFloat()
      } else {
        0f
      }

    val sixMonthPoints =
      if (hasRealPeriods && periodsDesc.size >= 2) {
        periodsDesc.take(6).reversed().map { p ->
          val incSum =
            incomeAndRecurringSlice.allIncomes
              .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, p) }
              .sumOf { it.amount }
          val expSum =
            effectiveAllExpenses
              .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, p) }
              .sumOf { it.amount }
          MonthlyIncomeExpensePoint(
            yearMonth = BengaliFormatters.yearMonthFromDate(p.startDate),
            monthLabel = PeriodAnalyticsEngine.formatShortPeriodAxisLabel(p, securitySlice.language),
            income = incSum,
            expense = expSum,
          )
        }
      } else {
        (5 downTo 0).map { backOffset ->
          val ym = BengaliFormatters.shiftYearMonth(filter.selectedYearMonth, -backOffset)
          val incSum =
            incomeAndRecurringSlice.allIncomes.filter { it.yearMonth == ym }.sumOf { it.amount }
          val expSum =
            effectiveAllExpenses.filter { it.yearMonth == ym }.sumOf { it.amount }
          MonthlyIncomeExpensePoint(
            yearMonth = ym,
            monthLabel = BengaliFormatters.formatMonthShort(ym, securitySlice.language),
            income = incSum,
            expense = expSum,
          )
        }
      }

    val spentByCatId = mutableMapOf<Long, Double>()
    effectiveMonthlyExpenses.forEach { exp ->
      val catId = CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, resolvedCategories).id
      spentByCatId[catId] = (spentByCatId[catId] ?: 0.0) + exp.amount
    }
    val categoryBudgetProgressList =
      resolvedCategories
        .filter { cat -> (cat.monthlyBudget ?: 0.0) > 0.0 || (spentByCatId[cat.id] ?: 0.0) > 0.0 }
        .map { cat ->
          val spent = spentByCatId[cat.id] ?: 0.0
          val b = cat.monthlyBudget ?: 0.0
          CategoryBudgetProgressItem(
            categoryItem = cat,
            spent = spent,
            budget = b,
            ratio = if (b > 0.0) safeRatio(spent, b) else 0f,
          )
        }
        .sortedWith(
          compareByDescending<CategoryBudgetProgressItem> { it.budget > 0.0 }
            .thenByDescending { it.spent }
        )

    val periodMetricsList =
      periodsDesc.map { p ->
        PeriodAnalyticsEngine.computePeriodMetrics(
          period = p,
          allExpenses = effectiveAllExpenses,
          allIncomes = incomeAndRecurringSlice.allIncomes,
          language = securitySlice.language,
        )
      }

    val periodComparison =
      PeriodAnalyticsEngine.computePeriodComparison(
        currentPeriod = selectedPeriod,
        previousPeriod = previousPeriod,
        allExpenses = effectiveAllExpenses,
        allIncomes = incomeAndRecurringSlice.allIncomes,
        categories = expenseCategoryEntities,
        language = securitySlice.language,
      )

    val periodInsights =
      PeriodAnalyticsEngine.generatePeriodInsights(
        currentPeriod = selectedPeriod,
        previousPeriod = previousPeriod,
        comparison = periodComparison,
        allExpenses = effectiveAllExpenses,
        expectedSalaryDay = periodSlice.expectedSalaryDay,
        todayIso = filter.todayIso,
        language = securitySlice.language,
        hideBalance = periodSlice.isBalanceHidden,
      )

    val yearlyPeriodsSource =
      if (hasRealPeriods) periodsDesc else listOf(activeOpenPeriod)
    val yearlyReportSummary =
      PeriodAnalyticsEngine.computeYearlySummary(
        periods = yearlyPeriodsSource,
        allExpenses = effectiveAllExpenses,
        allIncomes = incomeAndRecurringSlice.allIncomes,
        categories = expenseCategoryEntities,
        language = securitySlice.language,
      )

    val searchResults =
      PeriodAnalyticsEngine.executeLocalSearch(
        criteria = periodSlice.searchCriteria,
        expenses = effectiveAllExpenses,
        incomes = incomeAndRecurringSlice.allIncomes,
        currentPeriod = activeOpenPeriod,
        previousPeriod = if (hasRealPeriods) periodsDesc.getOrNull(1) else null,
        expenseCategories = expenseCategoryEntities,
        incomeCategories = incomeCategoryEntities,
        language = securitySlice.language,
      )

    val needsFirstSetup =
      !periodSlice.hasCompletedSetup && !hasRealPeriods

    val effectiveWallets =
      amarTakaSlice.wallets.ifEmpty { listOf(WalletEntity.defaultCashWallet()) }
    val walletOverview =
      MoneyManagerEngine.computeWalletOverview(
        wallets = effectiveWallets,
        expenses = effectiveAllExpenses,
        incomes = incomeAndRecurringSlice.allIncomes,
        transfers = amarTakaSlice.transfers,
        savingsTransactions = amarTakaSlice.savingsTransactions,
        debts = amarTakaSlice.debts,
        debtPayments = amarTakaSlice.debtPayments,
        currentPeriod = activeOpenPeriod,
        shopPayments = amarTakaSlice.shopPayments,
      )
    val savingsGoalSummaries =
      MoneyManagerEngine.computeSavingsGoalSummaries(
        goals = amarTakaSlice.savingsGoals,
        transactions = amarTakaSlice.savingsTransactions,
        todayIso = filter.todayIso,
        language = securitySlice.language,
        hideBalance = periodSlice.isBalanceHidden,
      )
    val periodSavingsDeposited =
      amarTakaSlice.savingsTransactions
        .filter { tx ->
          tx.txType == SavingsTxType.DEPOSIT &&
            if (hasRealPeriods) PeriodAnalyticsEngine.isDateInPeriod(tx.dateIso, selectedPeriod)
            else BengaliFormatters.yearMonthFromDate(tx.dateIso) == filter.selectedYearMonth
        }
        .sumOf { it.amount }
    val debtOverview =
      MoneyManagerEngine.computeDebtOverview(
        debts = amarTakaSlice.debts,
        payments = amarTakaSlice.debtPayments,
        filter = amarTakaSlice.debtFilter,
        searchQuery = amarTakaSlice.debtSearchQuery,
      )
    val shopOverview =
      MoneyManagerEngine.computeShopOverview(
        shops = amarTakaSlice.shops,
        creditPurchases = amarTakaSlice.creditPurchases,
        creditItems = amarTakaSlice.creditPurchaseItems,
        shopPayments = amarTakaSlice.shopPayments,
        expenses = effectiveAllExpenses,
        wallets = effectiveWallets,
        currentPeriod = selectedPeriod,
        todayIso = filter.todayIso,
        searchQuery = amarTakaSlice.shopSearchQuery,
        language = securitySlice.language,
      )
    val homePeriodCreditSpent = homePeriodExpenses.filter { it.isCreditPurchase }.sumOf { it.amount }
    val homePeriodCashSpent = (homePeriodTotal - homePeriodCreditSpent).coerceAtLeast(0.0)
    val selectedPeriodCreditSpent =
      effectiveMonthlyExpenses.filter { it.isCreditPurchase }.sumOf { it.amount }
    val selectedPeriodCashSpent = (monthlyTotal - selectedPeriodCreditSpent).coerceAtLeast(0.0)

    return ExpenseTrackerUiState(
      todayIso = filter.todayIso,
      selectedYearMonth = filter.selectedYearMonth,
      homeShowAllMonth = filter.homeShowAllMonth,
      categories = resolvedCategories,
      visibleCategories = visibleCategories,
      entryCategories = entryCategories,
      categoryExpenseCounts = categoryCounts,
      customCategoryConfigs = customCats,
      selectedCategoryFilterKey = filter.categoryFilterKey,
      searchQuery = filter.searchQuery,
      todayExpenses = effectiveTodayExpenses,
      filteredTodayExpenses = filteredToday,
      filteredTodayTotal = filteredTodayTotal,
      todayTotal = todayTotal,
      todayNeededTotal = todayNeeded,
      todayUnneededTotal = todayUnneeded,
      monthlyExpenses = effectiveMonthlyExpenses,
      filteredMonthlyExpenses = filteredMonthly,
      filteredMonthlyTotal = filteredMonthlyTotal,
      monthlyTotal = monthlyTotal,
      monthlyNeededTotal = monthlyNeeded,
      monthlyUnneededTotal = monthlyUnneeded,
      monthlyBudget = effectiveBudget,
      budgetProgressRatio = budgetRatio,
      isBudgetWarning80 = isWarning80,
      isBudgetExceeded = isExceeded,
      categorySummaries = categorySummaries,
      topPurchasedItems = topPurchasedItems,
      topPlaces = topPlaces,
      dailySpendingPoints = dailyPoints,
      shoppingPending = pendingShopping,
      shoppingBought = boughtShopping,
      shoppingPendingEstimatedTotal = pendingEstimate,
      recentPlaces = recentPlaces,
      recentItemNames = recentItemNames,
      recentExpenseSuggestions = recentExpenseSuggestions,
      isDarkModePreference = filter.isDarkModePreference,
      language = securitySlice.language,
      isSecurityInitialized = true,
      isPinLockEnabled = securitySlice.isPinLockEnabled,
      isBiometricEnabled = securitySlice.isBiometricEnabled,
      isAppUnlocked = securitySlice.isAppUnlocked,
      lastBackupDateIso = backupSlice.lastBackupDateIso,
      lastBackupTimestampMs = backupSlice.lastBackupTimestampMs,
      daysSinceLastBackup = daysSinceBackup,
      googleAccountEmail = backupSlice.googleAccountEmail,
      autoBackupFrequency = backupSlice.autoBackupFrequency,
      backupIncludePhotos = backupSlice.backupIncludePhotos,
      lastAutoBackupError = backupSlice.lastAutoBackupError,
      receiptPhotosTotalBytes = backupSlice.receiptPhotosTotalBytes,
      isDriveBusy = backupSlice.isDriveBusy,
      totalStoredExpensesCount = effectiveAllExpenses.size,
      totalStoredBudgetsCount = backupSlice.totalBudgetsCount,
      pendingRestorePayload = backupSlice.pendingRestore,
      pendingDriveRestorePrompt = backupSlice.pendingDriveRestorePrompt,
      lastCsvImportBatchId = backupSlice.lastCsvImportBatchId,
      lastCsvImportSummary = backupSlice.lastCsvImportSummary,
      isCsvImporting = backupSlice.isCsvImporting,
      profileName = securitySlice.userProfile.name,
      isProfileLoaded = true,
      localAvatarPath = securitySlice.userProfile.localAvatarPath,
      avatarUpdatedAt = securitySlice.userProfile.avatarUpdatedAt,
      googlePhotoUrl = securitySlice.userProfile.googlePhotoUrl,
      defaultMonthlyBudget = securitySlice.userProfile.defaultMonthlyBudget,
      pieChartRange = filter.pieChartRange,
      pieRangeStartIso = pieStartIso,
      pieRangeEndIso = pieEndIso,
      pieCategorySummaries = pieCategorySummaries,
      pieChartTotal = pieTotal,
      pieChartEntriesCount = pieExpenses.size,
      pieChartPreviousTotal = prevPieTotal,
      todoItems = todoSlice.items,
      overdueReminders = dueSnapshot.overdueItems,
      todayUpcomingReminders = dueSnapshot.todayUpcomingItems,
      hasAskedNotificationPermission = securitySlice.hasAskedNotificationPermission,
      newExpenseDraft = draftSlice.newExpenseDraft,
      editExpenseDrafts = draftSlice.editExpenseDrafts,
      incomeCategories = resolvedIncomeCategories,
      visibleIncomeCategories = visibleIncomeCategories,
      entryIncomeCategories = entryIncomeCategories,
      categoryIncomeCounts = incomeCategoryCounts,
      monthlyIncomes = monthlyIncomes,
      monthlyIncomeTotal = monthlyIncomeTotal,
      monthlySavings = monthlySavings,
      monthlySavingsPercent = monthlySavingsPercent,
      sixMonthIncomeExpensePoints = sixMonthPoints,
      categoryBudgetProgressList = categoryBudgetProgressList,
      recurringRules = incomeAndRecurringSlice.recurringRules,
      categoryBudgetAlertsEnabled = incomeAndRecurringSlice.categoryBudgetAlertsEnabled,
      totalStoredIncomesCount = incomeAndRecurringSlice.allIncomes.size,
      totalStoredRecurringRulesCount = incomeAndRecurringSlice.recurringRules.size,
      newIncomeDraft = incomeAndRecurringSlice.newIncomeDraft,
      editIncomeDrafts = incomeAndRecurringSlice.editIncomeDrafts,
      allPeriods = periodsDesc,
      activeOpenPeriod = activeOpenPeriod,
      selectedPeriod = selectedPeriod,
      previousPeriod = previousPeriod,
      canSelectPrevPeriod = canSelectPrevPeriod,
      canSelectNextPeriod = canSelectNextPeriod,
      activePeriodLabel = activePeriodLabel,
      selectedPeriodLabel = selectedPeriodLabel,
      hasCompletedPeriodSetup = periodSlice.hasCompletedSetup,
      needsFirstPeriodSetup = needsFirstSetup,
      expectedSalaryDay = periodSlice.expectedSalaryDay,
      homePeriodExpenses = homePeriodExpenses,
      filteredHomePeriodExpenses = filteredHomePeriodExpenses,
      filteredHomePeriodTotal = filteredHomePeriodTotal,
      homePeriodTotal = homePeriodTotal,
      homePeriodIncomeTotal = homePeriodIncomeTotal,
      homePeriodSavings = homePeriodSavings,
      homePeriodBudget = homePeriodBudget,
      homePeriodBudgetRatio = homePeriodBudgetRatio,
      homePeriodBudgetWarning80 = homePeriodBudgetWarning80,
      homePeriodBudgetExceeded = homePeriodBudgetExceeded,
      homePaceResult = homePaceResult,
      isBalanceHidden = periodSlice.isBalanceHidden,
      startWithBalanceHidden = periodSlice.startWithBalanceHidden,
      periodMetricsList = periodMetricsList,
      periodComparison = periodComparison,
      periodInsights = periodInsights,
      yearlyReportSummary = yearlyReportSummary,
      searchCriteria = periodSlice.searchCriteria,
      searchResults = searchResults,
      pendingUndoMergeConfirmation = periodSlice.pendingUndoMergeConfirmation,
      walletOverview = walletOverview,
      walletTransfers = amarTakaSlice.transfers,
      lastUsedWalletId = amarTakaSlice.lastUsedWalletId,
      savingsGoalSummaries = savingsGoalSummaries,
      periodSavingsDeposited = periodSavingsDeposited,
      debtOverview = debtOverview,
      debtFilter = amarTakaSlice.debtFilter,
      debtSearchQuery = amarTakaSlice.debtSearchQuery,
      shopOverview = shopOverview,
      shopSearchQuery = amarTakaSlice.shopSearchQuery,
      homePeriodCreditSpent = homePeriodCreditSpent,
      homePeriodCashSpent = homePeriodCashSpent,
      selectedPeriodCreditSpent = selectedPeriodCreditSpent,
      selectedPeriodCashSpent = selectedPeriodCashSpent,
    )
  }

  // ==================== Monthly PDF Report ====================

  fun generateMonthlyPdfReport(
    context: Context,
    yearMonth: String,
    includeExpenseList: Boolean,
    periodIdOverride: Long? = null,
    includeReceiptPhotos: Boolean = false,
    includeAmarTakaSummary: Boolean = false,
  ) {
    if (_pdfReportState.value is PdfReportUiState.Generating) return
    _pdfReportState.value = PdfReportUiState.Generating
    val appCtx = context.applicationContext
    viewModelScope.launch(safeExceptionHandler) {
      val lang = latestLanguage
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            repository.ensureCategoriesSeeded()
            repository.ensureDefaultWalletSeeded()
            val dbCategories = repository.getAllCategoriesSnapshot()
            val allCats =
              if (dbCategories.isEmpty()) latestResolvedCategories + latestResolvedIncomeCategories
              else dbCategories.map(CategoryCatalog::fromEntity)
            val categories = allCats.filter { !it.isIncome }
            val incomeCategories = allCats.filter { it.isIncome }
            val allExpenses = repository.getAllExpensesSnapshot()
            val allIncomes = repository.getAllIncomesSnapshot()
            val allPeriods = repository.getAllPeriodsSnapshot()
            val targetPeriod =
              if (allPeriods.isNotEmpty()) {
                allPeriods.firstOrNull { it.id == (periodIdOverride ?: latestSelectedPeriod.id) }
                  ?: allPeriods.firstOrNull { it.isOpen }
                  ?: allPeriods.first()
              } else null

            val monthExpenses =
              if (targetPeriod != null) {
                allExpenses
                  .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, targetPeriod) }
                  .sortedWith(compareBy<ExpenseEntity> { it.dateIso }.thenBy { it.createdAt })
              } else {
                allExpenses
                  .filter { it.yearMonth == yearMonth }
                  .sortedWith(compareBy<ExpenseEntity> { it.dateIso }.thenBy { it.createdAt })
              }
            val monthIncomes =
              if (targetPeriod != null) {
                allIncomes
                  .filter { PeriodAnalyticsEngine.isDateInPeriod(it.dateIso, targetPeriod) }
                  .sortedWith(compareBy<IncomeEntity> { it.dateIso }.thenBy { it.createdAt })
              } else {
                allIncomes
                  .filter { it.yearMonth == yearMonth }
                  .sortedWith(compareBy<IncomeEntity> { it.dateIso }.thenBy { it.createdAt })
              }
            val monthlyIncomeTotal = monthIncomes.sumOf { it.amount }

            val monthlyTotal = monthExpenses.sumOf { it.amount }
            val monthlyNeeded = monthExpenses.filter { it.isNeeded }.sumOf { it.amount }
            val monthlyUnneeded = monthExpenses.filter { !it.isNeeded }.sumOf { it.amount }
            val creditSpentTotal = monthExpenses.filter { it.isCreditPurchase }.sumOf { it.amount }
            val cashSpentTotal = (monthlyTotal - creditSpentTotal).coerceAtLeast(0.0)

            val profile = preferencesRepository.userProfile.first()
            val budgets = repository.getAllBudgetsSnapshot()
            val monthBudget =
              if (targetPeriod != null) {
                targetPeriod.effectiveBudget
                  .takeIf { it > 0.0 }
                  ?.let { eff ->
                    MonthlyBudgetEntity(
                      yearMonth = BengaliFormatters.yearMonthFromDate(targetPeriod.startDate),
                      limitAmount = eff,
                      updatedAt = targetPeriod.closedAt ?: 0L,
                    )
                  }
              } else {
                budgets.firstOrNull { it.yearMonth == yearMonth }
                  ?: profile.defaultMonthlyBudget
                    ?.takeIf { it > 0.0 }
                    ?.let { defLimit ->
                      MonthlyBudgetEntity(
                        yearMonth = yearMonth,
                        limitAmount = defLimit,
                        updatedAt = 0L,
                      )
                    }
              }

            val todayIso = BengaliFormatters.currentDateIso()
            val dailyPoints =
              if (targetPeriod != null) {
                val endIso =
                  targetPeriod.endDate ?: if (todayIso >= targetPeriod.startDate) todayIso else targetPeriod.startDate
                val span = (BengaliFormatters.daysBetweenDates(targetPeriod.startDate, endIso) + 1).coerceIn(1, 45)
                val byDate = monthExpenses.groupBy { it.dateIso }.mapValues { (_, l) -> l.sumOf { it.amount } }
                (0 until span).map { off ->
                  val iso = BengaliFormatters.shiftDaysIso(targetPeriod.startDate, off)
                  DailySpendingPoint(
                    dayOfMonth = iso.takeLast(2).toIntOrNull() ?: (off + 1),
                    dateIso = iso,
                    total = byDate[iso] ?: 0.0,
                  )
                }
              } else {
                val numDays = BengaliFormatters.daysInMonth(yearMonth).coerceAtLeast(1)
                val totalsByDay =
                  monthExpenses
                    .groupBy { it.dateIso.takeLast(2).toIntOrNull() ?: 1 }
                    .mapValues { (_, list) -> list.sumOf { it.amount } }
                (1..numDays).map { day ->
                  val dayStr = day.toString().padStart(2, '0')
                  DailySpendingPoint(
                    dayOfMonth = day,
                    dateIso = "$yearMonth-$dayStr",
                    total = totalsByDay[day] ?: 0.0,
                  )
                }
              }
            val dailyAvg = monthlyTotal / dailyPoints.size.coerceAtLeast(1).toDouble()

            val catSummaries =
              if (monthlyTotal > 0.0) {
                monthExpenses
                  .groupBy {
                    CategoryCatalog.resolveForExpense(it.categoryId, it.category, categories)
                  }
                  .map { (catItem, list) ->
                    val sum = list.sumOf { it.amount }
                    CategorySummary(
                      categoryItem = catItem,
                      total = sum,
                      ratio = safeRatio(sum, monthlyTotal),
                      count = list.size,
                    )
                  }
                  .sortedByDescending { it.total }
              } else {
                emptyList()
              }

            val topItems =
              if (monthlyTotal > 0.0) {
                monthExpenses
                  .filter { it.itemName.isNotBlank() }
                  .groupBy { it.itemName.trim().lowercase() }
                  .map { (_, list) ->
                    val sum = list.sumOf { it.amount }
                    ItemPurchaseSummary(
                      itemName = list.first().itemName.trim(),
                      total = sum,
                      ratio = safeRatio(sum, monthlyTotal),
                      count = list.size,
                    )
                  }
                  .sortedByDescending { it.total }
                  .take(10)
              } else {
                emptyList()
              }

            val unspecifiedPlaceLabel =
              if (lang == AppLanguage.ENGLISH) "Unspecified Place" else "অনির্ধারিত জায়গা"
            val topPlaces =
              if (monthlyTotal > 0.0) {
                monthExpenses
                  .groupBy { it.place.trim().ifEmpty { unspecifiedPlaceLabel } }
                  .map { (place, list) ->
                    val sum = list.sumOf { it.amount }
                    PlaceSummary(
                      placeName = place,
                      total = sum,
                      ratio = safeRatio(sum, monthlyTotal),
                      count = list.size,
                    )
                  }
                  .sortedByDescending { it.total }
                  .take(10)
              } else {
                emptyList()
              }

            val periodLabel =
              targetPeriod?.let {
                PeriodAnalyticsEngine.formatPeriodRangeLabel(it.startDate, it.endDate, lang)
              } ?: ""

            val allWallets = repository.getAllWalletsSnapshot()
            val allTransfers = repository.getAllWalletTransfersSnapshot()
            val allGoals = repository.getAllSavingsGoalsSnapshot()
            val allGoalTxs = repository.getAllSavingsGoalTransactionsSnapshot()
            val allDebts = repository.getAllDebtsSnapshot()
            val allDebtPayments = repository.getAllDebtPaymentsSnapshot()
            val allShops = repository.getAllShopsSnapshot()
            val allCreditPurchases = repository.getAllCreditPurchasesSnapshot()
            val allCreditItems = repository.getAllCreditPurchaseItemsSnapshot()
            val allShopPayments = repository.getAllShopPaymentsSnapshot()

            val periodGoalDeposited =
              allGoalTxs
                .filter { tx ->
                  tx.txType == SavingsTxType.DEPOSIT &&
                    if (targetPeriod != null) PeriodAnalyticsEngine.isDateInPeriod(tx.dateIso, targetPeriod)
                    else BengaliFormatters.yearMonthFromDate(tx.dateIso) == yearMonth
                }
                .sumOf { it.amount }

            val walletOverview =
              if (includeAmarTakaSummary) {
                MoneyManagerEngine.computeWalletOverview(
                  wallets = allWallets,
                  expenses = allExpenses,
                  incomes = allIncomes,
                  transfers = allTransfers,
                  savingsTransactions = allGoalTxs,
                  debts = allDebts,
                  debtPayments = allDebtPayments,
                  currentPeriod = targetPeriod,
                  shopPayments = allShopPayments,
                )
              } else {
                WalletOverviewSummary()
              }
            val goalSummaries =
              if (includeAmarTakaSummary) {
                MoneyManagerEngine.computeSavingsGoalSummaries(
                  goals = allGoals,
                  transactions = allGoalTxs,
                  todayIso = todayIso,
                  language = lang,
                )
              } else {
                emptyList()
              }
            val debtOverview =
              if (includeAmarTakaSummary) {
                MoneyManagerEngine.computeDebtOverview(debts = allDebts, payments = allDebtPayments)
              } else {
                null
              }
            val shopOverview =
              if (includeAmarTakaSummary) {
                MoneyManagerEngine.computeShopOverview(
                  shops = allShops,
                  creditPurchases = allCreditPurchases,
                  creditItems = allCreditItems,
                  shopPayments = allShopPayments,
                  expenses = allExpenses,
                  wallets = allWallets,
                  currentPeriod = targetPeriod,
                  todayIso = todayIso,
                  language = lang,
                )
              } else {
                ShopOverviewSummary()
              }

            MonthlyPdfGenerator.generate(
              context = appCtx,
              input =
                MonthlyPdfReportInput(
                  yearMonth = targetPeriod?.let { BengaliFormatters.yearMonthFromDate(it.startDate) }
                    ?: yearMonth,
                  profileName = profile.name,
                  generatedDateIso = todayIso,
                  language = lang,
                  monthlyTotal = monthlyTotal,
                  monthlyNeededTotal = monthlyNeeded,
                  monthlyUnneededTotal = monthlyUnneeded,
                  monthlyBudget = monthBudget,
                  dailyAvg = dailyAvg,
                  totalEntries = monthExpenses.size,
                  categories = categories,
                  categorySummaries = catSummaries,
                  dailyPoints = dailyPoints,
                  topItems = topItems,
                  topPlaces = topPlaces,
                  expenses = monthExpenses,
                  includeFullExpenseList = includeExpenseList,
                  monthlyIncomeTotal = monthlyIncomeTotal,
                  monthlySavings = monthlyIncomeTotal - monthlyTotal,
                  incomes = monthIncomes,
                  incomeCategories = incomeCategories,
                  periodLabel = periodLabel,
                  carryOverAmount = targetPeriod?.carryOver ?: 0.0,
                  fileKeyOverride =
                    targetPeriod?.let { "Period_${it.startDate}_${it.endDate ?: "open"}" },
                  includeReceiptPhotos = includeReceiptPhotos,
                  periodSavingsGoalDeposited = periodGoalDeposited,
                  includeAmarTakaSummary = includeAmarTakaSummary,
                  walletBalances = walletOverview.activeSummaries,
                  totalWalletBalance = walletOverview.totalBalance,
                  savingsGoalSummaries = goalSummaries,
                  debtOverview = debtOverview,
                  creditSpentTotal = creditSpentTotal,
                  cashSpentTotal = cashSpentTotal,
                  shopSummaries = shopOverview.activeSummaries,
                  totalShopOwed = shopOverview.totalOwed,
                ),
            )
          }
        }
      result
        .onSuccess { pdfResult -> _pdfReportState.value = PdfReportUiState.Ready(pdfResult) }
        .onFailure { err ->
          val fallbackErr =
            if (lang == AppLanguage.ENGLISH) "Could not generate PDF."
            else "PDF তৈরি করা যায়নি।"
          _pdfReportState.value = PdfReportUiState.Error(err.message ?: fallbackErr)
        }
    }
  }

  fun resetPdfReportState() {
    _pdfReportState.value = PdfReportUiState.Idle
  }

  fun generateYearlyPdfReport(context: Context) {
    if (_yearlyPdfReportState.value is PdfReportUiState.Generating) return
    _yearlyPdfReportState.value = PdfReportUiState.Generating
    val appCtx = context.applicationContext
    viewModelScope.launch(safeExceptionHandler) {
      val lang = latestLanguage
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val todayIso = BengaliFormatters.currentDateIso()
            val profile = preferencesRepository.userProfile.first()
            val periods = repository.getAllPeriodsSnapshot()
            val expenses = repository.getAllExpensesSnapshot()
            val incomes = repository.getAllIncomesSnapshot()
            val cats = repository.getAllCategoriesSnapshot().filter { !it.isIncome }
            val periodSource =
              if (periods.isNotEmpty()) periods
              else listOf(PeriodAnalyticsEngine.fallbackOpenPeriod(todayIso, profile.defaultMonthlyBudget ?: 0.0))
            val summary =
              PeriodAnalyticsEngine.computeYearlySummary(
                periods = periodSource,
                allExpenses = expenses,
                allIncomes = incomes,
                categories = cats,
                language = lang,
              )
            MonthlyPdfGenerator.generateYearlyPdf(
              context = appCtx,
              input =
                YearlyPdfReportInput(
                  generatedDateIso = todayIso,
                  profileName = profile.name,
                  language = lang,
                  summary = summary,
                ),
            )
          }
        }
      result
        .onSuccess { pdfResult -> _yearlyPdfReportState.value = PdfReportUiState.Ready(pdfResult) }
        .onFailure { err ->
          val fallbackErr =
            if (lang == AppLanguage.ENGLISH) "Could not generate Yearly PDF."
            else "বার্ষিক PDF তৈরি করা যায়নি।"
          _yearlyPdfReportState.value = PdfReportUiState.Error(err.message ?: fallbackErr)
        }
    }
  }

  fun resetYearlyPdfReportState() {
    _yearlyPdfReportState.value = PdfReportUiState.Idle
  }

  fun notifySnackbarMessage(message: String) {
    _snackbarMessages.tryEmit(message)
  }

  // ==================== Amar Taka: Wallets, Savings Goals, Debts & Shop Credit ====================

  fun saveWallet(
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    type: WalletType,
    openingBalance: Double,
    lowBalanceAlertEnabled: Boolean,
    lowBalanceThreshold: Double?,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val existing = editingId?.let { id -> repository.getAllWalletsSnapshot().firstOrNull { it.id == id } }
        repository.saveWallet(
          WalletEntity(
            id = existing?.id ?: 0L,
            name = name.trim(),
            iconKey = iconKey.ifBlank { type.defaultIconKey },
            colorHex = colorHex,
            type = type.key,
            openingBalance = openingBalance,
            sortOrder = existing?.sortOrder ?: 0,
            isArchived = existing?.isArchived ?: false,
            isDefault = existing?.isDefault ?: false,
            lowBalanceAlertEnabled = lowBalanceAlertEnabled,
            lowBalanceThreshold = if (lowBalanceAlertEnabled) lowBalanceThreshold?.takeIf { it > 0.0 } else null,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
          )
        )
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Wallet added" else "Wallet updated"
        } else {
          if (editingId == null) "নতুন ওয়ালেট যোগ হয়েছে" else "ওয়ালেট আপডেট হয়েছে"
        }
      )
    }
  }

  fun setWalletArchived(walletId: Long, archived: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      val ok = withContext(Dispatchers.IO) { repository.setWalletArchived(walletId, archived) }
      if (!ok) {
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Keep at least one active wallet"
          else "অন্তত একটি সক্রিয় ওয়ালেট রাখতে হবে"
        )
      }
    }
  }

  fun reorderWallets(orderedIds: List<Long>) {
    if (orderedIds.isEmpty()) return
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.reorderWallets(orderedIds) }
    }
  }

  fun saveWalletTransfer(
    editingId: Long = 0L,
    fromWalletId: Long,
    toWalletId: Long,
    amount: Double,
    fee: Double,
    dateIso: String,
    note: String,
  ) {
    if (fromWalletId == toWalletId || !amount.isFinite() || amount <= 0.0) return
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.saveWalletTransferTransaction(
          editingId = editingId,
          fromWalletId = fromWalletId,
          toWalletId = toWalletId,
          amount = amount,
          fee = fee.coerceAtLeast(0.0),
          dateIso = dateIso,
          note = note,
        )
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Transfer completed"
        else "ওয়ালেট ট্রান্সফার সম্পন্ন হয়েছে"
      )
    }
  }

  fun deleteWalletTransfer(transferId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteWalletTransferTransaction(transferId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
    }
  }

  suspend fun buildWalletLedger(walletId: Long): List<WalletLedgerItem> =
    withContext(Dispatchers.Default) {
      val wallets = repository.getAllWalletsSnapshot()
      val expenses = repository.getAllExpensesSnapshot()
      val incomes = repository.getAllIncomesSnapshot()
      val transfers = repository.getAllWalletTransfersSnapshot()
      val goals = repository.getAllSavingsGoalsSnapshot()
      val goalTxs = repository.getAllSavingsGoalTransactionsSnapshot()
      val debts = repository.getAllDebtsSnapshot()
      val debtPayments = repository.getAllDebtPaymentsSnapshot()
      val shops = repository.getAllShopsSnapshot()
      val shopPayments = repository.getAllShopPaymentsSnapshot()
      MoneyManagerEngine.buildWalletLedger(
        walletId = walletId,
        wallets = wallets,
        expenses = expenses,
        incomes = incomes,
        transfers = transfers,
        savingsGoals = goals,
        savingsTransactions = goalTxs,
        debts = debts,
        debtPayments = debtPayments,
        language = latestLanguage,
        shops = shops,
        shopPayments = shopPayments,
      )
    }

  fun saveSavingsGoal(
    editingId: Long?,
    name: String,
    iconKey: String,
    colorHex: Long,
    targetAmount: Double,
    startingAmount: Double,
    targetDateIso: String?,
    monthlyReminderEnabled: Boolean,
    monthlyReminderDay: Int,
  ) {
    if (name.isBlank() || !targetAmount.isFinite() || targetAmount <= 0.0) return
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val existing = editingId?.let { id -> repository.getAllSavingsGoalsSnapshot().firstOrNull { it.id == id } }
        repository.saveSavingsGoal(
          SavingsGoalEntity(
            id = existing?.id ?: 0L,
            name = name.trim(),
            iconKey = iconKey.ifBlank { "savings" },
            colorHex = colorHex,
            targetAmount = targetAmount,
            startingAmount = startingAmount.coerceAtLeast(0.0),
            targetDateIso = targetDateIso?.trim()?.takeIf { it.length == 10 },
            monthlyReminderEnabled = monthlyReminderEnabled,
            monthlyReminderDay = monthlyReminderDay.coerceIn(1, 28),
            lastRemindedMonth = existing?.lastRemindedMonth,
            isCompleted = existing?.isCompleted ?: false,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
          )
        )
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Savings goal created" else "Savings goal updated"
        } else {
          if (editingId == null) "সঞ্চয় লক্ষ্য যোগ হয়েছে" else "সঞ্চয় লক্ষ্য আপডেট হয়েছে"
        }
      )
    }
  }

  fun setSavingsGoalCompleted(goalId: Long, completed: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.setSavingsGoalCompleted(goalId, completed) }
    }
  }

  fun setSavingsGoalArchived(goalId: Long, archived: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.setSavingsGoalArchived(goalId, archived) }
    }
  }

  fun deleteSavingsGoal(goalId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) { repository.deleteSavingsGoalTransaction(goalId) }
    }
  }

  fun saveSavingsTransaction(
    goalId: Long,
    txType: SavingsTxType,
    walletId: Long,
    amount: Double,
    dateIso: String,
    note: String,
    editingTxId: Long = 0L,
  ) {
    if (!amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.saveSavingsTransaction(
          SavingsGoalTransactionEntity(
            id = editingTxId,
            goalId = goalId,
            walletId = resolvedWalletId,
            type = txType.key,
            amount = amount,
            dateIso = dateIso,
            note = note.trim(),
          )
        )
        preferencesRepository.setLastUsedWalletId(resolvedWalletId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      val amtStr = BengaliFormatters.formatTaka(amount, language = latestLanguage)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (txType == SavingsTxType.DEPOSIT) "Saved $amtStr to goal" else "Withdrew $amtStr from goal"
        } else {
          if (txType == SavingsTxType.DEPOSIT) "লক্ষ্যে $amtStr জমা হয়েছে" else "লক্ষ্য থেকে $amtStr তোলা হয়েছে"
        }
      )
    }
  }

  fun deleteSavingsTransaction(txId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteSavingsTransaction(txId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
    }
  }

  fun setDebtFilter(filter: DebtFilter) {
    debtFilterFlow.value = filter
  }

  fun setDebtSearchQuery(query: String) {
    debtSearchQueryFlow.value = query
  }

  fun saveDebt(
    editingId: Long?,
    debtType: DebtType,
    personName: String,
    amount: Double,
    walletId: Long,
    dateIso: String,
    dueDateIso: String?,
    note: String,
    photos: List<ReceiptPhotoAttachment>,
  ) {
    if (personName.isBlank() || !amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    val safePhotos = photos.take(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    val photosJson = ReceiptPhotoAttachmentCodec.encodeList(safePhotos)
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val existing = editingId?.let { id -> repository.getAllDebtsSnapshot().firstOrNull { it.id == id } }
        val previousPhotos = existing?.photos.orEmpty()
        repository.saveDebt(
          DebtEntity(
            id = existing?.id ?: 0L,
            type = debtType.key,
            personName = personName.trim(),
            amount = amount,
            walletId = resolvedWalletId,
            dateIso = dateIso,
            dueDateIso = dueDateIso?.trim()?.takeIf { it.length == 10 },
            note = note.trim(),
            photosJson = photosJson,
            isSettled = existing?.isSettled ?: false,
            snoozedUntilDateIso =
              if (existing?.dueDateIso == dueDateIso) existing?.snoozedUntilDateIso else null,
            lastRemindedKey =
              if (existing?.dueDateIso == dueDateIso) existing?.lastRemindedKey else null,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
          )
        )
        val keptKeys = safePhotos.map { it.fileName.ifBlank { it.photoPath } }.toSet()
        val removed = previousPhotos.filter { it.fileName.ifBlank { it.photoPath } !in keptKeys }
        if (removed.isNotEmpty()) {
          ReceiptPhotoStorage.deleteAttachments(removed)
        }
        refreshReceiptPhotosStorageBytes()
        preferencesRepository.setLastUsedWalletId(resolvedWalletId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Debt record saved" else "Debt record updated"
        } else {
          if (editingId == null) "ধার-দেনার হিসাব সেভ হয়েছে" else "ধার-দেনার হিসাব আপডেট হয়েছে"
        }
      )
    }
  }

  fun deleteDebt(debtId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val photos = repository.deleteDebtTransaction(debtId)
        if (photos.isNotEmpty()) {
          ReceiptPhotoStorage.deleteAttachments(photos)
          refreshReceiptPhotosStorageBytes()
        }
        appContext?.let { ctx ->
          ReminderNotificationHelper.cancelDebtReminderNotification(ctx, debtId)
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Debt record deleted"
        else "হিসাব মুছে ফেলা হয়েছে"
      )
    }
  }

  fun saveDebtRepayment(
    debtId: Long,
    walletId: Long,
    amount: Double,
    dateIso: String,
    note: String,
    editingPaymentId: Long = 0L,
  ) {
    if (!amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.saveDebtPaymentTransaction(
          DebtPaymentEntity(
            id = editingPaymentId,
            debtId = debtId,
            walletId = resolvedWalletId,
            amount = amount,
            dateIso = dateIso,
            note = note.trim(),
          )
        )
        preferencesRepository.setLastUsedWalletId(resolvedWalletId)
        appContext?.let { ctx ->
          ReminderNotificationHelper.cancelDebtReminderNotification(ctx, debtId)
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Repayment recorded"
        else "পরিশোধ সংরক্ষিত হয়েছে"
      )
    }
  }

  fun deleteDebtPayment(paymentId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteDebtPaymentTransaction(paymentId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
    }
  }

  fun formatDebtShareText(group: com.example.util.PersonDebtGroup): String =
    MoneyManagerEngine.formatPersonDebtShareText(group, latestLanguage)

  // ==================== Shop Credit Ledger Actions (দোকান বাকি খাতা) ====================

  fun setShopSearchQuery(query: String) {
    shopSearchQueryFlow.value = query
  }

  fun saveShop(
    editingId: Long?,
    name: String,
    type: ShopType,
    phone: String,
    creditLimit: Double?,
    dueDateIso: String?,
    notes: String,
    photos: List<ReceiptPhotoAttachment> = emptyList(),
    onSaved: (Long) -> Unit = {},
  ) {
    if (name.isBlank()) return
    val safePhotos = photos.take(ReceiptPhotoStorage.MAX_PHOTOS_PER_EXPENSE)
    val photosJson = ReceiptPhotoAttachmentCodec.encodeList(safePhotos)
    viewModelScope.launch(safeExceptionHandler) {
      val savedId =
        withContext(Dispatchers.IO) {
          val existing = editingId?.let { repository.getShopById(it) }
          val previousPhotos = existing?.photos.orEmpty()
          val cleanDue = dueDateIso?.trim()?.takeIf { it.length == 10 }
          val id =
            repository.saveShop(
              ShopEntity(
                id = existing?.id ?: 0L,
                name = name.trim(),
                type = type.key,
                phone = phone.trim(),
                creditLimit = creditLimit?.takeIf { it > 0.0 },
                notes = notes.trim(),
                dueDateIso = cleanDue,
                photosJson = photosJson,
                isArchived = existing?.isArchived ?: false,
                snoozedUntilDateIso =
                  if (existing?.dueDateIso == cleanDue) existing?.snoozedUntilDateIso else null,
                lastRemindedKey =
                  if (existing?.dueDateIso == cleanDue) existing?.lastRemindedKey else null,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
              )
            )
          val keptKeys = safePhotos.map { it.fileName.ifBlank { it.photoPath } }.toSet()
          val removed = previousPhotos.filter { it.fileName.ifBlank { it.photoPath } !in keptKeys }
          if (removed.isNotEmpty()) {
            ReceiptPhotoStorage.deleteAttachments(removed)
          }
          refreshReceiptPhotosStorageBytes()
          appContext?.let { ctx ->
            RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
          }
          id
        }
      onSaved(savedId)
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Shop added" else "Shop updated"
        } else {
          if (editingId == null) "দোকান যোগ হয়েছে" else "দোকানের তথ্য আপডেট হয়েছে"
        }
      )
    }
  }

  fun setShopArchived(shopId: Long, archived: Boolean) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.setShopArchived(shopId, archived)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
    }
  }

  fun deleteShop(shopId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        val photos = repository.deleteShopTransaction(shopId)
        if (photos.isNotEmpty()) {
          ReceiptPhotoStorage.deleteAttachments(photos)
          refreshReceiptPhotosStorageBytes()
        }
        appContext?.let { ctx ->
          ReminderNotificationHelper.cancelShopReminderNotification(ctx, shopId)
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Shop deleted"
        else "দোকান মুছে ফেলা হয়েছে"
      )
    }
  }

  fun saveShopPayment(
    shopId: Long,
    walletId: Long,
    amount: Double,
    dateIso: String,
    note: String,
    editingPaymentId: Long = 0L,
    onValidationError: (String) -> Unit = {},
    onSuccess: () -> Unit = {},
  ) {
    if (!amount.isFinite() || amount <= 0.0) return
    val resolvedWalletId = walletId.takeIf { it > 0L } ?: WalletEntity.DEFAULT_WALLET_ID
    viewModelScope.launch(safeExceptionHandler) {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            repository.saveShopPaymentTransaction(
              ShopPaymentEntity(
                id = editingPaymentId,
                shopId = shopId,
                walletId = resolvedWalletId,
                amount = amount,
                dateIso = dateIso,
                note = note.trim(),
              )
            )
            preferencesRepository.setLastUsedWalletId(resolvedWalletId)
            appContext?.let { ctx ->
              ReminderNotificationHelper.cancelShopReminderNotification(ctx, shopId)
              RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
            }
          }
        }
      result
        .onSuccess {
          val amtStr = BengaliFormatters.formatTaka(amount, language = latestLanguage)
          _snackbarMessages.tryEmit(
            if (latestLanguage == AppLanguage.ENGLISH) "Payment saved ($amtStr)"
            else "পরিশোধ সংরক্ষিত হয়েছে ($amtStr)"
          )
          onSuccess()
        }
        .onFailure { err ->
          val msg =
            err.message?.takeIf { it.isNotBlank() }
              ?: if (latestLanguage == AppLanguage.ENGLISH) "Payment exceeds remaining owed"
              else "বাকির চেয়ে বেশি পরিশোধ করা যাবে না"
          onValidationError(msg)
        }
    }
  }

  fun deleteShopPayment(paymentId: Long) {
    viewModelScope.launch(safeExceptionHandler) {
      withContext(Dispatchers.IO) {
        repository.deleteShopPaymentTransaction(paymentId)
        appContext?.let { ctx ->
          RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
        }
      }
      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) "Payment deleted"
        else "পরিশোধের এন্ট্রি মুছে ফেলা হয়েছে"
      )
    }
  }

  fun payMultipleShopsBatch(
    items: List<Triple<Long, Long, Double>>,
    dateIso: String,
    note: String = "",
    onValidationError: (String) -> Unit = {},
    onSuccess: () -> Unit = {},
  ) {
    val valid = items.filter { it.third > 0.0 }
    if (valid.isEmpty()) return
    viewModelScope.launch(safeExceptionHandler) {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val count = repository.payMultipleShopsBatchTransaction(valid, dateIso, note)
            valid.forEach { (shopId, _, _) ->
              appContext?.let { ctx ->
                ReminderNotificationHelper.cancelShopReminderNotification(ctx, shopId)
              }
            }
            val openPeriod = repository.getOpenPeriodSnapshot()
            val salaryDay = preferencesRepository.expectedSalaryDay.first()
            val (_, cycleKey) =
              MoneyManagerEngine.buildAfterSalaryShopCycleKey(
                openPeriod = openPeriod,
                expectedSalaryDay = salaryDay,
                todayIso = BengaliFormatters.currentDateIso(),
              )
            if (cycleKey != null) {
              preferencesRepository.markSalaryShopReminderAcknowledged(cycleKey)
            }
            appContext?.let { ctx ->
              ReminderNotificationHelper.cancelSalaryShopReminderNotification(ctx)
              RecurringExecutionCoordinator.evaluateAmarTakaNotifications(ctx)
            }
            count
          }
        }
      result
        .onSuccess { count ->
          val countStr = BengaliFormatters.formatInt(count, latestLanguage)
          _snackbarMessages.tryEmit(
            if (latestLanguage == AppLanguage.ENGLISH) "Paid $countStr shop(s)"
            else "${countStr}টি দোকানের বাকি পরিশোধ হয়েছে"
          )
          onSuccess()
        }
        .onFailure { err ->
          onValidationError(
            err.message
              ?: if (latestLanguage == AppLanguage.ENGLISH) "Could not complete batch payment"
              else "বাকি পরিশোধ করা যায়নি"
          )
        }
    }
  }

  fun formatShopShareText(summary: ShopSummary): String =
    MoneyManagerEngine.formatShopStatementShareText(
      summary = summary,
      periodLabel = latestSelectedPeriod.let {
        PeriodAnalyticsEngine.formatPeriodRangeLabel(it.startDate, it.endDate, latestLanguage)
      },
      language = latestLanguage,
    )

  fun generateShopStatementPdf(context: Context, summary: ShopSummary) {
    if (_shopStatementPdfState.value is PdfReportUiState.Generating) return
    _shopStatementPdfState.value = PdfReportUiState.Generating
    val appCtx = context.applicationContext
    val lang = latestLanguage
    viewModelScope.launch(safeExceptionHandler) {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val profile = preferencesRepository.userProfile.first()
            val periodLabel =
              PeriodAnalyticsEngine.formatPeriodRangeLabel(
                latestSelectedPeriod.startDate,
                latestSelectedPeriod.endDate,
                lang,
              )
            MonthlyPdfGenerator.generateShopStatementPdf(
              context = appCtx,
              summary = summary,
              periodLabel = periodLabel,
              profileName = profile.name,
              generatedDateIso = BengaliFormatters.currentDateIso(),
              language = lang,
            )
          }
        }
      result
        .onSuccess { _shopStatementPdfState.value = PdfReportUiState.Ready(it) }
        .onFailure { err ->
          _shopStatementPdfState.value =
            PdfReportUiState.Error(
              err.message
                ?: if (lang == AppLanguage.ENGLISH) "Could not generate shop statement PDF"
                else "দোকানের PDF হিসাব তৈরি করা যায়নি"
            )
        }
    }
  }

  fun resetShopStatementPdfState() {
    _shopStatementPdfState.value = PdfReportUiState.Idle
  }

  // ==================== To-do Tasks & Reminders ====================

  fun markNotificationPermissionAsked() {
    viewModelScope.launch {
      preferencesRepository.setHasAskedNotificationPermission(true)
    }
  }

  fun saveTodoItem(
    editingId: Long?,
    title: String,
    note: String,
    reminderDateIso: String?,
    reminderTime: String?,
    repeat: ReminderRepeat,
  ) {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return

    viewModelScope.launch {
      val existing = editingId?.let { repository.getTodoItemById(it) }
      val (todayDateIso, _) = ReminderNotificationHelper.currentDhakaDateAndTime()
      val cleanDate = reminderDateIso?.takeIf { it.isNotBlank() }
      val cleanTime = reminderTime?.takeIf { it.isNotBlank() }
      val entity =
        TodoItemEntity(
          id = existing?.id ?: 0L,
          title = cleanTitle,
          note = note.trim(),
          isDone = existing?.isDone ?: false,
          createdDateIso = existing?.createdDateIso ?: todayDateIso,
          createdAt = existing?.createdAt ?: System.currentTimeMillis(),
          reminderDateIso = cleanDate,
          reminderTime = cleanTime,
          repeatRule = if (cleanDate != null && cleanTime != null) repeat.name else ReminderRepeat.NONE.name,
          calendarEventId = existing?.calendarEventId,
          lastTriggeredKey =
            if (existing?.reminderDateIso == cleanDate && existing?.reminderTime == cleanTime) {
              existing?.lastTriggeredKey
            } else {
              null
            },
        )
      val savedId = repository.saveTodoItem(entity)
      val saved = entity.copy(id = savedId)

      appContext?.let { ctx ->
        if (saved.hasReminder && !saved.isDone) {
          TaskReminderScheduler.scheduleTaskReminder(ctx, saved)
        } else {
          TaskReminderScheduler.cancelTaskReminder(ctx, saved.id)
        }
      }

      if (saved.hasReminder && !saved.isDone) {
        syncItemReminderInBackground(saved)
      } else if (!saved.hasReminder && !saved.calendarEventId.isNullOrBlank()) {
        deleteCalendarEventAndClearId(saved)
      }

      _snackbarMessages.tryEmit(
        if (latestLanguage == AppLanguage.ENGLISH) {
          if (editingId == null) "Task saved" else "Task updated"
        } else {
          if (editingId == null) "নতুন কাজ সংরক্ষিত হয়েছে" else "কাজ আপডেট করা হয়েছে"
        }
      )
    }
  }

  fun toggleTodoItemDone(item: TodoItemEntity) {
    viewModelScope.launch {
      completeOrReopenItemInternal(item, !item.isDone)
    }
  }

  private suspend fun completeOrReopenItemInternal(item: TodoItemEntity, done: Boolean) {
    val updated = item.copy(isDone = done)
    repository.saveTodoItem(updated)
    appContext?.let { ctx ->
      if (done) {
        TaskReminderScheduler.cancelTaskReminder(ctx, updated.id)
      } else if (updated.hasReminder) {
        TaskReminderScheduler.scheduleTaskReminder(ctx, updated)
      }
    }
    if (done && !updated.calendarEventId.isNullOrBlank()) {
      deleteCalendarEventAndClearId(updated)
    } else if (!done && updated.hasReminder) {
      syncItemReminderInBackground(updated)
    }
  }

  fun updateTodoReminder(
    item: TodoItemEntity,
    reminderDateIso: String?,
    reminderTime: String?,
    repeat: ReminderRepeat,
  ) {
    viewModelScope.launch {
      val cleanDate = reminderDateIso?.takeIf { it.isNotBlank() }
      val cleanTime = reminderTime?.takeIf { it.isNotBlank() }
      val updated =
        item.copy(
          reminderDateIso = cleanDate,
          reminderTime = cleanTime,
          repeatRule = if (cleanDate != null && cleanTime != null) repeat.name else ReminderRepeat.NONE.name,
          lastTriggeredKey = null,
        )
      repository.saveTodoItem(updated)
      appContext?.let { ctx ->
        if (updated.hasReminder && !updated.isDone) {
          TaskReminderScheduler.scheduleTaskReminder(ctx, updated)
        } else {
          TaskReminderScheduler.cancelTaskReminder(ctx, updated.id)
        }
      }
      if (updated.hasReminder && !updated.isDone) {
        syncItemReminderInBackground(updated)
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Reminder saved" else "রিমাইন্ডার সেট হয়েছে"
        )
      } else {
        if (!updated.calendarEventId.isNullOrBlank()) {
          deleteCalendarEventAndClearId(updated)
        }
        _snackbarMessages.tryEmit(
          if (latestLanguage == AppLanguage.ENGLISH) "Reminder removed" else "রিমাইন্ডার সরানো হয়েছে"
        )
      }
    }
  }

  fun deleteTodoItem(item: TodoItemEntity) {
    viewModelScope.launch {
      deleteTodoItemInternal(item)
      _deletedTodoUndoRequests.tryEmit(item)
    }
  }

  fun restoreDeletedTodoItem(item: TodoItemEntity) {
    viewModelScope.launch {
      val savedId = repository.restoreTodoItem(item)
      val restored = item.copy(id = savedId)
      appContext?.let { ctx ->
        if (!restored.isDone && restored.hasReminder) {
          TaskReminderScheduler.scheduleTaskReminder(ctx, restored)
        }
      }
      if (!restored.isDone && restored.hasReminder) {
        syncItemReminderInBackground(restored)
      }
    }
  }

  private suspend fun deleteTodoItemInternal(item: TodoItemEntity) {
    val eventId = item.calendarEventId?.takeIf { it.isNotBlank() }
    repository.deleteTodoItem(item)
    appContext?.let { ctx -> TaskReminderScheduler.cancelTaskReminder(ctx, item.id) }
    if (eventId != null) {
      val manager = driveManager ?: return
      val isSignedIn = !preferencesRepository.googleAccountEmail.first().isNullOrBlank()
      if (!isSignedIn) return
      manager.tryGetSilentCalendarAccessToken().onSuccess { token ->
        manager.deleteCalendarReminderEvent(token, eventId)
      }
    }
  }

  fun evaluateDueReminders(
    overrideDateIso: String? = null,
    overrideTimeHm: String? = null,
  ) {
    viewModelScope.launch {
      reminderClockTickFlow.value += 1L
      val items = repository.getAllTodoItemsSnapshot()
      val (curDate, curTime) =
        if (overrideDateIso != null && overrideTimeHm != null) {
          overrideDateIso to overrideTimeHm
        } else {
          ReminderNotificationHelper.currentDhakaDateAndTime()
        }
      val snapshot =
        ReminderNotificationHelper.classifyReminders(
          items = items,
          currentDateIso = curDate,
          currentTimeHm = curTime,
        )
      for (dueItem in snapshot.newlyDueToAlert) {
        val slotKey = dueItem.reminderSlotKey ?: continue
        repository.saveTodoItem(dueItem.copy(lastTriggeredKey = slotKey))
        appContext?.let { ctx ->
          ReminderNotificationHelper.showReminderNotification(ctx, dueItem, latestLanguage)
        }
      }
    }
  }

  private suspend fun syncItemReminderInBackground(item: TodoItemEntity) {
    val manager = driveManager ?: return
    val isSignedIn = !preferencesRepository.googleAccountEmail.first().isNullOrBlank()
    if (!isSignedIn || !item.hasReminder || item.isDone) return

    manager
      .authorizeCalendarEvents()
      .onSuccess { outcome ->
        when (outcome) {
          is DriveAuthOutcome.Ready -> {
            syncSingleItemWithToken(outcome.accessToken, item)
          }
          is DriveAuthOutcome.NeedsResolution -> {
            pendingCalendarSyncItemId = item.id
            _driveResolutionRequests.tryEmit(
              PendingDriveAction(outcome.pendingIntent, PendingDrivePurpose.CALENDAR_SYNC)
            )
          }
        }
      }
  }

  private suspend fun deleteCalendarEventAndClearId(item: TodoItemEntity) {
    val eventId = item.calendarEventId?.takeIf { it.isNotBlank() } ?: return
    val manager = driveManager ?: return
    val isSignedIn = !preferencesRepository.googleAccountEmail.first().isNullOrBlank()
    if (!isSignedIn) return

    manager.tryGetSilentCalendarAccessToken().onSuccess { token ->
      manager.deleteCalendarReminderEvent(token, eventId).onSuccess {
        val latest = repository.getTodoItemById(item.id)
        if (latest != null && latest.calendarEventId == eventId) {
          repository.saveTodoItem(latest.copy(calendarEventId = null))
        }
      }
    }
  }

  private suspend fun syncSingleItemWithToken(token: String, item: TodoItemEntity) {
    val manager = driveManager ?: return
    if (!item.hasReminder || item.isDone) return
    manager.upsertCalendarReminderEvent(token, item).onSuccess { eventId ->
      val latest = repository.getTodoItemById(item.id)
      if (latest != null && latest.calendarEventId != eventId) {
        repository.saveTodoItem(latest.copy(calendarEventId = eventId))
      }
    }
  }

  private fun syncAllActiveRemindersWithCalendarToken(token: String) {
    viewModelScope.launch {
      val items = repository.getAllTodoItemsSnapshot()
      items
        .filter { !it.isDone && it.hasReminder }
        .forEach { item ->
          syncSingleItemWithToken(token, item)
        }
    }
  }

  private data class FilterSlice(
    val todayIso: String,
    val selectedYearMonth: String,
    val homeShowAllMonth: Boolean,
    val categoryFilterKey: String?,
    val searchQuery: String,
    val isDarkModePreference: Boolean?,
    val pieChartRange: PieChartDateRange,
    val customPieRange: Pair<String, String>?,
  )

  private data class DrivePrefsSlice(
    val lastBackupDateIso: String?,
    val lastBackupTimestampMs: Long?,
    val googleAccountEmail: String?,
    val autoBackupFrequency: AutoBackupFrequency,
    val backupIncludePhotos: Boolean,
    val lastAutoBackupError: String?,
  )

  private data class CsvAndPhotoMetaSlice(
    val lastCsvImportBatchId: String?,
    val lastCsvImportSummary: String?,
    val receiptPhotosTotalBytes: Long,
    val pendingDriveRestorePrompt: DriveRestorePromptState?,
    val isCsvImporting: Boolean,
  )

  private data class BackupSlice(
    val lastBackupDateIso: String?,
    val lastBackupTimestampMs: Long?,
    val googleAccountEmail: String?,
    val autoBackupFrequency: AutoBackupFrequency,
    val backupIncludePhotos: Boolean,
    val lastAutoBackupError: String?,
    val isDriveBusy: Boolean,
    val allExpenses: List<ExpenseEntity>,
    val totalBudgetsCount: Int,
    val pendingRestore: BackupPayload?,
    val receiptPhotosTotalBytes: Long,
    val pendingDriveRestorePrompt: DriveRestorePromptState?,
    val lastCsvImportBatchId: String?,
    val lastCsvImportSummary: String?,
    val isCsvImporting: Boolean,
  )

  private data class SecuritySlice(
    val language: AppLanguage,
    val isPinLockEnabled: Boolean,
    val isBiometricEnabled: Boolean,
    val isAppUnlocked: Boolean,
    val userProfile: UserProfilePrefs,
    val customCategories: List<CustomCategoryConfig>,
    val hasAskedNotificationPermission: Boolean,
  )

  private data class OptimisticExpenseState(
    val pendingAdds: List<ExpenseEntity> = emptyList(),
    val upserts: Map<Long, ExpenseEntity> = emptyMap(),
    val deletedIds: Set<Long> = emptySet(),
  )

  private data class TodoAndOptimisticSlice(
    val items: List<TodoItemEntity>,
    val optimisticExpenses: OptimisticExpenseState,
  )

  private data class DraftSlice(
    val newExpenseDraft: ExpenseDraft?,
    val editExpenseDrafts: Map<Long, ExpenseDraft>,
  )

  private data class IncomeDraftSlice(
    val newIncomeDraft: IncomeDraft?,
    val editIncomeDrafts: Map<Long, IncomeDraft>,
  )

  private data class IncomeAndRecurringSlice(
    val allIncomes: List<IncomeEntity>,
    val recurringRules: List<RecurringRuleEntity>,
    val categoryBudgetAlertsEnabled: Boolean,
    val newIncomeDraft: IncomeDraft?,
    val editIncomeDrafts: Map<Long, IncomeDraft>,
  )

  private data class PeriodAndSearchSlice(
    val periods: List<PeriodEntity>,
    val hasCompletedSetup: Boolean,
    val expectedSalaryDay: Int?,
    val startWithBalanceHidden: Boolean,
    val selectedPeriodId: Long?,
    val isBalanceHidden: Boolean,
    val searchCriteria: SearchCriteria,
    val pendingUndoMergeConfirmation: UndoClosePeriodResult.NeedsMergeConfirmation?,
  )

  private data class SuggestionsAndCategoriesSlice(
    val recentPlaces: List<String>,
    val recentItemNames: List<String>,
    val categories: List<CategoryEntity>,
  )

  private data class DebtsRawSlice(
    val debts: List<DebtEntity>,
    val payments: List<DebtPaymentEntity>,
    val filter: DebtFilter,
    val query: String,
  )

  private data class ShopsRawSlice(
    val shops: List<ShopEntity>,
    val purchases: List<CreditPurchaseEntity>,
    val items: List<CreditPurchaseItemEntity>,
    val payments: List<ShopPaymentEntity>,
  )

  private data class AmarTakaAndShopsSlice(
    val wallets: List<WalletEntity>,
    val transfers: List<WalletTransferEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val savingsTransactions: List<SavingsGoalTransactionEntity>,
    val debts: List<DebtEntity>,
    val debtPayments: List<DebtPaymentEntity>,
    val debtFilter: DebtFilter,
    val debtSearchQuery: String,
    val shops: List<ShopEntity>,
    val creditPurchases: List<CreditPurchaseEntity>,
    val creditPurchaseItems: List<CreditPurchaseItemEntity>,
    val shopPayments: List<ShopPaymentEntity>,
    val lastUsedWalletId: Long,
    val shopSearchQuery: String,
  )

  private sealed interface DraftOverrideSlot {
    data class Value(val draft: ExpenseDraft?) : DraftOverrideSlot
  }

  private sealed interface IncomeDraftOverrideSlot {
    data class Value(val draft: IncomeDraft?) : IncomeDraftOverrideSlot
  }

  class Factory(
    private val repository: ExpenseRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val driveManager: GoogleDriveBackupManager? = null,
    private val appContext: Context? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ExpenseTrackerViewModel(
        repository = repository,
        preferencesRepository = preferencesRepository,
        driveManager = driveManager,
        appContext = appContext,
      ) as T
    }
  }
}
