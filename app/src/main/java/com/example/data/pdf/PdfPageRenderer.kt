package com.example.data.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File

/**
 * Thread-safe wrapper around Android's native PdfRenderer with an in-memory LRU Bitmap cache.
 * Ensures only one PdfRenderer.Page is open at a time and caps memory usage cleanly.
 */
class PdfPageRenderer(filePath: String) : Closeable {
    private val file = File(filePath)
    private val mutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var isClosed = false

    private val cacheSizeKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(12 * 1024, 64 * 1024)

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
        return bitmapCache.get(cacheKey(pageIndex, targetWidthPx))
    }

    fun getCachedAspectRatio(pageIndex: Int): Float? = synchronized(aspectRatioCache) {
        aspectRatioCache[pageIndex]
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val clampedWidth = targetWidthPx.coerceIn(480, 1800)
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
                    val heightPx = (clampedWidth * ratio).toInt().coerceIn(300, 3200)
                    val bitmap = Bitmap.createBitmap(clampedWidth, heightPx, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmapCache.put(key, bitmap)
                    bitmap
                }
            } catch (_: Exception) {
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
