package com.belonozhko.notetakingapp.presentation.note_detail

import com.belonozhko.notetakingapp.domain.model.NoteBlock
import org.jetbrains.compose.resources.StringResource

data class NoteDetailState(
    val title: String = "",
    val blocks: List<NoteBlock> = emptyList(),
    val isLoading: Boolean = false,
    /** Ошибка пустого заголовка: показывается под полем заголовка. */
    val errorMessage: StringResource? = null,
    /** Ошибка сохранения в облако: показывается в snackbar, введённый текст остаётся. */
    val saveError: StringResource? = null,
    /** Идёт сохранение в облако: повторные нажатия игнорируются. */
    val isSaving: Boolean = false,
    val originalCreatedAt: Long? = null,
    /** Время последнего изменения сохранённой заметки; у новой заметки `null`. */
    val updatedAt: Long? = null,
    val isNewNote: Boolean = true
)