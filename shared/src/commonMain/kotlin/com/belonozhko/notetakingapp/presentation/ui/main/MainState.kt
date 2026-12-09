package com.belonozhko.notetakingapp.presentation.ui.main

import com.belonozhko.notetakingapp.presentation.model.FolderUiModel
import org.jetbrains.compose.resources.StringResource

data class MainState(
    val folders: List<FolderUiModel> = emptyList(),
    val errorMessage: StringResource? = null,
    /** Ошибка удаления папки: показывается в snackbar, а не в диалоге создания. */
    val deleteErrorMessage: StringResource? = null,
    val isRefreshing: Boolean = false,
    /** Ошибка обновления из облака: показывается в snackbar, кэш остаётся на экране. */
    val refreshError: StringResource? = null,
    val showAddDialog: Boolean = false,
    val newFolderName: String = "",
    val userName: String = "Георгий" // TODO: Потом заменить на данные из авторизации
)