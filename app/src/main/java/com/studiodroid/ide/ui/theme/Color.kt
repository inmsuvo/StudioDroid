package com.studiodroid.ide.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback Material 3 tonal schemes for Android 8.0–11 (pre-Material You)
 * or when dynamic color is disabled by the user.
 * Surfaces rely strictly on tonal container stepping rather than borders or shadows.
 */
val StudioDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFC2E7FF),
    onSecondary = Color(0xFF003355),
    secondaryContainer = Color(0xFF004A77),
    onSecondaryContainer = Color(0xFFC2E7FF),
    tertiary = Color(0xFFC4EED0),
    onTertiary = Color(0xFF0A3818),
    tertiaryContainer = Color(0xFF0F5223),
    onTertiaryContainer = Color(0xFFC4EED0),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF0E1117),
    onBackground = Color(0xFFE3E6EE),
    surface = Color(0xFF0E1117),
    onSurface = Color(0xFFE3E6EE),
    surfaceVariant = Color(0xFF1F2633),
    onSurfaceVariant = Color(0xFFB5BECE),
    surfaceDim = Color(0xFF0B0E14),
    surfaceBright = Color(0xFF2B3240),
    surfaceContainerLowest = Color(0xFF090C11),
    surfaceContainerLow = Color(0xFF141923),
    surfaceContainer = Color(0xFF1A202C),
    surfaceContainerHigh = Color(0xFF222A39),
    surfaceContainerHighest = Color(0xFF2C3547),
    outline = Color(0xFF444E61),
    outlineVariant = Color(0xFF2D3545),
    inverseSurface = Color(0xFFE3E6EE),
    inverseOnSurface = Color(0xFF1A202C),
    inversePrimary = Color(0xFF1B6EF3),
)

val StudioLightColorScheme = lightColorScheme(
    primary = Color(0xFF1B5CD6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E4FF),
    onPrimaryContainer = Color(0xFF001A4D),
    secondary = Color(0xFF0061A4),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1E4FF),
    onSecondaryContainer = Color(0xFF001D36),
    tertiary = Color(0xFF146C2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4EED0),
    onTertiaryContainer = Color(0xFF00210B),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF161B24),
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF161B24),
    surfaceVariant = Color(0xFFE1E7F2),
    onSurfaceVariant = Color(0xFF444C5C),
    surfaceDim = Color(0xFFD8DFEC),
    surfaceBright = Color(0xFFFDFEFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF3FA),
    surfaceContainer = Color(0xFFE7EDF6),
    surfaceContainerHigh = Color(0xFFDDE5F2),
    surfaceContainerHighest = Color(0xFFD2DCEE),
    outline = Color(0xFF747D8F),
    outlineVariant = Color(0xFFC2CAD8),
    inverseSurface = Color(0xFF252C38),
    inverseOnSurface = Color(0xFFEFF3FA),
    inversePrimary = Color(0xFFA8C7FA),
)
