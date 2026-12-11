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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.git.FileChangeStatus
import com.studiodroid.ide.git.LocalFileChange
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle

@Composable
fun GitScreen(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    onRefresh: (ProjectEntity) -> Unit,
    onPush: (ProjectEntity, String) -> Unit,
    onPull: (ProjectEntity) -> Unit,
    onSwitchBranch: (ProjectEntity, String) -> Unit,
    onPreviewDiff: (ProjectEntity, LocalFileChange) -> Unit,
    onGoToProjects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val branchRowState = rememberLazyListState()
    var commitMessage by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(activeProject?.id) {
        if (activeProject != null) onRefresh(activeProject)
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
                subtitle = "Open a cloned project first to view changes, push commits, or switch branches.",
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
            item(key = "git_busy") {
                StudioTonalBox(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.busyMessage ?: "Syncing with GitHub...", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (uiState.remoteMovedConflict) {
            item(key = "git_conflict") {
                StudioTonalBox(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Remote branch moved ahead",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "StudioDroid never force-pushes. Pull the latest commits first, then push again.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioPillButton(
                            text = "Pull Latest Now",
                            icon = Icons.Rounded.CloudDownload,
                            onClick = { onPull(activeProject) },
                            outerMargin = PaddingValues(0.dp),
                        )
                    }
                }
            }
        }

        item(key = "commit_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StudioSectionHeader(title = "Changes (${uiState.localChanges.size})")
                StudioIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh Git status",
                    onClick = { onRefresh(activeProject) },
                )
            }
        }

        item(key = "commit_input") {
            StudioTextField(
                value = commitMessage,
                onValueChange = { commitMessage = it },
                placeholder = "Commit message (required to push)",
                leadingIcon = Icons.Rounded.Edit,
            )
        }

        item(key = "push_pull_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioPillButton(
                    text = "Push (${uiState.localChanges.size})",
                    icon = Icons.Rounded.CloudUpload,
                    enabled = !uiState.isBusy && uiState.localChanges.isNotEmpty() && commitMessage.isNotBlank(),
                    onClick = {
                        onPush(activeProject, commitMessage)
                        commitMessage = ""
                    },
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
                StudioPillButton(
                    text = "Pull",
                    icon = Icons.Rounded.CloudDownload,
                    enabled = !uiState.isBusy,
                    onClick = { onPull(activeProject) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
            }
        }

        if (uiState.localChanges.isEmpty()) {
            item(key = "clean_tree") {
                StudioListItemRow(
                    title = "Working tree clean",
                    subtitle = "No modified, added, or deleted files compared to ${activeProject.baseCommitSha.take(7).ifBlank { "HEAD" }}.",
                    leadingIcon = Icons.Rounded.AccountTree,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        } else {
            items(uiState.localChanges, key = { "chg_${it.relativePath}" }) { change ->
                val statusLabel = when (change.status) {
                    FileChangeStatus.ADDED -> "Added"
                    FileChangeStatus.MODIFIED -> "Modified"
                    FileChangeStatus.DELETED -> "Deleted"
                }
                val tint = when (change.status) {
                    FileChangeStatus.ADDED -> MaterialTheme.colorScheme.tertiary
                    FileChangeStatus.MODIFIED -> MaterialTheme.colorScheme.primary
                    FileChangeStatus.DELETED -> MaterialTheme.colorScheme.error
                }
                StudioListItemRow(
                    title = change.relativePath,
                    subtitle = "$statusLabel • Tap to inspect preview",
                    leadingIcon = Icons.Rounded.Description,
                    iconTint = tint,
                    onClick = { onPreviewDiff(activeProject, change) },
                )
            }
        }

        if (uiState.selectedDiffPath != null && uiState.selectedDiffLines.isNotEmpty()) {
            item(key = "diff_header") {
                StudioSectionHeader(title = "Diff Preview: ${uiState.selectedDiffPath}")
            }
            item(key = "diff_body") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    uiState.selectedDiffLines.take(60).forEach { line ->
                        val color = when (line.prefix) {
                            '+' -> MaterialTheme.colorScheme.tertiary
                            '-' -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = "${line.prefix} ${line.text}",
                            style = LocalCodeTextStyle.current.copy(fontSize = 11.sp, lineHeight = 16.sp),
                            color = color,
                        )
                    }
                }
            }
        }

        if (uiState.branches.isNotEmpty()) {
            item(key = "branches_header") {
                StudioSectionHeader(title = "Branches (${uiState.branches.size})")
            }
            item(key = "branches_row") {
                LazyRow(
                    state = branchRowState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadingEdges(state = branchRowState, orientation = Orientation.Horizontal)
                        .padding(horizontal = 8.dp),
                ) {
                    items(uiState.branches, key = { "br_${it.name}" }) { branch ->
                        StudioChoiceChip(
                            label = branch.name,
                            selected = branch.isCurrent,
                            icon = Icons.Rounded.AccountTree,
                            onClick = {
                                if (!branch.isCurrent && !uiState.isBusy) {
                                    onSwitchBranch(activeProject, branch.name)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (uiState.commits.isNotEmpty()) {
            item(key = "commits_header") {
                StudioSectionHeader(title = "Recent Commits")
            }
            items(uiState.commits.take(15), key = { "cmt_${it.sha}" }) { commit ->
                StudioListItemRow(
                    title = commit.message.ifBlank { "(no message)" },
                    subtitle = "${commit.sha.take(7)} • ${commit.author}",
                    leadingIcon = Icons.Rounded.Commit,
                )
            }
        }

        item(key = "git_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
