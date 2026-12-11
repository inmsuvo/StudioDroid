package com.studiodroid.ide.ui.screens

import android.os.Build
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import com.studiodroid.ide.github.GitHubUser
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioIconButton
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioToggleRow
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges

@Composable
fun SettingsScreen(
    user: GitHubUser?,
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
                title = user?.let { it.name ?: "@${it.login}" } ?: "Not signed in",
                subtitle = user?.let { "Connected as @${it.login} • Tap to manage" }
                    ?: "Tap to sign in via Device Flow or Personal Access Token",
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
                innerPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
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
                subtitle = "Wrap long lines inside Sora Editor.",
                checked = settings.wordWrap,
                onCheckedChange = onWordWrapChange,
                leadingIcon = Icons.Rounded.WrapText,
            )
        }
        item(key = "autosave") {
            StudioToggleRow(
                title = "Local Autosave",
                subtitle = "Save edits locally after typing pauses (never pushes).",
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
