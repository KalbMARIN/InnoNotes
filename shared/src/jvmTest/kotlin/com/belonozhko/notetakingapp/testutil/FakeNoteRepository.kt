package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeNoteRepository(
    var insertFailWith: Throwable? = null,
    var syncResult: Result<Unit> = Result.success(Unit),
) : NoteRepository {

    val notes = MutableStateFlow<List<Note>>(emptyList())
    val syncedFolderIds = mutableListOf<Long>()
    var insertCalls = 0

    /** Если задан, запрос ждёт его завершения — так проверяется состояние «запрос в процессе». */
    var insertGate: CompletableDeferred<Unit>? = null
    var syncGate: CompletableDeferred<Unit>? = null
    private var nextId = 1L

    override fun getNotesByFolder(folderId: Long): Flow<List<Note>> =
        notes.map { list -> list.filter { it.folderId == folderId } }

    override suspend fun getNoteById(id: Long): Note? = notes.value.firstOrNull { it.id == id }

    override suspend fun syncNotes(folderId: Long): Result<Unit> {
        syncedFolderIds += folderId
        syncGate?.await()
        return syncResult
    }

    override suspend fun insertNote(note: Note) {
        insertCalls++
        insertGate?.await()
        insertFailWith?.let { throw it }
        notes.value = if (note.id == 0L) {
            notes.value + note.copy(id = nextId++)
        } else {
            notes.value.map { if (it.id == note.id) note else it }
        }
    }

    override suspend fun deleteNote(note: Note) {
        deleteNoteById(note.id)
    }

    override suspend fun deleteNoteById(id: Long) {
        notes.value = notes.value.filterNot { it.id == id }
    }
}
