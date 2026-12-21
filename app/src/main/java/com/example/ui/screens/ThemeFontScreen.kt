package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppFontOption
import com.example.data.local.AppThemePreset
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.LibraryViewModel
import com.example.util.toBengaliDigits
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ThemePreviewSpec(
    val preset: AppThemePreset,
    val bg: Color,
    val topBar: Color,
    val card: Color,
    val textLine: Color,
    val accentDot: Color,
    val outerBorder: Color,
)

private val THEME_PREVIEWS = listOf(
    ThemePreviewSpec(
        preset = AppThemePreset.CLASSIC,
        bg = Color(0xFFF6F1E7),
        topBar = Color(0xFF1A2150),
        card = Color.White,
        textLine = Color(0xFF1A2150),
        accentDot = Color(0xFFE9A61A),
        outerBorder = Color(0xFFE4DAC8),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.SEPIA,
        bg = Color(0xFFEDE0C7),
        topBar = Color(0xFF4B2D1D),
        card = Color(0xFFF8EED9),
        textLine = Color(0xFF4B2D1D),
        accentDot = Color(0xFFD98B14),
        outerBorder = Color(0xFFD9C5A2),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.NIGHT,
        bg = Color(0xFF10131A),
        topBar = Color(0xFF181C26),
        card = Color(0xFF1D222E),
        textLine = Color(0xFFE5E9F2),
        accentDot = Color(0xFFF2B233),
        outerBorder = Color(0xFF282E3D),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.WHITE,
        bg = Color(0xFFF9FAFB),
        topBar = Color(0xFFFFFFFF),
        card = Color.White,
        textLine = Color(0xFF1A1F33),
        accentDot = Color(0xFFE9A61A),
        outerBorder = Color(0xFFE5E7EB),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.GREEN,
        bg = Color(0xFFE7F3E7),
        topBar = Color(0xFF1B5E20),
        card = Color(0xFFF6FCF6),
        textLine = Color(0xFF18421B),
        accentDot = Color(0xFFF5A623),
        outerBorder = Color(0xFFC8E2C9),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.AMOLED,
        bg = Color(0xFF000000),
        topBar = Color(0xFF050505),
        card = Color(0xFF111114),
        textLine = Color(0xFFE2E2E6),
        accentDot = Color(0xFFF2B233),
        outerBorder = Color(0xFF222226),
    ),
    ThemePreviewSpec(
        preset = AppThemePreset.BLUE_NIGHT,
        bg = Color(0xFF0C1728),
        topBar = Color(0xFF102038),
        card = Color(0xFF162842),
        textLine = Color(0xFFE4EEF8),
        accentDot = Color(0xFF38BDF8),
        outerBorder = Color(0xFF1F3556),
    ),
)

private val AccentGold = Color(0xFFE59B1A)

@Composable
fun ThemeFontScreen(
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var draftPreset by remember(state.appThemePreset) { mutableStateOf(state.appThemePreset) }
    var draftFont by remember(state.appFontOption) { mutableStateOf(state.appFontOption) }
    var draftSizeSp by remember(state.fontSizeSp) { mutableIntStateOf(state.fontSizeSp) }

    val hasChanges = draftPreset != state.appThemePreset ||
        draftFont != state.appFontOption ||
        draftSizeSp != state.fontSizeSp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("theme_font_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "থিম ও ফন্ট",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                    IconButton(
                        onClick = {
                            draftPreset = AppThemePreset.CLASSIC
                            draftFont = AppFontOption.HIND_SILIGURI
                            draftSizeSp = 18
                        },
                        modifier = Modifier.testTag("theme_font_reset"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "ডিফল্টে রিসেট করুন",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = {
                            viewModel.applyAppearance(draftPreset, draftFont, draftSizeSp)
                            scope.launch {
                                snackbarHostState.showSnackbar("থিম ও ফন্ট আপডেট হয়েছে!")
                            }
                        },
                        enabled = hasChanges,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentGold,
                            contentColor = Color(0xFF2B1C00),
                            disabledContainerColor = AccentGold.copy(alpha = 0.42f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("theme_font_apply_button"),
                    ) {
                        Text(
                            text = "অ্যাপ্লাই করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    if (!hasChanges) {
                        Text(
                            text = "এটাই এখন আপনার থিম ও ফন্ট",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Theme Grid Section
                item {
                    Text(
                        text = "থিম",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }

                item {
                    val rows = remember { THEME_PREVIEWS.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { spec ->
                                    ThemePreviewCard(
                                        spec = spec,
                                        selected = draftPreset == spec.preset,
                                        onClick = { draftPreset = spec.preset },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Font Picker Section
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ফন্ট",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppFontOption.entries.forEach { option ->
                            FontOptionCard(
                                option = option,
                                previewSizeSp = draftSizeSp,
                                selected = draftFont == option,
                                onClick = { draftFont = option },
                            )
                        }
                    }
                }

                // Reading Text Size Slider Section
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "পড়ার লেখার আকার",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "আকার: ${draftSizeSp.toBengaliDigits()} sp",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Slider(
                                value = draftSizeSp.toFloat(),
                                onValueChange = { draftSizeSp = it.roundToInt().coerceIn(14, 24) },
                                valueRange = 14f..24f,
                                steps = 9,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentGold,
                                    activeTrackColor = AccentGold,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("font_size_slider"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    spec: ThemePreviewSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("theme_preset_${spec.preset.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) AccentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mini UI mockup matching reference screenshots
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp),
                shape = RoundedCornerShape(14.dp),
                color = spec.bg,
                border = BorderStroke(1.dp, spec.outerBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(spec.topBar),
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        shape = RoundedCornerShape(9.dp),
                        color = spec.card,
                        border = BorderStroke(0.5.dp, spec.outerBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(spec.textLine),
                            )
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(spec.accentDot),
                            )
                        }
                    }
                }
            }

            Text(
                text = spec.preset.labelBn,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FontOptionCard(
    option: AppFontOption,
    previewSizeSp: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val family = remember(option) { option.toFontFamily() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("font_option_${option.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) AccentGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "অধ্যায় পাঠাগার — অ আ ক খ",
                fontFamily = family,
                fontSize = previewSizeSp.coerceIn(15, 23).sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${option.labelBn} · ${option.descriptionBn}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
