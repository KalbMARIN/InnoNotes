package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val localCache: LocalCacheRepository
) {
    /**
     * Кэш стирается всегда, даже если сервер не ответил: локально пользователь уже вышел.
     * Стирание не отменяется: после выхода навигация закрывает экран вместе с его scope.
     */
    suspend operator fun invoke(): Result<Unit> {
        try {
            return authRepository.signOut()
        } finally {
            withContext(NonCancellable) { localCache.clearAll() }
        }
    }
}
