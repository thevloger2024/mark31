package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "desktop_items")
data class DesktopItemEntity(
    @PrimaryKey val itemKey: String,
    val packageName: String,
    val componentName: String,
    val userSerial: Long,
    val pageIndex: Int,
    val row: Int,
    val column: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val isDock: Boolean = false,
    val folderId: String? = null,
    val itemType: String = "APP" // APP or HUB_SHORTCUT
)

@Entity(tableName = "desktop_folders")
data class FolderEntity(
    @PrimaryKey val folderId: String,
    val title: String,
    val pageIndex: Int,
    val row: Int,
    val column: Int
)

@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val appKey: String, // packageName#userSerial
    val customLabel: String? = null,
    val iconPackShape: String? = null,
    val customIconUri: String? = null,
    val customCategory: String? = null
)

@Entity(tableName = "widget_slots")
data class WidgetSlotEntity(
    @PrimaryKey val slotId: String,
    val appWidgetId: Int = -1,
    val providerPackage: String? = null,
    val providerClass: String? = null,
    val nativeWidgetType: String? = null, // CLOCK, TIMER, BATTERY, CALENDAR, MEDIA, STACK
    val pageIndex: Int,
    val row: Int,
    val column: Int,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val stackGroupId: String? = null,
    val stackOrder: Int = 0
)

@Entity(tableName = "layout_snapshots")
data class LayoutSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val snapshotId: Long = 0L,
    val label: String,
    val timestampMs: Long,
    val themeId: String,
    val glassMaterial: String,
    val islandStyle: String,
    val controlCenterStyle: String,
    val gridColumns: Int,
    val gridRows: Int,
    val isLastKnownGood: Boolean = true
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val level: String,
    val category: String,
    val message: String
)
