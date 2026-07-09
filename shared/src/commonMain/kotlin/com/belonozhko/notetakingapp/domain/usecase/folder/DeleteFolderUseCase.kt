package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.domain.repository.FolderRepository

class DeleteFolderUseCase(
    private val repository: FolderRepository
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteFolderById(id)
    }
}