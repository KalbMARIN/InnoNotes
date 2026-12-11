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
        return createResult ?: FolderDto(id = nextId++, name = name, userId = OWNER_ID)
    }

    override suspend fun delete(id: Long) {
        failWith?.let { throw it }
    }

    companion object {
        /** `user_id`, который «сервер» подставляет в созданную папку. */
        const val OWNER_ID = "owner-1"
    }
}
