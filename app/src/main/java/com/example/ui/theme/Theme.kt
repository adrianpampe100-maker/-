package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ListColorKey
import com.example.data.model.PriorityLevel

@Immutable
data class PriorityVisual(
    val accent: Color,
    val container: Color,
    val border: Color,
    val onAccent: Color = Color.White,
)

@Immutable
data class PriorityPalette(
    val critical: PriorityVisual,
    val high: PriorityVisual,
    val medium: PriorityVisual,
    val low: PriorityVisual,
) {
    fun forLevel(level: PriorityLevel): PriorityVisual = when (level) {
        PriorityLevel.CRITICAL -> critical
        PriorityLevel.HIGH -> high
        PriorityLevel.MEDIUM -> medium
        PriorityLevel.LOW -> low
    }
}

private val LightPriorityPalette = PriorityPalette(
    critical = PriorityVisual(
        accent = PriorityCriticalAccentLight,
        container = PriorityCriticalContainerLight,
        border = PriorityCriticalBorderLight,
    ),
    high = PriorityVisual(
        accent = PriorityHighAccentLight,
        container = PriorityHighContainerLight,
        border = PriorityHighBorderLight,
    ),
    medium = PriorityVisual(
        accent = PriorityMediumAccentLight,
        container = PriorityMediumContainerLight,
        border = PriorityMediumBorderLight,
    ),
    low = PriorityVisual(
        accent = PriorityLowAccentLight,
        container = PriorityLowContainerLight,
        border = PriorityLowBorderLight,
    ),
)

private val DarkPriorityPalette = PriorityPalette(
    critical = PriorityVisual(
        accent = PriorityCriticalAccentDark,
        container = PriorityCriticalContainerDark,
        border = PriorityCriticalBorderDark,
        onAccent = Color(0xFF2B0712),
    ),
    high = PriorityVisual(
        accent = PriorityHighAccentDark,
        container = PriorityHighContainerDark,
        border = PriorityHighBorderDark,
        onAccent = Color(0xFF2B1B03),
    ),
    medium = PriorityVisual(
        accent = PriorityMediumAccentDark,
        container = PriorityMediumContainerDark,
        border = PriorityMediumBorderDark,
        onAccent = Color(0xFF071B36),
    ),
    low = PriorityVisual(
        accent = PriorityLowAccentDark,
        container = PriorityLowContainerDark,
        border = PriorityLowBorderDark,
        onAccent = Color(0xFF042218),
    ),
)

val LocalPriorityPalette = staticCompositionLocalOf { LightPriorityPalette }

fun ListColorKey.toAccentColor(): Color = when (this) {
    ListColorKey.CORAL -> TagCoral
    ListColorKey.AMBER -> TagAmber
    ListColorKey.EMERALD -> TagEmerald
    ListColorKey.AZURE -> TagAzure
    ListColorKey.VIOLET -> TagViolet
    ListColorKey.ROSE -> TagRose
}

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = IndigoOnPrimaryLight,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = IndigoOnContainerLight,
    secondary = WarmAmberSecondaryLight,
    secondaryContainer = WarmAmberContainerLight,
    tertiary = RoseTertiaryLight,
    tertiaryContainer = RoseContainerLight,
    background = PaperBackgroundLight,
    onBackground = InkOnSurfaceLight,
    surface = PaperSurfaceLight,
    onSurface = InkOnSurfaceLight,
    surfaceVariant = PaperSurfaceVariantLight,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineSubtleLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = IndigoOnPrimaryDark,
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = IndigoOnContainerDark,
    secondary = WarmAmberSecondaryDark,
    secondaryContainer = WarmAmberContainerDark,
    tertiary = RoseTertiaryDark,
    tertiaryContainer = RoseContainerDark,
    background = SlateBackgroundDark,
    onBackground = InkOnSurfaceDark,
    surface = SlateSurfaceDark,
    onSurface = InkOnSurfaceDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineSubtleDark,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NapomniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val priorityPalette = if (darkTheme) DarkPriorityPalette else LightPriorityPalette

    CompositionLocalProvider(LocalPriorityPalette provides priorityPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
