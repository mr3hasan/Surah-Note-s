package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ChapterEntity
import com.example.data.local.ReaderMode
import com.example.data.pdf.PdfPageRenderer
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ReaderDayBar
import com.example.ui.theme.ReaderDayBg
import com.example.ui.theme.ReaderDayInk
import com.example.ui.theme.ReaderNightBar
import com.example.ui.theme.ReaderNightBg
import com.example.ui.theme.ReaderNightInk
import com.example.ui.theme.ReaderSepiaBar
import com.example.ui.theme.ReaderSepiaBg
import com.example.ui.theme.ReaderSepiaInk
import com.example.ui.viewmodel.ReaderEvent
import com.example.ui.viewmodel.ReaderViewModel
import com.example.util.formatChapterBadge
import com.example.util.toBengaliDigits
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var chromeVisible by remember { mutableStateOf(true) }
    var showChapterSheet by remember { mutableStateOf(false) }

    val chapter = state.activeChapter
    val readerMode = state.readerMode

    val bgColor = when (readerMode) {
        ReaderMode.DAY -> ReaderDayBg
        ReaderMode.SEPIA -> ReaderSepiaBg
        ReaderMode.NIGHT -> ReaderNightBg
    }
    val barColor = when (readerMode) {
        ReaderMode.DAY -> ReaderDayBar
        ReaderMode.SEPIA -> ReaderSepiaBar
        ReaderMode.NIGHT -> ReaderNightBar
    }
    val inkColor = when (readerMode) {
        ReaderMode.DAY -> ReaderDayInk
        ReaderMode.SEPIA -> ReaderSepiaInk
        ReaderMode.NIGHT -> ReaderNightInk
    }

    val pageColorFilter = remember(readerMode) {
        when (readerMode) {
            ReaderMode.DAY -> null
            ReaderMode.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.96f, 0.04f, 0f, 0f, 4f,
                        0.02f, 0.90f, 0.02f, 0f, -2f,
                        0f, 0.03f, 0.78f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            ReaderMode.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.88f, 0f, 0f, 0f, 232f,
                        0f, -0.88f, 0f, 0f, 224f,
                        0f, 0f, -0.85f, 0f, 210f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.BookmarkToggled -> {
                    snackbarHostState.showSnackbar(
                        context.getString(
                            if (event.saved) R.string.reader_bookmark_added
                            else R.string.reader_bookmark_removed
                        )
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        if (chapter == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val renderer = remember(chapter.id, chapter.filePath) {
                PdfPageRenderer(chapter.filePath)
            }
            var rendererReady by remember(chapter.id) { mutableStateOf(false) }
            var rendererError by remember(chapter.id) { mutableStateOf(false) }
            var pageCount by remember(chapter.id) { mutableStateOf(chapter.pageCount.coerceAtLeast(0)) }

            DisposableEffect(renderer) {
                onDispose {
                    renderer.close()
                }
            }

            LaunchedEffect(renderer) {
                val ok = renderer.open()
                if (ok && renderer.pageCount > 0) {
                    pageCount = renderer.pageCount
                    rendererReady = true
                } else {
                    rendererError = true
                }
            }

            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = state.initialPageIndex.coerceIn(
                    0,
                    (chapter.pageCount - 1).coerceAtLeast(0),
                )
            )

            // Scroll to target page whenever active chapter changes
            LaunchedEffect(chapter.id, rendererReady) {
                if (rendererReady && pageCount > 0) {
                    val target = state.initialPageIndex.coerceIn(0, pageCount - 1)
                    listState.scrollToItem(target)
                }
            }

            val currentPage by remember {
                derivedStateOf { listState.firstVisibleItemIndex }
            }

            // Persist reading progress smoothly as user scrolls
            LaunchedEffect(chapter.id, pageCount) {
                if (pageCount > 0) {
                    snapshotFlow { listState.firstVisibleItemIndex }
                        .distinctUntilChanged()
                        .debounce(450L)
                        .collect { pageIdx ->
                            viewModel.recordPageProgress(chapter, pageIdx)
                        }
                }
            }

            // Zoom & pan state
            var scale by remember(chapter.id) { mutableFloatStateOf(1f) }
            var offsetX by remember(chapter.id) { mutableFloatStateOf(0f) }
            var offsetY by remember(chapter.id) { mutableFloatStateOf(0f) }

            val isBookmarked = state.bookmarkedPages.contains(currentPage)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(chapter.id) {
                        detectTapGestures(
                            onTap = { chromeVisible = !chromeVisible },
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.2f
                                }
                            },
                        )
                    }
                    .pointerInput(chapter.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val pointerCount = event.changes.count { it.pressed }

                                if (pointerCount >= 2 || scale > 1.02f) {
                                    val newScale = (scale * zoomChange).coerceIn(1f, 3.5f)
                                    val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                    val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                    scale = newScale
                                    if (newScale > 1.02f) {
                                        offsetX = (offsetX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
                                        offsetY = (offsetY + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                        event.changes.forEach { it.consume() }
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
            ) {
                val density = LocalDensity.current
                val containerWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(600)

                if (rendererError) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = inkColor.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.reader_render_error),
                            style = MaterialTheme.typography.bodyLarge,
                            color = inkColor,
                        )
                    }
                } else if (!rendererReady) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.reader_loading_page),
                                style = MaterialTheme.typography.bodyMedium,
                                color = inkColor.copy(alpha = 0.78f),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = scale <= 1.02f,
                        contentPadding = PaddingValues(
                            top = 84.dp,
                            bottom = 140.dp,
                            start = 8.dp,
                            end = 8.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                    ) {
                        items(count = pageCount, key = { pageIdx -> "${chapter.id}_$pageIdx" }) { pageIdx ->
                            PdfPageItem(
                                renderer = renderer,
                                pageIndex = pageIdx,
                                targetWidthPx = containerWidthPx.coerceAtMost(1400),
                                colorFilter = pageColorFilter,
                                inkColor = inkColor,
                                pageBgColor = bgColor,
                            )
                        }
                    }
                }

                // Floating subtle page pill when chrome is hidden
                AnimatedVisibility(
                    visible = !chromeVisible && rendererReady && pageCount > 0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = barColor.copy(alpha = 0.88f),
                        border = BorderStroke(0.5.dp, inkColor.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = "${(currentPage + 1).toBengaliDigits()} / ${pageCount.toBengaliDigits()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = inkColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // Floating zoom reset chip when zoomed in
                AnimatedVisibility(
                    visible = scale > 1.15f,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 72.dp, end = 16.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            }
                            .testTag("reader_zoom_reset"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOutMap,
                                contentDescription = stringResource(R.string.cd_zoom_reset),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${(scale * 100).roundToInt().toBengaliDigits()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Animated Top Reader Bar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    color = barColor.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = inkColor,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = inkColor,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stringResource(R.string.chapter_prefix)} ${formatChapterBadge(state.activeIndex)} • ${stringResource(R.string.format_page_of, (currentPage + 1).toBengaliDigits(), pageCount.coerceAtLeast(1).toBengaliDigits())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = inkColor.copy(alpha = 0.7f),
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.cycleReaderMode() },
                            modifier = Modifier.testTag("reader_mode_button"),
                        ) {
                            val icon = when (readerMode) {
                                ReaderMode.DAY -> Icons.Rounded.WbSunny
                                ReaderMode.SEPIA -> Icons.Rounded.LightMode
                                ReaderMode.NIGHT -> Icons.Rounded.DarkMode
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(R.string.cd_reading_mode),
                                tint = if (readerMode == ReaderMode.SEPIA) AntiqueGold else inkColor,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleBookmark(chapter, currentPage) },
                            modifier = Modifier.testTag("reader_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isBookmarked) R.string.cd_bookmark_saved else R.string.cd_bookmark
                                ),
                                tint = if (isBookmarked) AntiqueGold else inkColor,
                            )
                        }
                    }
                }
            }

            // Animated Bottom Reader Bar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    color = barColor.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Reader mode quick chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ModeChip(
                                label = stringResource(R.string.mode_day),
                                selected = readerMode == ReaderMode.DAY,
                                inkColor = inkColor,
                                onClick = { viewModel.setReaderMode(ReaderMode.DAY) },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ModeChip(
                                label = stringResource(R.string.mode_sepia),
                                selected = readerMode == ReaderMode.SEPIA,
                                inkColor = inkColor,
                                onClick = { viewModel.setReaderMode(ReaderMode.SEPIA) },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ModeChip(
                                label = stringResource(R.string.mode_night),
                                selected = readerMode == ReaderMode.NIGHT,
                                inkColor = inkColor,
                                onClick = { viewModel.setReaderMode(ReaderMode.NIGHT) },
                            )
                        }

                        // Page jump slider
                        if (pageCount > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = (currentPage + 1).toBengaliDigits(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = inkColor,
                                )
                                Slider(
                                    value = currentPage.toFloat(),
                                    onValueChange = { value ->
                                        val target = value.roundToInt().coerceIn(0, pageCount - 1)
                                        scope.launch { listState.scrollToItem(target) }
                                    },
                                    valueRange = 0f..(pageCount - 1).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = inkColor.copy(alpha = 0.18f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reader_page_slider"),
                                )
                                Text(
                                    text = pageCount.toBengaliDigits(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = inkColor.copy(alpha = 0.72f),
                                )
                            }
                        }

                        // Prev / Chapters / Next row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val prev = state.previousChapter
                            val next = state.nextChapter

                            ChapterNavButton(
                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                label = stringResource(R.string.reader_prev),
                                enabled = prev != null,
                                inkColor = inkColor,
                                isLeadingIcon = true,
                                onClick = { if (prev != null) viewModel.switchChapter(prev, 0) },
                                modifier = Modifier.testTag("reader_prev_chapter"),
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showChapterSheet = true }
                                    .testTag("reader_chapters_sheet_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatListBulleted,
                                        contentDescription = stringResource(R.string.cd_chapter_list),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.reader_chapters),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            ChapterNavButton(
                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                label = stringResource(R.string.reader_next),
                                enabled = next != null,
                                inkColor = inkColor,
                                isLeadingIcon = false,
                                onClick = { if (next != null) viewModel.switchChapter(next, 0) },
                                modifier = Modifier.testTag("reader_next_chapter"),
                            )
                        }
                    }
                }
            }

            // Snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (chromeVisible) 180.dp else 44.dp),
            )

            // Quick Chapter Switcher Bottom Sheet
            if (showChapterSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showChapterSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp),
                    ) {
                        Text(
                            text = state.book?.title ?: stringResource(R.string.tab_chapters),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(state.chapters, key = { _, ch -> ch.id }) { idx, ch ->
                                val isActive = ch.id == chapter.id
                                SheetChapterRow(
                                    chapter = ch,
                                    index = idx,
                                    isActive = isActive,
                                    onClick = {
                                        showChapterSheet = false
                                        viewModel.switchChapter(ch, ch.lastReadPage)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageItem(
    renderer: PdfPageRenderer,
    pageIndex: Int,
    targetWidthPx: Int,
    colorFilter: ColorFilter?,
    inkColor: Color,
    pageBgColor: Color,
) {
    var bitmap by remember(renderer, pageIndex, targetWidthPx) {
        mutableStateOf<Bitmap?>(renderer.getCachedPage(pageIndex, targetWidthPx))
    }
    var aspectRatio by remember(renderer, pageIndex) {
        mutableFloatStateOf(renderer.getCachedAspectRatio(pageIndex) ?: 1.414f)
    }

    LaunchedEffect(renderer, pageIndex, targetWidthPx) {
        if (bitmap == null) {
            val rendered = renderer.renderPage(pageIndex, targetWidthPx)
            if (rendered != null) {
                aspectRatio = rendered.height.toFloat() / rendered.width.toFloat()
                bitmap = rendered
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 2.dp,
        color = Color.White,
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null && !currentBitmap.isRecycled) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "পৃষ্ঠা ${(pageIndex + 1).toBengaliDigits()}",
                contentScale = ContentScale.FillWidth,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f / aspectRatio.coerceIn(0.6f, 2f))
                    .background(pageBgColor.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = inkColor.copy(alpha = 0.45f),
                    )
                    Text(
                        text = "পৃষ্ঠা ${(pageIndex + 1).toBengaliDigits()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = inkColor.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    inkColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else inkColor.copy(alpha = 0.08f),
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) Color.White else inkColor,
            )
        }
    }
}

@Composable
private fun ChapterNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    inkColor: Color,
    isLeadingIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (enabled) inkColor else inkColor.copy(alpha = 0.32f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (isLeadingIcon) {
                Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
            )
            if (!isLeadingIcon) {
                Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SheetChapterRow(
    chapter: ChapterEntity,
    index: Int,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = formatChapterBadge(index),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.format_page_count, chapter.pageCount.toBengaliDigits()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (chapter.isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.status_completed),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
