package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Блок заметки в колонке `notes.content` (jsonb). Поля совпадают с `NoteBlockEntity`. */
@Serializable
data class NoteBlockDto(
    val id: String,
    val type: String,
    val content: String,
    val orderIndex: Double
)

/**
 * Строка таблицы `notes`. `content` хранится как список сырых JSON-элементов:
 * блоки разбираются по одному в маппере, поэтому один битый или незнакомый блок
 * (например, из другой версии приложения) не ломает разбор всей заметки.
 */
@Serializable
data class NoteDto(
    val id: Long,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    val title: String,
    val content: List<JsonElement> = emptyList(),
    @SerialName("folder_id") val folderId: Long,
    @SerialName("user_id") val userId: String? = null
)

/**
 * Тело запроса на создание и обновление заметки. `id`, `created_at`, `updated_at`
 * и `user_id` заполняет база.
 */
@Serializable
data class NoteWriteDto(
    val title: String,
    val content: List<NoteBlockDto>,
    @SerialName("folder_id") val folderId: Long
)
