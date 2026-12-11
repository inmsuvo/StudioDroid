package com.studiodroid.ide.ui.screens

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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import com.studiodroid.ide.ui.components.fadingEdges

@Composable
fun ProjectsScreen(
    uiState: IdeUiState,
    projects: List<ProjectEntity>,
    activeProjectId: Long?,
    onOpenLogin: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onCreateProject: (String, String, ProjectTemplate, Boolean) -> Unit,
    onCloneRepo: (GitHubRepoDto) -> Unit,
    onRefreshRepos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var showCreateForm by rememberSaveable { mutableStateOf(false) }
    var showImportList by rememberSaveable { mutableStateOf(false) }
    var repoName by rememberSaveable { mutableStateOf("") }
    var packageName by rememberSaveable { mutableStateOf("com.example.myapp") }
    var selectedTemplateName by rememberSaveable { mutableStateOf(ProjectTemplate.COMPOSE.name) }
    var isPrivate by rememberSaveable { mutableStateOf(false) }

    val selectedTemplate = ProjectTemplate.entries.firstOrNull { it.name == selectedTemplateName }
        ?: ProjectTemplate.COMPOSE

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        if (uiState.isBusy) {
            item(key = "busy_bar") {
                StudioTonalBox(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = uiState.busyMessage ?: "Working...",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (uiState.user == null) {
            item(key = "signin_banner") {
                StudioListItemRow(
                    title = "Connect GitHub to Create or Clone",
                    subtitle = "Tap to sign in via Device Flow or Personal Access Token",
                    leadingIcon = Icons.Rounded.AccountCircle,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    onClick = onOpenLogin,
                )
            }
        } else {
            item(key = "actions_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioPillButton(
                        text = "New Project",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            showCreateForm = !showCreateForm
                            if (showCreateForm) showImportList = false
                        },
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                    StudioPillButton(
                        text = "Import Repo",
                        icon = Icons.Rounded.CloudDownload,
                        onClick = {
                            showImportList = !showImportList
                            if (showImportList) {
                                showCreateForm = false
                                onRefreshRepos()
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        outerMargin = PaddingValues(0.dp),
                    )
                }
            }
        }

        if (showCreateForm && uiState.user != null) {
            item(key = "create_form") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    StudioSectionHeader(title = "Create Android Repository")
                    StudioTextField(
                        value = repoName,
                        onValueChange = { repoName = it },
                        placeholder = "Repository name (e.g. MyComposeApp)",
                        leadingIcon = Icons.Rounded.FolderOpen,
                    )
                    StudioTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        placeholder = "Package name (e.g. com.example.myapp)",
                        leadingIcon = Icons.Rounded.Code,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProjectTemplate.entries.forEach { tpl ->
                            StudioChoiceChip(
                                label = if (tpl == ProjectTemplate.COMPOSE) "Compose (Kt)" else "Views (Java)",
                                selected = selectedTemplate == tpl,
                                onClick = { selectedTemplateName = tpl.name },
                                modifier = Modifier.weight(1f),
                                outerMargin = PaddingValues(0.dp),
                            )
                        }
                    }
                    StudioToggleRow(
                        title = "Private Repository",
                        subtitle = "Create as a private GitHub repository",
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it },
                        leadingIcon = Icons.Rounded.Lock,
                    )
                    StudioPillButton(
                        text = "Create & Open in Editor",
                        icon = Icons.Rounded.Add,
                        enabled = !uiState.isBusy && repoName.isNotBlank(),
                        onClick = {
                            onCreateProject(repoName, packageName, selectedTemplate, isPrivate)
                            showCreateForm = false
                            repoName = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        if (showImportList && uiState.user != null) {
            item(key = "import_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StudioSectionHeader(title = "GitHub Repositories (${uiState.remoteRepos.size})")
                    StudioIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh repositories",
                        onClick = onRefreshRepos,
                    )
                }
            }
            items(uiState.remoteRepos, key = { "remote_${it.id}" }) { repo ->
                StudioListItemRow(
                    title = repo.name,
                    subtitle = "${repo.fullName} • ${repo.defaultBranch}",
                    leadingIcon = Icons.Rounded.CloudDownload,
                    onClick = {
                        if (!uiState.isBusy) {
                            showImportList = false
                            onCloneRepo(repo)
                        }
                    },
                )
            }
        }

        item(key = "local_header") {
            StudioSectionHeader(title = "Local Workspace (${projects.size})")
        }

        if (projects.isEmpty()) {
            item(key = "local_empty") {
                StudioListItemRow(
                    title = "No local projects yet",
                    subtitle = "Tap New Project or Import Repo above to start coding.",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        } else {
            items(projects, key = { "local_${it.id}" }) { project ->
                val isActive = project.id == activeProjectId
                StudioListItemRow(
                    title = project.name,
                    subtitle = "${project.owner}/${project.repoName} • ${project.currentBranch}",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    onClick = { onOpenProject(project) },
                    trailingContent = {
                        StudioIconButton(
                            icon = Icons.Rounded.Delete,
                            contentDescription = "Delete local copy",
                            onClick = { onDeleteProject(project) },
                        )
                    },
                )
            }
        }

        item(key = "projects_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
