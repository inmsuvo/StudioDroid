package com.studiodroid.ide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.navigation.StudioRoute
import com.studiodroid.ide.ui.navigation.WorkspaceToolTab
import com.studiodroid.ide.ui.screens.GitHubSignInSheet
import com.studiodroid.ide.ui.screens.ProjectsScreen
import com.studiodroid.ide.ui.screens.SettingsScreen
import com.studiodroid.ide.ui.screens.WorkspaceFileTreeDrawer
import com.studiodroid.ide.ui.screens.WorkspaceScreen
import kotlinx.coroutines.launch

@Composable
fun StudioDroidRoot(
    viewModel: MainViewModel,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    val activeProject = projects.firstOrNull { it.id == settings.activeProjectId }
    var showSignInSheet by rememberSaveable { mutableStateOf(false) }
    var showPushFirstDialog by rememberSaveable { mutableStateOf(false) }

    // Back press always closes the open file tree drawer first
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val openWorkspace: () -> Unit = {
        navController.navigate(StudioRoute.Workspace) {
            launchSingleTop = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(StudioRoute.Settings) {
            launchSingleTop = true
        }
    }

    val closeProjectAndReturnToWelcome: () -> Unit = {
        scope.launch {
            if (drawerState.isOpen) drawerState.close()
        }
        viewModel.closeActiveProject()
        navController.popBackStack(StudioRoute.Projects, inclusive = false)
    }

    val requestBuildWithPushCheck: () -> Unit = {
        val project = activeProject
        if (project != null) {
            if (uiState.user == null) {
                showSignInSheet = true
            } else {
                val hasUnpushed = uiState.localChanges.isNotEmpty() || uiState.openTabs.any { it.isDirty }
                if (hasUnpushed) {
                    showPushFirstDialog = true
                } else {
                    viewModel.triggerBuild(project)
                    viewModel.selectToolTab(WorkspaceToolTab.BUILD, expand = true)
                }
            }
        }
    }

    if (showSignInSheet) {
        GitHubSignInSheet(
            uiState = uiState,
            savedClientId = settings.githubClientId,
            onDismiss = { showSignInSheet = false },
            onStartDeviceFlow = viewModel::startDeviceFlow,
            onCancelDeviceFlow = viewModel::cancelDeviceFlow,
            onSignInWithToken = viewModel::signInWithPersonalToken,
            onSignOut = viewModel::signOut,
            onOpenSettings = openSettings,
        )
    }

    if (showPushFirstDialog && activeProject != null) {
        Dialog(onDismissRequest = { showPushFirstDialog = false }) {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                innerPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Unpushed changes detected",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "GitHub Actions builds from the remote branch. Push your changes first or build the last pushed commit?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StudioPillButton(
                        text = "Push & Build",
                        onClick = {
                            showPushFirstDialog = false
                            viewModel.pushChanges(activeProject, "Update before Actions build") {
                                viewModel.triggerBuild(activeProject)
                                viewModel.selectToolTab(WorkspaceToolTab.BUILD, expand = true)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                    StudioPillButton(
                        text = "Build Without Pushing",
                        onClick = {
                            showPushFirstDialog = false
                            viewModel.triggerBuild(activeProject)
                            viewModel.selectToolTab(WorkspaceToolTab.BUILD, expand = true)
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                }
            }
        }
    }

    // gesturesEnabled = drawerState.isOpen prevents the drawer from stealing Sora Editor scroll/zoom/selection touches
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            WorkspaceFileTreeDrawer(
                project = activeProject,
                nodes = uiState.fileTree,
                activeFilePath = uiState.activeTabPath,
                onOpenFile = { path ->
                    activeProject?.let { viewModel.openFile(it, path) }
                    scope.launch { drawerState.close() }
                },
                onCreateFile = { path ->
                    activeProject?.let { viewModel.createNewFile(it, path) }
                },
                onCreateFolder = { path ->
                    activeProject?.let { viewModel.createNewFolder(it, path) }
                },
                onRenameNode = { path, newName ->
                    activeProject?.let { viewModel.renameFileNode(it, path, newName) }
                },
                onDuplicateNode = { path ->
                    activeProject?.let { viewModel.duplicateFileNode(it, path) }
                },
                onDeleteNode = { path ->
                    activeProject?.let { viewModel.deleteFileNode(it, path) }
                },
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            NavHost(
                navController = navController,
                startDestination = StudioRoute.Projects,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(animationSpec = tween(180)) },
                exitTransition = { fadeOut(animationSpec = tween(140)) },
                popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                popExitTransition = { fadeOut(animationSpec = tween(140)) },
            ) {
                composable<StudioRoute.Projects> {
                    ProjectsScreen(
                        uiState = uiState,
                        projects = projects,
                        onOpenSignInSheet = { showSignInSheet = true },
                        onOpenSettings = openSettings,
                        onOpenProject = { project ->
                            viewModel.openProject(project)
                            openWorkspace()
                        },
                        onDeleteProject = viewModel::deleteLocalProject,
                        onCreateProject = { name, pkg, tpl, isPriv ->
                            viewModel.createNewProject(name, pkg, tpl, isPriv) {
                                openWorkspace()
                            }
                        },
                        onCloneRepo = { repo ->
                            viewModel.cloneRemoteRepo(repo) {
                                openWorkspace()
                            }
                        },
                        onRefreshRepos = viewModel::loadRemoteRepos,
                    )
                }

                composable<StudioRoute.Workspace> {
                    WorkspaceScreen(
                        uiState = uiState,
                        cursorPositionFlow = viewModel.cursorPosition,
                        activeProject = activeProject,
                        settings = settings,
                        onBackToProjects = closeProjectAndReturnToWelcome,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenSettings = openSettings,
                        onSelectTab = viewModel::selectTab,
                        onCloseTab = viewModel::closeTab,
                        onTextChanged = { path, txt -> viewModel.onEditorTextChanged(activeProject, path, txt) },
                        onCursorChanged = viewModel::updateCursorPosition,
                        onSave = { viewModel.saveActiveFile(activeProject) },
                        onSelectToolTab = viewModel::selectToolTab,
                        onSetToolPanelExpanded = viewModel::setToolPanelExpanded,
                        onRefreshGit = viewModel::refreshGitPanel,
                        onPush = { project, msg -> viewModel.pushChanges(project, msg) },
                        onPull = viewModel::pullLatest,
                        onSwitchBranch = viewModel::switchBranch,
                        onPreviewDiff = viewModel::previewDiff,
                        onTriggerBuild = requestBuildWithPushCheck,
                        onRefreshRuns = viewModel::refreshWorkflowRuns,
                        onInspectLogs = viewModel::inspectRunLogsAndJobs,
                        onCancelRun = viewModel::cancelRun,
                        onRerun = viewModel::rerunBuild,
                        onInstallApk = viewModel::downloadAndInstallApk,
                        onJumpToDiagnostic = { diag ->
                            activeProject?.let { viewModel.openFile(it, diag.relativePath, jumpToLine = diag.line) }
                        },
                        onClearPendingJump = viewModel::clearPendingJump,
                    )
                }

                composable<StudioRoute.Settings> {
                    SettingsScreen(
                        user = uiState.user,
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onThemeModeChange = viewModel::setThemeMode,
                        onDynamicColorChange = viewModel::setDynamicColor,
                        onFontSizeChange = viewModel::setEditorFontSizeSp,
                        onWordWrapChange = viewModel::setWordWrap,
                        onAutosaveChange = viewModel::setAutosaveEnabled,
                        onSaveGithubClientId = viewModel::saveGithubClientId,
                        onOpenSignInSheet = { showSignInSheet = true },
                    )
                }
            }

            if (!uiState.bannerMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 48.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = uiState.bannerMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.large)
                            .clickable { viewModel.clearBanner() }
                            .padding(4.dp),
                    )
                }
            }
        }
    }
}
