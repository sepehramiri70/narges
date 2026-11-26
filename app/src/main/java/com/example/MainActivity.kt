package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.LocalPreferences
import com.example.data.PayrollRepository
import com.example.domain.AppThemeStyle
import com.example.domain.JalaliDate
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShiftEditorBottomSheet
import com.example.ui.theme.CaregiverPayrollTheme
import com.example.ui.viewmodel.PayrollUiState
import com.example.ui.viewmodel.PayrollViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    CALENDAR(R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    REPORTS(R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannels(this)
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val localPrefs = remember(context) { LocalPreferences(context) }
    var activeTheme by remember { mutableStateOf(localPrefs.getThemeStyle()) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CaregiverPayrollTheme(themeStyle = activeTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    val displayName = user.displayName
                        ?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "عضو خانواده"
                    AuthenticatedAppShell(
                        currentUserId = user.uid,
                        currentUserDisplayName = displayName,
                        userEmail = user.email,
                        onThemeChanged = { newStyle -> activeTheme = newStyle }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    currentUserDisplayName: String,
    userEmail: String?,
    onThemeChanged: (AppThemeStyle) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: PayrollViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val prefs = LocalPreferences(app)
                PayrollViewModel(
                    repository = PayrollRepository(db),
                    localPrefs = prefs,
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName,
                    onSettingsSynced = { synced ->
                        onThemeChanged(synced.resolvedTheme())
                        ReminderScheduler.syncSchedules(app, synced)
                    }
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var editingDate by remember { mutableStateOf<JalaliDate?>(null) }
    var showMultiDayLeaveSheet by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.notifyMessage("برای دریافت یادآور روزانه، دسترسی اعلان را در تنظیمات گوشی فعال کنید.")
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        requestNotificationPermissionIfNeeded()
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // BackHandler returns to HOME from secondary tabs
    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = uiState) {
                        is PayrollUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "در حال دریافت اطلاعات از فضای ابری...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        is PayrollUiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "خطا در ارتباط با سرور ابری",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (state.canLeaveSharedWorkspace) {
                                    Button(onClick = viewModel::leaveSharedWorkspace) {
                                        Text("بازگشت به فضای شخصی من")
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                Button(onClick = { signOut(credentialManager, scope) }) {
                                    Text("ورود مجدد با حساب گوگل")
                                }
                            }
                        }

                        is PayrollUiState.Ready -> {
                            when (currentTab) {
                                AppTab.HOME -> DashboardScreen(
                                    state = state,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onQuickLogToday = viewModel::quickLogToday,
                                    onOpenDateEditor = { date -> editingDate = date },
                                    onOpenMultiDayLeave = { showMultiDayLeaveSheet = true },
                                    onOpenCalendar = { currentTab = AppTab.CALENDAR },
                                    onOpenReports = { currentTab = AppTab.REPORTS },
                                    onOpenSettings = { currentTab = AppTab.SETTINGS }
                                )

                                AppTab.CALENDAR -> CalendarScreen(
                                    state = state,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onJumpToToday = viewModel::jumpToCurrentMonth,
                                    onSelectDate = { date -> editingDate = date },
                                    onOpenMultiDayLeave = { showMultiDayLeaveSheet = true }
                                )

                                AppTab.REPORTS -> ReportsScreen(
                                    state = state,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onMessage = viewModel::notifyMessage
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    userEmail = userEmail,
                                    onSaveSettings = viewModel::updateSettings,
                                    onSelectTheme = { style ->
                                        onThemeChanged(style)
                                        viewModel.updateTheme(style)
                                    },
                                    onCreateBackup = viewModel::createManualBackup,
                                    onCreateOrRotateInvite = viewModel::createOrRotateInviteCode,
                                    onDisableInvite = viewModel::disableInviteCode,
                                    onJoinFamilyByCode = viewModel::joinFamilyWorkspace,
                                    onLeaveSharedWorkspace = viewModel::leaveSharedWorkspace,
                                    onRemoveFamilyMember = viewModel::removeFamilyMember,
                                    onRequestNotificationPermission = { requestNotificationPermissionIfNeeded() },
                                    onSignOut = { signOut(credentialManager, scope) },
                                    onMessage = viewModel::notifyMessage
                                )
                            }

                            val targetDate = editingDate
                            if (targetDate != null) {
                                val existingRec = state.allShifts.firstOrNull { it.dateKey == targetDate.dateKey }
                                ShiftEditorBottomSheet(
                                    date = targetDate,
                                    existingRecord = existingRec,
                                    caregiverName = state.summary.caregiverName,
                                    dailyWage = state.summary.dailyWage,
                                    fridayWage = state.summary.fridayDailyWage,
                                    currencyUnit = state.summary.currencyUnit,
                                    onDismiss = { editingDate = null },
                                    onSave = { st, bonus, penalty, subCost, subName, note ->
                                        viewModel.saveShift(targetDate, st, bonus, penalty, subCost, subName, note)
                                        editingDate = null
                                    },
                                    onDelete = {
                                        viewModel.deleteShift(targetDate)
                                        editingDate = null
                                    }
                                )
                            }

                            if (showMultiDayLeaveSheet) {
                                val defaultStart = if (state.selectedMonth.year == state.today.year &&
                                    state.selectedMonth.month == state.today.month
                                ) {
                                    state.today.day
                                } else 1
                                com.example.ui.screens.MultiDayLeaveBottomSheet(
                                    yearMonth = state.selectedMonth,
                                    defaultStartDay = defaultStart,
                                    caregiverName = state.summary.caregiverName,
                                    currencyUnit = state.summary.currencyUnit,
                                    onDismiss = { showMultiDayLeaveSheet = false },
                                    onConfirm = { startDay, dayCount, totalCost, subName, includeFridays, note ->
                                        viewModel.recordMultiDayLeave(
                                            startDay = startDay,
                                            dayCount = dayCount,
                                            totalSubstituteCost = totalCost,
                                            substituteName = subName,
                                            includeFridays = includeFridays,
                                            note = note
                                        )
                                        showMultiDayLeaveSheet = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
