package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.controlcenter.SystemControlSnapshot
import com.example.controlcenter.SystemControlsRepository
import com.example.core.HapticCue
import com.example.core.HapticsManager
import com.example.core.PermissionEntry
import com.example.core.PermissionKey
import com.example.core.PermissionManager
import com.example.data.apps.AppCategory
import com.example.data.apps.AppDiscoveryRepository
import com.example.data.apps.AppShortcutItem
import com.example.data.apps.ContactSearchResult
import com.example.data.apps.InstalledApp
import com.example.data.apps.PackageSyncEvent
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.DesktopItemEntity
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.FolderEntity
import com.example.data.local.LayoutSnapshotEntity
import com.example.data.local.Mark31Database
import com.example.data.local.WidgetSlotEntity
import com.example.data.prefs.ControlCenterDesign
import com.example.data.prefs.FocusMode
import com.example.data.prefs.GlassMaterial
import com.example.data.prefs.IslandMode
import com.example.data.prefs.IslandStyle
import com.example.data.prefs.Mark31PreferencesRepository
import com.example.data.prefs.Mark31Prefs
import com.example.island.IslandEngine
import com.example.island.IslandOverlayHost
import com.example.privacy.SecondSpaceCapabilities
import com.example.privacy.SecondSpaceDetector
import com.example.privacy.VaultCrypto
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperApplier
import com.example.wallpaper.WallpaperCatalog
import com.example.wallpaper.WallpaperEntry
import com.example.wallpaper.WallpaperTarget
import com.example.widgets.LauncherAppWidgetManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class HubTab(val label: String) {
    HOME("Home"),
    PRIVACY("Privacy"),
    THEMES("Themes"),
    CUSTOMIZATION("Customize")
}

data class ResolvedDesktopApp(
    val desktopItem: DesktopItemEntity,
    val app: InstalledApp?,
    val displayLabel: String,
    val customIconUri: String?,
    val iconShapeTag: String?,
    val isHubShortcut: Boolean = false
)

class Mark31ViewModel(application: Application) : AndroidViewModel(application) {

    private val db = Mark31Database.getInstance(application)
    private val desktopDao = db.desktopDao()
    private val customizationDao = db.customizationDao()
    private val widgetDao = db.widgetDao()
    private val safetyDao = db.safetyDao()

    val prefsRepo = Mark31PreferencesRepository(application)
    val permissionManager = PermissionManager(application)
    val haptics = HapticsManager(application)
    val appDiscovery = AppDiscoveryRepository(application)
    val systemControls = SystemControlsRepository(application)
    val wallpaperApplier = WallpaperApplier(application)
    val secondSpaceDetector = SecondSpaceDetector(application)
    val widgetManager = LauncherAppWidgetManager(application)
    private val overlayHost = IslandOverlayHost(application)

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val prefs: StateFlow<Mark31Prefs> = prefsRepo.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = Mark31Prefs()
    )

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    val desktopItems: StateFlow<List<DesktopItemEntity>> = desktopDao.observeDesktopItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderEntity>> = desktopDao.observeFolders()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customizations: StateFlow<Map<String, AppCustomizationEntity>> =
        customizationDao.observeCustomizations()
            .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.appKey } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val widgetSlots: StateFlow<List<WidgetSlotEntity>> = widgetDao.observeWidgetSlots()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lastKnownGood: StateFlow<LayoutSnapshotEntity?> = safetyDao.observeLastKnownGood()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = safetyDao.observeDiagnostics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _permissions = MutableStateFlow<List<PermissionEntry>>(emptyList())
    val permissions: StateFlow<List<PermissionEntry>> = _permissions.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _secondSpaceCaps = MutableStateFlow(secondSpaceDetector.inspect(false))
    val secondSpaceCaps: StateFlow<SecondSpaceCapabilities> = _secondSpaceCaps.asStateFlow()

    private val _controlSnapshot = MutableStateFlow(SystemControlSnapshot())
    val controlSnapshot: StateFlow<SystemControlSnapshot> = _controlSnapshot.asStateFlow()

    private val _spotlightContacts = MutableStateFlow<List<ContactSearchResult>>(emptyList())
    val spotlightContacts: StateFlow<List<ContactSearchResult>> = _spotlightContacts.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _availableExternalWidgets = MutableStateFlow<List<AppWidgetProviderInfo>>(emptyList())
    val availableExternalWidgets: StateFlow<List<AppWidgetProviderInfo>> = _availableExternalWidgets.asStateFlow()

    init {
        IslandEngine.attachSystemBatteryMonitor(application)

        viewModelScope.launch {
            prefsRepo.prefsFlow.collectLatest { p ->
                _prefsLoaded.value = true
                haptics.enabled = p.hapticsEnabled && !p.safeModeEnabled
                IslandEngine.setStyle(p.islandStyle)
                val canOverlay = permissionManager.canDrawOverlays()
                val effectiveMode = if (p.safeModeEnabled) IslandMode.MODE_A_IN_HOME else p.islandMode
                IslandEngine.setMode(effectiveMode, canOverlay)
                overlayHost.sync(effectiveMode == IslandMode.MODE_B_OVERLAY && canOverlay)
            }
        }

        viewModelScope.launch {
            appDiscovery.observePackageEvents().collectLatest { event ->
                when (event) {
                    PackageSyncEvent.FullRefresh -> refreshInstalledApps(reconcileOrphans = true)
                    is PackageSyncEvent.PackageRemoved -> reconcileRemovedPackage(event.packageName, event.userSerial)
                }
            }
        }

        refreshPermissionsAndEnvironment()
        logDiagnostic("INFO", "Startup", "MARK 31 ViewModel initialized; cached desktop ready.")
    }

    fun refreshPermissionsAndEnvironment() {
        val isHome = permissionManager.isDefaultLauncher()
        _isDefaultLauncher.value = isHome
        _permissions.value = permissionManager.snapshotAll()
        _secondSpaceCaps.value = secondSpaceDetector.inspect(isHome)
        _controlSnapshot.value = systemControls.readSnapshot()
        _availableExternalWidgets.value = widgetManager.getInstalledProviders()
    }

    fun refreshInstalledApps(reconcileOrphans: Boolean = false) {
        viewModelScope.launch {
            val includeUsage = permissionManager.hasUsageAccess()
            val apps = appDiscovery.loadInstalledApps(includeUsage)
            _installedApps.value = apps
            seedInitialDesktopIfEmpty(apps)
            if (reconcileOrphans && apps.isNotEmpty()) {
                reconcileOrphanedItems(apps)
            }
        }
    }

    private suspend fun reconcileRemovedPackage(packageName: String, userSerial: Long) {
        val allItems = desktopDao.getDesktopItemsOnce()
        val removedItems = allItems.filter { it.packageName == packageName && it.userSerial == userSerial }
        if (removedItems.isNotEmpty()) {
            desktopDao.deleteItems(removedItems.map { it.itemKey })
            val affectedFolders = removedItems.mapNotNull { it.folderId }.distinct()
            if (affectedFolders.isNotEmpty()) {
                val postDeleteItems = desktopDao.getDesktopItemsOnce()
                val allFolders = desktopDao.getFoldersOnce()
                val allWidgets = widgetSlots.value
                for (folderId in affectedFolders) {
                    cleanupSparseFolder(folderId, postDeleteItems, allFolders, allWidgets)
                }
            }
        }
        refreshInstalledApps(reconcileOrphans = false)
    }

    private suspend fun reconcileOrphanedItems(apps: List<InstalledApp>) {
        val activeSerials = apps.map { it.userSerial }.toSet()
        val activeKeys = apps.map { it.appKey }.toSet()
        val allItems = desktopDao.getDesktopItemsOnce()
        val orphaned = allItems.filter { item ->
            item.userSerial in activeSerials && "${item.packageName}#${item.userSerial}" !in activeKeys
        }
        if (orphaned.isEmpty()) return
        desktopDao.deleteItems(orphaned.map { it.itemKey })
        val postDeleteItems = desktopDao.getDesktopItemsOnce()
        val allFolders = desktopDao.getFoldersOnce()
        val allWidgets = widgetSlots.value
        for (folderId in orphaned.mapNotNull { it.folderId }.distinct()) {
            cleanupSparseFolder(folderId, postDeleteItems, allFolders, allWidgets)
        }
    }

    private suspend fun cleanupSparseFolder(
        folderId: String,
        allItems: List<DesktopItemEntity>,
        allFolders: List<FolderEntity>,
        allWidgets: List<WidgetSlotEntity>
    ) {
        val members = allItems.filter { it.folderId == folderId }
        when {
            members.isEmpty() -> desktopDao.deleteFolder(folderId)
            members.size == 1 -> {
                val folder = allFolders.firstOrNull { it.folderId == folderId }
                val survivor = members.first()
                val cell = if (folder != null) {
                    GridCell(folder.pageIndex, folder.row, folder.column)
                } else {
                    LauncherLogic.findFirstOpenCell(
                        startPage = survivor.pageIndex,
                        maxPages = 5,
                        cols = prefs.value.gridColumns,
                        rows = prefs.value.gridRows,
                        allItems = allItems,
                        allFolders = allFolders,
                        allWidgets = allWidgets
                    )
                }
                desktopDao.dissolveFolderAtomically(
                    folderId = folderId,
                    restoredItems = listOf(
                        survivor.copy(
                            folderId = null,
                            isDock = false,
                            pageIndex = cell.pageIndex,
                            row = cell.row,
                            column = cell.column
                        )
                    )
                )
            }
        }
    }

    private suspend fun seedInitialDesktopIfEmpty(apps: List<InstalledApp>) {
        if (desktopDao.getDesktopItemsOnce().isNotEmpty()) return
        if (apps.isEmpty()) return

        val initialItems = mutableListOf<DesktopItemEntity>()
        // Dock: up to 4 pinned apps
        apps.take(4).forEachIndexed { idx, app ->
            initialItems += DesktopItemEntity(
                itemKey = "dock_${app.appKey}",
                packageName = app.packageName,
                componentName = app.componentName,
                userSerial = app.userSerial,
                pageIndex = 0,
                row = 0,
                column = idx,
                isDock = true,
                itemType = "APP"
            )
        }

        // Page 0: reserve top 2 rows for Native Widget Stack, place apps in rows 2..4
        val pageApps = apps.drop(4).take(16)
        pageApps.forEachIndexed { idx, app ->
            val page = idx / 12
            val localIdx = idx % 12
            val row = if (page == 0) 2 + (localIdx / 4) else (localIdx / 4)
            val col = localIdx % 4
            initialItems += DesktopItemEntity(
                itemKey = "grid_${app.appKey}",
                packageName = app.packageName,
                componentName = app.componentName,
                userSerial = app.userSerial,
                pageIndex = page,
                row = row,
                column = col,
                isDock = false,
                itemType = "APP"
            )
        }
        desktopDao.upsertItems(initialItems)

        if (widgetSlots.value.isEmpty()) {
            widgetDao.upsertWidgetSlot(
                WidgetSlotEntity(
                    slotId = "native_stack_home",
                    nativeWidgetType = "STACK",
                    pageIndex = 0,
                    row = 0,
                    column = 0,
                    spanX = 4,
                    spanY = 2
                )
            )
        }
        saveLastKnownGoodSnapshot("Initial Default Layout")
    }

    fun getCachedAppIcon(appKey: String): ImageBitmap? = appDiscovery.getCachedIcon(appKey)

    suspend fun getAppIcon(app: InstalledApp): ImageBitmap? = appDiscovery.loadAppIcon(app)

    suspend fun loadAppShortcuts(app: InstalledApp): List<AppShortcutItem> =
        appDiscovery.loadAppShortcuts(app)

    fun launchApp(app: InstalledApp) {
        haptics.trigger(HapticCue.TAP)
        appDiscovery.launchApp(app).onFailure { err ->
            _statusBanner.value = "Unable to launch ${app.originalLabel}: ${err.localizedMessage}"
            logDiagnostic("WARN", "Launch", "Failed launch for ${app.packageName}: ${err.message}")
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        haptics.trigger(HapticCue.TAP)
        appDiscovery.launchShortcut(shortcut).onFailure { err ->
            _statusBanner.value = "Unable to open shortcut ${shortcut.shortLabel}: ${err.localizedMessage}"
        }
    }

    fun moveOrSwapItem(item: DesktopItemEntity, targetPage: Int, targetRow: Int, targetCol: Int) {
        viewModelScope.launch {
            val safePage = targetPage.coerceIn(0, 4)
            val safeRow = targetRow.coerceIn(0, (prefs.value.gridRows - 1).coerceAtLeast(0))
            val safeCol = targetCol.coerceIn(0, (prefs.value.gridColumns - 1).coerceAtLeast(0))

            val pageWidgets = widgetSlots.value.filter { it.pageIndex == safePage }
            if (LauncherLogic.isOccupiedByWidget(pageWidgets, safeRow, safeCol)) {
                _statusBanner.value = "Slot occupied by widget."
                return@launch
            }

            val allFolders = desktopDao.getFoldersOnce()
            val targetFolder = allFolders.firstOrNull {
                it.pageIndex == safePage && it.row == safeRow && it.column == safeCol
            }
            if (targetFolder != null) {
                addItemToFolder(item, targetFolder)
                return@launch
            }

            val all = desktopDao.getDesktopItemsOnce()
            val occupant = all.firstOrNull {
                !it.isDock && it.folderId == null && it.pageIndex == safePage &&
                    it.row == safeRow && it.column == safeCol && it.itemKey != item.itemKey
            }
            val updatedKey = if (item.isDock) "grid_${item.packageName}#${item.userSerial}" else item.itemKey
            val updates = mutableListOf(
                item.copy(
                    itemKey = updatedKey,
                    pageIndex = safePage,
                    row = safeRow,
                    column = safeCol,
                    isDock = false,
                    folderId = null
                )
            )
            if (occupant != null && !item.isDock && item.folderId == null) {
                updates += occupant.copy(
                    pageIndex = item.pageIndex,
                    row = item.row,
                    column = item.column,
                    isDock = false,
                    folderId = null
                )
            }
            if (item.isDock && updatedKey != item.itemKey) {
                desktopDao.deleteItem(item.itemKey)
            }
            desktopDao.moveItemsAtomically(updates)
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun addItemToFolder(item: DesktopItemEntity, folder: FolderEntity) {
        viewModelScope.launch {
            val updatedKey = if (item.isDock) "grid_${item.packageName}#${item.userSerial}" else item.itemKey
            if (item.isDock && updatedKey != item.itemKey) {
                desktopDao.deleteItem(item.itemKey)
            }
            desktopDao.upsertItem(
                item.copy(
                    itemKey = updatedKey,
                    folderId = folder.folderId,
                    isDock = false,
                    pageIndex = folder.pageIndex,
                    row = folder.row,
                    column = folder.column
                )
            )
            haptics.trigger(HapticCue.FOLDER_OPEN)
        }
    }

    fun createFolderByMerge(source: DesktopItemEntity, target: DesktopItemEntity) {
        if (source.itemKey == target.itemKey) return
        viewModelScope.launch {
            val folderId = "folder_${System.currentTimeMillis()}"
            val folder = FolderEntity(
                folderId = folderId,
                title = "Folder",
                pageIndex = target.pageIndex,
                row = target.row,
                column = target.column
            )
            desktopDao.upsertFolder(folder)
            val sourceKey = if (source.isDock) "grid_${source.packageName}#${source.userSerial}" else source.itemKey
            if (source.isDock && sourceKey != source.itemKey) {
                desktopDao.deleteItem(source.itemKey)
            }
            desktopDao.moveItemsAtomically(
                listOf(
                    source.copy(
                        itemKey = sourceKey,
                        folderId = folderId,
                        isDock = false,
                        pageIndex = target.pageIndex,
                        row = target.row,
                        column = target.column
                    ),
                    target.copy(folderId = folderId, isDock = false)
                )
            )
            haptics.trigger(HapticCue.FOLDER_OPEN)
        }
    }

    fun renameFolder(folder: FolderEntity, newTitle: String) {
        viewModelScope.launch {
            desktopDao.upsertFolder(folder.copy(title = newTitle.trim().ifBlank { "Folder" }))
        }
    }

    fun removeFromFolder(item: DesktopItemEntity) {
        viewModelScope.launch {
            val folderId = item.folderId ?: return@launch
            val allItems = desktopDao.getDesktopItemsOnce()
            val allFolders = desktopDao.getFoldersOnce()
            val folder = allFolders.firstOrNull { it.folderId == folderId }
            val remaining = allItems.filter { it.folderId == folderId && it.itemKey != item.itemKey }
            val openCell = LauncherLogic.findFirstOpenCell(
                startPage = folder?.pageIndex ?: item.pageIndex,
                maxPages = 5,
                cols = prefs.value.gridColumns,
                rows = prefs.value.gridRows,
                allItems = allItems,
                allFolders = allFolders,
                allWidgets = widgetSlots.value
            )
            val movedOut = item.copy(
                folderId = null,
                isDock = false,
                pageIndex = openCell.pageIndex,
                row = openCell.row,
                column = openCell.column
            )
            if (remaining.size <= 1) {
                val restored = mutableListOf(movedOut)
                remaining.firstOrNull()?.let { survivor ->
                    val survivorCell = if (folder != null) {
                        GridCell(folder.pageIndex, folder.row, folder.column)
                    } else {
                        LauncherLogic.findFirstOpenCell(
                            startPage = openCell.pageIndex,
                            maxPages = 5,
                            cols = prefs.value.gridColumns,
                            rows = prefs.value.gridRows,
                            allItems = allItems + movedOut,
                            allFolders = allFolders,
                            allWidgets = widgetSlots.value
                        )
                    }
                    restored += survivor.copy(
                        folderId = null,
                        isDock = false,
                        pageIndex = survivorCell.pageIndex,
                        row = survivorCell.row,
                        column = survivorCell.column
                    )
                }
                desktopDao.dissolveFolderAtomically(folderId, restored)
            } else {
                desktopDao.upsertItem(movedOut)
            }
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun dissolveFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val allItems = desktopDao.getDesktopItemsOnce()
            val allFolders = desktopDao.getFoldersOnce()
            val members = allItems.filter { it.folderId == folder.folderId }
            if (members.isEmpty()) {
                desktopDao.deleteFolder(folder.folderId)
                return@launch
            }
            val restored = mutableListOf<DesktopItemEntity>()
            val simulatedItems = allItems.toMutableList()
            val simulatedFolders = allFolders.filterNot { it.folderId == folder.folderId }
            members.forEachIndexed { idx, member ->
                val cell = if (idx == 0) {
                    GridCell(folder.pageIndex, folder.row, folder.column)
                } else {
                    LauncherLogic.findFirstOpenCell(
                        startPage = folder.pageIndex,
                        maxPages = 5,
                        cols = prefs.value.gridColumns,
                        rows = prefs.value.gridRows,
                        allItems = simulatedItems,
                        allFolders = simulatedFolders,
                        allWidgets = widgetSlots.value
                    )
                }
                val restoredItem = member.copy(
                    folderId = null,
                    isDock = false,
                    pageIndex = cell.pageIndex,
                    row = cell.row,
                    column = cell.column
                )
                restored += restoredItem
                simulatedItems += restoredItem
            }
            desktopDao.dissolveFolderAtomically(folder.folderId, restored)
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun pinToDock(app: InstalledApp, targetCol: Int? = null) {
        viewModelScope.launch {
            val currentDock = desktopDao.getDesktopItemsOnce()
                .filter { it.isDock }
                .sortedBy { it.column }
                .toMutableList()
            val existingIdx = currentDock.indexOfFirst {
                it.packageName == app.packageName && it.userSerial == app.userSerial
            }
            if (existingIdx != -1) {
                if (targetCol != null) {
                    moveDockItem(currentDock[existingIdx], targetCol)
                } else {
                    _statusBanner.value = "${app.originalLabel} is already pinned to the Dock."
                }
                return@launch
            }
            if (currentDock.size >= 5) {
                _statusBanner.value = "Dock holds up to 5 apps. Remove one first."
                return@launch
            }
            val insertAt = (targetCol ?: currentDock.size).coerceIn(0, currentDock.size)
            val newDockItem = DesktopItemEntity(
                itemKey = "dock_${app.appKey}",
                packageName = app.packageName,
                componentName = app.componentName,
                userSerial = app.userSerial,
                pageIndex = 0,
                row = 0,
                column = insertAt,
                isDock = true
            )
            currentDock.add(insertAt, newDockItem)
            val normalized = currentDock.mapIndexed { idx, entry -> entry.copy(column = idx) }
            desktopDao.moveItemsAtomically(normalized)
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun moveDockItem(item: DesktopItemEntity, targetCol: Int) {
        viewModelScope.launch {
            val currentDock = desktopDao.getDesktopItemsOnce()
                .filter { it.isDock }
                .sortedBy { it.column }
                .toMutableList()
            val fromIdx = currentDock.indexOfFirst { it.itemKey == item.itemKey }
            if (fromIdx == -1 || currentDock.size <= 1) return@launch
            val toIdx = targetCol.coerceIn(0, currentDock.size - 1)
            if (fromIdx == toIdx) return@launch
            val moved = currentDock.removeAt(fromIdx)
            currentDock.add(toIdx, moved)
            val normalized = currentDock.mapIndexed { idx, entry -> entry.copy(column = idx) }
            desktopDao.moveItemsAtomically(normalized)
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun unpinFromDock(item: DesktopItemEntity) {
        viewModelScope.launch {
            val allItems = desktopDao.getDesktopItemsOnce()
            val existingDesktop = allItems.firstOrNull {
                !it.isDock && it.packageName == item.packageName && it.userSerial == item.userSerial
            }
            desktopDao.deleteItem(item.itemKey)
            if (existingDesktop == null) {
                val cell = LauncherLogic.findFirstOpenCell(
                    startPage = 0,
                    maxPages = 5,
                    cols = prefs.value.gridColumns,
                    rows = prefs.value.gridRows,
                    allItems = allItems,
                    allFolders = desktopDao.getFoldersOnce(),
                    allWidgets = widgetSlots.value
                )
                desktopDao.upsertItem(
                    item.copy(
                        itemKey = "grid_${item.packageName}#${item.userSerial}",
                        isDock = false,
                        folderId = null,
                        pageIndex = cell.pageIndex,
                        row = cell.row,
                        column = cell.column
                    )
                )
            }
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun addAppToDesktop(app: InstalledApp, preferredPage: Int = 0) {
        viewModelScope.launch {
            val allItems = desktopDao.getDesktopItemsOnce()
            val alreadyPlaced = allItems.any {
                !it.isDock && it.packageName == app.packageName && it.userSerial == app.userSerial
            }
            if (alreadyPlaced) {
                _statusBanner.value = "${app.originalLabel} is already on your Home Screen."
                return@launch
            }
            val cell = LauncherLogic.findFirstOpenCell(
                startPage = preferredPage,
                maxPages = 5,
                cols = prefs.value.gridColumns,
                rows = prefs.value.gridRows,
                allItems = allItems,
                allFolders = desktopDao.getFoldersOnce(),
                allWidgets = widgetSlots.value
            )
            desktopDao.upsertItem(
                DesktopItemEntity(
                    itemKey = "grid_${app.appKey}",
                    packageName = app.packageName,
                    componentName = app.componentName,
                    userSerial = app.userSerial,
                    pageIndex = cell.pageIndex,
                    row = cell.row,
                    column = cell.column,
                    isDock = false,
                    itemType = "APP"
                )
            )
            haptics.trigger(HapticCue.DROP)
            _statusBanner.value = "Added ${app.originalLabel} to Page ${cell.pageIndex + 1}."
        }
    }

    fun removeDesktopItem(itemKey: String) {
        viewModelScope.launch {
            desktopDao.deleteItem(itemKey)
        }
    }

    fun addExternalWidget(appWidgetId: Int, info: AppWidgetProviderInfo) {
        viewModelScope.launch {
            widgetDao.upsertWidgetSlot(
                WidgetSlotEntity(
                    slotId = "ext_$appWidgetId",
                    appWidgetId = appWidgetId,
                    providerPackage = info.provider.packageName,
                    providerClass = info.provider.className,
                    pageIndex = 1,
                    row = 0,
                    column = 0,
                    spanX = 4,
                    spanY = 2
                )
            )
            _statusBanner.value = "Widget added to Page 2."
        }
    }

    fun removeWidgetSlot(slot: WidgetSlotEntity) {
        viewModelScope.launch {
            if (slot.appWidgetId != -1) {
                widgetManager.deleteWidgetId(slot.appWidgetId)
            }
            widgetDao.deleteWidgetSlot(slot.slotId)
        }
    }

    fun saveAppCustomization(
        app: InstalledApp,
        customLabel: String?,
        customIconUri: String?,
        customCategory: AppCategory? = null
    ) {
        viewModelScope.launch {
            customizationDao.upsertCustomization(
                AppCustomizationEntity(
                    appKey = app.appKey,
                    customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                    customIconUri = customIconUri,
                    customCategory = customCategory?.name
                )
            )
            _statusBanner.value = "Updated ${customLabel?.trim()?.takeIf { it.isNotEmpty() } ?: app.originalLabel} inside MARK 31."
        }
    }

    fun resetAppCustomization(appKey: String) {
        viewModelScope.launch {
            customizationDao.deleteCustomization(appKey)
            _statusBanner.value = "Restored original label and icon."
        }
    }

    fun hasContactsPermission(): Boolean =
        permissionManager.hasRuntimePermission(android.Manifest.permission.READ_CONTACTS)

    fun showStatusMessage(message: String) {
        _statusBanner.value = message
    }

    fun updateSpotlightQuery(query: String) {
        if (!prefs.value.spotlightContactsEnabled ||
            !hasContactsPermission() ||
            query.length < 2
        ) {
            _spotlightContacts.value = emptyList()
            return
        }
        viewModelScope.launch {
            _spotlightContacts.value = appDiscovery.searchContacts(query)
        }
    }

    fun applyThemePreset(themeId: String, material: GlassMaterial? = null, islandStyle: IslandStyle? = null) {
        viewModelScope.launch {
            val preset = ThemeCatalog.findById(themeId)
            val targetMaterial = material ?: preset.recommendedMaterial
            val targetIsland = islandStyle ?: preset.recommendedIslandStyle
            prefsRepo.applyTheme(
                themeId = preset.id,
                material = targetMaterial,
                islandStyle = targetIsland,
                activatePendingControlCenter = true
            )
            saveLastKnownGoodSnapshot("Theme: ${preset.title}")
            _statusBanner.value = "Applied ${preset.title} (${prefs.value.pendingControlCenterDesign.displayName} Control Center activated)."
        }
    }

    fun restoreLastKnownGood() {
        viewModelScope.launch {
            val lkg = safetyDao.getLastKnownGoodOnce() ?: return@launch
            val mat = runCatching { GlassMaterial.valueOf(lkg.glassMaterial) }.getOrDefault(GlassMaterial.LIQUID)
            val isl = runCatching { IslandStyle.valueOf(lkg.islandStyle) }.getOrDefault(IslandStyle.IOS)
            val cc = runCatching { ControlCenterDesign.valueOf(lkg.controlCenterStyle) }.getOrDefault(ControlCenterDesign.LIQUID_GLASS)
            prefsRepo.applyTheme(
                themeId = lkg.themeId,
                material = mat,
                islandStyle = isl,
                activatePendingControlCenter = false,
                overrideControlCenterWith = cc
            )
            prefsRepo.setSafeMode(false)
            _statusBanner.value = "Restored last-known-good configuration."
        }
    }

    suspend fun saveLastKnownGoodSnapshot(label: String) {
        val p = prefs.value
        safetyDao.insertSnapshot(
            LayoutSnapshotEntity(
                label = label,
                timestampMs = System.currentTimeMillis(),
                themeId = p.activeThemeId,
                glassMaterial = p.activeGlassMaterial.name,
                islandStyle = p.islandStyle.name,
                controlCenterStyle = p.activeControlCenterDesign.name,
                gridColumns = p.gridColumns,
                gridRows = p.gridRows,
                isLastKnownGood = true
            )
        )
    }

    fun applyWallpaper(entry: WallpaperEntry, customUri: String?, target: WallpaperTarget, motion: Boolean, dim: Int) {
        viewModelScope.launch {
            prefsRepo.setWallpaper(entry.id, customUri, motion, dim)
            wallpaperApplier.applySystemWallpaper(entry, customUri, target)
                .onSuccess {
                    _statusBanner.value = "Applied ${entry.title} wallpaper."
                }
                .onFailure { err ->
                    _statusBanner.value = "In-launcher backdrop updated; OS wallpaper apply note: ${err.localizedMessage}"
                    logDiagnostic("WARN", "Wallpaper", "System apply fallback: ${err.message}")
                }
        }
    }

    fun toggleAppHidden(appKey: String) {
        viewModelScope.launch {
            val current = prefs.value.hiddenAppKeys.toMutableSet()
            if (current.contains(appKey)) current.remove(appKey) else current.add(appKey)
            prefsRepo.setHiddenAppKeys(current)
            haptics.trigger(HapticCue.TAP)
        }
    }

    fun setupVaultSecret(secret: String) {
        viewModelScope.launch {
            val salt = VaultCrypto.generateSaltBase64()
            val hash = VaultCrypto.hashSecret(secret, salt)
            prefsRepo.saveVaultCredentials(salt, hash)
            _vaultUnlocked.value = true
            _statusBanner.value = "Ghost Vault credential saved securely."
        }
    }

    fun attemptVaultUnlock(secret: String): Boolean {
        val p = prefs.value
        val now = System.currentTimeMillis()
        if (p.vaultLockoutUntilMs > now) {
            val remainingSec = ((p.vaultLockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            _statusBanner.value = "Vault locked for ${remainingSec}s after repeated attempts."
            haptics.trigger(HapticCue.ERROR)
            return false
        }
        val ok = VaultCrypto.verifySecret(secret, p.vaultPinSalt, p.vaultPinHash)
        viewModelScope.launch {
            if (ok) {
                prefsRepo.recordVaultAttempt(0, 0L)
                _vaultUnlocked.value = true
                haptics.trigger(HapticCue.TAP)
            } else {
                val fails = p.vaultFailedAttempts + 1
                val lockout = VaultCrypto.computeLockoutMs(fails)
                prefsRepo.recordVaultAttempt(fails, lockout)
                haptics.trigger(HapticCue.ERROR)
                _statusBanner.value = if (lockout > 0L) {
                    "Incorrect secret. Cooldown active."
                } else {
                    "Incorrect Ghost Vault secret."
                }
            }
        }
        return ok
    }

    fun unlockVaultViaBiometric() {
        _vaultUnlocked.value = true
        haptics.trigger(HapticCue.TAP)
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun refreshControlSnapshot() {
        _controlSnapshot.value = systemControls.readSnapshot()
    }

    fun toggleTorch() {
        if (!systemControls.toggleTorch()) {
            _statusBanner.value = "Camera flash unavailable on this device."
        }
        refreshControlSnapshot()
    }

    fun setMediaVolume(percent: Int) {
        systemControls.setMediaVolumePercent(percent)
        refreshControlSnapshot()
    }

    fun setBrightness(percent: Int) {
        if (!systemControls.setBrightnessPercent(percent)) {
            _statusBanner.value = "Grant Modify System Settings or use Display Settings."
        }
        refreshControlSnapshot()
    }

    fun toggleDnd() {
        if (!systemControls.toggleDndOrOpenSettings()) {
            _statusBanner.value = "Grant Do Not Disturb access to toggle Focus directly."
        }
        refreshControlSnapshot()
    }

    fun toggleSafeMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSafeMode(enabled)
            logDiagnostic("INFO", "Safety", "Safe Mode set to $enabled")
        }
    }

    fun buildRedactedDiagnosticsJson(): String {
        val root = JSONObject()
        root.put("app", "MARK 31")
        root.put("isDefaultLauncher", _isDefaultLauncher.value)
        root.put("safeMode", prefs.value.safeModeEnabled)
        root.put("islandStyle", prefs.value.islandStyle.name)
        root.put("islandMode", prefs.value.islandMode.name)
        root.put("glassMaterial", prefs.value.activeGlassMaterial.name)
        root.put("installedAppCount", _installedApps.value.size)

        val permsJson = JSONArray()
        _permissions.value.forEach { entry ->
            permsJson.put(
                JSONObject().apply {
                    put("key", entry.key.name)
                    put("state", entry.state.name)
                }
            )
        }
        root.put("permissions", permsJson)

        val logsJson = JSONArray()
        diagnosticLogs.value.take(20).forEach { log ->
            logsJson.put(
                JSONObject().apply {
                    put("ts", log.timestampMs)
                    put("level", log.level)
                    put("category", log.category)
                    put("message", log.message)
                }
            )
        }
        root.put("recentLogs", logsJson)
        return root.toString(2)
    }

    fun logDiagnostic(level: String, category: String, message: String) {
        viewModelScope.launch {
            safetyDao.insertLog(
                DiagnosticLogEntity(
                    timestampMs = System.currentTimeMillis(),
                    level = level,
                    category = category,
                    message = message
                )
            )
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        overlayHost.hide()
        widgetManager.stopListening()
        super.onCleared()
    }
}
