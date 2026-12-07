package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.CategoryCatalog
import com.example.data.ExpenseEntity
import com.example.data.IncomeEntity
import com.example.data.ShoppingItemEntity
import com.example.data.WalletEntity
import com.example.ui.components.BudgetSetDialog
import com.example.ui.components.ClosePeriodSheet
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.ExpenseEntrySheet
import com.example.ui.components.FirstPeriodSetupDialog
import com.example.ui.components.MonthlyPdfDialog
import com.example.ui.components.NotificationPermissionDialog
import com.example.ui.components.NotificationPermissionRationaleDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.ShoppingItemDialog
import com.example.ui.components.UndoCloseMergeDialog
import com.example.ui.components.WelcomeNamePromptDialog
import com.example.ui.theme.KhorochKhataTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.ExpenseTrackerViewModel
import com.example.ui.viewmodel.PendingDrivePurpose
import com.example.util.BengaliFormatters
import com.example.util.ReminderNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_HOME = "home"
const val ROUTE_SHOPPING = "shopping"
const val ROUTE_TASKS = "tasks"
const val ROUTE_REPORT = "report"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_PROFILE = "profile"
const val ROUTE_RECURRING = "recurring"
const val ROUTE_SEARCH = "search"
const val ROUTE_PERIOD_HISTORY = "period_history"
const val ROUTE_YEARLY_REPORT = "yearly_report"
const val ROUTE_CSV_IMPORT = "csv_import"
const val ROUTE_AMAR_TAKA = "amar_taka"
const val ROUTE_WALLETS = "wallets"
const val ROUTE_WALLET_DETAIL = "wallet_detail/{walletId}"
const val ROUTE_SAVINGS_GOALS = "savings_goals"
const val ROUTE_DEBTS = "debts"
const val ROUTE_DEBT_PERSON = "debt_person/{personKey}"
const val ROUTE_SHOPS = "shops"
const val ROUTE_SHOP_DETAIL = "shop_detail/{shopId}"
const val ROUTE_PAY_SHOPS = "pay_shops"

private data class NavDestinationItem(
  val route: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navItems =
  listOf(
    NavDestinationItem(
      route = ROUTE_HOME,
      selectedIcon = Icons.Rounded.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_home",
    ),
    NavDestinationItem(
      route = ROUTE_SHOPPING,
      selectedIcon = Icons.Rounded.ShoppingCart,
      unselectedIcon = Icons.Outlined.ShoppingCart,
      testTag = "nav_shopping",
    ),
    NavDestinationItem(
      route = ROUTE_TASKS,
      selectedIcon = Icons.Rounded.TaskAlt,
      unselectedIcon = Icons.Outlined.TaskAlt,
      testTag = "nav_tasks",
    ),
    NavDestinationItem(
      route = ROUTE_REPORT,
      selectedIcon = Icons.Rounded.PieChart,
      unselectedIcon = Icons.Outlined.PieChart,
      testTag = "nav_report",
    ),
    NavDestinationItem(
      route = ROUTE_SETTINGS,
      selectedIcon = Icons.Rounded.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_settings",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhorochKhataApp(
  viewModel: ExpenseTrackerViewModel,
  requestedRoute: String? = null,
  onConsumeRequestedRoute: () -> Unit = {},
  requestedTaskId: Long? = null,
  onConsumeRequestedTaskId: () -> Unit = {},
  requestedEditExpenseId: Long? = null,
  onConsumeRequestedEditExpenseId: () -> Unit = {},
  requestedClosePeriodSheet: Boolean = false,
  onConsumeRequestedClosePeriodSheet: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val pdfReportState by viewModel.pdfReportState.collectAsStateWithLifecycle()
  val yearlyPdfReportState by viewModel.yearlyPdfReportState.collectAsStateWithLifecycle()
  val shopPdfReportState by viewModel.shopStatementPdfState.collectAsStateWithLifecycle()
  val systemDark = isSystemInDarkTheme()
  val isDark = uiState.isDarkModePreference ?: systemDark
  val lifecycleOwner = LocalLifecycleOwner.current
  val context = LocalContext.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
        Lifecycle.Event.ON_START -> viewModel.refreshTodayIfNeeded()
        Lifecycle.Event.ON_RESUME -> {
          viewModel.refreshTodayIfNeeded()
          viewModel.processRecurringExpensesCatchUp()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    viewModel.toastMessages.collect { msg ->
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
  }

  LaunchedEffect(uiState.isSecurityInitialized, uiState.isAppUnlocked) {
    if (uiState.isSecurityInitialized && uiState.isAppUnlocked) {
      viewModel.triggerAutoBackupIfDueOnLaunch()
      viewModel.processRecurringExpensesCatchUp()
    }
  }

  KhorochKhataTheme(darkTheme = isDark, language = uiState.language) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    if (!uiState.isSecurityInitialized) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
      ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(36.dp))
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = strings.loadingAppText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      return@KhorochKhataTheme
    }

    if (!uiState.isAppUnlocked) {
      AppLockScreen(
        isBiometricEnabled = uiState.isBiometricEnabled,
        onVerifyPin = viewModel::verifyPinAndUnlock,
        onBiometricUnlocked = viewModel::unlockWithBiometric,
        onToggleLanguage = viewModel::toggleLanguage,
      )
      return@KhorochKhataTheme
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var editingIncome by remember { mutableStateOf<IncomeEntity?>(null) }
    var pendingDeleteExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var pendingDeleteIncome by remember { mutableStateOf<IncomeEntity?>(null) }

    var showShoppingDialog by remember { mutableStateOf(false) }
    var editingShoppingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var showClearBoughtConfirm by rememberSaveable { mutableStateOf(false) }

    var showBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var showPdfDialog by rememberSaveable { mutableStateOf(false) }
    var showClosePeriodSheet by rememberSaveable { mutableStateOf(false) }

    var pendingDrivePurpose by remember { mutableStateOf<PendingDrivePurpose?>(null) }
    val driveAuthResolutionLauncher =
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
      ) { result ->
        val purpose = pendingDrivePurpose ?: PendingDrivePurpose.MANUAL_BACKUP
        pendingDrivePurpose = null
        viewModel.onDriveAuthResolutionResult(result.resultCode, result.data, purpose, context)
      }

    LaunchedEffect(Unit) {
      viewModel.driveResolutionRequests.collect { action ->
        viewModel.suppressNextAutoLock()
        pendingDrivePurpose = action.purpose
        val req = IntentSenderRequest.Builder(action.pendingIntent).build()
        driveAuthResolutionLauncher.launch(req)
      }
    }

    LaunchedEffect(Unit) {
      viewModel.refreshTodayIfNeeded()
      viewModel.snackbarMessages.collect { msg ->
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(msg)
      }
    }

    LaunchedEffect(Unit) {
      viewModel.deletedTodoUndoRequests.collect { deletedItem ->
        snackbarHostState.currentSnackbarData?.dismiss()
        val result =
          snackbarHostState.showSnackbar(
            message = strings.todoDeletedMsg,
            actionLabel = strings.undoAction,
            duration = SnackbarDuration.Long,
          )
        if (result == SnackbarResult.ActionPerformed) {
          viewModel.restoreDeletedTodoItem(deletedItem)
        }
      }
    }

    LaunchedEffect(uiState.isAppUnlocked, uiState.todoItems) {
      if (uiState.isAppUnlocked) {
        viewModel.evaluateDueReminders()
      }
    }

    LaunchedEffect(uiState.isAppUnlocked) {
      if (uiState.isAppUnlocked) {
        withContext(Dispatchers.IO) {
          ReminderNotificationHelper.ensureChannel(context, lang)
        }
        viewModel.runDeferredStartupMaintenance()
        while (true) {
          delay(15_000L)
          viewModel.evaluateDueReminders()
        }
      }
    }

    var showNotificationRationaleDialog by rememberSaveable { mutableStateOf(false) }
    var showNotifPermDialogOnDeny by rememberSaveable { mutableStateOf(false) }
    var showNotificationPermDialog by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher =
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { granted ->
        if (!granted && showNotifPermDialogOnDeny) {
          showNotificationPermDialog = true
        }
        showNotifPermDialogOnDeny = false
      }
    val ensureNotificationPermission: () -> Unit = {
      if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          !uiState.hasAskedNotificationPermission &&
          !ReminderNotificationHelper.hasNotificationPermission(context)
      ) {
        viewModel.markNotificationPermissionAsked()
        showNotificationRationaleDialog = true
      }
    }
    val requestNotificationPermissionExplicit: () -> Unit = {
      if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          !ReminderNotificationHelper.hasNotificationPermission(context)
      ) {
        if (!uiState.hasAskedNotificationPermission) {
          viewModel.markNotificationPermissionAsked()
          showNotificationRationaleDialog = true
        } else {
          showNotifPermDialogOnDeny = true
          viewModel.suppressNextAutoLock()
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      } else if (!ReminderNotificationHelper.areNotificationsEnabled(context)) {
        showNotificationPermDialog = true
      }
    }

    val navigateToTab: (String) -> Unit = { route ->
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    LaunchedEffect(requestedRoute, uiState.isSecurityInitialized, uiState.isAppUnlocked) {
      if (requestedRoute != null && uiState.isSecurityInitialized && uiState.isAppUnlocked) {
        when (requestedRoute) {
          ROUTE_HOME, ROUTE_TASKS, ROUTE_SHOPPING, ROUTE_REPORT, ROUTE_SETTINGS ->
            navigateToTab(requestedRoute)
          ROUTE_RECURRING,
          ROUTE_AMAR_TAKA,
          ROUTE_WALLETS,
          ROUTE_SAVINGS_GOALS,
          ROUTE_DEBTS,
          ROUTE_SHOPS,
          ROUTE_PAY_SHOPS ->
            navController.navigate(requestedRoute) { launchSingleTop = true }
        }
        onConsumeRequestedRoute()
      }
    }

    LaunchedEffect(requestedEditExpenseId, uiState.isSecurityInitialized, uiState.isAppUnlocked) {
      val expId = requestedEditExpenseId
      if (expId != null && uiState.isSecurityInitialized && uiState.isAppUnlocked) {
        val found =
          uiState.monthlyExpenses.firstOrNull { it.id == expId }
            ?: uiState.todayExpenses.firstOrNull { it.id == expId }
            ?: viewModel.findExpenseById(expId)
        if (found != null) {
          editingIncome = null
          editingExpense = found
          showExpenseSheet = true
        }
        onConsumeRequestedEditExpenseId()
      }
    }

    LaunchedEffect(
      requestedClosePeriodSheet,
      uiState.isSecurityInitialized,
      uiState.isAppUnlocked,
    ) {
      if (requestedClosePeriodSheet && uiState.isSecurityInitialized && uiState.isAppUnlocked) {
        navigateToTab(ROUTE_REPORT)
        showClosePeriodSheet = true
        onConsumeRequestedClosePeriodSheet()
      }
    }

    val navLabelForRoute: (String) -> String = { route ->
      when (route) {
        ROUTE_HOME -> strings.navHome
        ROUTE_SHOPPING -> strings.navShopping
        ROUTE_TASKS -> strings.navTasks
        ROUTE_REPORT -> strings.navReport
        ROUTE_SETTINGS -> strings.navSettings
        else -> strings.navHome
      }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.isImeVisible || WindowInsets.ime.getBottom(density) > 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 600.dp
      val isFullScreenProfile =
        currentRoute == ROUTE_PROFILE ||
          currentRoute == ROUTE_RECURRING ||
          currentRoute == ROUTE_SEARCH ||
          currentRoute == ROUTE_PERIOD_HISTORY ||
          currentRoute == ROUTE_YEARLY_REPORT ||
          currentRoute == ROUTE_CSV_IMPORT ||
          currentRoute == ROUTE_AMAR_TAKA ||
          currentRoute == ROUTE_WALLETS ||
          currentRoute.startsWith("wallet_detail/") ||
          currentRoute == ROUTE_SAVINGS_GOALS ||
          currentRoute == ROUTE_DEBTS ||
          currentRoute.startsWith("debt_person/") ||
          currentRoute == ROUTE_SHOPS ||
          currentRoute.startsWith("shop_detail/") ||
          currentRoute == ROUTE_PAY_SHOPS

      Row(modifier = Modifier.fillMaxSize()) {
        if (useNavigationRail && !isFullScreenProfile) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            header = {
              Spacer(modifier = Modifier.size(12.dp))
              Box {
                LargeFloatingActionButton(
                  onClick = {
                    editingExpense = null
                    editingIncome = null
                    showExpenseSheet = true
                  },
                  shape = CircleShape,
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(56.dp).testTag("rail_fab_add_expense"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.addExpenseCd,
                    modifier = Modifier.size(30.dp),
                  )
                }
                if (uiState.hasUnsavedNewExpenseDraft) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .size(12.dp)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .testTag("rail_fab_draft_dot")
                  )
                }
              }
            },
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              val label = navLabelForRoute(item.route)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Scaffold(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          topBar = {
            if (!isFullScreenProfile) {
              TopAppBar(
                title = {
                  Text(
                    text =
                      when (currentRoute) {
                        ROUTE_SHOPPING -> strings.titleShopping
                        ROUTE_TASKS -> strings.titleTasks
                        ROUTE_REPORT -> strings.titleReport
                        ROUTE_SETTINGS -> strings.titleSettings
                        else -> strings.titleHome
                      },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                  )
                },
                colors =
                  TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                  ),
                actions = {
                  if (currentRoute == ROUTE_HOME) {
                    IconButton(
                      onClick = {
                        navController.navigate(ROUTE_AMAR_TAKA) { launchSingleTop = true }
                      },
                      modifier =
                        Modifier.minimumInteractiveComponentSize().testTag("home_amar_taka_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = strings.amarTakaTitle,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                  IconButton(
                    onClick = {
                      navController.navigate(ROUTE_SEARCH) { launchSingleTop = true }
                    },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("top_bar_search_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Search,
                      contentDescription = strings.searchIconCd,
                      tint = MaterialTheme.colorScheme.onBackground,
                    )
                  }
                  IconButton(
                    onClick = viewModel::toggleBalanceHidden,
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("top_bar_hide_balance_button"),
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.isBalanceHidden) Icons.Rounded.VisibilityOff
                        else Icons.Rounded.Visibility,
                      contentDescription = strings.hideBalanceCd,
                      tint = MaterialTheme.colorScheme.onBackground,
                    )
                  }
                  IconButton(
                    onClick = {
                      navController.navigate(ROUTE_PROFILE) { launchSingleTop = true }
                    },
                    modifier =
                      Modifier.padding(end = 6.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("top_bar_profile_avatar"),
                  ) {
                    ProfileAvatar(
                      profileName = uiState.profileName,
                      localAvatarPath = uiState.localAvatarPath,
                      avatarUpdatedAt = uiState.avatarUpdatedAt,
                      googlePhotoUrl = uiState.googlePhotoUrl,
                      size = 36.dp,
                    )
                  }
                },
              )
            }
          },
          bottomBar = {
            if (!useNavigationRail && !isFullScreenProfile && !isImeVisible) {
              NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                navItems.forEach { item ->
                  val selected = currentRoute == item.route
                  val label = navLabelForRoute(item.route)
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToTab(item.route) },
                    alwaysShowLabel = true,
                    icon = {
                      Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = label,
                      )
                    },
                    label = {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag(item.testTag),
                  )
                }
              }
            }
          },
          floatingActionButton = {
            if (
              !isImeVisible &&
                !useNavigationRail &&
                !isFullScreenProfile &&
                currentRoute != ROUTE_SETTINGS &&
                currentRoute != ROUTE_TASKS
            ) {
              if (currentRoute == ROUTE_SHOPPING) {
                ExtendedFloatingActionButton(
                  onClick = {
                    editingShoppingItem = null
                    showShoppingDialog = true
                  },
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                  elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                  modifier = Modifier.testTag("fab_add_shopping"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.fabAddItemLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              } else {
                Box {
                  LargeFloatingActionButton(
                    onClick = {
                      editingExpense = null
                      editingIncome = null
                      showExpenseSheet = true
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.size(58.dp).testTag("fab_add_expense"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = strings.addExpenseCd,
                      modifier = Modifier.size(30.dp),
                    )
                  }
                  if (uiState.hasUnsavedNewExpenseDraft) {
                    Box(
                      modifier =
                        Modifier.align(Alignment.TopEnd)
                          .padding(top = 4.dp, end = 4.dp)
                          .size(14.dp)
                          .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                          .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                          .testTag("fab_draft_dot")
                    )
                  }
                }
              }
            }
          },
        ) { innerPadding ->
          NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = if (isFullScreenProfile) Modifier else Modifier.padding(innerPadding),
          ) {
            composable(ROUTE_HOME) {
              HomeScreen(
                uiState = uiState,
                onToggleShowAllMonth = viewModel::setHomeShowAllMonth,
                onShiftMonth = viewModel::shiftSelectedPeriod,
                onSelectCategoryFilter = viewModel::setCategoryFilterKey,
                onSearchQueryChange = viewModel::setSearchQuery,
                onQuickAddExpense = {
                  editingExpense = null
                  editingIncome = null
                  showExpenseSheet = true
                },
                onEditExpense = { exp ->
                  editingIncome = null
                  editingExpense = exp
                  showExpenseSheet = true
                },
                onDeleteExpense = { exp -> pendingDeleteExpense = exp },
                onSetOrEditBudget = {
                  if (uiState.activeOpenPeriod.id > 0L) {
                    viewModel.selectPeriodById(uiState.activeOpenPeriod.id)
                  }
                  showBudgetDialog = true
                },
              )
            }
            composable(ROUTE_SHOPPING) {
              ShoppingListScreen(
                uiState = uiState,
                onAddShoppingItem = {
                  editingShoppingItem = null
                  showShoppingDialog = true
                },
                onToggleBought = viewModel::toggleShoppingItemBought,
                onEditItem = { item ->
                  editingShoppingItem = item
                  showShoppingDialog = true
                },
                onDeleteItem = viewModel::deleteShoppingItem,
                onClearBoughtItems = { showClearBoughtConfirm = true },
              )
            }
            composable(ROUTE_TASKS) {
              TasksScreen(
                uiState = uiState,
                onSaveTodo = viewModel::saveTodoItem,
                onToggleTodoDone = viewModel::toggleTodoItemDone,
                onUpdateTodoReminder = viewModel::updateTodoReminder,
                onDeleteTodo = viewModel::deleteTodoItem,
                onEnsureNotificationPermission = ensureNotificationPermission,
                onRequestNotificationPermissionExplicit = requestNotificationPermissionExplicit,
                requestedTaskId = requestedTaskId,
                onConsumeRequestedTaskId = onConsumeRequestedTaskId,
              )
            }
            composable(ROUTE_REPORT) {
              MonthlyReportScreen(
                uiState = uiState,
                onShiftMonth = viewModel::shiftSelectedPeriod,
                onSetOrEditBudget = { showBudgetDialog = true },
                onSelectPieRange = viewModel::setPieChartDateRange,
                onSelectCustomPieRange = viewModel::setPieChartCustomDateRange,
                onOpenPdfDialog = {
                  viewModel.resetPdfReportState()
                  showPdfDialog = true
                },
                onUpdateCategoryBudget = viewModel::updateCategoryBudget,
                onEditIncome = { inc ->
                  editingExpense = null
                  editingIncome = inc
                  showExpenseSheet = true
                },
                onDeleteIncome = { inc -> pendingDeleteIncome = inc },
                onOpenClosePeriodSheet = { showClosePeriodSheet = true },
                onOpenPeriodHistory = {
                  navController.navigate(ROUTE_PERIOD_HISTORY) { launchSingleTop = true }
                },
                onOpenYearlyReport = {
                  navController.navigate(ROUTE_YEARLY_REPORT) { launchSingleTop = true }
                },
                onOpenSearch = {
                  navController.navigate(ROUTE_SEARCH) { launchSingleTop = true }
                },
                onOpenShops = {
                  navController.navigate(ROUTE_SHOPS) { launchSingleTop = true }
                },
                onOpenPayShops = {
                  navController.navigate(ROUTE_PAY_SHOPS) { launchSingleTop = true }
                },
              )
            }
            composable(ROUTE_SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                isDarkMode = isDark,
                onToggleTheme = { viewModel.toggleTheme(isDark) },
                onSelectLanguage = viewModel::setLanguage,
                onSetPin = viewModel::setPinLock,
                onVerifyCurrentPin = viewModel::verifyPin,
                onDisablePinLock = viewModel::disablePinLock,
                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                onLockNow = viewModel::lockAppNow,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                onSignInGoogle = viewModel::signInWithGoogle,
                onSignOutGoogle = viewModel::signOutGoogle,
                onSelectAutoBackupFrequency = viewModel::setAutoBackupFrequency,
                onBackupToDriveNow = { viewModel.backupNowToGoogleDrive(context) },
                onRestoreFromDrive = { viewModel.restoreFromGoogleDrive(context) },
                onExportBackupUri = viewModel::exportBackupToUri,
                onExportCsvUri = viewModel::exportCsvToUri,
                onPrepareRestoreUri = viewModel::prepareRestoreFromUri,
                onConfirmRestore = viewModel::confirmRestore,
                onCancelRestore = viewModel::cancelRestore,
                onSaveCategory = viewModel::saveCategory,
                onToggleCategoryHidden = viewModel::toggleCategoryHidden,
                onReorderCategories = viewModel::reorderCategories,
                onDeleteCategoryAndReassign = viewModel::deleteCustomCategoryAndReassign,
                onResetDefaultCategory = viewModel::resetDefaultCategory,
                onOpenPdfDialog = {
                  viewModel.resetPdfReportState()
                  showPdfDialog = true
                },
                onRequestNotificationPermission = requestNotificationPermissionExplicit,
                onShowMessage = { msg ->
                  coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                  }
                },
                onOpenRecurringExpenses = {
                  navController.navigate(ROUTE_RECURRING) { launchSingleTop = true }
                },
                onSetCategoryBudgetAlertsEnabled = viewModel::setCategoryBudgetAlertsEnabled,
                onSaveCategoryWithType = { id, key, bn, en, icon, color, place, placeholder, isInc ->
                  viewModel.saveCategory(
                    editingId = id,
                    editingKey = key,
                    nameBn = bn,
                    nameEn = en,
                    iconKey = icon,
                    colorHex = color,
                    placeLabel = place,
                    namePlaceholder = placeholder,
                    isIncome = isInc,
                  )
                },
                onUpdateCategoryBudget = viewModel::updateCategoryBudget,
                onOpenClosePeriodSheet = { showClosePeriodSheet = true },
                onReopenLastClosedPeriod = { viewModel.undoReopenLastPeriod(mergeConfirmed = false) },
                onSetExpectedSalaryDay = viewModel::setExpectedSalaryDay,
                onOpenPeriodHistory = {
                  navController.navigate(ROUTE_PERIOD_HISTORY) { launchSingleTop = true }
                },
                onSetStartWithBalanceHidden = viewModel::setStartWithBalanceHidden,
                onSetBackupIncludePhotos = viewModel::setBackupIncludePhotos,
                onOpenCsvImport = {
                  navController.navigate(ROUTE_CSV_IMPORT) { launchSingleTop = true }
                },
              )
            }
            composable(ROUTE_CSV_IMPORT) {
              CsvImportScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                onLoadDuplicateKeys = viewModel::getCsvDuplicateKeysSnapshot,
                onExecuteImport = viewModel::executeCsvImport,
                onUndoLastImport = viewModel::undoLastCsvImport,
              )
            }
            composable(ROUTE_SEARCH) {
              SearchFilterScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onUpdateCriteria = viewModel::updateSearchCriteria,
                onResetCriteria = viewModel::resetSearchCriteria,
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onEditExpense = { exp ->
                  editingIncome = null
                  editingExpense = exp
                  showExpenseSheet = true
                },
                onEditIncome = { inc ->
                  editingExpense = null
                  editingIncome = inc
                  showExpenseSheet = true
                },
              )
            }
            composable(ROUTE_PERIOD_HISTORY) {
              PeriodHistoryScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSelectPeriod = { periodId ->
                  viewModel.selectPeriodById(periodId)
                  navController.popBackStack()
                  navigateToTab(ROUTE_REPORT)
                },
                onUpdatePeriodBoundaries = viewModel::updatePeriodBoundaries,
                onReopenLastPeriod = { viewModel.undoReopenLastPeriod(mergeConfirmed = false) },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
              )
            }
            composable(ROUTE_YEARLY_REPORT) {
              YearlyReportScreen(
                uiState = uiState,
                yearlyPdfState = yearlyPdfReportState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onGenerateYearlyPdf = { viewModel.generateYearlyPdfReport(context) },
                onResetYearlyPdfState = viewModel::resetYearlyPdfReportState,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                onNotifyMessage = viewModel::notifySnackbarMessage,
              )
            }
            composable(ROUTE_RECURRING) {
              RecurringExpensesScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSaveRule = viewModel::saveRecurringRule,
                onTogglePaused = viewModel::toggleRecurringRulePaused,
                onDeleteRule = viewModel::deleteRecurringRule,
              )
            }
            composable(ROUTE_PROFILE) {
              ProfileScreen(
                uiState = uiState,
                isDarkMode = isDark,
                onNavigateBack = { navController.popBackStack() },
                onSaveProfileName = viewModel::saveProfileName,
                onSaveDefaultBudget = viewModel::saveDefaultMonthlyBudget,
                onPickAvatarUri = viewModel::savePickedAvatar,
                onRemoveCustomAvatar = viewModel::removeCustomAvatar,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                onSignInGoogle = viewModel::signInWithGoogle,
                onSignOutGoogle = viewModel::signOutGoogle,
                onSelectAutoBackupFrequency = viewModel::setAutoBackupFrequency,
                onBackupToDriveNow = { viewModel.backupNowToGoogleDrive(context) },
                onRestoreFromDrive = { viewModel.restoreFromGoogleDrive(context) },
                onConfirmRestore = viewModel::confirmRestore,
                onCancelRestore = viewModel::cancelRestore,
                onSelectLanguage = viewModel::setLanguage,
                onToggleTheme = { viewModel.toggleTheme(isDark) },
                onOpenSecuritySettings = {
                  navController.popBackStack()
                  navigateToTab(ROUTE_SETTINGS)
                },
                onOpenManualBackupSettings = {
                  navController.popBackStack()
                  navigateToTab(ROUTE_SETTINGS)
                },
                onExportCsvUri = viewModel::exportCsvToUri,
                onDeleteAllData = { ctx ->
                  viewModel.deleteAllData(ctx)
                  navController.popBackStack(ROUTE_HOME, inclusive = false)
                },
              )
            }
            composable(ROUTE_AMAR_TAKA) {
              AmarTakaHubScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onOpenWallets = {
                  navController.navigate(ROUTE_WALLETS) { launchSingleTop = true }
                },
                onOpenSavingsGoals = {
                  navController.navigate(ROUTE_SAVINGS_GOALS) { launchSingleTop = true }
                },
                onOpenDebts = {
                  navController.navigate(ROUTE_DEBTS) { launchSingleTop = true }
                },
                onOpenShops = {
                  navController.navigate(ROUTE_SHOPS) { launchSingleTop = true }
                },
              )
            }
            composable(ROUTE_WALLETS) {
              WalletsScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onOpenWalletDetail = { walletId ->
                  navController.navigate("wallet_detail/$walletId") { launchSingleTop = true }
                },
                onSaveWallet = viewModel::saveWallet,
                onSetWalletArchived = viewModel::setWalletArchived,
                onReorderWallets = viewModel::reorderWallets,
                onTransfer = { fromId, toId, amount, fee, dateIso, note ->
                  viewModel.saveWalletTransfer(
                    fromWalletId = fromId,
                    toWalletId = toId,
                    amount = amount,
                    fee = fee,
                    dateIso = dateIso,
                    note = note,
                  )
                },
              )
            }
            composable(
              route = ROUTE_WALLET_DETAIL,
              arguments = listOf(navArgument("walletId") { type = NavType.LongType }),
            ) { entry ->
              val walletId = entry.arguments?.getLong("walletId") ?: WalletEntity.DEFAULT_WALLET_ID
              WalletDetailScreen(
                walletId = walletId,
                uiState = uiState,
                onLoadLedger = viewModel::buildWalletLedger,
                onDeleteTransfer = viewModel::deleteWalletTransfer,
                onNavigateBack = { navController.popBackStack() },
              )
            }
            composable(ROUTE_SAVINGS_GOALS) {
              SavingsGoalsScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onSaveGoal = viewModel::saveSavingsGoal,
                onSaveTransaction = { goalId, txType, walletId, amount, dateIso, note ->
                  viewModel.saveSavingsTransaction(
                    goalId = goalId,
                    txType = txType,
                    walletId = walletId,
                    amount = amount,
                    dateIso = dateIso,
                    note = note,
                  )
                },
                onDeleteTransaction = viewModel::deleteSavingsTransaction,
                onSetCompleted = viewModel::setSavingsGoalCompleted,
                onSetArchived = viewModel::setSavingsGoalArchived,
                onDeleteGoal = viewModel::deleteSavingsGoal,
              )
            }
            composable(ROUTE_DEBTS) {
              DebtLedgerScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onSetFilter = viewModel::setDebtFilter,
                onSearchQueryChange = viewModel::setDebtSearchQuery,
                onOpenPerson = { personKey ->
                  navController.navigate("debt_person/${Uri.encode(personKey)}") {
                    launchSingleTop = true
                  }
                },
                onSaveDebt = viewModel::saveDebt,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
              )
            }
            composable(
              route = ROUTE_DEBT_PERSON,
              arguments = listOf(navArgument("personKey") { type = NavType.StringType }),
            ) { entry ->
              val encodedKey = entry.arguments?.getString("personKey").orEmpty()
              val personKey = Uri.decode(encodedKey)
              DebtPersonDetailScreen(
                personKey = personKey,
                uiState = uiState,
                onFormatShareText = viewModel::formatDebtShareText,
                onSaveDebt = viewModel::saveDebt,
                onDeleteDebt = { debt -> viewModel.deleteDebt(debt.id) },
                onSaveRepayment = viewModel::saveDebtRepayment,
                onDeletePayment = viewModel::deleteDebtPayment,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                onNavigateBack = { navController.popBackStack() },
              )
            }
            composable(ROUTE_SHOPS) {
              ShopsScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                onSearchQueryChange = viewModel::setShopSearchQuery,
                onOpenShopDetail = { shopId ->
                  navController.navigate("shop_detail/$shopId") { launchSingleTop = true }
                },
                onOpenPayShopsAfterSalary = {
                  navController.navigate(ROUTE_PAY_SHOPS) { launchSingleTop = true }
                },
                onSaveShop = { editingId, name, type, phone, creditLimit, dueDateIso, notes, photos ->
                  viewModel.saveShop(
                    editingId = editingId,
                    name = name,
                    type = type,
                    phone = phone,
                    creditLimit = creditLimit,
                    dueDateIso = dueDateIso,
                    notes = notes,
                    photos = photos,
                  )
                },
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
              )
            }
            composable(
              route = ROUTE_SHOP_DETAIL,
              arguments = listOf(navArgument("shopId") { type = NavType.LongType }),
            ) { entry ->
              val shopId = entry.arguments?.getLong("shopId") ?: 0L
              ShopDetailScreen(
                shopId = shopId,
                uiState = uiState,
                shopPdfState = shopPdfReportState,
                onNavigateBack = { navController.popBackStack() },
                onSaveShop = { editingId, name, type, phone, creditLimit, dueDateIso, notes, photos ->
                  viewModel.saveShop(
                    editingId = editingId,
                    name = name,
                    type = type,
                    phone = phone,
                    creditLimit = creditLimit,
                    dueDateIso = dueDateIso,
                    notes = notes,
                    photos = photos,
                  )
                },
                onSetArchived = viewModel::setShopArchived,
                onDeleteShop = { id ->
                  viewModel.deleteShop(id)
                  navController.popBackStack()
                },
                onSavePayment = viewModel::saveShopPayment,
                onDeletePayment = viewModel::deleteShopPayment,
                onEditExpense = { exp ->
                  editingIncome = null
                  editingExpense = exp
                  showExpenseSheet = true
                },
                onFormatShareText = viewModel::formatShopShareText,
                onGenerateShopPdf = { summary -> viewModel.generateShopStatementPdf(context, summary) },
                onResetShopPdf = viewModel::resetShopStatementPdfState,
                onNotifyMessage = viewModel::notifySnackbarMessage,
                onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
              )
            }
            composable(ROUTE_PAY_SHOPS) {
              PayShopsAfterSalaryScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onConfirmBatchPay = viewModel::payMultipleShopsBatch,
              )
            }
          }
        }
      }

      if (showExpenseSheet) {
        val targetDraft =
          editingExpense?.let { uiState.editExpenseDrafts[it.id] } ?: uiState.newExpenseDraft
        val targetIncomeDraft =
          editingIncome?.let { uiState.editIncomeDrafts[it.id] } ?: uiState.newIncomeDraft
        ExpenseEntrySheet(
          editingExpense = editingExpense,
          restoredDraft = targetDraft,
          categories = uiState.entryCategories,
          fullCategories = uiState.categories,
          recentExpenseSuggestions = uiState.recentExpenseSuggestions,
          onCreateCategory = { nameBn, nameEn, iconKey, colorHex, placeLabel, namePlaceholder ->
            viewModel.createOrUpdateCategorySuspend(
              nameBn = nameBn,
              nameEn = nameEn,
              iconKey = iconKey,
              colorHex = colorHex,
              placeLabel = placeLabel,
              namePlaceholder = namePlaceholder,
            )
          },
          onDraftChange = { draft ->
            viewModel.saveExpenseDraft(editingExpense?.id, draft)
          },
          onClearDraft = {
            viewModel.clearExpenseDraft(editingExpense?.id)
          },
          onDismiss = {
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          onSave = { id, amount, itemName, categoryKey, place, note, dateIso, isNeeded ->
            viewModel.saveExpense(id, amount, itemName, categoryKey, place, note, dateIso, isNeeded)
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          editingIncome = editingIncome,
          restoredIncomeDraft = targetIncomeDraft,
          incomeCategories = uiState.entryIncomeCategories,
          fullIncomeCategories = uiState.incomeCategories,
          onCreateIncomeCategory = { nameBn, nameEn, iconKey, colorHex, placeLabel, namePlaceholder ->
            viewModel.createOrUpdateCategorySuspend(
              nameBn = nameBn,
              nameEn = nameEn,
              iconKey = iconKey,
              colorHex = colorHex,
              placeLabel = placeLabel,
              namePlaceholder = namePlaceholder,
              isIncome = true,
            )
          },
          onIncomeDraftChange = { draft ->
            viewModel.saveIncomeDraft(editingIncome?.id, draft)
          },
          onClearIncomeDraft = {
            viewModel.clearIncomeDraft(editingIncome?.id)
          },
          onSaveIncome = { id, amount, sourceName, categoryKey, note, dateIso ->
            viewModel.saveIncome(id, amount, sourceName, categoryKey, note, dateIso)
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          onSaveExpenseWithRepeat = { id, amount, itemName, categoryKey, place, note, dateIso, isNeeded, repeatMonthly ->
            viewModel.saveExpense(
              editingId = id,
              amount = amount,
              itemName = itemName,
              categoryKey = categoryKey,
              place = place,
              note = note,
              dateIso = dateIso,
              isNeeded = isNeeded,
              repeatMonthly = repeatMonthly,
            )
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          onSaveExpenseWithRepeatAndPhotos = { id, amount, itemName, categoryKey, place, note, dateIso, isNeeded, repeatMonthly, receiptPhotos ->
            viewModel.saveExpense(
              editingId = id,
              amount = amount,
              itemName = itemName,
              categoryKey = categoryKey,
              place = place,
              note = note,
              dateIso = dateIso,
              isNeeded = isNeeded,
              repeatMonthly = repeatMonthly,
              receiptPhotos = receiptPhotos,
            )
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
          wallets =
            uiState.walletOverview.activeSummaries
              .map { it.wallet }
              .ifEmpty { listOf(WalletEntity.defaultCashWallet()) },
          lastUsedWalletId = uiState.lastUsedWalletId,
          shops = uiState.shopOverview.activeSummaries.map { it.shop },
          creditItemSuggestions = uiState.creditItemSuggestions,
          onLoadCreditDetails = viewModel::loadCreditDetailsForExpense,
          onCreateQuickShop = { name, type, phone, limit, onCreated ->
            viewModel.saveShop(
              editingId = null,
              name = name,
              type = type,
              phone = phone,
              creditLimit = limit,
              dueDateIso = null,
              notes = "",
              photos = emptyList(),
              onSaved = onCreated,
            )
          },
          onSaveExpenseFull = {
            id,
            amount,
            itemName,
            categoryKey,
            place,
            note,
            dateIso,
            isNeeded,
            repeatMonthly,
            receiptPhotos,
            walletId,
            isCreditPurchase,
            creditShopId,
            creditItems ->
            viewModel.saveExpense(
              editingId = id,
              amount = amount,
              itemName = itemName,
              categoryKey = categoryKey,
              place = place,
              note = note,
              dateIso = dateIso,
              isNeeded = isNeeded,
              repeatMonthly = repeatMonthly,
              receiptPhotos = receiptPhotos,
              walletId = walletId,
              isCreditPurchase = isCreditPurchase,
              creditShopId = creditShopId,
              creditItems = creditItems,
            )
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
          onSaveIncomeWithWallet = { id, amount, sourceName, categoryKey, note, dateIso, walletId ->
            viewModel.saveIncome(
              editingId = id,
              amount = amount,
              sourceName = sourceName,
              categoryKey = categoryKey,
              note = note,
              dateIso = dateIso,
              walletId = walletId,
            )
            showExpenseSheet = false
            editingExpense = null
            editingIncome = null
          },
        )
      }

      if (showShoppingDialog) {
        ShoppingItemDialog(
          editingItem = editingShoppingItem,
          categories = uiState.visibleCategories,
          onDismiss = {
            showShoppingDialog = false
            editingShoppingItem = null
          },
          onSave = { id, name, price, categoryKey, place, isBought, linkedId ->
            viewModel.saveShoppingItem(id, name, price, categoryKey, place, isBought, linkedId)
            showShoppingDialog = false
            editingShoppingItem = null
          },
        )
      }

      if (showBudgetDialog) {
        BudgetSetDialog(
          yearMonth = uiState.selectedYearMonth,
          currentLimit = uiState.monthlyBudget?.limitAmount,
          titleOverride = uiState.selectedPeriodLabel.ifBlank { null },
          onDismiss = { showBudgetDialog = false },
          onSave = { limit ->
            viewModel.setMonthlyBudget(limit)
            showBudgetDialog = false
          },
        )
      }

      if (showPdfDialog) {
        MonthlyPdfDialog(
          initialYearMonth = uiState.selectedYearMonth,
          pdfState = pdfReportState,
          periodLabel = uiState.selectedPeriodLabel.ifBlank { null },
          onShiftPeriod = viewModel::shiftSelectedPeriod,
          canPrevPeriod = uiState.canSelectPrevPeriod,
          canNextPeriod = uiState.canSelectNextPeriod,
          onGeneratePdf = { ym, includeList, includePhotos, includeAmarTaka ->
            viewModel.generateMonthlyPdfReport(
              context = context,
              yearMonth = ym,
              includeExpenseList = includeList,
              periodIdOverride = uiState.selectedPeriod.id,
              includeReceiptPhotos = includePhotos,
              includeAmarTakaSummary = includeAmarTaka,
            )
          },
          onResetState = viewModel::resetPdfReportState,
          onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
          onNotifyMessage = viewModel::notifySnackbarMessage,
          onDismiss = { showPdfDialog = false },
        )
      }

      if (showClosePeriodSheet) {
        val openMetrics =
          uiState.periodMetricsList.firstOrNull { it.period.id == uiState.activeOpenPeriod.id }
        ClosePeriodSheet(
          openPeriod = uiState.activeOpenPeriod,
          metrics = openMetrics,
          defaultBudget = uiState.defaultMonthlyBudget,
          todayIso = uiState.todayIso,
          hideBalance = uiState.isBalanceHidden,
          onDismiss = { showClosePeriodSheet = false },
          onConfirmClose = { closingDateIso, nextBudget, carryOver ->
            viewModel.closeCurrentPeriod(closingDateIso, nextBudget, carryOver)
            showClosePeriodSheet = false
          },
          creditSpent = uiState.homePeriodCreditSpent,
          cashSpent = uiState.homePeriodCashSpent,
          shopOverview = uiState.shopOverview,
          onNavigateToPayShops = {
            showClosePeriodSheet = false
            navController.navigate(ROUTE_PAY_SHOPS) { launchSingleTop = true }
          },
        )
      }

      uiState.pendingUndoMergeConfirmation?.let { info ->
        UndoCloseMergeDialog(
          info = info,
          onDismiss = viewModel::dismissUndoMergeConfirmation,
          onConfirmMerge = { viewModel.undoReopenLastPeriod(mergeConfirmed = true) },
        )
      }

      pendingDeleteExpense?.let { exp ->
        val amountText = BengaliFormatters.formatTaka(exp.amount, language = lang)
        val resolvedCatLabel =
          CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, uiState.categories)
            .label(lang)
        val entryLabel = exp.itemName.ifBlank { resolvedCatLabel }
        DeleteConfirmDialog(
          title = strings.deleteExpenseTitle,
          message = "$entryLabel ($amountText) ${strings.deleteExpenseWarningSuffix}",
          onDismiss = { pendingDeleteExpense = null },
          onConfirm = {
            viewModel.deleteExpense(exp)
            pendingDeleteExpense = null
          },
        )
      }

      pendingDeleteIncome?.let { inc ->
        val amountText = BengaliFormatters.formatTaka(inc.amount, language = lang)
        val resolvedCatLabel =
          CategoryCatalog.resolveForIncome(inc.categoryId, inc.category, uiState.incomeCategories)
            .label(lang)
        val entryLabel = inc.sourceName.ifBlank { resolvedCatLabel }
        DeleteConfirmDialog(
          title = strings.deleteIncomeTitle,
          message = "$entryLabel ($amountText) ${strings.deleteExpenseWarningSuffix}",
          onDismiss = { pendingDeleteIncome = null },
          onConfirm = {
            viewModel.deleteIncome(inc)
            pendingDeleteIncome = null
          },
        )
      }

      if (showClearBoughtConfirm) {
        DeleteConfirmDialog(
          title = strings.clearBoughtDialogTitle,
          message = strings.clearBoughtDialogMsg,
          onDismiss = { showClearBoughtConfirm = false },
          onConfirm = {
            viewModel.clearBoughtShoppingItems()
            showClearBoughtConfirm = false
          },
        )
      }

      if (uiState.isProfileLoaded && uiState.profileName.isBlank()) {
        WelcomeNamePromptDialog(
          onConfirmName = { enteredName ->
            viewModel.saveProfileName(enteredName, showConfirmation = false)
          }
        )
      } else if (uiState.isProfileLoaded && uiState.profileName.isNotBlank() && uiState.needsFirstPeriodSetup) {
        FirstPeriodSetupDialog(
          defaultBudget = uiState.defaultMonthlyBudget,
          todayIso = uiState.todayIso,
          onConfirm = viewModel::completeInitialPeriodSetup,
        )
      }

      if (showNotificationRationaleDialog) {
        NotificationPermissionRationaleDialog(
          onDismiss = { showNotificationRationaleDialog = false },
          onAllowClick = {
            showNotificationRationaleDialog = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              showNotifPermDialogOnDeny = true
              viewModel.suppressNextAutoLock()
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
        )
      }
      if (showNotificationPermDialog) {
        NotificationPermissionDialog(
          onDismiss = { showNotificationPermDialog = false },
          onOpenSettings = {
            showNotificationPermDialog = false
            viewModel.suppressNextAutoLock()
            ReminderNotificationHelper.openAppNotificationSettings(context)
          },
        )
      }

      uiState.pendingDriveRestorePrompt?.let { prompt ->
        AlertDialog(
          onDismissRequest = viewModel::dismissPendingDriveRestorePrompt,
          title = {
            Text(
              text = strings.driveRestoreFoundTitle,
              style = MaterialTheme.typography.titleLarge,
            )
          },
          text = {
            Text(
              text = String.format(strings.driveRestoreFoundMsgFormat, prompt.modifiedLabel),
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          confirmButton = {
            Button(
              onClick = { viewModel.confirmPendingDriveRestorePrompt(context) },
              modifier = Modifier.testTag("drive_restore_prompt_yes_button"),
            ) {
              Text(strings.driveRestoreFoundYes)
            }
          },
          dismissButton = {
            TextButton(
              onClick = viewModel::dismissPendingDriveRestorePrompt,
              modifier = Modifier.testTag("drive_restore_prompt_no_button"),
            ) {
              Text(strings.driveRestoreFoundNo)
            }
          },
        )
      }
    }
  }
}
