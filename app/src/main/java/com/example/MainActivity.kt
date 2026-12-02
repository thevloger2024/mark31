package com.example

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.DialogInterface
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.PermissionKey
import com.example.island.IslandEngine
import com.example.ui.HubTab
import com.example.ui.Mark31ViewModel
import com.example.ui.screens.HubHomeTab
import com.example.ui.screens.HubPrivacyTab
import com.example.ui.screens.HubShellScreen
import com.example.ui.screens.HubThemesTab
import com.example.ui.screens.HubCustomizationTab
import com.example.ui.screens.LauncherDesktopScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.sheets.ControlCenterModal
import com.example.ui.sheets.DiagnosticsSafeModeModal
import com.example.ui.sheets.PermissionsCenterModal
import com.example.ui.sheets.WidgetPickerModal
import com.example.ui.theme.Mark31Theme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ThemeCatalog
import kotlinx.coroutines.launch

private enum class RootSurface {
    DESKTOP,
    HUB,
    ONBOARDING
}

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_LAUNCH_DESTINATION = "extra_launch_destination"
        const val DEST_GHOST_VAULT = "ghost_vault"
        const val DEST_CONTROL_CENTER = "control_center"
    }

    private var activeViewModel: Mark31ViewModel? = null
    private val launchSignal = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        handleLaunchIntent(intent)

        setContent {
            val vm: Mark31ViewModel = viewModel()
            activeViewModel = vm
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val themePreset = remember(prefs.activeThemeId) { ThemeCatalog.findById(prefs.activeThemeId) }

            Mark31Theme(accentColor = themePreset.primaryAccent) {
                Mark31RootHost(
                    activity = this,
                    vm = vm,
                    launchSignal = launchSignal.value,
                    onConsumeLaunchSignal = { launchSignal.value = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        activeViewModel?.widgetManager?.startListening()
    }

    override fun onStop() {
        activeViewModel?.widgetManager?.stopListening()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        activeViewModel?.refreshPermissionsAndEnvironment()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(EXTRA_LAUNCH_DESTINATION)
        if (!dest.isNullOrBlank()) {
            launchSignal.value = dest
        } else if (intent?.hasCategory(Intent.CATEGORY_HOME) == true) {
            launchSignal.value = "HOME"
        }
    }
}

@Composable
private fun Mark31RootHost(
    activity: ComponentActivity,
    vm: Mark31ViewModel,
    launchSignal: String?,
    onConsumeLaunchSignal: () -> Unit
) {
    val prefsLoaded by vm.prefsLoaded.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val isDefaultLauncher by vm.isDefaultLauncher.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val desktopItems by vm.desktopItems.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val customizations by vm.customizations.collectAsStateWithLifecycle()
    val widgetSlots by vm.widgetSlots.collectAsStateWithLifecycle()
    val availableWidgets by vm.availableExternalWidgets.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val secondSpaceCaps by vm.secondSpaceCaps.collectAsStateWithLifecycle()
    val controlSnapshot by vm.controlSnapshot.collectAsStateWithLifecycle()
    val spotlightContacts by vm.spotlightContacts.collectAsStateWithLifecycle()
    val lastKnownGood by vm.lastKnownGood.collectAsStateWithLifecycle()
    val diagnosticLogs by vm.diagnosticLogs.collectAsStateWithLifecycle()
    val vaultUnlocked by vm.vaultUnlocked.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val islandState by IslandEngine.state.collectAsStateWithLifecycle()

    if (!prefsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        )
        return
    }

    val hasContactsPermission = remember(permissions) { vm.hasContactsPermission() }
    val themePreset = remember(prefs.activeThemeId) { ThemeCatalog.findById(prefs.activeThemeId) }
    val snackbarHostState = remember { SnackbarHostState() }

    var surface by remember(prefs.onboardingCompleted) {
        mutableStateOf(if (prefs.onboardingCompleted) RootSurface.DESKTOP else RootSurface.ONBOARDING)
    }
    var activeHubTab by remember { mutableStateOf(HubTab.HOME) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showPermissionsCenter by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }

    var pendingWidgetId by remember { mutableStateOf(-1) }
    var pendingWidgetProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusBanner()
        }
    }

    LaunchedEffect(launchSignal) {
        when (launchSignal) {
            MainActivity.DEST_GHOST_VAULT -> {
                activeHubTab = HubTab.PRIVACY
                surface = RootSurface.HUB
                showControlCenter = false
                onConsumeLaunchSignal()
            }
            MainActivity.DEST_CONTROL_CENTER -> {
                vm.refreshControlSnapshot()
                showControlCenter = true
                onConsumeLaunchSignal()
            }
            "HOME" -> {
                surface = RootSurface.DESKTOP
                showControlCenter = false
                showPermissionsCenter = false
                showDiagnostics = false
                showWidgetPicker = false
                onConsumeLaunchSignal()
            }
        }
    }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        vm.refreshPermissionsAndEnvironment()
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshPermissionsAndEnvironment()
    }

    val widgetConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val info = pendingWidgetProvider
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && info != null && id != -1) {
            vm.addExternalWidget(id, info)
        } else if (id != -1) {
            vm.widgetManager.deleteWidgetId(id)
        }
        pendingWidgetId = -1
        pendingWidgetProvider = null
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val info = pendingWidgetProvider
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && info != null && id != -1) {
            if (info.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                widgetConfigLauncher.launch(cfgIntent)
            } else {
                vm.addExternalWidget(id, info)
                pendingWidgetId = -1
                pendingWidgetProvider = null
            }
        } else {
            if (id != -1) vm.widgetManager.deleteWidgetId(id)
            pendingWidgetId = -1
            pendingWidgetProvider = null
        }
    }

    val requestRoleHome: () -> Unit = {
        val intent = vm.permissionManager.buildRoleHomeIntent()
        if (intent != null) {
            roleHomeLauncher.launch(intent)
        } else {
            vm.permissionManager.openSafeSettingsIntent(PermissionKey.ROLE_HOME)
        }
    }

    val triggerBiometric: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle("Unlock Ghost Vault")
                .setSubtitle("Authenticate to view hidden apps")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton("Use PIN", activity.mainExecutor) { _: DialogInterface, _: Int -> }
            }
            val prompt = builder.build()
            prompt.authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        vm.unlockVaultViaBiometric()
                    }
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (surface) {
            RootSurface.ONBOARDING -> {
                OnboardingScreen(
                    prefs = prefs,
                    isDefaultLauncher = isDefaultLauncher,
                    permissions = permissions,
                    onRequestRoleHome = requestRoleHome,
                    onSelectPreset = { id, mat, style ->
                        vm.applyThemePreset(id, mat, style)
                    },
                    onOpenPermissionSettings = { key ->
                        vm.permissionManager.openSafeSettingsIntent(key)
                    },
                    onFinish = {
                        coroutineScope.launch { vm.prefsRepo.setOnboardingCompleted(true) }
                        surface = RootSurface.DESKTOP
                    }
                )
            }

            RootSurface.DESKTOP -> {
                LauncherDesktopScreen(
                    prefs = prefs,
                    isDefaultLauncher = isDefaultLauncher,
                    hasContactsPermission = hasContactsPermission,
                    installedApps = installedApps,
                    desktopItems = desktopItems,
                    folders = folders,
                    customizations = customizations,
                    widgetSlots = widgetSlots,
                    availableWidgets = availableWidgets,
                    widgetManager = vm.widgetManager,
                    islandState = islandState,
                    spotlightContacts = spotlightContacts,
                    getCachedIcon = vm::getCachedAppIcon,
                    loadIcon = vm::getAppIcon,
                    onLoadShortcuts = vm::loadAppShortcuts,
                    onLaunchApp = vm::launchApp,
                    onLaunchShortcut = vm::launchShortcut,
                    onAddAppToDesktop = vm::addAppToDesktop,
                    onPinToDock = vm::pinToDock,
                    onMoveDockItem = vm::moveDockItem,
                    onUnpinFromDock = vm::unpinFromDock,
                    onRemoveDesktopItem = vm::removeDesktopItem,
                    onMergeIntoFolder = vm::createFolderByMerge,
                    onAddItemToFolder = vm::addItemToFolder,
                    onRenameFolder = vm::renameFolder,
                    onRemoveFromFolder = vm::removeFromFolder,
                    onDissolveFolder = vm::dissolveFolder,
                    onMoveItemPage = vm::moveOrSwapItem,
                    onSaveAppCustomization = vm::saveAppCustomization,
                    onResetAppCustomization = vm::resetAppCustomization,
                    onOpenHub = {
                        activeHubTab = HubTab.HOME
                        surface = RootSurface.HUB
                    },
                    onOpenControlCenter = {
                        vm.refreshControlSnapshot()
                        showControlCenter = true
                    },
                    onOpenGhostVault = {
                        activeHubTab = HubTab.PRIVACY
                        surface = RootSurface.HUB
                    },
                    onRequestRoleHome = requestRoleHome,
                    onRequestContactsAccess = {
                        coroutineScope.launch { vm.prefsRepo.setSpotlightContacts(true) }
                        if (!vm.hasContactsPermission()) {
                            runtimePermLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    onSpotlightQueryChanged = vm::updateSpotlightQuery,
                    onShowMessage = vm::showStatusMessage,
                    onOpenAppInfo = vm.appDiscovery::openAppInfo,
                    onUninstallApp = vm.appDiscovery::requestUninstall,
                    onAddNativeWidget = { showWidgetPicker = true }
                )
            }

            RootSurface.HUB -> {
                HubShellScreen(
                    activeTab = activeHubTab,
                    accentColor = themePreset.primaryAccent,
                    onSelectTab = { activeHubTab = it },
                    onReturnToDesktop = { surface = RootSurface.DESKTOP }
                ) { tab ->
                    when (tab) {
                        HubTab.HOME -> HubHomeTab(
                            prefs = prefs,
                            isDefaultLauncher = isDefaultLauncher,
                            permissions = permissions,
                            islandState = islandState,
                            accentColor = themePreset.primaryAccent,
                            onReturnToDesktop = { surface = RootSurface.DESKTOP },
                            onRequestRoleHome = requestRoleHome,
                            onOpenControlCenter = {
                                vm.refreshControlSnapshot()
                                showControlCenter = true
                            },
                            onOpenPermissionsCenter = { showPermissionsCenter = true },
                            onOpenDiagnostics = { showDiagnostics = true },
                            onOpenWidgetPicker = { showWidgetPicker = true },
                            onSelectFocusMode = { mode ->
                                coroutineScope.launch { vm.prefsRepo.setFocusMode(mode) }
                            },
                            onOpenOnboarding = { surface = RootSurface.ONBOARDING }
                        )

                        HubTab.PRIVACY -> HubPrivacyTab(
                            prefs = prefs,
                            installedApps = installedApps,
                            vaultUnlocked = vaultUnlocked,
                            secondSpaceCaps = secondSpaceCaps,
                            accentColor = themePreset.primaryAccent,
                            getCachedIcon = vm::getCachedAppIcon,
                            loadIcon = vm::getAppIcon,
                            onSetupVaultSecret = vm::setupVaultSecret,
                            onVerifyVaultSecret = vm::attemptVaultUnlock,
                            onRequestBiometricUnlock = triggerBiometric,
                            onLockVault = vm::lockVault,
                            onToggleAppHidden = vm::toggleAppHidden,
                            onOpenSystemSpaceSettings = { vm.secondSpaceDetector.openSystemSecurityOrUsers() },
                            onToggleSpotlightContacts = { enabled ->
                                if (enabled && !vm.hasContactsPermission()) {
                                    runtimePermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                                coroutineScope.launch { vm.prefsRepo.setSpotlightContacts(enabled) }
                            }
                        )

                        HubTab.THEMES -> HubThemesTab(
                            prefs = prefs,
                            lastKnownGood = lastKnownGood,
                            accentColor = themePreset.primaryAccent,
                            onApplyTheme = vm::applyThemePreset,
                            onRestoreLastKnownGood = vm::restoreLastKnownGood,
                            onApplyWallpaper = vm::applyWallpaper,
                            onLaunchLiveWallpaperChooser = { vm.wallpaperApplier.launchLiveWallpaperChooser() }
                        )

                        HubTab.CUSTOMIZATION -> HubCustomizationTab(
                            prefs = prefs,
                            installedApps = installedApps,
                            customizations = customizations,
                            accentColor = themePreset.primaryAccent,
                            getCachedIcon = vm::getCachedAppIcon,
                            loadIcon = vm::getAppIcon,
                            onSelectPendingControlCenter = { design ->
                                coroutineScope.launch { vm.prefsRepo.setPendingControlCenterDesign(design) }
                            },
                            onUpdateGrid = { cols, rows, sizeDp, labels ->
                                coroutineScope.launch { vm.prefsRepo.setGridConfig(cols, rows, sizeDp, labels) }
                            },
                            onSelectIslandStyle = { style ->
                                coroutineScope.launch { vm.prefsRepo.setIslandStyle(style) }
                            },
                            onSelectIslandMode = { mode ->
                                if (mode == com.example.data.prefs.IslandMode.MODE_B_OVERLAY &&
                                    !vm.permissionManager.canDrawOverlays()
                                ) {
                                    vm.permissionManager.openSafeSettingsIntent(PermissionKey.SYSTEM_ALERT_WINDOW)
                                }
                                coroutineScope.launch { vm.prefsRepo.setIslandMode(mode) }
                            },
                            onToggleReduceMotion = { enabled ->
                                coroutineScope.launch { vm.prefsRepo.setReduceMotion(enabled) }
                            },
                            onToggleHaptics = { enabled ->
                                coroutineScope.launch { vm.prefsRepo.setHapticsEnabled(enabled) }
                            },
                            onSaveAppCustomization = { app, label, uri, category ->
                                vm.saveAppCustomization(app, label, uri, category)
                            },
                            onResetAppCustomization = vm::resetAppCustomization
                        )
                    }
                }
            }
        }

        if (showControlCenter) {
            ControlCenterModal(
                prefs = prefs,
                snapshot = controlSnapshot,
                accentColor = themePreset.primaryAccent,
                onToggleTorch = vm::toggleTorch,
                onToggleDnd = vm::toggleDnd,
                onOpenConnectivityPanel = { vm.systemControls.openConnectivityPanel() },
                onOpenBluetoothSettings = { vm.systemControls.openBluetoothSettings() },
                onOpenAirplaneSettings = { vm.systemControls.openAirplaneSettings() },
                onOpenBatterySaverSettings = { vm.systemControls.openBatterySaverSettings() },
                onVolumeChanged = vm::setMediaVolume,
                onBrightnessChanged = vm::setBrightness,
                onGrantWriteSettings = { vm.systemControls.openWriteSettingsAccess() },
                onDismiss = { showControlCenter = false }
            )
        }

        if (showPermissionsCenter) {
            PermissionsCenterModal(
                prefs = prefs,
                permissions = permissions,
                accentColor = themePreset.primaryAccent,
                onRequestRoleHome = requestRoleHome,
                onRequestRuntimePermission = { perm -> runtimePermLauncher.launch(perm) },
                onOpenSettings = { key -> vm.permissionManager.openSafeSettingsIntent(key) },
                onDismiss = { showPermissionsCenter = false }
            )
        }

        if (showDiagnostics) {
            DiagnosticsSafeModeModal(
                prefs = prefs,
                isDefaultLauncher = isDefaultLauncher,
                logs = diagnosticLogs,
                accentColor = themePreset.primaryAccent,
                onToggleSafeMode = vm::toggleSafeMode,
                onRestoreLastKnownGood = vm::restoreLastKnownGood,
                onOpenHomeSettings = { vm.permissionManager.openSafeSettingsIntent(PermissionKey.ROLE_HOME) },
                onBuildExportJson = vm::buildRedactedDiagnosticsJson,
                onDismiss = { showDiagnostics = false }
            )
        }

        if (showWidgetPicker) {
            WidgetPickerModal(
                prefs = prefs,
                providers = availableWidgets,
                accentColor = themePreset.primaryAccent,
                onPickProvider = { info ->
                    val newId = vm.widgetManager.allocateWidgetId()
                    if (vm.widgetManager.tryBindWidget(newId, info.provider)) {
                        if (info.configure != null) {
                            pendingWidgetId = newId
                            pendingWidgetProvider = info
                            val cfg = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                                component = info.configure
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                            }
                            widgetConfigLauncher.launch(cfg)
                        } else {
                            vm.addExternalWidget(newId, info)
                        }
                    } else {
                        pendingWidgetId = newId
                        pendingWidgetProvider = info
                        widgetBindLauncher.launch(vm.widgetManager.buildBindConsentIntent(newId, info.provider))
                    }
                },
                onDismiss = { showWidgetPicker = false }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp)
        )
    }
}
