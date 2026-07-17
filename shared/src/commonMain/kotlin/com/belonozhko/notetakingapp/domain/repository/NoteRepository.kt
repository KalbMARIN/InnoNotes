package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {

    fun getNotesByFolder(folderId: Long): Flow<List<Note>>

    suspend fun getNoteById(id: Long): Note?

    suspend fun insertNote(note: Note)

    suspend fun deleteNote(note: Note)

    suspend fun deleteNoteById(id: Long)
}