package com.belonozhko.notetakingapp.presentation.note_detail

import org.jetbrains.compose.resources.StringResource

data class NoteDetailState(
    val title: String = "",
    val content: String = "",
    val isLoading: Boolean = false,
    val errorMessage: StringResource? = null,
    val isSaved: Boolean = false,
    val originalCreatedAt: Long? = null
)