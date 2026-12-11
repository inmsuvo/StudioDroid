package com.studiodroid.ide.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "diagnostics",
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
        Index(value = ["projectId", "relativePath"]),
    ],
)
data class DiagnosticEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val projectId: Long,
    val relativePath: String,
    val line: Int,
    val column: Int,
    val severity: String, // "ERROR", "WARNING", "INFO"
    val source: String,   // "SYNTAX", "BUILD_LOG"
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
)
