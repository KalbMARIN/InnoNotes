package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.data.model.NoteDto
import com.belonozhko.notetakingapp.data.model.NoteWriteDto
import com.belonozhko.notetakingapp.data.remote.NoteRemoteDataSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement

class FakeNoteRemoteDataSource(
    var notes: MutableList<NoteDto> = mutableListOf(),
    var failWith: Throwable? = null,
    /** Имитирует `update`, затронувший 0 строк: заметку удалили или забрали доступ. */
    var updateReturnsNull: Boolean = false,
) : NoteRemoteDataSource {

    /** id, который получит следующая созданная заметка. */
    var nextId = 100L

    override suspend fun fetchByFolder(folderId: Long): List<NoteDto> {
        failWith?.let { throw it }
        return notes.filter { it.folderId == folderId }
    }

    override suspend fun create(note: NoteWriteDto): NoteDto {
        failWith?.let { throw it }
        return note.toDto(id = nextId++).also { notes.add(it) }
    }

    override suspend fun update(id: Long, note: NoteWriteDto): NoteDto? {
        failWith?.let { throw it }
        if (updateReturnsNull) return null
        val saved = note.toDto(id = id)
        notes.removeAll { it.id == id }
        notes.add(saved)
        return saved
    }

    override suspend fun delete(id: Long) {
        failWith?.let { throw it }
        notes.removeAll { it.id == id }
    }

    private fun NoteWriteDto.toDto(id: Long) = NoteDto(
        id = id,
        createdAt = TIMESTAMP,
        updatedAt = TIMESTAMP,
        title = title,
        content = content.map { Json.encodeToJsonElement(it) },
        folderId = folderId,
    )

    companion object {
        const val TIMESTAMP = "2026-12-09T10:00:00Z"
    }
}
