package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Строка результата `get_folder_members(p_folder_id)`. */
@Serializable
data class FolderMemberDto(
    @SerialName("user_id") val userId: String,
    val email: String,
)
