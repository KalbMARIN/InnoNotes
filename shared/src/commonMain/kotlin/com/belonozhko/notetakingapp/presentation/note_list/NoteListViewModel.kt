package com.belonozhko.notetakingapp.presentation.note_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.usecase.note.DeleteNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNotesByFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.presentation.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_note_title

class NoteListViewModel(
    private val getNotesByFolderUseCase: GetNotesByFolderUseCase,
    private val insertNoteUseCase: InsertNoteUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase,
    private val folderId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(NoteListState())
    val state: StateFlow<NoteListState> = _state.asStateFlow()

    init {
        loadNotes(folderId)
    }

    private fun loadNotes(folderId: Long) {
        getNotesByFolderUseCase(folderId)
            .onEach { domainNotes ->
                val uiNotes = domainNotes.map { it.toUi() }
                _state.value = _state.value.copy(notes = uiNotes)
            }
            .launchIn(viewModelScope)
    }

    fun addNote(title: String, content: String) {
        viewModelScope.launch {
            try {

                val newNote = Note(
                    id = 0,
                    folderId = folderId,
                    title = title,
                    content = content,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                insertNoteUseCase(newNote)

                _state.value = _state.value.copy(errorMessage = null)

            } catch (e: InvalidNoteException) {
                _state.value = _state.value.copy(errorMessage = Res.string.error_empty_note_title)
            }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            deleteNoteUseCase(id)
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}