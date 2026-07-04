package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

interface NoteRepository {

    fun getNotesByFolder(folderId: Long): Flow<List<NoteEntity>>

    suspend fun getNoteById(id: Long): NoteEntity?

    suspend fun insertNote(note: NoteEntity)

    suspend fun deleteNote(note: NoteEntity)

    suspend fun deleteNoteById(id: Long)
}