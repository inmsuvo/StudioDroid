package com.studiodroid.ide.editor

import android.content.Context
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import com.studiodroid.ide.R
import io.github.rosemoe.sora.widget.CodeEditor

/**
 * Applies StudioDroid's editor defaults to Sora Editor views:
 * - Native Android View fading edges enabled on both axes.
 * - Pinch-to-zoom (isScalable = true), pinned line numbers, bracket matching, and JetBrains Mono.
 */
object SoraViewDefaults {
    fun apply(
        editor: CodeEditor,
        context: Context,
        fontSizeSp: Float = 13f,
        wordWrap: Boolean = false,
    ) {
        val fadePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            20f,
            context.resources.displayMetrics,
        ).toInt()

        editor.isVerticalFadingEdgeEnabled = true
        editor.isHorizontalFadingEdgeEnabled = true
        editor.setFadingEdgeLength(fadePx)

        ResourcesCompat.getFont(context, R.font.jetbrains_mono_regular)?.let { typeface ->
            editor.setTypefaceText(typeface)
            editor.setTypefaceLineNumber(typeface)
        }

        editor.setTextSize(fontSizeSp)
        editor.isScalable = true
        editor.isWordwrap = wordWrap
        editor.isLineNumberEnabled = true
        editor.setPinLineNumber(true)
        editor.isHighlightCurrentLine = true
        editor.isHighlightBracketPair = true
        editor.isBlockLineEnabled = true
    }
}
