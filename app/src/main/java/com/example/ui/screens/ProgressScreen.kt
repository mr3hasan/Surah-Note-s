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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AchievementBadge
import com.example.data.local.DailyBarPoint
import com.example.data.local.ReadingStatsSummary
import com.example.ui.components.DailyGoalMinutesSheet
import com.example.ui.theme.AntiqueGold
import com.example.ui.viewmodel.LibraryViewModel
import com.example.util.formatReadingDuration
import com.example.util.toBengaliDigits

@Composable
fun ProgressScreen(
    viewModel: LibraryViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = state.stats
    var showGoalSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "প্রোগ্রেস",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Rank Hero Card
            item {
                RankHeroCard(stats = stats)
            }

            // Streak + Today Reading Time Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricHighlightCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconTint = Color(0xFFF5A623),
                        title = "টানা পড়া (দিন)",
                        value = stats.currentStreak.toBengaliDigits(),
                        caption = "সবচেয়ে লম্বা ধারা: ${stats.longestStreak.toBengaliDigits()}",
                        modifier = Modifier.weight(1f),
                    )
                    val todayMinutes = stats.todaySeconds / 60L
                    val todayValue = if (todayMinutes > 0L || stats.todaySeconds == 0L) {
                        todayMinutes.toBengaliDigits()
                    } else {
                        stats.todaySeconds.toBengaliDigits()
                    }
                    val todayUnit = if (todayMinutes > 0L || stats.todaySeconds == 0L) "মিনিট" else "সেকেন্ড"
                    MetricHighlightCard(
                        icon = Icons.Outlined.Schedule,
                        iconTint = AntiqueGold,
                        title = "আজ পড়েছেন",
                        value = todayValue,
                        caption = todayUnit,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Daily Goal Card (tappable to open minute goal picker)
            item {
                DailyGoalCard(
                    todaySeconds = stats.todaySeconds,
                    goalMinutes = stats.dailyGoalMinutes,
                    onClick = { showGoalSheet = true },
                )
            }

            // Last 7 days bar chart
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "গত ৭ দিন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LastSevenDaysChartCard(
                        days = stats.lastSevenDays,
                        goalMinutes = stats.dailyGoalMinutes,
                    )
                }
            }

            // Last 30 days heatmap
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "গত ৩০ দিন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LastThirtyDaysHeatmapCard(days = stats.lastThirtyDays)
                }
            }

            // Total reading time card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "মোট পড়ার সময়",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(28.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = formatReadingDuration(stats.totalSecondsRead),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (stats.totalPagesRead > 0) {
                                    Text(
                                        text = "মোট ${stats.totalPagesRead.toBengaliDigits()}টি পৃষ্ঠা দেখা হয়েছে",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Badges 3-column grid
            item {
                val unlockedCount = stats.badges.count { it.unlocked }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "ব্যাজ  ${unlockedCount.toBengaliDigits()}/${stats.badges.size.toBengaliDigits()}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val rows = stats.badges.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowBadges ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowBadges.forEach { badge ->
                                    BadgeGridCard(
                                        badge = badge,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - rowBadges.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        DailyGoalMinutesSheet(
            currentMinutes = stats.dailyGoalMinutes,
            onSelectMinutes = viewModel::setDailyGoalMinutes,
            onDismiss = { showGoalSheet = false },
        )
    }
}

@Composable
private fun RankHeroCard(stats: ReadingStatsSummary) {
    val rank = stats.rankInfo
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF1E2240),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF171C3B), Color(0xFF28263A), Color(0xFF3F312F))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "মোট ${stats.totalChaptersCompleted.toBengaliDigits()} অধ্যায় · ${stats.booksStartedCount.toBengaliDigits()} বই",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                    text = rank.currentRankTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                LinearProgressIndicator(
                    progress = { rank.progressFraction.coerceIn(0f, 1f) },
                    color = Color(0xFFF3B749),
                    trackColor = Color.White.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                val subtitle = if (rank.nextRankTitle != null) {
                    "“${rank.nextRankTitle}” হতে আর ${rank.remainingToNext.toBengaliDigits()}টি অধ্যায় বাকি"
                } else {
                    "অভিনন্দন! আপনি সর্বোচ্চ পাঠক স্তরে পৌঁছেছেন।"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun MetricHighlightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DailyGoalCard(
    todaySeconds: Long,
    goalMinutes: Int,
    onClick: () -> Unit,
) {
    val goalSeconds = (goalMinutes.coerceAtLeast(1) * 60L).toFloat()
    val progress = (todaySeconds.toFloat() / goalSeconds).coerceIn(0f, 1f)
    val percent = (progress * 100f).toInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("progress_daily_goal_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(62.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { progress },
                    color = if (progress >= 1f) MaterialTheme.colorScheme.secondary else AntiqueGold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeWidth = 6.dp,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxSize(),
                )
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = if (progress >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "আজকের গোল",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (progress >= 1f) {
                        "লক্ষ্য পূরণ হয়েছে! (${goalMinutes.toBengaliDigits()} মিনিট)"
                    } else {
                        "গোল: ${goalMinutes.toBengaliDigits()} মিনিট · বদলাতে ট্যাপ করুন"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (percent > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = "${percent.toBengaliDigits()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LastSevenDaysChartCard(
    days: List<DailyBarPoint>,
    goalMinutes: Int,
) {
    val maxSeconds = maxOf(
        days.maxOfOrNull { it.seconds } ?: 0L,
        (goalMinutes * 60L).coerceAtLeast(60L),
    ).toFloat()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { day ->
                val activeMetric = if (day.seconds > 0L) {
                    day.seconds.toFloat() / maxSeconds
                } else if (day.pages > 0) {
                    (day.pages / 10f).coerceIn(0.15f, 0.85f)
                } else {
                    0f
                }
                val minutes = day.seconds / 60L
                val topLabel = when {
                    minutes > 0L -> "${minutes.toBengaliDigits()}মি"
                    day.seconds > 0L -> "${day.seconds.toBengaliDigits()}সে"
                    day.pages > 0 -> day.pages.toBengaliDigits()
                    else -> ""
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (topLabel.isNotEmpty()) {
                        Text(
                            text = topLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.isToday) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height((90f * activeMetric.coerceIn(0f, 1f)).dp.coerceAtLeast(5.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    day.isToday && activeMetric > 0f -> AntiqueGold
                                    activeMetric > 0f -> AntiqueGold.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            ),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (day.isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun LastThirtyDaysHeatmapCard(days: List<DailyBarPoint>) {
    val rows = remember(days) { days.chunked(10) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { rowDays ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowDays.forEach { day ->
                        val color = heatmapColor(day)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(color),
                        )
                    }
                    repeat(10 - rowDays.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "কম",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(
                    Color(0xFFF6E3AE),
                    Color(0xFFF1CA68),
                    Color(0xFFEAAD2D),
                    Color(0xFFD99016),
                ).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(swatch),
                    )
                }
                Text(
                    text = "বেশি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun heatmapColor(day: DailyBarPoint): Color {
    val mins = day.seconds / 60L
    return when {
        mins >= 30L || day.pages >= 30 -> Color(0xFFD99016)
        mins >= 15L || day.pages >= 15 -> Color(0xFFEAAD2D)
        mins >= 5L || day.pages >= 5 -> Color(0xFFF1CA68)
        day.seconds >= 10L || day.pages > 0 -> Color(0xFFF6E3AE)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
    }
}

@Composable
private fun BadgeGridCard(
    badge: AchievementBadge,
    modifier: Modifier = Modifier,
) {
    val badgeIcon = when (badge.id) {
        "first_chapter" -> Icons.Rounded.MenuBook
        "ch_10", "ch_50", "ch_100" -> Icons.Rounded.AutoStories
        "books_3", "books_10" -> Icons.Rounded.WorkspacePremium
        "streak_3", "streak_7", "streak_30" -> Icons.Rounded.LocalFireDepartment
        "time_1h", "time_10h", "time_50h" -> Icons.Rounded.Schedule
        else -> Icons.Rounded.EmojiEvents
    }

    Surface(
        modifier = modifier.height(142.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) AntiqueGold.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.unlocked) AntiqueGold.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (badge.unlocked) badgeIcon else Icons.Outlined.Lock,
                    contentDescription = badge.title,
                    tint = if (badge.unlocked) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = badge.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = badge.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (badge.unlocked) 0.9f else 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
