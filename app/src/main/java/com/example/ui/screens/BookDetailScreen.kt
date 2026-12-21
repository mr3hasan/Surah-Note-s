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
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.example.ui.components.BookCoverTile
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

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Chapters, 1 = Bookmarks
    var showBookMenu by remember { mutableStateOf(false) }
    var showRenameBookDialog by remember { mutableStateOf(false) }
    var showDeleteBookDialog by remember { mutableStateOf(false) }
    var chapterToRename by remember { mutableStateOf<ChapterEntity?>(null) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }

    val appendPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.appendPdfs(uris)
        }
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
                                .padding(bottom = 22.dp),
                        ) {
                            // Top bar icons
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                        tint = Color.White,
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showBookMenu = true },
                                        modifier = Modifier.testTag("detail_more_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_more_options),
                                            tint = Color.White,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showBookMenu,
                                        onDismissRequest = { showBookMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_rename)) },
                                            leadingIcon = {
                                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null)
                                            },
                                            onClick = {
                                                showBookMenu = false
                                                showRenameBookDialog = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.action_delete),
                                                    color = MaterialTheme.colorScheme.error,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            },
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
                                            .width(92.dp)
                                            .height(128.dp),
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                color = Color(0xFFFFF8EE),
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            HeaderStatBadge(
                                                stringResource(
                                                    R.string.format_chapter_count,
                                                    state.chapters.size.toBengaliDigits(),
                                                )
                                            )
                                            HeaderStatBadge(
                                                stringResource(
                                                    R.string.format_page_count,
                                                    state.totalPages.toBengaliDigits(),
                                                )
                                            )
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
                                            text = stringResource(
                                                R.string.format_progress_percent,
                                                pct.toBengaliDigits(),
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF5E6C8),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                val targetChapter = state.chapters.find { it.id == book.lastChapterId }
                                    ?: state.chapters.firstOrNull()
                                if (targetChapter != null) {
                                    val label = if (state.readPages > 0) {
                                        stringResource(R.string.action_continue_reading)
                                    } else {
                                        stringResource(R.string.action_start_reading)
                                    }
                                    Button(
                                        onClick = {
                                            onOpenChapter(
                                                book.id,
                                                targetChapter.id,
                                                targetChapter.lastReadPage,
                                            )
                                        },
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
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pill Tab Switcher (Chapters / Bookmarks)
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                        ) {
                            TabPill(
                                label = "${stringResource(R.string.tab_chapters)} (${state.chapters.size.toBengaliDigits()})",
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_chapters"),
                            )
                            TabPill(
                                label = "${stringResource(R.string.tab_bookmarks)} (${state.bookmarks.size.toBengaliDigits()})",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_bookmarks"),
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    // Chapter controls row (Reorder + Add PDF)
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
                                        containerColor = if (state.isReordering) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        contentColor = if (state.isReordering) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("toggle_reorder_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.isReordering) {
                                            stringResource(R.string.action_reorder_done)
                                        } else {
                                            stringResource(R.string.action_reorder)
                                        },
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
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_add_chapter),
                                        maxLines = 1,
                                    )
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

                    // Chapter List
                    itemsIndexed(
                        items = state.filteredChapters,
                        key = { _, chapter -> chapter.id },
                    ) { index, chapter ->
                        val isLastRead = book?.lastChapterId == chapter.id
                        ChapterRowCard(
                            chapter = chapter,
                            displayIndex = if (state.isReordering || state.searchQuery.isBlank()) index else chapter.orderIndex,
                            isLastRead = isLastRead,
                            isReordering = state.isReordering,
                            canMoveUp = index > 0,
                            canMoveDown = index < state.filteredChapters.lastIndex,
                            onClick = {
                                if (!state.isReordering && book != null) {
                                    onOpenChapter(book.id, chapter.id, chapter.lastReadPage)
                                }
                            },
                            onMoveUp = { viewModel.moveChapterUp(chapter.id) },
                            onMoveDown = { viewModel.moveChapterDown(chapter.id) },
                            onRename = { chapterToRename = chapter },
                            onDelete = { chapterToDelete = chapter },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    if (state.bookmarks.isEmpty()) {
                        item {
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
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.empty_bookmarks_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.empty_bookmarks_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = state.bookmarks,
                            key = { _, bm -> bm.id },
                        ) { _, bookmark ->
                            BookmarkRowCard(
                                bookmark = bookmark,
                                onOpen = {
                                    if (book != null) {
                                        onOpenChapter(book.id, bookmark.chapterId, bookmark.pageIndex)
                                    }
                                },
                                onDelete = { viewModel.deleteBookmark(bookmark.id) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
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
private fun HeaderStatBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.16f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFFF6E8),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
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
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isReordering, onClick = onClick)
            .testTag("chapter_card_${chapter.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isLastRead && !isReordering) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isLastRead && !isReordering) 1.2.dp else 1.dp,
            color = if (isLastRead && !isReordering) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Chapter number badge
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(13.dp),
                color = when {
                    chapter.isCompleted -> MaterialTheme.colorScheme.secondaryContainer
                    isLastRead -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (chapter.isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.status_completed),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text(
                            text = formatChapterBadge(displayIndex),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isLastRead) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.chapter_prefix)} ${formatChapterBadge(displayIndex)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLastRead) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.format_page_count,
                            chapter.pageCount.toBengaliDigits(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (chapter.isCompleted) {
                        Text(
                            text = "• ${stringResource(R.string.status_completed)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else if (chapter.lastReadPage > 0) {
                        Text(
                            text = "• ${stringResource(R.string.format_page_of, (chapter.lastReadPage + 1).toBengaliDigits(), chapter.pageCount.toBengaliDigits())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (progress > 0f && !chapter.isCompleted && !isReordering) {
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }

            if (isReordering) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("chapter_up_${chapter.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_move_up),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("chapter_down_${chapter.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = stringResource(R.string.cd_move_down),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("chapter_menu_${chapter.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_rename)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null)
                            },
                            onClick = {
                                menuOpen = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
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
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.chapterTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "পৃষ্ঠা ${(bookmark.pageIndex + 1).toBengaliDigits()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("bookmark_delete_${bookmark.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
