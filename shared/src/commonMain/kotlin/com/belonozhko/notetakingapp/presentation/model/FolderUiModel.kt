package com.belonozhko.notetakingapp.presentation.model

data class FolderUiModel(
    val id: Long,
    val name: String,
    /** Подпись на карточке: «3 notes» / «3 заметки». */
    val noteCountLabel: UiText,
    /** Папкой пользуются несколько человек: показывается бейдж «Общая». */
    val isShared: Boolean,
    /** Текущий пользователь — владелец: только он может удалить папку и делиться ею. */
    val isOwner: Boolean
)