package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository

class InsertFolderUseCase(
    private val repository: FolderRepository
) {
    @Throws(IllegalArgumentException::class)
    suspend operator fun invoke(folder: Folder) {
        if (folder.name.isBlank()) {

            throw InvalidFolderException()
        }

        repository.insertFolder(folder)
    }
}