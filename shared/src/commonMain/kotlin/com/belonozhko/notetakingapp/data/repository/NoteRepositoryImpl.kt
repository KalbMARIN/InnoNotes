package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.mapper.toDomain
import com.belonozhko.notetakingapp.data.mapper.toDomainPreview
import com.belonozhko.notetakingapp.data.mapper.toEntity
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoteRepositoryImpl(
    private val noteDao: NoteDao
) : NoteRepository {

    override fun getNotesByFolder(folderId: Long): Flow<List<Note>> {
        return noteDao.getNotesByFolder(folderId).map { entities ->
            entities.map { it.toDomainPreview() }
        }
    }

    override suspend fun getNoteById(id: Long): Note? {
        return noteDao.getNoteWithBlocksById(id)?.toDomain()
    }

    override suspend fun insertNote(note: Note) {
        val insertedId = noteDao.insertNote(note.toEntity())


        val finalNoteId = if (note.id == 0L) insertedId else note.id

        noteDao.deleteBlocksByNoteId(finalNoteId)

        val blockEntities = note.blocks.map { it.toEntity(finalNoteId) }
        if (blockEntities.isNotEmpty()) {
            noteDao.insertBlocks(blockEntities)
        }
    }

    override suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note.toEntity())

    }

    override suspend fun deleteNoteById(id: Long) {
        noteDao.deleteNoteById(id)
    }
}