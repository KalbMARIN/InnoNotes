package com.belonozhko.notetakingapp.data.remote

import com.belonozhko.notetakingapp.data.model.NoteDto
import com.belonozhko.notetakingapp.data.model.NoteWriteDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest

/** Сетевой источник заметок. Отделён от репозитория, чтобы его можно было подменить в тестах. */
interface NoteRemoteDataSource {
    suspend fun fetchByFolder(folderId: Long): List<NoteDto>
    suspend fun create(note: NoteWriteDto): NoteDto

    /**
     * Возвращает сохранённую строку или `null`, если `update` не затронул ни одной строки:
     * заметку удалили или у пользователя больше нет доступа к папке (RLS).
     */
    suspend fun update(id: Long, note: NoteWriteDto): NoteDto?
    suspend fun delete(id: Long)
}

class SupabaseNoteRemoteDataSource(
    private val supabase: SupabaseClient
) : NoteRemoteDataSource {

    override suspend fun fetchByFolder(folderId: Long): List<NoteDto> =
        supabase.postgrest[TABLE].select {
            filter { eq("folder_id", folderId) }
        }.decodeList<NoteDto>()

    override suspend fun create(note: NoteWriteDto): NoteDto =
        supabase.postgrest[TABLE].insert(note) {
            select()
        }.decodeSingle<NoteDto>()

    // PostgREST не считает ошибкой update, который затронул 0 строк,
    // поэтому просим вернуть обновлённую строку и проверяем, что она есть.
    override suspend fun update(id: Long, note: NoteWriteDto): NoteDto? =
        supabase.postgrest[TABLE].update(note) {
            select()
            filter { eq("id", id) }
        }.decodeList<NoteDto>().firstOrNull()

    override suspend fun delete(id: Long) {
        supabase.postgrest[TABLE].delete {
            filter { eq("id", id) }
        }
    }

    private companion object {
        const val TABLE = "notes"
    }
}
