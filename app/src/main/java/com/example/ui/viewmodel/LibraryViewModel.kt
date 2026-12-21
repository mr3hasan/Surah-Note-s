package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.RestoreSummary
import com.example.data.local.AppFontOption
import com.example.data.local.AppThemeMode
import com.example.data.local.AppThemePreset
import com.example.data.local.BookWithSummary
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterNoteEntity
import com.example.data.local.ReaderPreferences
import com.example.data.local.ReadingStatsSummary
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

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class InProgress(val progress: ImportProgress) : ImportUiState
}

sealed interface LibraryEvent {
    data class BookImported(val bookId: Long, val chapterCount: Int) : LibraryEvent
    data object ErrorNoPdfs : LibraryEvent
    data class ErrorGeneric(val message: String) : LibraryEvent
    data object BackupExported : LibraryEvent
    data class BackupRestored(val summary: RestoreSummary) : LibraryEvent
    data object BackupRestoredDataReset : LibraryEvent
    data object BackupError : LibraryEvent
}

data class LibraryUiState(
    val allBooks: List<BookWithSummary> = emptyList(),
    val filteredBooks: List<BookWithSummary> = emptyList(),
    val continueBook: BookWithSummary? = null,
    val favoriteChapters: List<ChapterEntity> = emptyList(),
    val allBookmarks: List<BookmarkEntity> = emptyList(),
    val allNotes: List<ChapterNoteEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String = "",
    val searchQuery: String = "",
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appThemePreset: AppThemePreset = AppThemePreset.CLASSIC,
    val appFontOption: AppFontOption = AppFontOption.HIND_SILIGURI,
    val fontSizeSp: Int = 18,
    val reminderEnabled: Boolean = false,
    val stats: ReadingStatsSummary = ReadingStatsSummary(),
    val isLoading: Boolean = true,
    val importState: ImportUiState = ImportUiState.Idle,
)

class LibraryViewModel(
    private val repository: BookRepository,
    private val preferences: ReaderPreferences,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("")
    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    private val _events = MutableSharedFlow<LibraryEvent>()
    val events = _events.asSharedFlow()

    private val statsFlow = repository.observeReadingStats(preferences.dailyGoalMinutes)

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.booksWithSummaries,
        repository.favoriteChapters,
        _searchQuery,
        _selectedCategory,
        _importState,
    ) { books, favorites, query, selectedCategory, importState ->
        val categories = books.map { it.book.category.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
        val effectiveCategory = if (selectedCategory in categories) selectedCategory else ""
        val trimmed = query.trim()
        val filtered = books.filter { summary ->
            val matchCat = effectiveCategory.isEmpty() || summary.book.category.trim() == effectiveCategory
            val matchQuery = trimmed.isEmpty() ||
                summary.book.title.contains(trimmed, ignoreCase = true) ||
                summary.book.sourceFileName.contains(trimmed, ignoreCase = true) ||
                summary.book.category.contains(trimmed, ignoreCase = true)
            matchCat && matchQuery
        }
        val continueBook = books.firstOrNull { it.chapterCount > 0 && it.readPages > 0 }
            ?: books.firstOrNull { it.chapterCount > 0 }
        LibraryUiState(
            allBooks = books,
            filteredBooks = filtered,
            continueBook = continueBook,
            favoriteChapters = favorites,
            categories = categories,
            selectedCategory = effectiveCategory,
            searchQuery = query,
            isLoading = false,
            importState = importState,
        )
    }.combine(preferences.appThemeMode) { state, theme ->
        state.copy(appThemeMode = theme)
    }.combine(
        combine(
            preferences.appThemePreset,
            preferences.appFontOption,
            preferences.fontSizeSp,
        ) { preset, font, sizeSp -> Triple(preset, font, sizeSp) }
    ) { state, (preset, font, sizeSp) ->
        state.copy(
            appThemePreset = preset,
            appFontOption = font,
            fontSizeSp = sizeSp,
        )
    }.combine(preferences.reminderEnabled) { state, reminder ->
        state.copy(reminderEnabled = reminder)
    }.combine(repository.allBookmarks) { state, bookmarks ->
        state.copy(allBookmarks = bookmarks)
    }.combine(repository.allNotes) { state, notes ->
        state.copy(allNotes = notes)
    }.combine(statsFlow) { state, stats ->
        state.copy(stats = stats)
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

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun cycleAppTheme() {
        viewModelScope.launch {
            val next = when (uiState.value.appThemeMode) {
                AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                AppThemeMode.LIGHT -> AppThemeMode.DARK
                AppThemeMode.DARK -> AppThemeMode.SYSTEM
            }
            preferences.setAppThemeMode(next)
        }
    }

    fun setAppTheme(mode: AppThemeMode) {
        viewModelScope.launch { preferences.setAppThemeMode(mode) }
    }

    fun applyAppearance(
        preset: AppThemePreset,
        font: AppFontOption,
        fontSizeSp: Int,
    ) {
        viewModelScope.launch {
            preferences.applyAppearance(preset, font, fontSizeSp)
        }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch { preferences.setDailyGoalMinutes(minutes) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setReminderEnabled(enabled) }
    }

    fun resetReadingData() {
        viewModelScope.launch {
            repository.resetReadingData()
            _events.emit(LibraryEvent.BackupRestoredDataReset)
        }
    }

    fun updateBookCategory(bookId: Long, category: String) {
        viewModelScope.launch { repository.updateBookCategory(bookId, category) }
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

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = repository.exportBackup(uri, uiState.value.stats.dailyGoalMinutes)
            if (res.isSuccess) {
                _events.emit(LibraryEvent.BackupExported)
            } else {
                _events.emit(LibraryEvent.BackupError)
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val res = repository.restoreBackup(uri) { goalMinutes ->
                preferences.setDailyGoalMinutes(goalMinutes)
            }
            res.onSuccess { summary ->
                _events.emit(LibraryEvent.BackupRestored(summary))
            }.onFailure {
                _events.emit(LibraryEvent.BackupError)
            }
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch { repository.deleteBookmark(bookmarkId) }
    }

    fun removeFavorite(chapterId: Long) {
        viewModelScope.launch { repository.toggleChapterFavorite(chapterId, false) }
    }

    fun renameBook(bookId: Long, newTitle: String) {
        viewModelScope.launch { repository.renameBook(bookId, newTitle) }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch { repository.deleteBook(bookId) }
    }

    class Factory(
        private val repository: BookRepository,
        private val preferences: ReaderPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repository, preferences) as T
        }
    }
}
