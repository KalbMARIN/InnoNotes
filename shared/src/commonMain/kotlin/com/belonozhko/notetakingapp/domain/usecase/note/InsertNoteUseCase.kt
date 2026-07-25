package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class InsertNoteUseCase(
    private val repository: NoteRepository
) {
    @Throws(InvalidNoteException::class)
    suspend operator fun invoke(
        folderId: Long,
        title: String,
        content: String,
        noteId: Long? = null,
        originalCreatedAt: Long? = null
    ) {
        if (title.isBlank()) {
            throw InvalidNoteException()
        }

        val noteToSave = Note(
            id = noteId ?: 0L,
            folderId = folderId,
            title = title,
            content = content,
            createdAt = originalCreatedAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        repository.insertNote(noteToSave)
    }
}