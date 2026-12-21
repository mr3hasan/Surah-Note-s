package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterNoteEntity
import com.example.ui.components.BookCoverTile
import com.example.ui.components.CategoryDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ImportingProgressDialog
import com.example.ui.components.RenameDialog
import com.example.ui.components.SearchInputBar
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CoverPalette
import com.example.ui.viewmodel.BookDetailEvent
import com.example.ui.viewmodel.BookDetailViewModel
import com.example.ui.viewmodel.ImportUiState
import com.example.util.formatChapterBadge
import com.example.util.toBengaliDigits

@Composable
fun BookDetailScreen(
    viewModel: BookDetailViewModel,
    onBack: () -> Unit,
    onOpenChapter: (bookId: Long, chapterId: Long, startPage: Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Chapters, 1=Favorites, 2=Bookmarks, 3=Notes
    var showBookMenu by remember { mutableStateOf(false) }
    var showRenameBookDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteBookDialog by remember { mutableStateOf(false) }
    var chapterToRename by remember { mutableStateOf<ChapterEntity?>(null) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }

    val appendPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.appendPdfs(uris)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is BookDetailEvent.ChaptersAppended -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.import_success_format, event.count)
                    )
                }
                is BookDetailEvent.ErrorNoPdfs -> {
                    snackbarHostState.showSnackbar(context.getString(R.string.import_error_no_pdfs))
                }
                is BookDetailEvent.ErrorGeneric -> {
                    snackbarHostState.showSnackbar(context.getString(R.string.import_error_generic))
                }
                is BookDetailEvent.BookDeleted -> onBack()
            }
        }
    }

    val book = state.book
    val accentColor = remember(book?.colorIndex) {
        val idx = (book?.colorIndex ?: 0).mod(CoverPalette.size).let { if (it < 0) it + CoverPalette.size else it }
        CoverPalette[idx]
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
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
                contentPadding = PaddingValues(bottom = 48.dp),
            ) {
                // Cloth-bound Hero Header
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accentColor),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_book_cover),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.25f,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.28f),
                                            Color.Black.copy(alpha = 0.62f),
                                        )
                                    )
                                ),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(bottom = 20.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("detail_back_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                                }
                                Box {
                                    IconButton(
                                        onClick = { showBookMenu = true },
                                        modifier = Modifier.testTag("detail_more_button"),
                                    ) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_options), tint = Color.White)
                                    }
                                    DropdownMenu(expanded = showBookMenu, onDismissRequest = { showBookMenu = false }) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_rename)) },
                                            leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                                            onClick = {
                                                showBookMenu = false
                                                showRenameBookDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("ক্যাটাগরি বদলান") },
                                            leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                            onClick = {
                                                showBookMenu = false
                                                showCategoryDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showBookMenu = false
                                                showDeleteBookDialog = true
                                            },
                                        )
                                    }
                                }
                            }

                            if (book != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BookCoverTile(
                                        title = book.title,
                                        colorIndex = book.colorIndex,
                                        modifier = Modifier
                                            .width(86.dp)
                                            .height(120.dp),
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (book.category.isNotBlank()) {
                                            HeaderStatBadge(book.category)
                                        }
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                color = Color(0xFFFFF8EE),
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            HeaderStatBadge(stringResource(R.string.format_chapter_count, state.chapters.size.toBengaliDigits()))
                                            HeaderStatBadge(stringResource(R.string.format_page_count, state.totalPages.toBengaliDigits()))
                                        }
                                        val pct = (state.progressFraction * 100).toInt()
                                        LinearProgressIndicator(
                                            progress = { state.progressFraction },
                                            color = AntiqueGold,
                                            trackColor = Color.White.copy(alpha = 0.25f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                        )
                                        Text(
                                            text = stringResource(R.string.format_progress_percent, pct.toBengaliDigits()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF5E6C8),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                val targetChapter = state.chapters.find { it.id == book.lastChapterId }
                                    ?: state.chapters.firstOrNull()
                                if (targetChapter != null) {
                                    val label = if (state.readPages > 0) {
                                        stringResource(R.string.action_continue_reading)
                                    } else {
                                        stringResource(R.string.action_start_reading)
                                    }
                                    Button(
                                        onClick = { onOpenChapter(book.id, targetChapter.id, targetChapter.lastReadPage) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFBF7F0),
                                            contentColor = accentColor,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .height(48.dp)
                                            .testTag("start_reading_button"),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact 4-Tab Pill Switcher (Chapters / Favorites / Bookmarks / Notes)
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                        ) {
                            TabPill("অধ্যায়", selectedTab == 0, { selectedTab = 0 }, Modifier.weight(1f).testTag("tab_chapters"))
                            TabPill("প্রিয়", selectedTab == 1, { selectedTab = 1 }, Modifier.weight(0.85f).testTag("tab_favorites"))
                            TabPill("বুকমার্ক", selectedTab == 2, { selectedTab = 2 }, Modifier.weight(1f).testTag("tab_bookmarks"))
                            TabPill("নোট", selectedTab == 3, { selectedTab = 3 }, Modifier.weight(0.85f).testTag("tab_notes"))
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { viewModel.toggleReordering() },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (state.isReordering) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (state.isReordering) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("toggle_reorder_button"),
                                    ) {
                                        Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (state.isReordering) stringResource(R.string.action_reorder_done) else stringResource(R.string.action_reorder),
                                            maxLines = 1,
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { appendPdfLauncher.launch(arrayOf("application/pdf")) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("add_chapter_pdf_button"),
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_add_chapter), maxLines = 1)
                                    }
                                }

                                if (!state.isReordering && state.chapters.size > 4) {
                                    SearchInputBar(
                                        query = state.searchQuery,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        placeholder = stringResource(R.string.search_chapters_hint),
                                        testTag = "chapter_search_input",
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }

                        itemsIndexed(state.filteredChapters, key = { _, chapter -> chapter.id }) { index, chapter ->
                            ChapterRowCard(
                                chapter = chapter,
                                displayIndex = if (state.isReordering || state.searchQuery.isBlank()) index else chapter.orderIndex,
                                isLastRead = book?.lastChapterId == chapter.id,
                                isReordering = state.isReordering,
                                canMoveUp = index > 0,
                                canMoveDown = index < state.filteredChapters.lastIndex,
                                onClick = {
                                    if (!state.isReordering && book != null) {
                                        onOpenChapter(book.id, chapter.id, chapter.lastReadPage)
                                    }
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(chapter) },
                                onMoveUp = { viewModel.moveChapterUp(chapter.id) },
                                onMoveDown = { viewModel.moveChapterDown(chapter.id) },
                                onRename = { chapterToRename = chapter },
                                onDelete = { chapterToDelete = chapter },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }

                    1 -> {
                        if (state.favoriteChapters.isEmpty()) {
                            item {
                                EmptyTabNotice(
                                    icon = Icons.Outlined.StarOutline,
                                    title = "কোনো প্রিয় অধ্যায় নেই",
                                    subtitle = "অধ্যায়ের পাশের স্টার আইকনে ট্যাপ করে প্রিয় তালিকায় যোগ করুন।",
                                )
                            }
                        } else {
                            itemsIndexed(state.favoriteChapters, key = { _, ch -> ch.id }) { _, chapter ->
                                ChapterRowCard(
                                    chapter = chapter,
                                    displayIndex = chapter.orderIndex,
                                    isLastRead = book?.lastChapterId == chapter.id,
                                    isReordering = false,
                                    canMoveUp = false,
                                    canMoveDown = false,
                                    onClick = {
                                        if (book != null) onOpenChapter(book.id, chapter.id, chapter.lastReadPage)
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(chapter) },
                                    onMoveUp = {},
                                    onMoveDown = {},
                                    onRename = { chapterToRename = chapter },
                                    onDelete = { chapterToDelete = chapter },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    2 -> {
                        if (state.bookmarks.isEmpty()) {
                            item {
                                EmptyTabNotice(
                                    icon = Icons.Outlined.BookmarkBorder,
                                    title = stringResource(R.string.empty_bookmarks_title),
                                    subtitle = stringResource(R.string.empty_bookmarks_desc),
                                )
                            }
                        } else {
                            itemsIndexed(state.bookmarks, key = { _, bm -> bm.id }) { _, bookmark ->
                                BookmarkRowCard(
                                    bookmark = bookmark,
                                    onOpen = {
                                        if (book != null) onOpenChapter(book.id, bookmark.chapterId, bookmark.pageIndex)
                                    },
                                    onDelete = { viewModel.deleteBookmark(bookmark.id) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    3 -> {
                        if (state.notes.isEmpty()) {
                            item {
                                EmptyTabNotice(
                                    icon = Icons.Outlined.NoteAlt,
                                    title = "কোনো নোট নেই",
                                    subtitle = "পড়ার সময় উপরের নোট আইকনে ট্যাপ করে যেকোনো অধ্যায় বা পৃষ্ঠায় আপনার ব্যক্তিগত নোট লিখুন।",
                                )
                            }
                        } else {
                            itemsIndexed(state.notes, key = { _, note -> note.id }) { _, note ->
                                NoteRowCard(
                                    note = note,
                                    onOpen = {
                                        if (book != null) onOpenChapter(book.id, note.chapterId, note.pageIndex)
                                    },
                                    onDelete = { viewModel.deleteNote(note.id) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.navigationBarsPadding()) }
            }
        }
    }

    val importState = state.importState
    if (importState is ImportUiState.InProgress) {
        ImportingProgressDialog(progress = importState.progress)
    }

    if (showRenameBookDialog && book != null) {
        RenameDialog(
            title = stringResource(R.string.dialog_rename_book),
            initialValue = book.title,
            onDismiss = { showRenameBookDialog = false },
            onConfirm = { newTitle ->
                viewModel.renameBook(newTitle)
                showRenameBookDialog = false
            },
        )
    }

    if (showCategoryDialog && book != null) {
        CategoryDialog(
            initialCategory = book.category,
            existingCategories = emptyList(),
            onDismiss = { showCategoryDialog = false },
            onSave = { category ->
                viewModel.updateCategory(category)
                showCategoryDialog = false
            },
        )
    }

    if (showDeleteBookDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_book_title),
            message = stringResource(R.string.dialog_delete_book_desc),
            onDismiss = { showDeleteBookDialog = false },
            onConfirm = {
                showDeleteBookDialog = false
                viewModel.deleteBook()
            },
        )
    }

    chapterToRename?.let { target ->
        RenameDialog(
            title = stringResource(R.string.dialog_rename_chapter),
            initialValue = target.title,
            onDismiss = { chapterToRename = null },
            onConfirm = { newTitle ->
                viewModel.renameChapter(target.id, newTitle)
                chapterToRename = null
            },
        )
    }

    chapterToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_chapter_title),
            message = stringResource(R.string.dialog_delete_chapter_desc),
            onDismiss = { chapterToDelete = null },
            onConfirm = {
                viewModel.deleteChapter(target)
                chapterToDelete = null
            },
        )
    }
}

@Composable
private fun EmptyTabNotice(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
        }
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HeaderStatBadge(text: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.16f)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFFF6E8),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChapterRowCard(
    chapter: ChapterEntity,
    displayIndex: Int,
    isLastRead: Boolean,
    isReordering: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val progress = when {
        chapter.isCompleted -> 1f
        chapter.pageCount > 0 && chapter.lastReadPage > 0 ->
            ((chapter.lastReadPage + 1).toFloat() / chapter.pageCount.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isReordering, onClick = onClick)
            .testTag("chapter_card_${chapter.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isLastRead && !isReordering) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isLastRead && !isReordering) 1.2.dp else 1.dp,
            color = if (isLastRead && !isReordering) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = when {
                    chapter.isCompleted -> MaterialTheme.colorScheme.secondaryContainer
                    isLastRead -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (chapter.isCompleted) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = stringResource(R.string.status_completed), tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = formatChapterBadge(displayIndex),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isLastRead) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.format_page_count, chapter.pageCount.toBengaliDigits()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (chapter.isCompleted) {
                        Text("• ${stringResource(R.string.status_completed)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    } else if (chapter.lastReadPage > 0) {
                        Text(
                            text = "• ${(chapter.lastReadPage + 1).toBengaliDigits()}/${chapter.pageCount.toBengaliDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (progress > 0f && !chapter.isCompleted && !isReordering) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }

            if (isReordering) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.testTag("chapter_up_${chapter.id}")) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_move_up), modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.testTag("chapter_down_${chapter.id}")) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.cd_move_down), modifier = Modifier.size(19.dp))
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("chapter_fav_${chapter.id}"),
                    ) {
                        Icon(
                            imageVector = if (chapter.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = "প্রিয় অধ্যায়",
                            tint = if (chapter.isFavorite) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("chapter_menu_${chapter.id}")) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_options), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_rename)) },
                                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onRename()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRowCard(
    bookmark: BookmarkEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("bookmark_card_${bookmark.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(bookmark.chapterTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("পৃষ্ঠা ${(bookmark.pageIndex + 1).toBengaliDigits()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("bookmark_delete_${bookmark.id}")) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun NoteRowCard(
    note: ChapterNoteEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${note.chapterTitle} • পৃষ্ঠা ${(note.pageIndex + 1).toBengaliDigits()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("note_delete_${note.id}")) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}
