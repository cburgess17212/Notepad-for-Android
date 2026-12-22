package com.example.data.repository

import com.example.data.local.NoteDao
import com.example.data.model.Note
import com.example.data.model.NoteTextMetrics
import kotlinx.coroutines.flow.Flow

class NoteRepository(private val noteDao: NoteDao) {

    val allNotes: Flow<List<Note>> = noteDao.observeAllNotes()

    suspend fun getNoteById(id: Long): Note? = noteDao.getNoteById(id)

    suspend fun saveNote(note: Note): Long {
        val enriched = note.copy(
            wordCount = NoteTextMetrics.computeWordCount(note.title, note.content),
            charCount = NoteTextMetrics.computeCharCount(note.title, note.content)
        )
        return if (enriched.id == 0L) {
            noteDao.insertNote(enriched)
        } else {
            noteDao.updateNote(enriched)
            enriched.id
        }
    }

    suspend fun restoreNote(note: Note): Long {
        val enriched = note.copy(
            wordCount = NoteTextMetrics.computeWordCount(note.title, note.content),
            charCount = NoteTextMetrics.computeCharCount(note.title, note.content)
        )
        return noteDao.insertNote(enriched)
    }

    suspend fun deleteNoteById(id: Long) {
        noteDao.deleteNoteById(id)
    }

    suspend fun duplicateNote(source: Note, copySuffix: String): Long {
        val now = System.currentTimeMillis()
        val newTitle = if (source.title.isNotBlank()) {
            source.title.trimEnd() + copySuffix
        } else {
            ""
        }
        val duplicate = source.copy(
            id = 0L,
            title = newTitle,
            createdAt = now,
            modifiedAt = now,
            isPinned = false,
            wordCount = NoteTextMetrics.computeWordCount(newTitle, source.content),
            charCount = NoteTextMetrics.computeCharCount(newTitle, source.content)
        )
        return noteDao.insertNote(duplicate)
    }

    suspend fun togglePin(note: Note) {
        noteDao.updateNote(
            note.copy(isPinned = !note.isPinned)
        )
    }
}
