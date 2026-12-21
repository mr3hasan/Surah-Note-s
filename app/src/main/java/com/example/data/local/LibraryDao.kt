package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM books ORDER BY lastOpenedAt DESC, createdAt DESC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books ORDER BY lastOpenedAt DESC, createdAt DESC")
    suspend fun getAllBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books WHERE isBundled = 1 AND sourceFileName = :sourceName")
    suspend fun countBundledBook(sourceName: String): Int

    @Query("SELECT * FROM chapters ORDER BY bookId ASC, orderIndex ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY bookId ASC, orderIndex ASC")
    suspend fun getAllChapters(): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE isFavorite = 1 ORDER BY bookId ASC, orderIndex ASC")
    fun observeFavoriteChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC")
    fun observeChaptersForBook(bookId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC")
    suspend fun getChaptersForBook(bookId: Long): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterById(chapterId: Long): ChapterEntity?

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE chapterId = :chapterId")
    fun observeBookmarksForChapter(chapterId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE chapterId = :chapterId AND pageIndex = :pageIndex LIMIT 1")
    suspend fun findBookmark(chapterId: Long, pageIndex: Int): BookmarkEntity?

    // Notes
    @Query("SELECT * FROM chapter_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<ChapterNoteEntity>>

    @Query("SELECT * FROM chapter_notes ORDER BY updatedAt DESC")
    suspend fun getAllNotes(): List<ChapterNoteEntity>

    @Query("SELECT * FROM chapter_notes WHERE bookId = :bookId ORDER BY updatedAt DESC")
    fun observeNotesForBook(bookId: Long): Flow<List<ChapterNoteEntity>>

    @Query("SELECT * FROM chapter_notes WHERE chapterId = :chapterId ORDER BY updatedAt DESC")
    fun observeNotesForChapter(chapterId: Long): Flow<List<ChapterNoteEntity>>

    @Query("SELECT * FROM chapter_notes WHERE chapterId = :chapterId AND pageIndex = :pageIndex AND content = :content LIMIT 1")
    suspend fun findDuplicateNote(chapterId: Long, pageIndex: Int, content: String): ChapterNoteEntity?

    // Daily stats
    @Query("SELECT * FROM daily_reading_stats ORDER BY dateKey DESC")
    fun observeAllDailyStats(): Flow<List<DailyReadingStatEntity>>

    @Query("SELECT * FROM daily_reading_stats ORDER BY dateKey DESC")
    suspend fun getAllDailyStats(): List<DailyReadingStatEntity>

    @Query("SELECT * FROM daily_reading_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyStat(dateKey: String): DailyReadingStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: ChapterNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStat(stat: DailyReadingStatEntity)

    @Update
    suspend fun updateBook(book: BookEntity)

    @Update
    suspend fun updateChapter(chapter: ChapterEntity)

    @Update
    suspend fun updateChapters(chapters: List<ChapterEntity>)

    @Update
    suspend fun updateNote(note: ChapterNoteEntity)

    @Query("UPDATE books SET title = :title WHERE id = :bookId")
    suspend fun renameBook(bookId: Long, title: String)

    @Query("UPDATE books SET category = :category WHERE id = :bookId")
    suspend fun updateBookCategory(bookId: Long, category: String)

    @Query("UPDATE chapters SET title = :title WHERE id = :chapterId")
    suspend fun renameChapter(chapterId: Long, title: String)

    @Query("UPDATE chapters SET isFavorite = :isFavorite WHERE id = :chapterId")
    suspend fun setChapterFavorite(chapterId: Long, isFavorite: Boolean)

    @Query("UPDATE bookmarks SET chapterTitle = :title WHERE chapterId = :chapterId")
    suspend fun syncBookmarkChapterTitle(chapterId: Long, title: String)

    @Query("UPDATE chapter_notes SET chapterTitle = :title WHERE chapterId = :chapterId")
    suspend fun syncNoteChapterTitle(chapterId: Long, title: String)

    @Query(
        "UPDATE books SET lastOpenedAt = :timestamp, lastChapterId = :chapterId, lastReadPage = :pageIndex WHERE id = :bookId"
    )
    suspend fun updateBookProgress(bookId: Long, chapterId: Long, pageIndex: Int, timestamp: Long)

    @Query(
        "UPDATE chapters SET lastReadPage = :pageIndex, isCompleted = :isCompleted WHERE id = :chapterId"
    )
    suspend fun updateChapterProgress(chapterId: Long, pageIndex: Int, isCompleted: Boolean)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapter(chapterId: Long)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: Long)

    @Query("DELETE FROM chapter_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    @Transaction
    suspend fun reorderChapters(chapters: List<ChapterEntity>) {
        val reindexed = chapters.mapIndexed { index, chapter -> chapter.copy(orderIndex = index) }
        updateChapters(reindexed)
    }

    @Transaction
    suspend fun renameChapterAndBookmarks(chapterId: Long, title: String) {
        renameChapter(chapterId, title)
        syncBookmarkChapterTitle(chapterId, title)
        syncNoteChapterTitle(chapterId, title)
    }

    @Transaction
    suspend fun incrementDailyPages(dateKey: String, delta: Int) {
        val existing = getDailyStat(dateKey)
        val updatedPages = ((existing?.pagesRead ?: 0) + delta).coerceAtLeast(0)
        val existingSeconds = existing?.readingSeconds ?: 0L
        upsertDailyStat(
            DailyReadingStatEntity(
                dateKey = dateKey,
                pagesRead = updatedPages,
                readingSeconds = existingSeconds,
            )
        )
    }

    @Transaction
    suspend fun incrementDailySeconds(dateKey: String, deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        val existing = getDailyStat(dateKey)
        val updatedSeconds = ((existing?.readingSeconds ?: 0L) + deltaSeconds).coerceAtLeast(0L)
        upsertDailyStat(
            DailyReadingStatEntity(
                dateKey = dateKey,
                pagesRead = existing?.pagesRead ?: 0,
                readingSeconds = updatedSeconds,
            )
        )
    }

    @Query("DELETE FROM daily_reading_stats")
    suspend fun clearDailyStats()

    @Query("DELETE FROM bookmarks")
    suspend fun clearAllBookmarks()

    @Query("DELETE FROM chapter_notes")
    suspend fun clearAllNotes()

    @Query("UPDATE chapters SET lastReadPage = 0, isCompleted = 0, isFavorite = 0")
    suspend fun resetAllChapterProgress()

    @Query("UPDATE books SET lastReadPage = 0")
    suspend fun resetAllBookProgress()

    @Transaction
    suspend fun resetReadingData() {
        clearDailyStats()
        clearAllBookmarks()
        clearAllNotes()
        resetAllChapterProgress()
        resetAllBookProgress()
    }
}
