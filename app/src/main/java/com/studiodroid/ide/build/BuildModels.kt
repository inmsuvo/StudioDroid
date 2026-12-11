package com.studiodroid.ide.build

import androidx.compose.runtime.Immutable

enum class WorkflowRunStatus {
    QUEUED,
    IN_PROGRESS,
    SUCCESS,
    FAILED,
    CANCELLED,
}

@Immutable
data class WorkflowRunSummary(
    val id: Long,
    val runNumber: Int,
    val branch: String,
    val commitSha: String,
    val status: WorkflowRunStatus,
    val updatedAtIso: String,
)
