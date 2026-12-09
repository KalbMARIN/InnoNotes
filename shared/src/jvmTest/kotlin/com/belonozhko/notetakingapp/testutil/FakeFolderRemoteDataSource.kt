package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.data.model.FolderDto
import com.belonozhko.notetakingapp.data.remote.FolderRemoteDataSource

class FakeFolderRemoteDataSource(
    var folders: List<FolderDto> = emptyList(),
    var failWith: Throwable? = null,
    /** Если задан, `create` вернёт его вместо папки с автоматическим id. */
    var createResult: FolderDto? = null,
) : FolderRemoteDataSource {

    private var nextId = 100L

    override suspend fun fetchAll(): List<FolderDto> {
        failWith?.let { throw it }
        return folders
    }

    override suspend fun create(name: String): FolderDto {
        failWith?.let { throw it }
        return createResult ?: FolderDto(id = nextId++, name = name)
    }

    override suspend fun delete(id: Long) {
        failWith?.let { throw it }
    }
}
