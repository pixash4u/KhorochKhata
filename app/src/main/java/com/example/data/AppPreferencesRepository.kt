package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AutoBackupFrequency(val key: String, val intervalDays: Int?) {
  OFF("off", null),
  EVERY_DAY("1d", 1),
  EVERY_3_DAYS("3d", 3),
  EVERY_7_DAYS("7d", 7);

  companion object {
    fun fromKey(key: String?): AutoBackupFrequency =
      entries.firstOrNull { it.key == key } ?: EVERY_7_DAYS
  }
}

data class UserProfilePrefs(
  val name: String = "",
  val localAvatarPath: String? = null,
  val avatarUpdatedAt: Long = 0L,
  val googlePhotoUrl: String? = null,
  val defaultMonthlyBudget: Double? = null,
)

private val Context.appPreferencesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "khoroch_khata_prefs")

class AppPreferencesRepository(private val context: Context) {
  private val keyDarkMode = booleanPreferencesKey("is_dark_mode")
  private val keyLastBackupDateIso = stringPreferencesKey("last_backup_date_iso")
  private val keyLanguageCode = stringPreferencesKey("app_language_code")
  private val keyPinHash = stringPreferencesKey("app_pin_hash")
  private val keyBiometricEnabled = booleanPreferencesKey("is_biometric_enabled")
  private val keyGoogleAccountEmail = stringPreferencesKey("google_account_email")
  private val keyGooglePhotoUrl = stringPreferencesKey("google_photo_url")
  private val keyAutoBackupFrequency = stringPreferencesKey("auto_backup_frequency")
  private val keyProfileName = stringPreferencesKey("profile_name")
  private val keyLocalAvatarPath = stringPreferencesKey("profile_local_avatar_path")
  private val keyAvatarUpdatedAt = longPreferencesKey("profile_avatar_updated_at")
  private val keyDefaultMonthlyBudget = doublePreferencesKey("default_monthly_budget")
  private val keyCustomCategoriesJson = stringPreferencesKey("custom_categories_json")
  private val keyExpenseDraft = stringPreferencesKey("expense_draft")
  private val keyHasAskedNotificationPermission =
    booleanPreferencesKey("has_asked_notification_permission")
  private val keyCategoryBudgetAlertsEnabled =
    booleanPreferencesKey("category_budget_alerts_enabled")
  private val keyTriggeredCategoryBudgetAlerts =
    stringSetPreferencesKey("triggered_category_budget_alerts")
  private val keyIncomeDraft = stringPreferencesKey("income_draft")
  private val keyHasCompletedPeriodSetup =
    booleanPreferencesKey("has_completed_period_setup")
  private val keyExpectedSalaryDay = intPreferencesKey("expected_salary_day")
  private val keyStartWithBalanceHidden = booleanPreferencesKey("start_with_balance_hidden")
  private val keyLastSalaryReminderPeriodKey =
    stringPreferencesKey("last_salary_reminder_period_key")
  private val keyLastBackupTimestampMs = longPreferencesKey("last_backup_timestamp_ms")
  private val keyBackupIncludePhotos = booleanPreferencesKey("backup_include_photos")
  private val keyLastAutoBackupError = stringPreferencesKey("last_auto_backup_error")
  private val keyLastCsvImportBatchId = stringPreferencesKey("last_csv_import_batch_id")
  private val keyLastCsvImportSummary = stringPreferencesKey("last_csv_import_summary")
  private val keyPromptedDriveRestoreEmail = stringPreferencesKey("prompted_drive_restore_email")
  private val keyLastUsedWalletId = longPreferencesKey("last_used_wallet_id")
  private val keyTriggeredWalletLowBalanceAlerts =
    stringSetPreferencesKey("triggered_wallet_low_balance_alerts")
  private val keyTriggeredShopLimitAlerts =
    stringSetPreferencesKey("triggered_shop_limit_alerts")
  private val keySalaryShopReminderAckKey =
    stringPreferencesKey("salary_shop_reminder_ack_key")
  private val keySalaryShopReminderSnoozeIso =
    stringPreferencesKey("salary_shop_reminder_snooze_iso")

  private fun editDraftKey(expenseId: Long) = stringPreferencesKey("expense_edit_draft_$expenseId")

  private fun incomeEditDraftKey(incomeId: Long) =
    stringPreferencesKey("income_edit_draft_$incomeId")

  val isDarkMode: Flow<Boolean?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyDarkMode] }

  val lastBackupDateIso: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyLastBackupDateIso] }

  val appLanguage: Flow<AppLanguage> =
    context.appPreferencesDataStore.data.map { prefs ->
      AppLanguage.fromCode(prefs[keyLanguageCode])
    }

  val pinHash: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyPinHash] }

  val isBiometricEnabled: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyBiometricEnabled] ?: false }

  val googleAccountEmail: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyGoogleAccountEmail] }

  val autoBackupFrequency: Flow<AutoBackupFrequency> =
    context.appPreferencesDataStore.data.map { prefs ->
      AutoBackupFrequency.fromKey(prefs[keyAutoBackupFrequency])
    }

  val userProfile: Flow<UserProfilePrefs> =
    context.appPreferencesDataStore.data.map { prefs ->
      UserProfilePrefs(
        name = prefs[keyProfileName] ?: "",
        localAvatarPath = prefs[keyLocalAvatarPath],
        avatarUpdatedAt = prefs[keyAvatarUpdatedAt] ?: 0L,
        googlePhotoUrl = prefs[keyGooglePhotoUrl],
        defaultMonthlyBudget = prefs[keyDefaultMonthlyBudget],
      )
    }

  val customCategories: Flow<List<CustomCategoryConfig>> =
    context.appPreferencesDataStore.data.map { prefs ->
      CustomCategoryCodec.decode(prefs[keyCustomCategoriesJson])
    }

  val expenseDraft: Flow<ExpenseDraft?> =
    context.appPreferencesDataStore.data.map { prefs ->
      ExpenseDraftCodec.decode(prefs[keyExpenseDraft])?.takeIf { it.hasAnyUserData() }
    }

  val hasAskedNotificationPermission: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyHasAskedNotificationPermission] ?: false
    }

  val categoryBudgetAlertsEnabled: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyCategoryBudgetAlertsEnabled] ?: true
    }

  val triggeredCategoryBudgetAlerts: Flow<Set<String>> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyTriggeredCategoryBudgetAlerts] ?: emptySet()
    }

  val incomeDraft: Flow<IncomeDraft?> =
    context.appPreferencesDataStore.data.map { prefs ->
      IncomeDraftCodec.decode(prefs[keyIncomeDraft])?.takeIf { it.hasAnyUserData() }
    }

  val hasCompletedPeriodSetup: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyHasCompletedPeriodSetup] ?: false
    }

  val expectedSalaryDay: Flow<Int?> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyExpectedSalaryDay]?.takeIf { it in 1..31 }
    }

  val startWithBalanceHidden: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyStartWithBalanceHidden] ?: false
    }

  val lastSalaryReminderPeriodKey: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyLastSalaryReminderPeriodKey]
    }

  val lastBackupTimestampMs: Flow<Long?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyLastBackupTimestampMs] }

  val backupIncludePhotos: Flow<Boolean> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyBackupIncludePhotos] ?: false }

  val lastAutoBackupError: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyLastAutoBackupError] }

  val lastCsvImportBatchId: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyLastCsvImportBatchId] }

  val lastCsvImportSummary: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyLastCsvImportSummary] }

  val promptedDriveRestoreEmail: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs -> prefs[keyPromptedDriveRestoreEmail] }

  val lastUsedWalletId: Flow<Long> =
    context.appPreferencesDataStore.data.map { prefs ->
      (prefs[keyLastUsedWalletId] ?: WalletEntity.DEFAULT_WALLET_ID).takeIf { it > 0L }
        ?: WalletEntity.DEFAULT_WALLET_ID
    }

  val triggeredWalletLowBalanceAlerts: Flow<Set<String>> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyTriggeredWalletLowBalanceAlerts] ?: emptySet()
    }

  val triggeredShopLimitAlerts: Flow<Set<String>> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keyTriggeredShopLimitAlerts] ?: emptySet()
    }

  val salaryShopReminderAckKey: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keySalaryShopReminderAckKey]
    }

  val salaryShopReminderSnoozeIso: Flow<String?> =
    context.appPreferencesDataStore.data.map { prefs ->
      prefs[keySalaryShopReminderSnoozeIso]
    }

  val incomeEditDrafts: Flow<Map<Long, IncomeDraft>> =
    context.appPreferencesDataStore.data.map { prefs ->
      buildMap {
        prefs.asMap().forEach { (prefKey, value) ->
          if (prefKey.name.startsWith("income_edit_draft_") && value is String) {
            val id = prefKey.name.removePrefix("income_edit_draft_").toLongOrNull()
            val draft = IncomeDraftCodec.decode(value)
            if (id != null && draft != null) {
              put(id, draft)
            }
          }
        }
      }
    }

  val expenseEditDrafts: Flow<Map<Long, ExpenseDraft>> =
    context.appPreferencesDataStore.data.map { prefs ->
      buildMap {
        prefs.asMap().forEach { (prefKey, value) ->
          if (prefKey.name.startsWith("expense_edit_draft_") && value is String) {
            val id = prefKey.name.removePrefix("expense_edit_draft_").toLongOrNull()
            val draft = ExpenseDraftCodec.decode(value)
            if (id != null && draft != null) {
              put(id, draft)
            }
          }
        }
      }
    }

  suspend fun setDarkMode(enabled: Boolean) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyDarkMode] = enabled }
  }

  suspend fun setLastBackupDateIso(dateIso: String) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyLastBackupDateIso] = dateIso }
  }

  suspend fun setAppLanguage(language: AppLanguage) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyLanguageCode] = language.code }
  }

  suspend fun setPinHash(hash: String) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyPinHash] = hash }
  }

  suspend fun clearPinAndBiometric() {
    context.appPreferencesDataStore.edit { prefs ->
      prefs.remove(keyPinHash)
      prefs[keyBiometricEnabled] = false
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyBiometricEnabled] = enabled }
  }

  suspend fun setGoogleAccount(email: String, photoUrl: String?) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyGoogleAccountEmail] = email
      if (!photoUrl.isNullOrBlank()) {
        prefs[keyGooglePhotoUrl] = photoUrl
      } else {
        prefs.remove(keyGooglePhotoUrl)
      }
    }
  }

  suspend fun clearGoogleAccount() {
    context.appPreferencesDataStore.edit { prefs ->
      prefs.remove(keyGoogleAccountEmail)
      prefs.remove(keyGooglePhotoUrl)
      prefs.remove(keyLastAutoBackupError)
      prefs.remove(keyPromptedDriveRestoreEmail)
      prefs[keyAutoBackupFrequency] = AutoBackupFrequency.OFF.key
    }
  }

  suspend fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyAutoBackupFrequency] = frequency.key
    }
  }

  suspend fun setLastBackupSuccess(timestampMillis: Long, dateIso: String) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyLastBackupDateIso] = dateIso
      prefs[keyLastBackupTimestampMs] = timestampMillis
      prefs.remove(keyLastAutoBackupError)
    }
  }

  suspend fun setLastAutoBackupError(message: String?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (message.isNullOrBlank()) {
        prefs.remove(keyLastAutoBackupError)
      } else {
        prefs[keyLastAutoBackupError] = message
      }
    }
  }

  suspend fun setBackupIncludePhotos(enabled: Boolean) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyBackupIncludePhotos] = enabled }
  }

  suspend fun setLastCsvImportInfo(batchId: String?, summary: String?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (batchId.isNullOrBlank()) {
        prefs.remove(keyLastCsvImportBatchId)
        prefs.remove(keyLastCsvImportSummary)
      } else {
        prefs[keyLastCsvImportBatchId] = batchId
        if (!summary.isNullOrBlank()) {
          prefs[keyLastCsvImportSummary] = summary
        } else {
          prefs.remove(keyLastCsvImportSummary)
        }
      }
    }
  }

  suspend fun setPromptedDriveRestoreEmail(email: String?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (email.isNullOrBlank()) {
        prefs.remove(keyPromptedDriveRestoreEmail)
      } else {
        prefs[keyPromptedDriveRestoreEmail] = email
      }
    }
  }

  suspend fun setProfileName(name: String) {
    context.appPreferencesDataStore.edit { prefs -> prefs[keyProfileName] = name.trim() }
  }

  suspend fun setLocalAvatarPath(path: String?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (!path.isNullOrBlank()) {
        prefs[keyLocalAvatarPath] = path
        prefs[keyAvatarUpdatedAt] = System.currentTimeMillis()
      } else {
        prefs.remove(keyLocalAvatarPath)
        prefs[keyAvatarUpdatedAt] = System.currentTimeMillis()
      }
    }
  }

  suspend fun setDefaultMonthlyBudget(amount: Double?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (amount != null && amount > 0.0) {
        prefs[keyDefaultMonthlyBudget] = amount
      } else {
        prefs.remove(keyDefaultMonthlyBudget)
      }
    }
  }

  suspend fun restoreProfileFromBackup(
    profile: BackupProfileData,
    restoredLocalAvatarPath: String?,
  ) {
    context.appPreferencesDataStore.edit { prefs ->
      if (profile.name.isNotBlank()) {
        prefs[keyProfileName] = profile.name.trim()
      }
      if (profile.defaultMonthlyBudget != null && profile.defaultMonthlyBudget > 0.0) {
        prefs[keyDefaultMonthlyBudget] = profile.defaultMonthlyBudget
      } else {
        prefs.remove(keyDefaultMonthlyBudget)
      }
      if (!profile.googlePhotoUrl.isNullOrBlank()) {
        prefs[keyGooglePhotoUrl] = profile.googlePhotoUrl
      }
      if (!restoredLocalAvatarPath.isNullOrBlank()) {
        prefs[keyLocalAvatarPath] = restoredLocalAvatarPath
        prefs[keyAvatarUpdatedAt] = System.currentTimeMillis()
      }
    }
  }

  suspend fun upsertCustomCategory(config: CustomCategoryConfig) {
    context.appPreferencesDataStore.edit { prefs ->
      val current = CustomCategoryCodec.decode(prefs[keyCustomCategoriesJson]).toMutableList()
      val existingIdx = current.indexOfFirst { it.key == config.key }
      if (existingIdx >= 0) {
        current[existingIdx] = config
      } else {
        current.add(config)
      }
      prefs[keyCustomCategoriesJson] = CustomCategoryCodec.encode(current)
    }
  }

  suspend fun deleteOrResetCustomCategory(key: String) {
    context.appPreferencesDataStore.edit { prefs ->
      val updated = CustomCategoryCodec.decode(prefs[keyCustomCategoriesJson]).filterNot { it.key == key }
      if (updated.isEmpty()) {
        prefs.remove(keyCustomCategoriesJson)
      } else {
        prefs[keyCustomCategoriesJson] = CustomCategoryCodec.encode(updated)
      }
    }
  }

  suspend fun replaceCustomCategories(configs: List<CustomCategoryConfig>) {
    context.appPreferencesDataStore.edit { prefs ->
      if (configs.isEmpty()) {
        prefs.remove(keyCustomCategoriesJson)
      } else {
        prefs[keyCustomCategoriesJson] = CustomCategoryCodec.encode(configs)
      }
    }
  }

  suspend fun saveExpenseDraft(draft: ExpenseDraft?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (draft != null && draft.hasAnyUserData()) {
        prefs[keyExpenseDraft] = ExpenseDraftCodec.encode(draft)
      } else {
        prefs.remove(keyExpenseDraft)
      }
    }
  }

  suspend fun clearExpenseDraft() {
    context.appPreferencesDataStore.edit { prefs -> prefs.remove(keyExpenseDraft) }
  }

  suspend fun saveEditExpenseDraft(expenseId: Long, draft: ExpenseDraft?) {
    val key = editDraftKey(expenseId)
    context.appPreferencesDataStore.edit { prefs ->
      if (draft != null) {
        prefs[key] = ExpenseDraftCodec.encode(draft)
      } else {
        prefs.remove(key)
      }
    }
  }

  suspend fun clearEditExpenseDraft(expenseId: Long) {
    val key = editDraftKey(expenseId)
    context.appPreferencesDataStore.edit { prefs -> prefs.remove(key) }
  }

  suspend fun replaceDraftsFromBackup(
    newDraft: ExpenseDraft?,
    editDrafts: Map<Long, ExpenseDraft>,
    newIncomeDraft: IncomeDraft? = null,
    incomeEditDrafts: Map<Long, IncomeDraft> = emptyMap(),
  ) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs.asMap().keys
        .filter {
          it.name == "expense_draft" ||
            it.name.startsWith("expense_edit_draft_") ||
            it.name == "income_draft" ||
            it.name.startsWith("income_edit_draft_")
        }
        .forEach { prefs.remove(it) }
      if (newDraft != null && newDraft.hasAnyUserData()) {
        prefs[keyExpenseDraft] = ExpenseDraftCodec.encode(newDraft)
      }
      editDrafts.forEach { (id, draft) ->
        prefs[editDraftKey(id)] = ExpenseDraftCodec.encode(draft)
      }
      if (newIncomeDraft != null && newIncomeDraft.hasAnyUserData()) {
        prefs[keyIncomeDraft] = IncomeDraftCodec.encode(newIncomeDraft)
      }
      incomeEditDrafts.forEach { (id, draft) ->
        prefs[incomeEditDraftKey(id)] = IncomeDraftCodec.encode(draft)
      }
    }
  }

  suspend fun saveIncomeDraft(draft: IncomeDraft?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (draft != null && draft.hasAnyUserData()) {
        prefs[keyIncomeDraft] = IncomeDraftCodec.encode(draft)
      } else {
        prefs.remove(keyIncomeDraft)
      }
    }
  }

  suspend fun clearIncomeDraft() {
    context.appPreferencesDataStore.edit { prefs -> prefs.remove(keyIncomeDraft) }
  }

  suspend fun saveEditIncomeDraft(incomeId: Long, draft: IncomeDraft?) {
    val key = incomeEditDraftKey(incomeId)
    context.appPreferencesDataStore.edit { prefs ->
      if (draft != null) {
        prefs[key] = IncomeDraftCodec.encode(draft)
      } else {
        prefs.remove(key)
      }
    }
  }

  suspend fun clearEditIncomeDraft(incomeId: Long) {
    val key = incomeEditDraftKey(incomeId)
    context.appPreferencesDataStore.edit { prefs -> prefs.remove(key) }
  }

  suspend fun setCategoryBudgetAlertsEnabled(enabled: Boolean) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyCategoryBudgetAlertsEnabled] = enabled
    }
  }

  suspend fun markCategoryBudgetAlertTriggered(alertKey: String): Boolean {
    var newlyAdded = false
    context.appPreferencesDataStore.edit { prefs ->
      val current = prefs[keyTriggeredCategoryBudgetAlerts]?.toMutableSet() ?: mutableSetOf()
      if (current.add(alertKey)) {
        newlyAdded = true
        prefs[keyTriggeredCategoryBudgetAlerts] = current
      }
    }
    return newlyAdded
  }

  suspend fun setHasAskedNotificationPermission(asked: Boolean = true) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyHasAskedNotificationPermission] = asked
    }
  }

  suspend fun setHasCompletedPeriodSetup(completed: Boolean = true) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyHasCompletedPeriodSetup] = completed
    }
  }

  suspend fun setExpectedSalaryDay(day: Int?) {
    context.appPreferencesDataStore.edit { prefs ->
      if (day != null && day in 1..31) {
        prefs[keyExpectedSalaryDay] = day
      } else {
        prefs.remove(keyExpectedSalaryDay)
      }
    }
  }

  suspend fun setStartWithBalanceHidden(hidden: Boolean) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyStartWithBalanceHidden] = hidden
    }
  }

  suspend fun markSalaryReminderSent(periodKey: String) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyLastSalaryReminderPeriodKey] = periodKey
    }
  }

  suspend fun setLastUsedWalletId(walletId: Long) {
    if (walletId <= 0L) return
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keyLastUsedWalletId] = walletId
    }
  }

  suspend fun markWalletLowBalanceAlertTriggered(walletId: Long): Boolean {
    val key = "wallet_low_$walletId"
    var newlyAdded = false
    context.appPreferencesDataStore.edit { prefs ->
      val current = prefs[keyTriggeredWalletLowBalanceAlerts]?.toMutableSet() ?: mutableSetOf()
      if (current.add(key)) {
        newlyAdded = true
        prefs[keyTriggeredWalletLowBalanceAlerts] = current
      }
    }
    return newlyAdded
  }

  suspend fun clearWalletLowBalanceAlertTriggered(walletId: Long) {
    clearWalletLowBalanceAlertKey("wallet_low_$walletId")
  }

  suspend fun clearWalletLowBalanceAlertKey(alertKey: String) {
    context.appPreferencesDataStore.edit { prefs ->
      val current = prefs[keyTriggeredWalletLowBalanceAlerts] ?: return@edit
      if (alertKey in current) {
        prefs[keyTriggeredWalletLowBalanceAlerts] = current - alertKey
      }
    }
  }

  suspend fun markShopLimitAlertTriggered(alertKey: String): Boolean {
    var newlyAdded = false
    context.appPreferencesDataStore.edit { prefs ->
      val current = prefs[keyTriggeredShopLimitAlerts]?.toMutableSet() ?: mutableSetOf()
      if (current.add(alertKey)) {
        newlyAdded = true
        prefs[keyTriggeredShopLimitAlerts] = current
      }
    }
    return newlyAdded
  }

  suspend fun clearShopLimitAlertKey(alertKey: String) {
    context.appPreferencesDataStore.edit { prefs ->
      val current = prefs[keyTriggeredShopLimitAlerts] ?: return@edit
      if (alertKey in current) {
        prefs[keyTriggeredShopLimitAlerts] = current - alertKey
      }
    }
  }

  suspend fun markSalaryShopReminderAcknowledged(cycleKey: String) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keySalaryShopReminderAckKey] = cycleKey
      prefs.remove(keySalaryShopReminderSnoozeIso)
    }
  }

  suspend fun snoozeSalaryShopReminder(untilDateIso: String) {
    context.appPreferencesDataStore.edit { prefs ->
      prefs[keySalaryShopReminderSnoozeIso] = untilDateIso
    }
  }

  suspend fun cleanupLegacyScreenTimePreferences() {
    context.appPreferencesDataStore.edit { prefs ->
      prefs.asMap().keys
        .filter { it.name.startsWith("screen_time_") }
        .forEach { prefs.remove(it) }
    }
  }

  suspend fun clearAllDataPreferences() {
    context.appPreferencesDataStore.edit { prefs ->
      prefs.remove(keyProfileName)
      prefs.remove(keyLocalAvatarPath)
      prefs.remove(keyAvatarUpdatedAt)
      prefs.remove(keyDefaultMonthlyBudget)
      prefs.remove(keyLastBackupDateIso)
      prefs.remove(keyPinHash)
      prefs[keyBiometricEnabled] = false
      prefs.remove(keyGoogleAccountEmail)
      prefs.remove(keyGooglePhotoUrl)
      prefs[keyAutoBackupFrequency] = AutoBackupFrequency.OFF.key
      prefs.remove(keyCustomCategoriesJson)
      prefs.remove(keyExpenseDraft)
      prefs.remove(keyIncomeDraft)
      prefs.remove(keyTriggeredCategoryBudgetAlerts)
      prefs.remove(keyHasCompletedPeriodSetup)
      prefs.remove(keyExpectedSalaryDay)
      prefs.remove(keyLastSalaryReminderPeriodKey)
      prefs.remove(keyLastBackupTimestampMs)
      prefs[keyBackupIncludePhotos] = false
      prefs.remove(keyLastAutoBackupError)
      prefs.remove(keyLastCsvImportBatchId)
      prefs.remove(keyLastCsvImportSummary)
      prefs.remove(keyPromptedDriveRestoreEmail)
      prefs.remove(keyLastUsedWalletId)
      prefs.remove(keyTriggeredWalletLowBalanceAlerts)
      prefs.remove(keyTriggeredShopLimitAlerts)
      prefs.remove(keySalaryShopReminderAckKey)
      prefs.remove(keySalaryShopReminderSnoozeIso)
      prefs[keyStartWithBalanceHidden] = false
      prefs.asMap().keys
        .filter {
          it.name.startsWith("expense_edit_draft_") ||
            it.name.startsWith("income_edit_draft_") ||
            it.name.startsWith("screen_time_")
        }
        .forEach { prefs.remove(it) }
    }
  }
}
