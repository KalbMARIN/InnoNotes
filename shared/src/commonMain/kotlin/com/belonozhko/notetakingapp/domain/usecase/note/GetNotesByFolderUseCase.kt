package com.belonozhko.notetakingapp.domain.usecase.note

import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

class GetNotesByFolderUseCase(
    private val repository: NoteRepository
) {
    operator fun invoke(folderId: Long): Flow<List<Note>> {
        return repository.getNotesByFolder(folderId)
    }
}