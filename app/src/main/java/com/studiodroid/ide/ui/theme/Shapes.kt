package com.studiodroid.ide.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for corner geometry across StudioDroid:
 * - Pills (buttons, chips, text fields, tabs, icon buttons): 80dp pill shape.
 * - Large containers (dialogs, dropdown menus, tonal boxes): 24dp rounded corners.
 * - Bottom sheets: 28dp top corners, 0dp bottom corners.
 */
val StudioCornerRadius = 80.dp

val StudioPillShape: RoundedCornerShape = RoundedCornerShape(StudioCornerRadius)
val StudioContainerShape: RoundedCornerShape = RoundedCornerShape(24.dp)
val StudioSheetShape: RoundedCornerShape = RoundedCornerShape(
    topStart = 28.dp,
    topEnd = 28.dp,
    bottomStart = 0.dp,
    bottomEnd = 0.dp,
)

val StudioShapes = Shapes(
    extraSmall = StudioPillShape,
    small = StudioPillShape,
    medium = StudioContainerShape,
    large = StudioPillShape,
    extraLarge = StudioSheetShape,
)
