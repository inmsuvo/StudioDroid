package com.studiodroid.ide.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

sealed interface StudioRoute {
    @Serializable
    data object Projects : StudioRoute

    @Serializable
    data object Editor : StudioRoute

    @Serializable
    data object Git : StudioRoute

    @Serializable
    data object Build : StudioRoute

    @Serializable
    data object Settings : StudioRoute

    @Serializable
    data object Login : StudioRoute
}

enum class StudioNavTab(
    val route: StudioRoute,
    val label: String,
    val icon: ImageVector,
) {
    PROJECTS(StudioRoute.Projects, "Projects", Icons.Rounded.FolderOpen),
    EDITOR(StudioRoute.Editor, "Editor", Icons.Rounded.Code),
    GIT(StudioRoute.Git, "Git", Icons.Rounded.AccountTree),
    BUILD(StudioRoute.Build, "Build", Icons.Rounded.PlayArrow),
    SETTINGS(StudioRoute.Settings, "Settings", Icons.Rounded.Settings),
}
