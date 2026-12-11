package com.studiodroid.ide.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for corner geometry across StudioDroid.
 * Every rounded surface in the application uses this exact 80dp radius.
 */
val StudioCornerRadius = 80.dp

val StudioPillShape: RoundedCornerShape = RoundedCornerShape(StudioCornerRadius)

val StudioShapes = Shapes(
    extraSmall = StudioPillShape,
    small = StudioPillShape,
    medium = StudioPillShape,
    large = StudioPillShape,
    extraLarge = StudioPillShape,
)
