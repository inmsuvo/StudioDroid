package com.studiodroid.ide.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.git.ProjectTemplate
import com.studiodroid.ide.github.GitHubRepoDto
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.StudioToggleRow
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.StudioTopBar
import com.studiodroid.ide.ui.components.fadingEdges

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProjectsScreen(
    uiState: IdeUiState,
    projects: List<ProjectEntity>,
    onOpenSignInSheet: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onCreateProject: (repoName: String, packageName: String, template: ProjectTemplate, isPrivate: Boolean) -> Unit,
    onCloneRepo: (GitHubRepoDto) -> Unit,
    onRefreshRepos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var showNewProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showCloneDialog by rememberSaveable { mutableStateOf(false) }

    val handleNewProjectClick = {
        if (uiState.user == null) {
            onOpenSignInSheet()
        } else {
            showNewProjectDialog = true
        }
    }

    val handleCloneClick = {
        if (uiState.user == null) {
            onOpenSignInSheet()
        } else {
            onRefreshRepos()
            showCloneDialog = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioTopBar(
            title = "StudioDroid",
            actions = {
                GitHubAccountChip(
                    username = uiState.user?.login,
                    onClick = onOpenSignInSheet,
                )
                StudioIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                )
            },
        )

        if (uiState.isBusy) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
            ) {
                Text(
                    text = uiState.busyMessage ?: "Working...",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .fadingEdges(state = listState, orientation = Orientation.Vertical),
        ) {
            item(key = "welcome_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioPillButton(
                        text = "New Project",
                        icon = Icons.Rounded.Add,
                        enabled = !uiState.isBusy,
                        onClick = handleNewProjectClick,
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                    StudioPillButton(
                        text = "Clone from GitHub",
                        icon = Icons.Rounded.CloudDownload,
                        enabled = !uiState.isBusy,
                        onClick = handleCloneClick,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                }
            }

            item(key = "recent_header") {
                StudioSectionHeader(title = "Recent Projects")
            }

            if (projects.isEmpty()) {
                item(key = "empty_projects") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No projects yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Create a new Android repository or clone one from GitHub to open the workspace.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StudioPillButton(
                            text = "New Project",
                            icon = Icons.Rounded.Add,
                            enabled = !uiState.isBusy,
                            onClick = handleNewProjectClick,
                        )
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    StudioListItemRow(
                        title = project.name,
                        subtitle = "${project.owner}/${project.repoName} • ${formatRelativeTime(project.lastOpenedAt)}",
                        leadingIcon = Icons.Rounded.Folder,
                        onClick = { onOpenProject(project) },
                        trailingContent = {
                            StudioIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete local copy",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.error,
                                onClick = { onDeleteProject(project) },
                            )
                        },
                    )
                }
            }

            item(key = "projects_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onConfirm = { repoName, pkg, template, isPrivate ->
                showNewProjectDialog = false
                onCreateProject(repoName, pkg, template, isPrivate)
            },
        )
    }

    if (showCloneDialog) {
        CloneRepoDialog(
            repos = uiState.remoteRepos,
            onRefresh = onRefreshRepos,
            onDismiss = { showCloneDialog = false },
            onSelectRepo = { repo ->
                showCloneDialog = false
                onCloneRepo(repo)
            },
        )
    }
}

@Composable
private fun GitHubAccountChip(
    username: String?,
    onClick: () -> Unit,
) {
    val isSignedIn = !username.isNullOrBlank()
    val bg = if (isSignedIn) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = if (isSignedIn) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .clip(MaterialTheme.shapes.large)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isSignedIn) "@$username" else "Sign in",
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days < 30L -> "${days}d ago"
        else -> "${days / 30L}mo ago"
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (repoName: String, packageName: String, template: ProjectTemplate, isPrivate: Boolean) -> Unit,
) {
    var repoName by rememberSaveable { mutableStateOf("MyAndroidApp") }
    var packageName by rememberSaveable { mutableStateOf("com.example.myandroidapp") }
    var selectedTemplate by rememberSaveable { mutableStateOf(ProjectTemplate.EMPTY_COMPOSE) }
    var isPrivate by rememberSaveable { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        StudioTonalBox(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            innerPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "New Android Project",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                StudioTextField(
                    value = repoName,
                    onValueChange = { repoName = it },
                    placeholder = "Repository name",
                    leadingIcon = Icons.Rounded.Folder,
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                StudioTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    placeholder = "Package name (com.example.app)",
                    leadingIcon = Icons.Rounded.Code,
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ProjectTemplate.entries.forEach { tpl ->
                        StudioChoiceChip(
                            label = if (tpl == ProjectTemplate.EMPTY_COMPOSE) "Compose" else "Views (Java)",
                            selected = selectedTemplate == tpl,
                            onClick = { selectedTemplate = tpl },
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                StudioToggleRow(
                    title = "Private repository",
                    subtitle = "Only visible to you on GitHub",
                    checked = isPrivate,
                    onCheckedChange = { isPrivate = it },
                    leadingIcon = Icons.Rounded.Lock,
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioPillButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                    StudioPillButton(
                        text = "Create",
                        enabled = repoName.isNotBlank(),
                        onClick = { onConfirm(repoName, packageName, selectedTemplate, isPrivate) },
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CloneRepoDialog(
    repos: List<GitHubRepoDto>,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    onSelectRepo: (GitHubRepoDto) -> Unit,
) {
    val listState = rememberLazyListState()
    Dialog(onDismissRequest = onDismiss) {
        StudioTonalBox(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            innerPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Clone from GitHub",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh repositories",
                        onClick = onRefresh,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (repos.isEmpty()) {
                    Text(
                        text = "No repositories loaded yet. Tap refresh or check your internet connection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .fadingEdges(state = listState, orientation = Orientation.Vertical),
                    ) {
                        items(repos, key = { it.id }) { repo ->
                            StudioListItemRow(
                                title = repo.name,
                                subtitle = "${repo.fullName} • ${repo.defaultBranch}",
                                leadingIcon = if (repo.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Folder,
                                onClick = { onSelectRepo(repo) },
                                outerMargin = PaddingValues(vertical = 3.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                StudioPillButton(
                    text = "Close",
                    onClick = onDismiss,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(0.dp),
                )
            }
        }
    }
}
