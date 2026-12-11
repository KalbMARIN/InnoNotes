package com.belonozhko.notetakingapp.domain.usecase.sharing

import com.belonozhko.notetakingapp.domain.repository.SharingRepository

class RemoveFolderMemberUseCase(
    private val repository: SharingRepository
) {
    suspend operator fun invoke(folderId: Long, userId: String) {
        repository.removeMember(folderId, userId)
    }
}
