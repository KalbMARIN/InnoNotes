package com.belonozhko.notetakingapp.domain.model

sealed interface NoteBlock {
    val id: String
    val noteId: Long
    val orderIndex: Double

    data class Text(
        override val id: String,
        override val noteId: Long,
        override val orderIndex: Double,
        val text: String
    ) : NoteBlock

    data class Image(
        override val id: String,
        override val noteId: Long,
        override val orderIndex: Double,
        val imageUrl: String
    ) : NoteBlock
}