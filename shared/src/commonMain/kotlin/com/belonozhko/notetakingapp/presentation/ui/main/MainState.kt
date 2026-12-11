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
    /** Первая синхронизация с облаком закончилась (успешно или нет): пустой список — это правда пусто. */
    val hasSynced: Boolean = false,
) {
    /**
     * Подсказку «Пока нет папок» показываем только после первой синхронизации, чтобы она не мелькала
     * при запуске, и не прячем её во время pull-to-refresh, чтобы она не исчезала и не появлялась снова.
     */
    val showEmptyState: Boolean get() = folders.isEmpty() && hasSynced
}