package com.belonozhko.notetakingapp.presentation.note_list

import com.belonozhko.notetakingapp.presentation.model.NoteUiModel
import org.jetbrains.compose.resources.StringResource

data class NoteListState(
    val notes: List<NoteUiModel> = emptyList(),
    val errorMessage: StringResource? = null,
    val isRefreshing: Boolean = false,
    /** Ошибка обновления из облака: показывается в snackbar, кэш остаётся на экране. */
    val refreshError: StringResource? = null
)