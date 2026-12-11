package com.studiodroid.ide.ui.screens

import android.os.Build
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioToggleRow
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle

@Composable
fun ProjectsShellScreen(
    projects: List<ProjectEntity>,
    onOpenLogin: () -> Unit,
    onOpenEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        item(key = "hero") {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                innerPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cloud-Built Android IDE",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1 project = 1 GitHub repository. Edit locally with Sora Editor, push via Git Data API, and build APKs on GitHub Actions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        StudioPillButton(
                            text = "Sign in with GitHub",
                            icon = Icons.Rounded.AccountCircle,
                            onClick = onOpenLogin,
                            outerMargin = PaddingValues(end = 8.dp, top = 4.dp, bottom = 4.dp),
                        )
                        StudioPillButton(
                            text = "Editor Shell",
                            icon = Icons.Rounded.Code,
                            onClick = onOpenEditor,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            outerMargin = PaddingValues(top = 4.dp, bottom = 4.dp),
                        )
                    }
                }
            }
        }

        item(key = "section_projects") {
            StudioSectionHeader(title = "Local Projects (${projects.size})")
        }

        if (projects.isEmpty()) {
            item(key = "empty_projects") {
                StudioListItemRow(
                    title = "No repositories cloned yet",
                    subtitle = "GitHub OAuth Device Flow (Step 2) and project creation/clone (Step 3) will populate this workspace.",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        } else {
            items(projects, key = { it.id }) { project ->
                StudioListItemRow(
                    title = project.name,
                    subtitle = "${project.owner}/${project.repoName} • ${project.currentBranch}",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    onClick = onOpenEditor,
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun EditorShellScreen(
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val tabState = rememberLazyListState()
    val symbolState = rememberLazyListState()
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val codeStyle = LocalCodeTextStyle.current.copy(fontSize = settings.editorFontSizeSp.sp)

    val sampleTabs = listOf("MainActivity.kt", "Theme.kt", "build.gradle.kts", "build.yml")
    val symbols = listOf("{", "}", "(", ")", "[", "]", ";", "\"", "<", ">", "/", "->", "Tab")

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            state = tabState,
            modifier = Modifier
                .fillMaxWidth()
                .fadingEdges(state = tabState, orientation = Orientation.Horizontal),
        ) {
            items(sampleTabs, key = { it }) { fileName ->
                StudioChoiceChip(
                    label = fileName,
                    selected = fileName == "MainActivity.kt",
                    onClick = {},
                    outerMargin = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }

        StudioTonalBox(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            innerPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            val codeModifier = if (settings.wordWrap) {
                Modifier
                    .fillMaxSize()
                    .fadingEdges(state = verticalScroll, orientation = Orientation.Vertical)
                    .verticalScroll(verticalScroll)
            } else {
                Modifier
                    .fillMaxSize()
                    .fadingEdges(verticalState = verticalScroll, horizontalState = horizontalScroll)
                    .verticalScroll(verticalScroll)
                    .horizontalScroll(horizontalScroll)
            }

            Text(
                text = """
                    // Step 1 UI & Typography Preview (JetBrains Mono ${settings.editorFontSizeSp}sp)
                    // Step 4 will mount Sora Editor via AndroidView with live tree-sitter & TextMate.
                    package com.example.myapp

                    import androidx.compose.material3.Text
                    import androidx.compose.runtime.Composable

                    @Composable
                    fun Greeting(name: String) {
                        Text(text = "Hello from StudioDroid, ${'$'}name!")
                    }
                """.trimIndent(),
                style = codeStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = codeModifier,
            )
        }

        LazyRow(
            state = symbolState,
            modifier = Modifier
                .fillMaxWidth()
                .fadingEdges(state = symbolState, orientation = Orientation.Horizontal),
        ) {
            items(symbols, key = { it }) { symbol ->
                StudioChoiceChip(
                    label = symbol,
                    selected = false,
                    onClick = {},
                    outerMargin = PaddingValues(horizontal = 3.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun GitShellScreen(modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        item(key = "git_header") {
            StudioSectionHeader(title = "Source Control (Git Data API)")
        }
        item(key = "git_changes") {
            StudioListItemRow(
                title = "Working Copy Changes",
                subtitle = "Detects modified, added, and deleted files against the base SHA map (Step 5).",
                leadingIcon = Icons.Rounded.AccountTree,
            )
        }
        item(key = "git_push") {
            StudioListItemRow(
                title = "Single-Commit Push",
                subtitle = "Creates blobs, tree, commit, and updates branch ref without force-pushing.",
                leadingIcon = Icons.Rounded.CloudUpload,
            )
        }
        item(key = "git_pull") {
            StudioListItemRow(
                title = "Pull & Conflict Resolution",
                subtitle = "Merges non-conflicting files automatically and highlights conflicts when remote head moves.",
                leadingIcon = Icons.Rounded.CloudDownload,
            )
        }
        item(key = "git_history") {
            StudioListItemRow(
                title = "Branches & Commit History",
                subtitle = "Switch branches, create new branches, and browse commit history.",
                leadingIcon = Icons.Rounded.History,
            )
        }
    }
}

@Composable
fun BuildShellScreen(modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        item(key = "build_header") {
            StudioSectionHeader(title = "GitHub Actions Cloud Builds")
        }
        item(key = "build_trigger") {
            StudioListItemRow(
                title = "Trigger Workflow Dispatch",
                subtitle = "Prompts to push unpushed changes before running assembleDebug on GitHub Actions (Step 6).",
                leadingIcon = Icons.Rounded.PlayArrow,
            )
        }
        item(key = "build_logs") {
            StudioListItemRow(
                title = "Colorized Logs & Compiler Diagnostics",
                subtitle = "Parses javac, kotlinc, and aapt2 errors into file:line:col editor markers.",
                leadingIcon = Icons.Rounded.Terminal,
            )
        }
        item(key = "build_apk") {
            StudioListItemRow(
                title = "APK Artifact Download & Install",
                subtitle = "Extracts debug APK from workflow artifacts and installs via FileProvider.",
                leadingIcon = Icons.Rounded.CloudDownload,
            )
        }
    }
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onAutosaveChange: (Boolean) -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val themeRowState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = listState, orientation = Orientation.Vertical),
    ) {
        item(key = "account_header") {
            StudioSectionHeader(title = "GitHub Account")
        }
        item(key = "account_row") {
            StudioListItemRow(
                title = "Not signed in",
                subtitle = "Tap to connect with GitHub OAuth Device Flow (Step 2).",
                leadingIcon = Icons.Rounded.AccountCircle,
                onClick = onOpenLogin,
            )
        }

        item(key = "appearance_header") {
            StudioSectionHeader(title = "Appearance")
        }
        item(key = "theme_picker") {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                innerPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Theme Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        state = themeRowState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadingEdges(state = themeRowState, orientation = Orientation.Horizontal),
                    ) {
                        items(ThemeMode.entries, key = { it.name }) { mode ->
                            StudioChoiceChip(
                                label = mode.label,
                                selected = settings.themeMode == mode,
                                icon = Icons.Rounded.DarkMode,
                                onClick = { onThemeModeChange(mode) },
                            )
                        }
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item(key = "dynamic_color") {
                StudioToggleRow(
                    title = "Dynamic Color (Material You)",
                    subtitle = "Match surfaces and accents to your device wallpaper.",
                    checked = settings.dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    leadingIcon = Icons.Rounded.Palette,
                )
            }
        }

        item(key = "editor_header") {
            StudioSectionHeader(title = "Editor Defaults")
        }
        item(key = "font_size") {
            StudioListItemRow(
                title = "Code Font Size",
                subtitle = "JetBrains Mono • ${settings.editorFontSizeSp} sp",
                leadingIcon = Icons.Rounded.FormatSize,
                trailingContent = {
                    StudioIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Decrease font size",
                        enabled = settings.editorFontSizeSp > 10,
                        onClick = { onFontSizeChange(settings.editorFontSizeSp - 1) },
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase font size",
                        enabled = settings.editorFontSizeSp < 24,
                        onClick = { onFontSizeChange(settings.editorFontSizeSp + 1) },
                    )
                },
            )
        }
        item(key = "word_wrap") {
            StudioToggleRow(
                title = "Word Wrap",
                subtitle = "Wrap long lines inside the code editor viewport.",
                checked = settings.wordWrap,
                onCheckedChange = onWordWrapChange,
                leadingIcon = Icons.Rounded.WrapText,
            )
        }
        item(key = "autosave") {
            StudioToggleRow(
                title = "Local Autosave",
                subtitle = "Automatically save edits to local app storage (never pushes).",
                checked = settings.autosaveEnabled,
                onCheckedChange = onAutosaveChange,
                leadingIcon = Icons.Rounded.Save,
            )
        }

        item(key = "settings_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun LoginShellScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = scrollState, orientation = Orientation.Vertical)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.Center,
    ) {
        StudioTonalBox(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            innerPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "GitHub Device Flow",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Step 2 will connect OAuth Device Flow (repo, workflow scopes) with Android Keystore token encryption and one-tap code copy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))
                StudioPillButton(
                    text = "Back to Workspace",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBack,
                    outerMargin = PaddingValues(0.dp),
                )
            }
        }
    }
}
