package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.data.model.FolderMemberDto
import com.belonozhko.notetakingapp.data.remote.SharingRemoteDataSource

class FakeSharingRemoteDataSource(
    var members: List<FolderMemberDto> = emptyList(),
    var failWith: Throwable? = null,
) : SharingRemoteDataSource {

    /** Последний email, отправленный в `share`. */
    var sharedEmail: String? = null
        private set

    /** Пары (folderId, userId), переданные в `removeMember`. */
    val removed = mutableListOf<Pair<Long, String>>()

    override suspend fun share(folderId: Long, email: String) {
        failWith?.let { throw it }
        sharedEmail = email
    }

    override suspend fun members(folderId: Long): List<FolderMemberDto> {
        failWith?.let { throw it }
        return members
    }

    override suspend fun removeMember(folderId: Long, userId: String) {
        failWith?.let { throw it }
        removed += folderId to userId
    }
}
