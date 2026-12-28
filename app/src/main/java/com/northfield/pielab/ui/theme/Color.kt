package com.northfield.pielab.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightBackground = Color(0xFFFFF9F2)
val LightSurfaceLow = Color(0xFFFAF2E8)
val LightSurfaceContainer = Color(0xFFF4E9DC)
val LightSurfaceHigh = Color(0xFFEDE0CF)
val LightOnSurface = Color(0xFF1E1713)
val LightOnSurfaceVariant = Color(0xFF574B43)
val LightPrimary = Color(0xFFB5321A)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFDE4DF)
val LightOnPrimaryContainer = Color(0xFF5E1609)
val LightSecondary = Color(0xFF255B43)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD8F0E3)
val LightOnSecondaryContainer = Color(0xFF0D3824)
val LightTertiary = Color(0xFF8A4C00)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFE8CC)
val LightOnTertiaryContainer = Color(0xFF422100)
val LightOutline = Color(0xFF85756B)
val LightOutlineVariant = Color(0xFFDED1C3)
val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)

val DarkBackground = Color(0xFF161210)
val DarkSurfaceLow = Color(0xFF1F1A17)
val DarkSurfaceContainer = Color(0xFF27201D)
val DarkSurfaceHigh = Color(0xFF322925)
val DarkOnSurface = Color(0xFFF5ECE4)
val DarkOnSurfaceVariant = Color(0xFFD1C3B7)
val DarkPrimary = Color(0xFFFF8A72)
val DarkOnPrimary = Color(0xFF4A0D04)
val DarkPrimaryContainer = Color(0xFF8F2310)
val DarkOnPrimaryContainer = Color(0xFFFFDAD3)
val DarkSecondary = Color(0xFF74C69D)
val DarkOnSecondary = Color(0xFF092D1D)
val DarkSecondaryContainer = Color(0xFF1B4332)
val DarkOnSecondaryContainer = Color(0xFFB7E4C7)
val DarkTertiary = Color(0xFFF3B366)
val DarkOnTertiary = Color(0xFF422100)
val DarkTertiaryContainer = Color(0xFF6E3B00)
val DarkOnTertiaryContainer = Color(0xFFFFE8CC)
val DarkOutline = Color(0xFF9E8E83)
val DarkOutlineVariant = Color(0xFF463B34)
val DarkError = Color(0xFFF2B8B5)
val DarkOnError = Color(0xFF601410)

val PieLabLightColors =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        onPrimaryContainer = LightOnPrimaryContainer,
        secondary = LightSecondary,
        onSecondary = LightOnSecondary,
        secondaryContainer = LightSecondaryContainer,
        onSecondaryContainer = LightOnSecondaryContainer,
        tertiary = LightTertiary,
        onTertiary = LightOnTertiary,
        tertiaryContainer = LightTertiaryContainer,
        onTertiaryContainer = LightOnTertiaryContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightBackground,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceContainer,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = LightSurfaceLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = Color(0xFFE5D5C1),
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        error = LightError,
        onError = LightOnError,
    )

val PieLabDarkColors =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkOnPrimaryContainer,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = DarkOnTertiaryContainer,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkBackground,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceContainer,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF110E0C),
        surfaceContainerLow = DarkSurfaceLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = Color(0xFF3E332E),
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        error = DarkError,
        onError = DarkOnError,
    )
