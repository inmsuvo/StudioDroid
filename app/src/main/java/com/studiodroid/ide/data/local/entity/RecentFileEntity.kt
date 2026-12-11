package com.studiodroid.ide.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recent_files",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["projectId", "relativePath"], unique = true),
    ],
)
data class RecentFileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val projectId: Long,
    val relativePath: String,
    val cursorLine: Int = 0,
    val cursorColumn: Int = 0,
    val isPinned: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
)
