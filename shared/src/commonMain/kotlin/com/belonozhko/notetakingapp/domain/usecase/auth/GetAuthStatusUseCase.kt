package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import kotlinx.coroutines.flow.Flow

class GetAuthStatusUseCase(
    private val repository: AuthRepository
) {
    operator fun invoke(): Flow<AuthStatus> = repository.getAuthStatus()
}