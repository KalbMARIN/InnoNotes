package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.domain.repository.SharingRepository

class FakeSharingRepository(
    var shareFailWith: Throwable? = null,
    var getMembersFailWith: Throwable? = null,
    var removeFailWith: Throwable? = null,
) : SharingRepository {

    /** Участники по папкам. `share` добавляет участника с userId = "id-<email>". */
    val members = mutableMapOf<Long, List<FolderMember>>()
    val sharedEmails = mutableListOf<String>()
    var getMembersCalls = 0
        private set

    /** Если задан, `share` ждёт его завершения: так моделируется долгий запрос. */
    var shareGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override suspend fun share(folderId: Long, email: String) {
        shareGate?.await()
        shareFailWith?.let { throw it }
        sharedEmails += email
        members[folderId] = members[folderId].orEmpty() + FolderMember(userId = "id-$email", email = email)
    }

    override suspend fun getMembers(folderId: Long): List<FolderMember> {
        getMembersCalls++
        getMembersFailWith?.let { throw it }
        return members[folderId].orEmpty()
    }

    override suspend fun removeMember(folderId: Long, userId: String) {
        removeFailWith?.let { throw it }
        members[folderId] = members[folderId].orEmpty().filterNot { it.userId == userId }
    }
}
