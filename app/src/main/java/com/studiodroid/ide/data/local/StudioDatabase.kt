package com.studiodroid.ide.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.studiodroid.ide.data.local.dao.DiagnosticDao
import com.studiodroid.ide.data.local.dao.ProjectDao
import com.studiodroid.ide.data.local.dao.RecentFileDao
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.local.entity.RecentFileEntity

@Database(
    entities = [
        ProjectEntity::class,
        RecentFileEntity::class,
        DiagnosticEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun diagnosticDao(): DiagnosticDao

    companion object {
        private const val DB_NAME = "studiodroid.db"

        fun create(context: Context): StudioDatabase = Room.databaseBuilder(
            context.applicationContext,
            StudioDatabase::class.java,
            DB_NAME,
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
