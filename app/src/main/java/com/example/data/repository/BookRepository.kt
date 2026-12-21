package com.example.data.repository

import android.net.Uri
import com.example.data.backup.BackupManager
import com.example.data.backup.RestoreSummary
import com.example.data.local.AchievementBadge
import com.example.data.local.BookEntity
import com.example.data.local.BookWithSummary
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterNoteEntity
import com.example.data.local.DailyBarPoint
import com.example.data.local.LibraryDao
import com.example.data.local.ReaderRankInfo
import com.example.data.local.ReadingStatsSummary
import com.example.data.pdf.ImportProgress
import com.example.data.pdf.ImportResult
import com.example.data.pdf.PdfImportEngine
import com.example.ui.theme.CoverPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BookRepository(
    private val dao: LibraryDao,
    private val importEngine: PdfImportEngine,
    private val backupManager: BackupManager,
) {
    private val dateFormatter: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private fun todayKey(): String = dateFormatter.get()!!.format(Calendar.getInstance().time)

    private fun bengaliDayShort(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.SATURDAY -> "শনি"
        Calendar.SUNDAY -> "রবি"
        Calendar.MONDAY -> "সোম"
        Calendar.TUESDAY -> "মঙ্গল"
        Calendar.WEDNESDAY -> "বুধ"
        Calendar.THURSDAY -> "বৃহ"
        Calendar.FRIDAY -> "শুক্র"
        else -> ""
    }

    val booksWithSummaries: Flow<List<BookWithSummary>> = combine(
        dao.observeAllBooks(),
        dao.observeAllChapters(),
        dao.observeAllNotes(),
    ) { books, chapters, notes ->
        val byBook = chapters.groupBy { it.bookId }
        val notesByBook = notes.groupBy { it.bookId }
        books.map { book ->
            val bookChapters = byBook[book.id].orEmpty()
            val totalPages = bookChapters.sumOf { it.pageCount }
            val completed = bookChapters.count { it.isCompleted }
            val favCount = bookChapters.count { it.isFavorite }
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
                favoriteCount = favCount,
                noteCount = notesByBook[book.id]?.size ?: 0,
            )
        }
    }

    val favoriteChapters: Flow<List<ChapterEntity>> = dao.observeFavoriteChapters()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()
    val allNotes: Flow<List<ChapterNoteEntity>> = dao.observeAllNotes()

    fun observeReadingStats(dailyGoalMinutesFlow: Flow<Int>): Flow<ReadingStatsSummary> = combine(
        dao.observeAllDailyStats(),
        dao.observeAllChapters(),
        dao.observeAllBooks(),
        dailyGoalMinutesFlow,
    ) { statsList, chapters, books, dailyGoalMinutes ->
        val statsMap = statsList.associateBy { it.dateKey }
        val fmt = dateFormatter.get()!!
        val today = fmt.format(Calendar.getInstance().time)
        val todayStat = statsMap[today]
        val todayPages = todayStat?.pagesRead ?: 0
        val todaySeconds = todayStat?.readingSeconds ?: 0L

        val lastSevenDays = (6 downTo 0).map { offset ->
            val dayCal = Calendar.getInstance()
            dayCal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = fmt.format(dayCal.time)
            val stat = statsMap[key]
            DailyBarPoint(
                dateKey = key,
                dayLabel = bengaliDayShort(dayCal.get(Calendar.DAY_OF_WEEK)),
                pages = stat?.pagesRead ?: 0,
                seconds = stat?.readingSeconds ?: 0L,
                isToday = offset == 0,
            )
        }

        val lastThirtyDays = (29 downTo 0).map { offset ->
            val dayCal = Calendar.getInstance()
            dayCal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = fmt.format(dayCal.time)
            val stat = statsMap[key]
            DailyBarPoint(
                dateKey = key,
                dayLabel = bengaliDayShort(dayCal.get(Calendar.DAY_OF_WEEK)),
                pages = stat?.pagesRead ?: 0,
                seconds = stat?.readingSeconds ?: 0L,
                isToday = offset == 0,
            )
        }

        fun isActiveDay(dateKey: String): Boolean {
            val s = statsMap[dateKey] ?: return false
            return s.pagesRead > 0 || s.readingSeconds >= 10L
        }

        // Current streak (ending today or yesterday)
        var currentStreak = 0
        val streakCal = Calendar.getInstance()
        if (!isActiveDay(today)) {
            streakCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val key = fmt.format(streakCal.time)
            if (isActiveDay(key)) {
                currentStreak++
                streakCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        // Longest streak across all recorded active days
        val activeKeys = statsList
            .filter { it.pagesRead > 0 || it.readingSeconds >= 10L }
            .map { it.dateKey }
            .distinct()
            .sorted()
        var longestStreak = 0
        var runningStreak = 0
        var prevCal: Calendar? = null
        for (key in activeKeys) {
            val parsed = runCatching { fmt.parse(key) }.getOrNull() ?: continue
            val c = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (prevCal != null) {
                val expected = (prevCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                if (fmt.format(expected.time) == key) {
                    runningStreak++
                } else {
                    runningStreak = 1
                }
            } else {
                runningStreak = 1
            }
            if (runningStreak > longestStreak) longestStreak = runningStreak
            prevCal = c
        }
        longestStreak = maxOf(longestStreak, currentStreak)

        val totalPagesRead = statsList.sumOf { it.pagesRead }
        val totalSecondsRead = statsList.sumOf { it.readingSeconds }
        val completedChapters = chapters.count { it.isCompleted }
        val chaptersStartedOrDone = chapters.count { it.isCompleted || it.lastReadPage > 0 }
        val booksStartedCount = chapters
            .filter { it.isCompleted || it.lastReadPage > 0 }
            .map { it.bookId }
            .distinct()
            .size

        val rankInfo = computeRankInfo(completedChapters)
        val badges = buildBadges(
            chaptersRead = maxOf(completedChapters, chaptersStartedOrDone.coerceAtMost(if (chaptersStartedOrDone > 0) 1 else 0)),
            completedChapters = completedChapters,
            booksStarted = booksStartedCount,
            longestStreak = longestStreak,
            totalSeconds = totalSecondsRead,
        )

        ReadingStatsSummary(
            todayPages = todayPages,
            todaySeconds = todaySeconds,
            dailyGoalMinutes = dailyGoalMinutes,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalPagesRead = totalPagesRead,
            totalSecondsRead = totalSecondsRead,
            totalChaptersCompleted = completedChapters,
            totalChaptersCount = chapters.size,
            totalBooksCount = books.size,
            booksStartedCount = booksStartedCount,
            rankInfo = rankInfo,
            lastSevenDays = lastSevenDays,
            lastThirtyDays = lastThirtyDays,
            badges = badges,
        )
    }

    private fun computeRankInfo(completedChapters: Int): ReaderRankInfo {
        return when {
            completedChapters < 5 -> ReaderRankInfo(
                currentRankTitle = "নবীন পাঠক",
                nextRankTitle = "পাঠক",
                remainingToNext = 5 - completedChapters,
                progressFraction = completedChapters / 5f,
            )
            completedChapters < 15 -> ReaderRankInfo(
                currentRankTitle = "পাঠক",
                nextRankTitle = "নিয়মিত পাঠক",
                remainingToNext = 15 - completedChapters,
                progressFraction = (completedChapters - 5) / 10f,
            )
            completedChapters < 40 -> ReaderRankInfo(
                currentRankTitle = "নিয়মিত পাঠক",
                nextRankTitle = "বিদ্বান পাঠক",
                remainingToNext = 40 - completedChapters,
                progressFraction = (completedChapters - 15) / 25f,
            )
            completedChapters < 100 -> ReaderRankInfo(
                currentRankTitle = "বিদ্বান পাঠক",
                nextRankTitle = "গ্রন্থসাধক",
                remainingToNext = 100 - completedChapters,
                progressFraction = (completedChapters - 40) / 60f,
            )
            else -> ReaderRankInfo(
                currentRankTitle = "গ্রন্থসাধক",
                nextRankTitle = null,
                remainingToNext = 0,
                progressFraction = 1f,
            )
        }
    }

    private fun buildBadges(
        chaptersRead: Int,
        completedChapters: Int,
        booksStarted: Int,
        longestStreak: Int,
        totalSeconds: Long,
    ): List<AchievementBadge> = listOf(
        AchievementBadge("first_chapter", "প্রথম পাতা", "প্রথম অধ্যায় পড়ুন", chaptersRead >= 1),
        AchievementBadge("ch_10", "১০ অধ্যায়", "১০টি অধ্যায় পড়ুন", completedChapters >= 10),
        AchievementBadge("ch_50", "৫০ অধ্যায়", "৫০টি অধ্যায় পড়ুন", completedChapters >= 50),
        AchievementBadge("ch_100", "শতাধ্যায়ী", "১০০টি অধ্যায় পড়ুন", completedChapters >= 100),
        AchievementBadge("books_3", "তিন বইয়ের পাঠক", "৩টি আলাদা বই পড়ুন", booksStarted >= 3),
        AchievementBadge("books_10", "বইপোকা", "১০টি আলাদা বই পড়ুন", booksStarted >= 10),
        AchievementBadge("streak_3", "টানা ৩ দিন", "টানা ৩ দিন পড়ুন", longestStreak >= 3),
        AchievementBadge("streak_7", "টানা ৭ দিন", "টানা ৭ দিন পড়ুন", longestStreak >= 7),
        AchievementBadge("streak_30", "টানা ৩০ দিন", "টানা ৩০ দিন পড়ুন", longestStreak >= 30),
        AchievementBadge("time_1h", "১ ঘণ্টা", "মোট ১ ঘণ্টা পড়ুন", totalSeconds >= 3600L),
        AchievementBadge("time_10h", "১০ ঘণ্টা", "মোট ১০ ঘণ্টা পড়ুন", totalSeconds >= 36000L),
        AchievementBadge("time_50h", "৫০ ঘণ্টা", "মোট ৫০ ঘণ্টা পড়ুন", totalSeconds >= 180000L),
    )

    fun observeBook(bookId: Long): Flow<BookEntity?> = dao.observeBook(bookId)

    fun observeChapters(bookId: Long): Flow<List<ChapterEntity>> = dao.observeChaptersForBook(bookId)

    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForBook(bookId)

    fun observeBookmarksForChapter(chapterId: Long): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForChapter(chapterId)

    fun observeNotesForBook(bookId: Long): Flow<List<ChapterNoteEntity>> =
        dao.observeNotesForBook(bookId)

    fun observeNotesForChapter(chapterId: Long): Flow<List<ChapterNoteEntity>> =
        dao.observeNotesForChapter(chapterId)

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
        val result = importEngine.importFromPdfUris(
            uris,
            targetDir = null,
            customTitle = customTitle,
            onProgress = onProgress,
        )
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

    suspend fun updateBookCategory(bookId: Long, category: String) {
        dao.updateBookCategory(bookId, category.trim())
    }

    suspend fun renameChapter(chapterId: Long, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) {
            dao.renameChapterAndBookmarks(chapterId, cleaned)
        }
    }

    suspend fun toggleChapterFavorite(chapterId: Long, isFavorite: Boolean) {
        dao.setChapterFavorite(chapterId, isFavorite)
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
        val pageChanged = existing != null && safePage != existing.lastReadPage
        dao.updateChapterProgress(chapterId, safePage, isCompleted)
        dao.updateBookProgress(bookId, chapterId, safePage, System.currentTimeMillis())
        if (pageChanged) {
            dao.incrementDailyPages(todayKey(), 1)
        }
    }

    suspend fun recordReadingSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        dao.incrementDailySeconds(todayKey(), deltaSeconds)
    }

    suspend fun resetReadingData() {
        dao.resetReadingData()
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

    suspend fun saveNote(
        bookId: Long,
        chapterId: Long,
        chapterTitle: String,
        pageIndex: Int,
        content: String,
        existingNote: ChapterNoteEntity? = null,
    ) {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return
        val now = System.currentTimeMillis()
        if (existingNote != null) {
            dao.updateNote(existingNote.copy(content = cleaned, updatedAt = now))
        } else {
            dao.insertNote(
                ChapterNoteEntity(
                    bookId = bookId,
                    chapterId = chapterId,
                    pageIndex = pageIndex,
                    chapterTitle = chapterTitle,
                    content = cleaned,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        }
    }

    suspend fun deleteNote(noteId: Long) = dao.deleteNote(noteId)

    suspend fun exportBackup(uri: Uri, dailyGoalMinutes: Int): Result<Unit> =
        backupManager.exportToUri(uri, dailyGoalMinutes)

    suspend fun restoreBackup(
        uri: Uri,
        onDailyGoalRestored: suspend (Int) -> Unit,
    ): Result<RestoreSummary> = backupManager.importFromUri(uri, onDailyGoalRestored)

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
