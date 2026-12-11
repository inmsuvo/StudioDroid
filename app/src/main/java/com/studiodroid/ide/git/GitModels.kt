package com.studiodroid.ide.git

import androidx.compose.runtime.Immutable

enum class FileChangeStatus {
    MODIFIED,
    ADDED,
    DELETED,
}

@Immutable
data class LocalFileChange(
    val relativePath: String,
    val status: FileChangeStatus,
)

@Immutable
data class BranchSummary(
    val name: String,
    val commitSha: String,
    val isCurrent: Boolean,
)

@Immutable
data class CommitSummary(
    val sha: String,
    val message: String,
    val author: String,
    val timestampIso: String,
)
