package com.studiodroid.ide.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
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
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioNavigationBar
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.StudioTopBar
import com.studiodroid.ide.ui.navigation.StudioNavTab
import com.studiodroid.ide.ui.navigation.StudioRoute
import com.studiodroid.ide.ui.screens.BuildScreen
import com.studiodroid.ide.ui.screens.EditorScreen
import com.studiodroid.ide.ui.screens.FileTreeDrawerContent
import com.studiodroid.ide.ui.screens.GitScreen
import com.studiodroid.ide.ui.screens.LoginScreen
import com.studiodroid.ide.ui.screens.ProjectsScreen
import com.studiodroid.ide.ui.screens.SettingsScreen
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

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isLoginScreen = currentDestination?.hasRoute<StudioRoute.Login>() == true
    val selectedTab = StudioNavTab.entries.firstOrNull { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    } ?: StudioNavTab.PROJECTS

    val activeProject = projects.firstOrNull { it.id == settings.activeProjectId }
    var showPushFirstDialog by rememberSaveable { mutableStateOf(false) }

    val navigateToTab: (StudioNavTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val requestBuildWithPushCheck: () -> Unit = {
        val project = activeProject
        if (project != null) {
            val hasUnpushed = uiState.localChanges.isNotEmpty() || uiState.openTabs.any { it.isDirty }
            if (hasUnpushed) {
                showPushFirstDialog = true
            } else {
                viewModel.triggerBuild(project)
                navigateToTab(StudioNavTab.BUILD)
            }
        }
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
                                navigateToTab(StudioNavTab.BUILD)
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
                            navigateToTab(StudioNavTab.BUILD)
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selectedTab == StudioNavTab.EDITOR && activeProject != null,
        drawerContent = {
            FileTreeDrawerContent(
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
                onDeleteNode = { path ->
                    activeProject?.let { viewModel.deleteFileNode(it, path) }
                },
            )
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                if (isLoginScreen) {
                    StudioTopBar(
                        title = "GitHub Account",
                        leadingAction = {
                            StudioIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                onClick = { navController.popBackStack() },
                            )
                        },
                    )
                } else {
                    StudioTopBar(
                        title = if (selectedTab == StudioNavTab.EDITOR && activeProject != null) {
                            activeProject.name
                        } else {
                            selectedTab.label
                        },
                        subtitle = activeProject?.let { "${it.owner}/${it.repoName} • ${it.currentBranch}" }
                            ?: uiState.user?.let { "@${it.login}" },
                        actions = {
                            StudioIconButton(
                                icon = Icons.Rounded.AccountCircle,
                                contentDescription = "GitHub account",
                                containerColor = if (uiState.user != null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (uiState.user != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                onClick = {
                                    navController.navigate(StudioRoute.Login) {
                                        launchSingleTop = true
                                    }
                                },
                            )
                        },
                    )
                }
            },
            bottomBar = {
                if (!isLoginScreen) {
                    StudioNavigationBar(
                        selectedTab = selectedTab,
                        onSelectTab = navigateToTab,
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (!uiState.bannerMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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

                NavHost(
                    navController = navController,
                    startDestination = StudioRoute.Projects,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(140)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                    popExitTransition = { fadeOut(animationSpec = tween(140)) },
                ) {
                    composable<StudioRoute.Projects> {
                        ProjectsScreen(
                            uiState = uiState,
                            projects = projects,
                            activeProjectId = settings.activeProjectId,
                            onOpenLogin = {
                                navController.navigate(StudioRoute.Login) { launchSingleTop = true }
                            },
                            onOpenProject = { project ->
                                viewModel.openProject(project)
                                navigateToTab(StudioNavTab.EDITOR)
                            },
                            onDeleteProject = viewModel::deleteLocalProject,
                            onCreateProject = { name, pkg, tpl, isPriv ->
                                viewModel.createNewProject(name, pkg, tpl, isPriv) {
                                    navigateToTab(StudioNavTab.EDITOR)
                                }
                            },
                            onCloneRepo = { repo ->
                                viewModel.cloneRemoteRepo(repo) {
                                    navigateToTab(StudioNavTab.EDITOR)
                                }
                            },
                            onRefreshRepos = viewModel::loadRemoteRepos,
                        )
                    }
                    composable<StudioRoute.Editor> {
                        EditorScreen(
                            uiState = uiState,
                            activeProject = activeProject,
                            settings = settings,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onSelectTab = viewModel::selectTab,
                            onCloseTab = viewModel::closeTab,
                            onTextChanged = { path, txt -> viewModel.onEditorTextChanged(activeProject, path, txt) },
                            onSave = { viewModel.saveActiveFile(activeProject) },
                            onOpenGit = { navigateToTab(StudioNavTab.GIT) },
                            onTriggerBuild = requestBuildWithPushCheck,
                            onJumpToDiagnostic = { diag ->
                                activeProject?.let { viewModel.openFile(it, diag.relativePath, jumpToLine = diag.line) }
                            },
                            onClearPendingJump = viewModel::clearPendingJump,
                            onGoToProjects = { navigateToTab(StudioNavTab.PROJECTS) },
                        )
                    }
                    composable<StudioRoute.Git> {
                        GitScreen(
                            uiState = uiState,
                            activeProject = activeProject,
                            onRefresh = viewModel::refreshGitPanel,
                            onPush = { project, msg -> viewModel.pushChanges(project, msg) },
                            onPull = viewModel::pullLatest,
                            onSwitchBranch = viewModel::switchBranch,
                            onPreviewDiff = viewModel::previewDiff,
                            onGoToProjects = { navigateToTab(StudioNavTab.PROJECTS) },
                        )
                    }
                    composable<StudioRoute.Build> {
                        BuildScreen(
                            uiState = uiState,
                            activeProject = activeProject,
                            onTriggerBuild = requestBuildWithPushCheck,
                            onRefreshRuns = viewModel::refreshWorkflowRuns,
                            onInspectLogs = viewModel::inspectRunLogsAndJobs,
                            onCancelRun = viewModel::cancelRun,
                            onRerun = viewModel::rerunBuild,
                            onInstallApk = viewModel::downloadAndInstallApk,
                            onGoToProjects = { navigateToTab(StudioNavTab.PROJECTS) },
                        )
                    }
                    composable<StudioRoute.Settings> {
                        SettingsScreen(
                            user = uiState.user,
                            settings = settings,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onFontSizeChange = viewModel::setEditorFontSizeSp,
                            onWordWrapChange = viewModel::setWordWrap,
                            onAutosaveChange = viewModel::setAutosaveEnabled,
                            onOpenLogin = {
                                navController.navigate(StudioRoute.Login) { launchSingleTop = true }
                            },
                        )
                    }
                    composable<StudioRoute.Login> {
                        LoginScreen(
                            uiState = uiState,
                            savedClientId = settings.githubClientId,
                            onStartDeviceFlow = viewModel::startDeviceFlow,
                            onCancelDeviceFlow = viewModel::cancelDeviceFlow,
                            onSignInWithToken = viewModel::signInWithPersonalToken,
                            onSignOut = viewModel::signOut,
                        )
                    }
                }
            }
        }
    }
}
