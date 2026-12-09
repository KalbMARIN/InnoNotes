package com.belonozhko.notetakingapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteWithBlocks
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Transaction
    @Query("SELECT * FROM notes WHERE folderId = :folderId ORDER BY updatedAt DESC")
    fun getNotesByFolder(folderId: Long): Flow<List<NoteWithBlocks>>

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteWithBlocksById(id: Long): NoteWithBlocks?

    @Transaction
    suspend fun upsertNoteWithBlocks(note: NoteEntity, blocks: List<NoteBlockEntity>): Long {
        val insertedId = insertNote(note)

        val finalNoteId = if (note.id == 0L) insertedId else note.id

        deleteBlocksByNoteId(finalNoteId)
        val blocksWithNoteId = blocks.map { it.copy(noteId = finalNoteId) }
        insertBlocks(blocksWithNoteId)

        return finalNoteId
    }

    /**
     * Приводит заметки папки к серверному состоянию: удаляет локальные заметки,
     * которых нет в списке, затем обновляет или вставляет каждую заметку с её блоками.
     */
    @Transaction
    suspend fun replaceNotesForFolder(folderId: Long, notes: List<NoteWithBlocks>) {
        val keepIds = notes.map { it.note.id }
        if (keepIds.isEmpty()) {
            deleteNotesByFolder(folderId)
        } else {
            deleteNotesByFolderExcept(folderId, keepIds)
        }
        notes.forEach { upsertNoteWithBlocks(it.note, it.blocks) }
    }

    @Query("DELETE FROM notes WHERE folderId = :folderId")
    suspend fun deleteNotesByFolder(folderId: Long)

    @Query("DELETE FROM notes WHERE folderId = :folderId AND id NOT IN (:keepIds)")
    suspend fun deleteNotesByFolderExcept(folderId: Long, keepIds: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlocks(blocks: List<NoteBlockEntity>)

    @Query("DELETE FROM note_blocks WHERE noteId = :noteId")
    suspend fun deleteBlocksByNoteId(noteId: Long)
}
