package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontOption
import com.example.data.local.AppThemePreset

private val ClassicLightScheme = lightColorScheme(
    primary = Color(0xFF1B214A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E5F3),
    onPrimaryContainer = Color(0xFF131838),
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = Color(0xFFE59B1A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDF0CE),
    onTertiaryContainer = Color(0xFF422C00),
    background = ParchmentBackground,
    onBackground = InkPrimary,
    surface = Color.White,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFF3ECE0),
    onSurfaceVariant = InkSecondary,
    outline = Color(0xFFE4DAC8),
    outlineVariant = Color(0xFFEDE5D6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFDF8),
    surfaceContainer = Color(0xFFF6F0E6),
    surfaceContainerHigh = Color(0xFFEEE6D8),
    surfaceContainerHighest = Color(0xFFE5DCCB),
)

private val SepiaLightScheme = lightColorScheme(
    primary = Color(0xFF4E2F1E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DAC5),
    onPrimaryContainer = Color(0xFF2F1A0F),
    secondary = Color(0xFF6B5335),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DCC9),
    onSecondaryContainer = Color(0xFF2C2111),
    tertiary = Color(0xFFC98014),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF2DEC0),
    onTertiaryContainer = Color(0xFF3E2402),
    background = Color(0xFFF3E7D0),
    onBackground = Color(0xFF2F2217),
    surface = Color(0xFFFAF1DF),
    onSurface = Color(0xFF2F2217),
    surfaceVariant = Color(0xFFE8D8BD),
    onSurfaceVariant = Color(0xFF624D39),
    outline = Color(0xFFD6C2A2),
    outlineVariant = Color(0xFFE3D2B6),
    surfaceContainerLowest = Color(0xFFFDF6E8),
    surfaceContainerLow = Color(0xFFF6ECDA),
    surfaceContainer = Color(0xFFEDE0C8),
    surfaceContainerHigh = Color(0xFFE5D4B7),
    surfaceContainerHighest = Color(0xFFDBC7A6),
)

private val WhiteLightScheme = lightColorScheme(
    primary = Color(0xFF1A1E33),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBECEF),
    onPrimaryContainer = Color(0xFF151828),
    secondary = Color(0xFF3F5165),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6ECF2),
    onSecondaryContainer = Color(0xFF1B2735),
    tertiary = Color(0xFFE59B1A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCEFD2),
    onTertiaryContainer = Color(0xFF422A02),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF161820),
    surface = Color.White,
    onSurface = Color(0xFF161820),
    surfaceVariant = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0xFFDEE2EA),
    outlineVariant = Color(0xFFEBEFF5),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFCFE),
    surfaceContainer = Color(0xFFF4F5F8),
    surfaceContainerHigh = Color(0xFFECEEF3),
    surfaceContainerHighest = Color(0xFFE2E6EE),
)

private val GreenLightScheme = lightColorScheme(
    primary = Color(0xFF1B5E20),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EBD6),
    onPrimaryContainer = Color(0xFF0A320E),
    secondary = Color(0xFF2E6B3E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EBDC),
    onSecondaryContainer = Color(0xFF0D3319),
    tertiary = Color(0xFFE29416),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF9EBD0),
    onTertiaryContainer = Color(0xFF3F2700),
    background = Color(0xFFEFF6EE),
    onBackground = Color(0xFF142416),
    surface = Color(0xFFF8FCF7),
    onSurface = Color(0xFF142416),
    surfaceVariant = Color(0xFFDFEBE0),
    onSurfaceVariant = Color(0xFF465E49),
    outline = Color(0xFFC8DBC9),
    outlineVariant = Color(0xFFD8E7D9),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4FAF3),
    surfaceContainer = Color(0xFFE8F2E7),
    surfaceContainerHigh = Color(0xFFDDEDDC),
    surfaceContainerHighest = Color(0xFFD0E4CE),
)

private val NightDarkScheme = darkColorScheme(
    primary = Color(0xFFF0AC2C),
    onPrimary = Color(0xFF2E1E00),
    primaryContainer = Color(0xFF4A3408),
    onPrimaryContainer = Color(0xFFFFE5B0),
    secondary = Color(0xFF9AC5B3),
    onSecondary = Color(0xFF0A2A20),
    secondaryContainer = Color(0xFF1B3A2F),
    onSecondaryContainer = Color(0xFFCFEFE1),
    tertiary = Color(0xFFF0AC2C),
    onTertiary = Color(0xFF2E1E00),
    tertiaryContainer = Color(0xFF3E2D0F),
    onTertiaryContainer = Color(0xFFFFE6B8),
    background = Color(0xFF121318),
    onBackground = Color(0xFFECEEF2),
    surface = Color(0xFF1B1D24),
    onSurface = Color(0xFFECEEF2),
    surfaceVariant = Color(0xFF262933),
    onSurfaceVariant = Color(0xFFA8AEC0),
    outline = Color(0xFF323644),
    outlineVariant = Color(0xFF272A35),
    surfaceContainerLowest = Color(0xFF0D0E12),
    surfaceContainerLow = Color(0xFF16181E),
    surfaceContainer = Color(0xFF1F222A),
    surfaceContainerHigh = Color(0xFF272B35),
    surfaceContainerHighest = Color(0xFF313542),
)

private val AmoledDarkScheme = darkColorScheme(
    primary = Color(0xFFF0AC2C),
    onPrimary = Color(0xFF2B1C00),
    primaryContainer = Color(0xFF3A2906),
    onPrimaryContainer = Color(0xFFFFE5B0),
    secondary = Color(0xFF8CC4B0),
    onSecondary = Color(0xFF08241C),
    secondaryContainer = Color(0xFF163329),
    onSecondaryContainer = Color(0xFFC8EBD9),
    tertiary = Color(0xFFF0AC2C),
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = Color(0xFF33250B),
    onTertiaryContainer = Color(0xFFFFE5B0),
    background = Color.Black,
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF0D0D0F),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF18181C),
    onSurfaceVariant = Color(0xFFA8A8B2),
    outline = Color(0xFF28282E),
    outlineVariant = Color(0xFF1D1D22),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0C),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF1A1A20),
    surfaceContainerHighest = Color(0xFF23232A),
)

private val BlueNightDarkScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF002436),
    primaryContainer = Color(0xFF0D3A52),
    onPrimaryContainer = Color(0xFFCDEFFF),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF042636),
    secondaryContainer = Color(0xFF10344A),
    onSecondaryContainer = Color(0xFFCDEFFF),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF002436),
    tertiaryContainer = Color(0xFF12364E),
    onTertiaryContainer = Color(0xFFCDEFFF),
    background = Color(0xFF0A1424),
    onBackground = Color(0xFFE6EFFA),
    surface = Color(0xFF122036),
    onSurface = Color(0xFFE6EFFA),
    surfaceVariant = Color(0xFF1B2D4A),
    onSurfaceVariant = Color(0xFF9EB4D1),
    outline = Color(0xFF253C5F),
    outlineVariant = Color(0xFF1D304D),
    surfaceContainerLowest = Color(0xFF070E1A),
    surfaceContainerLow = Color(0xFF0E1A2C),
    surfaceContainer = Color(0xFF15253E),
    surfaceContainerHigh = Color(0xFF1C304E),
    surfaceContainerHighest = Color(0xFF243B5E),
)

fun AppThemePreset.toColorScheme(): ColorScheme = when (this) {
    AppThemePreset.CLASSIC -> ClassicLightScheme
    AppThemePreset.SEPIA -> SepiaLightScheme
    AppThemePreset.NIGHT -> NightDarkScheme
    AppThemePreset.WHITE -> WhiteLightScheme
    AppThemePreset.GREEN -> GreenLightScheme
    AppThemePreset.AMOLED -> AmoledDarkScheme
    AppThemePreset.BLUE_NIGHT -> BlueNightDarkScheme
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AdhyayTheme(
    themePreset: AppThemePreset = AppThemePreset.CLASSIC,
    fontOption: AppFontOption = AppFontOption.HIND_SILIGURI,
    fontSizeSp: Int = 18,
    content: @Composable () -> Unit,
) {
    val colorScheme = themePreset.toColorScheme()
    val typography = remember(fontOption, fontSizeSp) {
        buildAppTypography(fontOption = fontOption, baseFontSizeSp = fontSizeSp)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = AppShapes,
        content = content,
    )
}
