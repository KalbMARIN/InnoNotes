package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel

fun Folder.toUi(): FolderUiModel {
    return FolderUiModel(
        id = id,
        name = name,
        displayDate = "Создано: $createdAt"
    )
}