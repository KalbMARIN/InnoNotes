package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.mapper.toDomain
import com.belonozhko.notetakingapp.data.mapper.toNoteWithBlocks
import com.belonozhko.notetakingapp.data.mapper.toWriteDto
import com.belonozhko.notetakingapp.data.model.NoteDto
import com.belonozhko.notetakingapp.data.remote.NoteRemoteDataSource
import com.belonozhko.notetakingapp.domain.exceptions.NoteDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.NoteSaveException
import com.belonozhko.notetakingapp.domain.exceptions.NoteUnavailableException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Облако — источник правды, Room — кэш. Запись идёт сначала в облако,
 * затем в Room с серверным id. UI читает только из Room.
 */
class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val remote: NoteRemoteDataSource
) : NoteRepository {

    override fun getNotesByFolder(folderId: Long): Flow<List<Note>> {
        return noteDao.getNotesByFolder(folderId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getNoteById(id: Long): Note? {
        return noteDao.getNoteWithBlocksById(id)?.toDomain()
    }

    override suspend fun syncNotes(folderId: Long): Result<Unit> {
        return try {
            val notes = remote.fetchByFolder(folderId).map { it.toNoteWithBlocks() }
            noteDao.replaceNotesForFolder(folderId, notes)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun insertNote(note: Note) {
        val saved: NoteDto? = try {
            if (note.id == 0L) {
                remote.create(note.toWriteDto())
            } else {
                remote.update(note.id, note.toWriteDto())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw NoteSaveException(e)
        }
        // update затронул 0 строк: заметку удалили или пропал доступ. Локальную копию не трогаем.
        if (saved == null) throw NoteUnavailableException()

        val local = saved.toNoteWithBlocks()
        if (note.id == 0L) {
            noteDao.insertNewNoteWithBlocks(local.note, local.blocks)
        } else {
            noteDao.upsertNoteWithBlocks(local.note, local.blocks)
        }
    }

    override suspend fun deleteNote(note: Note) {
        deleteNoteById(note.id)
    }

    // Без сети заметку не трогаем: иначе она вернётся при следующей синхронизации.
    override suspend fun deleteNoteById(id: Long) {
        try {
            remote.delete(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw NoteDeleteException(e)
        }
        noteDao.deleteNoteAndUpdateCount(id)
    }
}
