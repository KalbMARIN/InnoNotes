package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.domain.repository.NoteRepository

class SyncNotesUseCase(private val repository: NoteRepository) {
    suspend operator fun invoke(folderId: Long): Result<Unit> = repository.syncNotes(folderId)
}
