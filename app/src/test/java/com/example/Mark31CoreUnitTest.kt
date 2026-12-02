package com.example

import com.example.data.apps.AppCategory
import com.example.data.apps.InstalledApp
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.DesktopItemEntity
import com.example.data.local.FolderEntity
import com.example.data.local.WidgetSlotEntity
import com.example.data.prefs.GlassMaterial
import com.example.privacy.VaultCrypto
import com.example.ui.DesktopGridCellNode
import com.example.ui.GridCell
import com.example.ui.LauncherLogic
import com.example.ui.theme.LiquidGlassRegistry
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark31CoreUnitTest {

    @Test
    fun vaultCrypto_hashesAndVerifiesWithSaltedPbkdf2() {
        val salt = VaultCrypto.generateSaltBase64()
        val hash = VaultCrypto.hashSecret("mark31-secret", salt)
        assertTrue(VaultCrypto.verifySecret("mark31-secret", salt, hash))
        assertFalse(VaultCrypto.verifySecret("wrong-secret", salt, hash))
        assertEquals(0L, VaultCrypto.computeLockoutMs(2, nowMs = 1_000L))
        assertEquals(16_000L, VaultCrypto.computeLockoutMs(3, nowMs = 1_000L))
        assertEquals(31_000L, VaultCrypto.computeLockoutMs(4, nowMs = 1_000L))
    }

    @Test
    fun glassMaterialsAndThemeCatalog_exposeAllEightMaterials() {
        assertEquals(8, GlassMaterial.entries.size)
        GlassMaterial.entries.forEach { material ->
            val tokens = LiquidGlassRegistry.tokensFor(material)
            assertTrue(tokens.borderWidth.value > 0f)
        }
        assertTrue(ThemeCatalog.presets.size >= 5)
        assertTrue(WallpaperCatalog.entries.none { it.category.equals("DMR", ignoreCase = true) })
    }

    @Test
    fun launcherLogic_layoutPageNodes_avoidsWidgetsAndRelocatesCollisions() {
        val apps = listOf(
            InstalledApp("com.a#0", "com.a", "com.a/.Main", 0L, "Alpha", AppCategory.UTILITIES),
            InstalledApp("com.b#0", "com.b", "com.b/.Main", 0L, "Beta", AppCategory.MEDIA),
            InstalledApp("com.c#0", "com.c", "com.c/.Main", 0L, "Gamma", AppCategory.GAMES)
        ).associateBy { it.appKey }

        val widget = WidgetSlotEntity(
            slotId = "native_stack_home",
            nativeWidgetType = "STACK",
            pageIndex = 0,
            row = 0,
            column = 0,
            spanX = 4,
            spanY = 2
        )

        val folderWithVisibleMember = FolderEntity("f_vis", "Tools", 0, 2, 0)
        val hiddenOnlyFolder = FolderEntity("f_hid", "HiddenOnly", 0, 2, 1)

        val items = listOf(
            // Collides with widget at (0,0) -> should relocate to open cell (2,1)
            DesktopItemEntity("grid_com.a#0", "com.a", "com.a/.Main", 0L, 0, 0, 0),
            // Collides with folder f_vis at (2,0) -> should relocate to open cell (2,2)
            DesktopItemEntity("grid_com.b#0", "com.b", "com.b/.Main", 0L, 0, 2, 0),
            // Belongs to visible folder
            DesktopItemEntity("grid_com.c#0", "com.c", "com.c/.Main", 0L, 0, 2, 0, folderId = "f_vis"),
            // Hidden/removed app in f_hid -> f_hid should be omitted
            DesktopItemEntity("grid_com.missing#0", "com.missing", "com.missing/.Main", 0L, 0, 2, 1, folderId = "f_hid")
        )

        val nodes = LauncherLogic.layoutPageNodes(
            pageIndex = 0,
            cols = 4,
            rows = 5,
            pageItems = items.filter { it.folderId == null },
            pageFolders = listOf(folderWithVisibleMember, hiddenOnlyFolder),
            widgetsOnPage = listOf(widget),
            appByKey = apps,
            allFolderItems = items
        )

        assertEquals(3, nodes.size)
        val folderNode = nodes.filterIsInstance<DesktopGridCellNode.FolderCell>().single()
        assertEquals("f_vis", folderNode.folder.folderId)
        assertEquals(1, folderNode.visibleMemberCount)
        assertEquals(2 to 0, folderNode.row to folderNode.column)

        val appCoords = nodes.filterIsInstance<DesktopGridCellNode.AppCell>().map { it.row to it.column }
        assertTrue(appCoords.all { (r, c) -> !LauncherLogic.isOccupiedByWidget(listOf(widget), r, c) })
        assertEquals(appCoords.toSet().size, appCoords.size)
        assertFalse((2 to 0) in appCoords)
    }

    @Test
    fun launcherLogic_findFirstOpenCell_skipsWidgetFoldersAndItems() {
        val widget = WidgetSlotEntity(
            slotId = "native_stack_home",
            nativeWidgetType = "STACK",
            pageIndex = 0,
            row = 0,
            column = 0,
            spanX = 4,
            spanY = 2
        )
        val folder = FolderEntity("f1", "Folder", 0, 2, 0)
        val item = DesktopItemEntity("grid_com.a#0", "com.a", "com.a/.Main", 0L, 0, 2, 1)

        val cell = LauncherLogic.findFirstOpenCell(
            startPage = 0,
            maxPages = 2,
            cols = 4,
            rows = 5,
            allItems = listOf(item),
            allFolders = listOf(folder),
            allWidgets = listOf(widget)
        )
        assertEquals(GridCell(0, 2, 2), cell)
    }

    @Test
    fun launcherLogic_rankSpotlightApps_prioritizesExactPrefixSubstringAndPackage() {
        val apps = listOf(
            InstalledApp("com.other.notes#0", "com.other.notes", "c1", 0L, "QuickPad", AppCategory.PRODUCTIVITY, lastUsedMs = 999L),
            InstalledApp("com.app.cam#0", "com.app.cam", "c2", 0L, "My Camera", AppCategory.MEDIA, lastUsedMs = 800L),
            InstalledApp("com.app.note#0", "com.app.note", "c3", 0L, "Note", AppCategory.PRODUCTIVITY, lastUsedMs = 10L),
            InstalledApp("com.app.notebook#0", "com.app.notebook", "c4", 0L, "My Notebook", AppCategory.PRODUCTIVITY, lastUsedMs = 950L)
        )
        val customizations = mapOf(
            "com.app.cam#0" to AppCustomizationEntity("com.app.cam#0", customLabel = "NoteCam")
        )

        val ranked = LauncherLogic.rankSpotlightApps("note", apps, customizations)
        assertEquals(
            listOf("com.app.note#0", "com.app.cam#0", "com.app.notebook#0", "com.other.notes#0"),
            ranked.map { it.appKey }
        )
    }
}

