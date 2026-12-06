package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.AppPreferencesRepository
import com.example.data.ExpenseRepository
import com.example.data.GoogleDriveBackupManager
import com.example.ui.screens.KhorochKhataApp
import com.example.ui.viewmodel.ExpenseTrackerViewModel

class MainActivity : FragmentActivity() {
  private val requestedRouteState = mutableStateOf<String?>(null)
  private val requestedTaskIdState = mutableStateOf<Long?>(null)
  private val requestedEditExpenseIdState = mutableStateOf<Long?>(null)
  private val requestedClosePeriodSheetState = mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    requestedRouteState.value = intent?.getStringExtra(EXTRA_OPEN_ROUTE)
    requestedTaskIdState.value =
      intent?.getLongExtra(EXTRA_OPEN_TASK_ID, -1L)?.takeIf { it > 0L }
    requestedEditExpenseIdState.value =
      intent?.getLongExtra(EXTRA_OPEN_EDIT_EXPENSE_ID, -1L)?.takeIf { it > 0L }
    requestedClosePeriodSheetState.value =
      intent?.getBooleanExtra(EXTRA_OPEN_CLOSE_PERIOD_SHEET, false) == true

    val database = AppDatabase.getInstance(applicationContext)
    val repository = ExpenseRepository(database)
    val preferencesRepository = AppPreferencesRepository(applicationContext)
    val driveManager = GoogleDriveBackupManager(applicationContext)

    setContent {
      val expenseViewModel: ExpenseTrackerViewModel =
        viewModel(
          factory =
            ExpenseTrackerViewModel.Factory(
              repository = repository,
              preferencesRepository = preferencesRepository,
              driveManager = driveManager,
              appContext = applicationContext,
            )
        )
      KhorochKhataApp(
        viewModel = expenseViewModel,
        requestedRoute = requestedRouteState.value,
        onConsumeRequestedRoute = { requestedRouteState.value = null },
        requestedTaskId = requestedTaskIdState.value,
        onConsumeRequestedTaskId = { requestedTaskIdState.value = null },
        requestedEditExpenseId = requestedEditExpenseIdState.value,
        onConsumeRequestedEditExpenseId = { requestedEditExpenseIdState.value = null },
        requestedClosePeriodSheet = requestedClosePeriodSheetState.value,
        onConsumeRequestedClosePeriodSheet = { requestedClosePeriodSheetState.value = false },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.getStringExtra(EXTRA_OPEN_ROUTE)?.let { route ->
      requestedRouteState.value = route
    }
    intent.getLongExtra(EXTRA_OPEN_TASK_ID, -1L).takeIf { it > 0L }?.let { taskId ->
      requestedTaskIdState.value = taskId
    }
    intent.getLongExtra(EXTRA_OPEN_EDIT_EXPENSE_ID, -1L).takeIf { it > 0L }?.let { expId ->
      requestedEditExpenseIdState.value = expId
    }
    if (intent.getBooleanExtra(EXTRA_OPEN_CLOSE_PERIOD_SHEET, false)) {
      requestedClosePeriodSheetState.value = true
    }
  }

  companion object {
    const val EXTRA_OPEN_ROUTE = "open_route"
    const val EXTRA_OPEN_TASK_ID = "open_task_id"
    const val EXTRA_OPEN_EDIT_EXPENSE_ID = "open_edit_expense_id"
    const val EXTRA_OPEN_CLOSE_PERIOD_SHEET = "open_close_period_sheet"
  }
}
