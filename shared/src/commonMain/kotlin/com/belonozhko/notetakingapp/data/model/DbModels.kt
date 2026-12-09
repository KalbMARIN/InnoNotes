package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class FolderDto(
    val id: Long? = null, // null при создании, БД сама сгенерирует ID
    @SerialName("created_at") val createdAt: String? = null,
    val name: String,
    @SerialName("user_id") val userId: String? = null
)

@Serializable
data class NoteDto(
    val id: Long? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val title: String,
    val content: JsonElement? = null, // JsonElement отлично мапится в jsonb
    @SerialName("folder_id") val folderId: Long,
    @SerialName("user_id") val userId: String? = null
)