package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class InsertNoteUseCase(
    private val repository: NoteRepository
) {
    @Throws(InvalidNoteException::class)
    suspend operator fun invoke(note: Note) {
        if (note.title.isBlank()) {

            throw InvalidNoteException()
        }

        repository.insertNote(note)
    }
}