package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FolderDto(
    val id: Long? = null, // null при создании, БД сама сгенерирует ID
    @SerialName("created_at") val createdAt: String? = null,
    val name: String,
    @SerialName("user_id") val userId: String? = null,
    /** Число участников из встроенного запроса `folder_members(count)`; PostgREST отдаёт его списком из одного элемента. */
    @SerialName("folder_members") val members: List<CountDto> = emptyList(),
    /** Число заметок из встроенного запроса `notes(count)`; RLS считает только видимые пользователю заметки. */
    @SerialName("notes") val notes: List<CountDto> = emptyList()
)

/** Результат агрегата PostgREST `count`, например `folder_members(count)`. */
@Serializable
data class CountDto(val count: Long)

/**
 * Тело запроса на создание папки. Только `name`: `id`, `created_at` и `user_id`
 * заполняет база (identity, default now(), default auth.uid()).
 */
@Serializable
data class FolderCreateDto(val name: String)
