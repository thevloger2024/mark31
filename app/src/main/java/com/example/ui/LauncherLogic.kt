package com.example.ui

import com.example.data.apps.InstalledApp
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.DesktopItemEntity
import com.example.data.local.FolderEntity
import com.example.data.local.WidgetSlotEntity

/**
 * Pure, deterministic helpers for Desktop slot layout, collision avoidance,
 * and Spotlight ranking so behavior can be verified directly in JVM unit tests.
 */
data class GridCell(
    val pageIndex: Int,
    val row: Int,
    val column: Int
)

sealed interface DesktopGridCellNode {
    val stableKey: String
    val row: Int
    val column: Int

    data class FolderCell(
        val folder: FolderEntity,
        val visibleMemberCount: Int,
        override val row: Int,
        override val column: Int
    ) : DesktopGridCellNode {
        override val stableKey: String = "folder_${folder.folderId}"
    }

    data class AppCell(
        val item: DesktopItemEntity,
        val app: InstalledApp,
        override val row: Int,
        override val column: Int
    ) : DesktopGridCellNode {
        override val stableKey: String = item.itemKey
    }
}

object LauncherLogic {

    /**
     * Returns true when a grid coordinate falls inside any widget footprint on that page.
     */
    fun isOccupiedByWidget(
        widgetsOnPage: List<WidgetSlotEntity>,
        row: Int,
        column: Int
    ): Boolean {
        return widgetsOnPage.any { w ->
            row in w.row until (w.row + w.spanY.coerceAtLeast(1)) &&
                column in w.column until (w.column + w.spanX.coerceAtLeast(1))
        }
    }

    /**
     * Builds slot-accurate nodes for a Desktop page while safely relocating any
     * out-of-bounds or colliding items into the first free cell on the same page.
     */
    fun layoutPageNodes(
        pageIndex: Int,
        cols: Int,
        rows: Int,
        pageItems: List<DesktopItemEntity>,
        pageFolders: List<FolderEntity>,
        widgetsOnPage: List<WidgetSlotEntity>,
        appByKey: Map<String, InstalledApp>,
        allFolderItems: List<DesktopItemEntity>
    ): List<DesktopGridCellNode> {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        val placed = mutableListOf<DesktopGridCellNode>()

        fun reserveOrFindOpen(preferredRow: Int, preferredCol: Int): Pair<Int, Int>? {
            val r = preferredRow.coerceIn(0, (rows - 1).coerceAtLeast(0))
            val c = preferredCol.coerceIn(0, (cols - 1).coerceAtLeast(0))
            if (!isOccupiedByWidget(widgetsOnPage, r, c) && occupied.add(r to c)) {
                return r to c
            }
            for (rowIdx in 0 until rows) {
                for (colIdx in 0 until cols) {
                    if (!isOccupiedByWidget(widgetsOnPage, rowIdx, colIdx) && occupied.add(rowIdx to colIdx)) {
                        return rowIdx to colIdx
                    }
                }
            }
            return null
        }

        // Place folders first so their assigned cells take precedence
        pageFolders.sortedWith(compareBy({ it.row }, { it.column })).forEach { folder ->
            val visibleCount = allFolderItems.count { member ->
                member.folderId == folder.folderId &&
                    appByKey.containsKey("${member.packageName}#${member.userSerial}")
            }
            if (visibleCount > 0) {
                val cell = reserveOrFindOpen(folder.row, folder.column) ?: return@forEach
                placed += DesktopGridCellNode.FolderCell(
                    folder = folder,
                    visibleMemberCount = visibleCount,
                    row = cell.first,
                    column = cell.second
                )
            }
        }

        // Place unfoldered desktop app icons
        pageItems.sortedWith(compareBy({ it.row }, { it.column })).forEach { item ->
            val app = appByKey["${item.packageName}#${item.userSerial}"] ?: return@forEach
            val cell = reserveOrFindOpen(item.row, item.column) ?: return@forEach
            placed += DesktopGridCellNode.AppCell(
                item = item,
                app = app,
                row = cell.first,
                column = cell.second
            )
        }

        return placed
    }

    /**
     * Finds the first free (pageIndex, row, column) slot across Home pages,
     * skipping widget footprints, existing folders, and desktop items.
     */
    fun findFirstOpenCell(
        startPage: Int,
        maxPages: Int,
        cols: Int,
        rows: Int,
        allItems: List<DesktopItemEntity>,
        allFolders: List<FolderEntity>,
        allWidgets: List<WidgetSlotEntity>
    ): GridCell {
        for (offset in 0 until maxPages.coerceAtLeast(1)) {
            val page = (startPage + offset) % maxPages.coerceAtLeast(1)
            val pageWidgets = allWidgets.filter { it.pageIndex == page }
            val occupied = buildSet {
                allItems.filter { !it.isDock && it.folderId == null && it.pageIndex == page }
                    .forEach { add(it.row to it.column) }
                allFolders.filter { it.pageIndex == page }
                    .forEach { add(it.row to it.column) }
            }
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (!isOccupiedByWidget(pageWidgets, r, c) && (r to c) !in occupied) {
                        return GridCell(page, r, c)
                    }
                }
            }
        }
        // Append to a new page up to page 4 if existing pages are completely full
        val fallbackPage = maxPages.coerceAtMost(4)
        return GridCell(fallbackPage, 0, 0)
    }

    /**
     * Ranks Spotlight app matches: prefix label matches first, then substring label matches,
     * then package-name matches, breaking ties by recent usage and alphabetical order.
     */
    fun rankSpotlightApps(
        query: String,
        apps: List<InstalledApp>,
        customizations: Map<String, AppCustomizationEntity>,
        limit: Int = 12
    ): List<InstalledApp> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return apps.sortedWith(
                compareByDescending<InstalledApp> { it.lastUsedMs > 0L }
                    .thenByDescending { it.lastUsedMs }
                    .thenBy { (customizations[it.appKey]?.customLabel ?: it.originalLabel).lowercase() }
            ).take(limit)
        }

        val scored = apps.mapNotNull { app ->
            val label = customizations[app.appKey]?.customLabel ?: app.originalLabel
            val lowerLabel = label.lowercase()
            val lowerQuery = trimmed.lowercase()
            val tier = when {
                lowerLabel == lowerQuery -> 0
                lowerLabel.startsWith(lowerQuery) -> 1
                lowerLabel.contains(lowerQuery) -> 2
                app.packageName.lowercase().contains(lowerQuery) -> 3
                else -> return@mapNotNull null
            }
            tier to app
        }

        return scored.sortedWith(
            compareBy<Pair<Int, InstalledApp>> { it.first }
                .thenByDescending { it.second.lastUsedMs }
                .thenBy {
                    (customizations[it.second.appKey]?.customLabel ?: it.second.originalLabel).lowercase()
                }
        ).map { it.second }.take(limit)
    }
}
