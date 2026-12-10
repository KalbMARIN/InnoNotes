package com.belonozhko.notetakingapp.presentation.note_list

import com.belonozhko.notetakingapp.presentation.model.NoteUiModel
import org.jetbrains.compose.resources.StringResource

data class NoteListState(
    val notes: List<NoteUiModel> = emptyList(),
    /** Имя папки для шапки; пустое, пока папка не загружена из кэша. */
    val folderName: String = "",
    /** Делиться папкой может только владелец. */
    val canShare: Boolean = false,
    val errorMessage: StringResource? = null,
    val isRefreshing: Boolean = false,
    /** Ошибка обновления из облака: показывается в snackbar, кэш остаётся на экране. */
    val refreshError: StringResource? = null
)