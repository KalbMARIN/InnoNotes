package com.belonozhko.notetakingapp.data.remote

import com.belonozhko.notetakingapp.data.model.FolderMemberDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Сетевой источник совместного доступа. Отделён от репозитория, чтобы его можно было подменить в тестах. */
interface SharingRemoteDataSource {
    suspend fun share(folderId: Long, email: String)
    suspend fun members(folderId: Long): List<FolderMemberDto>
    suspend fun removeMember(folderId: Long, userId: String)
}

/**
 * Добавление и список участников идут через `security definer`-функции Supabase:
 * прямой insert в `folder_members` запрещён правилами RLS, а `auth.users` клиенту не виден.
 * Удаление — обычный delete, RLS разрешает его только владельцу папки.
 */
class SupabaseSharingRemoteDataSource(
    private val supabase: SupabaseClient
) : SharingRemoteDataSource {

    override suspend fun share(folderId: Long, email: String) {
        supabase.postgrest.rpc(
            function = "share_folder",
            parameters = buildJsonObject {
                put("p_folder_id", folderId)
                put("p_email", email)
            }
        )
    }

    override suspend fun members(folderId: Long): List<FolderMemberDto> =
        supabase.postgrest.rpc(
            function = "get_folder_members",
            parameters = buildJsonObject { put("p_folder_id", folderId) }
        ).decodeList<FolderMemberDto>()

    override suspend fun removeMember(folderId: Long, userId: String) {
        supabase.postgrest[MEMBERS_TABLE].delete {
            filter {
                eq("folder_id", folderId)
                eq("user_id", userId)
            }
        }
    }

    private companion object {
        const val MEMBERS_TABLE = "folder_members"
    }
}
