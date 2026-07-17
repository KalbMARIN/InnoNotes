package com.belonozhko.notetakingapp.presentation.folder_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidFolderException
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.presentation.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_folder_name

class FolderViewModel(
    private val getFoldersUseCase: GetFoldersUseCase,
    private val insertFolderUseCase: InsertFolderUseCase,
    private val deleteFolderUseCase: DeleteFolderUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(FolderListState())
    val state: StateFlow<FolderListState> = _state.asStateFlow()

    init {
        loadFolders()
    }

    private fun loadFolders() {
        getFoldersUseCase()
            .onEach { domainFolders ->
                val uiFolders = domainFolders.map { it.toUi() }
                _state.value = _state.value.copy(folders = uiFolders)
            }
            .launchIn(viewModelScope)
    }

    fun addFolder(name: String) {
        viewModelScope.launch {
            try {
                val newFolder = Folder(
                    id = 0,
                    name = name,
                    createdAt = System.currentTimeMillis()
                )
                insertFolderUseCase(newFolder)

                _state.value = _state.value.copy(errorMessage = null)

            } catch (e: InvalidFolderException) {
                _state.value = _state.value.copy(errorMessage = Res.string.error_empty_folder_name)
            }
        }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch {
            deleteFolderUseCase(id)
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}