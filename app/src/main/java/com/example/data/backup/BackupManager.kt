package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.DailyReadingStatEntity
import com.example.data.local.LibraryDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RestoreSummary(
    val booksMatched: Int,
    val chaptersUpdated: Int,
    val bookmarksRestored: Int,
    val notesRestored: Int,
    val statsRestored: Int,
)

class BackupManager(
    private val context: Context,
    private val dao: LibraryDao,
) {
    suspend fun exportToUri(uri: Uri, dailyGoalMinutes: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val books = dao.getAllBooks()
            val chapters = dao.getAllChapters().groupBy { it.bookId }
            val bookmarks = dao.getAllBookmarks().groupBy { it.chapterId }
            val notes = dao.getAllNotes().groupBy { it.chapterId }
            val stats = dao.getAllDailyStats()

            val root = JSONObject().apply {
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("dailyGoalMinutes", dailyGoalMinutes)

                val booksArray = JSONArray()
                books.forEach { book ->
                    val bookObj = JSONObject().apply {
                        put("title", book.title)
                        put("sourceFileName", book.sourceFileName)
                        put("category", book.category)
                        put("lastReadPage", book.lastReadPage)
                        put("lastOpenedAt", book.lastOpenedAt)

                        val chList = chapters[book.id].orEmpty()
                        val lastChName = chList.find { it.id == book.lastChapterId }?.originalFileName
                        if (lastChName != null) put("lastChapterOriginalFileName", lastChName)

                        val chArray = JSONArray()
                        chList.forEach { ch ->
                            val chObj = JSONObject().apply {
                                put("title", ch.title)
                                put("originalFileName", ch.originalFileName)
                                put("orderIndex", ch.orderIndex)
                                put("lastReadPage", ch.lastReadPage)
                                put("isCompleted", ch.isCompleted)
                                put("isFavorite", ch.isFavorite)

                                val bmArray = JSONArray()
                                bookmarks[ch.id].orEmpty().forEach { bm ->
                                    bmArray.put(
                                        JSONObject().apply {
                                            put("pageIndex", bm.pageIndex)
                                            put("createdAt", bm.createdAt)
                                        }
                                    )
                                }
                                put("bookmarks", bmArray)

                                val noteArray = JSONArray()
                                notes[ch.id].orEmpty().forEach { note ->
                                    noteArray.put(
                                        JSONObject().apply {
                                            put("pageIndex", note.pageIndex)
                                            put("content", note.content)
                                            put("createdAt", note.createdAt)
                                            put("updatedAt", note.updatedAt)
                                        }
                                    )
                                }
                                put("notes", noteArray)
                            }
                            chArray.put(chObj)
                        }
                        put("chapters", chArray)
                    }
                    booksArray.put(bookObj)
                }
                put("books", booksArray)

                val statsArray = JSONArray()
                stats.forEach { s ->
                    statsArray.put(
                        JSONObject().apply {
                            put("dateKey", s.dateKey)
                            put("pagesRead", s.pagesRead)
                            put("readingSeconds", s.readingSeconds)
                        }
                    )
                }
                put("dailyStats", statsArray)
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: throw IllegalStateException("Cannot write backup file")
            Unit
        }
    }

    suspend fun importFromUri(
        uri: Uri,
        onDailyGoalRestored: suspend (Int) -> Unit,
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: throw IllegalStateException("Cannot read backup file")
            val root = JSONObject(raw)

            when {
                root.has("dailyGoalMinutes") -> {
                    val goal = root.optInt("dailyGoalMinutes", 10)
                    if (goal in 1..240) onDailyGoalRestored(goal)
                }
                root.has("dailyGoal") -> {
                    val legacy = root.optInt("dailyGoal", 10)
                    if (legacy in 1..240) onDailyGoalRestored(legacy)
                }
            }

            val existingBooks = dao.getAllBooks()
            val existingChapters = dao.getAllChapters().groupBy { it.bookId }

            var booksMatched = 0
            var chaptersUpdated = 0
            var bookmarksRestored = 0
            var notesRestored = 0
            var statsRestored = 0

            val booksArray = root.optJSONArray("books") ?: JSONArray()
            for (i in 0 until booksArray.length()) {
                val bookObj = booksArray.getJSONObject(i)
                val sourceName = bookObj.optString("sourceFileName")
                val bookTitle = bookObj.optString("title")
                val matchedBook = existingBooks.find {
                    (sourceName.isNotEmpty() && it.sourceFileName == sourceName) ||
                        it.title.equals(bookTitle, ignoreCase = true)
                } ?: continue
                booksMatched++

                val category = bookObj.optString("category", "")
                if (category.isNotBlank()) {
                    dao.updateBookCategory(matchedBook.id, category)
                }

                val localChapters = existingChapters[matchedBook.id].orEmpty()
                val chArray = bookObj.optJSONArray("chapters") ?: JSONArray()
                var restoredLastChapterId: Long? = null
                val lastChOrig = bookObj.optString("lastChapterOriginalFileName", "")

                for (j in 0 until chArray.length()) {
                    val chObj = chArray.getJSONObject(j)
                    val origName = chObj.optString("originalFileName")
                    val orderIdx = chObj.optInt("orderIndex", -1)
                    val matchedChapter = localChapters.find {
                        (origName.isNotEmpty() && it.originalFileName == origName)
                    } ?: localChapters.find { it.orderIndex == orderIdx } ?: continue

                    val lastPage = chObj.optInt("lastReadPage", matchedChapter.lastReadPage)
                        .coerceIn(0, (matchedChapter.pageCount - 1).coerceAtLeast(0))
                    val completed = chObj.optBoolean("isCompleted", false) || matchedChapter.isCompleted
                    val favorite = chObj.optBoolean("isFavorite", false) || matchedChapter.isFavorite
                    val title = chObj.optString("title", matchedChapter.title)

                    dao.updateChapter(
                        matchedChapter.copy(
                            title = title.ifBlank { matchedChapter.title },
                            lastReadPage = maxOf(lastPage, matchedChapter.lastReadPage),
                            isCompleted = completed,
                            isFavorite = favorite,
                        )
                    )
                    if (title.isNotBlank() && title != matchedChapter.title) {
                        dao.syncBookmarkChapterTitle(matchedChapter.id, title)
                        dao.syncNoteChapterTitle(matchedChapter.id, title)
                    }
                    chaptersUpdated++

                    if (lastChOrig.isNotEmpty() && matchedChapter.originalFileName == lastChOrig) {
                        restoredLastChapterId = matchedChapter.id
                    }

                    val bmArray = chObj.optJSONArray("bookmarks") ?: JSONArray()
                    for (k in 0 until bmArray.length()) {
                        val bmObj = bmArray.getJSONObject(k)
                        val pageIndex = bmObj.optInt("pageIndex", 0)
                            .coerceIn(0, (matchedChapter.pageCount - 1).coerceAtLeast(0))
                        if (dao.findBookmark(matchedChapter.id, pageIndex) == null) {
                            dao.insertBookmark(
                                BookmarkEntity(
                                    bookId = matchedBook.id,
                                    chapterId = matchedChapter.id,
                                    pageIndex = pageIndex,
                                    chapterTitle = title.ifBlank { matchedChapter.title },
                                    createdAt = bmObj.optLong("createdAt", System.currentTimeMillis()),
                                )
                            )
                            bookmarksRestored++
                        }
                    }

                    val noteArray = chObj.optJSONArray("notes") ?: JSONArray()
                    for (n in 0 until noteArray.length()) {
                        val noteObj = noteArray.getJSONObject(n)
                        val content = noteObj.optString("content").trim()
                        if (content.isEmpty()) continue
                        val pageIndex = noteObj.optInt("pageIndex", 0)
                            .coerceIn(0, (matchedChapter.pageCount - 1).coerceAtLeast(0))
                        if (dao.findDuplicateNote(matchedChapter.id, pageIndex, content) == null) {
                            dao.insertNote(
                                ChapterNoteEntity(
                                    bookId = matchedBook.id,
                                    chapterId = matchedChapter.id,
                                    pageIndex = pageIndex,
                                    chapterTitle = title.ifBlank { matchedChapter.title },
                                    content = content,
                                    createdAt = noteObj.optLong("createdAt", System.currentTimeMillis()),
                                    updatedAt = noteObj.optLong("updatedAt", System.currentTimeMillis()),
                                )
                            )
                            notesRestored++
                        }
                    }
                }

                if (restoredLastChapterId != null) {
                    val lastPage = bookObj.optInt("lastReadPage", 0).coerceAtLeast(0)
                    dao.updateBookProgress(
                        matchedBook.id,
                        restoredLastChapterId,
                        lastPage,
                        bookObj.optLong("lastOpenedAt", System.currentTimeMillis()),
                    )
                }
            }

            val statsArray = root.optJSONArray("dailyStats") ?: JSONArray()
            for (s in 0 until statsArray.length()) {
                val statObj = statsArray.getJSONObject(s)
                val dateKey = statObj.optString("dateKey")
                val pages = statObj.optInt("pagesRead", 0)
                val seconds = statObj.optLong("readingSeconds", 0L).coerceAtLeast(0L)
                if (dateKey.isNotBlank() && (pages > 0 || seconds > 0L)) {
                    val existing = dao.getDailyStat(dateKey)
                    val mergedPages = maxOf(existing?.pagesRead ?: 0, pages)
                    val mergedSeconds = maxOf(existing?.readingSeconds ?: 0L, seconds)
                    dao.upsertDailyStat(
                        DailyReadingStatEntity(
                            dateKey = dateKey,
                            pagesRead = mergedPages,
                            readingSeconds = mergedSeconds,
                        )
                    )
                    statsRestored++
                }
            }

            RestoreSummary(
                booksMatched = booksMatched,
                chaptersUpdated = chaptersUpdated,
                bookmarksRestored = bookmarksRestored,
                notesRestored = notesRestored,
                statsRestored = statsRestored,
            )
        }
    }
}
