package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EquipmentEntity
import com.example.data.FaultReportEntity
import com.example.model.MainTab
import com.example.model.PhotoViewerPayload
import com.example.model.UserRole
import com.example.ui.components.LanguageSwitcherPills
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ColleaguesScreen
import com.example.ui.screens.FaultsScreen
import com.example.ui.screens.ItemsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.sheets.AddItemSheet
import com.example.ui.sheets.FullHistorySheet
import com.example.ui.sheets.MoveLocationSheet
import com.example.ui.sheets.RepairDispatchSheet
import com.example.ui.sheets.ReportFaultSheet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.viewmodel.FactoryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FactoryTrackerApp(viewModel: FactoryViewModel) {
    val isBootstrapped by viewModel.isBootstrapped.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val autoTranslate by viewModel.autoTranslateEnabled.collectAsStateWithLifecycle()
    val translationMap by viewModel.translationMap.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val equipment by viewModel.equipment.collectAsStateWithLifecycle()
    val faults by viewModel.faults.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val summaries by viewModel.colleagueSummaries.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadFaultsCount.collectAsStateWithLifecycle()
    val syncUrl by viewModel.syncUrl.collectAsStateWithLifecycle()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val lastMergeSummary by viewModel.lastMergeSummary.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current

    if (!isBootstrapped) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IndustrialBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = ElectricBlueBright,
                modifier = Modifier.size(48.dp)
            )
        }
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = language,
            authError = authError,
            onLanguageChange = { viewModel.setLanguage(it) },
            onClearError = { viewModel.clearAuthError() },
            onLogin = { u, p -> viewModel.login(u, p, strings.invalidCredentials) },
            onDemoLogin = { u, p -> viewModel.quickDemoLogin(u, p, strings.invalidCredentials) },
            onRegister = { n, u, p, r, d ->
                viewModel.register(n, u, p, r, d, strings.fillAllFields, strings.pinMustBe4Digits, strings.usernameTaken)
            }
        )
        return
    }

    val role = UserRole.fromCode(user.role)
    var activeTab by remember { mutableStateOf(MainTab.FAULTS) }
    var showReportFaultSheet by remember { mutableStateOf(false) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var activeRepairFault by remember { mutableStateOf<FaultReportEntity?>(null) }
    var activeMoveItem by remember { mutableStateOf<EquipmentEntity?>(null) }
    var activeHistoryItem by remember { mutableStateOf<EquipmentEntity?>(null) }
    var photoViewerPayload by remember { mutableStateOf<PhotoViewerPayload?>(null) }

    // Return to primary tab on back press from secondary tabs
    BackHandler(enabled = activeTab != MainTab.FAULTS) {
        activeTab = MainTab.FAULTS
    }

    // Re-read translationMap so Compose observes cache updates cleanly
    val resolveText: (String, String) -> Pair<String, Boolean> = remember(language, autoTranslate, translationMap) {
        { raw, source -> viewModel.resolveText(raw, source) }
    }

    val navItems = listOf(
        Triple(MainTab.FAULTS, strings.tabFaults, Icons.Filled.ReportProblem to Icons.Outlined.ReportProblem),
        Triple(MainTab.ITEMS, strings.tabItems, Icons.Filled.Inventory2 to Icons.Outlined.Inventory2),
        Triple(MainTab.COLLEAGUES, strings.tabColleagues, Icons.Filled.Groups to Icons.Outlined.Groups),
        Triple(MainTab.SETTINGS, strings.tabSync, Icons.Filled.Sync to Icons.Outlined.Sync)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(IndustrialBg)) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = IndustrialBg,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = IndustrialSurface,
                            titleContentColor = SlateTextPrimary
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricBlueContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = ElectricBlueBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = user.name.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateTextSecondary
                                        )
                                        Text(
                                            text = "· ${strings.roleLabel(role)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (role == UserRole.ELECTRICIAN) ElectricBlueBright else OperationalGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            LanguageSwitcherPills(
                                current = language,
                                onSelect = { viewModel.setLanguage(it) },
                                compact = true,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                            IconButton(
                                onClick = { viewModel.logout() },
                                modifier = Modifier.testTag("topbar_logout_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = strings.logout,
                                    tint = SlateTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = IndustrialBorder, thickness = 1.dp)
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        HorizontalDivider(color = IndustrialBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = IndustrialSurface,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { (tab, label, icons) ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        val icon = if (selected) icons.first else icons.second
                                        if (tab == MainTab.FAULTS && unreadCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = HazardRed, contentColor = Color.White) {
                                                        Text(unreadCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricBlueBright,
                                        selectedTextColor = ElectricBlueBright,
                                        indicatorColor = ElectricBlueContainer,
                                        unselectedIconColor = SlateTextSecondary,
                                        unselectedTextColor = SlateTextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == MainTab.FAULTS) {
                    ExtendedFloatingActionButton(
                        onClick = { showReportFaultSheet = true },
                        containerColor = HazardRed,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(strings.reportFault, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("fab_report_fault")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = IndustrialSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    val icon = if (selected) icons.first else icons.second
                                    if (tab == MainTab.FAULTS && unreadCount > 0) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = HazardRed, contentColor = Color.White) {
                                                Text(unreadCount.toString())
                                            }
                                        }) { Icon(icon, contentDescription = label) }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = ElectricBlueBright,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = SlateTextSecondary,
                                    unselectedTextColor = SlateTextSecondary
                                )
                            )
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(IndustrialBorder))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        MainTab.FAULTS -> FaultsScreen(
                            faults = faults,
                            currentUserRole = role,
                            unreadCount = unreadCount,
                            translationState = translationState,
                            resolveText = resolveText,
                            onRetryTranslate = { viewModel.translateAllEntries() },
                            onMarkAllRead = { viewModel.markAllFaultsRead() },
                            onOpenRepair = { fault ->
                                if (role == UserRole.ELECTRICIAN) viewModel.markFaultRead(fault.id)
                                activeRepairFault = fault
                            },
                            onPickUris = viewModel::compressPickedUris,
                            onCaptureFile = viewModel::compressCapturedFile,
                            onAddPhotosToFault = { fault, paths ->
                                viewModel.attachPhotosToFault(fault, paths, asRepair = false)
                            },
                            onOpenPhotoViewer = { photoViewerPayload = it }
                        )
                        MainTab.ITEMS -> ItemsScreen(
                            items = equipment,
                            onAddItemClick = { showAddItemSheet = true },
                            onMoveLocationClick = { activeMoveItem = it },
                            onFullHistoryClick = { activeHistoryItem = it },
                            onPickUris = viewModel::compressPickedUris,
                            onCaptureFile = viewModel::compressCapturedFile,
                            onAddPhotosToItem = { item, paths ->
                                viewModel.attachPhotosToEquipment(item, paths)
                            },
                            onOpenPhotoViewer = { photoViewerPayload = it }
                        )
                        MainTab.COLLEAGUES -> ColleaguesScreen(
                            summaries = summaries,
                            history = history,
                            resolveText = resolveText,
                            onOpenPhotoViewer = { photoViewerPayload = it }
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            currentUser = user,
                            language = language,
                            autoTranslateEnabled = autoTranslate,
                            translationState = translationState,
                            syncUrl = syncUrl,
                            lastSyncedAt = lastSyncedAt,
                            syncState = syncState,
                            lastMergeSummary = lastMergeSummary,
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onAutoTranslateToggle = { viewModel.setAutoTranslate(it) },
                            onTranslateNow = { viewModel.translateAllEntries() },
                            onClearTranslationCache = { viewModel.clearTranslationCache() },
                            onExportJson = { uri, withPhotos -> viewModel.exportJsonToUri(uri, withPhotos) },
                            onImportJson = { uri -> viewModel.importJsonFromUri(uri) },
                            onSaveSyncUrl = { viewModel.saveSyncUrl(it) },
                            onPushToCloud = { viewModel.pushToCloud() },
                            onPullAndMerge = { viewModel.pullAndMergeFromCloud() },
                            onLogout = { viewModel.logout() }
                        )
                    }
                }
            }
        }
    }

    // Modal Sheets
    if (showReportFaultSheet) {
        ReportFaultSheet(
            existingItems = equipment,
            onPickUris = viewModel::compressPickedUris,
            onCaptureFile = viewModel::compressCapturedFile,
            onOpenPhotoViewer = { photoViewerPayload = it },
            onDismiss = { showReportFaultSheet = false },
            onSubmit = { existing, code, name, cat, serial, loc, prio, desc, paths ->
                viewModel.submitFaultReport(existing, code, name, cat, serial, loc, prio, desc, paths) {
                    showReportFaultSheet = false
                }
            }
        )
    }

    if (showAddItemSheet) {
        AddItemSheet(
            onPickUris = viewModel::compressPickedUris,
            onCaptureFile = viewModel::compressCapturedFile,
            onOpenPhotoViewer = { photoViewerPayload = it },
            onDismiss = { showAddItemSheet = false },
            onSave = { code, name, cat, serial, loc, paths ->
                viewModel.registerStandaloneEquipment(code, name, cat, serial, loc, paths) {
                    showAddItemSheet = false
                }
            }
        )
    }

    activeRepairFault?.let { fault ->
        RepairDispatchSheet(
            fault = fault,
            isElectrician = role == UserRole.ELECTRICIAN,
            onPickUris = viewModel::compressPickedUris,
            onCaptureFile = viewModel::compressCapturedFile,
            onAddColleaguePhotos = { paths ->
                viewModel.attachPhotosToFault(fault, paths, asRepair = false)
            },
            onOpenPhotoViewer = { photoViewerPayload = it },
            onDismiss = { activeRepairFault = null },
            onSave = { status, vendor, work, sent, exp, act, cost, reinst, notes, newPhotos ->
                viewModel.updateRepairDispatch(
                    fault, status, vendor, work, sent, exp, act, cost, reinst, notes, newPhotos
                ) { activeRepairFault = null }
            }
        )
    }

    activeMoveItem?.let { item ->
        MoveLocationSheet(
            item = item,
            onPickUris = viewModel::compressPickedUris,
            onCaptureFile = viewModel::compressCapturedFile,
            onOpenPhotoViewer = { photoViewerPayload = it },
            onDismiss = { activeMoveItem = null },
            onSave = { action, newLoc, remarks, photos ->
                viewModel.updateEquipmentLocation(item, action, newLoc, remarks, photos) {
                    activeMoveItem = null
                }
            }
        )
    }

    activeHistoryItem?.let { item ->
        val freshItem = equipment.firstOrNull { it.id == item.id } ?: item
        val itemEvents = history.filter { it.equipmentId == freshItem.id }
        FullHistorySheet(
            item = freshItem,
            events = itemEvents,
            resolveText = resolveText,
            onPickUris = viewModel::compressPickedUris,
            onCaptureFile = viewModel::compressCapturedFile,
            onAddPhotosToItem = { paths -> viewModel.attachPhotosToEquipment(freshItem, paths) },
            onOpenPhotoViewer = { photoViewerPayload = it },
            onDismiss = { activeHistoryItem = null }
        )
    }

    photoViewerPayload?.let { payload ->
        PhotoViewerDialog(
            payload = payload,
            onDismiss = { photoViewerPayload = null }
        )
    }
}
