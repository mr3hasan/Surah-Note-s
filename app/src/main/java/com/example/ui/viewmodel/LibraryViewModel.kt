package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookWithSummary
import com.example.data.pdf.ImportProgress
import com.example.data.pdf.ImportResult
import com.example.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class InProgress(val progress: ImportProgress) : ImportUiState
}

sealed interface LibraryEvent {
    data class BookImported(val bookId: Long, val chapterCount: Int) : LibraryEvent
    data object ErrorNoPdfs : LibraryEvent
    data class ErrorGeneric(val message: String) : LibraryEvent
}

data class LibraryUiState(
    val allBooks: List<BookWithSummary> = emptyList(),
    val filteredBooks: List<BookWithSummary> = emptyList(),
    val continueBook: BookWithSummary? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val importState: ImportUiState = ImportUiState.Idle,
)

class LibraryViewModel(
    private val repository: BookRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    private val _events = MutableSharedFlow<LibraryEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.booksWithSummaries,
        _searchQuery,
        _importState,
    ) { books, query, importState ->
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            books
        } else {
            books.filter { summary ->
                summary.book.title.contains(trimmed, ignoreCase = true) ||
                    summary.book.sourceFileName.contains(trimmed, ignoreCase = true)
            }
        }
        val continueBook = books.firstOrNull { it.chapterCount > 0 && it.readPages > 0 }
            ?: books.firstOrNull { it.chapterCount > 0 }
        LibraryUiState(
            allBooks = books,
            filteredBooks = filtered,
            continueBook = continueBook,
            searchQuery = query,
            isLoading = false,
            importState = importState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(isLoading = true),
    )

    init {
        viewModelScope.launch {
            repository.ensureBundledBookLoaded { progress ->
                _importState.value = ImportUiState.InProgress(progress)
            }
            _importState.value = ImportUiState.Idle
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun importZip(uri: Uri) {
        if (_importState.value is ImportUiState.InProgress) return
        viewModelScope.launch {
            _importState.value = ImportUiState.InProgress(ImportProgress(0, null, "ZIP"))
            val (result, bookId) = repository.importZipBook(uri) { progress ->
                _importState.value = ImportUiState.InProgress(progress)
            }
            _importState.value = ImportUiState.Idle
            when (result) {
                is ImportResult.Success -> if (bookId != null) {
                    _events.emit(LibraryEvent.BookImported(bookId, result.chapters.size))
                }
                is ImportResult.NoPdfsFound -> _events.emit(LibraryEvent.ErrorNoPdfs)
                is ImportResult.Error -> _events.emit(LibraryEvent.ErrorGeneric(result.message))
            }
        }
    }

    fun importPdfs(uris: List<Uri>) {
        if (uris.isEmpty() || _importState.value is ImportUiState.InProgress) return
        viewModelScope.launch {
            _importState.value = ImportUiState.InProgress(ImportProgress(0, uris.size, "PDF"))
            val (result, bookId) = repository.importPdfBook(uris) { progress ->
                _importState.value = ImportUiState.InProgress(progress)
            }
            _importState.value = ImportUiState.Idle
            when (result) {
                is ImportResult.Success -> if (bookId != null) {
                    _events.emit(LibraryEvent.BookImported(bookId, result.chapters.size))
                }
                is ImportResult.NoPdfsFound -> _events.emit(LibraryEvent.ErrorNoPdfs)
                is ImportResult.Error -> _events.emit(LibraryEvent.ErrorGeneric(result.message))
            }
        }
    }

    fun renameBook(bookId: Long, newTitle: String) {
        viewModelScope.launch { repository.renameBook(bookId, newTitle) }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch { repository.deleteBook(bookId) }
    }

    class Factory(private val repository: BookRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repository) as T
        }
    }
}
