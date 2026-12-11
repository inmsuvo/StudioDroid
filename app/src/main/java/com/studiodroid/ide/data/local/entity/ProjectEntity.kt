package com.studiodroid.ide.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "projects",
    indices = [Index(value = ["owner", "repoName"], unique = true)],
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val owner: String,
    val repoName: String,
    val defaultBranch: String = "main",
    val currentBranch: String = "main",
    val baseCommitSha: String = "",
    val localPath: String,
    val templateType: String = "compose",
    val lastOpenedAt: Long = System.currentTimeMillis(),
)
