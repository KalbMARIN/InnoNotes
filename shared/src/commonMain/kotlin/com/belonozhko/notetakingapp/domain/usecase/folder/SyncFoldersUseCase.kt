package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.domain.repository.FolderRepository

class SyncFoldersUseCase(private val folderRepository: FolderRepository) {
    suspend operator fun invoke(): Result<Unit> = folderRepository.syncFolders()
}