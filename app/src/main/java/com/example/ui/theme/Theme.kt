package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalThemeAccent = staticCompositionLocalOf { ThemeAccent.VIOLET }

val NexVerseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun NexVerseTheme(
    accent: ThemeAccent = ThemeAccent.VIOLET,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accent.primary,
        onPrimary = NexTextPrimary,
        primaryContainer = NexElevatedSurface,
        onPrimaryContainer = NexElectricViolet,
        secondary = accent.secondary,
        onSecondary = NexObsidian,
        secondaryContainer = ColorTokens.CyanContainer,
        onSecondaryContainer = NexCyanBright,
        tertiary = NexElectricViolet,
        onTertiary = NexObsidian,
        background = NexObsidian,
        onBackground = NexTextPrimary,
        surface = NexDeepSpace,
        onSurface = NexTextPrimary,
        surfaceVariant = NexCardSurface,
        onSurfaceVariant = NexTextSecondary,
        outline = NexBorderSubtle,
        outlineVariant = NexBorderSubtle,
        error = NexError,
        onError = NexTextPrimary
    )

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalThemeAccent provides accent
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = NexVerseShapes,
            content = content
        )
    }
}

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0E2936)
}
