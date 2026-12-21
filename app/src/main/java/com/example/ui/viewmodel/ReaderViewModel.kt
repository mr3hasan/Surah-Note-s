package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ReaderMode
import com.example.data.local.ReaderPreferences
import com.example.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ReaderEvent {
    data class BookmarkToggled(val saved: Boolean) : ReaderEvent
}

data class ReaderUiState(
    val book: BookEntity? = null,
    val chapters: List<ChapterEntity> = emptyList(),
    val activeChapter: ChapterEntity? = null,
    val bookmarkedPages: Set<Int> = emptySet(),
    val readerMode: ReaderMode = ReaderMode.DAY,
    val initialPageIndex: Int = 0,
    val isLoading: Boolean = true,
) {
    val activeIndex: Int
        get() = chapters.indexOfFirst { it.id == activeChapter?.id }.coerceAtLeast(0)
    val previousChapter: ChapterEntity?
        get() = chapters.getOrNull(activeIndex - 1)
    val nextChapter: ChapterEntity?
        get() = chapters.getOrNull(activeIndex + 1)
}

class ReaderViewModel(
    private val bookId: Long,
    initialChapterId: Long,
    initialPage: Int,
    private val repository: BookRepository,
    private val preferences: ReaderPreferences,
) : ViewModel() {

    private val _activeChapterId = MutableStateFlow(initialChapterId)
    private val _initialPage = MutableStateFlow(initialPage)
    private val _bookmarkedPages = MutableStateFlow<Set<Int>>(emptySet())
    private val _events = MutableSharedFlow<ReaderEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<ReaderUiState> = combine(
        repository.observeBook(bookId),
        repository.observeChapters(bookId),
        _activeChapterId,
        preferences.readerMode,
        _bookmarkedPages,
    ) { book, chapters, activeId, mode, bookmarked ->
        val chapter = chapters.find { it.id == activeId } ?: chapters.firstOrNull()
        ReaderUiState(
            book = book,
            chapters = chapters,
            activeChapter = chapter,
            bookmarkedPages = bookmarked,
            readerMode = mode,
            initialPageIndex = _initialPage.value,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderUiState(isLoading = true),
    )

    init {
        observeActiveChapterBookmarks(initialChapterId)
    }

    private var bookmarkJob: kotlinx.coroutines.Job? = null

    private fun observeActiveChapterBookmarks(chapterId: Long) {
        bookmarkJob?.cancel()
        bookmarkJob = viewModelScope.launch {
            repository.observeBookmarksForChapter(chapterId).collect { list ->
                _bookmarkedPages.value = list.map { it.pageIndex }.toSet()
            }
        }
    }

    fun switchChapter(chapter: ChapterEntity, startPage: Int = chapter.lastReadPage) {
        _initialPage.value = startPage.coerceIn(0, (chapter.pageCount - 1).coerceAtLeast(0))
        _activeChapterId.value = chapter.id
        observeActiveChapterBookmarks(chapter.id)
    }

    fun recordPageProgress(chapter: ChapterEntity, pageIndex: Int) {
        viewModelScope.launch {
            repository.recordReadingProgress(bookId, chapter.id, pageIndex, chapter.pageCount)
        }
    }

    fun toggleBookmark(chapter: ChapterEntity, pageIndex: Int) {
        viewModelScope.launch {
            val saved = repository.toggleBookmark(bookId, chapter.id, chapter.title, pageIndex)
            _events.emit(ReaderEvent.BookmarkToggled(saved))
        }
    }

    fun cycleReaderMode() {
        viewModelScope.launch {
            val current = uiState.value.readerMode
            val next = when (current) {
                ReaderMode.DAY -> ReaderMode.SEPIA
                ReaderMode.SEPIA -> ReaderMode.NIGHT
                ReaderMode.NIGHT -> ReaderMode.DAY
            }
            preferences.setReaderMode(next)
        }
    }

    fun setReaderMode(mode: ReaderMode) {
        viewModelScope.launch {
            preferences.setReaderMode(mode)
        }
    }

    class Factory(
        private val bookId: Long,
        private val chapterId: Long,
        private val initialPage: Int,
        private val repository: BookRepository,
        private val preferences: ReaderPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReaderViewModel(bookId, chapterId, initialPage, repository, preferences) as T
        }
    }
}
