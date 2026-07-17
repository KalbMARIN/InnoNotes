package com.belonozhko.notetakingapp.data.mapper

import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.domain.model.Note

fun NoteEntity.toDomain(): Note {
    return Note(
        id = id,
        folderId = folderId,
        title = title,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun Note.toEntity(): NoteEntity {
    return NoteEntity(
        id = id,
        folderId = folderId,
        title = title,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}