package com.studiodroid.ide.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiodroid.ide.build.LogSeverity
import com.studiodroid.ide.build.WorkflowRunStatus
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle

@Composable
fun BuildScreen(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    onTriggerBuild: () -> Unit,
    onRefreshRuns: (ProjectEntity) -> Unit,
    onInspectLogs: (ProjectEntity, Long) -> Unit,
    onCancelRun: (ProjectEntity, Long) -> Unit,
    onRerun: (ProjectEntity, Long) -> Unit,
    onInstallApk: (ProjectEntity, Long) -> Unit,
    onGoToProjects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeProject?.id) {
        if (activeProject != null) onRefreshRuns(activeProject)
    }

    if (activeProject == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            StudioListItemRow(
                title = "No project selected",
                subtitle = "Open a project to trigger GitHub Actions builds, view logs, and install APKs.",
                leadingIcon = Icons.Rounded.FolderOpen,
                onClick = onGoToProjects,
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        if (uiState.isBusy) {
            item(key = "build_busy") {
                StudioTonalBox(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.busyMessage ?: "Running GitHub Actions task...", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item(key = "build_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioPillButton(
                    text = "Build APK",
                    icon = Icons.Rounded.PlayArrow,
                    enabled = !uiState.isBusy,
                    onClick = onTriggerBuild,
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
                StudioPillButton(
                    text = "Refresh",
                    icon = Icons.Rounded.Refresh,
                    enabled = !uiState.isBusy,
                    onClick = { onRefreshRuns(activeProject) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
            }
        }

        item(key = "runs_header") {
            StudioSectionHeader(title = "Workflow Runs (${uiState.workflowRuns.size})")
        }

        if (uiState.workflowRuns.isEmpty()) {
            item(key = "runs_empty") {
                StudioListItemRow(
                    title = "No workflow runs yet",
                    subtitle = "Tap Build APK to dispatch .github/workflows/build.yml on ${activeProject.currentBranch}.",
                    leadingIcon = Icons.Rounded.Terminal,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        } else {
            items(uiState.workflowRuns, key = { "run_${it.id}" }) { run ->
                val (icon, tint) = when (run.status) {
                    WorkflowRunStatus.SUCCESS -> Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.tertiary
                    WorkflowRunStatus.FAILED -> Icons.Rounded.Error to MaterialTheme.colorScheme.error
                    WorkflowRunStatus.CANCELLED -> Icons.Rounded.Cancel to MaterialTheme.colorScheme.onSurfaceVariant
                    WorkflowRunStatus.QUEUED, WorkflowRunStatus.IN_PROGRESS -> Icons.Rounded.HourglassTop to MaterialTheme.colorScheme.primary
                }

                StudioListItemRow(
                    title = "Run #${run.runNumber} • ${run.status.name}",
                    subtitle = "${run.branch} @ ${run.commitSha}",
                    leadingIcon = icon,
                    iconTint = tint,
                    onClick = { onInspectLogs(activeProject, run.id) },
                    trailingContent = {
                        when (run.status) {
                            WorkflowRunStatus.SUCCESS -> {
                                StudioIconButton(
                                    icon = Icons.Rounded.Download,
                                    contentDescription = "Download and install APK",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = { onInstallApk(activeProject, run.id) },
                                )
                            }
                            WorkflowRunStatus.QUEUED, WorkflowRunStatus.IN_PROGRESS -> {
                                StudioIconButton(
                                    icon = Icons.Rounded.Cancel,
                                    contentDescription = "Cancel run",
                                    onClick = { onCancelRun(activeProject, run.id) },
                                )
                            }
                            WorkflowRunStatus.FAILED, WorkflowRunStatus.CANCELLED -> {
                                StudioIconButton(
                                    icon = Icons.Rounded.Replay,
                                    contentDescription = "Re-run workflow",
                                    onClick = { onRerun(activeProject, run.id) },
                                )
                            }
                        }
                    },
                )
            }
        }

        if (uiState.selectedRunJobs.isNotEmpty()) {
            item(key = "jobs_header") {
                StudioSectionHeader(title = "Job Steps")
            }
            uiState.selectedRunJobs.forEach { job ->
                items(job.steps, key = { "step_${job.id}_${it.number}" }) { step ->
                    StudioListItemRow(
                        title = "${step.number}. ${step.name}",
                        subtitle = "${step.status} • ${step.conclusion ?: "running"}",
                        leadingIcon = Icons.Rounded.Terminal,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            }
        }

        if (uiState.logLines.isNotEmpty()) {
            item(key = "logs_header") {
                StudioSectionHeader(title = "Build Logs (${uiState.logLines.size} lines)")
            }
            item(key = "logs_container") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    uiState.logLines.takeLast(120).forEach { line ->
                        val color = when (line.severity) {
                            LogSeverity.ERROR -> MaterialTheme.colorScheme.error
                            LogSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
                            LogSeverity.INFO -> MaterialTheme.colorScheme.primary
                            LogSeverity.NORMAL -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = line.text,
                            style = LocalCodeTextStyle.current.copy(fontSize = 11.sp, lineHeight = 16.sp),
                            color = color,
                        )
                    }
                }
            }
        }

        item(key = "build_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
