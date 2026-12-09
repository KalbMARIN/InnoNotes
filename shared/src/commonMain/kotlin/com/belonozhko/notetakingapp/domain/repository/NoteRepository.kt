package com.belonozhko.notetakingapp.domain.repository

import com.belonozhko.notetakingapp.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {

    fun getNotesByFolder(folderId: Long): Flow<List<Note>>

    suspend fun getNoteById(id: Long): Note?

    /**
     * Загружает заметки папки из облака и приводит к ним локальный кэш,
     * включая удаление заметок, которых в облаке больше нет.
     * При ошибке сети кэш не меняется, а ошибка возвращается в `Result`.
     */
    suspend fun syncNotes(folderId: Long): Result<Unit>

    /**
     * `note.id == 0` — создать, иначе обновить. Сначала облако, потом Room с серверным id.
     * @throws com.belonozhko.notetakingapp.domain.exceptions.NoteSaveException облако недоступно
     * @throws com.belonozhko.notetakingapp.domain.exceptions.NoteUnavailableException заметки больше нет или пропал доступ
     */
    suspend fun insertNote(note: Note)

    suspend fun deleteNote(note: Note)

    /** @throws com.belonozhko.notetakingapp.domain.exceptions.NoteDeleteException облако недоступно */
    suspend fun deleteNoteById(id: Long)
}