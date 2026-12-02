@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import android.appwidget.AppWidgetProviderInfo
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R
import com.example.data.apps.AppCategory
import com.example.data.apps.AppShortcutItem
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
import com.example.ui.DesktopGridCellNode
import com.example.ui.GridCell
import com.example.ui.LauncherLogic
import com.example.ui.components.UnifiedIslandOverlayCard
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperCatalog
import com.example.widgets.ExternalWidgetHostSlot
import com.example.widgets.LauncherAppWidgetManager
import com.example.widgets.Mark31WidgetStackCard
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DropActionKind {
    MOVE,
    SWAP,
    MERGE_FOLDER,
    ADD_TO_FOLDER
}

private data class ActiveDragSession(
    val item: DesktopItemEntity,
    val app: InstalledApp,
    val pointerRoot: Offset
)

private data class HoveredDropTarget(
    val cell: GridCell,
    val action: DropActionKind,
    val targetNode: DesktopGridCellNode?
)

@Composable
fun LauncherDesktopScreen(
    prefs: Mark31Prefs,
    isDefaultLauncher: Boolean,
    hasContactsPermission: Boolean,
    installedApps: List<InstalledApp>,
    desktopItems: List<DesktopItemEntity>,
    folders: List<FolderEntity>,
    customizations: Map<String, AppCustomizationEntity>,
    widgetSlots: List<WidgetSlotEntity>,
    availableWidgets: List<AppWidgetProviderInfo>,
    widgetManager: LauncherAppWidgetManager,
    islandState: IslandUiState,
    spotlightContacts: List<ContactSearchResult>,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLoadShortcuts: suspend (InstalledApp) -> List<AppShortcutItem>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAddAppToDesktop: (InstalledApp, Int) -> Unit,
    onPinToDock: (InstalledApp, Int?) -> Unit,
    onMoveDockItem: (DesktopItemEntity, Int) -> Unit,
    onUnpinFromDock: (DesktopItemEntity) -> Unit,
    onRemoveDesktopItem: (String) -> Unit,
    onMergeIntoFolder: (DesktopItemEntity, DesktopItemEntity) -> Unit,
    onAddItemToFolder: (DesktopItemEntity, FolderEntity) -> Unit,
    onRenameFolder: (FolderEntity, String) -> Unit,
    onRemoveFromFolder: (DesktopItemEntity) -> Unit,
    onDissolveFolder: (FolderEntity) -> Unit,
    onMoveItemPage: (DesktopItemEntity, Int, Int, Int) -> Unit,
    onSaveAppCustomization: (InstalledApp, String?, String?, AppCategory?) -> Unit,
    onResetAppCustomization: (String) -> Unit,
    onOpenHub: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenGhostVault: () -> Unit,
    onRequestRoleHome: () -> Unit,
    onRequestContactsAccess: () -> Unit,
    onSpotlightQueryChanged: (String) -> Unit,
    onShowMessage: (String) -> Unit,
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
    var selectedDockItemForAction by remember { mutableStateOf<DesktopItemEntity?>(null) }
    var quickActionTarget by remember { mutableStateOf<Pair<InstalledApp, DesktopItemEntity?>?>(null) }
    var customizingApp by remember { mutableStateOf<InstalledApp?>(null) }

    // Transient Edit-Mode Drag & Drop state (cleared cleanly on cancel / Back)
    var dragSession by remember { mutableStateOf<ActiveDragSession?>(null) }
    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    val cellBoundsMap = remember { mutableStateMapOf<GridCell, Rect>() }
    val dockSlotBoundsMap = remember { mutableStateMapOf<Int, Rect>() }
    var dockRowBounds by remember { mutableStateOf<Rect?>(null) }

    val visibleApps = remember(installedApps, prefs.hiddenAppKeys) {
        installedApps.filterNot { it.appKey in prefs.hiddenAppKeys }
    }
    val appByKey = remember(visibleApps) { visibleApps.associateBy { it.appKey } }

    val homePagesCount = remember(desktopItems, folders, widgetSlots) {
        val maxItemPage = desktopItems.filterNot { it.isDock }.maxOfOrNull { it.pageIndex } ?: 0
        val maxFolderPage = folders.maxOfOrNull { it.pageIndex } ?: 0
        val maxWidgetPage = widgetSlots.maxOfOrNull { it.pageIndex } ?: 0
        (maxOf(maxItemPage, maxFolderPage, maxWidgetPage, 1) + 1).coerceAtMost(5)
    }
    val totalPages = homePagesCount + 1
    val pagerState = rememberPagerState(pageCount = { totalPages })

    BackHandler(enabled = dragSession != null || editMode || spotlightOpen || openFolder != null || quickActionTarget != null) {
        when {
            dragSession != null -> dragSession = null
            quickActionTarget != null -> quickActionTarget = null
            spotlightOpen -> {
                onSpotlightQueryChanged("")
                spotlightOpen = false
            }
            openFolder != null -> openFolder = null
            editMode -> editMode = false
        }
    }

    var swipeDownAccumulator by remember { mutableFloatStateOf(0f) }

    val pageNodesByPage = remember(
        desktopItems,
        folders,
        widgetSlots,
        appByKey,
        prefs.gridColumns,
        prefs.gridRows,
        homePagesCount
    ) {
        (0 until homePagesCount).associateWith { pageIdx ->
            LauncherLogic.layoutPageNodes(
                pageIndex = pageIdx,
                cols = prefs.gridColumns,
                rows = prefs.gridRows,
                pageItems = desktopItems.filter { !it.isDock && it.folderId == null && it.pageIndex == pageIdx },
                pageFolders = folders.filter { it.pageIndex == pageIdx },
                widgetsOnPage = widgetSlots.filter { it.pageIndex == pageIdx },
                appByKey = appByKey,
                allFolderItems = desktopItems
            )
        }
    }

    val currentHoverTarget: HoveredDropTarget? = remember(
        dragSession,
        pagerState.currentPage,
        pageNodesByPage,
        widgetSlots
    ) {
        val session = dragSession ?: return@remember null
        val page = pagerState.currentPage
        if (page >= homePagesCount) return@remember null
        if (dockRowBounds?.contains(session.pointerRoot) == true) return@remember null
        val match = cellBoundsMap.entries.firstOrNull { (cell, rect) ->
            cell.pageIndex == page && rect.contains(session.pointerRoot)
        } ?: return@remember null
        val cell = match.key
        val rect = match.value
        val pageWidgets = widgetSlots.filter { it.pageIndex == page }
        if (LauncherLogic.isOccupiedByWidget(pageWidgets, cell.row, cell.column)) {
            return@remember null
        }
        val existingNode = pageNodesByPage[page]?.firstOrNull { it.row == cell.row && it.column == cell.column }
        val action = when (existingNode) {
            null -> DropActionKind.MOVE
            is DesktopGridCellNode.FolderCell -> DropActionKind.ADD_TO_FOLDER
            is DesktopGridCellNode.AppCell -> {
                if (existingNode.item.itemKey == session.item.itemKey) {
                    DropActionKind.MOVE
                } else {
                    val dx = abs(session.pointerRoot.x - rect.center.x)
                    val dy = abs(session.pointerRoot.y - rect.center.y)
                    val isCenterHit = dx < rect.width * 0.28f && dy < rect.height * 0.28f
                    if (isCenterHit && !session.item.isDock) DropActionKind.MERGE_FOLDER else DropActionKind.SWAP
                }
            }
        }
        HoveredDropTarget(cell = cell, action = action, targetNode = existingNode)
    }

    val dockItems = remember(desktopItems) {
        desktopItems.filter { it.isDock }.sortedBy { it.column }.take(5)
    }

    val commitDragDrop: (ActiveDragSession) -> Unit = { session ->
        val pointer = session.pointerRoot
        if (dockRowBounds?.contains(pointer) == true) {
            val targetCol = dockSlotBoundsMap.entries
                .minByOrNull { abs(it.value.center.x - pointer.x) }
                ?.key ?: dockItems.size
            if (session.item.isDock) {
                onMoveDockItem(session.item, targetCol)
            } else {
                onPinToDock(session.app, targetCol)
            }
        } else {
            val hover = currentHoverTarget
            if (hover != null) {
                when (hover.action) {
                    DropActionKind.MOVE,
                    DropActionKind.SWAP -> {
                        onMoveItemPage(session.item, hover.cell.pageIndex, hover.cell.row, hover.cell.column)
                    }
                    DropActionKind.ADD_TO_FOLDER -> {
                        val folderNode = hover.targetNode as? DesktopGridCellNode.FolderCell
                        if (folderNode != null) {
                            onAddItemToFolder(session.item, folderNode.folder)
                        }
                    }
                    DropActionKind.MERGE_FOLDER -> {
                        val targetApp = hover.targetNode as? DesktopGridCellNode.AppCell
                        if (targetApp != null && targetApp.item.itemKey != session.item.itemKey) {
                            onMergeIntoFolder(session.item, targetApp.item)
                        }
                    }
                }
            }
        }
        dragSession = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.boundsInRoot().topLeft
            }
    ) {
        DesktopWallpaperLayer(
            prefs = prefs,
            wallpaperDrawableRes = wallpaper.drawableRes,
            gradientStart = wallpaper.gradientStart,
            gradientEnd = wallpaper.gradientEnd
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .pointerInput(editMode, pagerState.currentPage, homePagesCount, spotlightOpen, openFolder) {
                    if (!editMode && !spotlightOpen && openFolder == null && pagerState.currentPage < homePagesCount) {
                        detectVerticalDragGestures(
                            onDragCancel = { swipeDownAccumulator = 0f },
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
            // Top Safe Zone: Unified Island (Mode A) + Brand Trigger + Control Center
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                        text = "Edit Mode • Drag icons or tap for slot / folder options",
                        style = MaterialTheme.typography.labelSmall,
                        color = activeTheme.primaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            dragSession = null
                            editMode = false
                        },
                        modifier = Modifier.testTag("desktop_done_editing_button")
                    ) {
                        Text("Done", color = SilverPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = dragSession == null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                if (pageIndex < homePagesCount) {
                    DesktopHomePage(
                        pageIndex = pageIndex,
                        prefs = prefs,
                        accentColor = activeTheme.primaryAccent,
                        nodes = pageNodesByPage[pageIndex].orEmpty(),
                        customizations = customizations,
                        widgetSlots = widgetSlots.filter { it.pageIndex == pageIndex },
                        availableWidgets = availableWidgets,
                        widgetManager = widgetManager,
                        islandState = islandState,
                        editMode = editMode,
                        activeDragItemKey = dragSession?.item?.itemKey,
                        hoveredDropTarget = if (currentHoverTarget?.cell?.pageIndex == pageIndex) currentHoverTarget else null,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onRegisterCellBounds = { cell, rect -> cellBoundsMap[cell] = rect },
                        onStartDrag = { item, app, pointerRoot ->
                            dragSession = ActiveDragSession(item, app, pointerRoot)
                        },
                        onUpdateDrag = { delta ->
                            dragSession = dragSession?.let { it.copy(pointerRoot = it.pointerRoot + delta) }
                        },
                        onEndDrag = {
                            dragSession?.let(commitDragDrop)
                        },
                        onCancelDrag = { dragSession = null },
                        onEnterEditMode = { editMode = true },
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { app, item -> quickActionTarget = app to item },
                        onOpenFolder = { openFolder = it },
                        onSelectItemForEdit = { selectedItemForAction = it },
                        onAddNativeWidget = onAddNativeWidget
                    )
                } else {
                    AppLibraryPage(
                        apps = visibleApps,
                        customizations = customizations,
                        prefs = prefs,
                        accentColor = activeTheme.primaryAccent,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAddToDesktop = { app -> onAddAppToDesktop(app, 0) },
                        onPinToDock = { app -> onPinToDock(app, null) },
                        onCustomizeApp = { app -> customizingApp = app },
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp
                    )
                }
            }

            // Page Indicator Dots + Search Pill trigger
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
                        Text("Spotlight", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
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

            // Floating Glass Dock (4-5 pinned apps + MARK 31 Hub entry)
            val dockHovered = dragSession?.let { dockRowBounds?.contains(it.pointerRoot) == true } == true
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .onGloballyPositioned { dockRowBounds = it.boundsInRoot() },
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    material = prefs.activeGlassMaterial,
                    shape = RoundedCornerShape(30.dp),
                    accentColor = if (dockHovered) activeTheme.primaryAccent else activeTheme.primaryAccent.copy(alpha = 0.7f),
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .then(
                            if (dockHovered) {
                                Modifier.border(2.dp, activeTheme.primaryAccent, RoundedCornerShape(30.dp))
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        dockItems.forEachIndexed { idx, item ->
                            val appKey = "${item.packageName}#${item.userSerial}"
                            val app = appByKey[appKey]
                            if (app != null) {
                                var dockItemBounds by remember(item.itemKey) { mutableStateOf(Rect.Zero) }
                                val isBeingDragged = dragSession?.item?.itemKey == item.itemKey
                                Box(
                                    modifier = Modifier
                                        .alpha(if (isBeingDragged) 0.25f else 1f)
                                        .onGloballyPositioned { coords ->
                                            val rect = coords.boundsInRoot()
                                            dockItemBounds = rect
                                            dockSlotBoundsMap[idx] = rect
                                        }
                                        .then(
                                            if (editMode) {
                                                Modifier.pointerInput(editMode, item.itemKey) {
                                                    detectDragGestures(
                                                        onDragStart = { offset ->
                                                            dragSession = ActiveDragSession(
                                                                item = item,
                                                                app = app,
                                                                pointerRoot = dockItemBounds.topLeft + offset
                                                            )
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragSession = dragSession?.let {
                                                                it.copy(pointerRoot = it.pointerRoot + dragAmount)
                                                            }
                                                        },
                                                        onDragEnd = { dragSession?.let(commitDragDrop) },
                                                        onDragCancel = { dragSession = null }
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    LauncherAppIconTile(
                                        app = app,
                                        customLabel = customizations[appKey]?.customLabel,
                                        customIconUri = customizations[appKey]?.customIconUri,
                                        iconSize = 50.dp,
                                        showLabel = false,
                                        editMode = editMode,
                                        reduceMotion = prefs.reduceMotion || prefs.safeModeEnabled,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        onClick = {
                                            if (editMode) selectedDockItemForAction = item else onLaunchApp(app)
                                        },
                                        onLongClick = {
                                            if (!editMode) quickActionTarget = app to item
                                        }
                                    )
                                }
                            }
                        }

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

        // Floating Drag Ghost Overlay while dragging an icon
        dragSession?.let { session ->
            val custom = customizations[session.app.appKey]
            val localPos = session.pointerRoot - rootTopLeft
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .offset {
                        IntOffset(
                            (localPos.x - 90f).roundToInt(),
                            (localPos.y - 110f).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.14f
                        scaleY = 1.14f
                        alpha = 0.9f
                    }
            ) {
                LauncherAppIconTile(
                    app = session.app,
                    customLabel = custom?.customLabel,
                    customIconUri = custom?.customIconUri,
                    iconSize = prefs.iconSizeDp.dp,
                    showLabel = prefs.showAppLabels,
                    editMode = false,
                    reduceMotion = true,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onClick = {},
                    onLongClick = {}
                )
            }
        }

        // Folder Modal
        openFolder?.let { folder ->
            val latestFolder = folders.firstOrNull { it.folderId == folder.folderId } ?: folder
            val members = desktopItems.filter { it.folderId == latestFolder.folderId }
            FolderModalDialog(
                folder = latestFolder,
                members = members,
                appByKey = appByKey,
                customizations = customizations,
                prefs = prefs,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onLaunchApp = {
                    openFolder = null
                    onLaunchApp(it)
                },
                onRename = { newTitle ->
                    onRenameFolder(latestFolder, newTitle)
                    openFolder = latestFolder.copy(title = newTitle)
                },
                onRemoveMember = { member ->
                    onRemoveFromFolder(member)
                    if (members.size <= 2) {
                        openFolder = null
                    }
                },
                onDissolveFolder = {
                    onDissolveFolder(latestFolder)
                    openFolder = null
                },
                onDismiss = { openFolder = null }
            )
        }

        // Normal-mode Long-Press Quick Actions Dialog (App Shortcuts + Actions)
        quickActionTarget?.let { (app, desktopItem) ->
            AppQuickActionsDialog(
                app = app,
                desktopItem = desktopItem,
                custom = customizations[app.appKey],
                isDefaultLauncher = isDefaultLauncher,
                accentColor = activeTheme.primaryAccent,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onLoadShortcuts = onLoadShortcuts,
                onLaunchShortcut = onLaunchShortcut,
                onCustomize = { customizingApp = app },
                onPinToDock = { onPinToDock(app, null) },
                onMoveToDesktop = { desktopItem?.let(onUnpinFromDock) },
                onEnterEditMode = { editMode = true },
                onOpenAppInfo = { onOpenAppInfo(app.packageName) },
                onUninstall = { onUninstallApp(app.packageName) },
                onDismiss = { quickActionTarget = null }
            )
        }

        // Edit-Mode Desktop Item Action Sheet
        selectedItemForAction?.let { item ->
            val appKey = "${item.packageName}#${item.userSerial}"
            val app = appByKey[appKey]
            val displayName = customizations[appKey]?.customLabel
                ?: app?.originalLabel
                ?: item.packageName
            OrganizeDesktopItemDialog(
                item = item,
                displayName = displayName,
                gridRows = prefs.gridRows,
                gridColumns = prefs.gridColumns,
                homePagesCount = homePagesCount,
                pageItems = desktopItems.filter { !it.isDock && it.folderId == null && it.pageIndex == item.pageIndex },
                pageFolders = folders.filter { it.pageIndex == item.pageIndex },
                appByKey = appByKey,
                customizations = customizations,
                onMoveSlot = { page, row, col -> onMoveItemPage(item, page, row, col) },
                onAddToFolder = { targetFolder -> onAddItemToFolder(item, targetFolder) },
                onMergeWithItem = { neighbor -> onMergeIntoFolder(item, neighbor) },
                onPinToDock = { app?.let { onPinToDock(it, null) } },
                onCustomize = { app?.let { customizingApp = it } },
                onRemoveDesktopItem = { onRemoveDesktopItem(item.itemKey) },
                onDismiss = { selectedItemForAction = null }
            )
        }

        // Edit-Mode Dock Item Action Sheet (replaces destructive immediate deletion)
        selectedDockItemForAction?.let { dockItem ->
            val appKey = "${dockItem.packageName}#${dockItem.userSerial}"
            val app = appByKey[appKey]
            val displayName = customizations[appKey]?.customLabel
                ?: app?.originalLabel
                ?: dockItem.packageName
            OrganizeDockItemDialog(
                item = dockItem,
                displayName = displayName,
                dockSize = dockItems.size,
                onMoveDock = { newCol -> onMoveDockItem(dockItem, newCol) },
                onMoveToDesktop = { onUnpinFromDock(dockItem) },
                onCustomize = { app?.let { customizingApp = it } },
                onRemoveFromDock = { onRemoveDesktopItem(dockItem.itemKey) },
                onDismiss = { selectedDockItemForAction = null }
            )
        }

        // App Label / Icon / Category Customization Dialog
        customizingApp?.let { targetApp ->
            CustomizeAppDialog(
                app = targetApp,
                existing = customizations[targetApp.appKey],
                accentColor = activeTheme.primaryAccent,
                onSave = { label, uri, category ->
                    onSaveAppCustomization(targetApp, label, uri, category)
                },
                onReset = { onResetAppCustomization(targetApp.appKey) },
                onDismiss = { customizingApp = null }
            )
        }

        // Spotlight Search Overlay
        AnimatedVisibility(visible = spotlightOpen) {
            SpotlightSearchOverlay(
                prefs = prefs,
                apps = visibleApps,
                customizations = customizations,
                contacts = spotlightContacts,
                hasContactsPermission = hasContactsPermission,
                accentColor = activeTheme.primaryAccent,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onQueryChanged = onSpotlightQueryChanged,
                onLaunchApp = {
                    onSpotlightQueryChanged("")
                    spotlightOpen = false
                    onLaunchApp(it)
                },
                onEnableContactsInSpotlight = onRequestContactsAccess,
                onShowMessage = onShowMessage,
                onDismiss = {
                    onSpotlightQueryChanged("")
                    spotlightOpen = false
                }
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
    nodes: List<DesktopGridCellNode>,
    customizations: Map<String, AppCustomizationEntity>,
    widgetSlots: List<WidgetSlotEntity>,
    availableWidgets: List<AppWidgetProviderInfo>,
    widgetManager: LauncherAppWidgetManager,
    islandState: IslandUiState,
    editMode: Boolean,
    activeDragItemKey: String?,
    hoveredDropTarget: HoveredDropTarget?,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onRegisterCellBounds: (GridCell, Rect) -> Unit,
    onStartDrag: (DesktopItemEntity, InstalledApp, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    onCancelDrag: () -> Unit,
    onEnterEditMode: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, DesktopItemEntity) -> Unit,
    onOpenFolder: (FolderEntity) -> Unit,
    onSelectItemForEdit: (DesktopItemEntity) -> Unit,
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
        val effectiveRows = if (maxHeight < 460.dp) minOf(prefs.gridRows, 4) else prefs.gridRows
        val cols = if (maxWidth > 620.dp) maxOf(prefs.gridColumns, 5) else prefs.gridColumns
        val nodeByCoord = remember(nodes) { nodes.associateBy { it.row to it.column } }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (widgetSlots.isEmpty() && pageIndex == 1 && editMode) {
                Surface(
                    onClick = onAddNativeWidget,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(72.dp)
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

            var r = 0
            while (r < effectiveRows) {
                val widgetStartingHere = widgetSlots.firstOrNull { it.row == r }
                if (widgetStartingHere != null) {
                    val spanRows = widgetStartingHere.spanY.coerceIn(1, effectiveRows - r)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(spanRows.toFloat())
                    ) {
                        if (widgetStartingHere.nativeWidgetType != null) {
                            Mark31WidgetStackCard(
                                material = prefs.activeGlassMaterial,
                                islandStyle = prefs.islandStyle,
                                accentColor = accentColor,
                                safeMode = prefs.safeModeEnabled,
                                islandState = islandState
                            )
                        } else if (widgetStartingHere.appWidgetId != -1) {
                            val info = availableWidgets.firstOrNull {
                                it.provider.packageName == widgetStartingHere.providerPackage &&
                                    it.provider.className == widgetStartingHere.providerClass
                            }
                            if (info != null) {
                                GlassSurface(
                                    material = prefs.activeGlassMaterial,
                                    safeMode = prefs.safeModeEnabled,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    ExternalWidgetHostSlot(
                                        widgetManager = widgetManager,
                                        appWidgetId = widgetStartingHere.appWidgetId,
                                        providerInfo = info
                                    )
                                }
                            }
                        }
                    }
                    r += spanRows
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (c in 0 until cols) {
                            val cell = GridCell(pageIndex, r, c)
                            val node = nodeByCoord[r to c]
                            val isHover = hoveredDropTarget?.cell == cell
                            var cellRect by remember(cell) { mutableStateOf(Rect.Zero) }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        cellRect = rect
                                        onRegisterCellBounds(cell, rect)
                                    }
                                    .then(
                                        when {
                                            isHover -> Modifier
                                                .background(accentColor.copy(alpha = 0.22f))
                                                .border(1.5.dp, accentColor, RoundedCornerShape(16.dp))
                                            editMode -> Modifier
                                                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                            else -> Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (node) {
                                    is DesktopGridCellNode.FolderCell -> {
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
                                                        text = node.visibleMemberCount.toString(),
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
                                    is DesktopGridCellNode.AppCell -> {
                                        val custom = customizations[node.app.appKey]
                                        val isBeingDragged = activeDragItemKey == node.item.itemKey
                                        Box(
                                            modifier = Modifier
                                                .alpha(if (isBeingDragged) 0.22f else 1f)
                                                .then(
                                                    if (editMode) {
                                                        Modifier.pointerInput(editMode, node.item.itemKey) {
                                                            detectDragGestures(
                                                                onDragStart = { offset ->
                                                                    onStartDrag(node.item, node.app, cellRect.topLeft + offset)
                                                                },
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    onUpdateDrag(dragAmount)
                                                                },
                                                                onDragEnd = onEndDrag,
                                                                onDragCancel = onCancelDrag
                                                            )
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            LauncherAppIconTile(
                                                app = node.app,
                                                customLabel = custom?.customLabel,
                                                customIconUri = custom?.customIconUri,
                                                iconSize = prefs.iconSizeDp.dp,
                                                showLabel = prefs.showAppLabels,
                                                editMode = editMode,
                                                reduceMotion = prefs.reduceMotion || prefs.safeModeEnabled,
                                                getCachedIcon = getCachedIcon,
                                                loadIcon = loadIcon,
                                                onClick = {
                                                    if (editMode) onSelectItemForEdit(node.item) else onLaunchApp(node.app)
                                                },
                                                onLongClick = {
                                                    if (!editMode) onLongPressApp(node.app, node.item)
                                                }
                                            )
                                        }
                                    }
                                    null -> Unit
                                }

                                if (isHover && hoveredDropTarget != null) {
                                    Surface(
                                        color = accentColor,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = when (hoveredDropTarget.action) {
                                                DropActionKind.MOVE -> "Move"
                                                DropActionKind.SWAP -> "Swap"
                                                DropActionKind.MERGE_FOLDER -> "Folder"
                                                DropActionKind.ADD_TO_FOLDER -> "Add"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBlack,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    r += 1
                }
            }
        }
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
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val cachedInitial = remember(app.appKey) { getCachedIcon(app.appKey) }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = app.appKey) {
        if (value == null) {
            value = loadIcon(app)
        }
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
            modifier = Modifier
                .size(iconSize)
                .alpha(if (app.isSuspended) 0.52f else 1f)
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
