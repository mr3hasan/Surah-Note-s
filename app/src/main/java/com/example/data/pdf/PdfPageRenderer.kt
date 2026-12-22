package com.example.data.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import kotlin.math.roundToInt

/**
 * Thread-safe wrapper around Android's native PdfRenderer with:
 * 1. Supersampled full-page LRU Bitmap cache for crisp 100% reading.
 * 2. Viewport vector tile rendering via Matrix so zoomed text stays razor-sharp at up to 500% zoom
 *    while keeping memory strictly bounded to a single screen-sized bitmap.
 */
class PdfPageRenderer(filePath: String) : Closeable {
    private val file = File(filePath)
    private val mutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var isClosed = false

    private val cacheSizeKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 6L)
        .toInt()
        .coerceIn(16 * 1024, 96 * 1024)

    private val bitmapCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val aspectRatioCache = mutableMapOf<Int, Float>()

    @Volatile
    var pageCount: Int = 0
        private set

    suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isClosed) return@withContext false
            if (renderer != null) return@withContext true
            if (!file.exists()) return@withContext false
            try {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(pfd)
                fileDescriptor = pfd
                renderer = r
                pageCount = r.pageCount
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun getCachedPage(pageIndex: Int, targetWidthPx: Int): Bitmap? {
        return bitmapCache.get(cacheKey(pageIndex, targetWidthPx.coerceIn(480, 2200)))
    }

    fun getCachedAspectRatio(pageIndex: Int): Float? = synchronized(aspectRatioCache) {
        aspectRatioCache[pageIndex]
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val clampedWidth = targetWidthPx.coerceIn(480, 2200)
        val key = cacheKey(pageIndex, clampedWidth)
        bitmapCache.get(key)?.let { return@withContext it }

        mutex.withLock {
            if (isClosed) return@withContext null
            bitmapCache.get(key)?.let { return@withContext it }
            val activeRenderer = renderer ?: return@withContext null
            if (pageIndex < 0 || pageIndex >= activeRenderer.pageCount) return@withContext null

            try {
                activeRenderer.openPage(pageIndex).use { page ->
                    val ratio = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                    synchronized(aspectRatioCache) {
                        aspectRatioCache[pageIndex] = ratio
                    }
                    // Keep total bitmap height bounded for safety while maximizing sharpness
                    val maxHeightPx = 3800
                    var renderW = clampedWidth
                    var renderH = (renderW * ratio).roundToInt().coerceAtLeast(300)
                    if (renderH > maxHeightPx) {
                        val fit = maxHeightPx.toFloat() / renderH.toFloat()
                        renderW = (renderW * fit).roundToInt().coerceAtLeast(480)
                        renderH = maxHeightPx
                    }

                    val bitmap = createBitmapSafe(renderW, renderH) ?: return@withContext null
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmapCache.put(key, bitmap)
                    bitmap
                }
            } catch (_: OutOfMemoryError) {
                bitmapCache.evictAll()
                null
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Renders ONLY the visible normalized region [cropLeft..cropRight, cropTop..cropBottom]
     * directly from PDF vector data at crisp native display pixel density.
     */
    suspend fun renderRegionTile(
        pageIndex: Int,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        outWidthPx: Int,
        outHeightPx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safeL = cropLeft.coerceIn(0f, 0.999f)
        val safeT = cropTop.coerceIn(0f, 0.999f)
        val safeR = cropRight.coerceIn(safeL + 0.001f, 1f)
        val safeB = cropBottom.coerceIn(safeT + 0.001f, 1f)

        val maxEdgePx = 2200
        var bmpW = outWidthPx.coerceAtLeast(64)
        var bmpH = outHeightPx.coerceAtLeast(64)
        val longest = maxOf(bmpW, bmpH)
        if (longest > maxEdgePx) {
            val downscale = maxEdgePx.toFloat() / longest.toFloat()
            bmpW = (bmpW * downscale).roundToInt().coerceAtLeast(64)
            bmpH = (bmpH * downscale).roundToInt().coerceAtLeast(64)
        }

        mutex.withLock {
            if (isClosed) return@withContext null
            val activeRenderer = renderer ?: return@withContext null
            if (pageIndex < 0 || pageIndex >= activeRenderer.pageCount) return@withContext null

            try {
                activeRenderer.openPage(pageIndex).use { page ->
                    val srcLeft = safeL * page.width.toFloat()
                    val srcTop = safeT * page.height.toFloat()
                    val srcW = ((safeR - safeL) * page.width.toFloat()).coerceAtLeast(1f)
                    val srcH = ((safeB - safeT) * page.height.toFloat()).coerceAtLeast(1f)

                    val bitmap = createBitmapSafe(bmpW, bmpH) ?: return@withContext null
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)

                    val matrix = Matrix().apply {
                        postTranslate(-srcLeft, -srcTop)
                        postScale(bmpW.toFloat() / srcW, bmpH.toFloat() / srcH)
                    }
                    page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            } catch (_: OutOfMemoryError) {
                bitmapCache.evictAll()
                null
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun createBitmapSafe(width: Int, height: Int): Bitmap? {
        return try {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        } catch (_: OutOfMemoryError) {
            bitmapCache.evictAll()
            try {
                Bitmap.createBitmap(
                    (width * 0.75f).roundToInt().coerceAtLeast(64),
                    (height * 0.75f).roundToInt().coerceAtLeast(64),
                    Bitmap.Config.ARGB_8888,
                )
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }

    private fun cacheKey(pageIndex: Int, widthPx: Int): String = "${pageIndex}_$widthPx"

    override fun close() {
        isClosed = true
        try {
            renderer?.close()
        } catch (_: Exception) {
        }
        try {
            fileDescriptor?.close()
        } catch (_: Exception) {
        }
        renderer = null
        fileDescriptor = null
        bitmapCache.evictAll()
    }
}
