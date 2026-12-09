package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.domain.model.FolderMember

/** Совместный доступ к папкам. Все методы при ошибке бросают `ShareException`. */
interface SharingRepository {
    suspend fun share(folderId: Long, email: String)
    suspend fun getMembers(folderId: Long): List<FolderMember>
    suspend fun removeMember(folderId: Long, userId: String)
}
