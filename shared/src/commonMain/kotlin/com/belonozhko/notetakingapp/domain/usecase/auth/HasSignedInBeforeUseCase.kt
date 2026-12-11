package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository

/** Входил ли кто-нибудь в аккаунт на этом устройстве: решает, показывать онбординг или экран входа. */
class HasSignedInBeforeUseCase(
    private val localCache: LocalCacheRepository
) {
    suspend operator fun invoke(): Boolean = localCache.hasSignedInBefore()
}
