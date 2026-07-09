package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow

class GetFoldersUseCase(
    private val repository: FolderRepository
) {
    operator fun invoke(): Flow<List<Folder>> {
        return repository.getAllFolders()
    }
}