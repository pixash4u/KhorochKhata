package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String, val toggleBadge: String) {
  BENGALI("bn", "বাংলা", "EN"),
  ENGLISH("en", "English", "বাং");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: BENGALI
  }
}

interface AppStrings {
  val appName: String
  val navHome: String
  val navShopping: String
  val navTasks: String
  val navReport: String
  val navSettings: String
  val titleHome: String
  val titleShopping: String
  val titleTasks: String
  val titleReport: String
  val titleSettings: String
  val offlineBadge: String
  val offlineFullTitle: String
  val offlineFullDesc: String
  val todayTotalLabel: String
  val entriesCountSuffix: String
  val neededLabel: String
  val unneededLabel: String
  val todayExpensesTab: String
  val monthAllTab: String
  val todayExpensesHeading: String
  val monthExpensesSuffix: String
  val monthlyTotalPrefix: String
  val allCategoriesChip: String
  val searchPlaceholder: String
  val clearSearchCd: String
  val noSearchResultsTitle: String
  val noSearchResultsTip: String
  val emptyTodayTitle: String
  val emptyMonthTitle: String
  val emptyExpensesTip: String
  val addExpenseButton: String
  val addExpenseCd: String
  val newExpenseTitle: String
  val editExpenseTitle: String
  val amountLabel: String
  val amountPlaceholder: String
  val amountError: String
  val selectCategoryFirstHint: String
  val categoryError: String
  val expenseItemNameLabel: String
  val expenseItemNameError: String
  val suggestionsLabel: String
  val expenseTypeLabel: String
  val categoryLabel: String
  val placeLabel: String
  val placePlaceholder: String
  val noteLabel: String
  val notePlaceholder: String
  val datePrefix: String
  val todayChip: String
  val yesterdayChip: String
  val pickDateButton: String
  val saveExpenseButton: String
  val updateExpenseButton: String
  val doneKeyboardButton: String
  val discardDialogTitle: String
  val discardDialogMessage: String
  val discardConfirmYes: String
  val discardConfirmNo: String
  val okAction: String
  val cancelAction: String
  val saveAction: String
  val editAction: String
  val deleteAction: String
  val confirmDeleteButton: String
  val deleteExpenseTitle: String
  val deleteExpenseWarningSuffix: String
  val prevMonthCd: String
  val nextMonthCd: String
  val monthlyBudgetPrefix: String
  val remainingLabel: String
  val overBudgetLabel: String
  val budgetNotSet: String
  val setBudgetShort: String
  val editBudgetShort: String
  val budgetWarning80: String
  val budgetExceeded: String
  val budgetDialogTitleSuffix: String
  val budgetDialogDesc: String
  val budgetLimitLabel: String
  val budgetLimitPlaceholder: String
  val neededVsUnneededTitle: String
  val categorySpendingTitle: String
  val noChartData: String
  val totalSpentLabel: String
  val topPurchasedItemsTitle: String
  val noPurchasedItemsData: String
  val placeTopSpendingTitle: String
  val noPlaceData: String
  val timesSuffix: String
  val unspecifiedPlace: String
  val dailyChartTitle: String
  val avgPrefix: String
  val noDailyData: String
  val reportMonthTotalSuffix: String
  val dailyAvgLabel: String
  val totalEntriesLabel: String
  val shoppingTitle: String
  val pendingCountLabel: String
  val estimatedLabel: String
  val addShoppingItemButton: String
  val fabAddItemLabel: String
  val shoppingTip: String
  val emptyShoppingTitle: String
  val emptyShoppingDesc: String
  val boughtSectionLabel: String
  val clearAllBought: String
  val addedToExpenseBadge: String
  val markBoughtCd: String
  val markUnboughtCd: String
  val addShoppingDialogTitle: String
  val editShoppingDialogTitle: String
  val itemNameLabel: String
  val itemNamePlaceholder: String
  val estimatedPriceLabel: String
  val estimatedPricePlaceholder: String
  val shopOptionalLabel: String
  val shopOptionalPlaceholder: String
  val clearBoughtDialogTitle: String
  val clearBoughtDialogMsg: String
  val autoBackupTitle: String
  val autoBackupDesc: String
  val signInGoogleButton: String
  val signedInAsPrefix: String
  val signOutGoogleButton: String
  val backupFrequencyLabel: String
  val freqEveryDay: String
  val freqEvery3Days: String
  val freqEvery7Days: String
  val freqOff: String
  val backupToDriveNowButton: String
  val restoreFromDriveButton: String
  val restoreFromDriveConfirmTitle: String
  val lastBackupLabelPrefix: String
  val backupAndRestoreTitle: String
  val backupAndRestoreDesc: String
  val lastBackupDateLabel: String
  val noBackupYet: String
  val todayText: String
  val oneDayAgoText: String
  val daysAgoSuffix: String
  val countExpenses: String
  val countShopping: String
  val countBudgets: String
  val backupButtonLabel: String
  val restoreButtonLabel: String
  val backupFileNamePrefix: String
  val restoreConfirmTitle: String
  val restoreConfirmBodyIntro: String
  val restoreBackupDatePrefix: String
  val restoreConfirmQuestion: String
  val restoreConfirmYes: String
  val appearanceTitle: String
  val darkModeTitle: String
  val darkModeOnDesc: String
  val darkModeOffDesc: String
  val languageTitle: String
  val languageDesc: String
  val securityTitle: String
  val securityDesc: String
  val pinLockActive: String
  val pinLockInactive: String
  val setPinButton: String
  val changePinButton: String
  val removePinButton: String
  val biometricUnlockTitle: String
  val biometricAvailableDesc: String
  val biometricUnavailableDesc: String
  val biometricNeedsPinDesc: String
  val lockNowButton: String
  val lockScreenTitle: String
  val lockScreenSubtitle: String
  val wrongPinError: String
  val unlockWithBiometric: String
  val biometricPromptTitle: String
  val biometricPromptSubtitle: String
  val biometricPromptCancel: String
  val pinSetupEnterTitle: String
  val pinSetupConfirmTitle: String
  val pinVerifyCurrentTitle: String
  val pinRemoveVerifyTitle: String
  val pinMismatchError: String
  val pinDigitsHint: String
  val toggleThemeCd: String
  val toggleLanguageCd: String
  val profileTitle: String
  val openProfileCd: String
  val editPhotoCd: String
  val changePhotoAction: String
  val removePhotoAction: String
  val photoOptionsTitle: String
  val welcomeNameTitle: String
  val welcomeNameSubtitle: String
  val nameLabel: String
  val namePlaceholder: String
  val nameRequiredError: String
  val continueAction: String
  val homeGreetingPrefix: String
  val defaultBudgetLabel: String
  val defaultBudgetPlaceholder: String
  val defaultBudgetHelper: String
  val monthQuickSummaryTitle: String
  val googleAccountSectionTitle: String
  val autoBackupStatusActive: String
  val autoBackupStatusOff: String
  val appearanceAndLanguageTitle: String
  val securityAndDataLinksTitle: String
  val pinAndBiometricLinkTitle: String
  val pinAndBiometricLinkDesc: String
  val manualBackupLinkTitle: String
  val manualBackupLinkDesc: String
  val exportCsvButton: String
  val exportCsvDesc: String
  val deleteAllDataButton: String
  val deleteAllConfirm1Title: String
  val deleteAllConfirm1Msg: String
  val deleteAllConfirm2Title: String
  val deleteAllConfirm2Msg: String
  val deleteAllConfirmContinueButton: String
  val deleteAllConfirmFinalButton: String
  val profileUpdatedToast: String
  val backCd: String
  val pieRangeThisMonth: String
  val pieRangeThisWeek: String
  val pieRangeLast7Days: String
  val pieRangeLast30Days: String
  val pieRangeCustom: String
  val pieCustomRangeDialogTitle: String
  val pieNoExpensesInRange: String
  val pieVsPrevPeriodUpSuffix: String
  val pieVsPrevPeriodDownSuffix: String
  val pieVsPrevPeriodSame: String
  val pieEntriesCountLabel: String
  val countTodos: String
  val todoFilterAll: String
  val todoFilterToday: String
  val todoFilterUpcoming: String
  val todoFilterCompleted: String
  val todoSortByDateAsc: String
  val todoSortByDateDesc: String
  val todoCompletedSectionTitle: String
  val todoRemindersHeader: String
  val todoOverdueBadge: String
  val todoTodayBadge: String
  val todoOfflineSavedHint: String
  val todoAddButton: String
  val todoEmptyTitle: String
  val todoEmptyDesc: String
  val todoEmptyFilteredTitle: String
  val todoEmptyFilteredDesc: String
  val todoTitleLabel: String
  val todoTitleError: String
  val todoNoteLabel: String
  val todoNotePlaceholder: String
  val todoReminderButtonCd: String
  val todoReminderDialogTitle: String
  val todoReminderDateLabel: String
  val todoReminderTimeLabel: String
  val todoReminderRepeatLabel: String
  val todoClearReminderButton: String
  val todoSaveReminderButton: String
  val todoMarkDoneCd: String
  val todoDeletedMsg: String
  val undoAction: String
  val todoEditTitle: String
  val todoNewTitle: String
  val manageCategoriesTitle: String
  val manageCategoriesDesc: String
  val addCategoryButton: String
  val editCategoryTitle: String
  val newCategoryTitle: String
  val categoryNameInputLabel: String
  val categoryNameInputPlaceholder: String
  val categoryNameError: String
  val categoryPlaceLabelInput: String
  val categoryPlaceLabelPlaceholder: String
  val categoryExampleInputLabel: String
  val categoryExamplePlaceholder: String
  val categoryIconLabel: String
  val categoryColorLabel: String
  val customCategoryBadge: String
  val editedBuiltInBadge: String
  val resetToDefaultButton: String
  val deleteCategoryTitle: String
  val deleteCategoryConfirmMsg: String
  val draftRestoredLabel: String
  val clearFormButton: String
  val clearDraftConfirmTitle: String
  val clearDraftConfirmMessage: String
  val clearDraftConfirmYes: String
  val closeSheetCd: String
  val loadMoreButton: String
  val loadingAppText: String
  val unexpectedErrorMsg: String

  // Notification Settings & Permission strings
  val notifSettingsTitle: String
  val notifSettingsDesc: String
  val notifWarningAppDisabledTitle: String
  val notifWarningAppDisabledDesc: String
  val notifWarningChannelMutedTitle: String
  val notifWarningChannelMutedDesc: String
  val notifWarningFixButton: String
  val notifChannelRemindersName: String
  val notifChannelRemindersDesc: String
  val notifStatusActive: String
  val notifStatusMutedOrOff: String
  val notifChannelSettingsButton: String
  val notifTestButton: String
  val notifTestSentSuccess: String
  val notifTestBlockedError: String
  val notifDndSilentTip: String
  val notifPermScreenTitle: String
  val notifPermScreenDesc: String
  val notifPermRationaleTitle: String
  val notifPermRationaleDesc: String
  val notifPermAllowButton: String
  val notifPermOpenSettingsButton: String
  val notifPermLaterButton: String
  val notifBannerMissingTitle: String
  val notifBannerMissingDesc: String

  // Home redesign, clean settings, categories & monthly PDF strings
  val spentRingCaption: String
  val todayShortLabel: String
  val budgetRemainingShortLabel: String
  val homeTodayPill: String
  val homeMonthPill: String
  val sectionApp: String
  val sectionSecurity: String
  val sectionData: String
  val infoButtonCd: String
  val autoBackupInfoTitle: String
  val autoBackupInfoBody: String
  val biometricInfoTitle: String
  val biometricInfoBody: String
  val manageCategoriesShortTitle: String
  val hiddenCategoryBadge: String
  val showCategoryCd: String
  val hideCategoryCd: String
  val dragReorderCd: String
  val newCategoryChipLabel: String
  val searchIconsPlaceholder: String
  val noIconsFound: String
  val deleteCategoryHasExpensesMsg: String
  val moveExpensesToLabel: String
  val moveAndDeleteButton: String
  val monthlyPdfTitle: String
  val generatePdfDialogTitle: String
  val includeFullExpenseListLabel: String
  val generatePdfButton: String
  val generatingPdfLabel: String
  val pdfReadyTitle: String
  val sharePdfButton: String
  val openPdfButton: String
  val saveToDownloadsButton: String
  val pdfSavedToDownloadsMsg: String
  val pdfNoViewerError: String
  val pdfSaveFailedError: String

  // Income strings
  val switchExpenseTab: String
  val switchIncomeTab: String
  val newIncomeTitle: String
  val editIncomeTitle: String
  val incomeSourceLabel: String
  val incomeSourcePlaceholder: String
  val incomeSourceError: String
  val saveIncomeButton: String
  val updateIncomeButton: String
  val homeIncomeSavingsFormat: String
  val reportTabSummary: String
  val reportTabIncome: String
  val monthlyIncomeLabel: String
  val monthlySavingsLabel: String
  val savingsPercentLabel: String
  val sixMonthIncomeExpenseTitle: String
  val incomeLegendLabel: String
  val expenseLegendLabel: String
  val emptyMonthIncomeTitle: String
  val deleteIncomeTitle: String
  val expenseCategoriesTab: String
  val incomeCategoriesTab: String
  val countIncomes: String
  val countRecurringRules: String

  // Per-category budget strings
  val categoryBudgetLabel: String
  val categoryBudgetPlaceholder: String
  val categoryBudgetClearButton: String
  val categoryBudgetEditCd: String
  val categoryBudgetProgressTitle: String
  val categoryBudgetSetHint: String
  val categoryBudgetExceededSnackbar: String
  val categoryBudgetAlertsTitle: String
  val homeMonthlyBudgetExceededWarning: String

  // Recurring expenses strings
  val recurringExpensesTitle: String
  val repeatMonthlySwitchLabel: String
  val autoCreatedBadge: String
  val newRecurringTitle: String
  val editRecurringTitle: String
  val recurringFreqLabel: String
  val freqDaily: String
  val freqWeekly: String
  val freqMonthly: String
  val freqYearly: String
  val recurringWeekdayLabel: String
  val recurringDayOfMonthLabel: String
  val recurringMonthLabel: String
  val recurringStartDateLabel: String
  val recurringEndDateLabel: String
  val recurringNoEndDate: String
  val recurringRemindBeforeLabel: String
  val remindSameDay: String
  val remind1DayBefore: String
  val remind3DaysBefore: String
  val recurringNextDuePrefix: String
  val recurringPausedBadge: String
  val recurringEmptyTitle: String
  val recurringEmptyDesc: String
  val deleteRecurringTitle: String
  val deleteRecurringKeepPastButton: String
  val deleteRecurringDeletePastButton: String

  // Salary-cycle Period, Comparison, Insights, Search, Yearly & Hide Balance strings
  val periodSetupTitle: String
  val periodSetupStartDateLabel: String
  val periodSetupBudgetLabel: String
  val periodSetupStartButton: String
  val closePeriodButton: String
  val closePeriodSheetTitle: String
  val closePeriodDateLabel: String
  val closePeriodNextBudgetLabel: String
  val closePeriodCarryOverToggle: String
  val closePeriodCarryOverHintFormat: String
  val closePeriodConfirmButton: String
  val periodClosedSuccessMsg: String
  val sectionPeriodTitle: String
  val reopenLastPeriodButton: String
  val reopenMergeConfirmTitle: String
  val reopenMergeConfirmMsg: String
  val reopenMergeConfirmYes: String
  val periodReopenedSuccessMsg: String
  val editPeriodDatesTitle: String
  val periodEndDateLabel: String
  val periodDatesUpdatedMsg: String
  val periodDatesInvalidError: String
  val expectedSalaryDayTitle: String
  val expectedSalaryDayNotSet: String
  val expectedSalaryDayDialogTitle: String
  val expectedSalaryDayClear: String
  val expectedSalaryDayFormat: String
  val periodHistoryTitle: String
  val countPeriods: String
  val comparisonCardTitle: String
  val biggestIncreaseLabel: String
  val biggestDecreaseLabel: String
  val noPreviousPeriodForComparison: String
  val insightsCardTitle: String
  val noEnoughDataForInsights: String
  val searchScreenTitle: String
  val searchIconCd: String
  val searchFilterPeriodAll: String
  val searchFilterPeriodCurrent: String
  val searchFilterPeriodPrevious: String
  val searchFilterPeriodCustom: String
  val searchFilterTypeAll: String
  val searchFilterTypeExpense: String
  val searchFilterTypeIncome: String
  val searchFilterNeedAll: String
  val searchFilterNeedYes: String
  val searchFilterNeedNo: String
  val searchMinAmountLabel: String
  val searchMaxAmountLabel: String
  val searchSortDateDesc: String
  val searchSortDateAsc: String
  val searchSortAmountDesc: String
  val searchSortAmountAsc: String
  val searchResetFiltersButton: String
  val searchTotalsBannerFormat: String
  val yearlyReportTitle: String
  val yearlyPdfButton: String
  val yearlyIncomeVsExpenseTitle: String
  val yearlyAvgSummaryTitle: String
  val yearlyCategoryShareTitle: String
  val yearlyEmptyTitle: String
  val hideBalanceCd: String
  val startWithBalanceHiddenTitle: String
  val prevPeriodCd: String
  val nextPeriodCd: String

  // Google Drive Auto Backup, CSV Import & Receipt Photos
  val driveSectionShortTitle: String
  val driveBackupNotYet: String
  val driveLastBackupFormat: String
  val driveRestoreFoundTitle: String
  val driveRestoreFoundMsgFormat: String
  val driveRestoreFoundYes: String
  val driveRestoreFoundNo: String
  val driveSilentErrorMsg: String
  val receiptPhotosButton: String
  val receiptPhotoCamera: String
  val receiptPhotoGallery: String
  val receiptPhotoMaxLimitMsg: String
  val receiptPhotoViewerTitle: String
  val receiptPhotoDeleteConfirmTitle: String
  val receiptPhotoDeleteConfirmMsg: String
  val receiptPhotoShareCd: String
  val backupWithPhotosToggle: String
  val includeReceiptPhotosPdfLabel: String
  val csvImportTitle: String
  val csvPickFileButton: String
  val csvColumnMappingTitle: String
  val csvDateFormatLabel: String
  val csvCreateMissingCategoriesToggle: String
  val csvDefaultCategoryLabel: String
  val csvParseBengaliDigitsToggle: String
  val csvSkipDuplicatesToggle: String
  val csvPreviewTitle: String
  val csvImportButton: String
  val csvUndoLastImportButton: String
  val csvImportResultFormat: String
  val csvUndoneFormat: String
  val csvNoValidRowsError: String
  val csvImportingLabel: String

  // Amar Taka (Wallets, Savings Goals, Debt Ledger)
  val includeAmarTakaPdfLabel: String
  val amarTakaTitle: String
  val amarTakaSubtitle: String
  val walletsCardTitle: String
  val savingsGoalsCardTitle: String
  val debtsCardTitle: String
  val totalWalletBalanceLabel: String
  val activeGoalsSummaryFormat: String
  val debtsHubSummaryFormat: String
  val walletChipLabel: String
  val addWalletButton: String
  val newWalletTitle: String
  val editWalletTitle: String
  val walletNameLabel: String
  val walletNamePlaceholder: String
  val walletNameError: String
  val walletTypeLabel: String
  val openingBalanceLabel: String
  val lowBalanceAlertLabel: String
  val lowBalanceThresholdLabel: String
  val archiveWalletAction: String
  val unarchiveWalletAction: String
  val cannotArchiveLastWalletMsg: String
  val archivedWalletsHeading: String
  val transferMoneyButton: String
  val transferSheetTitle: String
  val transferFromLabel: String
  val transferToLabel: String
  val transferFeeLabel: String
  val transferSameWalletError: String
  val walletLedgerTitle: String
  val walletLedgerEmpty: String
  val walletPeriodIncomeLabel: String
  val walletPeriodExpenseLabel: String
  val addGoalButton: String
  val newGoalTitle: String
  val editGoalTitle: String
  val goalNameLabel: String
  val goalNamePlaceholder: String
  val goalNameError: String
  val goalTargetAmountLabel: String
  val goalStartingAmountLabel: String
  val goalTargetDateLabel: String
  val goalNoTargetDate: String
  val goalMonthlyReminderToggle: String
  val goalReminderDayLabel: String
  val goalDepositButton: String
  val goalWithdrawButton: String
  val goalDepositTitle: String
  val goalWithdrawTitle: String
  val goalHistoryButton: String
  val goalHistoryTitle: String
  val goalCompletedCongratsBadge: String
  val goalMarkCompletedAction: String
  val goalReopenAction: String
  val goalArchiveAction: String
  val goalUnarchiveAction: String
  val goalSavedLabel: String
  val goalRemainingLabel: String
  val goalsEmptyTitle: String
  val goalsEmptyDesc: String
  val goalCompletedSectionTitle: String
  val addDebtButton: String
  val newDebtTitle: String
  val editDebtTitle: String
  val debtTypeLent: String
  val debtTypeBorrowed: String
  val debtReceivableTotalLabel: String
  val debtPayableTotalLabel: String
  val debtPersonNameLabel: String
  val debtPersonNamePlaceholder: String
  val debtPersonNameError: String
  val debtDueDateLabel: String
  val debtNoDueDate: String
  val debtFilterAll: String
  val debtFilterDue: String
  val debtFilterSettled: String
  val debtSearchPlaceholder: String
  val debtAddRepaymentButton: String
  val debtRepaymentTitle: String
  val debtPaidLabel: String
  val debtRemainingLabel: String
  val debtSettledBadge: String
  val debtShareSummaryCd: String
  val debtsEmptyTitle: String
  val debtsEmptyDesc: String
  val debtPaymentsHistoryTitle: String
  val periodSavingsLabel: String

  // Shop Credit Ledger (দোকান বাকি খাতা)
  val shopCreditCardTitle: String
  val shopTotalOwedBannerFormat: String
  val shopsSearchPlaceholder: String
  val shopsEmptyTitle: String
  val shopsEmptyDesc: String
  val addShopButton: String
  val newShopTitle: String
  val editShopTitle: String
  val shopNameLabel: String
  val shopNamePlaceholder: String
  val shopNameError: String
  val shopTypeLabel: String
  val shopPhoneLabel: String
  val shopCreditLimitLabel: String
  val shopDueDateLabel: String
  val shopNoDueDate: String
  val shopNotesLabel: String
  val archivedShopsHeading: String
  val archiveShopAction: String
  val unarchiveShopAction: String
  val deleteShopConfirmTitle: String
  val deleteShopConfirmMsg: String
  val shopOwedLabel: String
  val shopPurchasedThisPeriodLabel: String
  val shopTotalPaidLabel: String
  val shopPurchaseCountLabel: String
  val shopTimelineTitle: String
  val shopTimelineEmpty: String
  val payShopCreditButton: String
  val sendShopStatementButton: String
  val shareShopTextOption: String
  val shareShopPdfOption: String
  val shopPaymentSheetTitle: String
  val shopPaymentOverpayErrorFormat: String
  val onCreditSwitchLabel: String
  val onCreditBadgeLabel: String
  val shopPickerLabel: String
  val newShopInlineButton: String
  val creditShopRequiredError: String
  val creditItemsSectionLabel: String
  val addCreditItemRowLabel: String
  val creditItemNamePlaceholder: String
  val creditItemQtyLabel: String
  val creditItemUnitPriceLabel: String
  val payShopsAfterSalaryTitle: String
  val payShopsAfterSalarySubtitle: String
  val payShopsConfirmButton: String
  val payShopsNoneSelectedError: String
  val periodCreditCashSplitFormat: String
  val periodShopOwedSectionTitle: String
}

object BengaliStrings : AppStrings {
  override val appName = "খরচখাতা"
  override val navHome = "হোম"
  override val navShopping = "কিনতে হবে"
  override val navTasks = "কাজ"
  override val navReport = "রিপোর্ট"
  override val navSettings = "সেটিংস"
  override val titleHome = "খরচখাতা"
  override val titleShopping = "কী কিনতে হবে"
  override val titleTasks = "টু-ডু তালিকা"
  override val titleReport = "মাসিক রিপোর্ট"
  override val titleSettings = "সেটিংস ও নিরাপত্তা"
  override val offlineBadge = "অফলাইন"
  override val offlineFullTitle = "সম্পূর্ণ অফলাইন লোকাল স্টোরেজ"
  override val offlineFullDesc = "আপনার সব হিসাব ফোনের লোকাল ডেটাবেসে নিরাপদে সংরক্ষিত থাকে। ইন্টারনেট ছাড়াই কাজ করে।"
  override val todayTotalLabel = "আজকের মোট খরচ"
  override val entriesCountSuffix = "টি এন্ট্রি"
  override val neededLabel = "প্রয়োজনীয়"
  override val unneededLabel = "অপ্রয়োজনীয়"
  override val todayExpensesTab = "আজকের খরচ"
  override val monthAllTab = "মাসের সব"
  override val todayExpensesHeading = "আজকের খরচসমূহ"
  override val monthExpensesSuffix = "-এর খরচসমূহ"
  override val monthlyTotalPrefix = "মাসিক মোট:"
  override val allCategoriesChip = "সবগুলো"
  override val searchPlaceholder = "খুঁজুন (খরচের নাম, জায়গা, নোট)..."
  override val clearSearchCd = "খোঁজা মুছুন"
  override val noSearchResultsTitle = "মিলে যাওয়া কোনো খরচ পাওয়া যায়নি"
  override val noSearchResultsTip = "অন্য খরচের নাম, জায়গা বা ক্যাটাগরি দিয়ে খুঁজে দেখুন।"
  override val emptyTodayTitle = "আজ এখনও কোনো খরচ যোগ করা হয়নি"
  override val emptyMonthTitle = "এই মাসে এখনও কোনো খরচ নেই"
  override val emptyExpensesTip = "নিচের বড় + বোতামে চাপ দিয়ে মাত্র কয়েক সেকেন্ডে আপনার খরচ লিখে রাখুন।"
  override val addExpenseButton = "খরচ যোগ করুন"
  override val addExpenseCd = "নতুন খরচ যোগ করুন"
  override val newExpenseTitle = "নতুন খরচ লিখুন"
  override val editExpenseTitle = "খরচ সম্পাদনা করুন"
  override val amountLabel = "টাকার পরিমাণ (৳)"
  override val amountPlaceholder = "যেমন: ২৫০"
  override val amountError = "সঠিক টাকার পরিমাণ লিখুন (০-এর বেশি)"
  override val selectCategoryFirstHint = "আগে ক্যাটাগরি বাছুন"
  override val categoryError = "একটি ক্যাটাগরি নির্বাচন করুন"
  override val expenseItemNameLabel = "খরচের নাম"
  override val expenseItemNameError = "খরচের নাম লিখুন"
  override val suggestionsLabel = "আগের এন্ট্রি থেকে:"
  override val expenseTypeLabel = "খরচের ধরন"
  override val categoryLabel = "ক্যাটাগরি"
  override val placeLabel = "দোকান / জায়গার নাম"
  override val placePlaceholder = "যেমন: কাঁচাবাজার, স্বপ্ন, রিকশা"
  override val noteLabel = "নোট (ঐচ্ছিক)"
  override val notePlaceholder = "অতিরিক্ত কোনো তথ্য..."
  override val datePrefix = "তারিখ:"
  override val todayChip = "আজ"
  override val yesterdayChip = "গতকাল"
  override val pickDateButton = "তারিখ বাছুন"
  override val saveExpenseButton = "খরচ সংরক্ষণ করুন"
  override val updateExpenseButton = "আপডেট সংরক্ষণ করুন"
  override val doneKeyboardButton = "সম্পন্ন"
  override val discardDialogTitle = "বাদ দিতে চান?"
  override val discardDialogMessage = "আপনার লেখা তথ্য এখনও সংরক্ষণ করা হয়নি। বেরিয়ে গেলে তা মুছে যাবে।"
  override val discardConfirmYes = "হ্যাঁ, বাদ দিন"
  override val discardConfirmNo = "লিখতে থাকুন"
  override val okAction = "ঠিক আছে"
  override val cancelAction = "বাতিল"
  override val saveAction = "সংরক্ষণ করুন"
  override val editAction = "সম্পাদনা"
  override val deleteAction = "মুছুন"
  override val confirmDeleteButton = "মুছে ফেলুন"
  override val deleteExpenseTitle = "খরচ মুছে ফেলবেন?"
  override val deleteExpenseWarningSuffix = "এন্ট্রিটি স্থায়ীভাবে মুছে যাবে।"
  override val prevMonthCd = "আগের মাস"
  override val nextMonthCd = "পরের মাস"
  override val monthlyBudgetPrefix = "মাসিক বাজেট"
  override val remainingLabel = "বাকি আছে:"
  override val overBudgetLabel = "অতিরিক্ত খরচ:"
  override val budgetNotSet = "বাজেট সীমা নির্ধারণ করা হয়নি"
  override val setBudgetShort = "বাজেট সেট"
  override val editBudgetShort = "পরিবর্তন"
  override val budgetWarning80 = "সতর্কতা! মাসিক বাজেটের ৮০%-এর বেশি খরচ হয়ে গেছে।"
  override val budgetExceeded = "সতর্কতা! এই মাসের বাজেট সীমা অতিক্রম করেছে!"
  override val budgetDialogTitleSuffix = "-এর বাজেট"
  override val budgetDialogDesc = "মাসিক খরচের সীমা নির্ধারণ করুন। ৮০% খরচ হলে অ্যাপ আপনাকে সতর্ক করবে।"
  override val budgetLimitLabel = "মাসিক বাজেট (৳)"
  override val budgetLimitPlaceholder = "যেমন: ২০০০০"
  override val neededVsUnneededTitle = "প্রয়োজনীয় বনাম অপ্রয়োজনীয়"
  override val categorySpendingTitle = "ক্যাটাগরি অনুযায়ী খরচ"
  override val noChartData = "চার্ট দেখানোর জন্য এই মাসে কোনো খরচ নেই।"
  override val totalSpentLabel = "মোট খরচ"
  override val topPurchasedItemsTitle = "খরচের নাম অনুযায়ী শীর্ষ খরচ"
  override val noPurchasedItemsData = "এই মাসে কোনো খরচের নাম যোগ করা হয়নি।"
  override val placeTopSpendingTitle = "দোকান / জায়গা অনুযায়ী শীর্ষ খরচ"
  override val noPlaceData = "কোনো জায়গার তথ্য এখনও যোগ হয়নি।"
  override val timesSuffix = "বার"
  override val unspecifiedPlace = "অনির্ধারিত জায়গা"
  override val dailyChartTitle = "দৈনিক খরচের চার্ট"
  override val avgPrefix = "গড়:"
  override val noDailyData = "এই মাসে কোনো দৈনিক খরচ নেই।"
  override val reportMonthTotalSuffix = "-এর মোট খরচ"
  override val dailyAvgLabel = "দৈনিক গড়"
  override val totalEntriesLabel = "মোট এন্ট্রি"
  override val shoppingTitle = "কী কিনতে হবে"
  override val pendingCountLabel = "বাকি আছে:"
  override val estimatedLabel = "আনুমানিক:"
  override val addShoppingItemButton = "নতুন আইটেম যোগ করুন"
  override val fabAddItemLabel = "আইটেম যোগ"
  override val shoppingTip = "টিপস: কেনা হয়ে গেলে টিক (✓) দিন — এটি স্বয়ংক্রিয়ভাবে আজকের খরচে যোগ হয়ে যাবে!"
  override val emptyShoppingTitle = "কেনার তালিকা ফাঁকা"
  override val emptyShoppingDesc = "বাজারের ফর্দ বা দরকারি জিনিসের নাম ও আনুমানিক দাম লিখে রাখুন।"
  override val boughtSectionLabel = "কেনা হয়েছে"
  override val clearAllBought = "সব মুছুন"
  override val addedToExpenseBadge = "খরচে যোগ হয়েছে"
  override val markBoughtCd = "কেনা হিসেবে চিহ্নিত করুন"
  override val markUnboughtCd = "কেনা হয়েছে"
  override val addShoppingDialogTitle = "কেনার তালিকায় যোগ করুন"
  override val editShoppingDialogTitle = "আইটেম সম্পাদনা"
  override val itemNameLabel = "কী কিনতে হবে?"
  override val itemNamePlaceholder = "যেমন: চাল ৫ কেজি, দুধ, ওষুধ"
  override val estimatedPriceLabel = "আনুমানিক দাম (৳)"
  override val estimatedPricePlaceholder = "যেমন: ৩৫০"
  override val shopOptionalLabel = "দোকান / বাজার (ঐচ্ছিক)"
  override val shopOptionalPlaceholder = "যেমন: কাঁচাবাজার"
  override val clearBoughtDialogTitle = "কেনা আইটেমগুলো মুছবেন?"
  override val clearBoughtDialogMsg = "কেনার তালিকা থেকে সব কেনা হয়ে যাওয়া আইটেম মুছে ফেলা হবে (যোগ হওয়া খরচ অপরিবর্তিত থাকবে)।"
  override val autoBackupTitle = "অটো ব্যাকআপ (Google Drive)"
  override val autoBackupDesc = "আপনার ব্যক্তিগত Google Drive appDataFolder-এ নিরাপদে স্বয়ংক্রিয় JSON ব্যাকআপ রাখুন"
  override val signInGoogleButton = "Google দিয়ে সাইন-ইন করুন"
  override val signedInAsPrefix = "যুক্ত অ্যাকাউন্ট:"
  override val signOutGoogleButton = "সাইন-আউট"
  override val backupFrequencyLabel = "ব্যাকআপ নেওয়ার সময়সূচি"
  override val freqEveryDay = "প্রতিদিন"
  override val freqEvery3Days = "প্রতি ৩ দিনে"
  override val freqEvery7Days = "প্রতি ৭ দিনে"
  override val freqOff = "বন্ধ"
  override val backupToDriveNowButton = "এখনই Drive-এ ব্যাকআপ নিন"
  override val restoreFromDriveButton = "Google Drive থেকে রিস্টোর করুন"
  override val restoreFromDriveConfirmTitle = "Google Drive থেকে রিস্টোর করবেন?"
  override val lastBackupLabelPrefix = "Last backup:"
  override val backupAndRestoreTitle = "ম্যানুয়াল ব্যাকআপ ও রিস্টোর"
  override val backupAndRestoreDesc = "সব খরচ, কেনাকাটার তালিকা ও বাজেট JSON ফাইলে সংরক্ষণ করুন"
  override val lastBackupDateLabel = "সর্বশেষ ব্যাকআপের তারিখ"
  override val noBackupYet = "এখনও কোনো ব্যাকআপ নেওয়া হয়নি"
  override val todayText = "আজ"
  override val oneDayAgoText = "১ দিন আগে"
  override val daysAgoSuffix = "দিন আগে"
  override val countExpenses = "খরচ"
  override val countShopping = "কেনার তালিকা"
  override val countBudgets = "বাজেট"
  override val backupButtonLabel = "ব্যাকআপ নিন (Backup)"
  override val restoreButtonLabel = "রিস্টোর করুন (Restore)"
  override val backupFileNamePrefix = "ফাইলের নাম:"
  override val restoreConfirmTitle = "ব্যাকআপ রিস্টোর করবেন?"
  override val restoreConfirmBodyIntro = "রিস্টোর করলে বর্তমানের সব ডেটা মুছে নিচের ডেটাগুলো প্রতিস্থাপিত হবে:"
  override val restoreBackupDatePrefix = "ব্যাকআপের তারিখ:"
  override val restoreConfirmQuestion = "আপনি কি নিশ্চিত?"
  override val restoreConfirmYes = "হ্যাঁ, রিস্টোর করুন"
  override val appearanceTitle = "অ্যাপ থিম"
  override val darkModeTitle = "ডার্ক মোড"
  override val darkModeOnDesc = "বর্তমানে ডার্ক মোড চালু আছে"
  override val darkModeOffDesc = "বর্তমানে লাইট মোড চালু আছে"
  override val languageTitle = "অ্যাপের ভাষা / Language"
  override val languageDesc = "আপনার পছন্দের ভাষা নির্বাচন করুন"
  override val securityTitle = "অ্যাপ লক ও নিরাপত্তা"
  override val securityDesc = "৪-সংখ্যার পিন বা বায়োমেট্রিক দিয়ে আপনার ব্যক্তিগত হিসাব সুরক্ষিত রাখুন"
  override val pinLockActive = "৪-সংখ্যার পিন লক চালু আছে"
  override val pinLockInactive = "অ্যাপ লক বন্ধ আছে"
  override val setPinButton = "৪-সংখ্যার পিন সেট করুন"
  override val changePinButton = "পিন পরিবর্তন"
  override val removePinButton = "পিন লক বন্ধ করুন"
  override val biometricUnlockTitle = "বায়োমেট্রিক আনলক (ফিঙ্গারপ্রিন্ট / ফেস)"
  override val biometricAvailableDesc = "অ্যাপ খোলার সময় ফিঙ্গারপ্রিন্ট বা ফেস দিয়ে দ্রুত আনলক করুন"
  override val biometricUnavailableDesc = "এই ডিভাইসে কোনো বায়োমেট্রিক সেটআপ করা নেই"
  override val biometricNeedsPinDesc = "বায়োমেট্রিক চালু করতে আগে ৪-সংখ্যার পিন সেট করুন"
  override val lockNowButton = "এখনই অ্যাপ লক করুন"
  override val lockScreenTitle = "খরচখাতা সুরক্ষিত"
  override val lockScreenSubtitle = "চালিয়ে যেতে আপনার ৪-সংখ্যার পিন লিখুন"
  override val wrongPinError = "ভুল পিন! আবার চেষ্টা করুন"
  override val unlockWithBiometric = "বায়োমেট্রিক দিয়ে আনলক"
  override val biometricPromptTitle = "খরচখাতা আনলক করুন"
  override val biometricPromptSubtitle = "আপনার খরচের হিসাব দেখতে ফিঙ্গারপ্রিন্ট বা ফেস ব্যবহার করুন"
  override val biometricPromptCancel = "পিন ব্যবহার করুন"
  override val pinSetupEnterTitle = "নতুন ৪-সংখ্যার পিন দিন"
  override val pinSetupConfirmTitle = "পিনটি আবার লিখে নিশ্চিত করুন"
  override val pinVerifyCurrentTitle = "বর্তমান ৪-সংখ্যার পিন লিখুন"
  override val pinRemoveVerifyTitle = "লক বন্ধ করতে বর্তমান পিন লিখুন"
  override val pinMismatchError = "দুটি পিন মেলেনি! আবার চেষ্টা করুন"
  override val pinDigitsHint = "৪টি সংখ্যা লিখুন"
  override val toggleThemeCd = "লাইট বা ডার্ক মোড পরিবর্তন করুন"
  override val toggleLanguageCd = "ভাষা পরিবর্তন করুন (বাংলা / English)"
  override val profileTitle = "প্রোফাইল"
  override val openProfileCd = "প্রোফাইল খুলুন"
  override val editPhotoCd = "প্রোফাইল ছবি পরিবর্তন করুন"
  override val changePhotoAction = "গ্যালারি থেকে ছবি বাছুন"
  override val removePhotoAction = "কাস্টম ছবি সরান"
  override val photoOptionsTitle = "প্রোফাইল ছবি"
  override val welcomeNameTitle = "আপনার নাম কী?"
  override val welcomeNameSubtitle = "আপনার ব্যক্তিগত হিসাব ও প্রোফাইল সাজাতে আপনার নাম লিখুন।"
  override val nameLabel = "আপনার নাম"
  override val namePlaceholder = "যেমন: পিয়াশ হোসেন"
  override val nameRequiredError = "অনুগ্রহ করে আপনার নাম লিখুন"
  override val continueAction = "শুরু করুন"
  override val homeGreetingPrefix = "আসসালামু আলাইকুম,"
  override val defaultBudgetLabel = "ডিফল্ট মাসিক বাজেট (৳)"
  override val defaultBudgetPlaceholder = "যেমন: ২০০০০"
  override val defaultBudgetHelper = "নতুন মাস শুরু হলে বা কোনো মাসের বাজেট না থাকলে এটি ব্যবহৃত হবে (হোম বাজেটের সাথে যুক্ত)।"
  override val monthQuickSummaryTitle = "এই মাসের সংক্ষিপ্ত হিসাব"
  override val googleAccountSectionTitle = "Google অ্যাকাউন্ট ও অটো ব্যাকআপ"
  override val autoBackupStatusActive = "অটো ব্যাকআপ চালু আছে"
  override val autoBackupStatusOff = "অটো ব্যাকআপ বন্ধ আছে"
  override val appearanceAndLanguageTitle = "থিম ও ভাষা"
  override val securityAndDataLinksTitle = "নিরাপত্তা ও ডেটা ব্যবস্থাপনা"
  override val pinAndBiometricLinkTitle = "পিন লক ও বায়োমেট্রিক সেটিংস"
  override val pinAndBiometricLinkDesc = "৪-সংখ্যার পিন, ফিঙ্গারপ্রিন্ট বা ফেস লক পরিচালনা করুন"
  override val manualBackupLinkTitle = "ম্যানুয়াল ব্যাকআপ ও রিস্টোর"
  override val manualBackupLinkDesc = "JSON ফাইল হিসেবে ব্যাকআপ সংরক্ষণ বা রিস্টোর করুন"
  override val exportCsvButton = "CSV এক্সপোর্ট করুন"
  override val exportCsvDesc = "সব খরচ Excel-এ খোলার উপযোগী CSV ফাইল হিসেবে সংরক্ষণ করুন"
  override val deleteAllDataButton = "সব ডেটা মুছে ফেলুন"
  override val deleteAllConfirm1Title = "সব ডেটা মুছে ফেলতে চান?"
  override val deleteAllConfirm1Msg = "এটি করলে আপনার সব খরচ, কেনাকাটার তালিকা, মাসিক বাজেট, প্রোফাইল তথ্য এবং পিন লক মুছে যাবে।"
  override val deleteAllConfirm2Title = "শেষ নিশ্চিতকরণ!"
  override val deleteAllConfirm2Msg = "মুছে ফেলা সব ডেটা আর ফিরিয়ে আনা যাবে না (যদি না আপনার কাছে ব্যাকআপ থাকে)। আপনি কি পুরোপুরি নিশ্চিত?"
  override val deleteAllConfirmContinueButton = "হ্যাঁ, এগিয়ে যান"
  override val deleteAllConfirmFinalButton = "স্থায়ীভাবে সব মুছুন"
  override val profileUpdatedToast = "প্রোফাইল তথ্য সংরক্ষিত হয়েছে"
  override val backCd = "পিছনে যান"
  override val pieRangeThisMonth = "এই মাস"
  override val pieRangeThisWeek = "এই সপ্তাহ"
  override val pieRangeLast7Days = "গত ৭ দিন"
  override val pieRangeLast30Days = "গত ৩০ দিন"
  override val pieRangeCustom = "তারিখ বাছুন"
  override val pieCustomRangeDialogTitle = "তারিখের সীমা নির্বাচন করুন"
  override val pieNoExpensesInRange = "নির্বাচিত সময়ের মধ্যে কোনো খরচ নেই।"
  override val pieVsPrevPeriodUpSuffix = "বেশি আগের তুলনায়"
  override val pieVsPrevPeriodDownSuffix = "কম আগের তুলনায়"
  override val pieVsPrevPeriodSame = "আগের সময়ের সমান"
  override val pieEntriesCountLabel = "এন্ট্রি"
  override val countTodos = "টু-ডু কাজ"
  override val todoFilterAll = "সব"
  override val todoFilterToday = "আজ"
  override val todoFilterUpcoming = "আসন্ন"
  override val todoFilterCompleted = "সম্পন্ন"
  override val todoSortByDateAsc = "তারিখ (আগে)"
  override val todoSortByDateDesc = "তারিখ (পরে)"
  override val todoCompletedSectionTitle = "সম্পন্ন"
  override val todoRemindersHeader = "আজকের ও বকেয়া রিমাইন্ডার"
  override val todoOverdueBadge = "সময় পেরিয়েছে"
  override val todoTodayBadge = "আজ"
  override val todoOfflineSavedHint = "অফলাইন • সাধারণ নোটিফিকেশন রিমাইন্ডার"
  override val todoAddButton = "নতুন কাজ"
  override val todoEmptyTitle = "কোনো কাজ যোগ করা হয়নি"
  override val todoEmptyDesc = "করার কাজ লিখে রাখুন এবং চাইলে রিমাইন্ডার তারিখ ও সময় সেট করুন।"
  override val todoEmptyFilteredTitle = "এই ফিল্টারে কোনো কাজ নেই"
  override val todoEmptyFilteredDesc = "অন্য ফিল্টার দেখুন বা নতুন কাজ যোগ করুন।"
  override val todoTitleLabel = "কাজের শিরোনাম"
  override val todoTitleError = "কাজের শিরোনাম লিখুন"
  override val todoNoteLabel = "নোট (ঐচ্ছিক)"
  override val todoNotePlaceholder = "সংক্ষিপ্ত নোট লিখুন..."
  override val todoReminderButtonCd = "রিমাইন্ডার সেট বা পরিবর্তন করুন"
  override val todoReminderDialogTitle = "রিমাইন্ডার সেট করুন"
  override val todoReminderDateLabel = "তারিখ"
  override val todoReminderTimeLabel = "সময়"
  override val todoReminderRepeatLabel = "পুনরাবৃত্তি"
  override val todoClearReminderButton = "রিমাইন্ডার সরান"
  override val todoSaveReminderButton = "রিমাইন্ডার সংরক্ষণ"
  override val todoMarkDoneCd = "সম্পন্ন হিসেবে চিহ্নিত করুন"
  override val todoDeletedMsg = "কাজ মুছে ফেলা হয়েছে"
  override val undoAction = "ফিরিয়ে আনুন"
  override val todoEditTitle = "কাজ সম্পাদনা"
  override val todoNewTitle = "নতুন কাজ যোগ করুন"
  override val manageCategoriesTitle = "খরচের ক্যাটাগরি"
  override val manageCategoriesDesc = "নিজের মতো নতুন ক্যাটাগরি তৈরি করুন বা আগেরগুলো এডিট করুন"
  override val addCategoryButton = "নতুন ক্যাটাগরি যোগ করুন"
  override val editCategoryTitle = "ক্যাটাগরি এডিট করুন"
  override val newCategoryTitle = "নতুন ক্যাটাগরি তৈরি করুন"
  override val categoryNameInputLabel = "ক্যাটাগরির নাম *"
  override val categoryNameInputPlaceholder = "যেমন: শিক্ষা, শখ, উপহার"
  override val categoryNameError = "ক্যাটাগরির নাম লিখুন"
  override val categoryPlaceLabelInput = "জায়গা / প্রতিষ্ঠানের লেবেল (ঐচ্ছিক)"
  override val categoryPlaceLabelPlaceholder = "যেমন: স্কুল / কোচিং, দোকান"
  override val categoryExampleInputLabel = "উদাহরণ ইঙ্গিত (ঐচ্ছিক)"
  override val categoryExamplePlaceholder = "যেমন: বই, খাতা, টিউশন ফি"
  override val categoryIconLabel = "আইকন বাছুন"
  override val categoryColorLabel = "রঙ বাছুন"
  override val customCategoryBadge = "কাস্টম"
  override val editedBuiltInBadge = "সম্পাদিত"
  override val resetToDefaultButton = "রিসেট"
  override val deleteCategoryTitle = "ক্যাটাগরি মুছে ফেলবেন?"
  override val deleteCategoryConfirmMsg = "এই ক্যাটাগরি মুছে ফেললে এর অধীনে থাকা সব খরচ 'অন্যান্য' ক্যাটাগরিতে চলে যাবে।"
  override val draftRestoredLabel = "ড্রাফট পুনরুদ্ধার করা হয়েছে"
  override val clearFormButton = "মুছুন"
  override val clearDraftConfirmTitle = "সব মুছে ফেলবেন?"
  override val clearDraftConfirmMessage = "ফর্মের লেখা সব তথ্য এবং সংরক্ষিত ড্রাফট মুছে যাবে।"
  override val clearDraftConfirmYes = "হ্যাঁ, মুছুন"
  override val closeSheetCd = "বন্ধ করুন"
  override val loadMoreButton = "আরও দেখুন"
  override val loadingAppText = "লোড হচ্ছে..."
  override val unexpectedErrorMsg = "দুঃখিত! একটি সমস্যা হয়েছে। আবার চেষ্টা করুন।"

  override val notifSettingsTitle = "নোটিফিকেশন সেটিংস"
  override val notifSettingsDesc = "কাজের রিমাইন্ডারের শব্দ, ভাইব্রেশন এবং চ্যানেল পরিচালনা করুন"
  override val notifWarningAppDisabledTitle = "অ্যাপের নোটিফিকেশন বন্ধ আছে"
  override val notifWarningAppDisabledDesc = "কাজের রিমাইন্ডার পেতে নোটিফিকেশন অনুমতি চালু করুন।"
  override val notifWarningChannelMutedTitle = "একটি নোটিফিকেশন চ্যানেল মিউট বা বন্ধ"
  override val notifWarningChannelMutedDesc = "শব্দসহ রিমাইন্ডার পেতে চ্যানেলটি সক্রিয় করুন এবং শব্দ চালু রাখুন।"
  override val notifWarningFixButton = "ঠিক করুন"
  override val notifChannelRemindersName = "কাজের রিমাইন্ডার"
  override val notifChannelRemindersDesc = "উচ্চ গুরুত্ব • শব্দ ও ভাইব্রেশন"
  override val notifStatusActive = "সক্রিয়"
  override val notifStatusMutedOrOff = "মিউট / বন্ধ"
  override val notifChannelSettingsButton = "চ্যানেল"
  override val notifTestButton = "টেস্ট নোটিফিকেশন"
  override val notifTestSentSuccess = "টেস্ট নোটিফিকেশন পাঠানো হয়েছে (শব্দ ও ভাইব্রেশনসহ)"
  override val notifTestBlockedError = "নোটিফিকেশন অনুমতি বন্ধ আছে — আগে অনুমতি চালু করুন"
  override val notifDndSilentTip = "টিপস: ফোন সাইলেন্ট, ভাইব্রেট বা Do Not Disturb (DND) মোডে থাকলে রিমাইন্ডারের শব্দ বাজবে না। সময়মতো নোটিফিকেশন শুনতে ভলিউম চালু রাখুন এবং DND সেটিংস দেখুন।"
  override val notifPermScreenTitle = "নোটিফিকেশন অনুমতি প্রয়োজন"
  override val notifPermScreenDesc = "আপনার কাজের রিমাইন্ডার ও ১০ মিনিট স্নুজ নোটিফিকেশন শব্দ ও ভাইব্রেশনসহ দেখাতে নোটিফিকেশন অনুমতি প্রয়োজন।"
  override val notifPermRationaleTitle = "রিমাইন্ডার নোটিফিকেশন চালু করবেন?"
  override val notifPermRationaleDesc = "আপনার নির্ধারিত কাজের সময় হলে ফোনে একটি সাধারণ নোটিফিকেশন (শব্দ ও ভাইব্রেশনসহ) পাঠানোর জন্য নোটিফিকেশন অনুমতি প্রয়োজন।"
  override val notifPermAllowButton = "অনুমতি দিন"
  override val notifPermOpenSettingsButton = "সেটিংস খুলুন"
  override val notifPermLaterButton = "পরে করব"
  override val notifBannerMissingTitle = "নোটিফিকেশন অনুমতি বন্ধ আছে"
  override val notifBannerMissingDesc = "নির্ধারিত কাজের রিমাইন্ডার নোটিফিকেশন পেতে অনুমতি চালু করুন।"

  override val spentRingCaption = "খরচ হয়েছে"
  override val todayShortLabel = "আজকের খরচ"
  override val budgetRemainingShortLabel = "বাজেটের বাকি"
  override val homeTodayPill = "আজ"
  override val homeMonthPill = "এই মাস"
  override val sectionApp = "অ্যাপ"
  override val sectionSecurity = "নিরাপত্তা"
  override val sectionData = "ডেটা"
  override val infoButtonCd = "বিস্তারিত তথ্য"
  override val autoBackupInfoTitle = "Google Drive অটো ব্যাকআপ"
  override val autoBackupInfoBody = "আপনার ব্যক্তিগত Google Drive appDataFolder-এ স্বয়ংক্রিয়ভাবে নিরাপদ ব্যাকআপ সংরক্ষিত থাকে। অন্য কোনো অ্যাপ বা ব্যক্তি এটি দেখতে পারে না।"
  override val biometricInfoTitle = "বায়োমেট্রিক আনলক"
  override val biometricInfoBody = "অ্যাপ খোলার সময় পিন টাইপ করার বদলে ফিঙ্গারপ্রিন্ট বা ফেস আনলক ব্যবহার করুন। এটি চালু করতে আগে ৪-সংখ্যার পিন সেট করতে হবে।"
  override val manageCategoriesShortTitle = "ক্যাটাগরি"
  override val hiddenCategoryBadge = "লুকানো"
  override val showCategoryCd = "ক্যাটাগরি দেখান"
  override val hideCategoryCd = "ক্যাটাগরি লুকান"
  override val dragReorderCd = "টেনে ক্রম পরিবর্তন করুন"
  override val newCategoryChipLabel = "+ নতুন"
  override val searchIconsPlaceholder = "আইকন খুঁজুন..."
  override val noIconsFound = "কোনো আইকন পাওয়া যায়নি"
  override val deleteCategoryHasExpensesMsg = "এই ক্যাটাগরিতে খরচ সংরক্ষিত আছে। মুছে ফেলার আগে সেগুলো কোন ক্যাটাগরিতে সরাতে চান তা বাছুন।"
  override val moveExpensesToLabel = "খরচগুলো যেখানে যাবে:"
  override val moveAndDeleteButton = "সরিয়ে মুছুন"
  override val monthlyPdfTitle = "মাসিক PDF"
  override val generatePdfDialogTitle = "মাসিক PDF রিপোর্ট"
  override val includeFullExpenseListLabel = "সব খরচের তালিকা যুক্ত করুন"
  override val generatePdfButton = "PDF তৈরি করুন"
  override val generatingPdfLabel = "PDF তৈরি হচ্ছে..."
  override val pdfReadyTitle = "PDF প্রস্তুত হয়েছে"
  override val sharePdfButton = "শেয়ার"
  override val openPdfButton = "খুলুন"
  override val saveToDownloadsButton = "ডাউনলোড"
  override val pdfSavedToDownloadsMsg = "Downloads ফোল্ডারে সেভ হয়েছে"
  override val pdfNoViewerError = "PDF খোলার মতো কোনো অ্যাপ পাওয়া যায়নি"
  override val pdfSaveFailedError = "PDF সেভ করা যায়নি"

  override val switchExpenseTab = "খরচ"
  override val switchIncomeTab = "আয়"
  override val newIncomeTitle = "নতুন আয় যোগ করুন"
  override val editIncomeTitle = "আয় সম্পাদনা করুন"
  override val incomeSourceLabel = "উৎসের নাম"
  override val incomeSourcePlaceholder = "যেমন: বেতন, ওভারটাইম, ব্যবসা"
  override val incomeSourceError = "উৎসের নাম লিখুন"
  override val saveIncomeButton = "আয় সেভ করুন"
  override val updateIncomeButton = "পরিবর্তন সেভ করুন"
  override val homeIncomeSavingsFormat = "এই মাসে আয় %1\$s · সঞ্চয় %2\$s"
  override val reportTabSummary = "রিপোর্ট"
  override val reportTabIncome = "আয়"
  override val monthlyIncomeLabel = "মাসিক আয়"
  override val monthlySavingsLabel = "সঞ্চয়"
  override val savingsPercentLabel = "সঞ্চয় হার"
  override val sixMonthIncomeExpenseTitle = "৬ মাসের আয় ও খরচ"
  override val incomeLegendLabel = "আয়"
  override val expenseLegendLabel = "খরচ"
  override val emptyMonthIncomeTitle = "এই মাসে কোনো আয় যোগ করা হয়নি"
  override val deleteIncomeTitle = "আয় মুছে ফেলবেন?"
  override val expenseCategoriesTab = "খরচ"
  override val incomeCategoriesTab = "আয়"
  override val countIncomes = "আয়"
  override val countRecurringRules = "পুনরাবৃত্ত"

  override val categoryBudgetLabel = "মাসিক বাজেট (ঐচ্ছিক)"
  override val categoryBudgetPlaceholder = "যেমন: ৫০০০"
  override val categoryBudgetClearButton = "বাজেট সরান"
  override val categoryBudgetEditCd = "ক্যাটাগরি বাজেট সেট করুন"
  override val categoryBudgetProgressTitle = "ক্যাটাগরি বাজেট"
  override val categoryBudgetSetHint = "বাজেট সেট করতে ট্যাপ করুন"
  override val categoryBudgetExceededSnackbar = "এই ক্যাটাগরির বাজেট পার হয়েছে"
  override val categoryBudgetAlertsTitle = "ক্যাটাগরি বাজেট অ্যালার্ট"
  override val homeMonthlyBudgetExceededWarning = "সতর্কতা: মাসিক বাজেট ১০০% ছাড়িয়েছে"

  override val recurringExpensesTitle = "পুনরাবৃত্ত খরচ"
  override val repeatMonthlySwitchLabel = "প্রতি মাসে পুনরাবৃত্ত করুন"
  override val autoCreatedBadge = "স্বয়ংক্রিয়"
  override val newRecurringTitle = "নতুন পুনরাবৃত্ত খরচ"
  override val editRecurringTitle = "পুনরাবৃত্ত খরচ সম্পাদনা"
  override val recurringFreqLabel = "পুনরাবৃত্তির ধরন"
  override val freqDaily = "প্রতিদিন"
  override val freqWeekly = "প্রতি সপ্তাহ"
  override val freqMonthly = "প্রতি মাস"
  override val freqYearly = "প্রতি বছর"
  override val recurringWeekdayLabel = "বার"
  override val recurringDayOfMonthLabel = "মাসের তারিখ"
  override val recurringMonthLabel = "মাস"
  override val recurringStartDateLabel = "শুরুর তারিখ"
  override val recurringEndDateLabel = "শেষ তারিখ (ঐচ্ছিক)"
  override val recurringNoEndDate = "শেষ তারিখ নেই"
  override val recurringRemindBeforeLabel = "আগে রিমাইন্ডার"
  override val remindSameDay = "দিনেই"
  override val remind1DayBefore = "১ দিন আগে"
  override val remind3DaysBefore = "৩ দিন আগে"
  override val recurringNextDuePrefix = "পরবর্তী:"
  override val recurringPausedBadge = "বিরতি"
  override val recurringEmptyTitle = "কোনো পুনরাবৃত্ত খরচ নেই"
  override val recurringEmptyDesc = "বাসা ভাড়া, বিল বা সাবস্ক্রিপশন যোগ করলে নির্ধারিত দিনে স্বয়ংক্রিয় খরচ যোগ হবে।"
  override val deleteRecurringTitle = "পুনরাবৃত্ত নিয়ম মুছে ফেলবেন?"
  override val deleteRecurringKeepPastButton = "শুধু নিয়ম মুছুন (আগের খরচ থাকবে)"
  override val deleteRecurringDeletePastButton = "নিয়ম ও স্বয়ংক্রিয় খরচ মুছুন"

  override val periodSetupTitle = "আপনার এই মাস কবে শুরু হয়েছে?"
  override val periodSetupStartDateLabel = "শুরুর তারিখ"
  override val periodSetupBudgetLabel = "এই মাসের বাজেট (৳)"
  override val periodSetupStartButton = "শুরু করুন"
  override val closePeriodButton = "মাস শেষ করুন"
  override val closePeriodSheetTitle = "মাস শেষ করুন"
  override val closePeriodDateLabel = "শেষ করার তারিখ"
  override val closePeriodNextBudgetLabel = "পরবর্তী মাসের বাজেট (৳)"
  override val closePeriodCarryOverToggle = "বাকি টাকা পরের মাসে যোগ করো"
  override val closePeriodCarryOverHintFormat = "জের হিসেবে যোগ হবে: %1\$s"
  override val closePeriodConfirmButton = "মাস শেষ ও নতুন শুরু করুন"
  override val periodClosedSuccessMsg = "মাস শেষ হয়েছে, নতুন মাস শুরু হলো"
  override val sectionPeriodTitle = "মাস"
  override val reopenLastPeriodButton = "শেষ মাস আবার চালু করো"
  override val reopenMergeConfirmTitle = "বর্তমান মাসের এন্ট্রি যোগ করবেন?"
  override val reopenMergeConfirmMsg = "চলমান মাসে ইতিমধ্যে %1\$sটি এন্ট্রি আছে। আগের মাস আবার চালু করলে এগুলো সেই মাসের সাথে যুক্ত হবে।"
  override val reopenMergeConfirmYes = "হ্যাঁ, যুক্ত করে চালু করুন"
  override val periodReopenedSuccessMsg = "আগের মাস আবার চালু হয়েছে"
  override val editPeriodDatesTitle = "মাসের তারিখ পরিবর্তন"
  override val periodEndDateLabel = "শেষ তারিখ"
  override val periodDatesUpdatedMsg = "মাসের তারিখ আপডেট হয়েছে"
  override val periodDatesInvalidError = "তারিখ সঠিক নয় (অন্য মাসের সাথে মিলে যাচ্ছে বা শুরু শেষের পরে)"
  override val expectedSalaryDayTitle = "সম্ভাব্য বেতনের তারিখ"
  override val expectedSalaryDayNotSet = "নির্ধারিত নয়"
  override val expectedSalaryDayDialogTitle = "সম্ভাব্য বেতনের দিন"
  override val expectedSalaryDayClear = "মুছে ফেলুন"
  override val expectedSalaryDayFormat = "প্রতি মাসের %1\$s তারিখ"
  override val periodHistoryTitle = "পূর্ববর্তী মাসসমূহ"
  override val countPeriods = "মাস"
  override val comparisonCardTitle = "তুলনা (আগের মাসের সাথে)"
  override val biggestIncreaseLabel = "সবচেয়ে বেড়েছে:"
  override val biggestDecreaseLabel = "সবচেয়ে কমেছে:"
  override val noPreviousPeriodForComparison = "তুলনার জন্য আগের কোনো মাস নেই"
  override val insightsCardTitle = "ইনসাইট"
  override val noEnoughDataForInsights = "ইনসাইট দেখাতে আরও কিছু এন্ট্রি যোগ করুন"
  override val searchScreenTitle = "খোঁজ ও ফিল্টার"
  override val searchIconCd = "খুঁজুন"
  override val searchFilterPeriodAll = "সব"
  override val searchFilterPeriodCurrent = "এই মাস"
  override val searchFilterPeriodPrevious = "আগের মাস"
  override val searchFilterPeriodCustom = "কাস্টম"
  override val searchFilterTypeAll = "সব"
  override val searchFilterTypeExpense = "খরচ"
  override val searchFilterTypeIncome = "আয়"
  override val searchFilterNeedAll = "সব"
  override val searchFilterNeedYes = "প্রয়োজনীয়"
  override val searchFilterNeedNo = "অপ্রয়োজনীয়"
  override val searchMinAmountLabel = "সর্বনিম্ন (৳)"
  override val searchMaxAmountLabel = "সর্বোচ্চ (৳)"
  override val searchSortDateDesc = "নতুন আগে"
  override val searchSortDateAsc = "পুরনো আগে"
  override val searchSortAmountDesc = "বেশি টাকা"
  override val searchSortAmountAsc = "কম টাকা"
  override val searchResetFiltersButton = "ফিল্টার রিসেট"
  override val searchTotalsBannerFormat = "%1\$sটি · খরচ %2\$s · আয় %3\$s · নিট %4\$s"
  override val yearlyReportTitle = "বার্ষিক রিপোর্ট"
  override val yearlyPdfButton = "বার্ষিক PDF"
  override val yearlyIncomeVsExpenseTitle = "গত ১২ মাসের আয়, খরচ ও সঞ্চয়"
  override val yearlyAvgSummaryTitle = "বার্ষিক মোট ও গড়"
  override val yearlyCategoryShareTitle = "ক্যাটাগরি অনুযায়ী বার্ষিক অংশ"
  override val yearlyEmptyTitle = "বার্ষিক রিপোর্টের জন্য এখনও ডেটা নেই"
  override val hideBalanceCd = "ব্যালেন্স লুকান / দেখুন"
  override val startWithBalanceHiddenTitle = "শুরুতে ব্যালেন্স লুকানো রাখুন"
  override val prevPeriodCd = "আগের মাস"
  override val nextPeriodCd = "পরবর্তী মাস"

  override val driveSectionShortTitle = "অটো ব্যাকআপ"
  override val driveBackupNotYet = "এখনো ব্যাকআপ নেওয়া হয়নি"
  override val driveLastBackupFormat = "শেষ ব্যাকআপ: %1\$s"
  override val driveRestoreFoundTitle = "Drive-এ ব্যাকআপ পাওয়া গেছে"
  override val driveRestoreFoundMsgFormat = "Drive-এ ব্যাকআপ পাওয়া গেছে (%1\$s)। রিস্টোর করবেন?"
  override val driveRestoreFoundYes = "রিস্টোর করুন"
  override val driveRestoreFoundNo = "পরে"
  override val driveSilentErrorMsg = "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
  override val receiptPhotosButton = "রসিদের ছবি"
  override val receiptPhotoCamera = "ক্যামেরা"
  override val receiptPhotoGallery = "গ্যালারি"
  override val receiptPhotoMaxLimitMsg = "প্রতি খরচে সর্বোচ্চ ৩টি ছবি যোগ করা যাবে"
  override val receiptPhotoViewerTitle = "রসিদের ছবি"
  override val receiptPhotoDeleteConfirmTitle = "ছবিটি মুছে ফেলবেন?"
  override val receiptPhotoDeleteConfirmMsg = "এই রসিদের ছবিটি স্থায়ীভাবে মুছে ফেলা হবে।"
  override val receiptPhotoShareCd = "ছবি শেয়ার করুন"
  override val backupWithPhotosToggle = "ছবিসহ ব্যাকআপ"
  override val includeReceiptPhotosPdfLabel = "রসিদের ছবি যুক্ত করুন"
  override val csvImportTitle = "CSV ইমপোর্ট"
  override val csvPickFileButton = "CSV ফাইল বাছুন"
  override val csvColumnMappingTitle = "কলাম ম্যাপ করুন"
  override val csvDateFormatLabel = "তারিখের ধরন"
  override val csvCreateMissingCategoriesToggle = "নতুন ক্যাটাগরি তৈরি করুন"
  override val csvDefaultCategoryLabel = "অজানা হলে ক্যাটাগরি"
  override val csvParseBengaliDigitsToggle = "বাংলা অঙ্ক ও ৳ চিহ্ন ধরুন"
  override val csvSkipDuplicatesToggle = "ডুপ্লিকেট বাদ দিন"
  override val csvPreviewTitle = "প্রিভিউ (প্রথম ২০টি)"
  override val csvImportButton = "ইমপোর্ট করুন"
  override val csvUndoLastImportButton = "শেষ ইমপোর্ট বাতিল"
  override val csvImportResultFormat = "%1\$sটি যোগ হয়েছে, %2\$sটি বাদ"
  override val csvUndoneFormat = "%1\$sটি ইমপোর্ট করা এন্ট্রি মুছে ফেলা হয়েছে"
  override val csvNoValidRowsError = "ইমপোর্ট করার মতো কোনো সঠিক সারি নেই"
  override val csvImportingLabel = "ইমপোর্ট হচ্ছে..."

  override val includeAmarTakaPdfLabel = "ওয়ালেট ও ধার-দেনার সারাংশ"
  override val amarTakaTitle = "আমার টাকা"
  override val amarTakaSubtitle = "ওয়ালেট, সঞ্চয় লক্ষ্য, ধার-দেনা ও দোকান বাকি"
  override val walletsCardTitle = "ওয়ালেট"
  override val savingsGoalsCardTitle = "সঞ্চয় লক্ষ্য"
  override val debtsCardTitle = "ধার-দেনা"
  override val totalWalletBalanceLabel = "মোট ব্যালেন্স"
  override val activeGoalsSummaryFormat = "%1\$sটি সক্রিয় লক্ষ্য · জমেছে %2\$s"
  override val debtsHubSummaryFormat = "পাব %1\$s · দিতে হবে %2\$s"
  override val walletChipLabel = "ওয়ালেট"
  override val addWalletButton = "নতুন ওয়ালেট"
  override val newWalletTitle = "নতুন ওয়ালেট যোগ করুন"
  override val editWalletTitle = "ওয়ালেট সম্পাদনা"
  override val walletNameLabel = "ওয়ালেটের নাম *"
  override val walletNamePlaceholder = "যেমন: বিকাশ, ডাচ-বাংলা, মানিব্যাগ"
  override val walletNameError = "ওয়ালেটের নাম লিখুন"
  override val walletTypeLabel = "ধরন"
  override val openingBalanceLabel = "শুরুর ব্যালেন্স (৳)"
  override val lowBalanceAlertLabel = "কম ব্যালেন্স অ্যালার্ট"
  override val lowBalanceThresholdLabel = "সর্বনিম্ন সীমা (৳)"
  override val archiveWalletAction = "আর্কাইভ করুন"
  override val unarchiveWalletAction = "সক্রিয় করুন"
  override val cannotArchiveLastWalletMsg = "অন্তত একটি সক্রিয় ওয়ালেট রাখতে হবে"
  override val archivedWalletsHeading = "আর্কাইভ করা ওয়ালেট"
  override val transferMoneyButton = "ট্রান্সফার"
  override val transferSheetTitle = "ওয়ালেট ট্রান্সফার"
  override val transferFromLabel = "কোন ওয়ালেট থেকে"
  override val transferToLabel = "কোন ওয়ালেটে"
  override val transferFeeLabel = "চার্জ / ফি (ঐচ্ছিক, ৳)"
  override val transferSameWalletError = "দুটি আলাদা ওয়ালেট নির্বাচন করুন"
  override val walletLedgerTitle = "লেনদেনের বিবরণ"
  override val walletLedgerEmpty = "এই ওয়ালেটে এখনও কোনো লেনদেন নেই"
  override val walletPeriodIncomeLabel = "এই মাসে আয়"
  override val walletPeriodExpenseLabel = "এই মাসে খরচ"
  override val addGoalButton = "নতুন লক্ষ্য"
  override val newGoalTitle = "নতুন সঞ্চয় লক্ষ্য"
  override val editGoalTitle = "সঞ্চয় লক্ষ্য সম্পাদনা"
  override val goalNameLabel = "লক্ষ্যের নাম *"
  override val goalNamePlaceholder = "যেমন: জরুরি তহবিল, ল্যাপটপ, ভ্রমণ"
  override val goalNameError = "লক্ষ্যের নাম লিখুন"
  override val goalTargetAmountLabel = "মোট লক্ষ্য (৳) *"
  override val goalStartingAmountLabel = "শুরুর জমা (ঐচ্ছিক, ৳)"
  override val goalTargetDateLabel = "টার্গেট তারিখ (ঐচ্ছিক)"
  override val goalNoTargetDate = "তারিখ নির্ধারিত নয়"
  override val goalMonthlyReminderToggle = "মাসিক জমার রিমাইন্ডার"
  override val goalReminderDayLabel = "মাসের কত তারিখ"
  override val goalDepositButton = "জমা দিন"
  override val goalWithdrawButton = "তুলুন"
  override val goalDepositTitle = "লক্ষ্যে টাকা জমা দিন"
  override val goalWithdrawTitle = "লক্ষ্য থেকে টাকা তুলুন"
  override val goalHistoryButton = "ইতিহাস"
  override val goalHistoryTitle = "জমা ও তোলার ইতিহাস"
  override val goalCompletedCongratsBadge = "লক্ষ্য পূরণ হয়েছে!"
  override val goalMarkCompletedAction = "সম্পন্ন করুন"
  override val goalReopenAction = "আবার চালু করুন"
  override val goalArchiveAction = "আর্কাইভ"
  override val goalUnarchiveAction = "আর্কাইভ সরান"
  override val goalSavedLabel = "জমেছে"
  override val goalRemainingLabel = "বাকি"
  override val goalsEmptyTitle = "কোনো সঞ্চয় লক্ষ্য নেই"
  override val goalsEmptyDesc = "লক্ষ্য তৈরি করে নিয়মিত টাকা জমানোর হিসাব রাখুন।"
  override val goalCompletedSectionTitle = "সম্পন্ন ও আর্কাইভ"
  override val addDebtButton = "নতুন হিসাব"
  override val newDebtTitle = "নতুন ধার-দেনার হিসাব"
  override val editDebtTitle = "হিসাব সম্পাদনা"
  override val debtTypeLent = "আমি দিয়েছি"
  override val debtTypeBorrowed = "আমি নিয়েছি"
  override val debtReceivableTotalLabel = "পাব"
  override val debtPayableTotalLabel = "দিতে হবে"
  override val debtPersonNameLabel = "ব্যক্তির নাম *"
  override val debtPersonNamePlaceholder = "যেমন: রহিম, করিম ভাই"
  override val debtPersonNameError = "ব্যক্তির নাম লিখুন"
  override val debtDueDateLabel = "ফেরত দেওয়ার তারিখ (ঐচ্ছিক)"
  override val debtNoDueDate = "তারিখ নির্ধারিত নয়"
  override val debtFilterAll = "সব"
  override val debtFilterDue = "বকেয়া"
  override val debtFilterSettled = "নিষ্পত্তি হয়েছে"
  override val debtSearchPlaceholder = "ব্যক্তির নাম খুঁজুন..."
  override val debtAddRepaymentButton = "পরিশোধ"
  override val debtRepaymentTitle = "আংশিক বা সম্পূর্ণ পরিশোধ"
  override val debtPaidLabel = "পরিশোধিত"
  override val debtRemainingLabel = "বাকি"
  override val debtSettledBadge = "নিষ্পত্তি"
  override val debtShareSummaryCd = "হিসাব শেয়ার করুন"
  override val debtsEmptyTitle = "কোনো ধার-দেনার হিসাব নেই"
  override val debtsEmptyDesc = "কাউকে টাকা দিলে বা কারও কাছ থেকে নিলে এখানে লিখে রাখুন।"
  override val debtPaymentsHistoryTitle = "পরিশোধের ইতিহাস"
  override val periodSavingsLabel = "লক্ষ্যে সঞ্চয়"

  override val shopCreditCardTitle = "দোকান বাকি"
  override val shopTotalOwedBannerFormat = "মোট বাকি %1\$s"
  override val shopsSearchPlaceholder = "দোকানের নাম বা ধরন খুঁজুন..."
  override val shopsEmptyTitle = "কোনো দোকানের বাকি খাতা নেই"
  override val shopsEmptyDesc = "পাড়ার মুদি, ফার্মেসি বা সবজি দোকান যোগ করে বাকির হিসাব রাখুন।"
  override val addShopButton = "নতুন দোকান"
  override val newShopTitle = "নতুন দোকান যোগ করুন"
  override val editShopTitle = "দোকানের তথ্য সম্পাদনা"
  override val shopNameLabel = "দোকানের নাম *"
  override val shopNamePlaceholder = "যেমন: রহিম স্টোর, করিম ফার্মেসি"
  override val shopNameError = "দোকানের নাম লিখুন"
  override val shopTypeLabel = "দোকানের ধরন"
  override val shopPhoneLabel = "ফোন নম্বর (ঐচ্ছিক)"
  override val shopCreditLimitLabel = "বাকির সীমা (ঐচ্ছিক, ৳)"
  override val shopDueDateLabel = "শোধের তারিখ (ঐচ্ছিক)"
  override val shopNoDueDate = "তারিখ নির্ধারিত নয়"
  override val shopNotesLabel = "নোট (ঐচ্ছিক)"
  override val archivedShopsHeading = "আর্কাইভ করা দোকান"
  override val archiveShopAction = "আর্কাইভ"
  override val unarchiveShopAction = "সক্রিয় করুন"
  override val deleteShopConfirmTitle = "দোকানটি মুছে ফেলবেন?"
  override val deleteShopConfirmMsg = "এই দোকানের সব বাকি কেনা ও পরিশোধের হিসাব মুছে যাবে।"
  override val shopOwedLabel = "বাকি"
  override val shopPurchasedThisPeriodLabel = "এই মাসে কেনা"
  override val shopTotalPaidLabel = "মোট পরিশোধ"
  override val shopPurchaseCountLabel = "বাকি কেনা"
  override val shopTimelineTitle = "কেনা ও পরিশোধের তালিকা"
  override val shopTimelineEmpty = "এই দোকানে এখনও কোনো বাকি কেনা বা পরিশোধ নেই"
  override val payShopCreditButton = "পরিশোধ করুন"
  override val sendShopStatementButton = "হিসাব পাঠান"
  override val shareShopTextOption = "টেক্সট মেসেজে পাঠান"
  override val shareShopPdfOption = "PDF হিসাব তৈরি ও শেয়ার"
  override val shopPaymentSheetTitle = "দোকানের বাকি পরিশোধ"
  override val shopPaymentOverpayErrorFormat = "মোট বাকি %1\$s-এর বেশি পরিশোধ করা যাবে না"
  override val onCreditSwitchLabel = "বাকিতে"
  override val onCreditBadgeLabel = "বাকি"
  override val shopPickerLabel = "দোকান বাছাই করুন *"
  override val newShopInlineButton = "+ নতুন দোকান"
  override val creditShopRequiredError = "বাকিতে খরচের জন্য একটি দোকান বাছুন"
  override val creditItemsSectionLabel = "জিনিসের তালিকা (ঐচ্ছিক)"
  override val addCreditItemRowLabel = "+ জিনিস যোগ করুন"
  override val creditItemNamePlaceholder = "যেমন: চাল, ডাল, তেল"
  override val creditItemQtyLabel = "পরিমাণ"
  override val creditItemUnitPriceLabel = "দর (৳)"
  override val payShopsAfterSalaryTitle = "বেতনের পর শোধ করুন"
  override val payShopsAfterSalarySubtitle = "যেসব দোকানে বাকি আছে, একসাথে পরিশোধ করুন"
  override val payShopsConfirmButton = "সব নির্বাচিত পরিশোধ করুন"
  override val payShopsNoneSelectedError = "অন্তত একটি দোকানের পরিমাণ লিখুন"
  override val periodCreditCashSplitFormat = "বাকিতে কেনা %1\$s, নগদে %2\$s"
  override val periodShopOwedSectionTitle = "দোকান বাকি"
}

object EnglishStrings : AppStrings {
  override val appName = "KhorochKhata"
  override val navHome = "Home"
  override val navShopping = "Shopping"
  override val navTasks = "Tasks"
  override val navReport = "Report"
  override val navSettings = "Settings"
  override val titleHome = "KhorochKhata"
  override val titleShopping = "Shopping List"
  override val titleTasks = "To-do List"
  override val titleReport = "Monthly Report"
  override val titleSettings = "Settings & Security"
  override val offlineBadge = "Offline"
  override val offlineFullTitle = "100% Offline Local Storage"
  override val offlineFullDesc = "All your expenses, shopping items, and budgets are stored locally on your device and work without internet."
  override val todayTotalLabel = "Today's Total Spending"
  override val entriesCountSuffix = " entries"
  override val neededLabel = "Needed"
  override val unneededLabel = "Not Needed"
  override val todayExpensesTab = "Today"
  override val monthAllTab = "All Month"
  override val todayExpensesHeading = "Today's Expenses"
  override val monthExpensesSuffix = " Expenses"
  override val monthlyTotalPrefix = "Month Total:"
  override val allCategoriesChip = "All"
  override val searchPlaceholder = "Search (expense name, place, note)..."
  override val clearSearchCd = "Clear search"
  override val noSearchResultsTitle = "No matching expenses found"
  override val noSearchResultsTip = "Try another expense name, place, or category keyword."
  override val emptyTodayTitle = "No expenses logged today"
  override val emptyMonthTitle = "No expenses found for this month"
  override val emptyExpensesTip = "Tap the large + button below to record an expense in seconds."
  override val addExpenseButton = "Add Expense"
  override val addExpenseCd = "Add new expense"
  override val newExpenseTitle = "Add New Expense"
  override val editExpenseTitle = "Edit Expense"
  override val amountLabel = "Amount (৳)"
  override val amountPlaceholder = "e.g. 250"
  override val amountError = "Enter a valid amount greater than 0"
  override val selectCategoryFirstHint = "Select a category first"
  override val categoryError = "Please select a category"
  override val expenseItemNameLabel = "Expense name"
  override val expenseItemNameError = "Please enter an expense name"
  override val suggestionsLabel = "Suggestions:"
  override val expenseTypeLabel = "Necessity"
  override val categoryLabel = "Category"
  override val placeLabel = "Place / Shop Name"
  override val placePlaceholder = "e.g. Swapno, Bazaar, Rickshaw"
  override val noteLabel = "Note (Optional)"
  override val notePlaceholder = "Extra details..."
  override val datePrefix = "Date:"
  override val todayChip = "Today"
  override val yesterdayChip = "Yesterday"
  override val pickDateButton = "Pick Date"
  override val saveExpenseButton = "Save Expense"
  override val updateExpenseButton = "Save Changes"
  override val doneKeyboardButton = "Done"
  override val discardDialogTitle = "Discard changes?"
  override val discardDialogMessage = "Your entered details are not saved yet. Leaving now will discard them."
  override val discardConfirmYes = "Discard"
  override val discardConfirmNo = "Keep Editing"
  override val okAction = "OK"
  override val cancelAction = "Cancel"
  override val saveAction = "Save"
  override val editAction = "Edit"
  override val deleteAction = "Delete"
  override val confirmDeleteButton = "Delete"
  override val deleteExpenseTitle = "Delete Expense?"
  override val deleteExpenseWarningSuffix = "will be permanently removed."
  override val prevMonthCd = "Previous month"
  override val nextMonthCd = "Next month"
  override val monthlyBudgetPrefix = "Monthly Budget"
  override val remainingLabel = "Remaining:"
  override val overBudgetLabel = "Over budget:"
  override val budgetNotSet = "No budget limit set yet"
  override val setBudgetShort = "Set Budget"
  override val editBudgetShort = "Edit"
  override val budgetWarning80 = "Warning! You have spent over 80% of your monthly budget."
  override val budgetExceeded = "Alert! You have exceeded this month's budget limit!"
  override val budgetDialogTitleSuffix = " Budget"
  override val budgetDialogDesc = "Set a monthly spending limit. You will see a warning once spending reaches 80%."
  override val budgetLimitLabel = "Monthly Budget (৳)"
  override val budgetLimitPlaceholder = "e.g. 20000"
  override val neededVsUnneededTitle = "Needed vs Not Needed"
  override val categorySpendingTitle = "Spending by Category"
  override val noChartData = "No expenses this month to display in chart."
  override val totalSpentLabel = "Total Spent"
  override val topPurchasedItemsTitle = "Top Expenses by Name"
  override val noPurchasedItemsData = "No expense names recorded this month yet."
  override val placeTopSpendingTitle = "Top Spending by Place / Shop"
  override val noPlaceData = "No place data recorded yet."
  override val timesSuffix = "times"
  override val unspecifiedPlace = "Unspecified Place"
  override val dailyChartTitle = "Daily Spending Chart"
  override val avgPrefix = "Avg:"
  override val noDailyData = "No daily expenses this month."
  override val reportMonthTotalSuffix = " Total Spent"
  override val dailyAvgLabel = "Daily Average"
  override val totalEntriesLabel = "Total Entries"
  override val shoppingTitle = "Shopping List"
  override val pendingCountLabel = "Pending:"
  override val estimatedLabel = "Est:"
  override val addShoppingItemButton = "Add Shopping Item"
  override val fabAddItemLabel = "Add Item"
  override val shoppingTip = "Tip: Tick an item (✓) when bought — it automatically converts into today's expense!"
  override val emptyShoppingTitle = "Shopping list is empty"
  override val emptyShoppingDesc = "Add items with estimated prices before heading out to shop."
  override val boughtSectionLabel = "Bought"
  override val clearAllBought = "Clear Bought"
  override val addedToExpenseBadge = "Added to Expense"
  override val markBoughtCd = "Mark as bought"
  override val markUnboughtCd = "Bought"
  override val addShoppingDialogTitle = "Add Shopping Item"
  override val editShoppingDialogTitle = "Edit Item"
  override val itemNameLabel = "Item Name"
  override val itemNamePlaceholder = "e.g. Rice 5kg, Milk, Medicine"
  override val estimatedPriceLabel = "Estimated Price (৳)"
  override val estimatedPricePlaceholder = "e.g. 350"
  override val shopOptionalLabel = "Shop / Market (Optional)"
  override val shopOptionalPlaceholder = "e.g. Local Market"
  override val clearBoughtDialogTitle = "Clear Bought Items?"
  override val clearBoughtDialogMsg = "All checked-off items will be removed from your shopping list (already logged expenses will remain)."
  override val autoBackupTitle = "Auto Backup (Google Drive)"
  override val autoBackupDesc = "Automatically store a single JSON backup in your private Google Drive appDataFolder"
  override val signInGoogleButton = "Sign in with Google"
  override val signedInAsPrefix = "Connected:"
  override val signOutGoogleButton = "Sign Out"
  override val backupFrequencyLabel = "Auto Backup Frequency"
  override val freqEveryDay = "Every day"
  override val freqEvery3Days = "Every 3 days"
  override val freqEvery7Days = "Every 7 days"
  override val freqOff = "Off"
  override val backupToDriveNowButton = "Backup to Drive Now"
  override val restoreFromDriveButton = "Restore from Google Drive"
  override val restoreFromDriveConfirmTitle = "Restore from Google Drive?"
  override val lastBackupLabelPrefix = "Last backup:"
  override val backupAndRestoreTitle = "Manual Backup & Restore"
  override val backupAndRestoreDesc = "Export all expenses, shopping list, and budgets as JSON"
  override val lastBackupDateLabel = "Last Backup Date"
  override val noBackupYet = "No backup taken yet"
  override val todayText = "Today"
  override val oneDayAgoText = "1 day ago"
  override val daysAgoSuffix = "days ago"
  override val countExpenses = "Expenses"
  override val countShopping = "Shopping"
  override val countBudgets = "Budgets"
  override val backupButtonLabel = "Backup Data (JSON)"
  override val restoreButtonLabel = "Restore Data"
  override val backupFileNamePrefix = "File name:"
  override val restoreConfirmTitle = "Restore from Backup?"
  override val restoreConfirmBodyIntro = "Restoring will replace all current data with the contents of this backup:"
  override val restoreBackupDatePrefix = "Backup date:"
  override val restoreConfirmQuestion = "Are you sure you want to continue?"
  override val restoreConfirmYes = "Yes, Restore"
  override val appearanceTitle = "Appearance"
  override val darkModeTitle = "Dark Mode"
  override val darkModeOnDesc = "Dark theme is currently active"
  override val darkModeOffDesc = "Light theme is currently active"
  override val languageTitle = "App Language / ভাষা"
  override val languageDesc = "Choose your preferred display language"
  override val securityTitle = "App Lock & Security"
  override val securityDesc = "Protect your personal expenses with a 4-digit PIN or biometric unlock"
  override val pinLockActive = "4-digit PIN lock is enabled"
  override val pinLockInactive = "App lock is turned off"
  override val setPinButton = "Set 4-Digit PIN"
  override val changePinButton = "Change PIN"
  override val removePinButton = "Disable PIN Lock"
  override val biometricUnlockTitle = "Biometric Unlock (Fingerprint / Face)"
  override val biometricAvailableDesc = "Unlock quickly with your fingerprint or face on launch"
  override val biometricUnavailableDesc = "No biometric sensor or credential enrolled on this device"
  override val biometricNeedsPinDesc = "Set a 4-digit PIN first to enable biometric unlock"
  override val lockNowButton = "Lock App Now"
  override val lockScreenTitle = "KhorochKhata Locked"
  override val lockScreenSubtitle = "Enter your 4-digit PIN to unlock"
  override val wrongPinError = "Incorrect PIN! Please try again"
  override val unlockWithBiometric = "Unlock with Biometric"
  override val biometricPromptTitle = "Unlock KhorochKhata"
  override val biometricPromptSubtitle = "Verify your identity to access your expenses"
  override val biometricPromptCancel = "Use PIN"
  override val pinSetupEnterTitle = "Enter New 4-Digit PIN"
  override val pinSetupConfirmTitle = "Confirm Your 4-Digit PIN"
  override val pinVerifyCurrentTitle = "Enter Current 4-Digit PIN"
  override val pinRemoveVerifyTitle = "Enter Current PIN to Disable Lock"
  override val pinMismatchError = "PINs do not match! Please try again"
  override val pinDigitsHint = "Enter 4 digits"
  override val toggleThemeCd = "Toggle Light or Dark mode"
  override val toggleLanguageCd = "Switch language (বাংলা / English)"
  override val profileTitle = "Profile"
  override val openProfileCd = "Open Profile"
  override val editPhotoCd = "Edit profile photo"
  override val changePhotoAction = "Choose Photo from Gallery"
  override val removePhotoAction = "Remove Custom Photo"
  override val photoOptionsTitle = "Profile Photo"
  override val welcomeNameTitle = "আপনার নাম কী?"
  override val welcomeNameSubtitle = "Enter your name to personalize your expense tracker and home greeting."
  override val nameLabel = "Your Name"
  override val namePlaceholder = "e.g. Piash Hossain"
  override val nameRequiredError = "Please enter your name"
  override val continueAction = "Continue"
  override val homeGreetingPrefix = "Assalamu Alaikum,"
  override val defaultBudgetLabel = "Default Monthly Budget (৳)"
  override val defaultBudgetPlaceholder = "e.g. 20000"
  override val defaultBudgetHelper = "Automatically linked to your Home & Report budget card for each month."
  override val monthQuickSummaryTitle = "This Month's Quick Summary"
  override val googleAccountSectionTitle = "Google Account & Auto Backup"
  override val autoBackupStatusActive = "Auto backup enabled"
  override val autoBackupStatusOff = "Auto backup turned off"
  override val appearanceAndLanguageTitle = "Appearance & Language"
  override val securityAndDataLinksTitle = "Security & Data"
  override val pinAndBiometricLinkTitle = "PIN Lock & Biometric Settings"
  override val pinAndBiometricLinkDesc = "Manage your 4-digit PIN and fingerprint/face unlock"
  override val manualBackupLinkTitle = "Manual Backup & Restore"
  override val manualBackupLinkDesc = "Export or restore full JSON backup files"
  override val exportCsvButton = "Export to CSV"
  override val exportCsvDesc = "Save all your expenses as a spreadsheet-ready CSV file"
  override val deleteAllDataButton = "Delete All Data"
  override val deleteAllConfirm1Title = "Delete all app data?"
  override val deleteAllConfirm1Msg = "This will erase all expenses, shopping list items, budgets, profile info, and PIN settings."
  override val deleteAllConfirm2Title = "Final Confirmation"
  override val deleteAllConfirm2Msg = "This action cannot be undone unless you have a backup. Are you completely sure you want to delete everything?"
  override val deleteAllConfirmContinueButton = "Yes, Continue"
  override val deleteAllConfirmFinalButton = "Permanently Delete All"
  override val profileUpdatedToast = "Profile saved"
  override val backCd = "Back"
  override val pieRangeThisMonth = "This Month"
  override val pieRangeThisWeek = "This Week"
  override val pieRangeLast7Days = "Last 7 Days"
  override val pieRangeLast30Days = "Last 30 Days"
  override val pieRangeCustom = "Custom"
  override val pieCustomRangeDialogTitle = "Select Date Range"
  override val pieNoExpensesInRange = "No expenses in the selected date range."
  override val pieVsPrevPeriodUpSuffix = "higher vs prior"
  override val pieVsPrevPeriodDownSuffix = "lower vs prior"
  override val pieVsPrevPeriodSame = "Same as prior period"
  override val pieEntriesCountLabel = "entries"
  override val countTodos = "To-dos"
  override val todoFilterAll = "All"
  override val todoFilterToday = "Today"
  override val todoFilterUpcoming = "Upcoming"
  override val todoFilterCompleted = "Completed"
  override val todoSortByDateAsc = "Date (Earliest)"
  override val todoSortByDateDesc = "Date (Latest)"
  override val todoCompletedSectionTitle = "Completed"
  override val todoRemindersHeader = "Overdue & Today's Reminders"
  override val todoOverdueBadge = "Overdue"
  override val todoTodayBadge = "Today"
  override val todoOfflineSavedHint = "Offline • Reminder Notifications"
  override val todoAddButton = "New Task"
  override val todoEmptyTitle = "No tasks yet"
  override val todoEmptyDesc = "Add a to-do task and optionally pick a date and time for a reminder."
  override val todoEmptyFilteredTitle = "No tasks in this filter"
  override val todoEmptyFilteredDesc = "Switch filter or add a new to-do task."
  override val todoTitleLabel = "Task title"
  override val todoTitleError = "Please enter a task title"
  override val todoNoteLabel = "Note (Optional)"
  override val todoNotePlaceholder = "Add a short note..."
  override val todoReminderButtonCd = "Set or edit reminder"
  override val todoReminderDialogTitle = "Set Reminder"
  override val todoReminderDateLabel = "Date"
  override val todoReminderTimeLabel = "Time"
  override val todoReminderRepeatLabel = "Repeat"
  override val todoClearReminderButton = "Remove Reminder"
  override val todoSaveReminderButton = "Save Reminder"
  override val todoMarkDoneCd = "Mark done"
  override val todoDeletedMsg = "Task deleted"
  override val undoAction = "Undo"
  override val todoEditTitle = "Edit Task"
  override val todoNewTitle = "New Task"
  override val manageCategoriesTitle = "Expense Categories"
  override val manageCategoriesDesc = "Create your own categories or customize existing ones"
  override val addCategoryButton = "Add Custom Category"
  override val editCategoryTitle = "Edit Category"
  override val newCategoryTitle = "Create Custom Category"
  override val categoryNameInputLabel = "Category Name *"
  override val categoryNameInputPlaceholder = "e.g. Education, Hobby, Gifts"
  override val categoryNameError = "Please enter a category name"
  override val categoryPlaceLabelInput = "Place / Institution Label (Optional)"
  override val categoryPlaceLabelPlaceholder = "e.g. School / Coaching, Shop"
  override val categoryExampleInputLabel = "Example Hint (Optional)"
  override val categoryExamplePlaceholder = "e.g. Books, notebook, tuition fee"
  override val categoryIconLabel = "Choose Icon"
  override val categoryColorLabel = "Choose Color"
  override val customCategoryBadge = "Custom"
  override val editedBuiltInBadge = "Edited"
  override val resetToDefaultButton = "Reset"
  override val deleteCategoryTitle = "Delete Category?"
  override val deleteCategoryConfirmMsg = "Deleting this category will safely move any linked expenses to 'Other'."
  override val draftRestoredLabel = "Draft restored"
  override val clearFormButton = "Clear"
  override val clearDraftConfirmTitle = "Clear all fields?"
  override val clearDraftConfirmMessage = "All entered fields and the saved draft will be cleared."
  override val clearDraftConfirmYes = "Clear"
  override val closeSheetCd = "Close"
  override val loadMoreButton = "Show more"
  override val loadingAppText = "Loading..."
  override val unexpectedErrorMsg = "Something went wrong. Please try again."

  override val notifSettingsTitle = "Notification Settings"
  override val notifSettingsDesc = "Manage sound, vibration, and system channels for task reminders"
  override val notifWarningAppDisabledTitle = "Notifications are disabled"
  override val notifWarningAppDisabledDesc = "Enable notification permission to receive task reminders."
  override val notifWarningChannelMutedTitle = "A notification channel is muted or off"
  override val notifWarningChannelMutedDesc = "Turn on sound and importance for the muted channel so reminder notifications work."
  override val notifWarningFixButton = "Fix Now"
  override val notifChannelRemindersName = "Task Reminders"
  override val notifChannelRemindersDesc = "High importance • Sound & vibration"
  override val notifStatusActive = "Active"
  override val notifStatusMutedOrOff = "Muted / Off"
  override val notifChannelSettingsButton = "Settings"
  override val notifTestButton = "Test Notification"
  override val notifTestSentSuccess = "Test notification sent with sound & vibration"
  override val notifTestBlockedError = "Notifications are blocked — allow permission first"
  override val notifDndSilentTip = "Tip: If your phone is in Silent, Vibrate, or Do Not Disturb (DND) mode, reminder sounds will not play. Keep notification volume on and check DND settings."
  override val notifPermScreenTitle = "Notification Permission Needed"
  override val notifPermScreenDesc = "Allow notifications so your task reminders and 10-minute snooze notifications appear with sound and vibration."
  override val notifPermRationaleTitle = "Allow Task Reminder Notifications?"
  override val notifPermRationaleDesc = "We need notification permission to send a simple notification (with sound and vibration) when your scheduled task reminder is due."
  override val notifPermAllowButton = "Allow"
  override val notifPermOpenSettingsButton = "Open Settings"
  override val notifPermLaterButton = "Later"
  override val notifBannerMissingTitle = "Notifications are off"
  override val notifBannerMissingDesc = "Enable notification permission so scheduled reminders can notify you."

  override val spentRingCaption = "spent"
  override val todayShortLabel = "Today's spending"
  override val budgetRemainingShortLabel = "Budget left"
  override val homeTodayPill = "Today"
  override val homeMonthPill = "This Month"
  override val sectionApp = "App"
  override val sectionSecurity = "Security"
  override val sectionData = "Data"
  override val infoButtonCd = "More information"
  override val autoBackupInfoTitle = "Google Drive Auto Backup"
  override val autoBackupInfoBody = "Automatically saves encrypted backups in your private Google Drive appDataFolder, accessible only by this app."
  override val biometricInfoTitle = "Biometric Unlock"
  override val biometricInfoBody = "Use your fingerprint or face to unlock KhorochKhata quickly. Set a 4-digit PIN first before enabling biometric unlock."
  override val manageCategoriesShortTitle = "Categories"
  override val hiddenCategoryBadge = "Hidden"
  override val showCategoryCd = "Show category"
  override val hideCategoryCd = "Hide category"
  override val dragReorderCd = "Drag to reorder"
  override val newCategoryChipLabel = "+ New"
  override val searchIconsPlaceholder = "Search icons..."
  override val noIconsFound = "No matching icons"
  override val deleteCategoryHasExpensesMsg = "This category has linked expenses. Choose which category to move them to before deleting."
  override val moveExpensesToLabel = "Move expenses to:"
  override val moveAndDeleteButton = "Move & Delete"
  override val monthlyPdfTitle = "Monthly PDF"
  override val generatePdfDialogTitle = "Monthly PDF Report"
  override val includeFullExpenseListLabel = "Include full expense list"
  override val generatePdfButton = "Generate PDF"
  override val generatingPdfLabel = "Generating PDF..."
  override val pdfReadyTitle = "PDF Ready"
  override val sharePdfButton = "Share"
  override val openPdfButton = "Open"
  override val saveToDownloadsButton = "Download"
  override val pdfSavedToDownloadsMsg = "Saved to Downloads"
  override val pdfNoViewerError = "No PDF viewer app installed"
  override val pdfSaveFailedError = "Could not save PDF"

  override val switchExpenseTab = "Expense"
  override val switchIncomeTab = "Income"
  override val newIncomeTitle = "Add New Income"
  override val editIncomeTitle = "Edit Income"
  override val incomeSourceLabel = "Source name"
  override val incomeSourcePlaceholder = "e.g. Salary, Overtime, Business"
  override val incomeSourceError = "Please enter an income source"
  override val saveIncomeButton = "Save Income"
  override val updateIncomeButton = "Save Changes"
  override val homeIncomeSavingsFormat = "This month income %1\$s · Savings %2\$s"
  override val reportTabSummary = "Report"
  override val reportTabIncome = "Income"
  override val monthlyIncomeLabel = "Monthly Income"
  override val monthlySavingsLabel = "Savings"
  override val savingsPercentLabel = "Savings Rate"
  override val sixMonthIncomeExpenseTitle = "6-Month Income vs Expenses"
  override val incomeLegendLabel = "Income"
  override val expenseLegendLabel = "Expenses"
  override val emptyMonthIncomeTitle = "No income recorded for this month"
  override val deleteIncomeTitle = "Delete Income?"
  override val expenseCategoriesTab = "Expense"
  override val incomeCategoriesTab = "Income"
  override val countIncomes = "Income"
  override val countRecurringRules = "Recurring"

  override val categoryBudgetLabel = "Monthly Budget (Optional)"
  override val categoryBudgetPlaceholder = "e.g. 5000"
  override val categoryBudgetClearButton = "Remove Budget"
  override val categoryBudgetEditCd = "Set category budget"
  override val categoryBudgetProgressTitle = "Category Budgets"
  override val categoryBudgetSetHint = "Tap to set budget"
  override val categoryBudgetExceededSnackbar = "Category budget exceeded"
  override val categoryBudgetAlertsTitle = "Category budget alerts"
  override val homeMonthlyBudgetExceededWarning = "Warning: Monthly budget exceeded 100%"

  override val recurringExpensesTitle = "Recurring Expenses"
  override val repeatMonthlySwitchLabel = "Repeat every month"
  override val autoCreatedBadge = "Auto"
  override val newRecurringTitle = "New Recurring Expense"
  override val editRecurringTitle = "Edit Recurring Expense"
  override val recurringFreqLabel = "Frequency"
  override val freqDaily = "Daily"
  override val freqWeekly = "Weekly"
  override val freqMonthly = "Monthly"
  override val freqYearly = "Yearly"
  override val recurringWeekdayLabel = "Weekday"
  override val recurringDayOfMonthLabel = "Day of Month"
  override val recurringMonthLabel = "Month"
  override val recurringStartDateLabel = "Start Date"
  override val recurringEndDateLabel = "End Date (Optional)"
  override val recurringNoEndDate = "No end date"
  override val recurringRemindBeforeLabel = "Remind Before"
  override val remindSameDay = "Same day"
  override val remind1DayBefore = "1 day before"
  override val remind3DaysBefore = "3 days before"
  override val recurringNextDuePrefix = "Next:"
  override val recurringPausedBadge = "Paused"
  override val recurringEmptyTitle = "No recurring expenses yet"
  override val recurringEmptyDesc = "Add rent, utility bills, or subscriptions to auto-log them on due dates."
  override val deleteRecurringTitle = "Delete Recurring Rule?"
  override val deleteRecurringKeepPastButton = "Delete Rule Only (Keep Past Entries)"
  override val deleteRecurringDeletePastButton = "Delete Rule & Auto Entries"

  override val periodSetupTitle = "When did this month start?"
  override val periodSetupStartDateLabel = "Start Date"
  override val periodSetupBudgetLabel = "Budget for this period (৳)"
  override val periodSetupStartButton = "Start Period"
  override val closePeriodButton = "Close Month"
  override val closePeriodSheetTitle = "Close Current Period"
  override val closePeriodDateLabel = "Closing Date"
  override val closePeriodNextBudgetLabel = "Next Period Budget (৳)"
  override val closePeriodCarryOverToggle = "Carry over remaining budget"
  override val closePeriodCarryOverHintFormat = "Carry-over amount: %1\$s"
  override val closePeriodConfirmButton = "Close & Start Next"
  override val periodClosedSuccessMsg = "Period closed, new period started"
  override val sectionPeriodTitle = "Period"
  override val reopenLastPeriodButton = "Reopen last closed period"
  override val reopenMergeConfirmTitle = "Merge current period entries?"
  override val reopenMergeConfirmMsg = "The active period already has %1\$s entries. Reopening the last closed period will merge them together."
  override val reopenMergeConfirmYes = "Yes, Merge & Reopen"
  override val periodReopenedSuccessMsg = "Last closed period reopened"
  override val editPeriodDatesTitle = "Edit Period Dates"
  override val periodEndDateLabel = "End Date"
  override val periodDatesUpdatedMsg = "Period dates updated"
  override val periodDatesInvalidError = "Invalid dates (overlaps adjacent period or start after end)"
  override val expectedSalaryDayTitle = "Expected Salary Day"
  override val expectedSalaryDayNotSet = "Not set"
  override val expectedSalaryDayDialogTitle = "Expected Salary Day"
  override val expectedSalaryDayClear = "Clear"
  override val expectedSalaryDayFormat = "Day %1\$s of each month"
  override val periodHistoryTitle = "Period History"
  override val countPeriods = "Periods"
  override val comparisonCardTitle = "Comparison (vs Previous)"
  override val biggestIncreaseLabel = "Biggest increase:"
  override val biggestDecreaseLabel = "Biggest drop:"
  override val noPreviousPeriodForComparison = "No previous period to compare"
  override val insightsCardTitle = "Insights"
  override val noEnoughDataForInsights = "Add more entries to unlock insights"
  override val searchScreenTitle = "Search & Filter"
  override val searchIconCd = "Search"
  override val searchFilterPeriodAll = "All"
  override val searchFilterPeriodCurrent = "Current"
  override val searchFilterPeriodPrevious = "Previous"
  override val searchFilterPeriodCustom = "Custom"
  override val searchFilterTypeAll = "All"
  override val searchFilterTypeExpense = "Expense"
  override val searchFilterTypeIncome = "Income"
  override val searchFilterNeedAll = "All"
  override val searchFilterNeedYes = "Needed"
  override val searchFilterNeedNo = "Not Needed"
  override val searchMinAmountLabel = "Min (৳)"
  override val searchMaxAmountLabel = "Max (৳)"
  override val searchSortDateDesc = "Newest"
  override val searchSortDateAsc = "Oldest"
  override val searchSortAmountDesc = "Highest"
  override val searchSortAmountAsc = "Lowest"
  override val searchResetFiltersButton = "Reset"
  override val searchTotalsBannerFormat = "%1\$s matches · Spent %2\$s · Income %3\$s · Net %4\$s"
  override val yearlyReportTitle = "Yearly Report"
  override val yearlyPdfButton = "Yearly PDF"
  override val yearlyIncomeVsExpenseTitle = "Last 12 Periods: Income, Expense & Savings"
  override val yearlyAvgSummaryTitle = "Yearly Totals & Averages"
  override val yearlyCategoryShareTitle = "Yearly Expense Share"
  override val yearlyEmptyTitle = "No period data for yearly report yet"
  override val hideBalanceCd = "Hide / Show balance"
  override val startWithBalanceHiddenTitle = "Hide balance on launch"
  override val prevPeriodCd = "Previous period"
  override val nextPeriodCd = "Next period"

  override val driveSectionShortTitle = "Auto Backup"
  override val driveBackupNotYet = "No backup yet"
  override val driveLastBackupFormat = "Last backup: %1\$s"
  override val driveRestoreFoundTitle = "Backup Found on Drive"
  override val driveRestoreFoundMsgFormat = "Backup found on Drive (%1\$s). Restore now?"
  override val driveRestoreFoundYes = "Restore"
  override val driveRestoreFoundNo = "Later"
  override val driveSilentErrorMsg = "Backup failed, check internet"
  override val receiptPhotosButton = "Receipt Photos"
  override val receiptPhotoCamera = "Camera"
  override val receiptPhotoGallery = "Gallery"
  override val receiptPhotoMaxLimitMsg = "Maximum 3 photos per expense"
  override val receiptPhotoViewerTitle = "Receipt Photo"
  override val receiptPhotoDeleteConfirmTitle = "Delete this photo?"
  override val receiptPhotoDeleteConfirmMsg = "This receipt photo will be permanently deleted."
  override val receiptPhotoShareCd = "Share photo"
  override val backupWithPhotosToggle = "Include receipt photos"
  override val includeReceiptPhotosPdfLabel = "Include receipt photos"
  override val csvImportTitle = "CSV Import"
  override val csvPickFileButton = "Pick CSV File"
  override val csvColumnMappingTitle = "Map Columns"
  override val csvDateFormatLabel = "Date Format"
  override val csvCreateMissingCategoriesToggle = "Create new categories"
  override val csvDefaultCategoryLabel = "Fallback Category"
  override val csvParseBengaliDigitsToggle = "Parse Bengali digits & ৳"
  override val csvSkipDuplicatesToggle = "Skip duplicates"
  override val csvPreviewTitle = "Preview (First 20)"
  override val csvImportButton = "Import Now"
  override val csvUndoLastImportButton = "Undo Last Import"
  override val csvImportResultFormat = "%1\$s added, %2\$s skipped"
  override val csvUndoneFormat = "Removed %1\$s imported entries"
  override val csvNoValidRowsError = "No valid rows to import"
  override val csvImportingLabel = "Importing..."

  override val includeAmarTakaPdfLabel = "Wallets & Debt summary"
  override val amarTakaTitle = "My Money"
  override val amarTakaSubtitle = "Wallets, Goals, Debts & Shop Credit"
  override val walletsCardTitle = "Wallets"
  override val savingsGoalsCardTitle = "Savings Goals"
  override val debtsCardTitle = "Debt Ledger"
  override val totalWalletBalanceLabel = "Total Balance"
  override val activeGoalsSummaryFormat = "%1\$s active · Saved %2\$s"
  override val debtsHubSummaryFormat = "Receivable %1\$s · Payable %2\$s"
  override val walletChipLabel = "Wallet"
  override val addWalletButton = "New Wallet"
  override val newWalletTitle = "Add Wallet"
  override val editWalletTitle = "Edit Wallet"
  override val walletNameLabel = "Wallet Name *"
  override val walletNamePlaceholder = "e.g. bKash, City Bank, Cash"
  override val walletNameError = "Please enter a wallet name"
  override val walletTypeLabel = "Wallet Type"
  override val openingBalanceLabel = "Opening Balance (৳)"
  override val lowBalanceAlertLabel = "Low balance alert"
  override val lowBalanceThresholdLabel = "Alert threshold (৳)"
  override val archiveWalletAction = "Archive"
  override val unarchiveWalletAction = "Unarchive"
  override val cannotArchiveLastWalletMsg = "Keep at least one active wallet"
  override val archivedWalletsHeading = "Archived Wallets"
  override val transferMoneyButton = "Transfer"
  override val transferSheetTitle = "Wallet Transfer"
  override val transferFromLabel = "From Wallet"
  override val transferToLabel = "To Wallet"
  override val transferFeeLabel = "Transfer Fee (Optional, ৳)"
  override val transferSameWalletError = "Choose two different wallets"
  override val walletLedgerTitle = "Transactions"
  override val walletLedgerEmpty = "No transactions in this wallet yet"
  override val walletPeriodIncomeLabel = "Period Income"
  override val walletPeriodExpenseLabel = "Period Expense"
  override val addGoalButton = "New Goal"
  override val newGoalTitle = "New Savings Goal"
  override val editGoalTitle = "Edit Savings Goal"
  override val goalNameLabel = "Goal Name *"
  override val goalNamePlaceholder = "e.g. Emergency Fund, Laptop, Travel"
  override val goalNameError = "Please enter a goal name"
  override val goalTargetAmountLabel = "Target Amount (৳) *"
  override val goalStartingAmountLabel = "Starting Amount (Optional, ৳)"
  override val goalTargetDateLabel = "Target Date (Optional)"
  override val goalNoTargetDate = "No target date"
  override val goalMonthlyReminderToggle = "Monthly deposit reminder"
  override val goalReminderDayLabel = "Day of month"
  override val goalDepositButton = "Deposit"
  override val goalWithdrawButton = "Withdraw"
  override val goalDepositTitle = "Deposit to Goal"
  override val goalWithdrawTitle = "Withdraw from Goal"
  override val goalHistoryButton = "History"
  override val goalHistoryTitle = "Transaction History"
  override val goalCompletedCongratsBadge = "Goal Achieved!"
  override val goalMarkCompletedAction = "Mark Completed"
  override val goalReopenAction = "Reopen"
  override val goalArchiveAction = "Archive"
  override val goalUnarchiveAction = "Unarchive"
  override val goalSavedLabel = "Saved"
  override val goalRemainingLabel = "Remaining"
  override val goalsEmptyTitle = "No savings goals yet"
  override val goalsEmptyDesc = "Create a goal and track deposits from your wallets."
  override val goalCompletedSectionTitle = "Completed & Archived"
  override val addDebtButton = "New Record"
  override val newDebtTitle = "New Debt Record"
  override val editDebtTitle = "Edit Debt Record"
  override val debtTypeLent = "I Lent"
  override val debtTypeBorrowed = "I Borrowed"
  override val debtReceivableTotalLabel = "To Receive"
  override val debtPayableTotalLabel = "To Pay"
  override val debtPersonNameLabel = "Person Name *"
  override val debtPersonNamePlaceholder = "e.g. Rahim, Karim"
  override val debtPersonNameError = "Please enter person's name"
  override val debtDueDateLabel = "Due Date (Optional)"
  override val debtNoDueDate = "No due date"
  override val debtFilterAll = "All"
  override val debtFilterDue = "Due"
  override val debtFilterSettled = "Settled"
  override val debtSearchPlaceholder = "Search person..."
  override val debtAddRepaymentButton = "Repay"
  override val debtRepaymentTitle = "Record Repayment"
  override val debtPaidLabel = "Paid"
  override val debtRemainingLabel = "Remaining"
  override val debtSettledBadge = "Settled"
  override val debtShareSummaryCd = "Share summary"
  override val debtsEmptyTitle = "No debt records yet"
  override val debtsEmptyDesc = "Track money lent to or borrowed from others with partial repayments."
  override val debtPaymentsHistoryTitle = "Repayment History"
  override val periodSavingsLabel = "Goal Savings"

  override val shopCreditCardTitle = "Shop Credit"
  override val shopTotalOwedBannerFormat = "Total Owed %1\$s"
  override val shopsSearchPlaceholder = "Search shop name or type..."
  override val shopsEmptyTitle = "No shop credit accounts yet"
  override val shopsEmptyDesc = "Add local grocery, pharmacy or vegetable shops to track credit purchases."
  override val addShopButton = "New Shop"
  override val newShopTitle = "Add New Shop"
  override val editShopTitle = "Edit Shop"
  override val shopNameLabel = "Shop Name *"
  override val shopNamePlaceholder = "e.g. Rahim Store, City Pharmacy"
  override val shopNameError = "Please enter shop name"
  override val shopTypeLabel = "Shop Type"
  override val shopPhoneLabel = "Phone (Optional)"
  override val shopCreditLimitLabel = "Credit Limit (Optional, ৳)"
  override val shopDueDateLabel = "Payoff Due Date (Optional)"
  override val shopNoDueDate = "No due date"
  override val shopNotesLabel = "Notes (Optional)"
  override val archivedShopsHeading = "Archived Shops"
  override val archiveShopAction = "Archive"
  override val unarchiveShopAction = "Unarchive"
  override val deleteShopConfirmTitle = "Delete this shop?"
  override val deleteShopConfirmMsg = "All linked credit purchases and payments for this shop will be removed."
  override val shopOwedLabel = "Owed"
  override val shopPurchasedThisPeriodLabel = "This Period"
  override val shopTotalPaidLabel = "Total Paid"
  override val shopPurchaseCountLabel = "Purchases"
  override val shopTimelineTitle = "Purchases & Payments"
  override val shopTimelineEmpty = "No credit purchases or payments recorded yet"
  override val payShopCreditButton = "Pay Now"
  override val sendShopStatementButton = "Send Statement"
  override val shareShopTextOption = "Share Text Summary"
  override val shareShopPdfOption = "Generate & Share PDF"
  override val shopPaymentSheetTitle = "Pay Shop Credit"
  override val shopPaymentOverpayErrorFormat = "Cannot pay more than owed (%1\$s)"
  override val onCreditSwitchLabel = "On Credit"
  override val onCreditBadgeLabel = "Credit"
  override val shopPickerLabel = "Select Shop *"
  override val newShopInlineButton = "+ New Shop"
  override val creditShopRequiredError = "Please select a shop for this credit expense"
  override val creditItemsSectionLabel = "Item List (Optional)"
  override val addCreditItemRowLabel = "+ Add Item"
  override val creditItemNamePlaceholder = "e.g. Rice, Oil, Lentils"
  override val creditItemQtyLabel = "Qty"
  override val creditItemUnitPriceLabel = "Rate (৳)"
  override val payShopsAfterSalaryTitle = "Pay After Salary"
  override val payShopsAfterSalarySubtitle = "Settle all owed shops together from your wallets"
  override val payShopsConfirmButton = "Confirm Selected Payments"
  override val payShopsNoneSelectedError = "Enter a payment amount for at least one shop"
  override val periodCreditCashSplitFormat = "On credit %1\$s, Cash %2\$s"
  override val periodShopOwedSectionTitle = "Shop Credit"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { BengaliStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BENGALI }
