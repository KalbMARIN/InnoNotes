package com.belonozhko.notetakingapp.data.mapper

import com.belonozhko.notetakingapp.data.local.entity.BlockType
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteWithBlocks
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.model.NoteBlock



fun NoteWithBlocks.toDomain(): Note {
    return Note(
        id = note.id,
        folderId = note.folderId,
        title = note.title,
        createdAt = note.createdAt,
        updatedAt = note.updatedAt,
        blocks = blocks.map { it.toDomain() }.sortedBy { it.orderIndex }
    )
}

fun NoteBlockEntity.toDomain(): NoteBlock {
    return when (type) {
        BlockType.TEXT -> NoteBlock.Text(
            id = id,
            noteId = noteId,
            orderIndex = orderIndex,
            text = content
        )
        BlockType.IMAGE -> NoteBlock.Image(
            id = id,
            noteId = noteId,
            orderIndex = orderIndex,
            imageUrl = content
        )
    }
}

fun NoteBlock.toEntity(noteId: Long): NoteBlockEntity {
    return when (this) {
        is NoteBlock.Text -> NoteBlockEntity(
            id = id,
            noteId = noteId,
            type = BlockType.TEXT,
            content = text,
            orderIndex = orderIndex
        )
        is NoteBlock.Image -> NoteBlockEntity(
            id = id,
            noteId = noteId,
            type = BlockType.IMAGE,
            content = imageUrl,
            orderIndex = orderIndex
        )
    }
}

fun NoteEntity.toDomainPreview(): Note {
    return Note(
        id = id,
        folderId = folderId,
        title = title,
        createdAt = createdAt,
        updatedAt = updatedAt,
        blocks = emptyList()
    )
}

fun Note.toEntity(): NoteEntity {
    return NoteEntity(
        id = id,
        folderId = folderId,
        title = title,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}