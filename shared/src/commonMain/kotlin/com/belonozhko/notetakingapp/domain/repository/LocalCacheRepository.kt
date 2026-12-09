package com.belonozhko.notetakingapp.domain.repository

/** Локальный кэш данных пользователя на устройстве. */
interface LocalCacheRepository {
    /** Удаляет все папки, заметки, блоки и сведения о владельце кэша. */
    suspend fun clearAll()

    /** id пользователя, чьи данные сейчас лежат в кэше, или `null`, если неизвестно. */
    suspend fun ownerId(): String?

    suspend fun setOwnerId(userId: String)
}
