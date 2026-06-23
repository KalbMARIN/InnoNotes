package com.belonozhko.notetakingapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO — интерфейс доступа к данным. Room сгенерирует реализацию через KSP.
 * Дальше работаешь так: получаешь dao из AppDatabase и вызываешь методы
 * из репозитория или ViewModel.
 */
@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Delete
    suspend fun delete(note: NoteEntity)
}
