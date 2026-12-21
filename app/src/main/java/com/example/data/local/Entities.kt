package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceFileName: String,
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val lastChapterId: Long? = null,
    val lastReadPage: Int = 0,
    val isBundled: Boolean = false,
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("bookId")],
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val title: String,
    val originalFileName: String,
    val filePath: String,
    val orderIndex: Int,
    val pageCount: Int,
    val lastReadPage: Int = 0,
    val isCompleted: Boolean = false,
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId"), Index("chapterId")],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterId: Long,
    val pageIndex: Int,
    val chapterTitle: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class BookWithSummary(
    val book: BookEntity,
    val chapterCount: Int,
    val totalPages: Int,
    val completedChapters: Int,
    val readPages: Int,
    val lastChapterTitle: String?,
) {
    val progressFraction: Float
        get() {
            if (totalPages <= 0) return 0f
            return (readPages.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
        }
}
