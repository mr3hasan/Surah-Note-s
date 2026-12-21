package com.example.data.local

import androidx.room.ColumnInfo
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
    @ColumnInfo(defaultValue = "") val category: String = "",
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
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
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

@Entity(
    tableName = "chapter_notes",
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
data class ChapterNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterId: Long,
    val pageIndex: Int = 0,
    val chapterTitle: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_reading_stats")
data class DailyReadingStatEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val pagesRead: Int = 0,
    @ColumnInfo(defaultValue = "0") val readingSeconds: Long = 0L,
)

data class BookWithSummary(
    val book: BookEntity,
    val chapterCount: Int,
    val totalPages: Int,
    val completedChapters: Int,
    val readPages: Int,
    val lastChapterTitle: String?,
    val favoriteCount: Int = 0,
    val noteCount: Int = 0,
) {
    val progressFraction: Float
        get() {
            if (totalPages <= 0) return 0f
            return (readPages.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
        }
}

data class ReaderRankInfo(
    val currentRankTitle: String,
    val nextRankTitle: String?,
    val remainingToNext: Int,
    val progressFraction: Float,
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
)

data class DailyBarPoint(
    val dateKey: String,
    val dayLabel: String,
    val pages: Int,
    val seconds: Long,
    val isToday: Boolean,
)

data class ReadingStatsSummary(
    val todayPages: Int = 0,
    val todaySeconds: Long = 0L,
    val dailyGoalMinutes: Int = 10,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalPagesRead: Int = 0,
    val totalSecondsRead: Long = 0L,
    val totalChaptersCompleted: Int = 0,
    val totalChaptersCount: Int = 0,
    val totalBooksCount: Int = 0,
    val booksStartedCount: Int = 0,
    val rankInfo: ReaderRankInfo = ReaderRankInfo("নবীন পাঠক", "পাঠক", 5, 0f),
    val lastSevenDays: List<DailyBarPoint> = emptyList(),
    val lastThirtyDays: List<DailyBarPoint> = emptyList(),
    val badges: List<AchievementBadge> = emptyList(),
)
