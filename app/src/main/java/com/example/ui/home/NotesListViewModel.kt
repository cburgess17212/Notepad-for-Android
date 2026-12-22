package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Note
import com.example.data.model.NoteTextMetrics
import com.example.data.model.NotesViewMode
import com.example.data.model.SortOrder
import com.example.data.repository.NoteRepository
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesListUiState(
    val isLoading: Boolean = true,
    val totalNoteCount: Int = 0,
    val pinnedNotes: List<Note> = emptyList(),
    val otherNotes: List<Note> = emptyList(),
    val searchQuery: String = "",
    val viewMode: NotesViewMode = NotesViewMode.LIST,
    val sortOrder: SortOrder = SortOrder.MODIFIED_DESC
) {
    val hasResults: Boolean
        get() = pinnedNotes.isNotEmpty() || otherNotes.isNotEmpty()
}

class NotesListViewModel(
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private var lastDeletedNote: Note? = null

    val uiState: StateFlow<NotesListUiState> = combine(
        noteRepository.allNotes,
        settingsRepository.userPreferences,
        _searchQuery
    ) { allNotes, prefs, query ->
        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            allNotes
        } else {
            allNotes.filter { note ->
                note.title.contains(trimmedQuery, ignoreCase = true) ||
                    note.content.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val sorted = sortNotes(filtered, prefs.sortOrder)
        val (pinned, others) = sorted.partition { it.isPinned }

        NotesListUiState(
            isLoading = false,
            totalNoteCount = allNotes.size,
            pinnedNotes = pinned,
            otherNotes = others,
            searchQuery = query,
            viewMode = prefs.viewMode,
            sortOrder = prefs.sortOrder
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesListUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun toggleViewMode() {
        val next = when (uiState.value.viewMode) {
            NotesViewMode.LIST -> NotesViewMode.GRID
            NotesViewMode.GRID -> NotesViewMode.LIST
        }
        viewModelScope.launch {
            settingsRepository.setViewMode(next)
        }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch {
            settingsRepository.setSortOrder(order)
        }
    }

    fun deleteNote(note: Note) {
        lastDeletedNote = note
        viewModelScope.launch {
            noteRepository.deleteNoteById(note.id)
        }
    }

    fun undoDelete() {
        val noteToRestore = lastDeletedNote ?: return
        lastDeletedNote = null
        viewModelScope.launch {
            noteRepository.restoreNote(noteToRestore)
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            noteRepository.togglePin(note)
        }
    }

    suspend fun importTextNote(title: String, content: String): Long {
        val now = System.currentTimeMillis()
        val note = Note(
            title = title,
            content = content,
            createdAt = now,
            modifiedAt = now,
            isPinned = false,
            tagColor = null,
            wordCount = NoteTextMetrics.computeWordCount(title, content),
            charCount = NoteTextMetrics.computeCharCount(title, content)
        )
        return noteRepository.saveNote(note)
    }

    private fun sortNotes(notes: List<Note>, sortOrder: SortOrder): List<Note> {
        val baseComparator: Comparator<Note> = when (sortOrder) {
            SortOrder.MODIFIED_DESC -> compareByDescending<Note> { it.modifiedAt }
                .thenByDescending { it.id }
            SortOrder.MODIFIED_ASC -> compareBy<Note> { it.modifiedAt }
                .thenBy { it.id }
            SortOrder.CREATED_DESC -> compareByDescending<Note> { it.createdAt }
                .thenByDescending { it.id }
            SortOrder.CREATED_ASC -> compareBy<Note> { it.createdAt }
                .thenBy { it.id }
            SortOrder.TITLE_ASC -> compareBy<Note> { it.effectiveSortTitle() }
                .thenByDescending { it.modifiedAt }
            SortOrder.TITLE_DESC -> compareByDescending<Note> { it.effectiveSortTitle() }
                .thenByDescending { it.modifiedAt }
        }
        return notes.sortedWith(
            compareByDescending<Note> { it.isPinned }.then(baseComparator)
        )
    }

    private fun Note.effectiveSortTitle(): String {
        val candidate = title.trim().ifEmpty { content.lineSequence().firstOrNull()?.trim().orEmpty() }
        return candidate.lowercase()
    }

    class Factory(
        private val noteRepository: NoteRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotesListViewModel(noteRepository, settingsRepository) as T
        }
    }
}
