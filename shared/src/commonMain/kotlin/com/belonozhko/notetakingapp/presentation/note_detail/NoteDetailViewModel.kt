package com.belonozhko.notetakingapp.presentation.note_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.usecase.note.GetNoteByIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_note_title

class NoteDetailViewModel(
    private val getNoteByIdUseCase: GetNoteByIdUseCase,
    private val insertNoteUseCase: InsertNoteUseCase,
    private val folderId: Long,
    private val noteId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(NoteDetailState())
    val state: StateFlow<NoteDetailState> = _state.asStateFlow()

    init {
        if (noteId != null) {
            loadNote(noteId)
        }
    }

    private fun loadNote(id: Long) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            val note = getNoteByIdUseCase(id)
            if (note != null) {
                _state.value = _state.value.copy(
                    title = note.title,
                    content = note.content,
                    originalCreatedAt = note.createdAt,
                    isLoading = false
                )
            } else {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _state.value = _state.value.copy(title = newTitle)
    }

    fun onContentChange(newContent: String) {
        _state.value = _state.value.copy(content = newContent)
    }

    fun saveNote() {
        viewModelScope.launch {
            try {
                val currentState = _state.value
                val noteToSave = Note(
                    id = noteId ?: 0,
                    folderId = folderId,
                    title = currentState.title,
                    content = currentState.content,
                    createdAt = currentState.originalCreatedAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )

                insertNoteUseCase(noteToSave)
                _state.value = _state.value.copy(isSaved = true, errorMessage = null)

            } catch (e: InvalidNoteException) {
                _state.value = _state.value.copy(errorMessage = Res.string.error_empty_note_title)
            }
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}