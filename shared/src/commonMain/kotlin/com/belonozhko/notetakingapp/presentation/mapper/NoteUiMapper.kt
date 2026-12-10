package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.presentation.model.NoteUiModel

fun Note.toUi(): NoteUiModel {

    val firstText = blocks.filterIsInstance<NoteBlock.Text>().firstOrNull()?.text ?: ""

    return NoteUiModel(
        id = id,
        folderId = folderId,
        title = title,
        previewText = firstText,
        displayDate = formatNoteDate(updatedAt)
    )
}