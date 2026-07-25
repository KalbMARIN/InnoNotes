package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.domain.exceptions.InvalidFolderException
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository

class InsertFolderUseCase(
    private val repository: FolderRepository
) {
    @Throws(InvalidFolderException::class)
    suspend operator fun invoke(name: String) {
        if (name.isBlank()) {
            throw InvalidFolderException()
        }

        val folderToSave = Folder(
            id = 0L,
            name = name,
            createdAt = System.currentTimeMillis()
        )

        repository.insertFolder(folderToSave)
    }
}