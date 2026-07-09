package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class InsertNoteUseCase(
    private val repository: NoteRepository
) {
    @Throws(InvalidNoteException::class)
    suspend operator fun invoke(note: NoteEntity) {
        if (note.title.isBlank()) {

            throw InvalidNoteException()
        }

        repository.insertNote(note)
    }
}