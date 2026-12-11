package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel

fun Folder.toUi(currentUserId: String?): FolderUiModel {
    val isOwner = ownerId == currentUserId
    return FolderUiModel(
        id = id,
        name = name,
        noteCountLabel = formatNoteCount(noteCount),
        isShared = !isOwner || memberCount > 0,
        isOwner = isOwner
    )
}

/** «Нет заметок», «1 заметка», «3 заметки», «5 заметок». Интерфейс пока только на русском. */
fun formatNoteCount(count: Int): String {
    require(count >= 0) { "Число заметок не может быть отрицательным: $count" }
    if (count == 0) return "Нет заметок"
    val lastTwo = count % 100
    val last = count % 10
    val word = when {
        lastTwo in 11..14 -> "заметок"
        last == 1 -> "заметка"
        last in 2..4 -> "заметки"
        else -> "заметок"
    }
    return "$count $word"
}
