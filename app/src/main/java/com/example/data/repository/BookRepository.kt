package com.example.data.repository

import android.net.Uri
import com.example.data.local.BookEntity
import com.example.data.local.BookWithSummary
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.LibraryDao
import com.example.data.pdf.ImportProgress
import com.example.data.pdf.ImportResult
import com.example.data.pdf.PdfImportEngine
import com.example.ui.theme.CoverPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

class BookRepository(
    private val dao: LibraryDao,
    private val importEngine: PdfImportEngine,
) {
    val booksWithSummaries: Flow<List<BookWithSummary>> = combine(
        dao.observeAllBooks(),
        dao.observeAllChapters(),
    ) { books, chapters ->
        val byBook = chapters.groupBy { it.bookId }
        books.map { book ->
            val bookChapters = byBook[book.id].orEmpty()
            val totalPages = bookChapters.sumOf { it.pageCount }
            val completed = bookChapters.count { it.isCompleted }
            val readPages = bookChapters.sumOf { chapter ->
                when {
                    chapter.isCompleted -> chapter.pageCount
                    chapter.lastReadPage > 0 -> (chapter.lastReadPage + 1).coerceAtMost(chapter.pageCount)
                    else -> 0
                }
            }
            val lastChapterTitle = bookChapters.find { it.id == book.lastChapterId }?.title
                ?: bookChapters.firstOrNull()?.title
            BookWithSummary(
                book = book,
                chapterCount = bookChapters.size,
                totalPages = totalPages,
                completedChapters = completed,
                readPages = readPages,
                lastChapterTitle = lastChapterTitle,
            )
        }
    }

    fun observeBook(bookId: Long): Flow<BookEntity?> = dao.observeBook(bookId)

    fun observeChapters(bookId: Long): Flow<List<ChapterEntity>> = dao.observeChaptersForBook(bookId)

    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForBook(bookId)

    fun observeBookmarksForChapter(chapterId: Long): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForChapter(chapterId)

    suspend fun getBook(bookId: Long): BookEntity? = dao.getBookById(bookId)

    suspend fun getChapters(bookId: Long): List<ChapterEntity> = dao.getChaptersForBook(bookId)

    suspend fun getChapter(chapterId: Long): ChapterEntity? = dao.getChapterById(chapterId)

    suspend fun ensureBundledBookLoaded(
        onProgress: (ImportProgress) -> Unit = {},
    ) {
        val sourceKey = "bundled:chapters"
        if (dao.countBundledBook(sourceKey) > 0) return
        val result = importEngine.loadBundledChaptersIfPresent(onProgress = onProgress)
        if (result is ImportResult.Success) {
            saveImportedBook(result, isBundled = true)
        }
    }

    suspend fun importZipBook(
        uri: Uri,
        customTitle: String? = null,
        onProgress: (ImportProgress) -> Unit = {},
    ): Pair<ImportResult, Long?> {
        val result = importEngine.importFromZipUri(uri, customTitle, onProgress)
        return if (result is ImportResult.Success) {
            val bookId = saveImportedBook(result, isBundled = false)
            result to bookId
        } else {
            result to null
        }
    }

    suspend fun importPdfBook(
        uris: List<Uri>,
        customTitle: String? = null,
        onProgress: (ImportProgress) -> Unit = {},
    ): Pair<ImportResult, Long?> {
        val result = importEngine.importFromPdfUris(uris, targetDir = null, customTitle = customTitle, onProgress = onProgress)
        return if (result is ImportResult.Success) {
            val bookId = saveImportedBook(result, isBundled = false)
            result to bookId
        } else {
            result to null
        }
    }

    suspend fun appendPdfChapters(
        bookId: Long,
        uris: List<Uri>,
        onProgress: (ImportProgress) -> Unit = {},
    ): ImportResult {
        val existing = dao.getChaptersForBook(bookId)
        val existingDir = existing.firstOrNull()?.let {
            importEngine.resolveBookDirFromChapterPath(it.filePath)
        }
        val result = importEngine.importFromPdfUris(uris, targetDir = existingDir, onProgress = onProgress)
        if (result is ImportResult.Success) {
            val startIndex = existing.size
            val newEntities = result.chapters.mapIndexed { idx, file ->
                ChapterEntity(
                    bookId = bookId,
                    title = file.title,
                    originalFileName = file.originalFileName,
                    filePath = file.localFile.absolutePath,
                    orderIndex = startIndex + idx,
                    pageCount = file.pageCount,
                )
            }
            dao.insertChapters(newEntities)
        }
        return result
    }

    private suspend fun saveImportedBook(result: ImportResult.Success, isBundled: Boolean): Long {
        val colorIndex = (System.currentTimeMillis() % CoverPalette.size).toInt().coerceAtLeast(0)
        val bookId = dao.insertBook(
            BookEntity(
                title = result.bookTitle,
                sourceFileName = result.sourceFileName,
                colorIndex = colorIndex,
                isBundled = isBundled,
            )
        )
        val chapters = result.chapters.mapIndexed { index, file ->
            ChapterEntity(
                bookId = bookId,
                title = file.title,
                originalFileName = file.originalFileName,
                filePath = file.localFile.absolutePath,
                orderIndex = index,
                pageCount = file.pageCount,
            )
        }
        val chapterIds = dao.insertChapters(chapters)
        val firstChapterId = chapterIds.firstOrNull()
        if (firstChapterId != null) {
            dao.updateBookProgress(bookId, firstChapterId, 0, System.currentTimeMillis())
        }
        return bookId
    }

    suspend fun renameBook(bookId: Long, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) {
            dao.renameBook(bookId, cleaned)
        }
    }

    suspend fun renameChapter(chapterId: Long, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) {
            dao.renameChapterAndBookmarks(chapterId, cleaned)
        }
    }

    suspend fun moveChapter(bookId: Long, chapterId: Long, delta: Int) {
        val list = dao.getChaptersForBook(bookId).toMutableList()
        val index = list.indexOfFirst { it.id == chapterId }
        if (index == -1) return
        val target = index + delta
        if (target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        dao.reorderChapters(list)
    }

    suspend fun recordReadingProgress(
        bookId: Long,
        chapterId: Long,
        pageIndex: Int,
        pageCount: Int,
    ) {
        val existing = dao.getChapterById(chapterId)
        val safePage = pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        val reachedEnd = pageCount > 0 && safePage >= pageCount - 1
        val isCompleted = (existing?.isCompleted == true) || reachedEnd
        dao.updateChapterProgress(chapterId, safePage, isCompleted)
        dao.updateBookProgress(bookId, chapterId, safePage, System.currentTimeMillis())
    }

    suspend fun toggleBookmark(
        bookId: Long,
        chapterId: Long,
        chapterTitle: String,
        pageIndex: Int,
    ): Boolean {
        val existing = dao.findBookmark(chapterId, pageIndex)
        return if (existing != null) {
            dao.deleteBookmark(existing.id)
            false
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    chapterId = chapterId,
                    pageIndex = pageIndex,
                    chapterTitle = chapterTitle,
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(bookmarkId: Long) = dao.deleteBookmark(bookmarkId)

    suspend fun deleteChapter(chapter: ChapterEntity) = withContext(Dispatchers.IO) {
        dao.deleteChapter(chapter.id)
        importEngine.deleteFileQuietly(chapter.filePath)
        val remaining = dao.getChaptersForBook(chapter.bookId)
        if (remaining.isNotEmpty()) {
            dao.reorderChapters(remaining)
        }
    }

    suspend fun deleteBook(bookId: Long) = withContext(Dispatchers.IO) {
        val chapters = dao.getChaptersForBook(bookId)
        dao.deleteBook(bookId)
        chapters.forEach { chapter ->
            importEngine.deleteFileQuietly(chapter.filePath)
        }
        chapters.firstOrNull()?.let { first ->
            val dir = importEngine.resolveBookDirFromChapterPath(first.filePath)
            if (dir != null && dir.exists()) {
                try {
                    dir.deleteRecursively()
                } catch (_: Exception) {
                }
            }
        }
    }
}
