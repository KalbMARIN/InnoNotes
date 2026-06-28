package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

interface FolderRepository {
    fun getAllFolders(): Flow<List<FolderEntity>>
    suspend fun insertFolder(folder: FolderEntity)
    suspend fun deleteFolderById(id: Long)
}