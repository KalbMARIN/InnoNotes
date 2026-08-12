package com.belonozhko.notetakingapp.presentation.model

data class NoteUiModel(
    val id: Long,
    val folderId: Long,
    val title: String,
    val previewText: String,
    val displayDate: String
)