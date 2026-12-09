package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel

fun Folder.toUi(currentUserId: String?): FolderUiModel {
    val isOwner = ownerId == currentUserId
    return FolderUiModel(
        id = id,
        name = name,
        displayDate = "Создано: $createdAt",
        isShared = !isOwner || memberCount > 0,
        isOwner = isOwner
    )
}