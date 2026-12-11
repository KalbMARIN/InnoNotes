package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

fun Folder.toUi(
    currentUserId: String?,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): FolderUiModel {
    val isOwner = ownerId == currentUserId
    return FolderUiModel(
        id = id,
        name = name,
        // Дата создания вместо подписи «Папка»: карточка узкая, поэтому без слова «Создана».
        displayDate = formatNoteDate(createdAt, now, timeZone),
        isShared = !isOwner || memberCount > 0,
        isOwner = isOwner
    )
}
