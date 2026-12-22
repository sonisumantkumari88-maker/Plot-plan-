package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class PlotPlanAccentTheme(val displayName: String, val requiredTier: String) {
    EMERALD_CYBER("Cyber Emerald", "FREE"),
    AMETHYST_GLOW("Amethyst Glow", "AMETHYST"),
    PLATINUM_ICE("Platinum Ice", "PLATINUM")
}

private val PlotPlanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildColorScheme(accent: PlotPlanAccentTheme) = when (accent) {
    PlotPlanAccentTheme.EMERALD_CYBER -> darkColorScheme(
        primary = EmeraldPrimary,
        onPrimary = ObsidianBg,
        primaryContainer = EmeraldContainer,
        onPrimaryContainer = EmeraldOnContainer,
        secondary = CyanSecondary,
        onSecondary = ObsidianBg,
        secondaryContainer = CyanContainer,
        onSecondaryContainer = CyanOnContainer,
        tertiary = AmethystPrimary,
        onTertiary = ObsidianBg,
        tertiaryContainer = AmethystContainer,
        onTertiaryContainer = AmethystOnContainer,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceHigh,
        surfaceContainerHigh = ObsidianSurfaceHighest,
        outline = ObsidianOutline,
        outlineVariant = ObsidianOutlineSoft,
        error = ErrorRose,
        onError = ObsidianBg,
        errorContainer = ErrorContainer,
        onErrorContainer = Color(0xFFFFE4E6)
    )

    PlotPlanAccentTheme.AMETHYST_GLOW -> darkColorScheme(
        primary = AmethystPrimary,
        onPrimary = ObsidianBg,
        primaryContainer = AmethystContainer,
        onPrimaryContainer = AmethystOnContainer,
        secondary = CyanBright,
        onSecondary = ObsidianBg,
        secondaryContainer = CyanContainer,
        onSecondaryContainer = CyanOnContainer,
        tertiary = EmeraldPrimary,
        onTertiary = ObsidianBg,
        tertiaryContainer = EmeraldContainer,
        onTertiaryContainer = EmeraldOnContainer,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceHigh,
        surfaceContainerHigh = ObsidianSurfaceHighest,
        outline = Color(0xFF3F2B56),
        outlineVariant = Color(0xFF281D38),
        error = ErrorRose,
        onError = ObsidianBg,
        errorContainer = ErrorContainer,
        onErrorContainer = Color(0xFFFFE4E6)
    )

    PlotPlanAccentTheme.PLATINUM_ICE -> darkColorScheme(
        primary = PlatinumPrimary,
        onPrimary = ObsidianBg,
        primaryContainer = PlatinumContainer,
        onPrimaryContainer = PlatinumOnContainer,
        secondary = EmeraldBright,
        onSecondary = ObsidianBg,
        secondaryContainer = EmeraldContainer,
        onSecondaryContainer = EmeraldOnContainer,
        tertiary = AmethystBright,
        onTertiary = ObsidianBg,
        tertiaryContainer = AmethystContainer,
        onTertiaryContainer = AmethystOnContainer,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceHigh,
        surfaceContainerHigh = ObsidianSurfaceHighest,
        outline = Color(0xFF234252),
        outlineVariant = Color(0xFF162C38),
        error = ErrorRose,
        onError = ObsidianBg,
        errorContainer = ErrorContainer,
        onErrorContainer = Color(0xFFFFE4E6)
    )
}

@Composable
fun PlotPlanTheme(
    accentTheme: PlotPlanAccentTheme = PlotPlanAccentTheme.EMERALD_CYBER,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = buildColorScheme(accentTheme),
        typography = PlotPlanTypography,
        shapes = PlotPlanShapes,
        content = content
    )
}
