@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.apps.AppCategory
import com.example.data.apps.ContactSearchResult
import com.example.data.apps.InstalledApp
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.DesktopItemEntity
import com.example.data.local.FolderEntity
import com.example.data.local.WidgetSlotEntity
import com.example.data.prefs.IslandMode
import com.example.data.prefs.Mark31Prefs
import com.example.island.IslandEngine
import com.example.island.IslandUiState
import com.example.ui.AviUiState
import com.example.ui.components.UnifiedIslandOverlayCard
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IceCyanHighlight
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperCatalog
import com.example.widgets.ExternalWidgetHostSlot
import com.example.widgets.LauncherAppWidgetManager
import com.example.widgets.Mark31WidgetStackCard

@Composable
fun LauncherDesktopScreen(
    prefs: Mark31Prefs,
    isDefaultLauncher: Boolean,
    installedApps: List<InstalledApp>,
    desktopItems: List<DesktopItemEntity>,
    folders: List<FolderEntity>,
    customizations: Map<String, AppCustomizationEntity>,
    widgetSlots: List<WidgetSlotEntity>,
    availableWidgets: List<AppWidgetProviderInfo>,
    widgetManager: LauncherAppWidgetManager,
    islandState: IslandUiState,
    aviState: AviUiState,
    spotlightContacts: List<ContactSearchResult>,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onPinToDock: (InstalledApp) -> Unit,
    onRemoveDesktopItem: (String) -> Unit,
    onMergeIntoFolder: (DesktopItemEntity, DesktopItemEntity) -> Unit,
    onRenameFolder: (FolderEntity, String) -> Unit,
    onRemoveFromFolder: (DesktopItemEntity) -> Unit,
    onMoveItemPage: (DesktopItemEntity, Int, Int, Int) -> Unit,
    onOpenHub: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenGhostVault: () -> Unit,
    onOpenAviSheet: () -> Unit,
    onRequestRoleHome: () -> Unit,
    onAskAvi: (String) -> Unit,
    onSpotlightQueryChanged: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onAddNativeWidget: () -> Unit
) {
    val activeTheme = remember(prefs.activeThemeId) { ThemeCatalog.findById(prefs.activeThemeId) }
    val wallpaper = remember(prefs.wallpaperId) { WallpaperCatalog.findById(prefs.wallpaperId) }

    var editMode by remember { mutableStateOf(false) }
    var spotlightOpen by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var selectedItemForAction by remember { mutableStateOf<DesktopItemEntity?>(null) }

    BackHandler(enabled = editMode || spotlightOpen || openFolder != null) {
        when {
            spotlightOpen -> spotlightOpen = false
            openFolder != null -> openFolder = null
            editMode -> editMode = false
        }
    }

    val visibleApps = remember(installedApps, prefs.hiddenAppKeys) {
        installedApps.filterNot { it.appKey in prefs.hiddenAppKeys }
    }
    val appByKey = remember(visibleApps) { visibleApps.associateBy { it.appKey } }

    val homePagesCount = remember(desktopItems, folders, widgetSlots) {
        val maxItemPage = desktopItems.filterNot { it.isDock }.maxOfOrNull { it.pageIndex } ?: 0
        val maxWidgetPage = widgetSlots.maxOfOrNull { it.pageIndex } ?: 0
        (maxOf(maxItemPage, maxWidgetPage, 1) + 1).coerceAtMost(5)
    }
    // Total pages = homePagesCount + 1 (final App Library page)
    val totalPages = homePagesCount + 1
    val pagerState = rememberPagerState(pageCount = { totalPages })

    var swipeDownAccumulator by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Wallpaper layer (static drawable, custom Photo Picker URI, or procedural slate)
        DesktopWallpaperLayer(
            prefs = prefs,
            wallpaperDrawableRes = wallpaper.drawableRes,
            gradientStart = wallpaper.gradientStart,
            gradientEnd = wallpaper.gradientEnd
        )

        // 2. Main Desktop Scaffold respecting status bar, display cutout, and navigation insets
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .pointerInput(editMode) {
                    if (!editMode) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (swipeDownAccumulator > 58f) {
                                    spotlightOpen = true
                                } else if (swipeDownAccumulator < -72f) {
                                    onOpenControlCenter()
                                }
                                swipeDownAccumulator = 0f
                            },
                            onVerticalDrag = { _, dy -> swipeDownAccumulator += dy }
                        )
                    }
                }
        ) {
            // Top Safe Zone: Unified Island (Mode A) + subtle Hub/Control/Vault actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // MARK 31 Brand Mark: tap opens Hub, long-press enters Ghost Vault secretly!
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .testTag("desktop_brand_vault_trigger")
                        .size(40.dp)
                        .combinedClickable(
                            onClick = onOpenHub,
                            onLongClick = onOpenGhostVault
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mark31_icon_fg_1796228710914),
                        contentDescription = stringResource(id = R.string.cd_mark31_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!islandState.overlayActive || prefs.islandMode == IslandMode.MODE_A_IN_HOME) {
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        UnifiedIslandOverlayCard(
                            state = islandState,
                            onTap = { IslandEngine.toggleExpand() },
                            onDismiss = { IslandEngine.dismissBannerOrCollapse() },
                            onCycle = { IslandEngine.cycleActivity(it) },
                            reduceMotion = prefs.reduceMotion || prefs.safeModeEnabled
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = onOpenControlCenter,
                    modifier = Modifier
                        .testTag("desktop_control_center_button")
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(id = R.string.cd_open_control_center),
                        tint = SilverPrimary
                    )
                }
            }

            // Non-blocking prompt if not default Home launcher or Safe Mode active
            if (!isDefaultLauncher || prefs.safeModeEnabled) {
                Surface(
                    color = if (prefs.safeModeEnabled) NothingRedAccent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .clickable { if (!isDefaultLauncher) onRequestRoleHome() else onOpenHub() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (prefs.safeModeEnabled) {
                                "Safe Mode Active — blur & overlays paused"
                            } else {
                                "Tap to set MARK 31 as Default Home"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverPrimary
                        )
                        Text("Manage", style = MaterialTheme.typography.labelSmall, color = activeTheme.primaryAccent)
                    }
                }
            }

            if (editMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Mode • Tap an icon for Move / Folder options",
                        style = MaterialTheme.typography.labelSmall,
                        color = activeTheme.primaryAccent
                    )
                    TextButton(
                        onClick = { editMode = false },
                        modifier = Modifier.testTag("desktop_done_editing_button")
                    ) {
                        Text("Done", color = SilverPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 3. Pager: Home Pages + Final App Library Page
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                if (pageIndex < homePagesCount) {
                    DesktopHomePage(
                        pageIndex = pageIndex,
                        prefs = prefs,
                        accentColor = activeTheme.primaryAccent,
                        appByKey = appByKey,
                        desktopItems = desktopItems.filter { !it.isDock && it.folderId == null && it.pageIndex == pageIndex },
                        allPageItems = desktopItems.filter { !it.isDock && it.folderId == null },
                        folders = folders.filter { it.pageIndex == pageIndex },
                        allFolderItems = desktopItems,
                        customizations = customizations,
                        widgetSlots = widgetSlots.filter { it.pageIndex == pageIndex },
                        availableWidgets = availableWidgets,
                        widgetManager = widgetManager,
                        islandState = islandState,
                        editMode = editMode,
                        loadIcon = loadIcon,
                        onEnterEditMode = { editMode = true },
                        onLaunchApp = onLaunchApp,
                        onOpenFolder = { openFolder = it },
                        onSelectItemForEdit = { selectedItemForAction = it },
                        onOpenSpotlight = { spotlightOpen = true },
                        onAskAvi = onOpenAviSheet,
                        onAddNativeWidget = onAddNativeWidget
                    )
                } else {
                    AppLibraryPage(
                        apps = visibleApps,
                        customizations = customizations,
                        prefs = prefs,
                        accentColor = activeTheme.primaryAccent,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onPinToDock = onPinToDock,
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp
                    )
                }
            }

            // 4. Page Indicator Dots + Search Pill trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { spotlightOpen = true },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.testTag("desktop_spotlight_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Open Spotlight", tint = SilverMuted, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Search & Avi", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                repeat(totalPages) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val isLib = idx == totalPages - 1
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (isCurrent) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> activeTheme.primaryAccent
                                    isLib -> SilverMuted.copy(alpha = 0.65f)
                                    else -> SilverMuted.copy(alpha = 0.30f)
                                }
                            )
                    )
                }
            }

            // 5. Floating Glass Dock (4-5 pinned apps + MARK 31 Hub entry, never showing 4 management tabs here)
            val dockItems = remember(desktopItems) {
                desktopItems.filter { it.isDock }.sortedBy { it.column }.take(5)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    material = prefs.activeGlassMaterial,
                    shape = RoundedCornerShape(30.dp),
                    accentColor = activeTheme.primaryAccent,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        dockItems.forEach { item ->
                            val appKey = "${item.packageName}#${item.userSerial}"
                            val app = appByKey[appKey]
                            if (app != null) {
                                LauncherAppIconTile(
                                    app = app,
                                    customLabel = customizations[appKey]?.customLabel,
                                    customIconUri = customizations[appKey]?.customIconUri,
                                    iconSize = 50.dp,
                                    showLabel = false,
                                    editMode = editMode,
                                    reduceMotion = prefs.reduceMotion || prefs.safeModeEnabled,
                                    loadIcon = loadIcon,
                                    onClick = {
                                        if (editMode) onRemoveDesktopItem(item.itemKey) else onLaunchApp(app)
                                    },
                                    onLongClick = { editMode = true }
                                )
                            }
                        }

                        // Dedicated MARK 31 Hub shortcut in dock
                        Box(
                            modifier = Modifier
                                .testTag("dock_open_hub_button")
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(activeTheme.primaryAccent.copy(alpha = 0.16f))
                                .clickable(onClick = onOpenHub),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = stringResource(id = R.string.cd_open_hub),
                                tint = activeTheme.primaryAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Folder Overlay
        openFolder?.let { folder ->
            val members = desktopItems.filter { it.folderId == folder.folderId }
            FolderModalDialog(
                folder = folder,
                members = members,
                appByKey = appByKey,
                customizations = customizations,
                prefs = prefs,
                loadIcon = loadIcon,
                onLaunchApp = {
                    openFolder = null
                    onLaunchApp(it)
                },
                onRename = { newTitle ->
                    onRenameFolder(folder, newTitle)
                    openFolder = folder.copy(title = newTitle)
                },
                onRemoveMember = onRemoveFromFolder,
                onDismiss = { openFolder = null }
            )
        }

        // 7. Edit Mode Item Action Sheet
        selectedItemForAction?.let { item ->
            val otherItems = desktopItems.filter { !it.isDock && it.folderId == null && it.itemKey != item.itemKey }
            AlertDialog(
                onDismissRequest = { selectedItemForAction = null },
                containerColor = Color(0xFF141820),
                title = { Text("Organize Item", color = SilverPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val nextPage = (item.pageIndex + 1) % homePagesCount
                            onMoveItemPage(item, nextPage, 2, item.column)
                            selectedItemForAction = null
                        }) {
                            Text("Move to Page ${((item.pageIndex + 1) % homePagesCount) + 1}")
                        }
                        otherItems.firstOrNull { it.pageIndex == item.pageIndex }?.let { neighbor ->
                            val neighborName = customizations["${neighbor.packageName}#${neighbor.userSerial}"]?.customLabel
                                ?: appByKey["${neighbor.packageName}#${neighbor.userSerial}"]?.originalLabel
                                ?: neighbor.packageName
                            TextButton(onClick = {
                                onMergeIntoFolder(item, neighbor)
                                selectedItemForAction = null
                            }) {
                                Text("Merge into Folder with $neighborName")
                            }
                        }
                        TextButton(onClick = {
                            onRemoveDesktopItem(item.itemKey)
                            selectedItemForAction = null
                        }) {
                            Text("Remove from Desktop", color = NothingRedAccent)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedItemForAction = null }) {
                        Text("Close")
                    }
                }
            )
        }

        // 8. Spotlight Search + Live Avi AI Overlay
        AnimatedVisibility(visible = spotlightOpen) {
            SpotlightSearchOverlay(
                prefs = prefs,
                apps = visibleApps,
                customizations = customizations,
                contacts = spotlightContacts,
                aviState = aviState,
                accentColor = activeTheme.primaryAccent,
                loadIcon = loadIcon,
                onQueryChanged = onSpotlightQueryChanged,
                onLaunchApp = {
                    spotlightOpen = false
                    onLaunchApp(it)
                },
                onAskAvi = onAskAvi,
                onDismiss = { spotlightOpen = false }
            )
        }
    }
}

@Composable
private fun DesktopWallpaperLayer(
    prefs: Mark31Prefs,
    wallpaperDrawableRes: Int?,
    gradientStart: Color,
    gradientEnd: Color
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !prefs.customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = Uri.parse(prefs.customWallpaperUri),
                    contentDescription = "Custom wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            wallpaperDrawableRes != null -> {
                Image(
                    painter = painterResource(id = wallpaperDrawableRes),
                    contentDescription = "MARK 31 wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(gradientStart, gradientEnd)))
                )
            }
        }
        // Contrast scrim so icon labels remain crisp on bright wallpapers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (prefs.wallpaperDimPercent / 100f).coerceIn(0f, 0.65f)))
        )
    }
}

@Composable
private fun DesktopHomePage(
    pageIndex: Int,
    prefs: Mark31Prefs,
    accentColor: Color,
    appByKey: Map<String, InstalledApp>,
    desktopItems: List<DesktopItemEntity>,
    allPageItems: List<DesktopItemEntity>,
    folders: List<FolderEntity>,
    allFolderItems: List<DesktopItemEntity>,
    customizations: Map<String, AppCustomizationEntity>,
    widgetSlots: List<WidgetSlotEntity>,
    availableWidgets: List<AppWidgetProviderInfo>,
    widgetManager: LauncherAppWidgetManager,
    islandState: IslandUiState,
    editMode: Boolean,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onEnterEditMode: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: (FolderEntity) -> Unit,
    onSelectItemForEdit: (DesktopItemEntity) -> Unit,
    onOpenSpotlight: () -> Unit,
    onAskAvi: () -> Unit,
    onAddNativeWidget: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = {},
                onLongClick = onEnterEditMode
            )
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        // Dynamically reduce rows on shorter screens so labels never collide with the dock
        val effectiveRows = if (maxHeight < 460.dp) minOf(prefs.gridRows, 4) else prefs.gridRows
        val cols = if (maxWidth > 620.dp) maxOf(prefs.gridColumns, 5) else prefs.gridColumns

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Widgets on this page
            widgetSlots.forEach { slot ->
                if (slot.nativeWidgetType != null) {
                    Mark31WidgetStackCard(
                        material = prefs.activeGlassMaterial,
                        islandStyle = prefs.islandStyle,
                        accentColor = accentColor,
                        safeMode = prefs.safeModeEnabled,
                        islandState = islandState,
                        onAskAvi = onAskAvi
                    )
                } else if (slot.appWidgetId != -1) {
                    val info = availableWidgets.firstOrNull {
                        it.provider.packageName == slot.providerPackage && it.provider.className == slot.providerClass
                    }
                    if (info != null) {
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        ) {
                            ExternalWidgetHostSlot(
                                widgetManager = widgetManager,
                                appWidgetId = slot.appWidgetId,
                                providerInfo = info
                            )
                        }
                    }
                }
            }

            if (widgetSlots.isEmpty() && pageIndex == 1 && editMode) {
                Surface(
                    onClick = onAddNativeWidget,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(76.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tap to place Widget Stack or External Widget", color = SilverPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Folders + App Grid
            val combinedCells = remember(desktopItems, folders) {
                val fNodes = folders.map { folder -> DesktopNode.FolderNode(folder) }
                val aNodes = desktopItems.mapNotNull { item ->
                    val app = appByKey["${item.packageName}#${item.userSerial}"] ?: return@mapNotNull null
                    DesktopNode.AppNode(item, app)
                }
                (fNodes + aNodes).take(cols * effectiveRows)
            }

            if (combinedCells.isEmpty() && widgetSlots.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allPageItems.isEmpty()) {
                            "Loading installed apps…"
                        } else {
                            "Empty page • Swipe down for Spotlight or long-press to edit"
                        },
                        color = SilverMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clickable { onOpenSpotlight() }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false,
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = combinedCells,
                        key = { it.key }
                    ) { node ->
                        when (node) {
                            is DesktopNode.FolderNode -> {
                                val count = allFolderItems.count { it.folderId == node.folder.folderId }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenFolder(node.folder) }
                                        .padding(4.dp)
                                ) {
                                    GlassSurface(
                                        material = prefs.activeGlassMaterial,
                                        shape = RoundedCornerShape(18.dp),
                                        accentColor = accentColor,
                                        safeMode = prefs.safeModeEnabled,
                                        modifier = Modifier.size(prefs.iconSizeDp.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(Icons.Default.Folder, contentDescription = node.folder.title, tint = accentColor, modifier = Modifier.size(28.dp))
                                            Text(
                                                text = count.toString(),
                                                fontSize = 10.sp,
                                                color = ObsidianBlack,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (prefs.showAppLabels) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = node.folder.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilverPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            is DesktopNode.AppNode -> {
                                val custom = customizations[node.app.appKey]
                                LauncherAppIconTile(
                                    app = node.app,
                                    customLabel = custom?.customLabel,
                                    customIconUri = custom?.customIconUri,
                                    iconSize = prefs.iconSizeDp.dp,
                                    showLabel = prefs.showAppLabels,
                                    editMode = editMode,
                                    reduceMotion = prefs.reduceMotion || prefs.safeModeEnabled,
                                    loadIcon = loadIcon,
                                    onClick = {
                                        if (editMode) onSelectItemForEdit(node.item) else onLaunchApp(node.app)
                                    },
                                    onLongClick = onEnterEditMode
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface DesktopNode {
    val key: String
    data class FolderNode(val folder: FolderEntity) : DesktopNode {
        override val key: String = "folder_${folder.folderId}"
    }
    data class AppNode(val item: DesktopItemEntity, val app: InstalledApp) : DesktopNode {
        override val key: String = item.itemKey
    }
}

@Composable
fun LauncherAppIconTile(
    app: InstalledApp,
    customLabel: String?,
    customIconUri: String?,
    iconSize: Dp,
    showLabel: Boolean,
    editMode: Boolean,
    reduceMotion: Boolean,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.appKey) {
        value = loadIcon(app)
    }

    val jiggleAngle = if (editMode && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "jiggle")
        val anim by transition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(tween(130), RepeatMode.Reverse),
            label = "angle"
        )
        anim
    } else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = jiggleAngle }
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(2.dp)
    ) {
        Surface(
            color = Color(0xFF171A22),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.size(iconSize)
        ) {
            when {
                !customIconUri.isNullOrBlank() -> {
                    AsyncImage(
                        model = Uri.parse(customIconUri),
                        contentDescription = customLabel ?: app.originalLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                iconBitmap != null -> {
                    Image(
                        bitmap = iconBitmap!!,
                        contentDescription = customLabel ?: app.originalLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = (customLabel ?: app.originalLabel).take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = SilverPrimary
                        )
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = customLabel ?: app.originalLabel,
                style = MaterialTheme.typography.labelSmall,
                color = SilverPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AppLibraryPage(
    apps: List<InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    prefs: Mark31Prefs,
    accentColor: Color,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onPinToDock: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val filtered = remember(apps, query, selectedCategory, customizations) {
        apps.filter { app ->
            val label = customizations[app.appKey]?.customLabel ?: app.originalLabel
            val catMatch = selectedCategory == null || app.category == selectedCategory
            val qMatch = query.isBlank() || label.contains(query, ignoreCase = true)
            catMatch && qMatch
        }
    }

    val privateApps = remember(filtered) { filtered.filter { it.isPrivateProfile } }
    val standardApps = remember(filtered) { filtered.filterNot { it.isPrivateProfile } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "App Library",
            style = MaterialTheme.typography.headlineMedium,
            color = SilverPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter installed apps…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_library_search_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterPill(
                label = "All",
                selected = selectedCategory == null,
                accent = accentColor,
                onClick = { selectedCategory = null }
            )
            AppCategory.entries.take(3).forEach { cat ->
                FilterPill(
                    label = cat.title.substringBefore(" "),
                    selected = selectedCategory == cat,
                    accent = accentColor,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (privateApps.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Android Private Space", style = MaterialTheme.typography.labelSmall, color = accentColor)
                    }
                }
            }
            items(standardApps + privateApps, key = { it.appKey }) { app ->
                var menuOpen by remember { mutableStateOf(false) }
                val custom = customizations[app.appKey]
                GlassSurface(
                    material = prefs.activeGlassMaterial,
                    shape = RoundedCornerShape(18.dp),
                    accentColor = accentColor,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onLaunchApp(app) },
                            onLongClick = { menuOpen = true }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LauncherAppIconTile(
                            app = app,
                            customLabel = custom?.customLabel,
                            customIconUri = custom?.customIconUri,
                            iconSize = 44.dp,
                            showLabel = false,
                            editMode = false,
                            reduceMotion = true,
                            loadIcon = loadIcon,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { menuOpen = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = custom?.customLabel ?: app.originalLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = SilverPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (app.isPrivateProfile) "Private Space" else app.category.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMuted
                            )
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.Settings, contentDescription = "App actions", tint = SilverMuted, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Pin to Dock") },
                                    onClick = { menuOpen = false; onPinToDock(app) }
                                )
                                DropdownMenuItem(
                                    text = { Text("App Info") },
                                    onClick = { menuOpen = false; onOpenAppInfo(app.packageName) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Uninstall") },
                                    onClick = { menuOpen = false; onUninstallApp(app.packageName) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, if (selected) accent else Color.White.copy(alpha = 0.12f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else SilverPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FolderModalDialog(
    folder: FolderEntity,
    members: List<DesktopItemEntity>,
    appByKey: Map<String, InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    prefs: Mark31Prefs,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onRename: (String) -> Unit,
    onRemoveMember: (DesktopItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var titleInput by remember(folder.title) { mutableStateOf(folder.title) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            material = prefs.activeGlassMaterial,
            shape = RoundedCornerShape(28.dp),
            safeMode = prefs.safeModeEnabled,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = {
                            titleInput = it
                            onRename(it)
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close folder", tint = SilverMuted)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(220.dp)
                ) {
                    items(members, key = { it.itemKey }) { item ->
                        val app = appByKey["${item.packageName}#${item.userSerial}"]
                        if (app != null) {
                            val custom = customizations[app.appKey]
                            LauncherAppIconTile(
                                app = app,
                                customLabel = custom?.customLabel,
                                customIconUri = custom?.customIconUri,
                                iconSize = 52.dp,
                                showLabel = true,
                                editMode = false,
                                reduceMotion = true,
                                loadIcon = loadIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onRemoveMember(item) }
                            )
                        }
                    }
                }
                Text(
                    text = "Long-press an app inside the folder to move it back to Desktop.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMuted
                )
            }
        }
    }
}

@Composable
private fun SpotlightSearchOverlay(
    prefs: Mark31Prefs,
    apps: List<InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    contacts: List<ContactSearchResult>,
    aviState: AviUiState,
    accentColor: Color,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onQueryChanged: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAskAvi: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val matchingApps = remember(query, apps, customizations) {
        if (query.isBlank()) apps.take(8)
        else apps.filter {
            val label = customizations[it.appKey]?.customLabel ?: it.originalLabel
            label.contains(query, ignoreCase = true)
        }.take(12)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onQueryChanged(it)
                    },
                    placeholder = { Text("Search apps, contacts, or ask Avi AI…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentColor) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("spotlight_query_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Spotlight", tint = SilverPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Low-latency Avi AI Card
            if (query.isNotBlank() || aviState !is AviUiState.Idle) {
                GlassSurface(
                    material = prefs.activeGlassMaterial,
                    accentColor = accentColor,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Avi AI • Gemini 3.1 Flash-Lite", style = MaterialTheme.typography.labelSmall, color = accentColor)
                            }
                            if (query.isNotBlank()) {
                                Surface(
                                    onClick = { onAskAvi(query) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentColor.copy(alpha = 0.2f),
                                    modifier = Modifier.testTag("spotlight_ask_avi_button")
                                ) {
                                    Text("Ask Avi", style = MaterialTheme.typography.labelSmall, color = SilverPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        when (aviState) {
                            AviUiState.Idle -> Text("Tap 'Ask Avi' for an instant answer.", color = SilverMuted, style = MaterialTheme.typography.bodyMedium)
                            AviUiState.Thinking -> Text("Streaming response…", color = accentColor, style = MaterialTheme.typography.bodyMedium)
                            is AviUiState.Streaming -> Text(aviState.text, color = SilverPrimary, style = MaterialTheme.typography.bodyMedium)
                            is AviUiState.Success -> {
                                Text(aviState.text, color = SilverPrimary, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${aviState.latencyMs} ms", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                            }
                            is AviUiState.Error -> Text(aviState.message, color = NothingRedAccent, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matchingApps, key = { it.appKey }) { app ->
                    val custom = customizations[app.appKey]
                    GlassSurface(
                        material = prefs.activeGlassMaterial,
                        shape = RoundedCornerShape(16.dp),
                        safeMode = prefs.safeModeEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchApp(app) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LauncherAppIconTile(
                                app = app,
                                customLabel = custom?.customLabel,
                                customIconUri = custom?.customIconUri,
                                iconSize = 40.dp,
                                showLabel = false,
                                editMode = false,
                                reduceMotion = true,
                                loadIcon = loadIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = {}
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = custom?.customLabel ?: app.originalLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = SilverPrimary
                            )
                        }
                    }
                }

                if (contacts.isNotEmpty()) {
                    item {
                        Text("Contacts", style = MaterialTheme.typography.labelSmall, color = accentColor, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(contacts, key = { it.id }) { contact ->
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            shape = RoundedCornerShape(16.dp),
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    contact.phoneNumber?.let { num ->
                                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num"))
                                        context.startActivity(dial)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(contact.displayName, color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                                    contact.phoneNumber?.let { Text(it, color = SilverMuted, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
