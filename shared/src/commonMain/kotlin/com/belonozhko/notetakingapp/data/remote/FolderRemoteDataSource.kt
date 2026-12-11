package com.belonozhko.notetakingapp.data.remote

import com.belonozhko.notetakingapp.data.model.FolderCreateDto
import com.belonozhko.notetakingapp.data.model.FolderDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns

/** Сетевой источник папок. Отделён от репозитория, чтобы его можно было подменить в тестах. */
interface FolderRemoteDataSource {
    suspend fun fetchAll(): List<FolderDto>
    suspend fun create(name: String): FolderDto
    suspend fun delete(id: Long)
}

class SupabaseFolderRemoteDataSource(
    private val supabase: SupabaseClient
) : FolderRemoteDataSource {

    override suspend fun fetchAll(): List<FolderDto> =
        supabase.postgrest[TABLE]
            .select(Columns.raw("*, folder_members(count), notes(count)"))
            .decodeList<FolderDto>()

    override suspend fun create(name: String): FolderDto =
        supabase.postgrest[TABLE].insert(FolderCreateDto(name = name)) {
            select()
        }.decodeSingle<FolderDto>()

    override suspend fun delete(id: Long) {
        supabase.postgrest[TABLE].delete {
            filter { eq("id", id) }
        }
    }

    private companion object {
        const val TABLE = "folders"
    }
}
