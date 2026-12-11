package com.belonozhko.notetakingapp.data.mapper

import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.domain.model.Folder

fun FolderEntity.toDomain(): Folder {
    return Folder(
        id = id,
        name = name,
        createdAt = createdAt,
        ownerId = ownerId,
        memberCount = memberCount,
        noteCount = noteCount
    )
}

fun Folder.toEntity(): FolderEntity {
    return FolderEntity(
        id = id,
        name = name,
        createdAt = createdAt,
        ownerId = ownerId,
        memberCount = memberCount,
        noteCount = noteCount
    )
}