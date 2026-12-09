package com.belonozhko.notetakingapp.presentation.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidFolderException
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

class MainViewModel(
    private val getFoldersUseCase: GetFoldersUseCase,
    private val insertFolderUseCase: InsertFolderUseCase,
    private val deleteFolderUseCase: DeleteFolderUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val syncFoldersUseCase: SyncFoldersUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            syncFoldersUseCase()
        }
        loadFolders()
    }

    private fun loadFolders() {
        getFoldersUseCase()
            .onEach { domainFolders ->
                val uiFolders = domainFolders.map { it.toUi() }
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
            }
        }
    }

    fun onAddDialogVisibilityChange(isVisible: Boolean) {
        _state.update {
            it.copy(
                showAddDialog = isVisible,
                newFolderName = if (isVisible) it.newFolderName else ""
            )
        }
    }

    fun onNewFolderNameChange(newName: String) {
        _state.update { it.copy(newFolderName = newName) }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch {
            deleteFolderUseCase(id)
        }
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