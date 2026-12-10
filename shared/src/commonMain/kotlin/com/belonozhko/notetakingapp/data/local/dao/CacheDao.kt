package com.belonozhko.notetakingapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.belonozhko.notetakingapp.data.local.entity.CacheMetaEntity

@Dao
interface CacheDao {

    @Query("SELECT `value` FROM cache_meta WHERE `key` = :key")
    suspend fun getValue(key: String): String?

    @Upsert
    suspend fun upsert(meta: CacheMetaEntity)

    /**
     * Стирает весь кэш: заметки и их блоки уходят из `folders` каскадом.
     * Запись [keepKey] в `cache_meta` остаётся.
     */
    @Transaction
    suspend fun clearAll(keepKey: String) {
        deleteAllFolders()
        deleteMetaExcept(keepKey)
    }

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM cache_meta WHERE `key` != :keepKey")
    suspend fun deleteMetaExcept(keepKey: String)
}
