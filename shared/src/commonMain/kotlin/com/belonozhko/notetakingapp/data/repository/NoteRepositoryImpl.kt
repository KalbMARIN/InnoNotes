package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

class NoteRepositoryImpl(
    private val noteDao: NoteDao
) : NoteRepository {

    override fun getNotesByFolder(folderId: Long): Flow<List<NoteEntity>> {
        return noteDao.getNotesByFolder(folderId)
    }

    override suspend fun getNoteById(id: Long): NoteEntity? {
        return noteDao.getNoteById(id)
    }

    override suspend fun insertNote(note: NoteEntity) {
        noteDao.insertNote(note)
    }

    override suspend fun deleteNote(note: NoteEntity) {
        noteDao.deleteNote(note)
    }

    override suspend fun deleteNoteById(id: Long) {
        noteDao.deleteNoteById(id)
    }
}