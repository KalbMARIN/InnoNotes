package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.model.FolderMemberDto
import com.belonozhko.notetakingapp.data.remote.SharingRemoteDataSource
import com.belonozhko.notetakingapp.data.remote.isNetworkFailure
import com.belonozhko.notetakingapp.data.remote.serverErrorCode
import com.belonozhko.notetakingapp.domain.exceptions.ShareError
import com.belonozhko.notetakingapp.domain.exceptions.ShareException
import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.domain.repository.SharingRepository
import kotlinx.coroutines.CancellationException

class SharingRepositoryImpl(
    private val remote: SharingRemoteDataSource
) : SharingRepository {

    override suspend fun share(folderId: Long, email: String) =
        mapErrors { remote.share(folderId, email.trim()) }

    override suspend fun getMembers(folderId: Long): List<FolderMember> =
        mapErrors { remote.members(folderId).map { it.toDomain() } }

    override suspend fun removeMember(folderId: Long, userId: String) =
        mapErrors { remote.removeMember(folderId, userId) }

    private inline fun <T> mapErrors(block: () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ShareException(e.toShareError(), e)
        }

    // Код ошибки приходит в поле `hint` ответа и сравнивается точно.
    // NETWORK — только когда запрос не дошёл до сервера, иначе это ответ сервера.
    private fun Exception.toShareError(): ShareError = when {
        isNetworkFailure -> ShareError.NETWORK
        else -> ERROR_CODES[serverErrorCode] ?: ShareError.SERVER
    }

    private fun FolderMemberDto.toDomain() = FolderMember(userId = userId, email = email)

    private companion object {
        val ERROR_CODES = mapOf(
            "not_owner" to ShareError.NOT_OWNER,
            "user_not_found" to ShareError.USER_NOT_FOUND,
            "cannot_share_with_self" to ShareError.CANNOT_SHARE_WITH_SELF,
            "already_member" to ShareError.ALREADY_MEMBER,
        )
    }
}
