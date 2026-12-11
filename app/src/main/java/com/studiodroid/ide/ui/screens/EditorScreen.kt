package com.studiodroid.ide.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import com.studiodroid.ide.editor.SoraEditorView
import com.studiodroid.ide.git.FileTreeNode
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.fadingEdges
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import java.io.File

@Composable
fun EditorScreen(
    uiState: IdeUiState,
    activeProject: ProjectEntity?,
    settings: UserSettings,
    onOpenDrawer: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTextChanged: (String, String) -> Unit,
    onSave: () -> Unit,
    onOpenGit: () -> Unit,
    onTriggerBuild: () -> Unit,
    onJumpToDiagnostic: (DiagnosticEntity) -> Unit,
    onClearPendingJump: () -> Unit,
    onGoToProjects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTab = uiState.openTabs.firstOrNull { it.relativePath == uiState.activeTabPath }
    var editorRef by remember { mutableStateOf<CodeEditor?>(null) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showProblems by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val tabRowState = rememberLazyListState()
    val breadcrumbState = rememberLazyListState()
    val symbolRowState = rememberLazyListState()
    val problemsListState = rememberLazyListState()

    val isDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(uiState.pendingJumpLine, editorRef, activeTab?.relativePath) {
        val targetLine = uiState.pendingJumpLine ?: return@LaunchedEffect
        val ed = editorRef ?: return@LaunchedEffect
        val zeroBased = (targetLine - 1).coerceAtLeast(0)
        runCatching { ed.jumpToLine(zeroBased) }
        onClearPendingJump()
    }

    if (activeProject == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StudioListItemRow(
                title = "No project open",
                subtitle = "Create or clone a GitHub repository in Projects to launch the IDE.",
                leadingIcon = Icons.Rounded.FolderOpen,
                onClick = onGoToProjects,
            )
            StudioPillButton(
                text = "Open Projects",
                icon = Icons.Rounded.FolderOpen,
                onClick = onGoToProjects,
            )
        }
        return
    }

    val symbols = remember {
        listOf("{", "}", "(", ")", "[", "]", ";", "\"", "<", ">", "/", "=", "->", "    ")
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Android Studio-style compact IDE action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioIconButton(
                icon = Icons.Rounded.Menu,
                contentDescription = "File tree",
                onClick = onOpenDrawer,
            )
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                onClick = { editorRef?.undo() },
            )
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                onClick = { editorRef?.redo() },
            )
            StudioIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search in file",
                containerColor = if (showSearchBar) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) editorRef?.searcher?.stopSearch()
                },
            )
            Spacer(modifier = Modifier.weight(1f))
            StudioIconButton(
                icon = Icons.Rounded.ErrorOutline,
                contentDescription = "Problems",
                containerColor = if (uiState.diagnostics.isNotEmpty()) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (uiState.diagnostics.isNotEmpty()) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                onClick = { showProblems = !showProblems },
            )
            StudioIconButton(
                icon = Icons.Rounded.Save,
                contentDescription = "Save file",
                containerColor = if (activeTab?.isDirty == true) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                onClick = onSave,
            )
            StudioIconButton(
                icon = Icons.Rounded.CloudUpload,
                contentDescription = "Git Push",
                containerColor = if (uiState.localChanges.isNotEmpty()) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                onClick = onOpenGit,
            )
            StudioIconButton(
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Run GitHub Actions Build",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onTriggerBuild,
            )
        }

        // Open file tabs strip
        if (uiState.openTabs.isNotEmpty()) {
            LazyRow(
                state = tabRowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .fadingEdges(state = tabRowState, orientation = Orientation.Horizontal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(uiState.openTabs, key = { it.relativePath }) { tab ->
                    val selected = tab.relativePath == uiState.activeTabPath
                    val fileName = File(tab.relativePath).name
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            )
                            .clickable { onSelectTab(tab.relativePath) }
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (tab.isDirty) "• $fileName" else fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close tab",
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onCloseTab(tab.relativePath) }
                                .padding(2.dp)
                                .size(14.dp),
                        )
                    }
                }
            }
        }

        // Breadcrumb bar
        if (activeTab != null) {
            val segments = remember(activeTab.relativePath) { activeTab.relativePath.split('/') }
            LazyRow(
                state = breadcrumbState,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .fadingEdges(state = breadcrumbState, orientation = Orientation.Horizontal)
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(segments.indices.toList(), key = { "bc_$it" }) { idx ->
                    Text(
                        text = if (idx < segments.lastIndex) "${segments[idx]} ›" else segments[idx],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == segments.lastIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        // Collapsible Search Bar
        if (showSearchBar && activeTab != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudioTextField(
                    value = searchQuery,
                    onValueChange = { q ->
                        searchQuery = q
                        val ed = editorRef ?: return@StudioTextField
                        if (q.isBlank()) {
                            ed.searcher.stopSearch()
                        } else {
                            ed.searcher.search(q, EditorSearcher.SearchOptions(true, false))
                        }
                    },
                    placeholder = "Find in file...",
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(end = 4.dp),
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
            }
        }

        // Full-viewport edge-to-edge Sora Editor (zero 80dp clipping!)
        if (activeTab != null) {
            SoraEditorView(
                filePath = activeTab.relativePath,
                initialText = activeTab.content,
                fontSizeSp = settings.editorFontSizeSp.toFloat(),
                wordWrap = settings.wordWrap,
                isDarkTheme = isDark,
                onTextChanged = { updated -> onTextChanged(activeTab.relativePath, updated) },
                onEditorReady = { editorRef = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                StudioPillButton(
                    text = "Open File Tree",
                    icon = Icons.Rounded.Menu,
                    onClick = onOpenDrawer,
                )
            }
        }

        // Collapsible Problems Panel
        if (showProblems) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                StudioSectionHeader(
                    title = "Problems (${uiState.diagnostics.size})",
                    outerMargin = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                )
                if (uiState.diagnostics.isEmpty()) {
                    Text(
                        text = "No syntax or build problems.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                } else {
                    LazyColumn(
                        state = problemsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .fadingEdges(state = problemsListState, orientation = Orientation.Vertical),
                    ) {
                        items(uiState.diagnostics, key = { it.id }) { diag ->
                            StudioListItemRow(
                                title = "${File(diag.relativePath).name}:${diag.line}:${diag.column}",
                                subtitle = diag.message,
                                leadingIcon = Icons.Rounded.ErrorOutline,
                                iconTint = MaterialTheme.colorScheme.error,
                                onClick = {
                                    onJumpToDiagnostic(diag)
                                    showProblems = false
                                },
                            )
                        }
                    }
                }
            }
        }

        // Interactive Symbol Bar wired directly to Sora Editor
        LazyRow(
            state = symbolRowState,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .fadingEdges(state = symbolRowState, orientation = Orientation.Horizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(symbols, key = { "sym_$it" }) { sym ->
                StudioChoiceChip(
                    label = if (sym == "    ") "Tab" else sym,
                    selected = false,
                    onClick = {
                        editorRef?.insertText(sym, sym.length)
                    },
                    outerMargin = PaddingValues(horizontal = 3.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
fun FileTreeDrawerContent(
    project: ProjectEntity?,
    nodes: List<FileTreeNode>,
    activeFilePath: String?,
    onOpenFile: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteNode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var newPathInput by rememberSaveable { mutableStateOf("") }
    var showNewInput by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(300.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(top = 40.dp, bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project?.name ?: "Project Files",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (project != null) {
                    Text(
                        text = project.currentBranch,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (project != null) {
                StudioIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New file or folder",
                    onClick = { showNewInput = !showNewInput },
                )
            }
        }

        if (showNewInput && project != null) {
            StudioTextField(
                value = newPathInput,
                onValueChange = { newPathInput = it },
                placeholder = "e.g. app/src/main/java/Utils.kt",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioPillButton(
                    text = "File",
                    icon = Icons.Rounded.Description,
                    enabled = newPathInput.isNotBlank(),
                    onClick = {
                        onCreateFile(newPathInput)
                        newPathInput = ""
                        showNewInput = false
                    },
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
                StudioPillButton(
                    text = "Folder",
                    icon = Icons.Rounded.CreateNewFolder,
                    enabled = newPathInput.isNotBlank(),
                    onClick = {
                        onCreateFolder(newPathInput)
                        newPathInput = ""
                        showNewInput = false
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .fadingEdges(state = listState, orientation = Orientation.Vertical),
        ) {
            items(nodes, key = { it.relativePath }) { node ->
                val isSelected = node.relativePath == activeFilePath
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = (8 + (node.depth.coerceAtMost(5) * 12)).dp,
                            end = 8.dp,
                            top = 2.dp,
                            bottom = 2.dp,
                        )
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        )
                        .clickable {
                            if (!node.isDirectory) onOpenFile(node.relativePath)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (node.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (node.isDirectory) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!node.isDirectory) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete file",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onDeleteNode(node.relativePath) }
                                .padding(4.dp)
                                .size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
