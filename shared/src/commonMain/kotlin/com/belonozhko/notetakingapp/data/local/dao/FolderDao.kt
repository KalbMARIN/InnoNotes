package com.belonozhko.notetakingapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    // @Upsert обновляет существующую строку, а не удаляет её:
    // REPLACE делает DELETE + INSERT и каскадно стирает заметки папки.
    @Upsert
    suspend fun upsertAll(folders: List<FolderEntity>)

    @Upsert
    suspend fun upsertFolder(folder: FolderEntity)

    /**
     * Делает кэш копией серверного списка: удаляет папки, которых нет в [folders]
     * (их заметки уходят каскадом), остальные обновляет через upsert.
     */
    @Transaction
    suspend fun replaceAll(folders: List<FolderEntity>) {
        deleteFoldersNotIn(folders.map { it.id })
        upsertAll(folders)
    }

    @Query("DELETE FROM folders WHERE id NOT IN (:ids)")
    suspend fun deleteFoldersNotIn(ids: List<Long>)

    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getFolderById(id: Long): FolderEntity?

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: Long)
}