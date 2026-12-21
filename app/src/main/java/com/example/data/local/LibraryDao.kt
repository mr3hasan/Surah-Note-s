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

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books WHERE isBundled = 1 AND sourceFileName = :sourceName")
    suspend fun countBundledBook(sourceName: String): Int

    @Query("SELECT * FROM chapters ORDER BY bookId ASC, orderIndex ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC")
    fun observeChaptersForBook(bookId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC")
    suspend fun getChaptersForBook(bookId: Long): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterById(chapterId: Long): ChapterEntity?

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE chapterId = :chapterId")
    fun observeBookmarksForChapter(chapterId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE chapterId = :chapterId AND pageIndex = :pageIndex LIMIT 1")
    suspend fun findBookmark(chapterId: Long, pageIndex: Int): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Update
    suspend fun updateChapter(chapter: ChapterEntity)

    @Update
    suspend fun updateChapters(chapters: List<ChapterEntity>)

    @Query("UPDATE books SET title = :title WHERE id = :bookId")
    suspend fun renameBook(bookId: Long, title: String)

    @Query("UPDATE chapters SET title = :title WHERE id = :chapterId")
    suspend fun renameChapter(chapterId: Long, title: String)

    @Query("UPDATE bookmarks SET chapterTitle = :title WHERE chapterId = :chapterId")
    suspend fun syncBookmarkChapterTitle(chapterId: Long, title: String)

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

    @Transaction
    suspend fun reorderChapters(chapters: List<ChapterEntity>) {
        val reindexed = chapters.mapIndexed { index, chapter -> chapter.copy(orderIndex = index) }
        updateChapters(reindexed)
    }

    @Transaction
    suspend fun renameChapterAndBookmarks(chapterId: Long, title: String) {
        renameChapter(chapterId, title)
        syncBookmarkChapterTitle(chapterId, title)
    }
}
