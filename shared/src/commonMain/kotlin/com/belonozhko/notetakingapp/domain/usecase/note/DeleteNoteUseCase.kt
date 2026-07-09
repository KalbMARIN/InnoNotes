package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class DeleteNoteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteNoteById(id)
    }
}