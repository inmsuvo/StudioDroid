package com.studiodroid.ide.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiodroid.ide.build.LogSeverity
import com.studiodroid.ide.build.WorkflowRunStatus
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import com.studiodroid.ide.editor.SoraEditorView
import com.studiodroid.ide.git.FileChangeStatus
import com.studiodroid.ide.git.LocalFileChange
import com.studiodroid.ide.ui.CursorPosition
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.navigation.WorkspaceToolTab
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import kotlinx.coroutines.flow.StateFlow
import java.io.File

private val SymbolBarItems = listOf(
    "{", "}", "(", ")", "[", "]", ";", "\"", "<", ">", "/", "tab",
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkspaceScreen(
    uiState: IdeUiState,
    cursorPositionFlow: StateFlow<CursorPosition>,
    activeProject: ProjectEntity?,
    settings: UserSettings,
    onBackToProjects: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTextChanged: (String, String) -> Unit,
    onCursorChanged: (Int, Int) -> Unit,
    onSave: () -> Unit,
    onSelectToolTab: (WorkspaceToolTab, Boolean) -> Unit,
    onSetToolPanelExpanded: (Boolean) -> Unit,
    onRefreshGit: (ProjectEntity) -> Unit,
    onPush: (ProjectEntity, String) -> Unit,
    onPull: (ProjectEntity) -> Unit,
    onSwitchBranch: (ProjectEntity, String) -> Unit,
    onPreviewDiff: (ProjectEntity, LocalFileChange) -> Unit,
    onTriggerBuild: () -> Unit,
    onRefreshRuns: (ProjectEntity) -> Unit,
    onInspectLogs: (ProjectEntity, Long) -> Unit,
    onCancelRun: (ProjectEntity, Long) -> Unit,
    onRerun: (ProjectEntity, Long) -> Unit,
    onInstallApk: (ProjectEntity, Long) -> Unit,
    onJumpToDiagnostic: (DiagnosticEntity) -> Unit,
    onClearPendingJump: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabRowState = rememberLazyListState()
    val symbolRowState = rememberLazyListState()
    val statusScrollState = rememberScrollState()

    var editorRef by remember { mutableStateOf<CodeEditor?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFindBar by rememberSaveable { mutableStateOf(false) }
    var showReplaceRow by rememberSaveable { mutableStateOf(false) }
    var findQuery by rememberSaveable { mutableStateOf("") }
    var replaceQuery by rememberSaveable { mutableStateOf("") }
    var toolPanelHeightDp by rememberSaveable { mutableFloatStateOf(240f) }

    val density = LocalDensity.current
    val activeTab = uiState.openTabs.firstOrNull { it.relativePath == uiState.activeTabPath }
    val isDarkTheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val errorCount = uiState.diagnostics.count { it.severity == "ERROR" }
    val warningCount = uiState.diagnostics.count { it.severity != "ERROR" }
    val latestRun = uiState.workflowRuns.firstOrNull()

    // Hierarchical Back press handling: Find bar -> Bottom tool panel -> Return to Projects (never exits app)
    BackHandler {
        when {
            showFindBar -> {
                showFindBar = false
                showReplaceRow = false
                editorRef?.searcher?.stopSearch()
            }
            uiState.isToolPanelExpanded -> {
                onSetToolPanelExpanded(false)
            }
            else -> {
                onBackToProjects()
            }
        }
    }

    LaunchedEffect(uiState.pendingJumpLine, editorRef, activeTab?.relativePath) {
        val jumpLine = uiState.pendingJumpLine
        val editor = editorRef
        if (jumpLine != null && editor != null && activeTab != null) {
            val zeroBased = (jumpLine - 1).coerceAtLeast(0)
            runCatching { editor.jumpToLine(zeroBased) }
            onClearPendingJump()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding(),
    ) {
        // 1. Android Studio-style Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Projects",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = onBackToProjects,
            )
            StudioIconButton(
                icon = Icons.Rounded.FolderOpen,
                contentDescription = "Project Files",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = onOpenDrawer,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
            ) {
                Text(
                    text = activeProject?.name ?: "Workspace",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (activeProject != null) {
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(role = Role.Button) {
                                onRefreshGit(activeProject)
                                onSelectToolTab(WorkspaceToolTab.GIT, true)
                            }
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountTree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = activeProject.currentBranch,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            StudioIconButton(
                icon = Icons.Rounded.CloudUpload,
                contentDescription = "Push changes",
                enabled = activeProject != null,
                containerColor = if (uiState.localChanges.isNotEmpty()) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (uiState.localChanges.isNotEmpty()) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                onClick = {
                    activeProject?.let { onRefreshGit(it) }
                    onSelectToolTab(WorkspaceToolTab.GIT, true)
                },
            )

            StudioIconButton(
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Build APK on GitHub Actions",
                enabled = activeProject != null && !uiState.isBusy,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onTriggerBuild,
            )

            BuildStatusIndicator(
                status = latestRun?.status,
                onClick = {
                    activeProject?.let { onRefreshRuns(it) }
                    onSelectToolTab(WorkspaceToolTab.BUILD, true)
                },
            )

            Box {
                StudioIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "More actions",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = { showOverflowMenu = true },
                )
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    DropdownMenuItem(
                        text = { Text("Save File") },
                        leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onSave()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Undo") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            editorRef?.undo()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Redo") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            editorRef?.redo()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (showFindBar) "Close Find" else "Find & Replace") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            showFindBar = !showFindBar
                            if (!showFindBar) {
                                showReplaceRow = false
                                editorRef?.searcher?.stopSearch()
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onOpenSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Close Project") },
                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onBackToProjects()
                        },
                    )
                }
            }
        }

        if (uiState.isBusy) {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        // 2. Open File Tabs Row
        if (uiState.openTabs.isNotEmpty()) {
            LazyRow(
                state = tabRowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .fadingEdges(state = tabRowState, orientation = Orientation.Horizontal),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                items(uiState.openTabs, key = { it.relativePath }) { tab ->
                    val isSelected = tab.relativePath == uiState.activeTabPath
                    val fileName = File(tab.relativePath).name
                    val bg = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val fg = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(bg)
                            .clickable(role = Role.Tab) { onSelectTab(tab.relativePath) }
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (tab.isDirty) "• $fileName" else fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close $fileName",
                            tint = fg,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onCloseTab(tab.relativePath) }
                                .padding(2.dp),
                        )
                    }
                }
            }
        }

        // 3. Compact Floating Find (with optional Replace toggle)
        if (showFindBar && activeTab != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudioTextField(
                        value = findQuery,
                        onValueChange = { q ->
                            findQuery = q
                            if (q.isNotEmpty()) {
                                editorRef?.searcher?.search(q, EditorSearcher.SearchOptions(false, false))
                            } else {
                                editorRef?.searcher?.stopSearch()
                            }
                        },
                        placeholder = "Find...",
                        leadingIcon = Icons.Rounded.Search,
                        outerMargin = PaddingValues(end = 4.dp),
                        modifier = Modifier.weight(1f),
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Previous match",
                        onClick = { editorRef?.searcher?.gotoPrevious() },
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Next match",
                        onClick = { editorRef?.searcher?.gotoNext() },
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.FindReplace,
                        contentDescription = "Toggle replace",
                        containerColor = if (showReplaceRow) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        onClick = { showReplaceRow = !showReplaceRow },
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close find",
                        onClick = {
                            showFindBar = false
                            showReplaceRow = false
                            editorRef?.searcher?.stopSearch()
                        },
                    )
                }
                if (showReplaceRow) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StudioTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = "Replace with...",
                            outerMargin = PaddingValues(end = 6.dp),
                            modifier = Modifier.weight(1f),
                        )
                        StudioPillButton(
                            text = "Replace",
                            onClick = { editorRef?.searcher?.replaceCurrentMatch(replaceQuery) },
                            outerMargin = PaddingValues(end = 4.dp),
                        )
                        StudioPillButton(
                            text = "All",
                            onClick = { editorRef?.searcher?.replaceAll(replaceQuery) },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            outerMargin = PaddingValues(0.dp),
                        )
                    }
                }
            }
        }

        // 4. FULL-BLEED Edge-to-Edge Sora Editor (zero rounded corners, zero clipping, zero lag)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            if (activeTab == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "No file open",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Open the project file tree to view and edit source files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StudioPillButton(
                        text = "Open Project Files",
                        icon = Icons.Rounded.FolderOpen,
                        onClick = onOpenDrawer,
                    )
                }
            } else {
                SoraEditorView(
                    filePath = activeTab.relativePath,
                    initialText = activeTab.content,
                    fontSizeSp = settings.editorFontSizeSp.toFloat(),
                    wordWrap = settings.wordWrap,
                    isDarkTheme = isDarkTheme,
                    onTextChanged = { newText -> onTextChanged(activeTab.relativePath, newText) },
                    onCursorChanged = onCursorChanged,
                    onEditorReady = { editor -> editorRef = editor },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 5. Symbol Bar above keyboard
        LazyRow(
            state = symbolRowState,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .fadingEdges(state = symbolRowState, orientation = Orientation.Horizontal),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        ) {
            items(SymbolBarItems, key = { it }) { symbol ->
                val insertText = if (symbol == "tab") "    " else symbol
                Text(
                    text = symbol,
                    style = LocalCodeTextStyle.current.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { editorRef?.insertText(insertText, insertText.length) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        // 6. Collapsible, Drag-to-Resize Bottom Tool Panel
        if (uiState.isToolPanelExpanded) {
            WorkspaceBottomToolPanel(
                uiState = uiState,
                activeProject = activeProject,
                panelHeightDp = toolPanelHeightDp,
                onResizeDeltaPx = { deltaY ->
                    val deltaDp = with(density) { deltaY.toDp().value }
                    toolPanelHeightDp = (toolPanelHeightDp - deltaDp).coerceIn(160f, 440f)
                },
                onCollapse = { onSetToolPanelExpanded(false) },
                onSelectToolTab = { tab ->
                    onSelectToolTab(tab, true)
                    if (activeProject != null) {
                        when (tab) {
                            WorkspaceToolTab.GIT -> onRefreshGit(activeProject)
                            WorkspaceToolTab.BUILD -> onRefreshRuns(activeProject)
                            else -> Unit
                        }
                    }
                },
                onJumpToDiagnostic = onJumpToDiagnostic,
                onRefreshGit = onRefreshGit,
                onPush = onPush,
                onPull = onPull,
                onSwitchBranch = onSwitchBranch,
                onPreviewDiff = onPreviewDiff,
                onTriggerBuild = onTriggerBuild,
                onRefreshRuns = onRefreshRuns,
                onInspectLogs = onInspectLogs,
                onCancelRun = onCancelRun,
                onRerun = onRerun,
                onInstallApk = onInstallApk,
            )
        }

        // 7. Bottom Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .navigationBarsPadding()
                .fadingEdges(state = statusScrollState, orientation = Orientation.Horizontal)
                .horizontalScroll(statusScrollState)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        if (uiState.isToolPanelExpanded) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    .clickable(role = Role.Button) {
                        onSetToolPanelExpanded(!uiState.isToolPanelExpanded)
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (uiState.isToolPanelExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = "Toggle tool panel",
                    tint = if (uiState.isToolPanelExpanded) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = uiState.activeToolTab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.isToolPanelExpanded) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            CursorStatusText(cursorPositionFlow = cursorPositionFlow)
            StatusBarText(detectLanguageLabel(activeTab?.relativePath))
            StatusBarText("UTF-8")
            StatusBarText("4 spaces")
            if (activeProject != null) {
                StatusBarText(activeProject.currentBranch)
            }

            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button) {
                        onSelectToolTab(WorkspaceToolTab.PROBLEMS, true)
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Error,
                    contentDescription = "Errors",
                    tint = if (errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$errorCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Warnings",
                    tint = if (warningCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$warningCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (warningCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CursorStatusText(cursorPositionFlow: StateFlow<CursorPosition>) {
    val pos by cursorPositionFlow.collectAsStateWithLifecycle()
    StatusBarText("Ln ${pos.line}, Col ${pos.column}")
}

@Composable
private fun StatusBarText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun BuildStatusIndicator(
    status: WorkflowRunStatus?,
    onClick: () -> Unit,
) {
    val (icon, bg, fg, label) = when (status) {
        WorkflowRunStatus.SUCCESS -> Quad(
            Icons.Rounded.CheckCircle,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Last build succeeded",
        )
        WorkflowRunStatus.FAILED -> Quad(
            Icons.Rounded.Error,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Last build failed",
        )
        WorkflowRunStatus.IN_PROGRESS, WorkflowRunStatus.QUEUED -> Quad(
            Icons.Rounded.HourglassTop,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Build running",
        )
        else -> Quad(
            Icons.Rounded.Terminal,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Build status",
        )
    }

    StudioIconButton(
        icon = icon,
        contentDescription = label,
        containerColor = bg,
        contentColor = fg,
        onClick = onClick,
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun detectLanguageLabel(path: String?): String {
    if (path.isNullOrBlank()) return "Plain Text"
    val lower = path.lowercase()
    return when {
        lower.endsWith(".kt") -> "Kotlin"
        lower.endsWith(".kts") || lower.endsWith(".gradle") -> "Gradle"
        lower.endsWith(".java") -> "Java"
        lower.endsWith(".xml") -> "XML"
        lower.endsWith(".json") -> "JSON"
        lower.endsWith(".yml") || lower.endsWith(".yaml") -> "YAML"
        lower.endsWith(".md") -> "Markdown"
        else -> "Plain Text"
    }
}

@Composable
private fun WorkspaceBottomToolPanel(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    panelHeightDp: Float,
    onResizeDeltaPx: (Float) -> Unit,
    onCollapse: () -> Unit,
    onSelectToolTab: (WorkspaceToolTab) -> Unit,
    onJumpToDiagnostic: (DiagnosticEntity) -> Unit,
    onRefreshGit: (ProjectEntity) -> Unit,
    onPush: (ProjectEntity, String) -> Unit,
    onPull: (ProjectEntity) -> Unit,
    onSwitchBranch: (ProjectEntity, String) -> Unit,
    onPreviewDiff: (ProjectEntity, LocalFileChange) -> Unit,
    onTriggerBuild: () -> Unit,
    onRefreshRuns: (ProjectEntity) -> Unit,
    onInspectLogs: (ProjectEntity, Long) -> Unit,
    onCancelRun: (ProjectEntity, Long) -> Unit,
    onRerun: (ProjectEntity, Long) -> Unit,
    onInstallApk: (ProjectEntity, Long) -> Unit,
) {
    val tabRowState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeightDp.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        onResizeDeltaPx(dragAmount)
                    }
                }
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                state = tabRowState,
                modifier = Modifier
                    .weight(1f)
                    .fadingEdges(state = tabRowState, orientation = Orientation.Horizontal),
            ) {
                items(WorkspaceToolTab.entries, key = { it.name }) { tab ->
                    val badge = when (tab) {
                        WorkspaceToolTab.PROBLEMS -> if (uiState.diagnostics.isNotEmpty()) " (${uiState.diagnostics.size})" else ""
                        WorkspaceToolTab.GIT -> if (uiState.localChanges.isNotEmpty()) " (${uiState.localChanges.size})" else ""
                        else -> ""
                    }
                    StudioChoiceChip(
                        label = "${tab.label}$badge",
                        selected = uiState.activeToolTab == tab,
                        onClick = { onSelectToolTab(tab) },
                    )
                }
            }
            StudioIconButton(
                icon = Icons.Rounded.ExpandMore,
                contentDescription = "Collapse tool panel",
                onClick = onCollapse,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (uiState.activeToolTab) {
                WorkspaceToolTab.PROBLEMS -> ProblemsToolTab(
                    diagnostics = uiState.diagnostics,
                    onJump = onJumpToDiagnostic,
                )
                WorkspaceToolTab.BUILD -> BuildToolTab(
                    uiState = uiState,
                    activeProject = activeProject,
                    onTriggerBuild = onTriggerBuild,
                    onRefreshRuns = onRefreshRuns,
                    onInspectLogs = onInspectLogs,
                    onCancelRun = onCancelRun,
                    onRerun = onRerun,
                    onInstallApk = onInstallApk,
                )
                WorkspaceToolTab.GIT -> GitToolTab(
                    uiState = uiState,
                    activeProject = activeProject,
                    onRefresh = onRefreshGit,
                    onPush = onPush,
                    onPull = onPull,
                    onSwitchBranch = onSwitchBranch,
                    onPreviewDiff = onPreviewDiff,
                )
                WorkspaceToolTab.LOGS -> LogsToolTab(uiState = uiState)
            }
        }
    }
}

@Composable
private fun ProblemsToolTab(
    diagnostics: List<DiagnosticEntity>,
    onJump: (DiagnosticEntity) -> Unit,
) {
    val listState = rememberLazyListState()
    if (diagnostics.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No problems detected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        items(diagnostics, key = { it.id }) { diag ->
            StudioListItemRow(
                title = diag.message,
                subtitle = "${diag.relativePath}:${diag.line}:${diag.column} • ${diag.source}",
                leadingIcon = if (diag.severity == "ERROR") Icons.Rounded.Error else Icons.Rounded.Warning,
                iconTint = if (diag.severity == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                onClick = { onJump(diag) },
            )
        }
    }
}

@Composable
private fun BuildToolTab(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    onTriggerBuild: () -> Unit,
    onRefreshRuns: (ProjectEntity) -> Unit,
    onInspectLogs: (ProjectEntity, Long) -> Unit,
    onCancelRun: (ProjectEntity, Long) -> Unit,
    onRerun: (ProjectEntity, Long) -> Unit,
    onInstallApk: (ProjectEntity, Long) -> Unit,
) {
    val listState = rememberLazyListState()
    if (activeProject == null) return

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        item(key = "build_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioPillButton(
                    text = "Run Build",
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

        if (uiState.workflowRuns.isEmpty()) {
            item(key = "no_runs") {
                Text(
                    text = "No GitHub Actions runs yet. Tap Run Build to compile on GitHub Actions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        } else {
            items(uiState.workflowRuns, key = { it.id }) { run ->
                val statusIcon = when (run.status) {
                    WorkflowRunStatus.SUCCESS -> Icons.Rounded.CheckCircle
                    WorkflowRunStatus.FAILED -> Icons.Rounded.Error
                    WorkflowRunStatus.CANCELLED -> Icons.Rounded.Cancel
                    else -> Icons.Rounded.HourglassTop
                }
                val iconTint = when (run.status) {
                    WorkflowRunStatus.SUCCESS -> MaterialTheme.colorScheme.primary
                    WorkflowRunStatus.FAILED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.tertiary
                }
                StudioListItemRow(
                    title = "Run #${run.runNumber} • ${run.status.name}",
                    subtitle = "${run.branch} • ${run.commitSha.take(7)}",
                    leadingIcon = statusIcon,
                    iconTint = iconTint,
                    onClick = { onInspectLogs(activeProject, run.id) },
                    trailingContent = {
                        if (run.status == WorkflowRunStatus.IN_PROGRESS || run.status == WorkflowRunStatus.QUEUED) {
                            StudioIconButton(
                                icon = Icons.Rounded.Cancel,
                                contentDescription = "Cancel run",
                                onClick = { onCancelRun(activeProject, run.id) },
                            )
                        } else {
                            StudioIconButton(
                                icon = Icons.Rounded.Replay,
                                contentDescription = "Re-run",
                                onClick = { onRerun(activeProject, run.id) },
                            )
                        }
                        if (run.status == WorkflowRunStatus.SUCCESS) {
                            StudioIconButton(
                                icon = Icons.Rounded.InstallMobile,
                                contentDescription = "Download and Install APK",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { onInstallApk(activeProject, run.id) },
                            )
                        }
                    },
                )
            }
        }

        if (uiState.selectedRunJobs.isNotEmpty()) {
            item(key = "jobs_header") {
                StudioSectionHeader(title = "Job Steps")
            }
            items(uiState.selectedRunJobs, key = { it.id }) { job ->
                val stepsSummary = job.steps.joinToString(" -> ") { "${it.name} (${it.conclusion ?: it.status})" }
                StudioListItemRow(
                    title = "${job.name} • ${job.conclusion ?: job.status}",
                    subtitle = stepsSummary,
                    leadingIcon = Icons.Rounded.Terminal,
                )
            }
        }
    }
}

@Composable
private fun GitToolTab(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    onRefresh: (ProjectEntity) -> Unit,
    onPush: (ProjectEntity, String) -> Unit,
    onPull: (ProjectEntity) -> Unit,
    onSwitchBranch: (ProjectEntity, String) -> Unit,
    onPreviewDiff: (ProjectEntity, LocalFileChange) -> Unit,
) {
    val listState = rememberLazyListState()
    val branchRowState = rememberLazyListState()
    var commitMessage by rememberSaveable { mutableStateOf("") }

    if (activeProject == null) return

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        if (uiState.remoteMovedConflict) {
            item(key = "conflict_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Remote branch moved ahead. Pull first (never force-push).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    StudioPillButton(
                        text = "Pull",
                        icon = Icons.Rounded.CloudDownload,
                        onClick = { onPull(activeProject) },
                        outerMargin = PaddingValues(start = 8.dp),
                    )
                }
            }
        }

        item(key = "commit_box") {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                StudioTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    placeholder = "Commit message (required to push)",
                    leadingIcon = Icons.Rounded.Commit,
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioPillButton(
                        text = "Push (${uiState.localChanges.size})",
                        icon = Icons.Rounded.CloudUpload,
                        enabled = !uiState.isBusy && commitMessage.isNotBlank() && uiState.localChanges.isNotEmpty(),
                        onClick = {
                            onPush(activeProject, commitMessage.trim())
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
                    StudioIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Git status",
                        onClick = { onRefresh(activeProject) },
                    )
                }
            }
        }

        if (uiState.localChanges.isNotEmpty()) {
            item(key = "changes_header") {
                StudioSectionHeader(title = "Local Changes")
            }
            items(uiState.localChanges, key = { it.relativePath }) { change ->
                val tag = when (change.status) {
                    FileChangeStatus.ADDED -> "A"
                    FileChangeStatus.MODIFIED -> "M"
                    FileChangeStatus.DELETED -> "D"
                }
                StudioListItemRow(
                    title = change.relativePath,
                    subtitle = "[$tag] ${change.status.name} • Tap to preview diff",
                    selected = uiState.selectedDiffPath == change.relativePath,
                    onClick = { onPreviewDiff(activeProject, change) },
                )
            }
        }

        if (uiState.selectedDiffLines.isNotEmpty()) {
            item(key = "diff_header") {
                StudioSectionHeader(title = "Diff: ${uiState.selectedDiffPath.orEmpty()}")
            }
            itemsIndexed(uiState.selectedDiffLines, key = { idx, _ -> "diff_$idx" }) { _, line ->
                val color = when (line.prefix) {
                    '+' -> MaterialTheme.colorScheme.primary
                    '-' -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = "${line.prefix} ${line.text}",
                    style = LocalCodeTextStyle.current.copy(fontSize = 11.sp),
                    color = color,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp),
                )
            }
        }

        if (uiState.branches.isNotEmpty()) {
            item(key = "branches_header") {
                StudioSectionHeader(title = "Branches")
            }
            item(key = "branches_row") {
                LazyRow(
                    state = branchRowState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadingEdges(state = branchRowState, orientation = Orientation.Horizontal),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    items(uiState.branches, key = { it.name }) { branch ->
                        StudioChoiceChip(
                            label = branch.name,
                            selected = branch.isCurrent,
                            icon = Icons.Rounded.AccountTree,
                            onClick = {
                                if (!branch.isCurrent) onSwitchBranch(activeProject, branch.name)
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
            items(uiState.commits, key = { it.sha }) { commit ->
                StudioListItemRow(
                    title = commit.message,
                    subtitle = "${commit.sha.take(7)} • ${commit.author}",
                    leadingIcon = Icons.Rounded.Commit,
                )
            }
        }
    }
}

@Composable
private fun LogsToolTab(uiState: IdeUiState) {
    val listState = rememberLazyListState()
    if (uiState.logLines.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Tap a workflow run in the Build tab to inspect colorized logs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        itemsIndexed(uiState.logLines, key = { idx, _ -> "log_$idx" }) { _, line ->
            val color = when (line.severity) {
                LogSeverity.ERROR -> MaterialTheme.colorScheme.error
                LogSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
                LogSeverity.INFO -> MaterialTheme.colorScheme.primary
                LogSeverity.NORMAL -> MaterialTheme.colorScheme.onSurface
            }
            Text(
                text = line.text,
                style = LocalCodeTextStyle.current.copy(fontSize = 11.sp),
                color = color,
                modifier = Modifier.padding(vertical = 1.dp),
            )
        }
    }
}
