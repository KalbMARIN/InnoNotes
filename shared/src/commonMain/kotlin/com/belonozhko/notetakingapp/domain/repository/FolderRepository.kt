package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.domain.model.Folder
import kotlinx.coroutines.flow.Flow

interface FolderRepository {
    fun getAllFolders(): Flow<List<Folder>>
    suspend fun insertFolder(folder: Folder)
    suspend fun deleteFolderById(id: Long)
    suspend fun syncFolders()
}