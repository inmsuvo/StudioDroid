package com.studiodroid.ide.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.git.FileTreeNode
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges

private enum class NodeDialogMode {
    NONE,
    NEW_FILE,
    NEW_FOLDER,
    RENAME,
    CONFIRM_DELETE,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkspaceFileTreeDrawer(
    project: ProjectEntity?,
    nodes: List<FileTreeNode>,
    activeFilePath: String?,
    onOpenFile: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameNode: (relativePath: String, newName: String) -> Unit,
    onDuplicateNode: (relativePath: String) -> Unit,
    onDeleteNode: (String) -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    // All folders start collapsed for fast rendering and clean navigation
    val expandedFolders = remember(project?.id) { mutableStateMapOf<String, Boolean>() }

    var dialogMode by rememberSaveable { mutableStateOf(NodeDialogMode.NONE) }
    var dialogParentDir by rememberSaveable { mutableStateOf("") }
    var dialogTargetPath by rememberSaveable { mutableStateOf("") }
    var dialogInput by rememberSaveable { mutableStateOf("") }

    val visibleNodes by remember(nodes) {
        derivedStateOf {
            nodes.filter { node ->
                val lastSlash = node.relativePath.lastIndexOf('/')
                if (lastSlash < 0) {
                    true
                } else {
                    var allExpanded = true
                    var idx = node.relativePath.indexOf('/')
                    while (idx >= 0) {
                        val ancestor = node.relativePath.substring(0, idx)
                        if (expandedFolders[ancestor] != true) {
                            allExpanded = false
                            break
                        }
                        idx = node.relativePath.indexOf('/', idx + 1)
                    }
                    allExpanded
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.82f)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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
                        text = "Long-press any item for actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row {
                StudioIconButton(
                    icon = Icons.Rounded.NoteAdd,
                    contentDescription = "New File in root",
                    enabled = project != null,
                    onClick = {
                        dialogParentDir = ""
                        dialogTargetPath = ""
                        dialogInput = ""
                        dialogMode = NodeDialogMode.NEW_FILE
                    },
                )
                StudioIconButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    contentDescription = "New Folder in root",
                    enabled = project != null,
                    onClick = {
                        dialogParentDir = ""
                        dialogTargetPath = ""
                        dialogInput = ""
                        dialogMode = NodeDialogMode.NEW_FOLDER
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (visibleNodes.isEmpty()) {
            Text(
                text = "No files in this project.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadingEdges(state = listState, orientation = Orientation.Vertical),
            ) {
                items(visibleNodes, key = { it.relativePath }) { node ->
                    val isExpanded = expandedFolders[node.relativePath] == true
                    val isSelected = !node.isDirectory && node.relativePath == activeFilePath
                    var showContextMenu by remember { mutableStateOf(false) }

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent,
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (node.isDirectory) {
                                            expandedFolders[node.relativePath] = !isExpanded
                                        } else {
                                            onOpenFile(node.relativePath)
                                        }
                                    },
                                    onLongClick = { showContextMenu = true },
                                )
                                .padding(
                                    start = (12 + node.depth * 14).dp,
                                    end = 12.dp,
                                    top = 9.dp,
                                    bottom = 9.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (node.isDirectory) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Icon(
                                imageVector = fileNodeIcon(node, isExpanded),
                                contentDescription = null,
                                tint = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    node.isDirectory -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = node.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        DropdownMenu(
                            expanded = showContextMenu,
                            onDismissRequest = { showContextMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            val baseDir = if (node.isDirectory) {
                                node.relativePath
                            } else {
                                node.relativePath.substringBeforeLast('/', "")
                            }

                            DropdownMenuItem(
                                text = { Text("New File") },
                                leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null) },
                                onClick = {
                                    showContextMenu = false
                                    dialogParentDir = baseDir
                                    dialogTargetPath = node.relativePath
                                    dialogInput = ""
                                    dialogMode = NodeDialogMode.NEW_FILE
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("New Folder") },
                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                onClick = {
                                    showContextMenu = false
                                    dialogParentDir = baseDir
                                    dialogTargetPath = node.relativePath
                                    dialogInput = ""
                                    dialogMode = NodeDialogMode.NEW_FOLDER
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                onClick = {
                                    showContextMenu = false
                                    dialogTargetPath = node.relativePath
                                    dialogInput = node.name
                                    dialogMode = NodeDialogMode.RENAME
                                },
                            )
                            if (!node.isDirectory) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null) },
                                    onClick = {
                                        showContextMenu = false
                                        onDuplicateNode(node.relativePath)
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Copy Path") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showContextMenu = false
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("File Path", node.relativePath))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showContextMenu = false
                                    dialogTargetPath = node.relativePath
                                    dialogMode = NodeDialogMode.CONFIRM_DELETE
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (dialogMode == NodeDialogMode.CONFIRM_DELETE) {
        Dialog(onDismissRequest = { dialogMode = NodeDialogMode.NONE }) {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                innerPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Delete '${dialogTargetPath.substringAfterLast('/')}'?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "This removes $dialogTargetPath from your local project copy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioPillButton(
                            text = "Cancel",
                            onClick = { dialogMode = NodeDialogMode.NONE },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                        StudioPillButton(
                            text = "Delete",
                            onClick = {
                                onDeleteNode(dialogTargetPath)
                                dialogMode = NodeDialogMode.NONE
                            },
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                    }
                }
            }
        }
    } else if (dialogMode != NodeDialogMode.NONE) {
        val title = when (dialogMode) {
            NodeDialogMode.NEW_FILE -> "New File"
            NodeDialogMode.NEW_FOLDER -> "New Folder"
            NodeDialogMode.RENAME -> "Rename"
            else -> ""
        }
        val locationLabel = when (dialogMode) {
            NodeDialogMode.NEW_FILE, NodeDialogMode.NEW_FOLDER ->
                "Inside: ${dialogParentDir.ifBlank { "Project root" }}"
            NodeDialogMode.RENAME -> "Renaming: ${dialogTargetPath.substringAfterLast('/')}"
            else -> ""
        }
        val placeholder = when (dialogMode) {
            NodeDialogMode.NEW_FILE -> "File name (e.g. Utils.kt)"
            NodeDialogMode.NEW_FOLDER -> "Folder name (e.g. model)"
            NodeDialogMode.RENAME -> "New name"
            else -> ""
        }
        val confirmText = if (dialogMode == NodeDialogMode.RENAME) "Rename" else "Create"

        Dialog(onDismissRequest = { dialogMode = NodeDialogMode.NONE }) {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                innerPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioTextField(
                        value = dialogInput,
                        onValueChange = { dialogInput = it },
                        placeholder = placeholder,
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioPillButton(
                            text = "Cancel",
                            onClick = { dialogMode = NodeDialogMode.NONE },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                        StudioPillButton(
                            text = confirmText,
                            enabled = dialogInput.trim().isNotBlank(),
                            onClick = {
                                val cleanName = dialogInput.trim().trimStart('/')
                                val fullRelPath = if (dialogParentDir.isBlank()) cleanName else "$dialogParentDir/$cleanName"
                                when (dialogMode) {
                                    NodeDialogMode.NEW_FILE -> {
                                        if (dialogParentDir.isNotBlank()) expandedFolders[dialogParentDir] = true
                                        onCreateFile(fullRelPath)
                                    }
                                    NodeDialogMode.NEW_FOLDER -> {
                                        if (dialogParentDir.isNotBlank()) expandedFolders[dialogParentDir] = true
                                        onCreateFolder(fullRelPath)
                                    }
                                    NodeDialogMode.RENAME -> onRenameNode(dialogTargetPath, cleanName)
                                    else -> Unit
                                }
                                dialogMode = NodeDialogMode.NONE
                            },
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun fileNodeIcon(node: FileTreeNode, isExpanded: Boolean): ImageVector {
    if (node.isDirectory) {
        return if (isExpanded) Icons.Rounded.FolderOpen else Icons.Rounded.Folder
    }
    val lower = node.name.lowercase()
    return when {
        lower.endsWith(".kt") || lower.endsWith(".java") || lower.endsWith(".xml") -> Icons.Rounded.Code
        lower.endsWith(".gradle") || lower.endsWith(".kts") || lower.endsWith(".yml") || lower.endsWith(".yaml") ->
            Icons.Rounded.SettingsApplications
        lower.endsWith(".json") -> Icons.Rounded.DataObject
        else -> Icons.Rounded.Description
    }
}
