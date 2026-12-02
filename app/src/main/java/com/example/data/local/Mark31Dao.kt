package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DesktopDao {
    @Query("SELECT * FROM desktop_items ORDER BY isDock DESC, pageIndex ASC, row ASC, column ASC")
    fun observeDesktopItems(): Flow<List<DesktopItemEntity>>

    @Query("SELECT * FROM desktop_items")
    suspend fun getDesktopItemsOnce(): List<DesktopItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<DesktopItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: DesktopItemEntity)

    @Query("DELETE FROM desktop_items WHERE itemKey = :itemKey")
    suspend fun deleteItem(itemKey: String)

    @Query("SELECT * FROM desktop_folders ORDER BY pageIndex ASC, row ASC, column ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM desktop_folders")
    suspend fun getFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Query("DELETE FROM desktop_folders WHERE folderId = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Query("DELETE FROM desktop_items WHERE itemKey IN (:itemKeys)")
    suspend fun deleteItems(itemKeys: List<String>)

    @Transaction
    suspend fun moveItemsAtomically(updatedItems: List<DesktopItemEntity>) {
        upsertItems(updatedItems)
    }

    @Transaction
    suspend fun dissolveFolderAtomically(folderId: String, restoredItems: List<DesktopItemEntity>) {
        if (restoredItems.isNotEmpty()) {
            upsertItems(restoredItems)
        }
        deleteFolder(folderId)
    }
}

@Dao
interface CustomizationDao {
    @Query("SELECT * FROM app_customizations")
    fun observeCustomizations(): Flow<List<AppCustomizationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomization(customization: AppCustomizationEntity)

    @Query("DELETE FROM app_customizations WHERE appKey = :appKey")
    suspend fun deleteCustomization(appKey: String)
}

@Dao
interface WidgetDao {
    @Query("SELECT * FROM widget_slots ORDER BY pageIndex ASC, row ASC, stackOrder ASC")
    fun observeWidgetSlots(): Flow<List<WidgetSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidgetSlot(slot: WidgetSlotEntity)

    @Query("DELETE FROM widget_slots WHERE slotId = :slotId")
    suspend fun deleteWidgetSlot(slotId: String)
}

@Dao
interface SafetyDao {
    @Query("SELECT * FROM layout_snapshots WHERE isLastKnownGood = 1 ORDER BY timestampMs DESC LIMIT 1")
    fun observeLastKnownGood(): Flow<LayoutSnapshotEntity?>

    @Query("SELECT * FROM layout_snapshots WHERE isLastKnownGood = 1 ORDER BY timestampMs DESC LIMIT 1")
    suspend fun getLastKnownGoodOnce(): LayoutSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: LayoutSnapshotEntity)

    @Query("SELECT * FROM diagnostic_logs ORDER BY timestampMs DESC LIMIT 60")
    fun observeDiagnostics(): Flow<List<DiagnosticLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DiagnosticLogEntity)

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearLogs()
}
