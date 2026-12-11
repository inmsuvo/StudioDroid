package com.studiodroid.ide.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioNavigationBar
import com.studiodroid.ide.ui.components.StudioTopBar
import com.studiodroid.ide.ui.navigation.StudioNavTab
import com.studiodroid.ide.ui.navigation.StudioRoute
import com.studiodroid.ide.ui.screens.BuildShellScreen
import com.studiodroid.ide.ui.screens.EditorShellScreen
import com.studiodroid.ide.ui.screens.GitShellScreen
import com.studiodroid.ide.ui.screens.LoginShellScreen
import com.studiodroid.ide.ui.screens.ProjectsShellScreen
import com.studiodroid.ide.ui.screens.SettingsScreen

@Composable
fun StudioDroidRoot(
    viewModel: MainViewModel,
) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isLoginScreen = currentDestination?.hasRoute<StudioRoute.Login>() == true
    val selectedTab = StudioNavTab.entries.firstOrNull { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    } ?: StudioNavTab.PROJECTS

    val activeProject = projects.firstOrNull { it.id == settings.activeProjectId }

    val navigateToTab: (StudioNavTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            if (isLoginScreen) {
                StudioTopBar(
                    title = "GitHub Sign In",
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
                    title = selectedTab.label,
                    subtitle = activeProject?.let { "${it.name} • ${it.currentBranch}" },
                    actions = {
                        StudioIconButton(
                            icon = Icons.Rounded.AccountCircle,
                            contentDescription = "GitHub account",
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
        NavHost(
            navController = navController,
            startDestination = StudioRoute.Projects,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(200)) },
            exitTransition = { fadeOut(animationSpec = tween(160)) },
            popEnterTransition = { fadeIn(animationSpec = tween(200)) },
            popExitTransition = { fadeOut(animationSpec = tween(160)) },
        ) {
            composable<StudioRoute.Projects> {
                ProjectsShellScreen(
                    projects = projects,
                    onOpenLogin = {
                        navController.navigate(StudioRoute.Login) {
                            launchSingleTop = true
                        }
                    },
                    onOpenEditor = { navigateToTab(StudioNavTab.EDITOR) },
                )
            }
            composable<StudioRoute.Editor> {
                EditorShellScreen(settings = settings)
            }
            composable<StudioRoute.Git> {
                GitShellScreen()
            }
            composable<StudioRoute.Build> {
                BuildShellScreen()
            }
            composable<StudioRoute.Settings> {
                SettingsScreen(
                    settings = settings,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onFontSizeChange = viewModel::setEditorFontSizeSp,
                    onWordWrapChange = viewModel::setWordWrap,
                    onAutosaveChange = viewModel::setAutosaveEnabled,
                    onOpenLogin = {
                        navController.navigate(StudioRoute.Login) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<StudioRoute.Login> {
                LoginShellScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
