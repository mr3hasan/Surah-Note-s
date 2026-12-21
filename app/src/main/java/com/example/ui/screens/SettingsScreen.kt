package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppThemeMode
import com.example.data.reminder.ReadingReminderScheduler
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.AllBookmarksSheet
import com.example.ui.components.AllFavoritesSheet
import com.example.ui.components.AllNotesSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DailyGoalMinutesSheet
import com.example.ui.theme.AntiqueGold
import com.example.ui.viewmodel.LibraryEvent
import com.example.ui.viewmodel.LibraryViewModel
import com.example.util.formatReadingDuration
import com.example.util.toBengaliDigits

@Composable
fun SettingsScreen(
    viewModel: LibraryViewModel,
    onOpenThemeFont: () -> Unit,
    onOpenReader: (bookId: Long, chapterId: Long, pageIndex: Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showGoalSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showFavoritesSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReadingReminderScheduler.scheduleDailyReminder(context)
            viewModel.setReminderEnabled(true)
        } else {
            ReadingReminderScheduler.cancelReminder(context)
            viewModel.setReminderEnabled(false)
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreBackup(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.BackupExported -> {
                    snackbarHostState.showSnackbar("ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে!")
                }
                is LibraryEvent.BackupRestored -> {
                    snackbarHostState.showSnackbar(
                        "পুনরুদ্ধার সম্পন্ন: ${event.summary.chaptersUpdated.toBengaliDigits()}টি অধ্যায়, ${event.summary.bookmarksRestored.toBengaliDigits()}টি বুকমার্ক, ${event.summary.notesRestored.toBengaliDigits()}টি নোট"
                    )
                }
                is LibraryEvent.BackupRestoredDataReset -> {
                    snackbarHostState.showSnackbar("পড়ার সব তথ্য রিসেট হয়েছে (বইগুলো অক্ষত আছে)।")
                }
                is LibraryEvent.BackupError -> {
                    snackbarHostState.showSnackbar("ব্যাকআপ ফাইলটি প্রক্রিয়া করা যায়নি।")
                }
                else -> Unit
            }
        }
    }

    val appearanceSubtitle = "${state.appThemePreset.labelBn} · ${state.appFontOption.labelBn}"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = "সেটিংস",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Reader Summary Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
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
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1F2442), Color(0xFF916724))
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "অধ্যায় পাঠক",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${state.stats.totalChaptersCompleted.toBengaliDigits()} অধ্যায় পড়া · ${formatReadingDuration(state.stats.totalSecondsRead, "০ সেকেন্ড")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Section: পড়া
                item { SectionHeader("পড়া") }

                item {
                    SettingsRowCard(
                        icon = Icons.Rounded.Flag,
                        title = "ডেইলি গোল",
                        subtitle = "${state.stats.dailyGoalMinutes.toBengaliDigits()} মিনিট",
                        onClick = { showGoalSheet = true },
                        modifier = Modifier.testTag("settings_daily_goal_row"),
                    )
                }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.Palette,
                        title = "থিম ও ফন্ট",
                        subtitle = appearanceSubtitle,
                        onClick = onOpenThemeFont,
                        modifier = Modifier.testTag("settings_theme_font_row"),
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsIconBadge(Icons.Outlined.NotificationsActive)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "পড়ার রিমাইন্ডার",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "যেখানে থেমেছিলেন সেখান থেকে ফিরতে মনে করাবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                ReadingReminderScheduler.scheduleDailyReminder(context)
                                                viewModel.setReminderEnabled(true)
                                            } else {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            ReadingReminderScheduler.scheduleDailyReminder(context)
                                            viewModel.setReminderEnabled(true)
                                        }
                                    } else {
                                        ReadingReminderScheduler.cancelReminder(context)
                                        viewModel.setReminderEnabled(false)
                                    }
                                },
                                modifier = Modifier.testTag("settings_reminder_switch"),
                            )
                        }
                    }
                }

                // Section: আমার সংগ্রহ
                item { SectionHeader("আমার সংগ্রহ") }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.NoteAlt,
                        title = "আমার নোট",
                        subtitle = "${state.allNotes.size.toBengaliDigits()}টি",
                        onClick = { showNotesSheet = true },
                        modifier = Modifier.testTag("settings_notes_row"),
                    )
                }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "বুকমার্ক",
                        subtitle = "${state.allBookmarks.size.toBengaliDigits()}টি",
                        onClick = { showBookmarksSheet = true },
                        modifier = Modifier.testTag("settings_bookmarks_row"),
                    )
                }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.StarOutline,
                        title = "প্রিয় অধ্যায়",
                        subtitle = "${state.favoriteChapters.size.toBengaliDigits()}টি",
                        onClick = { showFavoritesSheet = true },
                        modifier = Modifier.testTag("settings_favorites_row"),
                    )
                }

                // Section: ডাটা ও তথ্য
                item { SectionHeader("ডাটা ও তথ্য") }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SettingsIconBadge(Icons.Outlined.Backup)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "ব্যাকআপ ও রিস্টোর",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "পড়ার অগ্রগতি, নোট, বুকমার্ক ও পরিসংখ্যান JSON ফাইলে রাখুন বা ফেরান",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { backupExportLauncher.launch("adhyay_backup.json") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_backup_export"),
                                ) {
                                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ব্যাকআপ নিন", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_backup_restore"),
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("রিস্টোর", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.Info,
                        title = "অ্যাপ সম্পর্কে",
                        subtitle = null,
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("settings_about_row"),
                    )
                }

                item {
                    SettingsRowCard(
                        icon = Icons.Outlined.DeleteOutline,
                        title = "পড়ার তথ্য রিসেট",
                        subtitle = "প্রোগ্রেস ও সময় মুছে যাবে (বই অক্ষত থাকবে)",
                        onClick = { showResetDialog = true },
                        iconTint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("settings_reset_row"),
                    )
                }
            }
        }
    }

    if (showGoalSheet) {
        DailyGoalMinutesSheet(
            currentMinutes = state.stats.dailyGoalMinutes,
            onSelectMinutes = viewModel::setDailyGoalMinutes,
            onDismiss = { showGoalSheet = false },
        )
    }

    if (showNotesSheet) {
        AllNotesSheet(
            notes = state.allNotes,
            onOpenNote = onOpenReader,
            onDeleteNote = viewModel::deleteNote,
            onDismiss = { showNotesSheet = false },
        )
    }

    if (showBookmarksSheet) {
        AllBookmarksSheet(
            bookmarks = state.allBookmarks,
            onOpenBookmark = onOpenReader,
            onDeleteBookmark = viewModel::deleteBookmark,
            onDismiss = { showBookmarksSheet = false },
        )
    }

    if (showFavoritesSheet) {
        AllFavoritesSheet(
            favorites = state.favoriteChapters,
            onOpenChapter = onOpenReader,
            onRemoveFavorite = viewModel::removeFavorite,
            onDismiss = { showFavoritesSheet = false },
        )
    }

    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }

    if (showResetDialog) {
        ConfirmDeleteDialog(
            title = "পড়ার তথ্য রিসেট করবেন?",
            message = "আপনার পড়ার অগ্রগতি, স্ট্রিক, ব্যাজ, নোট, বুকমার্ক এবং প্রিয় তালিকা মুছে যাবে। ইমপোর্ট করা PDF বইগুলো অক্ষত থাকবে।",
            onDismiss = { showResetDialog = false },
            onConfirm = {
                viewModel.resetReadingData()
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(AntiqueGold.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(icon = icon, tint = iconTint)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
