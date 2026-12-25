package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.WorkerEntity
import com.example.data.model.ThemeMode
import com.example.ui.components.WorkerFormDialog
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RegisterGridScreen
import com.example.ui.screens.SalaryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkerDetailScreen
import com.example.ui.screens.WorkersScreen
import com.example.ui.theme.LabourRegisterTheme
import com.example.ui.viewmodel.RegisterViewModel

enum class RegisterTab(
    val title: String,
    val appBarTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", "Labour Register", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    ATTEND("Attend", "Daily Attendance", Icons.Filled.Checklist, Icons.Outlined.Checklist, "nav_attend"),
    REGISTER("Register", "Monthly Register", Icons.Filled.GridOn, Icons.Outlined.GridOn, "nav_register"),
    WORKERS("Workers", "Labourers", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_workers"),
    SALARY("Salary", "Salary & Payments", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_salary")
}

class MainActivity : ComponentActivity() {
    private val viewModel: RegisterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LabourRegisterTheme(darkTheme = isDark) {
                LabourRegisterApp(
                    viewModel = viewModel,
                    isDark = isDark
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabourRegisterApp(
    viewModel: RegisterViewModel,
    isDark: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(RegisterTab.HOME) }
    var activeWorkerDetailId by remember { mutableStateOf<Long?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    var showWorkerForm by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<WorkerEntity?>(null) }

    // SAF Document Launchers (Zero permissions!)
    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdfToUri(context, uri)
    }

    val excelExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) viewModel.exportExcelToUri(context, uri)
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.saveBackupToUri(context, uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreBackupFromUri(context, uri)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val triggerSavePdf = {
        pdfExportLauncher.launch("Labour_Register_${uiState.selectedMonth.toMonthKey()}.pdf")
    }
    val triggerSaveExcel = {
        excelExportLauncher.launch("Labour_Register_${uiState.selectedMonth.toMonthKey()}.xlsx")
    }
    val triggerAddWorker = {
        editingWorker = null
        showWorkerForm = true
    }

    // Secondary screens override the main shell cleanly with BackHandler inside each screen
    when {
        showSettings -> {
            Box(modifier = Modifier.fillMaxSize()) {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { showSettings = false },
                    onThemeModeChange = viewModel::setThemeMode,
                    onCurrencyChange = viewModel::setCurrencySymbol,
                    onWeeklyDaysBasisChange = viewModel::setWeeklyDaysBasis,
                    onMonthlyDaysBasisChange = viewModel::setMonthlyDaysBasis,
                    onWeeklyOffPaidChange = viewModel::setWeeklyOffPaid,
                    onHolidayPaidChange = viewModel::setHolidayPaid,
                    onSavePdf = triggerSavePdf,
                    onSharePdf = { viewModel.sharePdf(context) },
                    onSaveExcel = triggerSaveExcel,
                    onShareExcel = { viewModel.shareExcel(context) },
                    onCreateBackup = { backupLauncher.launch("labour_register_backup_${uiState.todayDate.toIsoString()}.json") },
                    onRestoreBackup = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }

        activeWorkerDetailId != null -> {
            Box(modifier = Modifier.fillMaxSize()) {
                WorkerDetailScreen(
                    workerId = activeWorkerDetailId!!,
                    uiState = uiState,
                    onBack = { activeWorkerDetailId = null },
                    onStepMonth = viewModel::stepMonth,
                    onEditWorker = { w ->
                        editingWorker = w
                        showWorkerForm = true
                    },
                    onDeleteWorker = viewModel::deleteWorker,
                    onMarkAttendance = viewModel::markAttendance,
                    onClearAttendance = viewModel::clearAttendance,
                    onSavePayment = viewModel::savePayment,
                    onTogglePaymentPaid = viewModel::togglePaymentPaidStatus,
                    onDeletePayment = viewModel::deletePayment
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }

        else -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            RegisterTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.background,
                        topBar = {
                            TopAppBar(
                                title = { Text(currentTab.appBarTitle) },
                                actions = {
                                    IconButton(
                                        onClick = { viewModel.toggleLightDark(isDark) },
                                        modifier = Modifier.testTag("toggle_theme_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            contentDescription = stringResource(R.string.cd_toggle_theme)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showSettings = true },
                                        modifier = Modifier.testTag("open_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = stringResource(R.string.cd_settings)
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                )
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    RegisterTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.title
                                                )
                                            },
                                            label = { Text(tab.title, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        },
                        floatingActionButton = {
                            if (currentTab == RegisterTab.WORKERS) {
                                FloatingActionButton(
                                    onClick = triggerAddWorker,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("add_worker_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.cd_add_worker)
                                    )
                                }
                            }
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) { tab ->
                            when (tab) {
                                RegisterTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    onNavigateToAttendance = { currentTab = RegisterTab.ATTEND },
                                    onNavigateToRegister = { currentTab = RegisterTab.REGISTER },
                                    onNavigateToWorkers = { currentTab = RegisterTab.WORKERS },
                                    onNavigateToSalary = { currentTab = RegisterTab.SALARY },
                                    onOpenWorkerDetail = { activeWorkerDetailId = it },
                                    onAddWorker = triggerAddWorker,
                                    onExportPdf = triggerSavePdf,
                                    onExportExcel = triggerSaveExcel
                                )

                                RegisterTab.ATTEND -> AttendanceScreen(
                                    uiState = uiState,
                                    onStepDate = viewModel::stepDate,
                                    onPickDate = viewModel::selectDate,
                                    onMarkAttendance = viewModel::markAttendance,
                                    onClearAttendance = viewModel::clearAttendance,
                                    onMarkAllPresent = viewModel::markAllPresentForSelectedDate,
                                    onAddWorker = triggerAddWorker,
                                    onOpenWorkerDetail = { activeWorkerDetailId = it }
                                )

                                RegisterTab.REGISTER -> RegisterGridScreen(
                                    uiState = uiState,
                                    onStepMonth = viewModel::stepMonth,
                                    onMarkAttendance = viewModel::markAttendance,
                                    onClearAttendance = viewModel::clearAttendance,
                                    onExportPdf = triggerSavePdf,
                                    onExportExcel = triggerSaveExcel,
                                    onAddWorker = triggerAddWorker,
                                    onOpenWorkerDetail = { activeWorkerDetailId = it }
                                )

                                RegisterTab.WORKERS -> WorkersScreen(
                                    uiState = uiState,
                                    onAddWorker = triggerAddWorker,
                                    onOpenWorkerDetail = { activeWorkerDetailId = it }
                                )

                                RegisterTab.SALARY -> SalaryScreen(
                                    uiState = uiState,
                                    onStepMonth = viewModel::stepMonth,
                                    onSavePayment = viewModel::savePayment,
                                    onTogglePaymentPaid = viewModel::togglePaymentPaidStatus,
                                    onDeletePayment = viewModel::deletePayment,
                                    onOpenWorkerDetail = { activeWorkerDetailId = it },
                                    onAddWorker = triggerAddWorker
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWorkerForm) {
        WorkerFormDialog(
            existing = editingWorker,
            currencySymbol = uiState.settings.currencySymbol,
            weeklyDaysBasis = uiState.settings.weeklyDaysBasis,
            onDismiss = {
                showWorkerForm = false
                editingWorker = null
            },
            onSave = { id, name, phone, role, type, wage, otRate, prevBal, policy ->
                viewModel.saveWorker(
                    id = id,
                    name = name,
                    phone = phone,
                    role = role,
                    salaryType = type,
                    wageAmount = wage,
                    otHourlyRate = otRate,
                    previousPendingBalance = prevBal,
                    paidLeavePolicy = policy
                )
            }
        )
    }
}
