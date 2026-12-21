package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterNoteEntity
import com.example.data.pdf.ImportProgress
import com.example.data.pdf.ImportResult
import com.example.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BookDetailEvent {
    data class ChaptersAppended(val count: Int) : BookDetailEvent
    data object ErrorNoPdfs : BookDetailEvent
    data class ErrorGeneric(val message: String) : BookDetailEvent
    data object BookDeleted : BookDetailEvent
}

data class BookDetailUiState(
    val book: BookEntity? = null,
    val chapters: List<ChapterEntity> = emptyList(),
    val filteredChapters: List<ChapterEntity> = emptyList(),
    val favoriteChapters: List<ChapterEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val notes: List<ChapterNoteEntity> = emptyList(),
    val searchQuery: String = "",
    val isReordering: Boolean = false,
    val isLoading: Boolean = true,
    val importState: ImportUiState = ImportUiState.Idle,
) {
    val totalPages: Int get() = chapters.sumOf { it.pageCount }
    val completedCount: Int get() = chapters.count { it.isCompleted }
    val readPages: Int
        get() = chapters.sumOf { chapter ->
            when {
                chapter.isCompleted -> chapter.pageCount
                chapter.lastReadPage > 0 -> (chapter.lastReadPage + 1).coerceAtMost(chapter.pageCount)
                else -> 0
            }
        }
    val progressFraction: Float
        get() = if (totalPages > 0) (readPages.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f) else 0f
}

class BookDetailViewModel(
    private val bookId: Long,
    private val repository: BookRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isReordering = MutableStateFlow(false)
    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    private val _events = MutableSharedFlow<BookDetailEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<BookDetailUiState> = combine(
        repository.observeBook(bookId),
        repository.observeChapters(bookId),
        repository.observeBookmarksForBook(bookId),
        repository.observeNotesForBook(bookId),
        _searchQuery,
    ) { book, chapters, bookmarks, notes, query ->
        BookDetailUiState(
            book = book,
            chapters = chapters,
            filteredChapters = chapters,
            favoriteChapters = chapters.filter { it.isFavorite },
            bookmarks = bookmarks,
            notes = notes,
            searchQuery = query,
            isLoading = false,
        )
    }.combine(_isReordering) { state, reordering ->
        val trimmed = state.searchQuery.trim()
        val filtered = if (trimmed.isEmpty() || reordering) {
            state.chapters
        } else {
            state.chapters.filter { ch ->
                ch.title.contains(trimmed, ignoreCase = true) ||
                    ch.originalFileName.contains(trimmed, ignoreCase = true)
            }
        }
        state.copy(isReordering = reordering, filteredChapters = filtered)
    }.combine(_importState) { state, importState ->
        state.copy(importState = importState)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BookDetailUiState(isLoading = true),
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleReordering() {
        _isReordering.value = !_isReordering.value
        if (_isReordering.value) _searchQuery.value = ""
    }

    fun toggleFavorite(chapter: ChapterEntity) {
        viewModelScope.launch {
            repository.toggleChapterFavorite(chapter.id, !chapter.isFavorite)
        }
    }

    fun moveChapterUp(chapterId: Long) {
        viewModelScope.launch { repository.moveChapter(bookId, chapterId, -1) }
    }

    fun moveChapterDown(chapterId: Long) {
        viewModelScope.launch { repository.moveChapter(bookId, chapterId, +1) }
    }

    fun renameBook(newTitle: String) {
        viewModelScope.launch { repository.renameBook(bookId, newTitle) }
    }

    fun updateCategory(category: String) {
        viewModelScope.launch { repository.updateBookCategory(bookId, category) }
    }

    fun renameChapter(chapterId: Long, newTitle: String) {
        viewModelScope.launch { repository.renameChapter(chapterId, newTitle) }
    }

    fun deleteChapter(chapter: ChapterEntity) {
        viewModelScope.launch { repository.deleteChapter(chapter) }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch { repository.deleteBookmark(bookmarkId) }
    }

    fun saveNote(chapter: ChapterEntity, content: String, existingNote: ChapterNoteEntity? = null) {
        viewModelScope.launch {
            repository.saveNote(bookId, chapter.id, chapter.title, existingNote?.pageIndex ?: chapter.lastReadPage, content, existingNote)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    fun deleteBook() {
        viewModelScope.launch {
            repository.deleteBook(bookId)
            _events.emit(BookDetailEvent.BookDeleted)
        }
    }

    fun appendPdfs(uris: List<Uri>) {
        if (uris.isEmpty() || _importState.value is ImportUiState.InProgress) return
        viewModelScope.launch {
            _importState.value = ImportUiState.InProgress(ImportProgress(0, uris.size, "PDF"))
            val result = repository.appendPdfChapters(bookId, uris) { progress ->
                _importState.value = ImportUiState.InProgress(progress)
            }
            _importState.value = ImportUiState.Idle
            when (result) {
                is ImportResult.Success -> _events.emit(BookDetailEvent.ChaptersAppended(result.chapters.size))
                is ImportResult.NoPdfsFound -> _events.emit(BookDetailEvent.ErrorNoPdfs)
                is ImportResult.Error -> _events.emit(BookDetailEvent.ErrorGeneric(result.message))
            }
        }
    }

    class Factory(
        private val bookId: Long,
        private val repository: BookRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BookDetailViewModel(bookId, repository) as T
        }
    }
}
