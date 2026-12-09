package com.belonozhko.notetakingapp.domain.usecase.sharing

import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.domain.repository.SharingRepository

class GetFolderMembersUseCase(
    private val repository: SharingRepository
) {
    suspend operator fun invoke(folderId: Long): List<FolderMember> =
        repository.getMembers(folderId)
}
