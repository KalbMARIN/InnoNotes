package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel
import com.belonozhko.notetakingapp.presentation.model.UiText
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.folder_no_notes
import notetakingapp.shared.generated.resources.folder_note_count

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

/** «No notes» / «Нет заметок» для пустой папки, иначе «3 notes» / «3 заметки» через plurals. */
fun formatNoteCount(count: Int): UiText {
    require(count >= 0) { "Число заметок не может быть отрицательным: $count" }
    if (count == 0) return UiText.Resource(Res.string.folder_no_notes)
    return UiText.Plural(Res.plurals.folder_note_count, count, listOf(count))
}
