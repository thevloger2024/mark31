package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DesktopItemEntity::class,
        FolderEntity::class,
        AppCustomizationEntity::class,
        WidgetSlotEntity::class,
        LayoutSnapshotEntity::class,
        DiagnosticLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class Mark31Database : RoomDatabase() {
    abstract fun desktopDao(): DesktopDao
    abstract fun customizationDao(): CustomizationDao
    abstract fun widgetDao(): WidgetDao
    abstract fun safetyDao(): SafetyDao

    companion object {
        @Volatile
        private var INSTANCE: Mark31Database? = null

        fun getInstance(context: Context): Mark31Database {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    Mark31Database::class.java,
                    "mark31_launcher.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
