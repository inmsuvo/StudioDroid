package com.studiodroid.ide.editor

import android.view.ViewGroup
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.langs.java.JavaLanguage
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

private class EditorHostTag(
    var filePath: String,
    var suppressChangeEvent: Boolean = false,
)

/**
 * Full-bleed, focusable Sora Editor Composable synchronized with Material 3 tonal colors.
 * Reports cursor line/column via SelectionChangeEvent and enables native View fading edges.
 */
@Composable
fun SoraEditorView(
    filePath: String,
    initialText: String,
    fontSizeSp: Float,
    wordWrap: Boolean,
    isDarkTheme: Boolean,
    onTextChanged: (String) -> Unit,
    onCursorChanged: (line: Int, column: Int) -> Unit,
    onEditorReady: (CodeEditor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val latestOnTextChanged by rememberUpdatedState(onTextChanged)
    val latestOnCursorChanged by rememberUpdatedState(onCursorChanged)
    val latestOnEditorReady by rememberUpdatedState(onEditorReady)

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            CodeEditor(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                isFocusable = true
                isFocusableInTouchMode = true
                SoraViewDefaults.apply(
                    editor = this,
                    context = ctx,
                    fontSizeSp = fontSizeSp,
                    wordWrap = wordWrap,
                )
                colorScheme.applyToEditor(this, isDarkTheme)
                applyLanguageForPath(filePath)

                val hostTag = EditorHostTag(filePath = filePath, suppressChangeEvent = true)
                tag = hostTag
                setText(initialText)
                hostTag.suppressChangeEvent = false

                subscribeEvent(ContentChangeEvent::class.java) { _, _ ->
                    val currentTag = tag as? EditorHostTag
                    if (currentTag?.suppressChangeEvent != true) {
                        latestOnTextChanged(text.toString())
                    }
                }
                subscribeEvent(SelectionChangeEvent::class.java) { event, _ ->
                    latestOnCursorChanged(event.left.line + 1, event.left.column + 1)
                }
                latestOnEditorReady(this)
            }
        },
        update = { editor ->
            editor.setTextSize(fontSizeSp)
            editor.isWordwrap = wordWrap
            colorScheme.applyToEditor(editor, isDarkTheme)

            val hostTag = editor.tag as? EditorHostTag
            if (hostTag == null || hostTag.filePath != filePath) {
                val updatedTag = hostTag ?: EditorHostTag(filePath = filePath)
                updatedTag.filePath = filePath
                updatedTag.suppressChangeEvent = true
                editor.tag = updatedTag
                editor.applyLanguageForPath(filePath)
                editor.setText(initialText)
                updatedTag.suppressChangeEvent = false
                latestOnCursorChanged(1, 1)
            }
            latestOnEditorReady(editor)
        },
        onRelease = { editor ->
            editor.release()
        },
    )
}

private fun CodeEditor.applyLanguageForPath(path: String) {
    val lower = path.lowercase()
    val lang = when {
        lower.endsWith(".java") ||
            lower.endsWith(".kt") ||
            lower.endsWith(".kts") ||
            lower.endsWith(".gradle") -> JavaLanguage()
        else -> EmptyLanguage()
    }
    setEditorLanguage(lang)
}

private fun ColorScheme.applyToEditor(editor: CodeEditor, isDark: Boolean) {
    val scheme = editor.colorScheme
    scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, surfaceContainerLowest.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, surfaceContainerLow.toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER, onSurfaceVariant.copy(alpha = 0.7f).toArgb())
    scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, primary.toArgb())
    scheme.setColor(EditorColorScheme.TEXT_NORMAL, onSurface.toArgb())
    scheme.setColor(EditorColorScheme.CURRENT_LINE, surfaceContainer.toArgb())
    scheme.setColor(EditorColorScheme.SELECTION_INSERT, primary.toArgb())
    scheme.setColor(EditorColorScheme.SELECTION_HANDLE, primary.toArgb())
    scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, primaryContainer.toArgb())
    scheme.setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, secondaryContainer.toArgb())
    scheme.setColor(EditorColorScheme.PROBLEM_ERROR, error.toArgb())
    scheme.setColor(EditorColorScheme.PROBLEM_WARNING, tertiary.toArgb())

    if (isDark) {
        scheme.setColor(EditorColorScheme.KEYWORD, 0xFFCF8E6D.toInt())
        scheme.setColor(EditorColorScheme.LITERAL, 0xFF6AAB73.toInt())
        scheme.setColor(EditorColorScheme.COMMENT, 0xFF7A7E85.toInt())
        scheme.setColor(EditorColorScheme.FUNCTION_NAME, 0xFF56A8F5.toInt())
        scheme.setColor(EditorColorScheme.ANNOTATION, 0xFFB3AE60.toInt())
        scheme.setColor(EditorColorScheme.OPERATOR, 0xFFBCBEC4.toInt())
    } else {
        scheme.setColor(EditorColorScheme.KEYWORD, 0xFF0033B3.toInt())
        scheme.setColor(EditorColorScheme.LITERAL, 0xFF067D17.toInt())
        scheme.setColor(EditorColorScheme.COMMENT, 0xFF8C8C8C.toInt())
        scheme.setColor(EditorColorScheme.FUNCTION_NAME, 0xFF00627A.toInt())
        scheme.setColor(EditorColorScheme.ANNOTATION, 0xFF9E880D.toInt())
        scheme.setColor(EditorColorScheme.OPERATOR, 0xFF2B2D30.toInt())
    }
}
