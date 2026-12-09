package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository

class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val localCache: LocalCacheRepository
) {
    /** Кэш стирается всегда, даже если сервер не ответил: локально пользователь уже вышел. */
    suspend operator fun invoke(): Result<Unit> {
        val result = authRepository.signOut()
        localCache.clearAll()
        return result
    }
}
