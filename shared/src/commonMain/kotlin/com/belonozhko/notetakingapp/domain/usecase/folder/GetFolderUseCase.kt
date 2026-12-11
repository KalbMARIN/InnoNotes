package com.belonozhko.notetakingapp.domain.usecase.folder

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository

/** Папка из локального кэша или `null`, если её там нет. */
class GetFolderUseCase(
    private val repository: FolderRepository
) {
    suspend operator fun invoke(id: Long): Folder? = repository.getFolder(id)
}
