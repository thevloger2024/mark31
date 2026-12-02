package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AviAiRepository
import com.example.ai.AviStreamEvent
import com.example.controlcenter.SystemControlSnapshot
import com.example.controlcenter.SystemControlsRepository
import com.example.core.HapticCue
import com.example.core.HapticsManager
import com.example.core.PermissionEntry
import com.example.core.PermissionKey
import com.example.core.PermissionManager
import com.example.data.apps.AppCategory
import com.example.data.apps.AppDiscoveryRepository
import com.example.data.apps.ContactSearchResult
import com.example.data.apps.InstalledApp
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
import com.example.island.AviActivityPhase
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface AviUiState {
    data object Idle : AviUiState
    data object Thinking : AviUiState
    data class Streaming(val prompt: String, val text: String) : AviUiState
    data class Success(val prompt: String, val text: String, val latencyMs: Long) : AviUiState
    data class Error(val message: String, val isOfflineFallback: Boolean = false) : AviUiState
}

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
    val aviRepo = AviAiRepository(application)
    val systemControls = SystemControlsRepository(application)
    val wallpaperApplier = WallpaperApplier(application)
    val secondSpaceDetector = SecondSpaceDetector(application)
    val widgetManager = LauncherAppWidgetManager(application)
    private val overlayHost = IslandOverlayHost(application)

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

    private val _aviState = MutableStateFlow<AviUiState>(AviUiState.Idle)
    val aviState: StateFlow<AviUiState> = _aviState.asStateFlow()

    private val _spotlightContacts = MutableStateFlow<List<ContactSearchResult>>(emptyList())
    val spotlightContacts: StateFlow<List<ContactSearchResult>> = _spotlightContacts.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _availableExternalWidgets = MutableStateFlow<List<AppWidgetProviderInfo>>(emptyList())
    val availableExternalWidgets: StateFlow<List<AppWidgetProviderInfo>> = _availableExternalWidgets.asStateFlow()

    private var aviJob: Job? = null

    init {
        IslandEngine.attachSystemBatteryMonitor(application)

        viewModelScope.launch {
            prefs.collectLatest { p ->
                haptics.enabled = p.hapticsEnabled && !p.safeModeEnabled
                IslandEngine.setStyle(p.islandStyle)
                val canOverlay = permissionManager.canDrawOverlays()
                val effectiveMode = if (p.safeModeEnabled) IslandMode.MODE_A_IN_HOME else p.islandMode
                IslandEngine.setMode(effectiveMode, canOverlay)
                overlayHost.sync(effectiveMode == IslandMode.MODE_B_OVERLAY && canOverlay)
            }
        }

        viewModelScope.launch {
            appDiscovery.observePackageEvents().collectLatest {
                refreshInstalledApps()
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

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val includeUsage = permissionManager.hasUsageAccess()
            val apps = appDiscovery.loadInstalledApps(includeUsage)
            _installedApps.value = apps
            seedInitialDesktopIfEmpty(apps)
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

    suspend fun getAppIcon(app: InstalledApp): ImageBitmap? = appDiscovery.loadAppIcon(app)

    fun launchApp(app: InstalledApp) {
        haptics.trigger(HapticCue.TAP)
        appDiscovery.launchApp(app).onFailure { err ->
            _statusBanner.value = "Unable to launch ${app.originalLabel}: ${err.localizedMessage}"
            logDiagnostic("WARN", "Launch", "Failed launch for ${app.packageName}: ${err.message}")
        }
    }

    fun moveOrSwapItem(item: DesktopItemEntity, targetPage: Int, targetRow: Int, targetCol: Int) {
        viewModelScope.launch {
            val all = desktopDao.getDesktopItemsOnce()
            val occupant = all.firstOrNull {
                !it.isDock && it.folderId == null && it.pageIndex == targetPage &&
                    it.row == targetRow && it.column == targetCol && it.itemKey != item.itemKey
            }
            val updates = mutableListOf(
                item.copy(
                    pageIndex = targetPage,
                    row = targetRow,
                    column = targetCol,
                    isDock = false,
                    folderId = null
                )
            )
            if (occupant != null) {
                updates += occupant.copy(
                    pageIndex = item.pageIndex,
                    row = item.row,
                    column = item.column,
                    isDock = item.isDock,
                    folderId = item.folderId
                )
            }
            desktopDao.moveItemsAtomically(updates)
            haptics.trigger(HapticCue.DROP)
        }
    }

    fun createFolderByMerge(source: DesktopItemEntity, target: DesktopItemEntity) {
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
            desktopDao.moveItemsAtomically(
                listOf(
                    source.copy(folderId = folderId, isDock = false),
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
            desktopDao.upsertItem(item.copy(folderId = null))
        }
    }

    fun pinToDock(app: InstalledApp) {
        viewModelScope.launch {
            val currentDock = desktopDao.getDesktopItemsOnce().filter { it.isDock }
            val nextCol = (currentDock.maxOfOrNull { it.column } ?: -1) + 1
            if (currentDock.size >= 5) {
                _statusBanner.value = "Dock holds up to 5 apps. Remove one first."
                return@launch
            }
            desktopDao.upsertItem(
                DesktopItemEntity(
                    itemKey = "dock_${app.appKey}",
                    packageName = app.packageName,
                    componentName = app.componentName,
                    userSerial = app.userSerial,
                    pageIndex = 0,
                    row = 0,
                    column = nextCol,
                    isDock = true
                )
            )
            haptics.trigger(HapticCue.DROP)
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
        customCategory: AppCategory?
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
            _statusBanner.value = "Updated ${customLabel ?: app.originalLabel} inside MARK 31."
        }
    }

    fun resetAppCustomization(appKey: String) {
        viewModelScope.launch {
            customizationDao.deleteCustomization(appKey)
            _statusBanner.value = "Restored original label and icon."
        }
    }

    fun askAvi(prompt: String) {
        aviJob?.cancel()
        val appNames = _installedApps.value
            .filterNot { it.appKey in prefs.value.hiddenAppKeys }
            .map { it.originalLabel }

        aviJob = viewModelScope.launch {
            IslandEngine.updateAviState(AviActivityPhase.THINKING, "Thinking…")
            aviRepo.askStream(prompt, appNames).collect { event ->
                when (event) {
                    AviStreamEvent.Thinking -> {
                        _aviState.value = AviUiState.Thinking
                        IslandEngine.updateAviState(AviActivityPhase.THINKING, "Avi thinking…")
                    }
                    is AviStreamEvent.Streaming -> {
                        _aviState.value = AviUiState.Streaming(prompt, event.partialText)
                        IslandEngine.updateAviState(AviActivityPhase.SPEAKING, event.partialText.take(64))
                    }
                    is AviStreamEvent.Completed -> {
                        _aviState.value = AviUiState.Success(prompt, event.fullText, event.latencyMs)
                        IslandEngine.updateAviState(
                            AviActivityPhase.RESULT_AVAILABLE,
                            event.fullText.take(64)
                        )
                    }
                    is AviStreamEvent.Error -> {
                        _aviState.value = AviUiState.Error(event.message, event.isOfflineFallback)
                        IslandEngine.updateAviState(AviActivityPhase.IDLE, "")
                        logDiagnostic("WARN", "AviAI", event.message)
                    }
                }
            }
        }
    }

    fun clearAviState() {
        aviJob?.cancel()
        _aviState.value = AviUiState.Idle
        IslandEngine.updateAviState(AviActivityPhase.IDLE, "")
    }

    fun updateSpotlightQuery(query: String) {
        if (!prefs.value.spotlightContactsEnabled ||
            !permissionManager.hasRuntimePermission(android.Manifest.permission.READ_CONTACTS) ||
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
