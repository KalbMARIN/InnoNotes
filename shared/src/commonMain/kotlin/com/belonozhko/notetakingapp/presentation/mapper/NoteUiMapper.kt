package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.presentation.model.NoteUiModel

fun Note.toUi(): NoteUiModel {
    return NoteUiModel(
        id = id,
        folderId = folderId,
        title = title,
        content = content,
        displayDate = "Изменено: $updatedAt"
    )
}