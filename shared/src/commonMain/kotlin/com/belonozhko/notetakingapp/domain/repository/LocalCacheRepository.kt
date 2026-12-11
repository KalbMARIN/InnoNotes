package com.belonozhko.notetakingapp.domain.repository

/** Локальный кэш данных пользователя на устройстве. */
interface LocalCacheRepository {
    /**
     * Удаляет все папки, заметки, блоки и сведения о владельце кэша.
     * Отметку [hasSignedInBefore] не трогает: она не содержит данных пользователя.
     */
    suspend fun clearAll()

    /** Входил ли кто-нибудь в аккаунт на этом устройстве. */
    suspend fun hasSignedInBefore(): Boolean

    suspend fun markSignedIn()

    /** id пользователя, чьи данные сейчас лежат в кэше, или `null`, если неизвестно. */
    suspend fun ownerId(): String?

    suspend fun setOwnerId(userId: String)
}
