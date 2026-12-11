package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository

/**
 * Не даёт увидеть чужой кэш: если на устройстве лежат данные другого
 * (или неизвестного) пользователя, стирает их и записывает нового владельца.
 */
class EnsureCacheOwnerUseCase(
    private val authRepository: AuthRepository,
    private val localCache: LocalCacheRepository
) {
    suspend operator fun invoke() {
        val current = authRepository.currentUserId() ?: return
        if (localCache.ownerId() != current) {
            localCache.clearAll()
            localCache.setOwnerId(current)
        }
        // После выхода из аккаунта такое устройство открывается на экране входа, а не на онбординге.
        localCache.markSignedIn()
    }
}
