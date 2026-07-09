package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class GetNoteByIdUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: Long): NoteEntity? {
        return repository.getNoteById(id)
    }
}