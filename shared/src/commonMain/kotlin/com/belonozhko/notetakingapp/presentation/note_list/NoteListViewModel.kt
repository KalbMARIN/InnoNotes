package com.belonozhko.notetakingapp.presentation.note_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.domain.usecase.auth.GetCurrentUserIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.DeleteNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNotesByFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.SyncNotesUseCase
import com.belonozhko.notetakingapp.presentation.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_note_title
import notetakingapp.shared.generated.resources.error_refresh_failed

class NoteListViewModel(
    private val getNotesByFolderUseCase: GetNotesByFolderUseCase,
    private val insertNoteUseCase: InsertNoteUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase,
    private val syncNotesUseCase: SyncNotesUseCase,
    private val getFolderUseCase: GetFolderUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val folderId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(NoteListState())
    val state: StateFlow<NoteListState> = _state.asStateFlow()

    init {
        loadFolder()
        loadNotes(folderId)
        refresh()
    }

    private fun loadFolder() {
        viewModelScope.launch {
            val folder = getFolderUseCase(folderId) ?: return@launch
            _state.update {
                it.copy(
                    folderName = folder.name,
                    canShare = folder.ownerId == getCurrentUserIdUseCase()
                )
            }
        }
    }

    /** Подтягивает заметки папки из облака. При ошибке кэш остаётся, показывается сообщение. */
    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val result = syncNotesUseCase(folderId)
            _state.update {
                it.copy(
                    isRefreshing = false,
                    refreshError = if (result.isFailure) Res.string.error_refresh_failed else null
                )
            }
        }
    }

    fun onRefreshErrorShown() {
        _state.update { it.copy(refreshError = null) }
    }

    private fun loadNotes(folderId: Long) {
        getNotesByFolderUseCase(folderId)
            .onEach { domainNotes ->
                val uiNotes = domainNotes.map { it.toUi() }
                _state.update { it.copy(notes = uiNotes) }
            }
            .launchIn(viewModelScope)
    }

    fun addNote(title: String, content: String) {
        viewModelScope.launch {
            try {
                val initialBlocks = if (content.isNotBlank()) {
                    listOf(
                        NoteBlock.Text(
                            id = "${System.currentTimeMillis()}",
                            noteId = 0L,
                            orderIndex = 0.0,
                            text = content
                        )
                    )
                } else {
                    emptyList()
                }

                insertNoteUseCase(
                    folderId = folderId,
                    title = title,
                    blocks = initialBlocks
                )

                _state.update { it.copy(errorMessage = null) }

            } catch (e: InvalidNoteException) {
                _state.update { it.copy(errorMessage = Res.string.error_empty_note_title) }
            }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            deleteNoteUseCase(id)
        }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }
}