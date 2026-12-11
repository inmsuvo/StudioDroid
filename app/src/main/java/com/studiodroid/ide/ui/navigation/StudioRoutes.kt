package com.studiodroid.ide.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Android Studio-style app flow routes:
 * Projects (Welcome) -> Workspace (Editor + Bottom Tool Panel) / Settings.
 */
sealed interface StudioRoute {
    @Serializable
    data object Projects : StudioRoute

    @Serializable
    data object Workspace : StudioRoute

    @Serializable
    data object Settings : StudioRoute
}

enum class WorkspaceToolTab(val label: String) {
    PROBLEMS("Problems"),
    BUILD("Build"),
    GIT("Git"),
    LOGS("Logs"),
}
