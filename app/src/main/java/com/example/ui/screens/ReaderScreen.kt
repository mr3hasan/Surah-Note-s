package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ChapterEntity
import com.example.data.local.ReaderMode
import com.example.data.local.ReadingLayout
import com.example.data.pdf.PageFlipSoundPlayer
import com.example.data.pdf.PdfPageRenderer
import com.example.ui.components.ChapterNotesSheet
import com.example.ui.components.GoToPageDialog
import com.example.ui.components.ReaderSettingsSheet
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private data class RenderedZoomTile(
    val pageIndex: Int,
    val bitmap: Bitmap,
    val visLeft: Int,
    val visTop: Int,
    val visWidth: Int,
    val visHeight: Int,
)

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
    var showNotesSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showGoToPageDialog by remember { mutableStateOf(false) }

    val chapter = state.activeChapter
    val readerMode = state.readerMode
    val readingLayout = state.readingLayout

    // Keep Screen On effect
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, state.keepScreenOn) {
        val window = activity?.window
        if (state.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Foreground reading time tracker (flushes every 15s, on pause, and on exit)
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    var pendingSeconds by remember { mutableStateOf(0L) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                    if (pendingSeconds > 0L) {
                        val toFlush = pendingSeconds
                        pendingSeconds = 0L
                        viewModel.recordReadingSeconds(toFlush)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (pendingSeconds > 0L) {
                val toFlush = pendingSeconds
                pendingSeconds = 0L
                viewModel.recordReadingSeconds(toFlush)
            }
        }
    }

    LaunchedEffect(isResumed, chapter?.id) {
        if (!isResumed || chapter == null) return@LaunchedEffect
        while (true) {
            delay(1000L)
            pendingSeconds += 1L
            if (pendingSeconds >= 15L) {
                val toFlush = pendingSeconds
                pendingSeconds = 0L
                viewModel.recordReadingSeconds(toFlush)
            }
        }
    }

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
                is ReaderEvent.NoteSaved -> {
                    snackbarHostState.showSnackbar("নোট সংরক্ষিত হয়েছে")
                }
                is ReaderEvent.FavoriteToggled -> {
                    snackbarHostState.showSnackbar(
                        if (event.favorite) "প্রিয় অধ্যায়ে যুক্ত হয়েছে"
                        else "প্রিয় তালিকা থেকে সরানো হয়েছে"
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
            var pageCount by remember(chapter.id) { mutableStateOf(chapter.pageCount.coerceAtLeast(1)) }

            DisposableEffect(renderer) {
                onDispose { renderer.close() }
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

            val startPage = state.initialPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage)
            val pagerState = rememberPagerState(initialPage = startPage, pageCount = { pageCount.coerceAtLeast(1) })

            val soundPlayer = remember(context) { PageFlipSoundPlayer(context) }
            val currentSoundEnabled by rememberUpdatedState(state.pageTurnSoundEnabled)
            DisposableEffect(soundPlayer) {
                onDispose { soundPlayer.close() }
            }

            var lastFlipSoundPage by remember(chapter.id, readingLayout) { mutableIntStateOf(startPage) }

            LaunchedEffect(chapter.id, rendererReady, readingLayout) {
                if (rendererReady && pageCount > 0) {
                    val target = state.initialPageIndex.coerceIn(0, pageCount - 1)
                    lastFlipSoundPage = target
                    if (readingLayout == ReadingLayout.HORIZONTAL) {
                        pagerState.scrollToPage(target)
                    } else {
                        listState.scrollToItem(target)
                    }
                }
            }

            // Trigger crisp paper page-flip sound when turning pages in horizontal book mode
            LaunchedEffect(chapter.id, readingLayout, rendererReady) {
                if (!rendererReady || readingLayout != ReadingLayout.HORIZONTAL) return@LaunchedEffect
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { newPage ->
                        if (newPage != lastFlipSoundPage) {
                            val forward = newPage > lastFlipSoundPage
                            lastFlipSoundPage = newPage
                            if (currentSoundEnabled) {
                                soundPlayer.playFlip(forward = forward)
                            }
                        }
                    }
            }

            val currentPage by remember(readingLayout) {
                derivedStateOf {
                    if (readingLayout == ReadingLayout.HORIZONTAL) pagerState.currentPage
                    else listState.firstVisibleItemIndex
                }
            }

            val jumpToPage: (Int) -> Unit = { targetIdx ->
                val safe = targetIdx.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                scope.launch {
                    if (readingLayout == ReadingLayout.HORIZONTAL) {
                        pagerState.scrollToPage(safe)
                    } else {
                        listState.scrollToItem(safe)
                    }
                }
            }

            LaunchedEffect(chapter.id, pageCount, readingLayout) {
                if (pageCount > 0) {
                    snapshotFlow {
                        if (readingLayout == ReadingLayout.HORIZONTAL) pagerState.currentPage
                        else listState.firstVisibleItemIndex
                    }
                        .distinctUntilChanged()
                        .debounce(450L)
                        .collect { pageIdx ->
                            viewModel.recordPageProgress(chapter, pageIdx)
                        }
                }
            }

            var scale by remember(chapter.id, readingLayout) { mutableFloatStateOf(1f) }
            var offsetX by remember(chapter.id, readingLayout) { mutableFloatStateOf(0f) }
            var offsetY by remember(chapter.id, readingLayout) { mutableFloatStateOf(0f) }
            var isGesturing by remember(chapter.id, readingLayout) { mutableStateOf(false) }

            val pageUnscaledRects = remember(chapter.id, readingLayout) { mutableStateMapOf<Int, Rect>() }
            var zoomTiles by remember(chapter.id, readingLayout) { mutableStateOf<List<RenderedZoomTile>>(emptyList()) }

            val isBookmarked = state.bookmarkedPages.contains(currentPage)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(chapter.id) {
                        detectTapGestures(
                            onTap = { chromeVisible = !chromeVisible },
                            onDoubleTap = {
                                zoomTiles = emptyList()
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    }
                    .pointerInput(chapter.id, readingLayout) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var modified = false
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val pointerCount = event.changes.count { it.pressed }

                                    if (pointerCount >= 2 || scale > 1.02f) {
                                        val newScale = (scale * zoomChange).coerceIn(1f, 5.0f)
                                        val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                        val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                        if (newScale != scale || panChange.x != 0f || panChange.y != 0f) {
                                            if (!modified) {
                                                modified = true
                                                isGesturing = true
                                                zoomTiles = emptyList()
                                            }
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
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                if (modified) isGesturing = false
                            }
                        }
                    },
            ) {
                val density = LocalDensity.current
                val containerWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(600)
                val containerHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(600)
                val hPadPx = with(density) { 8.dp.toPx() }
                val topPadPx = with(density) { 74.dp.toPx() }
                val bottomPadPx = with(density) { 68.dp.toPx() }

                // Supersampled base render width so even unzoomed 100% text is super crisp
                val baseTargetWidthPx = remember(containerWidthPx) {
                    (containerWidthPx * 1.5f).roundToInt().coerceIn(1080, 2200)
                }

                // Clear stale tiles instantly whenever view transforms change
                LaunchedEffect(scale, offsetX, offsetY, isGesturing, readingLayout, chapter.id) {
                    zoomTiles = emptyList()
                }

                // Re-render visible cropped region(s) directly from PDF vector glyphs when zoomed
                LaunchedEffect(
                    chapter.id,
                    rendererReady,
                    readingLayout,
                    scale,
                    offsetX,
                    offsetY,
                    isGesturing,
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    pagerState.currentPage,
                    containerWidthPx,
                    containerHeightPx,
                    pageUnscaledRects.size,
                ) {
                    if (!rendererReady || isGesturing || scale <= 1.15f) {
                        zoomTiles = emptyList()
                        return@LaunchedEffect
                    }
                    delay(110L)

                    val targets = if (readingLayout == ReadingLayout.HORIZONTAL) {
                        val activeIdx = pagerState.currentPage
                        val ratio = renderer.getCachedAspectRatio(activeIdx) ?: 1.414f
                        val pageW = (containerWidthPx - 2f * hPadPx).coerceAtLeast(100f)
                        val pageH = pageW * ratio
                        val availH = (containerHeightPx - topPadPx - bottomPadPx).coerceAtLeast(100f)
                        val top = topPadPx + (availH - pageH) / 2f
                        listOf(activeIdx to Rect(hPadPx, top, hPadPx + pageW, top + pageH))
                    } else {
                        pageUnscaledRects.entries.map { it.key to it.value }
                    }

                    val centerX = containerWidthPx / 2f
                    val centerY = containerHeightPx / 2f
                    val newTiles = mutableListOf<RenderedZoomTile>()

                    for ((pageIdx, rect) in targets) {
                        val screenL = centerX + (rect.left - centerX) * scale + offsetX
                        val screenT = centerY + (rect.top - centerY) * scale + offsetY
                        val screenR = centerX + (rect.right - centerX) * scale + offsetX
                        val screenB = centerY + (rect.bottom - centerY) * scale + offsetY

                        val visL = screenL.coerceIn(0f, containerWidthPx.toFloat())
                        val visT = screenT.coerceIn(0f, containerHeightPx.toFloat())
                        val visR = screenR.coerceIn(0f, containerWidthPx.toFloat())
                        val visB = screenB.coerceIn(0f, containerHeightPx.toFloat())

                        val visW = (visR - visL).roundToInt()
                        val visH = (visB - visT).roundToInt()
                        if (visW < 16 || visH < 16) continue

                        val pageW = (screenR - screenL).coerceAtLeast(1f)
                        val pageH = (screenB - screenT).coerceAtLeast(1f)
                        val cropL = ((visL - screenL) / pageW).coerceIn(0f, 1f)
                        val cropT = ((visT - screenT) / pageH).coerceIn(0f, 1f)
                        val cropR = ((visR - screenL) / pageW).coerceIn(0f, 1f)
                        val cropB = ((visB - screenT) / pageH).coerceIn(0f, 1f)

                        val bmp = renderer.renderRegionTile(
                            pageIndex = pageIdx,
                            cropLeft = cropL,
                            cropTop = cropT,
                            cropRight = cropR,
                            cropBottom = cropB,
                            outWidthPx = visW,
                            outHeightPx = visH,
                        )
                        if (bmp != null && !bmp.isRecycled) {
                            newTiles.add(
                                RenderedZoomTile(
                                    pageIndex = pageIdx,
                                    bitmap = bmp,
                                    visLeft = visL.roundToInt(),
                                    visTop = visT.roundToInt(),
                                    visWidth = visW,
                                    visHeight = visH,
                                )
                            )
                        }
                    }
                    zoomTiles = newTiles
                }

                if (rendererError) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = inkColor.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.reader_render_error), style = MaterialTheme.typography.bodyLarge, color = inkColor)
                    }
                } else if (!rendererReady) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.reader_loading_page), style = MaterialTheme.typography.bodyMedium, color = inkColor.copy(alpha = 0.78f))
                        }
                    }
                } else if (readingLayout == ReadingLayout.HORIZONTAL) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = scale <= 1.02f,
                        beyondViewportPageCount = 1,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        pageSpacing = 0.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                    ) { pageIdx ->
                        val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                        val isTurningTop = pageOffset >= 0f
                        val absOffset = abs(pageOffset)
                        val curveFactor = sin(absOffset.toDouble() * PI).toFloat()

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isTurningTop) 2f - absOffset else 1f - absOffset)
                                .graphicsLayer {
                                    // Pin pages onto one stacked book frame, then curl the top page around the left spine
                                    translationX = size.width * pageOffset
                                    cameraDistance = 18f * density.density
                                    if (isTurningTop) {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        rotationY = -pageOffset * 106f
                                        val fadeOut = if (pageOffset > 0.78f) {
                                            1f - ((pageOffset - 0.78f) / 0.22f)
                                        } else 1f
                                        alpha = fadeOut.coerceIn(0f, 1f)
                                        shadowElevation = (curveFactor * 18f).dp.toPx()
                                    } else {
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        rotationY = 0f
                                        val underScale = 0.985f + 0.015f * (1f - absOffset)
                                        scaleX = underScale
                                        scaleY = underScale
                                        alpha = 1f
                                        shadowElevation = 0f
                                    }
                                }
                                .padding(top = 74.dp, bottom = 68.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                PdfPageItem(
                                    renderer = renderer,
                                    pageIndex = pageIdx,
                                    targetWidthPx = baseTargetWidthPx,
                                    colorFilter = pageColorFilter,
                                    inkColor = inkColor,
                                    pageBgColor = bgColor,
                                )

                                // Curved paper shading + edge highlight on the turning top page
                                if (isTurningTop && absOffset > 0.005f) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    0f to Color.Black.copy(alpha = 0.14f * curveFactor),
                                                    0.35f to Color.Transparent,
                                                    0.72f to Color.White.copy(alpha = 0.20f * curveFactor),
                                                    0.93f to Color.Black.copy(alpha = 0.12f * curveFactor),
                                                    1f to Color.Black.copy(alpha = 0.30f * curveFactor),
                                                )
                                            ),
                                    )
                                }

                                // Soft cast shadow falling onto the revealed page underneath
                                if (!isTurningTop && absOffset > 0.005f) {
                                    val shadowAlpha = (absOffset * 0.42f).coerceIn(0f, 0.42f)
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    0f to Color.Black.copy(alpha = shadowAlpha),
                                                    0.45f to Color.Black.copy(alpha = shadowAlpha * 0.48f),
                                                    1f to Color.Transparent,
                                                )
                                            ),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = scale <= 1.02f,
                        contentPadding = PaddingValues(top = 74.dp, bottom = 68.dp, start = 8.dp, end = 8.dp),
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
                            DisposableEffect(pageIdx) {
                                onDispose { pageUnscaledRects.remove(pageIdx) }
                            }
                            PdfPageItem(
                                renderer = renderer,
                                pageIndex = pageIdx,
                                targetWidthPx = baseTargetWidthPx,
                                colorFilter = pageColorFilter,
                                inkColor = inkColor,
                                pageBgColor = bgColor,
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInParent()
                                    pageUnscaledRects[pageIdx] = Rect(
                                        left = pos.x,
                                        top = pos.y,
                                        right = pos.x + coords.size.width.toFloat(),
                                        bottom = pos.y + coords.size.height.toFloat(),
                                    )
                                },
                            )
                        }
                    }
                }

                // Crisp 1:1 physical-pixel vector tile overlay rendered ABOVE the zoomed transform
                if (zoomTiles.isNotEmpty() && !isGesturing && scale > 1.15f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        zoomTiles.forEach { tile ->
                            if (!tile.bitmap.isRecycled) {
                                drawImage(
                                    image = tile.bitmap.asImageBitmap(),
                                    dstOffset = IntOffset(tile.visLeft, tile.visTop),
                                    dstSize = IntSize(tile.visWidth, tile.visHeight),
                                    filterQuality = FilterQuality.High,
                                    colorFilter = pageColorFilter,
                                )
                            }
                        }
                    }
                }

                // Tappable floating page pill when chrome is hidden -> opens Go to Page dialog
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
                        color = barColor.copy(alpha = 0.9f),
                        border = BorderStroke(0.5.dp, inkColor.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showGoToPageDialog = true }
                            .testTag("reader_floating_page_pill"),
                    ) {
                        Text(
                            text = "${(currentPage + 1).toBengaliDigits()} / ${pageCount.toBengaliDigits()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = inkColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // Zoom reset chip
                AnimatedVisibility(
                    visible = scale > 1.15f,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 70.dp, end = 16.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                zoomTiles = emptyList()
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
                            Icon(Icons.Rounded.ZoomOutMap, contentDescription = stringResource(R.string.cd_zoom_reset), tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("${(scale * 100).roundToInt().toBengaliDigits()}%", style = MaterialTheme.typography.labelSmall, color = Color.White)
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
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = inkColor)
                        }

                        // Tapping page subtitle opens Go to Page dialog
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showGoToPageDialog = true }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("reader_goto_page_trigger"),
                        ) {
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.titleSmall.copy(color = inkColor, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stringResource(R.string.chapter_prefix)} ${formatChapterBadge(state.activeIndex)} • ${stringResource(R.string.format_page_of, (currentPage + 1).toBengaliDigits(), pageCount.coerceAtLeast(1).toBengaliDigits())} ▾",
                                style = MaterialTheme.typography.labelSmall,
                                color = inkColor.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }

                        // Chapter Notes button with subtle dot badge when chapter has notes
                        IconButton(
                            onClick = { showNotesSheet = true },
                            modifier = Modifier.testTag("reader_notes_button"),
                        ) {
                            Box {
                                Icon(Icons.Outlined.NoteAlt, contentDescription = "নোট", tint = inkColor, modifier = Modifier.size(21.dp))
                                if (state.chapterNotes.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { viewModel.toggleBookmark(chapter, currentPage) },
                            modifier = Modifier.testTag("reader_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(if (isBookmarked) R.string.cd_bookmark_saved else R.string.cd_bookmark),
                                tint = if (isBookmarked) AntiqueGold else inkColor,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        // Reader Settings (Day/Sepia/Night + Scroll/Swipe + Keep Screen On)
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("reader_settings_button"),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "পড়ার সেটিংস", tint = inkColor, modifier = Modifier.size(21.dp))
                        }
                    }
                }
            }

            // Animated Ultra-Slim Bottom Reader Bar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    color = barColor.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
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
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showChapterSheet = true }
                                .testTag("reader_chapters_sheet_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.FormatListBulleted, contentDescription = stringResource(R.string.cd_chapter_list), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.reader_chapters),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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

            // Snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (chromeVisible) 68.dp else 44.dp),
            )

            // Go to Page dialog
            if (showGoToPageDialog) {
                GoToPageDialog(
                    currentPage = currentPage,
                    pageCount = pageCount.coerceAtLeast(1),
                    onDismiss = { showGoToPageDialog = false },
                    onJumpToPage = { pageIdx ->
                        showGoToPageDialog = false
                        jumpToPage(pageIdx)
                    },
                )
            }

            // Chapter Notes sheet
            if (showNotesSheet) {
                ChapterNotesSheet(
                    chapterTitle = chapter.title,
                    currentPage = currentPage,
                    notes = state.chapterNotes,
                    onSaveNote = { content, existing ->
                        viewModel.saveNote(chapter, existing?.pageIndex ?: currentPage, content, existing)
                    },
                    onDeleteNote = viewModel::deleteNote,
                    onJumpToPage = jumpToPage,
                    onDismiss = { showNotesSheet = false },
                )
            }

            // Reader Settings sheet (Theme / Scroll vs Swipe / Keep Screen On / Page-turn Sound)
            if (showSettingsSheet) {
                ReaderSettingsSheet(
                    readerMode = readerMode,
                    readingLayout = readingLayout,
                    keepScreenOn = state.keepScreenOn,
                    pageTurnSoundEnabled = state.pageTurnSoundEnabled,
                    onSelectMode = viewModel::setReaderMode,
                    onSelectLayout = viewModel::setReadingLayout,
                    onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                    onTogglePageTurnSound = viewModel::setPageTurnSoundEnabled,
                    onDismiss = { showSettingsSheet = false },
                )
            }

            // Quick Chapter Switcher Bottom Sheet with favorite star toggles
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
                                SheetChapterRow(
                                    chapter = ch,
                                    index = idx,
                                    isActive = ch.id == chapter.id,
                                    onToggleFavorite = { viewModel.toggleFavorite(ch) },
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
    modifier: Modifier = Modifier,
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
        modifier = modifier.fillMaxWidth(),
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
                filterQuality = FilterQuality.High,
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
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = inkColor.copy(alpha = 0.45f))
                    Text("পৃষ্ঠা ${(pageIndex + 1).toBengaliDigits()}", style = MaterialTheme.typography.labelSmall, color = inkColor.copy(alpha = 0.5f))
                }
            }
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
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (isLeadingIcon) Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1)
            if (!isLeadingIcon) Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SheetChapterRow(
    chapter: ChapterEntity,
    index: Int,
    isActive: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = formatChapterBadge(index),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium),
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
                Icon(Icons.Rounded.CheckCircle, contentDescription = stringResource(R.string.status_completed), tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (chapter.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = "প্রিয় অধ্যায়",
                    tint = if (chapter.isFavorite) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
