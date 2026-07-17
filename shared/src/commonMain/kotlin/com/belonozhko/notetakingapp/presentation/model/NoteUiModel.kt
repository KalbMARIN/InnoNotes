package com.belonozhko.notetakingapp.presentation.model

data class NoteUiModel(
    val id: Long,
    val folderId: Long,
    val title: String,
    val content: String,
    val displayDate: String
)