package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow

class GetFoldersUseCase(
    private val repository: FolderRepository
) {
    operator fun invoke(): Flow<List<FolderEntity>> {
        return repository.getAllFolders()
    }
}