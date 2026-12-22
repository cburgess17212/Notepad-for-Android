package com.example.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Note
import com.example.data.model.NoteTextMetrics
import com.example.data.model.UserPreferences
import com.example.data.repository.NoteRepository
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private data class EditorSnapshot(
    val title: String,
    val content: String
)

data class NoteEditorUiState(
    val noteId: Long = 0L,
    val isLoaded: Boolean = false,
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val tagColor: Long? = null,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val lastSavedAt: Long? = null
) {
    val isBlankNote: Boolean
        get() = title.isBlank() && content.isBlank()
}

class NoteEditorViewModel(
    private val initialNoteId: Long,
    private val noteRepository: NoteRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val startedAsNewNote: Boolean = initialNoteId <= 0L
    private var isDeleted: Boolean = false

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    val userPreferences: StateFlow<UserPreferences> = settingsRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var pendingUndoBase: EditorSnapshot? = null
    private var lastEditTimeMs: Long = 0L

    private var autoSaveJob: Job? = null

    init {
        loadNote()
    }

    private fun loadNote() {
        viewModelScope.launch {
            if (initialNoteId > 0L) {
                val existing = noteRepository.getNoteById(initialNoteId)
                if (existing != null) {
                    _uiState.value = NoteEditorUiState(
                        noteId = existing.id,
                        isLoaded = true,
                        title = existing.title,
                        content = existing.content,
                        createdAt = existing.createdAt,
                        modifiedAt = existing.modifiedAt,
                        isPinned = existing.isPinned,
                        tagColor = existing.tagColor,
                        wordCount = NoteTextMetrics.computeWordCount(existing.title, existing.content),
                        charCount = NoteTextMetrics.computeCharCount(existing.title, existing.content),
                        lastSavedAt = existing.modifiedAt
                    )
                    return@launch
                }
            }
            val now = System.currentTimeMillis()
            _uiState.value = NoteEditorUiState(
                noteId = 0L,
                isLoaded = true,
                createdAt = now,
                modifiedAt = now
            )
        }
    }

    fun onTitleChange(newTitle: String) {
        val current = _uiState.value
        if (newTitle == current.title) return
        recordUndoStep(
            previous = EditorSnapshot(current.title, current.content),
            next = EditorSnapshot(newTitle, current.content),
            deltaLength = abs(newTitle.length - current.title.length),
            boundaryChar = newTitle.lastOrNull()
        )
        applyTextUpdate(newTitle = newTitle, newContent = current.content)
    }

    fun onContentChange(newContent: String) {
        val current = _uiState.value
        if (newContent == current.content) return
        recordUndoStep(
            previous = EditorSnapshot(current.title, current.content),
            next = EditorSnapshot(current.title, newContent),
            deltaLength = abs(newContent.length - current.content.length),
            boundaryChar = newContent.lastOrNull()
        )
        applyTextUpdate(newTitle = current.title, newContent = newContent)
    }

    fun undo() {
        val current = _uiState.value
        val currentSnapshot = EditorSnapshot(current.title, current.content)
        val targetSnapshot = when {
            pendingUndoBase != null && pendingUndoBase != currentSnapshot -> {
                val base = pendingUndoBase!!
                pendingUndoBase = null
                base
            }
            undoStack.isNotEmpty() -> {
                pendingUndoBase = null
                undoStack.removeLast()
            }
            else -> return
        }

        pushBounded(redoStack, currentSnapshot)
        applyTextUpdate(
            newTitle = targetSnapshot.title,
            newContent = targetSnapshot.content
        )
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value
        val currentSnapshot = EditorSnapshot(current.title, current.content)
        pendingUndoBase?.let { base ->
            if (base != currentSnapshot) {
                pushBounded(undoStack, base)
            }
            pendingUndoBase = null
        }
        pushBounded(undoStack, currentSnapshot)
        val targetSnapshot = redoStack.removeLast()
        applyTextUpdate(
            newTitle = targetSnapshot.title,
            newContent = targetSnapshot.content
        )
    }

    fun togglePin(): Boolean {
        val nextPinned = !_uiState.value.isPinned
        _uiState.update { it.copy(isPinned = nextPinned) }
        if (!_uiState.value.isBlankNote || _uiState.value.noteId > 0L) {
            viewModelScope.launch { persistNow(updateModifiedTimestamp = false) }
        }
        return nextPinned
    }

    fun setTagColor(colorArgb: Long?) {
        if (_uiState.value.tagColor == colorArgb) return
        _uiState.update { it.copy(tagColor = colorArgb) }
        if (!_uiState.value.isBlankNote || _uiState.value.noteId > 0L) {
            viewModelScope.launch { persistNow(updateModifiedTimestamp = false) }
        }
    }

    suspend fun duplicateCurrentNote(copySuffix: String): Boolean {
        val state = _uiState.value
        if (state.isBlankNote) return false
        persistNow(updateModifiedTimestamp = false)
        val latest = _uiState.value
        val source = Note(
            id = latest.noteId,
            title = latest.title,
            content = latest.content,
            createdAt = latest.createdAt,
            modifiedAt = latest.modifiedAt,
            isPinned = latest.isPinned,
            tagColor = latest.tagColor,
            wordCount = latest.wordCount,
            charCount = latest.charCount
        )
        noteRepository.duplicateNote(source, copySuffix)
        return true
    }

    suspend fun deleteCurrentNote() {
        autoSaveJob?.cancel()
        isDeleted = true
        val id = _uiState.value.noteId
        if (id > 0L) {
            withContext(NonCancellable) {
                noteRepository.deleteNoteById(id)
            }
        }
    }

    fun flushSaveAsync() {
        if (isDeleted || !_uiState.value.isLoaded) return
        autoSaveJob?.cancel()
        viewModelScope.launch(NonCancellable) {
            persistOrDiscardOnExit()
        }
    }

    /**
     * Persists pending changes or discards an empty new note.
     * Returns true if a blank new note was discarded.
     */
    suspend fun flushSaveBeforeNavigateBack(): Boolean {
        if (isDeleted || !_uiState.value.isLoaded) return false
        autoSaveJob?.cancel()
        return withContext(NonCancellable) {
            persistOrDiscardOnExit()
        }
    }

    private fun recordUndoStep(
        previous: EditorSnapshot,
        next: EditorSnapshot,
        deltaLength: Int,
        boundaryChar: Char?
    ) {
        redoStack.clear()
        val now = System.currentTimeMillis()
        if (pendingUndoBase == null) {
            pendingUndoBase = previous
        }
        val isBoundary = deltaLength > 1 ||
            boundaryChar == ' ' ||
            boundaryChar == '\n' ||
            (lastEditTimeMs > 0L && now - lastEditTimeMs > 650L)

        if (isBoundary && pendingUndoBase != null && pendingUndoBase != next) {
            if (undoStack.lastOrNull() != pendingUndoBase) {
                pushBounded(undoStack, pendingUndoBase!!)
            }
            pendingUndoBase = null
        }
        lastEditTimeMs = now
    }

    private fun applyTextUpdate(newTitle: String, newContent: String) {
        val currentSnapshot = EditorSnapshot(newTitle, newContent)
        val hasUndo = undoStack.isNotEmpty() ||
            (pendingUndoBase != null && pendingUndoBase != currentSnapshot)
        val hasRedo = redoStack.isNotEmpty()

        _uiState.update { state ->
            state.copy(
                title = newTitle,
                content = newContent,
                wordCount = NoteTextMetrics.computeWordCount(newTitle, newContent),
                charCount = NoteTextMetrics.computeCharCount(newTitle, newContent),
                canUndo = hasUndo,
                canRedo = hasRedo,
                isSaving = !state.isBlankNote || newTitle.isNotBlank() || newContent.isNotBlank()
            )
        }
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(450L)
            persistNow(updateModifiedTimestamp = true)
        }
    }

    private suspend fun persistOrDiscardOnExit(): Boolean {
        val state = _uiState.value
        if (state.isBlankNote) {
            if (startedAsNewNote) {
                if (state.noteId > 0L) {
                    noteRepository.deleteNoteById(state.noteId)
                }
                return true
            }
            // Existing note cleared to blank: still save updated content
            persistNow(updateModifiedTimestamp = true)
            return false
        }
        persistNow(updateModifiedTimestamp = true)
        return false
    }

    private suspend fun persistNow(updateModifiedTimestamp: Boolean) {
        if (isDeleted) return
        val state = _uiState.value
        if (state.noteId == 0L && state.isBlankNote) {
            _uiState.update { it.copy(isSaving = false) }
            return
        }

        val now = System.currentTimeMillis()
        val resolvedModifiedAt = if (updateModifiedTimestamp) now else state.modifiedAt
        val noteToSave = Note(
            id = state.noteId,
            title = state.title,
            content = state.content,
            createdAt = state.createdAt,
            modifiedAt = resolvedModifiedAt,
            isPinned = state.isPinned,
            tagColor = state.tagColor,
            wordCount = state.wordCount,
            charCount = state.charCount
        )
        val savedId = noteRepository.saveNote(noteToSave)
        _uiState.update {
            it.copy(
                noteId = savedId,
                modifiedAt = resolvedModifiedAt,
                isSaving = false,
                lastSavedAt = resolvedModifiedAt
            )
        }
    }

    private fun pushBounded(stack: ArrayDeque<EditorSnapshot>, snapshot: EditorSnapshot) {
        if (stack.size >= MAX_HISTORY_SIZE) {
            stack.removeFirst()
        }
        stack.addLast(snapshot)
    }

    override fun onCleared() {
        autoSaveJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val MAX_HISTORY_SIZE = 100
    }

    class Factory(
        private val noteId: Long,
        private val noteRepository: NoteRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteEditorViewModel(noteId, noteRepository, settingsRepository) as T
        }
    }
}
