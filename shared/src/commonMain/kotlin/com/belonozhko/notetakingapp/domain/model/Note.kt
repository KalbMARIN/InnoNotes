package com.belonozhko.notetakingapp.domain.model

data class Note(
    val id: Long,
    val folderId: Long,
    val title: String,
    val blocks: List<NoteBlock>,
    val createdAt: Long,
    val updatedAt: Long
)