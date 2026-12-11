package com.studiodroid.ide.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable fading edge modifier for LazyColumn and LazyRow.
 * Reads scroll state strictly in the draw phase to avoid recomposition during scroll.
 */
fun Modifier.fadingEdges(
    state: LazyListState,
    orientation: Orientation = Orientation.Vertical,
    fadeLength: Dp = 24.dp,
): Modifier = fadingEdges(
    orientation = orientation,
    fadeLength = fadeLength,
    showStartFade = { state.canScrollBackward },
    showEndFade = { state.canScrollForward },
)

/**
 * Reusable fading edge modifier for verticalScroll or horizontalScroll containers.
 * Reads scroll state strictly in the draw phase to avoid recomposition during scroll.
 */
fun Modifier.fadingEdges(
    state: ScrollState,
    orientation: Orientation = Orientation.Vertical,
    fadeLength: Dp = 24.dp,
): Modifier = fadingEdges(
    orientation = orientation,
    fadeLength = fadeLength,
    showStartFade = { state.canScrollBackward },
    showEndFade = { state.canScrollForward },
)

/**
 * Single-pass 2D fading edge modifier for containers scrolling on both axes.
 * Uses a single Offscreen compositing layer to avoid extra GPU overdraw.
 */
fun Modifier.fadingEdges(
    verticalState: ScrollState,
    horizontalState: ScrollState,
    fadeLength: Dp = 24.dp,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()

        val fadePx = fadeLength.toPx()
        if (fadePx <= 0f || size.width <= 0f || size.height <= 0f) return@drawWithContent

        if (verticalState.canScrollBackward || verticalState.canScrollForward) {
            val vFraction = (fadePx / size.height).coerceIn(0.01f, 0.45f)
            val topColor = if (verticalState.canScrollBackward) Color.Transparent else Color.Black
            val bottomColor = if (verticalState.canScrollForward) Color.Transparent else Color.Black
            drawRect(
                brush = Brush.verticalGradient(
                    0f to topColor,
                    vFraction to Color.Black,
                    (1f - vFraction) to Color.Black,
                    1f to bottomColor,
                ),
                blendMode = BlendMode.DstIn,
            )
        }

        if (horizontalState.canScrollBackward || horizontalState.canScrollForward) {
            val hFraction = (fadePx / size.width).coerceIn(0.01f, 0.45f)
            val startColor = if (horizontalState.canScrollBackward) Color.Transparent else Color.Black
            val endColor = if (horizontalState.canScrollForward) Color.Transparent else Color.Black
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to startColor,
                    hFraction to Color.Black,
                    (1f - hFraction) to Color.Black,
                    1f to endColor,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/**
 * Core offscreen DstIn fading-edge mask modifier.
 */
fun Modifier.fadingEdges(
    orientation: Orientation = Orientation.Vertical,
    fadeLength: Dp = 24.dp,
    showStartFade: () -> Boolean = { true },
    showEndFade: () -> Boolean = { true },
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()

        val fadePx = fadeLength.toPx()
        if (fadePx <= 0f) return@drawWithContent

        val axisSize = when (orientation) {
            Orientation.Vertical -> size.height
            Orientation.Horizontal -> size.width
        }
        if (axisSize <= 0f) return@drawWithContent

        val startActive = showStartFade()
        val endActive = showEndFade()
        if (!startActive && !endActive) return@drawWithContent

        val fraction = (fadePx / axisSize).coerceIn(0.01f, 0.45f)
        val startColor = if (startActive) Color.Transparent else Color.Black
        val endColor = if (endActive) Color.Transparent else Color.Black

        val brush = when (orientation) {
            Orientation.Vertical -> Brush.verticalGradient(
                0f to startColor,
                fraction to Color.Black,
                (1f - fraction) to Color.Black,
                1f to endColor,
            )
            Orientation.Horizontal -> Brush.horizontalGradient(
                0f to startColor,
                fraction to Color.Black,
                (1f - fraction) to Color.Black,
                1f to endColor,
            )
        }

        drawRect(
            brush = brush,
            blendMode = BlendMode.DstIn,
        )
    }
