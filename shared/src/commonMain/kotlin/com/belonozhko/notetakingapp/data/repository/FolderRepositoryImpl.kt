package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow

class FolderRepositoryImpl(
    private val folderDao: FolderDao
) : FolderRepository {

    override fun getAllFolders(): Flow<List<FolderEntity>> {
        return folderDao.getAllFolders()
    }

    override suspend fun insertFolder(folder: FolderEntity) {
        folderDao.insertFolder(folder)
    }

    override suspend fun deleteFolderById(id: Long) {
        folderDao.deleteFolderById(id)
    }
}