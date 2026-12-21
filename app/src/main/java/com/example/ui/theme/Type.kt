package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppFontOption

val HindSiliguriFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
    Font(R.font.hind_siliguri, FontWeight.Medium),
    Font(R.font.hind_siliguri, FontWeight.SemiBold),
    Font(R.font.hind_siliguri, FontWeight.Bold),
)

val NotoSerifBengaliFamily = FontFamily(
    Font(R.font.noto_serif_bengali, FontWeight.Normal),
    Font(R.font.noto_serif_bengali, FontWeight.Medium),
    Font(R.font.noto_serif_bengali, FontWeight.SemiBold),
    Font(R.font.noto_serif_bengali, FontWeight.Bold),
)

val TiroBanglaFamily = FontFamily(
    Font(R.font.tiro_bangla, FontWeight.Normal),
    Font(R.font.tiro_bangla, FontWeight.Medium),
    Font(R.font.tiro_bangla, FontWeight.SemiBold),
    Font(R.font.tiro_bangla, FontWeight.Bold),
)

fun AppFontOption.toFontFamily(): FontFamily = when (this) {
    AppFontOption.HIND_SILIGURI -> HindSiliguriFamily
    AppFontOption.NOTO_SERIF_BENGALI -> NotoSerifBengaliFamily
    AppFontOption.TIRO_BANGLA -> TiroBanglaFamily
}

fun buildAppTypography(
    fontOption: AppFontOption = AppFontOption.HIND_SILIGURI,
    baseFontSizeSp: Int = 18,
): Typography {
    val bodyFamily = fontOption.toFontFamily()
    val headingFamily = when (fontOption) {
        AppFontOption.HIND_SILIGURI -> NotoSerifBengaliFamily
        AppFontOption.NOTO_SERIF_BENGALI -> NotoSerifBengaliFamily
        AppFontOption.TIRO_BANGLA -> TiroBanglaFamily
    }
    // Scale relative to 16sp baseline (18sp default matches crisp Bengali reading legibility)
    val delta = (baseFontSizeSp.coerceIn(13, 24) - 16) * 0.45f
    fun sz(base: Float) = (base + delta).sp
    fun lh(base: Float) = (base + delta * 1.35f).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(30f),
            lineHeight = lh(38f),
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(24f),
            lineHeight = lh(32f),
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(20f),
            lineHeight = lh(28f),
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(18f),
            lineHeight = lh(25f),
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(16f),
            lineHeight = lh(22f),
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = sz(14f),
            lineHeight = lh(20f),
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = baseFontSizeSp.coerceIn(13, 24).sp,
            lineHeight = (baseFontSizeSp.coerceIn(13, 24) * 1.5f).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = sz(14f),
            lineHeight = lh(20f),
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = sz(12f),
            lineHeight = lh(16f),
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(14f),
            lineHeight = lh(20f),
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = sz(12f),
            lineHeight = lh(16f),
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = sz(11f),
            lineHeight = lh(14f),
        ),
    )
}

val AppTypography = buildAppTypography()
