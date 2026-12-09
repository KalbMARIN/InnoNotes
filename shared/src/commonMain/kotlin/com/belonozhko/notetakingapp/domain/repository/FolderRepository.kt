package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.domain.model.Folder
import kotlinx.coroutines.flow.Flow

interface FolderRepository {
    fun getAllFolders(): Flow<List<Folder>>
    suspend fun insertFolder(folder: Folder)
    suspend fun deleteFolderById(id: Long)
    /** Приводит локальный кэш к серверному списку папок. Ошибка сети — `Result.failure`, кэш не трогается. */
    suspend fun syncFolders(): Result<Unit>
}