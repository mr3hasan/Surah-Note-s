package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EditorialLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = AntiqueGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = ParchmentBackground,
    onBackground = InkPrimary,
    surface = ParchmentSurface,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ParchmentBorder,
    outlineVariant = ParchmentSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = Color(0xFFF6F0E6),
    surfaceContainerHigh = ParchmentSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE9DFCE),
)

private val EditorialDarkColorScheme = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = Color(0xFF3B0C06),
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = DarkSage,
    onSecondary = Color(0xFF0A2920),
    secondaryContainer = DarkSageContainer,
    onSecondaryContainer = Color(0xFFC8EBD9),
    tertiary = DarkGold,
    onTertiary = Color(0xFF3A2804),
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = Color(0xFFFFE5B8),
    background = ObsidianBackground,
    onBackground = ChalkPrimary,
    surface = ObsidianSurface,
    onSurface = ChalkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ChalkSecondary,
    outline = ObsidianBorder,
    outlineVariant = ObsidianSurfaceVariant,
    surfaceContainerLowest = Color(0xFF100D0B),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = Color(0xFF251F1A),
    surfaceContainerHigh = ObsidianSurfaceVariant,
    surfaceContainerHighest = Color(0xFF362E27),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AdhyayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) EditorialDarkColorScheme else EditorialLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
