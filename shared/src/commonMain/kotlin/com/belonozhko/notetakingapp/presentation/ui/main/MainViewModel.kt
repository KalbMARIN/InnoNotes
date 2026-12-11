package com.belonozhko.notetakingapp.presentation.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.FolderDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.FolderSaveException
import com.belonozhko.notetakingapp.domain.exceptions.InvalidFolderException
import com.belonozhko.notetakingapp.domain.usecase.auth.GetCurrentUserIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignOutUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.SyncFoldersUseCase
import com.belonozhko.notetakingapp.presentation.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_folder_name
import notetakingapp.shared.generated.resources.error_folder_delete_failed
import notetakingapp.shared.generated.resources.error_folder_save_failed
import notetakingapp.shared.generated.resources.error_refresh_failed

class MainViewModel(
    private val getFoldersUseCase: GetFoldersUseCase,
    private val insertFolderUseCase: InsertFolderUseCase,
    private val deleteFolderUseCase: DeleteFolderUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val syncFoldersUseCase: SyncFoldersUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    init {
        loadFolders()
        refresh()
    }

    /** Подтягивает папки из облака. При ошибке кэш остаётся, показывается сообщение. */
    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val result = syncFoldersUseCase()
            _state.update {
                it.copy(
                    isRefreshing = false,
                    hasSynced = true,
                    refreshError = if (result.isFailure) Res.string.error_refresh_failed else null
                )
            }
        }
    }

    fun onRefreshErrorShown() {
        _state.update { it.copy(refreshError = null) }
    }

    private fun loadFolders() {
        getFoldersUseCase()
            .onEach { domainFolders ->
                val currentUserId = getCurrentUserIdUseCase()
                val uiFolders = domainFolders.map { it.toUi(currentUserId) }
                _state.update { it.copy(folders = uiFolders) }
            }
            .launchIn(viewModelScope)
    }

    fun addFolder() {
        viewModelScope.launch {
            try {
                val name = _state.value.newFolderName
                if (name.isBlank()) return@launch

                insertFolderUseCase(name = name)

                _state.update {
                    it.copy(
                        showAddDialog = false,
                        newFolderName = "",
                        errorMessage = null
                    )
                }

            } catch (e: InvalidFolderException) {
                _state.update { it.copy(errorMessage = Res.string.error_empty_folder_name) }
            } catch (e: FolderSaveException) {
                // Диалог и введённое имя остаются, чтобы можно было повторить попытку.
                _state.update { it.copy(errorMessage = Res.string.error_folder_save_failed) }
            }
        }
    }

    fun onAddDialogVisibilityChange(isVisible: Boolean) {
        _state.update {
            it.copy(
                showAddDialog = isVisible,
                newFolderName = if (isVisible) it.newFolderName else "",
                errorMessage = if (isVisible) it.errorMessage else null
            )
        }
    }

    fun onNewFolderNameChange(newName: String) {
        _state.update { it.copy(newFolderName = newName) }
    }

    fun deleteFolder(id: Long) {
        // Участник удалить чужую папку не может: в облаке удалится 0 строк,
        // локально папка исчезнет, а при следующей синхронизации вернётся.
        if (_state.value.folders.none { it.id == id && it.isOwner }) return
        viewModelScope.launch {
            try {
                deleteFolderUseCase(id)
            } catch (e: FolderDeleteException) {
                // Папка осталась и в облаке, и локально — сообщаем, что удаление не прошло.
                _state.update { it.copy(deleteErrorMessage = Res.string.error_folder_delete_failed) }
            }
        }
    }

    fun onDeleteErrorShown() {
        _state.update { it.copy(deleteErrorMessage = null) }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun signOut() {
        viewModelScope.launch {
            signOutUseCase()
        }
    }


}