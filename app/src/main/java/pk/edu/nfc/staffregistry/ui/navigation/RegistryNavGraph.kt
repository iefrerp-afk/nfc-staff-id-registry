package pk.edu.nfc.staffregistry.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.sync.LivePortalScreen
import pk.edu.nfc.staffregistry.sync.PortalSyncClient
import pk.edu.nfc.staffregistry.sync.PortalSyncDialog
import pk.edu.nfc.staffregistry.sync.PortalSyncPrefs
import pk.edu.nfc.staffregistry.sync.syncWebStaffIntoRoom
import pk.edu.nfc.staffregistry.ui.screens.AlertsToolsScreen
import pk.edu.nfc.staffregistry.ui.screens.DashboardScreen
import pk.edu.nfc.staffregistry.ui.screens.EnrollScreen
import pk.edu.nfc.staffregistry.ui.screens.HistoricalLedgerScreen
import pk.edu.nfc.staffregistry.ui.screens.StaffDetailScreen
import pk.edu.nfc.staffregistry.ui.screens.StaffListScreen
import pk.edu.nfc.staffregistry.ui.viewmodel.RegistryViewModel

enum class BottomNavTab(
    val route: String,
    val label: String,
    val topBarTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", "NFC Staff ID Registry", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    STAFF("staff", "Staff", "Staff Master & Offboarding", Icons.Filled.Badge, Icons.Outlined.Badge),
    ALL_IDS("all_ids", "All IDs", "Complete 451 Ledger", Icons.Filled.History, Icons.Outlined.History),
    ENROLL("enroll", "Enroll", "Enroll & ID Lookup", Icons.Filled.PersonAdd, Icons.Outlined.PersonAdd),
    ALERTS("alerts", "Alerts", "Alerts, Offboarding & Tools", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive)
}

private const val ROUTE_STAFF_DETAIL = "staff_detail/{personalNo}"
private const val ROUTE_LIVE_PORTAL = "live_portal"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistryAppScaffold(vm: RegistryViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val context = LocalContext.current
    val syncPrefs = remember(context) { PortalSyncPrefs(context.applicationContext) }
    val syncClient = remember(syncPrefs) { PortalSyncClient(syncPrefs) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var portalTargetUrl by remember { mutableStateOf(syncPrefs.baseUrl) }

    val isSeeding by vm.isSeeding.collectAsStateWithLifecycle()
    val kpis by vm.dashboardKpis.collectAsStateWithLifecycle()
    val staffMaster by vm.staffMaster.collectAsStateWithLifecycle()
    val historicalIds by vm.historicalIds.collectAsStateWithLifecycle()
    val newEnrollments by vm.newEnrollments.collectAsStateWithLifecycle()
    val blockedConflicts by vm.blockedConflicts.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val seedVersion by vm.seedVersion.collectAsStateWithLifecycle()
    val staffEmpFilter by vm.staffEmploymentFilter.collectAsStateWithLifecycle()
    val staffDeptFilter by vm.staffDepartmentFilter.collectAsStateWithLifecycle()
    val staffChipFilter by vm.staffFilterChip.collectAsStateWithLifecycle()
    val enrollSubTab by vm.enrollSubTab.collectAsStateWithLifecycle()
    val openEnrollTrigger by vm.openEnrollModalTrigger.collectAsStateWithLifecycle()
    val alertsSubTab by vm.alertsSubTab.collectAsStateWithLifecycle()
    val focusedHistoricalId by vm.focusedHistoricalId.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val pendingBackupPreview by vm.pendingBackupPreview.collectAsStateWithLifecycle()
    val pendingStaffImportPreview by vm.pendingStaffImportPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatusMessage()
    }

    fun navigateToTab(tab: BottomNavTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openLivePortal(targetUrl: String = syncPrefs.baseUrl) {
        portalTargetUrl = targetUrl
        navController.navigate(ROUTE_LIVE_PORTAL) {
            launchSingleTop = true
        }
    }

    val activeTab = BottomNavTab.entries.firstOrNull { it.route == currentRoute }
    val isLivePortal = currentRoute == ROUTE_LIVE_PORTAL
    val showBottomBar = activeTab != null || isLivePortal

    if (isSeeding) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(
                    text = "Upgrading & Loading Staff Registry v2.2...",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
        return
    }

    if (showSyncDialog) {
        PortalSyncDialog(
            prefs = syncPrefs,
            onDismiss = { showSyncDialog = false },
            onRunSync = {
                syncWebStaffIntoRoom(syncClient, syncPrefs) { items ->
                    vm.mergeRemoteStaffFromPortal(items)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (activeTab != null) {
                CenterAlignedTopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(onClick = { showSyncDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = "Sync From Web Portal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    title = {
                        Text(
                            text = activeTab.topBarTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(onClick = { openLivePortal() }) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Open Live Attendance Portal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        BottomNavTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavTab.DASHBOARD.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(BottomNavTab.DASHBOARD.route) {
                DashboardScreen(
                    kpis = kpis,
                    staffMaster = staffMaster,
                    onStaffClick = { pno -> navController.navigate("staff_detail/$pno") },
                    onQuickCheckNameOrId = {
                        vm.setEnrollSubTab(1)
                        navigateToTab(BottomNavTab.ENROLL)
                    },
                    onQuickEnrollNew = {
                        vm.triggerOpenEnrollModal()
                        navigateToTab(BottomNavTab.ENROLL)
                    },
                    onQuickFixMissing = {
                        vm.setAlertsSubTab(1)
                        navigateToTab(BottomNavTab.ALERTS)
                    },
                    onOpenConflicts = {
                        vm.setAlertsSubTab(0)
                        navigateToTab(BottomNavTab.ALERTS)
                    },
                    onOpenOffboarding = {
                        vm.setAlertsSubTab(2)
                        navigateToTab(BottomNavTab.ALERTS)
                    },
                    onOpenStaffActive = {
                        vm.setStaffEmploymentFilter(RegistryConstants.EMP_ACTIVE)
                        vm.setStaffDepartmentFilter("All Departments")
                        vm.setStaffFilterChip("All")
                        navigateToTab(BottomNavTab.STAFF)
                    },
                    onOpenStaffSynced = {
                        vm.setStaffEmploymentFilter(RegistryConstants.EMP_ACTIVE)
                        vm.setStaffDepartmentFilter("All Departments")
                        vm.setStaffFilterChip("Synced All 3")
                        navigateToTab(BottomNavTab.STAFF)
                    },
                    onDepartmentClick = { dept, includeLeft ->
                        vm.setStaffEmploymentFilter(if (includeLeft) "ALL" else RegistryConstants.EMP_ACTIVE)
                        vm.setStaffDepartmentFilter(dept)
                        vm.setStaffFilterChip("All")
                        navigateToTab(BottomNavTab.STAFF)
                    }
                )
            }

            composable(BottomNavTab.STAFF.route) {
                StaffListScreen(
                    staffList = staffMaster,
                    historicalIds = historicalIds,
                    selectedEmploymentFilter = staffEmpFilter,
                    selectedDepartment = staffDeptFilter,
                    selectedFilterChip = staffChipFilter,
                    onEmploymentFilterChange = { vm.setStaffEmploymentFilter(it) },
                    onDepartmentChange = { vm.setStaffDepartmentFilter(it) },
                    onFilterChipChange = { vm.setStaffFilterChip(it) },
                    onStaffClick = { pno -> navController.navigate("staff_detail/$pno") }
                )
            }

            composable(
                route = ROUTE_STAFF_DETAIL,
                arguments = listOf(navArgument("personalNo") { type = NavType.IntType })
            ) { entry ->
                val pno = entry.arguments?.getInt("personalNo") ?: -1
                val staff by vm.observeStaffById(pno).collectAsStateWithLifecycle(initialValue = null)
                val hist by vm.observeHistoricalById(pno).collectAsStateWithLifecycle(initialValue = null)
                val related by vm.observeRelatedConflicts(pno).collectAsStateWithLifecycle(initialValue = emptyList())

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    StaffDetailScreen(
                        staff = staff,
                        historical = hist,
                        relatedConflicts = related,
                        onBack = { navController.popBackStack() },
                        onSaveStaff = { updated, clearSpecial -> vm.updateStaff(updated, clearSpecial) },
                        onOffboardStaff = { id, status, exitDate -> vm.offboardStaff(id, status, exitDate) },
                        onUpdateOffboardingChecklist = { id, af4c, ckpg, jym, revoked ->
                            vm.updateOffboardingChecklist(id, af4c, ckpg, jym, revoked)
                        },
                        onToggleMachine = { id, code, enrolled -> vm.toggleStaffMachine(id, code, enrolled) },
                        onOpenInHistorical = { id ->
                            vm.setFocusedHistoricalId(id)
                            navigateToTab(BottomNavTab.ALL_IDS)
                        },
                        onOpenConflictsTab = {
                            vm.setAlertsSubTab(0)
                            navigateToTab(BottomNavTab.ALERTS)
                        },
                        onFeedback = { vm.showMessage(it) },
                        syncClient = syncClient,
                        syncPrefs = syncPrefs,
                        onOpenSyncSettings = { showSyncDialog = true },
                        onOpenWebCalendar = { personalNo ->
                            openLivePortal("${syncPrefs.baseUrl}/staff/$personalNo/")
                        }
                    )
                }
            }

            composable(ROUTE_LIVE_PORTAL) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    LivePortalScreen(
                        portalUrl = portalTargetUrl,
                        homeUrl = syncPrefs.baseUrl,
                        onOpenOfflineRegistry = { navigateToTab(BottomNavTab.STAFF) }
                    )
                }
            }

            composable(BottomNavTab.ALL_IDS.route) {
                HistoricalLedgerScreen(
                    historicalIds = historicalIds,
                    staffMaster = staffMaster,
                    blockedConflicts = blockedConflicts,
                    nextAvailableId = kpis.nextNewId,
                    focusedId = focusedHistoricalId,
                    onClearFocusedId = { vm.setFocusedHistoricalId(null) },
                    onOpenInStaffMaster = { pno -> navController.navigate("staff_detail/$pno") }
                )
            }

            composable(BottomNavTab.ENROLL.route) {
                EnrollScreen(
                    selectedSubTab = enrollSubTab,
                    onSubTabChange = { vm.setEnrollSubTab(it) },
                    openModalTrigger = openEnrollTrigger,
                    onConsumeModalTrigger = { vm.consumeEnrollModalTrigger() },
                    nextAvailableId = kpis.nextNewId,
                    newEnrollments = newEnrollments,
                    staffMaster = staffMaster,
                    historicalIds = historicalIds,
                    blockedConflicts = blockedConflicts,
                    onSaveEnrollment = { vm.saveNewEnrollment(it) },
                    onDeleteEnrollment = { vm.deleteNewEnrollment(it) },
                    onPromoteToMaster = { vm.promoteNewHire(it) },
                    onOpenStaffDetail = { pno -> navController.navigate("staff_detail/$pno") },
                    onOpenHistoricalId = { pno ->
                        vm.setFocusedHistoricalId(pno)
                        navigateToTab(BottomNavTab.ALL_IDS)
                    },
                    onFeedback = { vm.showMessage(it) }
                )
            }

            composable(BottomNavTab.ALERTS.route) {
                AlertsToolsScreen(
                    selectedSubTab = alertsSubTab,
                    onSubTabChange = { vm.setAlertsSubTab(it) },
                    conflicts = blockedConflicts,
                    staffMaster = staffMaster,
                    historicalIds = historicalIds,
                    filledNewHiresCount = kpis.filledNewHiresCount,
                    seedVersion = seedVersion,
                    themeMode = themeMode,
                    pendingBackupPreview = pendingBackupPreview,
                    pendingStaffImportPreview = pendingStaffImportPreview,
                    onSetConflictResolved = { id, resolved -> vm.setConflictResolved(id, resolved) },
                    onJumpToOfficialId = { officialId ->
                        val existsInMaster = staffMaster.any { it.personalNo == officialId }
                        if (existsInMaster) {
                            navController.navigate("staff_detail/$officialId")
                        } else {
                            vm.setFocusedHistoricalId(officialId)
                            navigateToTab(BottomNavTab.ALL_IDS)
                        }
                    },
                    onOpenStaffDetail = { pno -> navController.navigate("staff_detail/$pno") },
                    onToggleStaffMachine = { id, code, enrolled -> vm.toggleStaffMachine(id, code, enrolled) },
                    onUpdateOffboardingChecklist = { id, af4c, ckpg, jym, revoked ->
                        vm.updateOffboardingChecklist(id, af4c, ckpg, jym, revoked)
                    },
                    onExportJsonBackup = { vm.exportFullJsonBackup(it) },
                    onInspectBackupJson = { vm.inspectBackupJsonUri(it) },
                    onDismissBackupPreview = { vm.dismissBackupPreview() },
                    onConfirmRestoreBackup = { replaceAll -> vm.confirmRestoreBackup(replaceAll) },
                    onExportCsv = { uri, type -> vm.exportCsv(uri, type) },
                    onExportXlsx = { vm.exportFullXlsxWorkbook(it) },
                    onInspectStaffImport = { vm.inspectStaffImportUri(it) },
                    onDismissStaffImport = { vm.dismissStaffImportPreview() },
                    onConfirmStaffImport = { vm.confirmStaffImport() },
                    onSetThemeMode = { vm.setThemeMode(it) },
                    onSyncV22SeedKeepingEdits = { vm.syncLatestV22SeedKeepingEdits() },
                    onResetToOriginalSeed = { vm.resetToOriginalSeed() }
                )
            }
        }
    }
}
